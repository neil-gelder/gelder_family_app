package com.gelder.familyapp.data

import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * A light "remember this" note, such as PE day. Lives in the app only, not in Google Calendar.
 * Either a one-off on [date], or repeating every week on [weekday].
 */
data class FamilyNote(
    val id: String = "",
    val title: String = "",
    val emoji: String = "📌",
    val date: LocalDate? = null,
    val weekday: DayOfWeek? = null,
    val skipDates: Set<LocalDate> = emptySet(),
    val addedBy: String? = null,
) {
    val repeatsWeekly get() = weekday != null

    fun occursOn(day: LocalDate): Boolean = when {
        weekday != null -> day.dayOfWeek == weekday && day !in skipDates
        else -> date == day
    }
}

class NotesRepository(familyId: String = ShoppingRepository.FAMILY_ID) {
    private val notes = Firebase.firestore
        .collection("families").document(familyId)
        .collection("notes")

    fun observe(): Flow<List<FamilyNote>> = callbackFlow {
        val reg = notes.addSnapshotListener { snap, err ->
            if (err != null) { close(err); return@addSnapshotListener }
            trySend(snap?.documents.orEmpty().map(::parse))
        }
        awaitClose { reg.remove() }
    }

    suspend fun getAll(): List<FamilyNote> = notes.get().await().documents.map(::parse)

    private fun parse(d: DocumentSnapshot) = FamilyNote(
        id = d.id,
        title = d.getString("title").orEmpty(),
        emoji = d.getString("emoji") ?: "📌",
        date = d.getString("date")?.let(LocalDate::parse),
        weekday = d.getLong("weekday")?.let { DayOfWeek.of(it.toInt()) },
        skipDates = (d.get("skipDates") as? List<*>).orEmpty()
            .mapNotNull { (it as? String)?.let(LocalDate::parse) }.toSet(),
        addedBy = d.getString("addedBy"),
    )

    suspend fun add(title: String, emoji: String, day: LocalDate, weekly: Boolean, addedBy: String?) {
        notes.add(
            mapOf(
                "title" to title.trim(),
                "emoji" to emoji,
                "date" to if (weekly) null else day.toString(),
                "weekday" to if (weekly) day.dayOfWeek.value else null,
                "skipDates" to emptyList<String>(),
                "addedBy" to addedBy,
                "createdAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    /**
     * Move one occurrence of a note. A one-off note just changes day.
     * For a weekly note, only this week moves: it is skipped on [from] and a one-off copy goes on [to].
     */
    suspend fun moveOccurrence(note: FamilyNote, from: LocalDate, to: LocalDate) {
        if (!note.repeatsWeekly) {
            notes.document(note.id).update("date", to.toString()).await()
            return
        }
        val batch = Firebase.firestore.batch()
        batch.update(notes.document(note.id), "skipDates", FieldValue.arrayUnion(from.toString()))
        batch.set(
            notes.document(),
            mapOf("title" to note.title, "emoji" to note.emoji, "date" to to.toString(), "weekday" to null,
                "skipDates" to emptyList<String>(), "addedBy" to note.addedBy),
        )
        batch.commit().await()
    }

    /** Change which weekday a repeating note falls on, for every week. */
    suspend fun changeWeekday(note: FamilyNote, weekday: DayOfWeek) {
        notes.document(note.id).update("weekday", weekday.value).await()
    }

    /** Remove one occurrence of a weekly note, or the whole one-off note. */
    suspend fun deleteOccurrence(note: FamilyNote, day: LocalDate) {
        if (note.repeatsWeekly) {
            notes.document(note.id).update("skipDates", FieldValue.arrayUnion(day.toString())).await()
        } else delete(note)
    }

    suspend fun delete(note: FamilyNote) {
        notes.document(note.id).delete().await()
    }
}
