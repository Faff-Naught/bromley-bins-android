package dev.local.binpreview

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Ink = Color(0xFF193732)
private val Muted = Color(0xFF60736D)
private val Teal = Color(0xFF0B5048)
private val Cream = Color(0xFFF7F8F3)
private val Line = Color(0xFFDCE5DC)
private val DateFormat = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.UK)
private val UpdatedFormat = DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.UK).withZone(ZoneId.of("Europe/London"))

@Composable
fun ScheduleScreen(days: List<CollectionDay>, today: LocalDate, hasAddress: Boolean, onAddress: () -> Unit, onSettings: () -> Unit, loading: Boolean, error: String?, lastUpdated: Instant?, stale: Boolean, onRefresh: () -> Unit, hasUpcoming: Boolean) {
    val next = days.firstOrNull()
    Column(Modifier.fillMaxSize().background(Cream).verticalScroll(rememberScrollState()).padding(horizontal = 22.dp)) {
        Spacer(Modifier.height(22.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Bromley Bins", color = Ink, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Surface(onClick = onSettings, modifier = Modifier.size(48.dp), shape = CircleShape, color = Color.White, contentColor = Teal, shadowElevation = 1.dp) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Settings, contentDescription = "Settings", modifier = Modifier.size(24.dp))
                }
            }
        }
        Spacer(Modifier.height(5.dp))
        Row(Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onAddress).padding(vertical = 7.dp, horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = Teal, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (hasAddress) "Address saved" else "Find your address", color = Teal, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            if (hasAddress) {
                Spacer(Modifier.width(7.dp))
                Text("Manage", color = Muted, style = MaterialTheme.typography.labelMedium)
            }
        }
        Spacer(Modifier.height(17.dp))
        if (!hasAddress) {
            SampleBadge()
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    if (lastUpdated != null) Text("Updated ${UpdatedFormat.format(lastUpdated)}", color = Muted, style = MaterialTheme.typography.bodySmall)
                    if (stale) Text("Showing saved schedule. Refresh to check for changes.", color = Muted, style = MaterialTheme.typography.bodySmall)
                    if (loading && lastUpdated != null) Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = Teal, modifier = Modifier.size(12.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(6.dp))
                        Text("Refreshing schedule…", color = Muted, style = MaterialTheme.typography.bodySmall)
                    }
                    if (error != null && lastUpdated != null) Text(error, color = Muted, style = MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick = onRefresh, enabled = !loading) { Text("Refresh") }
            }
        }
        Spacer(Modifier.height(20.dp))
        if (loading && lastUpdated == null) {
            Row(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(color = Teal, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(12.dp))
                Text("Loading schedule…", color = Muted, style = MaterialTheme.typography.bodyLarge)
            }
        } else if (error != null && lastUpdated == null) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.White).padding(18.dp)) {
                Text("Couldn’t update the schedule", color = Ink, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(error, color = Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
                Button(onClick = onRefresh, modifier = Modifier.padding(top = 12.dp)) { Text("Try again") }
            }
        } else if (next == null) {
            EmptySchedule(onSettings, hasUpcoming)
        } else {
            NextCard(day = next, today = today)
            Spacer(Modifier.height(25.dp))
            val futureDays = days.drop(1)
            if (futureDays.isNotEmpty()) {
                Text("Coming up", color = Ink, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 5.dp))
            }
            futureDays.forEachIndexed { index, day ->
                FutureDay(day)
                if (index < futureDays.lastIndex) HorizontalDivider(color = Line, thickness = 1.dp)
            }
            Spacer(Modifier.height(26.dp))
        }
    }
}

@Composable
private fun SampleBadge() {
    Row(Modifier.clip(CircleShape).background(Color(0xFFE4EEE5)).padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(Color(0xFF39836A)))
        Spacer(Modifier.width(8.dp))
        Text("SAMPLE SCHEDULE", color = Teal, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    }
}

