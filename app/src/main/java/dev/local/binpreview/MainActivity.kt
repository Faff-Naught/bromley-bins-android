package dev.local.binpreview

import android.content.SharedPreferences
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.core.content.edit
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime

private val Cream = Color(0xFFF7F8F3)
private val Petrol = Color(0xFF0B5048)
internal const val SAMPLE_CHOSEN = "sample_chosen"

class MainActivity : ComponentActivity() {
    private val addressLookup by viewModels<AddressViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        bars.isAppearanceLightStatusBars = true
        bars.isAppearanceLightNavigationBars = true
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Petrol, background = Cream, surface = Cream)) {
                Surface(Modifier.fillMaxSize().safeDrawingPadding(), color = Cream) {
                    BinPreviewApp(addressLookup)
                }
            }
        }
    }
}

@Composable
private fun BinPreviewApp(addressLookup: AddressViewModel) {
    val context = LocalContext.current
    val prefs = remember(context) { binPrefs(context) }
    var address by remember { mutableStateOf(prefs.savedAddress()) }
    var connected by remember { mutableStateOf(prefs.connectedId() != null) }
    var askToConnect by rememberSaveable { mutableStateOf(address != null && !connected) }
    var checks by remember { mutableStateOf(0) }
    var manualChecks by remember(address) { mutableStateOf(0) }
    var completedChecks by remember(address) { mutableStateOf(0) }
    var loading by remember(address, connected) { mutableStateOf(connected) }
    var schedule by remember(address, connected) { mutableStateOf(liveSchedule(context)) }
    var failure by remember(address, connected) { mutableStateOf(prefs.getString(FAILURE, null)) }
    var findingAddress by rememberSaveable { mutableStateOf(false) }
    var showWelcome by rememberSaveable { mutableStateOf(shouldShowWelcome(address, prefs.getBoolean(SAMPLE_CHOSEN, false))) }
    var hidden by remember { mutableStateOf(hiddenBins(context)) }
    var settings by rememberSaveable { mutableStateOf(false) }
    var today by remember { mutableStateOf(LocalDate.now(London)) }
    val rawDays = if (address == null) DemoScheduleSource.load(today) else schedule?.days.orEmpty()
    val days = visibleSchedule(rawDays, today, hidden)

    LifecycleResumeEffect(Unit) {
        today = LocalDate.now(London)
        checks++
        onPauseOrDispose { }
    }

    DisposableEffect(prefs, address, connected) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == CACHE || key == FAILURE || key == CHECKED) {
                schedule = liveSchedule(context)
                failure = prefs.getString(FAILURE, null)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    LaunchedEffect(connected, address) {
        ScheduleWorker.configure(context, connected)
    }

    LaunchedEffect(connected, address, today, checks, manualChecks) {
        if (!connected || checks == 0) return@LaunchedEffect
        val force = manualChecks != completedChecks
        loading = true
        try {
            refreshSchedule(context, force)
            completedChecks = manualChecks
        } finally {
            loading = false
        }
    }

    LaunchedEffect(today, hidden, address, connected) {
        BinWidget.refresh(context)
        Reminders.sync(context)
    }

    LaunchedEffect(Unit) {
        while (true) {
            val now = ZonedDateTime.now(London)
            val midnight = now.toLocalDate().plusDays(1).atStartOfDay(London)
            delay(Duration.between(now, midnight).toMillis().coerceAtLeast(1L))
            today = LocalDate.now(London)
        }
    }

    fun closeSearch() {
        addressLookup.reset()
        findingAddress = false
    }

    fun selectAddress(selected: CouncilAddress?) {
        prefs.saveAddress(selected)
        address = selected
        connected = selected != null
        askToConnect = false
        settings = false
        if (selected != null) showWelcome = false
    }

    if (askToConnect && address != null && !connected) {
        AlertDialog(
            onDismissRequest = { askToConnect = false },
            title = { Text("Get live collection dates?") },
            text = { Text("To check dates now and in the background about every six hours, Bromley Bins sends the council property ID for your saved address to Michael Wagstaff’s Sky No Limit service. The ID identifies the property. The address label stays on your device.") },
            confirmButton = {
                TextButton(onClick = { selectAddress(address) }) { Text("Get dates") }
            },
            dismissButton = {
                TextButton(onClick = { askToConnect = false }) { Text("Keep offline") }
            }
        )
    }

    BackHandler(enabled = settings || findingAddress) {
        if (findingAddress) closeSearch() else settings = false
    }
    if (showWelcome && address == null && !findingAddress) {
        WelcomeScreen(
            onFindAddress = { findingAddress = true },
            onSample = { prefs.edit { putBoolean(SAMPLE_CHOSEN, true) }; showWelcome = false }
        )
    } else if (findingAddress) {
        val state by addressLookup.state.collectAsStateWithLifecycle()
        AddressScreen(
            state = state,
            onPostcode = addressLookup::edit,
            onSearch = addressLookup::search,
            onChoose = { selected ->
                selectAddress(selected)
                closeSearch()
            },
            onBack = ::closeSearch
        )
    } else if (settings) {
        SettingsScreen(
            address = address,
            onAddress = { findingAddress = true },
            onForget = { selectAddress(null); showWelcome = true },
            hidden = hidden,
            onToggle = { type ->
                hidden = hidden.toMutableSet().also { if (!it.add(type)) it.remove(type) }
                prefs.edit { putStringSet("hidden", hidden.map { it.name }.toSet()) }
            },
            onBack = { settings = false },
            days = days
        )
    } else {
        ScheduleScreen(
            hasAddress = address != null,
            hasUpcoming = rawDays.any { it.date >= today },
            loading = loading,
            error = if (address != null && !connected) "This address is offline. Tap Refresh to connect it." else failure,
            lastUpdated = schedule?.lastUpdated,
            stale = schedule?.let { isOutdated(it, Instant.now()) || failure != null } ?: false,
            onRefresh = { if (connected) manualChecks++ else askToConnect = true },
            onAddress = { if (address == null) findingAddress = true else settings = true },
            days = days,
            today = today,
            onSettings = { settings = true }
        )
    }
}
