package com.nishant.sieve.ui.audit

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nishant.sieve.data.AuditLogStore
import java.text.DateFormat
import java.util.Date

@Composable
fun AuditLogScreen() {
    val context = LocalContext.current
    val store = remember { AuditLogStore(context) }
    var entries by remember { mutableStateOf(store.loadAll()) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Filtered-items log", style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = {
                store.clear()
                entries = store.loadAll()
            }) { Text("Clear") }
        }

        if (entries.isEmpty()) {
            Spacer(Modifier.height(24.dp))
            Text("Nothing has been filtered yet.")
            return@Column
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(entries) { index, entry ->
                Card {
                    Column(Modifier.padding(12.dp)) {
                        Text(
                            "${entry.source} • ${entry.category} • ${"%.0f".format(entry.score * 100)}%",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(entry.reason, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "\"${entry.textPreview}\"",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            DateFormat.getDateTimeInstance().format(Date(entry.timestampMillis)),
                            style = MaterialTheme.typography.labelSmall
                        )
                        if (entry.markedIncorrect) {
                            Text(
                                "Marked as incorrect",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        } else {
                            TextButton(onClick = {
                                store.markIncorrect(index)
                                entries = store.loadAll()
                            }) { Text("This was wrong") }
                        }
                    }
                }
            }
        }
    }
}
