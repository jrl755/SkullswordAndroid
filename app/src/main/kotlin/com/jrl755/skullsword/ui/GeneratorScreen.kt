package com.jrl755.skullsword.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun GeneratorScreen(viewModel: AdventureViewModel) {
    val output by viewModel.output.collectAsState()
    var baseWord by rememberSaveable { mutableStateOf("") }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "Skullsword's Adventure Creator",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )

            OutlinedTextField(
                value = baseWord,
                onValueChange = { baseWord = it },
                label = { Text("Base word (optional)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            CategoryButton("Magic Item") {
                viewModel.generate(GeneratorKind.ITEM, baseWord)
            }
            CategoryButton("Geographic Location") {
                viewModel.generate(GeneratorKind.LOCATION, baseWord)
            }
            CategoryButton("Adventure Site") {
                viewModel.generate(GeneratorKind.SITE, baseWord)
            }
            CategoryButton("Monstrous Creature") {
                viewModel.generate(GeneratorKind.CREATURE, baseWord)
            }
            CategoryButton("Full Adventure") {
                viewModel.generate(GeneratorKind.ADVENTURE, baseWord)
            }

            output?.let { result ->
                val context = LocalContext.current
                Card(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                result.kind.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { viewModel.saveCurrent() }) {
                                Icon(Icons.Filled.Star, contentDescription = "Save to history")
                            }
                            IconButton(onClick = { shareAdventure(context, result) }) {
                                Icon(Icons.Filled.Share, contentDescription = "Share")
                            }
                        }
                        Text(
                            result.text,
                            modifier = Modifier.padding(top = 8.dp),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryButton(label: String, onClick: () -> Unit) {
    FilledTonalButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(label)
    }
}

private val GeneratorKind.label: String
    get() = when (this) {
        GeneratorKind.ITEM -> "Magic Item"
        GeneratorKind.LOCATION -> "Geographic Location"
        GeneratorKind.SITE -> "Adventure Site"
        GeneratorKind.CREATURE -> "Monstrous Creature"
        GeneratorKind.ADVENTURE -> "Full Adventure"
    }

private fun shareAdventure(context: Context, output: GeneratorOutput) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, output.kind.label)
        putExtra(Intent.EXTRA_TEXT, output.text)
    }
    context.startActivity(Intent.createChooser(intent, "Share adventure"))
}
