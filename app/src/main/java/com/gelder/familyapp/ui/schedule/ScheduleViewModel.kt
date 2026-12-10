package com.gelder.familyapp.ui.schedule

import android.app.Application
import android.app.PendingIntent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gelder.familyapp.auth.CalendarAuth
import com.gelder.familyapp.data.AuthExpiredException
import com.gelder.familyapp.data.CalendarEvent
import com.gelder.familyapp.data.CalendarInfo
import com.gelder.familyapp.data.CalendarRepository
import com.gelder.familyapp.data.FamilyCalendarSetting
import com.gelder.familyapp.data.FamilyNote
import com.gelder.familyapp.data.NotesRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

/** Shared by the Today and Calendar tabs. */
class ScheduleViewModel(app: Application) : AndroidViewModel(app) {
    private val notesRepo = NotesRepository()
    private val calendarRepo = CalendarRepository()

    val selectedDate = MutableStateFlow(LocalDate.now())
    val month = MutableStateFlow(YearMonth.now())
    val error = MutableStateFlow<String?>(null)

    val notes: StateFlow<List<FamilyNote>> = notesRepo.observe()
        .catch { error.value = it.message }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** null while loading from Firestore. */
    val familyCalendar: StateFlow<FamilyCalendarSetting?> = calendarRepo.observeFamilyCalendar()
        .catch { error.value = it.message }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val calendarId: StateFlow<String?> = familyCalendar.map { it?.id }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Events by day for the loaded range. */
    val events = MutableStateFlow<Map<LocalDate, List<CalendarEvent>>>(emptyMap())
    val calendars = MutableStateFlow<List<CalendarInfo>>(emptyList())
    val consentNeeded = MutableStateFlow<PendingIntent?>(null)
    val calendarConnected = MutableStateFlow(false)
    val loading = MutableStateFlow(false)
    /** Plain-English progress for the Connect card, so it never looks like nothing happened. */
    val status = MutableStateFlow<String?>(null)

    private var token: String? = null
    private var pendingAfterConsent: (suspend (String) -> Unit)? = null

    init {
        viewModelScope.launch { calendarId.collect { if (it != null) refreshEvents() } }
        viewModelScope.launch { month.collect { if (calendarId.value != null) refreshEvents() } }
    }

    fun select(day: LocalDate) {
        selectedDate.value = day
        if (YearMonth.from(day) != month.value) month.value = YearMonth.from(day)
    }

    fun eventsOn(day: LocalDate) = events.value[day].orEmpty()
    fun notesOn(day: LocalDate) = notes.value.filter { it.occursOn(day) }

    // ---- Family notes ----
    private val me get() = Firebase.auth.currentUser?.displayName?.substringBefore(' ')

    fun addNote(title: String, emoji: String, day: LocalDate, weekly: Boolean) = safely {
        notesRepo.add(title, emoji, day, weekly, me)
    }
    fun moveNote(note: FamilyNote, from: LocalDate, to: LocalDate) = safely { notesRepo.moveOccurrence(note, from, to) }
    fun changeWeekday(note: FamilyNote, day: DayOfWeek) = safely { notesRepo.changeWeekday(note, day) }
    fun deleteNoteOccurrence(note: FamilyNote, day: LocalDate) = safely { notesRepo.deleteOccurrence(note, day) }
    fun deleteNote(note: FamilyNote) = safely { notesRepo.delete(note) }

    // ---- Google Calendar ----
    fun connectCalendar() {
        status.value = "Asking Google for calendar access…"
        withToken { t ->
            status.value = "Loading your calendars…"
            val list = calendarRepo.listCalendars(t)
            calendarConnected.value = true
            calendars.value = list
            status.value = if (list.isEmpty()) null else "Pick the family calendar from the list."
            if (list.isEmpty()) {
                error.value = "Google returned no calendars you can edit for ${Firebase.auth.currentUser?.email}. " +
                    "Make sure that account owns or can edit the family calendar."
            }
        }
    }

    fun chooseCalendar(c: CalendarInfo) = safely { calendarRepo.setCalendar(c.id, c.name, me); calendars.value = emptyList() }

    fun refreshEvents() = withToken { t ->
        val id = calendarId.value ?: return@withToken
        calendarConnected.value = true
        val m = month.value
        val list = calendarRepo.events(t, id, m.atDay(1).minusDays(7), m.atEndOfMonth().plusDays(8))
        // Multi-day all-day events appear on every day they cover.
        events.value = list
            .flatMap { e -> generateSequence(e.date) { it.plusDays(1) }.takeWhile { !it.isAfter(e.endDate) }.map { it to e } }
            .groupBy({ it.first }, { it.second })
    }

    fun addEvent(
        title: String, date: LocalDate, start: LocalTime?, end: LocalTime?, location: String?, notes: String?, lastDay: LocalDate = date,
    ) = withToken { t ->
        val id = calendarId.value ?: kotlin.error("Pick the family calendar first")
        calendarRepo.addEvent(t, id, title, date, start, end, location, notes, lastDay)
        refreshEvents()
    }

    fun updateEvent(
        event: CalendarEvent, title: String, date: LocalDate, start: LocalTime?, end: LocalTime?, location: String?, notes: String?,
        lastDay: LocalDate = date,
    ) = withToken { t ->
        val id = calendarId.value ?: kotlin.error("Pick the family calendar first")
        calendarRepo.updateEvent(t, id, event.id, title, date, start, end, location, notes, lastDay)
        refreshEvents()
    }

    fun deleteEvent(event: CalendarEvent) = withToken { t ->
        calendarRepo.deleteEvent(t, calendarId.value ?: return@withToken, event.id)
        refreshEvents()
    }

    /** Called by the UI after the user approves Google Calendar access. */
    fun onConsentResult(newToken: String?) {
        consentNeeded.value = null
        val next = pendingAfterConsent
        pendingAfterConsent = null
        if (newToken == null) {
            status.value = null
            error.value = "Google Calendar access wasn't granted (the permission screen was closed or refused)."
            return
        }
        token = newToken
        if (next != null) safely { next(newToken) }
    }

    private fun withToken(block: suspend (String) -> Unit): Unit = safely {
        val t = token ?: when (val r = CalendarAuth.authorize(getApplication())) {
            is CalendarAuth.Result.Token -> r.value.also { token = it }
            is CalendarAuth.Result.NeedsConsent -> {
                pendingAfterConsent = block
                consentNeeded.value = r.pendingIntent
                return@safely
            }
        }
        try {
            block(t)
        } catch (e: AuthExpiredException) {
            token = null
            withToken(block)
        }
    }

    private fun safely(block: suspend () -> Unit): Unit {
        viewModelScope.launch {
            loading.value = true
            try {
                block()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                status.value = null
                error.value = "${e.javaClass.simpleName}: ${e.message ?: "no details"}"
            } finally {
                loading.value = false
            }
        }
    }
}
