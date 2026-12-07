package com.gelder.familyapp.ui.schedule

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gelder.familyapp.ui.theme.Blush
import com.gelder.familyapp.ui.theme.Ink
import com.gelder.familyapp.ui.theme.Lavender
import com.gelder.familyapp.ui.theme.Mint
import com.gelder.familyapp.ui.theme.Sky
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

/**
 * First-run step shown after sign-in while no family calendar has been picked yet.
 * The choice is saved for the whole family, so only the first person needs to do it.
 */
@Composable
fun WelcomeSetupScreen(vm: ScheduleViewModel, onSkip: () -> Unit) {
    val user = Firebase.auth.currentUser
    Box(
        Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Lavender, Blush, Sky, Mint))).padding(28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.clip(RoundedCornerShape(32.dp)).background(Color.White.copy(alpha = 0.85f)).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("📅", fontSize = 48.sp)
            Text(
                "Hi ${user?.displayName?.substringBefore(' ') ?: "there"}!",
                style = MaterialTheme.typography.headlineLarge, color = Ink,
            )
            Text(
                "Which Google Calendar is the family's main calendar?",
                style = MaterialTheme.typography.titleMedium, color = Ink, textAlign = TextAlign.Center,
            )
            Text(
                "You're signed in as ${user?.email ?: "your Google account"}. We'll show the calendars that account can edit. " +
                    "Whatever you pick is used by everyone in the family, and you can change it later in Settings.",
                color = Ink.copy(alpha = 0.7f), textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = vm::connectCalendar,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp),
            ) { Text("Choose family calendar", fontWeight = FontWeight.Bold) }
            TextButton(onClick = onSkip) { Text("Skip for now") }
        }
    }
}

/** Settings: who you're signed in as, the family calendar (changeable) and sign out. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(vm: ScheduleViewModel, onDismiss: () -> Unit, onSignOut: () -> Unit) {
    val cal by vm.familyCalendar.collectAsState()
    val user = Firebase.auth.currentUser
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Settings", style = MaterialTheme.typography.titleLarge)

            SectionLabel("Signed in as")
            Text(user?.displayName ?: "", style = MaterialTheme.typography.titleMedium)
            Muted(user?.email ?: "")

            Spacer(Modifier.height(4.dp))
            SectionLabel("Family calendar")
            if (cal?.id == null) {
                Muted("Not chosen yet")
            } else {
                Text(cal?.name ?: cal?.id ?: "", style = MaterialTheme.typography.titleMedium)
                cal?.chosenBy?.let { Muted("Chosen by $it · used by everyone") }
            }
            OutlinedButton(onClick = { vm.connectCalendar(); onDismiss() }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Text(if (cal?.id == null) "Choose family calendar" else "Change family calendar")
            }

            Spacer(Modifier.height(4.dp))
            TextButton(onClick = { onSignOut(); onDismiss() }, Modifier.fillMaxWidth()) {
                Text("Sign out", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
