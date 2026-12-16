package com.jrl755.skullsword.ui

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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun GeneratorScreen(
    viewModel: AdventureViewModel,
    onShowMessage: (String) -> Unit = {},
) {
    val output by viewModel.output.collectAsStateWithLifecycle()
    val loreState by viewModel.loreState.collectAsStateWithLifecycle()
    var baseWord by rememberSaveable { mutableStateOf("") }
    val buttonsEnabled = loreState is LoreLoadState.Ready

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

            when (val state = loreState) {
                LoreLoadState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.padding(vertical = 8.dp))
                }
                is LoreLoadState.Error -> {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                state.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                            Button(onClick = { viewModel.retryLoadLore() }) {
                                Text("Retry")
                            }
                        }
                    }
                }
                LoreLoadState.Ready -> Unit
            }

            OutlinedTextField(
                value = baseWord,
                onValueChange = { baseWord = it },
                label = { Text("Base word (optional)") },
                supportingText = { Text("Used for Item, Location, Site, and Creature") },
                modifier = Modifier.fillMaxWidth().testTag("base_word_input"),
                singleLine = true,
            )

            CategoryButton(GeneratorKind.ITEM.label, enabled = buttonsEnabled) {
                viewModel.generate(GeneratorKind.ITEM, baseWord)
            }
            CategoryButton(GeneratorKind.LOCATION.label, enabled = buttonsEnabled) {
                viewModel.generate(GeneratorKind.LOCATION, baseWord)
            }
            CategoryButton(GeneratorKind.SITE.label, enabled = buttonsEnabled) {
                viewModel.generate(GeneratorKind.SITE, baseWord)
            }
            CategoryButton(GeneratorKind.CREATURE.label, enabled = buttonsEnabled) {
                viewModel.generate(GeneratorKind.CREATURE, baseWord)
            }
            CategoryButton(GeneratorKind.ADVENTURE.label, enabled = buttonsEnabled) {
                viewModel.generate(GeneratorKind.ADVENTURE)
            }

            output?.let { result ->
                val context = LocalContext.current
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .testTag("output_card"),
                ) {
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
                            IconButton(
                                onClick = {
                                    if (result.isSaved) {
                                        onShowMessage("Already saved to history")
                                    } else {
                                        viewModel.saveCurrent()
                                        onShowMessage("Saved to history")
                                    }
                                },
                            ) {
                                Icon(
                                    Icons.Filled.Star,
                                    contentDescription = if (result.isSaved) {
                                        "Saved to history"
                                    } else {
                                        "Save to history"
                                    },
                                    tint = if (result.isSaved) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        LocalContentColor.current.copy(alpha = 0.6f)
                                    },
                                )
                            }
                            IconButton(
                                onClick = {
                                    shareAdventureText(context, result.kind.label, result.text)
                                },
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = "Share")
                            }
                        }
                        Text(
                            result.text,
                            modifier = Modifier.padding(top = 8.dp).testTag("output_text"),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    FilledTonalButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(label)
    }
}
