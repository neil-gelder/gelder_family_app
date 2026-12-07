package com.gelder.familyapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.viewmodel.compose.viewModel
import android.Manifest
import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import androidx.compose.ui.platform.LocalContext
import com.gelder.familyapp.auth.AuthRepository
import com.gelder.familyapp.ui.auth.SignInScreen
import com.gelder.familyapp.notify.DailyDigest
import com.gelder.familyapp.ui.schedule.CalendarChooserDialog
import com.gelder.familyapp.ui.schedule.CalendarConsentHandler
import com.gelder.familyapp.ui.schedule.CalendarScreen
import com.gelder.familyapp.ui.schedule.ScheduleViewModel
import com.gelder.familyapp.ui.schedule.TodayScreen
import com.gelder.familyapp.ui.schedule.WelcomeSetupScreen
import com.gelder.familyapp.ui.shopping.ShoppingScreen
import com.gelder.familyapp.ui.theme.FamilyTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val auth = AuthRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        DailyDigest.createChannel(this)
        DailyDigest.schedule(this)
        if (Build.VERSION.SDK_INT >= 33) {
            registerForActivityResult(ActivityResultContracts.RequestPermission()) {}
                .launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent {
            FamilyTheme {
                val userFlow = remember { auth.observeUser() }
                val user by userFlow.collectAsState(initial = auth.currentUser)
                if (user == null) SignInRoute(auth) else HomeRoute(onSignOut = auth::signOut)
            }
        }
    }
}

@Composable
private fun SignInRoute(auth: AuthRepository) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    SignInScreen(loading = loading, error = error) {
        scope.launch {
            loading = true; error = null
            try { auth.signInWithGoogle(context) } catch (e: Exception) { error = e.message ?: "Sign-in failed" }
            loading = false
        }
    }
}

private enum class Tab(val label: String) { Today("Today"), Calendar("Calendar"), Shopping("Shopping") }

@Composable
private fun HomeRoute(onSignOut: () -> Unit) {
    var tab by rememberSaveable { mutableStateOf(Tab.Today) }
    val schedule: ScheduleViewModel = viewModel()
    CalendarConsentHandler(schedule)
    CalendarChooserDialog(schedule)
    val familyCalendar by schedule.familyCalendar.collectAsState()
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("gelders", android.content.Context.MODE_PRIVATE) }
    var setupSkipped by remember { mutableStateOf(prefs.getBoolean("calendar_setup_skipped", false)) }
    if (familyCalendar != null && familyCalendar?.id == null && !setupSkipped) {
        // First run: nobody has picked the family calendar yet.
        WelcomeSetupScreen(schedule, onSkip = {
            prefs.edit().putBoolean("calendar_setup_skipped", true).apply()
            setupSkipped = true
        })
        return
    }
    val snackbar = remember { androidx.compose.material3.SnackbarHostState() }
    val scheduleError by schedule.error.collectAsState()
    androidx.compose.runtime.LaunchedEffect(scheduleError) {
        scheduleError?.let {
            snackbar.showSnackbar(it, withDismissAction = true, duration = androidx.compose.material3.SnackbarDuration.Indefinite)
            schedule.error.value = null
        }
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { androidx.compose.material3.SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = tab == t,
                        onClick = { tab = t },
                        icon = {
                            Icon(
                                painterResource(
                                    when (t) {
                                        Tab.Today -> R.drawable.tab_today
                                        Tab.Calendar -> R.drawable.tab_calendar
                                        Tab.Shopping -> R.drawable.tab_shopping
                                    }
                                ),
                                contentDescription = null,
                                tint = Color.Unspecified,
                                modifier = Modifier.size(26.dp).alpha(if (tab == t) 1f else 0.6f),
                            )
                        },
                        label = { Text(t.label) },
                        colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primaryContainer),
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (tab) {
                Tab.Today -> TodayScreen(schedule, onSignOut = onSignOut)
                Tab.Calendar -> CalendarScreen(schedule)
                Tab.Shopping -> ShoppingScreen(onSignOut = onSignOut)
            }
        }
    }
}
