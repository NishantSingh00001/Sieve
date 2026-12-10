package com.nishant.sieve.data

import android.content.Context
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Loads/saves [InterestProfile] as a plain JSON file in this app's private
 * internal storage (Context.filesDir - not external/shared storage, not
 * SharedPreferences backed up to the cloud; see data_extraction_rules.xml
 * which excludes everything from cloud backup regardless).
 *
 * No encryption is applied here deliberately: the content (topic words the
 * user likes/dislikes) is not in any of the sensitive categories the
 * project's security standard cares about (no credentials, no financial
 * data), and the file never leaves the device's own sandboxed storage,
 * which only this app and the user (with root) can read.
 */
class InterestProfileStore(context: Context) {

    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }
    private val file = File(context.filesDir, "interest_profile.json")

    fun load(): InterestProfile {
        if (!file.exists()) return InterestProfile()
        return try {
            json.decodeFromString(InterestProfile.serializer(), file.readText())
        } catch (_: Exception) {
            // Corrupt or incompatible file: fail safe to defaults rather
            // than crash the host app's accessibility pipeline.
            InterestProfile()
        }
    }

    fun save(profile: InterestProfile) {
        file.writeText(json.encodeToString(profile))
    }
}
