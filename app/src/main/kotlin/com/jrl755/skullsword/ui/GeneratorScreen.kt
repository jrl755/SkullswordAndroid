package com.jrl755.skullsword.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jrl755.skullsword.R

@Composable
fun GeneratorScreen(
    viewModel: AdventureViewModel,
    onShowMessage: (String) -> Unit = {},
) {
    val output by viewModel.output.collectAsStateWithLifecycle()
    val loreState by viewModel.loreState.collectAsStateWithLifecycle()
    val canGoBack by viewModel.canGoBack.collectAsStateWithLifecycle()
    val canGoForward by viewModel.canGoForward.collectAsStateWithLifecycle()
    var baseWord by rememberSaveable { mutableStateOf("") }
    val buttonsEnabled = loreState is LoreLoadState.Ready
    val haptics = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    fun roll(kind: GeneratorKind) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (kind == GeneratorKind.ADVENTURE) {
            viewModel.generate(GeneratorKind.ADVENTURE)
        } else {
            viewModel.generate(kind, baseWord)
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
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
                placeholder = { Text("e.g. Dragon, Citadel, Blade") },
                trailingIcon = {
                    if (baseWord.isNotEmpty()) {
                        IconButton(onClick = { baseWord = "" }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Clear base word")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("base_word_input"),
                singleLine = true,
            )

            // Compact 2x2 grid keeps the output card visible above the fold.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CategoryTileButton(
                    kind = GeneratorKind.ITEM,
                    enabled = buttonsEnabled,
                    modifier = Modifier.weight(1f),
                    onClick = { roll(GeneratorKind.ITEM) },
                )
                CategoryTileButton(
                    kind = GeneratorKind.LOCATION,
                    enabled = buttonsEnabled,
                    modifier = Modifier.weight(1f),
                    onClick = { roll(GeneratorKind.LOCATION) },
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CategoryTileButton(
                    kind = GeneratorKind.SITE,
                    enabled = buttonsEnabled,
                    modifier = Modifier.weight(1f),
                    onClick = { roll(GeneratorKind.SITE) },
                )
                CategoryTileButton(
                    kind = GeneratorKind.CREATURE,
                    enabled = buttonsEnabled,
                    modifier = Modifier.weight(1f),
                    onClick = { roll(GeneratorKind.CREATURE) },
                )
            }

            Button(
                onClick = { roll(GeneratorKind.ADVENTURE) },
                enabled = buttonsEnabled,
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Icon(
                    painter = painterResource(GeneratorKind.ADVENTURE.iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(GeneratorKind.ADVENTURE.label)
            }

            AnimatedContent(
                targetState = output,
                transitionSpec = {
                    (fadeIn() + slideInVertically { it / 12 }).togetherWith(fadeOut())
                },
                label = "generator_output",
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            ) { result ->
                if (result == null) {
                    OutlinedCard(
                        modifier = Modifier.fillMaxWidth().testTag("empty_output_card"),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                "Forge Your Next Prompt",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                "Pick a category above or roll a full adventure hook.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth().testTag("output_card"),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    painter = painterResource(result.kind.iconRes),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    result.kind.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f),
                                )
                                if (canGoBack || canGoForward) {
                                    IconButton(
                                        onClick = { viewModel.previousRoll() },
                                        enabled = canGoBack,
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Previous roll",
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.nextRoll() },
                                        enabled = canGoForward,
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = "Next roll",
                                        )
                                    }
                                }
                            }

                            SelectionContainer {
                                Text(
                                    result.text,
                                    modifier = Modifier
                                        .padding(vertical = 12.dp)
                                        .testTag("output_text")
                                        .semantics { liveRegion = LiveRegionMode.Polite },
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                            }

                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.reroll()
                                    },
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = "Reroll")
                                }
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(result.text))
                                        onShowMessage("Copied to clipboard")
                                    },
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_content_copy),
                                        contentDescription = "Copy",
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (result.isSaved) {
                                            onShowMessage("Already saved to history")
                                        } else {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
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
                                            LocalContentColor.current.copy(alpha = 0.65f)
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
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryTileButton(
    kind: GeneratorKind,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    FilledTonalButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(52.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Icon(
            painter = painterResource(kind.iconRes),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = kind.label,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}
