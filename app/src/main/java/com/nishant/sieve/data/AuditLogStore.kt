package com.nishant.sieve.data

import android.content.Context
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Local, append-ish log of every item the filters covered, so the user can
 * see exactly what Sieve has been doing and correct it. Capped to the most
 * recent [MAX_ENTRIES] so the file can't grow unbounded on a device with a
 * lot of scrolling.
 *
 * Like InterestProfileStore, this lives only in app-private internal
 * storage and is excluded from cloud backup (data_extraction_rules.xml).
 */
class AuditLogStore(context: Context) {

    private val json = Json { prettyPrint = false; ignoreUnknownKeys = true }
    private val file = File(context.filesDir, "audit_log.json")
    private val serializer = ListSerializer(AuditEntry.serializer())

    companion object {
        const val MAX_ENTRIES = 500
    }

    @Synchronized
    fun append(entry: AuditEntry) {
        val current = loadAll().toMutableList()
        current.add(0, entry) // newest first
        val trimmed = current.take(MAX_ENTRIES)
        file.writeText(json.encodeToString(serializer, trimmed))
    }

    @Synchronized
    fun loadAll(): List<AuditEntry> {
        if (!file.exists()) return emptyList()
        return try {
            json.decodeFromString(serializer, file.readText())
        } catch (_: Exception) {
            emptyList()
        }
    }

    @Synchronized
    fun markIncorrect(index: Int) {
        val current = loadAll().toMutableList()
        if (index in current.indices) {
            current[index] = current[index].copy(markedIncorrect = true)
            file.writeText(json.encodeToString(serializer, current))
        }
    }

    @Synchronized
    fun clear() {
        if (file.exists()) file.delete()
    }
}