@Composable
private fun NextCard(day: CollectionDay, today: LocalDate) {
    val tomorrow = day.date == today.plusDays(1)
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Teal).padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(if (tomorrow) "Tomorrow" else if (day.date == today) "Today" else "Next collection", color = Color(0xFFBDE2CF), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(5.dp))
                Text(day.date.format(DateFormat).replaceFirstChar { it.uppercase(Locale.UK) }, color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(19.dp))
        HorizontalDivider(color = Color.White.copy(alpha = .2f))
        Spacer(Modifier.height(14.dp))
        day.bins.forEachIndexed { i, bin ->
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                BinIllustration(bin, Modifier.size(width = 36.dp, height = 43.dp))
                Spacer(Modifier.width(12.dp))
                Text(bin.label, color = Color.White, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun FutureDay(day: CollectionDay) {
    Row(Modifier.fillMaxWidth().padding(vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.width(72.dp)) {
            Text(day.date.format(DateTimeFormatter.ofPattern("EEE", Locale.UK)).replaceFirstChar { it.uppercase(Locale.UK) }, color = Teal, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Text(day.date.format(DateTimeFormatter.ofPattern("d MMM", Locale.UK)), color = Muted, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            day.bins.forEach { bin ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BinIllustration(bin, Modifier.size(width = 21.dp, height = 26.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(bin.label, color = Ink, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun EmptySchedule(onSettings: () -> Unit, allFiltered: Boolean) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color.White).padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(if (allFiltered) "All bins are hidden" else "No collections listed", color = Ink, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(if (allFiltered) "There are upcoming collections, but your bin settings hide them." else "There are no upcoming collections in the schedule.", color = Muted, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(16.dp))
        Text("Choose bins", color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
            modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(Teal).clickable(onClick = onSettings).padding(horizontal = 18.dp, vertical = 12.dp))
    }
}

@Composable
fun SettingsScreen(hidden: Set<BinType>, onToggle: (BinType) -> Unit, onBack: () -> Unit, days: List<CollectionDay>, address: CouncilAddress?, onAddress: () -> Unit, onForget: () -> Unit) {
    val confirmForget = remember { mutableStateOf(false) }
    val showAbout = rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(Cream).verticalScroll(rememberScrollState()).padding(horizontal = 22.dp)) {
        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(onClick = onBack, shape = CircleShape, color = Color.White, contentColor = Teal) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", modifier = Modifier.padding(12.dp).size(24.dp))
            }
            Spacer(Modifier.width(15.dp))
            Text("Settings", color = Ink, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(20.dp))
        if (address == null) SampleBadge()
        Spacer(Modifier.height(22.dp))
        Text("Your address", color = Ink, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White).padding(14.dp)) {
            if (address == null) {
                Text("No address saved", color = Muted, style = MaterialTheme.typography.bodyMedium)
                Text("Find your address", color = Teal, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp).clickable(onClick = onAddress))
            } else {
                Text(address.label, color = Ink, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Change address", color = Teal, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable(onClick = onAddress))
                    Text("Forget", color = Muted, style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.clickable { confirmForget.value = true })
                }
            }
        }
        Spacer(Modifier.height(22.dp))
        Text("Show these bins", color = Ink, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Pick the collections you want to see in your schedule.", color = Muted, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 6.dp, bottom = 12.dp))
        val availableBins = BinType.values().filter { bin -> bin != BinType.OTHER || bin in hidden || days.any { BinType.OTHER in it.bins } }
        availableBins.forEachIndexed { index, bin ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White)
                .toggleable(value = bin !in hidden, role = Role.Switch, onValueChange = { onToggle(bin) })
                .padding(start = 14.dp, end = 12.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                BinIllustration(bin, Modifier.size(width = 34.dp, height = 40.dp))
                Spacer(Modifier.width(12.dp))
                Text(bin.label, color = Ink, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                Switch(checked = bin !in hidden, onCheckedChange = null)
            }
            if (index < availableBins.lastIndex) Spacer(Modifier.height(9.dp))
        }
        Spacer(Modifier.height(24.dp))
        ReminderControls(days = days, hasAddress = address != null)
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = { showAbout.value = true }, modifier = Modifier.fillMaxWidth()) {
            Text("About & privacy", color = Teal, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(14.dp))
    }
    if (confirmForget.value) {
        AlertDialog(
            onDismissRequest = { confirmForget.value = false },
            title = { Text("Forget this address?") },
            text = { Text("This removes the saved address and dates and stops collection reminders. Your bin filters and preferred time will stay the same.") },
            confirmButton = {
                TextButton(onClick = { confirmForget.value = false; onForget() }) { Text("Forget address") }
            },
            dismissButton = { TextButton(onClick = { confirmForget.value = false }) { Text("Cancel") } }
        )
    }
    if (showAbout.value) {
        AlertDialog(
            onDismissRequest = { showAbout.value = false },
            title = { Text("About & privacy") },
            text = {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    AboutAndPrivacy()
                }
            },
            confirmButton = { TextButton(onClick = { showAbout.value = false }) { Text("Close") } }
        )
    }
}

@Composable
private fun AboutAndPrivacy() {
    val browser = LocalUriHandler.current
    val source = "https://recyclingservices.bromley.gov.uk/waste"
    val showSource = remember { mutableStateOf(false) }
    Text("Bromley Bins is an independent community app. Michael Wagstaff created the original iOS app and runs the schedule service using Bromley Council data.", color = Muted, style = MaterialTheme.typography.bodyMedium)
    TextButton(onClick = {
        try { browser.openUri(source) } catch (_: IllegalArgumentException) { showSource.value = true }
    }) { Text("Check dates on Bromley Council’s website") }
    if (showSource.value) Text(source, style = MaterialTheme.typography.bodySmall, color = Teal)
    Spacer(Modifier.height(12.dp))
    Text("Your privacy", color = Ink, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    Text("Postcode searches go to Bromley Council. When you select an address, the app sends its property ID to Michael’s service to check dates, including during background refreshes. The ID identifies the property.", color = Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
    Text("Choose Forget under Your address to remove your address and dates and stop automatic updates and reminders. Your bin filters and preferred time stay on this device.", color = Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
    PrivacyPolicyLink()
}

@Composable
private fun BinIllustration(bin: BinType, modifier: Modifier = Modifier) {
    val body = when (bin) {
        BinType.FOOD -> Color(0xFFF2A45E)
        BinType.RECYCLING -> Color(0xFF65B9A3)
        BinType.PAPER -> Color(0xFF79A9D2)
        BinType.REFUSE -> Color(0xFF97A2A0)
        BinType.GARDEN -> Color(0xFF9DBB69)
        BinType.OTHER -> Color(0xFFB29BC8)
    }
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val x = w * .17f; val y = h * .2f; val bw = w * .66f; val bh = h * .7f
        drawRoundRect(body, Offset(x, y), Size(bw, bh), CornerRadius(w * .12f))
        drawRoundRect(body.copy(red = (body.red * .82f).coerceAtMost(1f), green = (body.green * .82f).coerceAtMost(1f), blue = (body.blue * .82f).coerceAtMost(1f)), Offset(x - w * .02f, y - h * .1f), Size(bw + w * .04f, h * .13f), CornerRadius(w * .08f))
        drawLine(Color.White.copy(alpha = .7f), Offset(w * .34f, y + h * .16f), Offset(w * .34f, y + bh * .83f), strokeWidth = w * .055f)
        drawCircle(Color(0xFF243B38), w * .075f, Offset(x + bw * .28f, h * .94f))
        drawCircle(Color(0xFF243B38), w * .075f, Offset(x + bw * .74f, h * .94f))
    }
}
