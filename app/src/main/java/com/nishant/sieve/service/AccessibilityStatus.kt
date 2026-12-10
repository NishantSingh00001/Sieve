package com.nishant.sieve.service

import android.content.Context
import android.provider.Settings
import android.text.TextUtils

/** Checks whether the user has actually turned the service on in Android
 *  Settings - this app never assumes it's enabled just because it's
 *  installed, and never tries to enable it for the user. */
object AccessibilityStatus {

    fun isEnabled(context: Context): Boolean {
        val expectedComponent = "${context.packageName}/${SieveAccessibilityService::class.java.name}"
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        if (TextUtils.isEmpty(enabledServices)) return false

        return enabledServices.split(':').any { it.equals(expectedComponent, ignoreCase = true) }
    }
}
