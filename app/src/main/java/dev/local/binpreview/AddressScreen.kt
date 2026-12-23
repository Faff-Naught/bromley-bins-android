package dev.local.binpreview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp

private val AddressInk = Color(0xFF193732)
private val AddressMuted = Color(0xFF60736D)
private val AddressTeal = Color(0xFF0B5048)
private val AddressCream = Color(0xFFF7F8F3)

@Composable
fun AddressScreen(
    state: AddressState,
    onPostcode: (String) -> Unit,
    onSearch: () -> Unit,
    onChoose: (CouncilAddress) -> Unit,
    onBack: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    var filter by remember(state.postcode) { mutableStateOf("") }
    var pendingAddress by remember { mutableStateOf<CouncilAddress?>(null) }
    val canSearch = state.postcode.isNotBlank()
    val visibleResults = if (filter.isBlank()) state.results else state.results.filter {
        it.label.contains(filter.trim(), ignoreCase = true)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(AddressCream).padding(horizontal = 22.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        item {
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(onClick = onBack, modifier = Modifier.size(48.dp), shape = CircleShape, color = Color.White, contentColor = AddressTeal) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", modifier = Modifier.size(24.dp))
                    }
                }
                Spacer(Modifier.width(14.dp))
                Text("Find your address", color = AddressInk, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
        }
        item {
            OutlinedTextField(
                value = state.postcode,
                onValueChange = onPostcode,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("BR3 1AG") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { if (canSearch) { focusManager.clearFocus(); filter = ""; onSearch() } }),
                label = { Text("Postcode") },
            )
            Spacer(Modifier.height(6.dp))
            if (state.results.isEmpty()) {
                Text("Your postcode goes to Bromley Council to find matching addresses. You can review the details before saving one.", color = AddressMuted, style = MaterialTheme.typography.bodyMedium)
                PrivacyPolicyLink()
            }
            Spacer(Modifier.height(8.dp))
            Button(onClick = { focusManager.clearFocus(); filter = ""; onSearch() }, enabled = canSearch && !state.loading, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Text(if (state.loading) "Searching…" else "Find addresses", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 4.dp))
            }
            Spacer(Modifier.height(14.dp))
        }
        if (state.loading) item {
            Row(Modifier.fillMaxWidth().padding(vertical = 18.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(color = AddressTeal, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(12.dp))
                Text("Searching Bromley Council…", color = AddressMuted, style = MaterialTheme.typography.bodyLarge)
            }
        } else if (state.error != null) item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.White).padding(18.dp)) {
                Text(state.error, color = AddressInk, style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(12.dp))
                Button(onClick = { focusManager.clearFocus(); filter = ""; onSearch() }, enabled = canSearch, shape = RoundedCornerShape(14.dp)) { Text("Try again") }
            }
        } else if (state.results.isNotEmpty()) item {
            Text("Choose your address (${state.results.size})", color = AddressInk, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("You’ll be asked before the app shares a property ID with Sky No Limit for collection updates.", color = AddressMuted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp, bottom = 10.dp))
            if (state.results.size > 10) {
                OutlinedTextField(value = filter, onValueChange = { filter = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Filter addresses") }, singleLine = true, shape = RoundedCornerShape(14.dp), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }))
                Spacer(Modifier.height(8.dp))
            }
        }
        if (!state.loading && state.error == null && state.results.isNotEmpty()) {
            if (visibleResults.isEmpty()) item {
                Text("No addresses match that filter.", color = AddressMuted, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(vertical = 18.dp))
            }
            items(visibleResults, key = { it.propertyId }) { address ->
                Surface(onClick = { focusManager.clearFocus(); pendingAddress = address }, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), shape = RoundedCornerShape(16.dp), color = Color.White) {
                    Row(Modifier.padding(horizontal = 15.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(address.label, color = AddressInk, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(10.dp))
                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = AddressTeal, modifier = Modifier.size(22.dp))
                    }
                }
            }
        }
    }
    pendingAddress?.let { address ->
        AlertDialog(
            onDismissRequest = { pendingAddress = null },
            title = { Text("Get collection dates?") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(address.label, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 10.dp))
                    Text("Bromley Bins will save this address on your device and send its council property ID to Michael Wagstaff’s Sky No Limit service. The ID identifies the property. We check your dates now and in the background about every six hours. You can stop these checks by forgetting the address in Settings.")
                    PrivacyPolicyLink()
                }
            },
            confirmButton = {
                TextButton(onClick = { pendingAddress = null; onChoose(address) }) { Text("Agree and get dates") }
            },
            dismissButton = {
                TextButton(onClick = { pendingAddress = null }) { Text("Cancel") }
            }
        )
    }
}
