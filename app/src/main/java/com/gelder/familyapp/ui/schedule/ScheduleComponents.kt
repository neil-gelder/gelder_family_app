package com.gelder.familyapp.ui.schedule

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gelder.familyapp.auth.CalendarAuth
import com.gelder.familyapp.data.CalendarEvent
import com.gelder.familyapp.data.FamilyNote
import com.gelder.familyapp.ui.theme.Blush
import com.gelder.familyapp.ui.theme.Butter
import com.gelder.familyapp.ui.theme.Ink
import com.gelder.familyapp.ui.theme.Lavender
import com.gelder.familyapp.ui.theme.Lilac
import com.gelder.familyapp.ui.theme.Mint
import com.gelder.familyapp.ui.theme.Peach
import com.gelder.familyapp.ui.theme.Sky
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

val NoteColors = listOf(Peach, Mint, Blush, Sky, Butter, Lilac)
val NoteEmojis = listOf("📌", "🏃", "🎒", "🎨", "⚽", "🎵", "📚", "🧺", "🎂", "🦷", "🚌", "⭐")
private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")

fun DayOfWeek.short(): String = getDisplayName(TextStyle.SHORT, Locale.getDefault())
fun DayOfWeek.full(): String = getDisplayName(TextStyle.FULL, Locale.getDefault())

/** Launches Google's "allow calendar access" screen when the view model asks for it. */
@Composable
fun CalendarConsentHandler(vm: ScheduleViewModel) {
    val pending by vm.consentNeeded.collectAsState()
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { res ->
        val token = if (res.resultCode == Activity.RESULT_OK) {
            runCatching { CalendarAuth.tokenFromConsent(context, res.data) }.getOrNull()
        } else null
        vm.onConsentResult(token)
    }
    LaunchedEffect(pending) {
        pending?.let { launcher.launch(IntentSenderRequest.Builder(it.intentSender).build()) }
    }
}

/** The list of notes and appointments for one day. */
@Composable
fun DayAgenda(
    day: LocalDate,
    notes: List<FamilyNote>,
    events: List<CalendarEvent>,
    calendarReady: Boolean,
    onConnectCalendar: () -> Unit,
    connecting: Boolean = false,
    status: String? = null,
    onNoteClick: (FamilyNote) -> Unit,
    onEventClick: (CalendarEvent) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionLabel("Remember")
        if (notes.isEmpty()) Muted("Nothing to remember today")
        FlowRow2 {
            notes.forEach { n -> NoteChip(n, NoteColors[(n.title.hashCode() and 0x7fffffff) % NoteColors.size]) { onNoteClick(n) } }
        }
        Spacer(Modifier.height(6.dp))
        SectionLabel("Appointments")
        if (!calendarReady) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Sky.copy(alpha = 0.6f)).padding(18.dp)
            ) {
                Text("Connect the family Google Calendar", style = MaterialTheme.typography.titleMedium, color = Ink)
                Spacer(Modifier.height(4.dp))
                Text("See and add the important stuff everyone shares.", color = Ink.copy(alpha = 0.7f))
                Spacer(Modifier.height(12.dp))
                Button(onClick = onConnectCalendar, enabled = !connecting, shape = RoundedCornerShape(14.dp)) {
                    Text(if (connecting) "Connecting…" else "Connect")
                }
                if (status != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(status, color = Ink.copy(alpha = 0.8f), style = MaterialTheme.typography.labelLarge)
                }
            }
        } else if (events.isEmpty()) {
            Muted("No appointments")
        } else {
            events.sortedWith(compareBy(nullsFirst<LocalTime>()) { it.start }).forEach { EventCard(it) { onEventClick(it) } }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowRow2(content: @Composable () -> Unit) =
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }

@Composable
fun SectionLabel(text: String) =
    Text(text.uppercase(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 1.2.sp)

@Composable
fun Muted(text: String) = Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))

@Composable
fun NoteChip(note: FamilyNote, color: Color, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(18.dp)).background(color).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(note.emoji, fontSize = 18.sp)
        Spacer(Modifier.width(8.dp))
        Text(note.title, color = Ink, fontWeight = FontWeight.SemiBold)
        if (note.repeatsWeekly) Text("  ↻", color = Ink.copy(alpha = 0.5f))
    }
}

@Composable
fun EventCard(event: CalendarEvent, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Lavender.copy(alpha = 0.45f))
            .clickable(onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.widthIn(min = 64.dp).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.8f)).padding(horizontal = 10.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(event.start?.format(timeFmt) ?: "All day", style = MaterialTheme.typography.labelLarge, color = Ink)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(event.title, style = MaterialTheme.typography.titleMedium, color = Ink)
            val sub = listOfNotNull(
                event.end?.let { "until ${it.format(timeFmt)}" },
                event.location,
            ).joinToString(" · ")
            if (sub.isNotBlank()) Row(verticalAlignment = Alignment.CenterVertically) {
                if (event.location != null) Icon(Icons.Rounded.Place, null, Modifier.size(14.dp), tint = Ink.copy(alpha = 0.6f))
                Text(sub, color = Ink.copy(alpha = 0.6f), style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp))
            }
        }
        Icon(Icons.Rounded.Event, null, tint = Ink.copy(alpha = 0.4f))
    }
}

