package com.gelder.familyapp.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.gelder.familyapp.MainActivity
import com.gelder.familyapp.R
import com.gelder.familyapp.auth.CalendarAuth
import com.gelder.familyapp.data.CalendarRepository
import com.gelder.familyapp.data.NotesRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

/** Sends "what's on today" at 7am every morning. */
object DailyDigest {
    private const val WORK_NAME = "daily-digest"
    const val CHANNEL_ID = "daily-digest"
    private val SEND_AT: LocalTime = LocalTime.of(7, 0)

    fun createChannel(context: Context) {
        val channel = NotificationChannel(CHANNEL_ID, "Morning summary", NotificationManager.IMPORTANCE_DEFAULT)
            .apply { description = "What's happening today, every morning at 7am" }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** Set an exact 7am alarm (works through Doze). Safe to call often: it just replaces the same alarm. */
    fun schedule(context: Context) {
        val now = java.time.ZonedDateTime.now()
        var next = now.toLocalDate().atTime(SEND_AT).atZone(now.zone)
        if (!next.isAfter(now)) next = next.plusDays(1)
        val am = context.getSystemService(android.app.AlarmManager::class.java)
        val pi = PendingIntent.getBroadcast(
            context, 7, Intent(context, DigestAlarmReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val at = next.toInstant().toEpochMilli()
        try {
            am.setExactAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, at, pi)
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, at, pi)
        }
        // Drop the old, drift-prone WorkManager schedule from earlier versions.
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    fun runNow(context: Context) {
        WorkManager.getInstance(context).enqueueUniqueWork(
            "daily-digest-run", ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<DailyDigestWorker>()
                .setExpedited(androidx.work.OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_IF_QUOTA_EXCEEDED)
                .build(),
        )
    }
}

/** Fires at 7am: queue tomorrow's alarm first, then send today's summary. */
class DigestAlarmReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        DailyDigest.schedule(context)
        DailyDigest.runNow(context)
    }
}

/** Re-arm the alarm after a reboot, app update or time change. */
class DigestBootReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        DailyDigest.createChannel(context)
        DailyDigest.schedule(context)
    }
}

class DailyDigestWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        try {
            if (Firebase.auth.currentUser != null) send()
        } catch (_: Exception) {
        }
        return Result.success()
    }

    override suspend fun getForegroundInfo(): androidx.work.ForegroundInfo {
        val ctx = applicationContext
        val n = NotificationCompat.Builder(ctx, DailyDigest.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification).setContentTitle("Getting today's summary").build()
        return androidx.work.ForegroundInfo(8, n)
    }

    private suspend fun send() {
        val ctx = applicationContext
        val today = LocalDate.now()
        val notes = NotesRepository().getAll().filter { it.occursOn(today) }
        val events = runCatching {
            val calendars = CalendarRepository()
            val id = calendars.getCalendarId() ?: return@runCatching emptyList()
            val token = (CalendarAuth.authorize(ctx) as? CalendarAuth.Result.Token)?.value ?: return@runCatching emptyList()
            calendars.events(token, id, today, today.plusDays(1))
        }.getOrDefault(emptyList())

        val fmt = DateTimeFormatter.ofPattern("HH:mm")
        val lines = events.sortedWith(compareBy(nullsFirst<LocalTime>()) { it.start })
            .map { "${it.start?.format(fmt) ?: "All day"}  ${it.title}" } +
            notes.map { "${it.emoji}  ${it.title}" }

        val title = if (lines.isEmpty()) "Nothing planned today" else "Today: ${lines.size} thing${if (lines.size == 1) "" else "s"} on"
        val text = if (lines.isEmpty()) "Enjoy a free day!" else lines.joinToString(" · ")
        val style = NotificationCompat.InboxStyle().also { s -> lines.forEach(s::addLine) }

        val open = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(ctx, DailyDigest.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(style)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED ||
            android.os.Build.VERSION.SDK_INT < 33
        ) {
            NotificationManagerCompat.from(ctx).notify(7, notification)
        }
    }
}
