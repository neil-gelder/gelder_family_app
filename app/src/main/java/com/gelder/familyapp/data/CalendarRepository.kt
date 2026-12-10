package com.gelder.familyapp.data

import com.google.firebase.Firebase
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDate
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

data class CalendarEvent(
    val id: String,
    val title: String,
    val date: LocalDate,
    val start: LocalTime?, // null = all day
    val end: LocalTime?,
    val location: String?,
    val description: String? = null,
    /** Last day the event covers (inclusive). Same as [date] unless it's an all-day event spanning several days. */
    val endDate: LocalDate = date,
)

/** The family calendar everyone shares. Loaded from Firestore; id is null until someone picks one. */
data class FamilyCalendarSetting(val id: String?, val name: String?, val chosenBy: String?)

data class CalendarInfo(val id: String, val name: String, val color: String?)

/**
 * Google needs full RFC 3339 times with seconds (2026-12-07T00:00:00Z).
 * OffsetDateTime.toString() drops zero seconds ("...T00:00Z"), which Google rejects with a 400.
 */
private val RFC3339: java.time.format.DateTimeFormatter = java.time.format.DateTimeFormatter.ISO_OFFSET_DATE_TIME

class AuthExpiredException : Exception("Google Calendar access expired")

/**
 * Talks to the Google Calendar REST API with an OAuth access token.
 * The shared family calendar's id is stored in Firestore so everyone uses the same one.
 */
class CalendarRepository(familyId: String = ShoppingRepository.FAMILY_ID) {
    private val familyDoc = Firebase.firestore.collection("families").document(familyId)
    private val zone = ZoneId.systemDefault()

    fun observeFamilyCalendar(): Flow<FamilyCalendarSetting> = callbackFlow {
        val reg = familyDoc.addSnapshotListener { snap, err ->
            if (err != null) { close(err); return@addSnapshotListener }
            trySend(FamilyCalendarSetting(snap?.getString("calendarId"), snap?.getString("calendarName"), snap?.getString("calendarChosenBy")))
        }
        awaitClose { reg.remove() }
    }

    suspend fun getCalendarId(): String? = familyDoc.get().await().getString("calendarId")

    suspend fun setCalendar(id: String, name: String, chosenBy: String?) {
        familyDoc.set(mapOf("calendarId" to id, "calendarName" to name, "calendarChosenBy" to chosenBy), SetOptions.merge()).await()
    }

    suspend fun listCalendars(token: String): List<CalendarInfo> {
        val json = request(token, "GET", "$BASE/users/me/calendarList?minAccessRole=writer")
        val items = json.optJSONArray("items") ?: return emptyList()
        return (0 until items.length()).map { i ->
            val o = items.getJSONObject(i)
            CalendarInfo(o.getString("id"), o.optString("summaryOverride").ifBlank { o.optString("summary") },
                o.optString("backgroundColor").ifBlank { null })
        }
    }

    suspend fun events(token: String, calendarId: String, from: LocalDate, toExclusive: LocalDate): List<CalendarEvent> {
        val url = "$BASE/calendars/${enc(calendarId)}/events" +
            "?singleEvents=true&orderBy=startTime&maxResults=250" +
            "&timeMin=${enc(from.atStartOfDay(zone).toOffsetDateTime().format(RFC3339))}" +
            "&timeMax=${enc(toExclusive.atStartOfDay(zone).toOffsetDateTime().format(RFC3339))}"
        val items = request(token, "GET", url).optJSONArray("items") ?: return emptyList()
        return (0 until items.length()).mapNotNull { i -> parseEvent(items.getJSONObject(i)) }
    }

    suspend fun addEvent(
        token: String, calendarId: String, title: String, date: LocalDate,
        start: LocalTime?, end: LocalTime?, location: String?, description: String? = null,
        lastDay: LocalDate = date,
    ) {
        val body = JSONObject().put("summary", title)
        if (!location.isNullOrBlank()) body.put("location", location)
        if (!description.isNullOrBlank()) body.put("description", description)
        if (start == null) {
            body.put("start", JSONObject().put("date", date.toString()))
            // Google's all-day end date is exclusive: the day after the last day.
            body.put("end", JSONObject().put("date", maxOf(lastDay, date).plusDays(1).toString()))
        } else {
            val endTime = end ?: start.plusHours(1)
            body.put("start", JSONObject().put("dateTime", ZonedDateTime.of(date, start, zone).toOffsetDateTime().format(RFC3339)).put("timeZone", zone.id))
            body.put("end", JSONObject().put("dateTime", ZonedDateTime.of(date, endTime, zone).toOffsetDateTime().format(RFC3339)).put("timeZone", zone.id))
        }
        request(token, "POST", "$BASE/calendars/${enc(calendarId)}/events", body)
    }