// ---------- Sheets and dialogs ----------

private fun longDate(d: LocalDate) =
    "${d.dayOfWeek.full()} ${d.dayOfMonth} ${d.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())} ${d.year}"

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddSheet(
    day: LocalDate,
    calendarReady: Boolean,
    onDismiss: () -> Unit,
    onAddNote: (title: String, emoji: String, weekly: Boolean) -> Unit,
    onSaveEvent: (title: String, date: LocalDate, start: LocalTime?, end: LocalTime?, location: String?, notes: String?, lastDay: LocalDate) -> Unit,
    /** When set, the sheet edits this appointment instead of adding a new item. */
    editing: CalendarEvent? = null,
) {
    var kind by remember { mutableStateOf(if (editing != null) 1 else 0) } // 0 note, 1 appointment
    var title by remember { mutableStateOf(editing?.title ?: "") }
    var eventDate by remember { mutableStateOf(editing?.date ?: day) }
    var lastDay by remember { mutableStateOf(editing?.endDate ?: editing?.date ?: day) }
    var notes by remember { mutableStateOf(editing?.description ?: "") }
    var pickingDate by remember { mutableStateOf(false) }
    var pickingLastDay by remember { mutableStateOf(false) }
    var emoji by remember { mutableStateOf(NoteEmojis.first()) }
    var weekly by remember { mutableStateOf(false) }
    var allDay by remember { mutableStateOf(editing != null && editing.start == null) }
    var start by remember { mutableStateOf(editing?.start ?: LocalTime.of(9, 0)) }
    var end by remember { mutableStateOf(editing?.end ?: (editing?.start?.plusHours(1) ?: LocalTime.of(10, 0))) }
    var location by remember { mutableStateOf(editing?.location ?: "") }
    var pickingTime by remember { mutableStateOf<Int?>(null) } // 0 start, 1 end

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                if (editing != null) "Edit appointment"
                else "Add for ${day.dayOfWeek.full()} ${day.dayOfMonth} ${day.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())}",
                style = MaterialTheme.typography.titleLarge,
            )
            if (editing == null) SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf("Note to remember", "Appointment").forEachIndexed { i, label ->
                    SegmentedButton(selected = kind == i, onClick = { kind = i }, shape = SegmentedButtonDefaults.itemShape(i, 2)) { Text(label) }
                }
            }
            OutlinedTextField(
                value = title, onValueChange = { title = it },
                label = { Text(if (kind == 0) "e.g. PE day" else "e.g. Dentist") },
                singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth(),
            )
            if (kind == 0) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NoteEmojis.forEach { e ->
                        Box(
                            Modifier.size(42.dp).clip(CircleShape)
                                .background(if (e == emoji) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                .clickable { emoji = e },
                            contentAlignment = Alignment.Center,
                        ) { Text(e, fontSize = 20.sp) }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Repeat every ${day.dayOfWeek.full()}", style = MaterialTheme.typography.titleMedium)
                        Muted("Great for PE day, clubs and bin day")
                    }
                    Switch(checked = weekly, onCheckedChange = { weekly = it })
                }
            } else {
                if (!calendarReady) Muted("Connect the family Google Calendar first, from the Today tab.")
                OutlinedButton(onClick = { pickingDate = true }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                    Text((if (allDay) "From " else "") + longDate(eventDate))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("All day", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    Switch(checked = allDay, onCheckedChange = { allDay = it })
                }
                if (allDay) OutlinedButton(onClick = { pickingLastDay = true }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                    val days = ChronoUnit.DAYS.between(eventDate, lastDay) + 1
                    Text("Until ${longDate(lastDay)}" + if (days > 1) "  ($days days)" else "  (just this day)")
                }
                if (!allDay) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { pickingTime = 0 }, Modifier.weight(1f)) { Text("Start ${start.format(timeFmt)}") }
                    OutlinedButton(onClick = { pickingTime = 1 }, Modifier.weight(1f)) { Text("End ${end.format(timeFmt)}") }
                }
                PlaceField(location) { location = it }
                OutlinedTextField(
                    value = notes, onValueChange = { notes = it }, label = { Text("Notes (optional)") },
                    minLines = 2, maxLines = 5, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth(),
                )
            }
            Button(
                onClick = {
                    if (kind == 0) onAddNote(title, emoji, weekly)
                    else onSaveEvent(
                        title, eventDate, if (allDay) null else start, if (allDay) null else end,
                        location.ifBlank { null }, notes.ifBlank { null }, if (allDay) lastDay else eventDate,
                    )
                    onDismiss()
                },
                enabled = title.isNotBlank() && (kind == 0 || calendarReady),
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text(
                    when {
                        editing != null -> "Save changes"
                        kind == 0 -> "Add note"
                        else -> "Add to family calendar"
                    },
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }

    if (pickingDate) DatePickDialog(eventDate, confirmLabel = "Choose", onDismiss = { pickingDate = false }) {
        // Keep the length of a multi-day event when its start moves.
        lastDay = it.plusDays(ChronoUnit.DAYS.between(eventDate, lastDay).coerceAtLeast(0))
        eventDate = it; pickingDate = false
    }
    if (pickingLastDay) DatePickDialog(lastDay, confirmLabel = "Choose", onDismiss = { pickingLastDay = false }) {
        lastDay = maxOf(it, eventDate); pickingLastDay = false
    }

    pickingTime?.let { which ->
        TimePickDialog(
            initial = if (which == 0) start else end,
            onDismiss = { pickingTime = null },
            onPick = {
                if (which == 0) { start = it; if (!end.isAfter(it)) end = it.plusHours(1) } else end = it
                pickingTime = null
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickDialog(initial: LocalTime, onDismiss: () -> Unit, onPick: (LocalTime) -> Unit) {
    val state = rememberTimePickerState(initial.hour, initial.minute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = { onPick(LocalTime.of(state.hour, state.minute)) }) { Text("OK") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        text = { TimePicker(state) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickDialog(initial: LocalDate, onDismiss: () -> Unit, confirmLabel: String = "Move here", onPick: (LocalDate) -> Unit) {
    val state = rememberDatePickerState(initialSelectedDateMillis = initial.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli())
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
            }) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    ) { DatePicker(state) }
}

/** What you can do with a note: move it, change its repeat day, or delete it. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NoteActionsSheet(
    note: FamilyNote,
    day: LocalDate,
    onDismiss: () -> Unit,
    onMove: (LocalDate) -> Unit,
    onChangeWeekday: (DayOfWeek) -> Unit,
    onDeleteOnce: () -> Unit,
    onDeleteAll: () -> Unit,
) {
    var picking by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("${note.emoji}  ${note.title}", style = MaterialTheme.typography.titleLarge)
            note.addedBy?.let { Muted("Added by $it") }
            Button(onClick = { picking = true }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Text(if (note.repeatsWeekly) "Move just this week" else "Move to another day")
            }
            if (note.repeatsWeekly) {
                Text("Repeats every", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DayOfWeek.values().forEach { d ->
                        FilterChip(selected = note.weekday == d, onClick = { onChangeWeekday(d); onDismiss() }, label = { Text(d.short()) })
                    }
                }
                OutlinedButton(onClick = { onDeleteOnce(); onDismiss() }, Modifier.fillMaxWidth()) { Text("Skip this week") }
                TextButton(onClick = { onDeleteAll(); onDismiss() }, Modifier.fillMaxWidth()) { Text("Delete every week", color = MaterialTheme.colorScheme.error) }
            } else {
                TextButton(onClick = { onDeleteAll(); onDismiss() }, Modifier.fillMaxWidth()) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            }
        }
    }
    if (picking) DatePickDialog(day, onDismiss = { picking = false }) { onMove(it); picking = false; onDismiss() }
}

@Composable
fun EventActionsDialog(event: CalendarEvent, onDismiss: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(event.title) },
        text = {
            Column {
                Text(listOfNotNull(
                    event.start?.let { s -> "${s.format(timeFmt)}${event.end?.let { " to ${it.format(timeFmt)}" } ?: ""}" }
                        ?: if (event.endDate.isAfter(event.date)) "All day, ${longDate(event.date)} to ${longDate(event.endDate)}" else "All day",
                    event.location,
                    event.description,
                ).joinToString("\n"))
                if (!event.location.isNullOrBlank()) DirectionsRow(event.location!!)
            }
        },
        confirmButton = {
            Row {
                TextButton(onClick = onDismiss) { Text("Close") }
                TextButton(onClick = { onEdit(); onDismiss() }) { Text("Edit", fontWeight = FontWeight.Bold) }
            }
        },
        dismissButton = { TextButton(onClick = { onDelete(); onDismiss() }) { Text("Delete", color = MaterialTheme.colorScheme.error) } },
    )
}

/** Pick which Google calendar is the family one. */
@Composable
fun CalendarChooserDialog(vm: ScheduleViewModel) {
    val calendars by vm.calendars.collectAsState()
    if (calendars.isEmpty()) return
    AlertDialog(
        onDismissRequest = { vm.calendars.value = emptyList() },
        title = { Text("Which is the family calendar?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                calendars.forEach { c ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { vm.chooseCalendar(c) }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(14.dp).clip(CircleShape).background(
                            c.color?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull() } ?: Lavender))
                        Spacer(Modifier.width(12.dp))
                        Text(c.name)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { vm.calendars.value = emptyList() }) { Text("Cancel") } },
    )
}
