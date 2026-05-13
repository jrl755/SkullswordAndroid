package com.jrl755.skullsword.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jrl755.skullsword.data.HistoryEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(viewModel: AdventureViewModel) {
    val history by viewModel.savedHistory.collectAsState()

    Surface(modifier = Modifier.fillMaxSize()) {
        if (history.isEmpty()) {
            EmptyHistory()
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(history, key = { it.id }) { entry ->
                    HistoryRow(entry, onDelete = { viewModel.deleteHistoryEntry(entry.id) })
                }
            }
        }
    }
}

@Composable
private fun EmptyHistory() {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "No saved adventures yet.",
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            "Generate something on the Generator tab, then tap Save.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun HistoryRow(entry: HistoryEntity, onDelete: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        entry.kind.toDisplayLabel(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        formatTimestamp(entry.generatedAt),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete")
                }
            }
            Text(
                entry.text,
                modifier = Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

private fun String.toDisplayLabel(): String = runCatching {
    GeneratorKind.valueOf(this)
}.getOrNull()?.let {
    when (it) {
        GeneratorKind.ITEM -> "Magic Item"
        GeneratorKind.LOCATION -> "Geographic Location"
        GeneratorKind.SITE -> "Adventure Site"
        GeneratorKind.CREATURE -> "Monstrous Creature"
        GeneratorKind.ADVENTURE -> "Full Adventure"
    }
} ?: this

private val timestampFormatter = SimpleDateFormat("MMM d, yyyy h:mm a", Locale.getDefault())

private fun formatTimestamp(millis: Long): String = timestampFormatter.format(Date(millis))
