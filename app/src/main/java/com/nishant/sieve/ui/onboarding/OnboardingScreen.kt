package com.nishant.sieve.ui.onboarding

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nishant.sieve.R
import com.nishant.sieve.service.AccessibilityStatus

/**
 * The prominent, standalone disclosure the project brief calls for: shown
 * BEFORE the user is sent to Android's accessibility settings, in plain
 * language, naming exactly what is read and why. This is not folded into
 * any general privacy-policy screen.
 */
@Composable
fun OnboardingScreen(onContinue: () -> Unit) {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(AccessibilityStatus.isEnabled(context)) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Before you turn this on", style = MaterialTheme.typography.headlineSmall)

        Text(stringResource(R.string.accessibility_service_description))

        Text(
            "This permission is powerful. Only grant it if you understand and accept what's described above.",
            style = MaterialTheme.typography.bodyMedium
        )

        Button(onClick = {
            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }) {
            Text(if (enabled) "Open accessibility settings" else "Grant accessibility access")
        }

        if (enabled) {
            Text("Sieve's accessibility service is currently ON.", color = MaterialTheme.colorScheme.primary)
        } else {
            Text("Sieve's accessibility service is currently OFF.", color = MaterialTheme.colorScheme.error)
        }

        OutlinedButton(onClick = {
            enabled = AccessibilityStatus.isEnabled(context)
        }) {
            Text("Refresh status")
        }

        Spacer(modifier = Modifier.height(8.dp))

        Button(onClick = onContinue, enabled = true) {
            Text("Continue to settings")
        }
    }
}
