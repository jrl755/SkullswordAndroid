package com.jrl755.skullsword.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jrl755.skullsword.R
import com.jrl755.skullsword.domain.AdventureDraft
import com.jrl755.skullsword.domain.AdventureSlot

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
    var selectedMaterialName by rememberSaveable { mutableStateOf(ItemMaterial.ANY.name) }
    var isBatchMode by rememberSaveable { mutableStateOf(false) }
    var showAdventureParts by rememberSaveable { mutableStateOf(false) }

    val selectedMaterial = runCatching { ItemMaterial.valueOf(selectedMaterialName) }
        .getOrDefault(ItemMaterial.ANY)
    val buttonsEnabled = loreState is LoreLoadState.Ready
    val haptics = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val copiedMsg = stringResource(R.string.snackbar_copied)
    val savedMsg = stringResource(R.string.snackbar_saved)
    val alreadySavedMsg = stringResource(R.string.snackbar_already_saved)
    val unlockToRerollMsg = stringResource(R.string.snackbar_unlock_to_reroll)

    fun roll(kind: GeneratorKind) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val count = if (isBatchMode) AdventureViewModel.BATCH_SIZE else 1
        if (kind == GeneratorKind.ADVENTURE) {
            viewModel.generate(GeneratorKind.ADVENTURE, count = count)
        } else {
            val matCode = if (kind == GeneratorKind.ITEM) selectedMaterial.code else 0
            viewModel.generate(kind, baseWord, materialChoice = matCode, count = count)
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
            verticalArrangement = Arrangement.spacedBy(10.dp),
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
                                Text(stringResource(R.string.action_retry))
                            }
                        }
                    }
                }
                LoreLoadState.Ready -> Unit
            }

            OutlinedTextField(
                value = baseWord,
                onValueChange = { baseWord = it },
                label = { Text(stringResource(R.string.base_word_label)) },
                placeholder = { Text(stringResource(R.string.base_word_placeholder)) },
                trailingIcon = {
                    if (baseWord.isNotEmpty()) {
                        IconButton(onClick = { baseWord = "" }) {
                            Icon(
                                Icons.Filled.Clear,
                                contentDescription = stringResource(R.string.cd_clear_base_word),
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("base_word_input"),
                singleLine = true,
            )

            AnimatedVisibility(visible = baseWord.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth().testTag("material_picker_row"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.item_material_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    ItemMaterial.entries.forEach { material ->
                        FilterChip(
                            selected = selectedMaterial == material,
                            onClick = { selectedMaterialName = material.name },
                            label = { Text(material.label) },
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.roll_mode_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FilterChip(
                    selected = !isBatchMode,
                    onClick = { isBatchMode = false },
                    label = { Text(stringResource(R.string.roll_mode_single)) },
                )
                FilterChip(
                    selected = isBatchMode,
                    onClick = { isBatchMode = true },
                    label = { Text(stringResource(R.string.roll_mode_batch)) },
                )
            }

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
                contentKey = { it?.let { o -> "${o.kind}:${o.isBatch}:${o.text}" } },
                transitionSpec = {
                    (fadeIn() + slideInVertically { it / 12 }).togetherWith(fadeOut())
                },
                label = "generator_output",
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            ) { result ->
                when {
                    result == null -> EmptyOutputCard()
                    result.isBatch -> BatchOutputCard(
                        result = result,
                        canGoBack = canGoBack,
                        canGoForward = canGoForward,
                        onPrevious = { viewModel.previousRoll() },
                        onNext = { viewModel.nextRoll() },
                        onRerollAll = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.reroll()
                        },
                        onCopyText = { text ->
                            clipboard.setText(AnnotatedString(text))
                            onShowMessage(copiedMsg)
                        },
                        onSaveItem = { index ->
                            val item = result.batchItems.getOrNull(index) ?: return@BatchOutputCard
                            if (item.isSaved) {
                                onShowMessage(alreadySavedMsg)
                            } else {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.saveBatchItem(index)
                                onShowMessage(savedMsg)
                            }
                        },
                        onShareText = { text ->
                            shareAdventureText(context, result.kind.label, text)
                        },
                    )
                    else -> SingleOutputCard(
                        result = result,
                        canGoBack = canGoBack,
                        canGoForward = canGoForward,
                        showAdventureParts = showAdventureParts,
                        onToggleAdventureParts = { showAdventureParts = !showAdventureParts },
                        onToggleSlotLock = { slot -> viewModel.toggleAdventureSlotLock(slot) },
                        onRerollSlot = { slot ->
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.rerollAdventureSlot(slot)
                        },
                        onPrevious = { viewModel.previousRoll() },
                        onNext = { viewModel.nextRoll() },
                        onReroll = {
                            if (viewModel.reroll()) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            } else {
                                onShowMessage(unlockToRerollMsg)
                            }
                        },
                        onCopy = {
                            clipboard.setText(AnnotatedString(result.text))
                            onShowMessage(copiedMsg)
                        },
                        onSave = {
                            if (result.isSaved) {
                                onShowMessage(alreadySavedMsg)
                            } else {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.saveCurrent()
                                onShowMessage(savedMsg)
                            }
                        },
                        onShare = {
                            shareAdventureText(context, result.kind.label, result.text)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyOutputCard() {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth().testTag("empty_output_card"),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                stringResource(R.string.empty_output_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                stringResource(R.string.empty_output_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SingleOutputCard(
    result: GeneratorOutput,
    canGoBack: Boolean,
    canGoForward: Boolean,
    showAdventureParts: Boolean,
    onToggleAdventureParts: () -> Unit,
    onToggleSlotLock: (AdventureSlot) -> Unit,
    onRerollSlot: (AdventureSlot) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onReroll: () -> Unit,
    onCopy: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth().testTag("output_card"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            OutputHeaderRow(
                kind = result.kind,
                title = result.kind.label,
                canGoBack = canGoBack,
                canGoForward = canGoForward,
                onPrevious = onPrevious,
                onNext = onNext,
            )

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

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onReroll) {
                    Icon(
                        Icons.Filled.Refresh,
                        contentDescription = stringResource(R.string.cd_reroll),
                    )
                }
                IconButton(onClick = onCopy) {
                    Icon(
                        painter = painterResource(R.drawable.ic_content_copy),
                        contentDescription = stringResource(R.string.cd_copy),
                    )
                }
                IconButton(onClick = onSave) {
                    Icon(
                        Icons.Filled.Star,
                        contentDescription = stringResource(
                            if (result.isSaved) {
                                R.string.cd_saved_to_history
                            } else {
                                R.string.cd_save_to_history
                            },
                        ),
                        tint = if (result.isSaved) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            LocalContentColor.current.copy(alpha = 0.65f)
                        },
                    )
                }
                IconButton(onClick = onShare) {
                    Icon(
                        Icons.Filled.Share,
                        contentDescription = stringResource(R.string.cd_share),
                    )
                }
            }

            result.adventureDraft?.let { draft ->
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
                AdventureBuilderSection(
                    draft = draft,
                    expanded = showAdventureParts,
                    onToggleExpand = onToggleAdventureParts,
                    onToggleLock = onToggleSlotLock,
                    onRerollSlot = onRerollSlot,
                )
            }
        }
    }
}

@Composable
private fun AdventureBuilderSection(
    draft: AdventureDraft,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onToggleLock: (AdventureSlot) -> Unit,
    onRerollSlot: (AdventureSlot) -> Unit,
) {
    val lockedCount = draft.locked.size
    val toggleLabel = if (lockedCount > 0) {
        stringResource(R.string.customize_parts_locked, lockedCount)
    } else {
        stringResource(R.string.customize_parts)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleExpand)
            .padding(vertical = 8.dp)
            .testTag("customize_parts_toggle"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            toggleLabel,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
            contentDescription = stringResource(
                if (expanded) R.string.cd_collapse_parts else R.string.cd_expand_parts,
            ),
            tint = MaterialTheme.colorScheme.primary,
        )
    }

    AnimatedVisibility(visible = expanded) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AdventureSlot.entries.forEach { slot ->
                val isLocked = slot in draft.locked
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            slot.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            draft.summaryFor(slot),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("slot_summary_${slot.name}"),
                        )
                    }
                    IconButton(onClick = { onToggleLock(slot) }) {
                        if (isLocked) {
                            Icon(
                                Icons.Filled.Lock,
                                contentDescription = stringResource(R.string.cd_unlock_slot, slot.label),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        } else {
                            Icon(
                                painter = painterResource(R.drawable.ic_lock_open),
                                contentDescription = stringResource(R.string.cd_lock_slot, slot.label),
                                tint = LocalContentColor.current.copy(alpha = 0.6f),
                            )
                        }
                    }
                    IconButton(onClick = { onRerollSlot(slot) }) {
                        Icon(
                            Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.cd_reroll_slot, slot.label),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BatchOutputCard(
    result: GeneratorOutput,
    canGoBack: Boolean,
    canGoForward: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onRerollAll: () -> Unit,
    onCopyText: (String) -> Unit,
    onSaveItem: (Int) -> Unit,
    onShareText: (String) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth().testTag("batch_output_card"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            OutputHeaderRow(
                kind = result.kind,
                title = "${result.kind.label} (${result.batchItems.size})",
                canGoBack = canGoBack,
                canGoForward = canGoForward,
                onPrevious = onPrevious,
                onNext = onNext,
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onRerollAll) {
                    Icon(
                        Icons.Filled.Refresh,
                        contentDescription = stringResource(R.string.cd_reroll_batch),
                    )
                }
                IconButton(onClick = { onCopyText(result.text) }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_content_copy),
                        contentDescription = stringResource(R.string.cd_copy_all),
                    )
                }
                IconButton(onClick = { onShareText(result.text) }) {
                    Icon(
                        Icons.Filled.Share,
                        contentDescription = stringResource(R.string.cd_share_all),
                    )
                }
            }

            result.batchItems.forEachIndexed { index, item ->
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .testTag("batch_item_$index"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SelectionContainer(modifier = Modifier.weight(1f)) {
                        Text(
                            "${index + 1}. ${item.text}",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                    IconButton(onClick = { onCopyText(item.text) }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_content_copy),
                            contentDescription = stringResource(R.string.cd_copy_option, index + 1),
                        )
                    }
                    IconButton(onClick = { onSaveItem(index) }) {
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = stringResource(
                                if (item.isSaved) R.string.cd_saved_option else R.string.cd_save_option,
                                index + 1,
                            ),
                            tint = if (item.isSaved) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                LocalContentColor.current.copy(alpha = 0.65f)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OutputHeaderRow(
    kind: GeneratorKind,
    title: String,
    canGoBack: Boolean,
    canGoForward: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(kind.iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
        )
        if (canGoBack || canGoForward) {
            IconButton(onClick = onPrevious, enabled = canGoBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_previous_roll),
                )
            }
            IconButton(onClick = onNext, enabled = canGoForward) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = stringResource(R.string.cd_next_roll),
                )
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
