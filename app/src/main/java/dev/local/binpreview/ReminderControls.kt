package dev.local.binpreview

import android.Manifest
import android.app.TimePickerDialog
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import java.time.Instant
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ControlInk = Color(0xFF193732)
private val ControlMuted = Color(0xFF60736D)
private val ControlTeal = Color(0xFF0B5048)
private val TimeFormat = DateTimeFormatter.ofPattern("HH:mm", Locale.UK)
private val PreviewFormat = DateTimeFormatter.ofPattern("EEEE d MMMM 'around' HH:mm", Locale.UK)

@Composable
internal fun ReminderControls(days: List<CollectionDay>, hasAddress: Boolean) {
    val context = LocalContext.current
    val prefs = remember(context) { binPrefs(context) }
    var enabled by remember { mutableStateOf(prefs.getBoolean("reminderEnabled", false)) }
    var minute by remember { mutableStateOf(prefs.getInt("reminderMinute", 1140)) }
    var notificationsAllowed by remember { mutableStateOf(Reminders.allowed(context)) }
    var attemptedPermission by remember { mutableStateOf(prefs.getBoolean("notificationPermissionRequested", false)) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var pendingTest by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingEnable by rememberSaveable { mutableStateOf(false) }
    val time = LocalTime.of(minute / 60, minute % 60)
    val visibleBins = days.any { it.bins.isNotEmpty() }

    fun refreshPermission() {
        notificationsAllowed = Reminders.allowed(context)
        Reminders.sync(context)
    }

    fun postTest(kind: String) {
        feedback = if (kind == "delayed") {
            if (Reminders.scheduleTest(context)) "Test due in about 10 seconds. Android may delay it."
            else "Could not schedule the test notification."
        } else {
            if (Reminders.sendTest(context)) "Test notification sent." else "Could not send the test notification."
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        refreshPermission()
        if (pendingEnable) {
            if (granted && notificationsAllowed) {
                enabled = true
                prefs.edit().putBoolean("reminderEnabled", true).apply()
                Reminders.sync(context)
            } else feedback = "Allow notifications in app settings to turn on reminders."
            pendingEnable = false
        }
        if (BuildConfig.DEBUG && granted && notificationsAllowed) pendingTest?.let { postTest(it) }
        pendingTest = null
    }

    fun runTest(kind: String) {
        feedback = null
        if (Build.VERSION.SDK_INT >= 33 && !hasPostPermission(context)) {
            pendingTest = kind
            attemptedPermission = true
            prefs.edit().putBoolean("notificationPermissionRequested", true).apply()
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else if (!notificationsAllowed) {
            attemptedPermission = true
            feedback = "Allow notifications in app settings, then try again."
        } else {
            postTest(kind)
        }
    }

    LifecycleResumeEffect(Unit) {
        refreshPermission()
        onPauseOrDispose { }
    }

    fun saveEnabled(value: Boolean) {
        if (value && hasAddress && Build.VERSION.SDK_INT >= 33 && !hasPostPermission(context)) {
            pendingEnable = true
            attemptedPermission = true
            prefs.edit().putBoolean("notificationPermissionRequested", true).apply()
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        if (value && hasAddress && !notificationsAllowed) {
            attemptedPermission = true
            feedback = "Allow notifications in app settings, then turn reminders on again."
            return
        }
        enabled = value
        prefs.edit().putBoolean("reminderEnabled", value).apply()
        Reminders.sync(context)
    }

    val preview = nextReminder(days, Instant.now(), time)
    Column(Modifier.fillMaxWidth()) {
        Text("Evening reminder", color = ControlInk, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(9.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.White).padding(15.dp)) {
            Row(Modifier.fillMaxWidth().toggleable(value = enabled && hasAddress, enabled = hasAddress, role = Role.Switch, onValueChange = { saveEnabled(it) }), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Remind me before collection", color = ControlInk, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    Text(if (!hasAddress) "Choose an address to enable reminders" else if (enabled) "On" else "Off", color = ControlMuted, style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = enabled && hasAddress, enabled = hasAddress, onCheckedChange = null)
            }
            Spacer(Modifier.height(7.dp))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(Color(0xFFF3F6F1))
                .clickable {
                    TimePickerDialog(context, { _, hour, minuteOfHour ->
                        minute = hour * 60 + minuteOfHour
                        prefs.edit().putInt("reminderMinute", minute).apply()
                        Reminders.sync(context)
                    }, time.hour, time.minute, true).show()
                }.padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Reminder time · UK time", color = ControlInk, style = MaterialTheme.typography.bodyMedium)
                Text(time.format(TimeFormat), color = ControlTeal, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(9.dp))
            Text(
                text = if (preview == null) "No upcoming visible collection." else if (hasAddress) "Next reminder · ${preview.at.atZone(London).format(PreviewFormat)}" else "Example only · ${preview.at.atZone(London).format(PreviewFormat)}",
                color = ControlMuted, style = MaterialTheme.typography.bodySmall
            )
            Text(if (hasAddress) "Android may deliver reminders later to save battery." else "Sample dates never send automatic reminders.", color = ControlMuted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 3.dp))
        }
        if (BuildConfig.DEBUG) {
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val padding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
                Button(onClick = { runTest("immediate") }, enabled = visibleBins, modifier = Modifier.weight(0.75f), contentPadding = padding, shape = RoundedCornerShape(14.dp)) { Text("Test now") }
                Button(onClick = { runTest("delayed") }, enabled = visibleBins, modifier = Modifier.weight(1.25f), contentPadding = padding, shape = RoundedCornerShape(14.dp)) { Text("Test in background") }
            }
            if (!visibleBins) Text("Choose at least one bin type to send a test.", color = ControlMuted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
        }
        if (!notificationsAllowed && attemptedPermission) {
            Text("Notifications are not allowed for this app.", color = ControlMuted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 5.dp))
            Text("Open notification settings", color = ControlTeal, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable {
                    context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
                }.padding(vertical = 6.dp))
        }
        feedback?.let { Text(it, color = ControlTeal, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 5.dp)) }
        Spacer(Modifier.height(18.dp))
        Button(onClick = {
            val manager = AppWidgetManager.getInstance(context)
            if (manager.isRequestPinAppWidgetSupported && manager.requestPinAppWidget(ComponentName(context, BinWidget::class.java), null, null)) {
                feedback = "Widget request sent to your home screen."
            } else {
                feedback = "Touch and hold your home screen, choose Widgets, then Bromley Bins."
            }
        }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
            Text("Add home screen widget")
        }
    }
}

private fun hasPostPermission(context: android.content.Context): Boolean = Build.VERSION.SDK_INT < 33 ||
    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
