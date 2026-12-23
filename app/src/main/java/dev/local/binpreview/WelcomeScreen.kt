package dev.local.binpreview

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

private val WelcomeCream = Color(0xFFF7F8F3)
private val WelcomeInk = Color(0xFF193732)
private val WelcomeMuted = Color(0xFF60736D)

@Composable
fun WelcomeScreen(onFindAddress: () -> Unit, onSample: () -> Unit) {
    Box(Modifier.fillMaxSize().background(WelcomeCream), contentAlignment = Alignment.Center) {
        Column(
            Modifier.widthIn(max = 520.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Bromley Bins", color = WelcomeInk, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(26.dp))
            Image(painterResource(R.drawable.welcome_street), contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().aspectRatio(2f).clip(RoundedCornerShape(24.dp)))
            Spacer(Modifier.height(24.dp))
            Text("Which bins go out next?", color = WelcomeInk, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(10.dp))
            Text("Check collection dates for your home and choose whether to get a reminder the evening before.", color = WelcomeMuted, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            Spacer(Modifier.height(26.dp))
            Button(onClick = onFindAddress, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Text("Find your address", fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 8.dp))
            }
            TextButton(onClick = onSample, modifier = Modifier.fillMaxWidth()) { Text("View sample schedule") }
            Spacer(Modifier.height(16.dp))
            Text("A community app independent of Bromley Council.", color = WelcomeMuted, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
        }
    }
}

internal fun shouldShowWelcome(savedAddress: CouncilAddress?, sampleChosen: Boolean): Boolean = savedAddress == null && !sampleChosen
