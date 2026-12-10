package com.gelder.familyapp.ui.schedule

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gelder.familyapp.data.CalendarEvent
import com.gelder.familyapp.data.FamilyNote
import com.gelder.familyapp.ui.theme.Blush
import com.gelder.familyapp.ui.theme.Ink
import com.gelder.familyapp.ui.theme.Lavender
import com.gelder.familyapp.ui.theme.Sky
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun TodayScreen(vm: ScheduleViewModel, onSignOut: () -> Unit) {
    val day by vm.selectedDate.collectAsState()
    val notes by vm.notes.collectAsState()
    val events by vm.events.collectAsState()
    val calendarId by vm.calendarId.collectAsState()
    var adding by remember { mutableStateOf(false) }
    var settings by remember { mutableStateOf(false) }
    var noteAction by remember { mutableStateOf<FamilyNote?>(null) }
    var eventAction by remember { mutableStateOf<CalendarEvent?>(null) }
    var editingEvent by remember { mutableStateOf<CalendarEvent?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { adding = true },
                icon = { Icon(Icons.Rounded.Add, null) },
                text = { Text("Add") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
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
                DayHero(
                    day = day,
                    onPrev = { vm.select(day.minusDays(1)) },
                    onNext = { vm.select(day.plusDays(1)) },
                    onToday = { vm.select(LocalDate.now()) },
                    onRefresh = vm::refreshEvents,
                    onSettings = { settings = true },
                    summary = "${notes.count { it.occursOn(day) }} to remember · ${events[day].orEmpty().size} appointments",
                )
            }
            item { WeekStrip(day, notes, events) { vm.select(it) } }
            item {
                DayAgenda(
                    day = day,
                    notes = notes.filter { it.occursOn(day) },
                    events = events[day].orEmpty(),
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
        day = day,
        calendarReady = calendarId != null,
        onDismiss = { adding = false },
        onAddNote = { t, e, w -> vm.addNote(t, e, day, w) },
        onSaveEvent = { t, d, s, e, l, n, last -> vm.addEvent(t, d, s, e, l, n, last) },
    )
    noteAction?.let { n ->
        NoteActionsSheet(
            note = n, day = day, onDismiss = { noteAction = null },
            onMove = { vm.moveNote(n, day, it) },
            onChangeWeekday = { vm.changeWeekday(n, it) },
            onDeleteOnce = { vm.deleteNoteOccurrence(n, day) },
            onDeleteAll = { vm.deleteNote(n) },
        )
    }
    if (settings) SettingsSheet(vm, onDismiss = { settings = false }, onSignOut = onSignOut)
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
private fun DayHero(
    day: LocalDate, summary: String,
    onPrev: () -> Unit, onNext: () -> Unit, onToday: () -> Unit, onRefresh: () -> Unit, onSettings: () -> Unit,
) {
    val today = LocalDate.now()
    val label = when (day) {
        today -> "Today"
        today.plusDays(1) -> "Tomorrow"
        today.minusDays(1) -> "Yesterday"
        else -> day.dayOfWeek.full()
    }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp))
            .background(Brush.linearGradient(listOf(Lavender, Blush, Sky))).padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${day.dayOfWeek.full()} ${day.dayOfMonth} ${day.month.getDisplayName(TextStyle.FULL, Locale.getDefault())}",
                Modifier.weight(1f), color = Ink.copy(alpha = 0.7f), style = MaterialTheme.typography.labelLarge,
            )
            IconButton(onClick = onRefresh) { Icon(Icons.Rounded.Refresh, "Refresh", tint = Ink) }
            IconButton(onClick = onSettings) { Icon(Icons.Rounded.Settings, "Settings", tint = Ink) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f).clickable(onClick = onToday), style = MaterialTheme.typography.headlineLarge, color = Ink)
            RoundIcon(onPrev) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Previous day", tint = Ink) }
            Spacer(Modifier.size(8.dp))
            RoundIcon(onNext) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Next day", tint = Ink) }
        }
        Spacer(Modifier.height(6.dp))
        Text(summary, color = Ink.copy(alpha = 0.75f))
    }
}

@Composable
private fun RoundIcon(onClick: () -> Unit, content: @Composable () -> Unit) =
    Box(Modifier.size(44.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.7f)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center) { content() }

@Composable
private fun WeekStrip(
    day: LocalDate, notes: List<FamilyNote>, events: Map<LocalDate, List<CalendarEvent>>, onSelect: (LocalDate) -> Unit,
) {
    val monday = day.minusDays((day.dayOfWeek.value - 1).toLong())
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        (0L until 7L).map { monday.plusDays(it) }.forEach { d ->
            val selected = d == day
            val busy = notes.any { it.occursOn(d) } || events[d].orEmpty().isNotEmpty()
            Column(
                Modifier.clip(RoundedCornerShape(18.dp))
                    .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer)
                    .clickable { onSelect(d) }
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                Text(d.dayOfWeek.short().take(2), color = fg.copy(alpha = 0.8f), style = MaterialTheme.typography.labelLarge)
                Text("${d.dayOfMonth}", color = fg, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Box(Modifier.padding(top = 4.dp).size(6.dp).clip(CircleShape)
                    .background(if (busy) (if (selected) Color.White else MaterialTheme.colorScheme.tertiary) else Color.Transparent))
            }
        }
    }
}
