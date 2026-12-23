package dev.local.binpreview

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextDecoration

private const val PrivacyPolicyUrl = "https://faffnaught.com/bromley-bins/privacy/"

@Composable
internal fun PrivacyPolicyLink() {
    val uriHandler = LocalUriHandler.current
    val showFallback = remember { mutableStateOf(false) }

    TextButton(onClick = {
        try {
            uriHandler.openUri(PrivacyPolicyUrl)
        } catch (_: IllegalArgumentException) {
            showFallback.value = true
        }
    }) {
        Text("Privacy policy", textDecoration = TextDecoration.Underline)
    }
    if (showFallback.value) {
        Text(PrivacyPolicyUrl, color = Color(0xFF0B5048))
    }
}
