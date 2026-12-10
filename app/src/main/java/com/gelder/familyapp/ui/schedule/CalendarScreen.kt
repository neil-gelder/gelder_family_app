package com.gelder.familyapp.ui.schedule

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gelder.familyapp.data.CalendarEvent
import com.gelder.familyapp.data.FamilyNote
import com.gelder.familyapp.ui.theme.Lavender
import com.gelder.familyapp.ui.theme.Peach
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun CalendarScreen(vm: ScheduleViewModel) {
    val month by vm.month.collectAsState()
    val selected by vm.selectedDate.collectAsState()
    val notes by vm.notes.collectAsState()
    val events by vm.events.collectAsState()
    val calendarId by vm.calendarId.collectAsState()
    var adding by remember { mutableStateOf(false) }
    var noteAction by remember { mutableStateOf<FamilyNote?>(null) }
    var eventAction by remember { mutableStateOf<CalendarEvent?>(null) }
    var editingEvent by remember { mutableStateOf<CalendarEvent?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { adding = true }, icon = { Icon(Icons.Rounded.Add, null) }, text = { Text("Add") },
                containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(20.dp),
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(month.month.getDisplayName(TextStyle.FULL, Locale.getDefault()), style = MaterialTheme.typography.headlineLarge)
                        Text("${month.year}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { vm.month.value = month.minusMonths(1) }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Previous month") }
                    IconButton(onClick = { vm.month.value = month.plusMonths(1) }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Next month") }
                }
            }
            item {
                Column(
                    Modifier.clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.surfaceContainer).padding(10.dp)
                ) {
                    Row(Modifier.fillMaxWidth()) {
                        DayOfWeek.values().forEach {
                            Text(it.short().take(2), Modifier.weight(1f).padding(vertical = 6.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    val first = month.atDay(1)
                    val start = first.minusDays((first.dayOfWeek.value - 1).toLong())
                    val weeks = ((first.dayOfWeek.value - 1) + month.lengthOfMonth() + 6) / 7
                    repeat(weeks) { w ->
                        Row(Modifier.fillMaxWidth()) {
                            repeat(7) { i ->
                                val d = start.plusDays((w * 7 + i).toLong())
                                DayCell(
                                    d, inMonth = d.month == month.month, selected = d == selected,
                                    hasNote = notes.any { it.occursOn(d) }, hasEvent = events[d].orEmpty().isNotEmpty(),
                                    modifier = Modifier.weight(1f),
                                ) { vm.select(d) }
                            }
                        }
                    }
                }
            }
            item {
                Text(
                    "${selected.dayOfWeek.full()} ${selected.dayOfMonth} ${selected.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())}",
                    style = MaterialTheme.typography.titleLarge,
                )
            }
            item {
                DayAgenda(
                    day = selected,
                    notes = notes.filter { it.occursOn(selected) },
                    events = events[selected].orEmpty(),
                    calendarReady = calendarId != null,
                    onConnectCalendar = vm::connectCalendar,
                    connecting = vm.loading.collectAsState().value,
                    status = vm.status.collectAsState().value,
                    onNoteClick = { noteAction = it },
                    onEventClick = { eventAction = it },
                )
            }
        }
    }

    if (adding) AddSheet(
        day = selected, calendarReady = calendarId != null, onDismiss = { adding = false },
        onAddNote = { t, e, w -> vm.addNote(t, e, selected, w) },
        onSaveEvent = { t, d, s, e, l, n, last -> vm.addEvent(t, d, s, e, l, n, last) },
    )
    noteAction?.let { n ->
        NoteActionsSheet(
            note = n, day = selected, onDismiss = { noteAction = null },
            onMove = { vm.moveNote(n, selected, it) },
            onChangeWeekday = { vm.changeWeekday(n, it) },
            onDeleteOnce = { vm.deleteNoteOccurrence(n, selected) },
            onDeleteAll = { vm.deleteNote(n) },
        )
    }
    eventAction?.let { e -> EventActionsDialog(e, onDismiss = { eventAction = null }, onEdit = { editingEvent = e }, onDelete = { vm.deleteEvent(e) }) }
    editingEvent?.let { e ->
        AddSheet(
            day = e.date, calendarReady = calendarId != null, editing = e,
            onDismiss = { editingEvent = null },
            onAddNote = { _, _, _ -> },
            onSaveEvent = { t, d, s, en, l, n, last -> vm.updateEvent(e, t, d, s, en, l, n, last) },
        )
    }
}

@Composable
private fun DayCell(
    day: LocalDate, inMonth: Boolean, selected: Boolean, hasNote: Boolean, hasEvent: Boolean,
    modifier: Modifier, onClick: () -> Unit,
) {
    val isToday = day == LocalDate.now()
    Column(
        modifier.aspectRatio(0.9f).padding(3.dp).clip(RoundedCornerShape(14.dp))
            .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
            .then(if (isToday && !selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp)) else Modifier)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        val fg = when {
            selected -> MaterialTheme.colorScheme.onPrimary
            inMonth -> MaterialTheme.colorScheme.onSurface
            else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
        }
        Text("${day.dayOfMonth}", color = fg, fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Medium)
        Row(Modifier.padding(top = 3.dp)) {
            if (hasEvent) Box(Modifier.size(6.dp).clip(CircleShape).background(if (selected) Color.White else Lavender))
            if (hasEvent && hasNote) Spacer(Modifier.width(3.dp))
            if (hasNote) Box(Modifier.size(6.dp).clip(CircleShape).background(if (selected) Color.White else Peach))
        }
    }
}