    /**
     * Change an existing event. Only the fields we send are touched, so anything else on the event
     * (guests, reminders, links) is left alone. For a repeating event this edits just that one occurrence.
     */
    suspend fun updateEvent(
        token: String, calendarId: String, eventId: String, title: String, date: LocalDate,
        start: LocalTime?, end: LocalTime?, location: String?, description: String?,
        lastDay: LocalDate = date,
    ) {
        val body = JSONObject()
            .put("summary", title)
            // Empty text clears the field in Google Calendar.
            .put("location", location ?: "")
            .put("description", description ?: "")
        if (start == null) {
            body.put("start", JSONObject().put("date", date.toString()).put("dateTime", JSONObject.NULL))
            body.put("end", JSONObject().put("date", maxOf(lastDay, date).plusDays(1).toString()).put("dateTime", JSONObject.NULL))
        } else {
            val endTime = end ?: start.plusHours(1)
            body.put("start", JSONObject()
                .put("dateTime", ZonedDateTime.of(date, start, zone).toOffsetDateTime().format(RFC3339))
                .put("timeZone", zone.id).put("date", JSONObject.NULL))
            body.put("end", JSONObject()
                .put("dateTime", ZonedDateTime.of(date, endTime, zone).toOffsetDateTime().format(RFC3339))
                .put("timeZone", zone.id).put("date", JSONObject.NULL))
        }
        request(token, "PATCH", "$BASE/calendars/${enc(calendarId)}/events/${enc(eventId)}", body)
    }

    suspend fun deleteEvent(token: String, calendarId: String, eventId: String) {
        request(token, "DELETE", "$BASE/calendars/${enc(calendarId)}/events/${enc(eventId)}")
    }

    private fun parseEvent(o: JSONObject): CalendarEvent? {
        val start = o.optJSONObject("start") ?: return null
        val end = o.optJSONObject("end")
        val title = o.optString("summary").ifBlank { "(No title)" }
        val location = o.optString("location").ifBlank { null }
        val description = o.optString("description").ifBlank { null }
        return if (start.has("dateTime")) {
            val s = OffsetDateTime.parse(start.getString("dateTime")).atZoneSameInstant(zone)
            val e = end?.optString("dateTime")?.takeIf { it.isNotBlank() }
                ?.let { OffsetDateTime.parse(it).atZoneSameInstant(zone) }
            CalendarEvent(o.getString("id"), title, s.toLocalDate(), s.toLocalTime(), e?.toLocalTime(), location, description)
        } else {
            val first = LocalDate.parse(start.getString("date"))
            // End date is exclusive, so the last day is the one before it.
            val last = end?.optString("date")?.takeIf { it.isNotBlank() }
                ?.let { LocalDate.parse(it).minusDays(1) }?.takeIf { !it.isBefore(first) } ?: first
            CalendarEvent(o.getString("id"), title, first, null, null, location, description, endDate = last)
        }
    }

    private suspend fun request(token: String, method: String, url: String, body: JSONObject? = null): JSONObject =
        withContext(Dispatchers.IO) {
            val conn = URL(url).openConnection() as HttpURLConnection
            try {
                // HttpURLConnection has no PATCH, so send POST with Google's method-override header.
                if (method == "PATCH") {
                    conn.requestMethod = "POST"
                    conn.setRequestProperty("X-HTTP-Method-Override", "PATCH")
                } else {
                    conn.requestMethod = method
                }
                conn.setRequestProperty("Authorization", "Bearer $token")
                conn.setRequestProperty("Accept", "application/json")
                if (body != null) {
                    conn.doOutput = true
                    conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    conn.outputStream.use { it.write(body.toString().toByteArray()) }
                }
                val code = conn.responseCode
                if (code == 401) throw AuthExpiredException()
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (code !in 200..299) throw Exception("Google Calendar error $code: ${text.take(200)}")
                if (text.isBlank()) JSONObject() else JSONObject(text)
            } finally {
                conn.disconnect()
            }
        }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    companion object {
        private const val BASE = "https://www.googleapis.com/calendar/v3"
        const val SCOPE = "https://www.googleapis.com/auth/calendar"
    }
}
