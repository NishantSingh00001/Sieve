package com.nishant.sieve.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nishant.sieve.data.InterestProfile
import com.nishant.sieve.data.InterestProfileStore

@Composable
fun SettingsScreen(onOpenAuditLog: () -> Unit) {
    val context = LocalContext.current
    val store = remember { InterestProfileStore(context) }
    var profile by remember { mutableStateOf(store.load()) }

    fun update(transform: (InterestProfile) -> InterestProfile) {
        profile = transform(profile)
        store.save(profile)
    }

    var newInterestTag by remember { mutableStateOf("") }
    var newAvoidTag by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Text("What do you want to see more of?", style = MaterialTheme.typography.titleMedium)
            TagInputRow(
                value = newInterestTag,
                onValueChange = { newInterestTag = it },
                onAdd = {
                    if (newInterestTag.isNotBlank()) {
                        update { it.copy(interestedTags = it.interestedTags + newInterestTag.trim()) }
                        newInterestTag = ""
                    }
                }
            )
        }
        items(profile.interestedTags) { tag ->
            TagChip(tag) { update { p -> p.copy(interestedTags = p.interestedTags - tag) } }
        }

        item {
            Spacer(Modifier.height(8.dp))
            Text("What do you want filtered out?", style = MaterialTheme.typography.titleMedium)
            TagInputRow(
                value = newAvoidTag,
                onValueChange = { newAvoidTag = it },
                onAdd = {
                    if (newAvoidTag.isNotBlank()) {
                        update { it.copy(notInterestedTags = it.notInterestedTags + newAvoidTag.trim()) }
                        newAvoidTag = ""
                    }
                }
            )
        }
        items(profile.notInterestedTags) { tag ->
            TagChip(tag) { update { p -> p.copy(notInterestedTags = p.notInterestedTags - tag) } }
        }

        item {
            Spacer(Modifier.height(8.dp))
            Text("Relevance filter strictness", style = MaterialTheme.typography.titleMedium)
            Slider(
                value = profile.relevanceStrictness.toFloat(),
                onValueChange = { update { p -> p.copy(relevanceStrictness = it.toDouble()) } }
            )

            Text("Scam filter strictness", style = MaterialTheme.typography.titleMedium)
            Text(
                "Higher catches more scams but may flag more borderline posts for review.",
                style = MaterialTheme.typography.bodySmall
            )
            Slider(
                value = profile.scamStrictness.toFloat(),
                onValueChange = { update { p -> p.copy(scamStrictness = it.toDouble()) } }
            )

            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = onOpenAuditLog) {
                Text("View filtered-items log")
            }
        }
    }
}

@Composable
private fun TagInputRow(value: String, onValueChange: (String) -> Unit, onAdd: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f),
            singleLine = true,
            placeholder = { Text("e.g. chess, woodworking") }
        )
        Spacer(Modifier.width(8.dp))
        Button(onClick = onAdd) { Text("Add") }
    }
}

@Composable
private fun TagChip(tag: String, onRemove: () -> Unit) {
    AssistChip(
        onClick = onRemove,
        label = { Text(tag) },
        trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Remove") }
    )
}
