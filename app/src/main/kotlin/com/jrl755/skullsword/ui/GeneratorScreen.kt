package com.jrl755.skullsword.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.Checkbox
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jrl755.skullsword.R
import com.jrl755.skullsword.domain.AdventureDraft
import com.jrl755.skullsword.domain.AdventureSlot
import kotlinx.coroutines.launch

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
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val exportDispatcher = rememberExportDispatcher(onShowMessage = onShowMessage)
    val copiedMsg = stringResource(R.string.snackbar_copied)
    val savedMsg = stringResource(R.string.snackbar_saved)
    val alreadySavedMsg = stringResource(R.string.snackbar_already_saved)
    val unlockToRerollMsg = stringResource(R.string.snackbar_unlock_to_reroll)
    val selectToSaveMsg = stringResource(R.string.snackbar_select_to_save)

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

    val controlsPane: @Composable () -> Unit = {
        GeneratorControlsPane(
            loreState = loreState,
            baseWord = baseWord,
            onBaseWordChange = { baseWord = it },
            selectedMaterial = selectedMaterial,
            onSelectMaterial = { selectedMaterialName = it.name },
            isBatchMode = isBatchMode,
            onBatchModeChange = { isBatchMode = it },
            buttonsEnabled = buttonsEnabled,
            onRetryLoadLore = { viewModel.retryLoadLore() },
            onRoll = ::roll,
        )
    }

    val outputPane: @Composable () -> Unit = {
        AnimatedContent(
            targetState = output,
            contentKey = { it?.let { o -> "${o.kind}:${o.isBatch}:${o.text}" } },
            transitionSpec = {
                (fadeIn() + slideInVertically { it / 12 }).togetherWith(fadeOut())
            },
            label = "generator_output",
            modifier = Modifier.fillMaxWidth(),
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
                    onCopySelected = { texts ->
                        val joined = texts.joinToString("\n\n")
                        scope.launch { clipboard.copyPlainText(joined) }
                        val msg = context.resources.getQuantityString(
                            R.plurals.snackbar_copied_count,
                            texts.size,
                            texts.size,
                        )
                        onShowMessage(msg)
                    },
                    onSaveSelected = { indices ->
                        if (indices.isEmpty()) {
                            onShowMessage(selectToSaveMsg)
                        } else {
                            val newlySaved = viewModel.saveBatchItems(indices)
                            if (newlySaved == 0) {
                                onShowMessage(alreadySavedMsg)
                            } else {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                val msg = context.resources.getQuantityString(
                                    R.plurals.snackbar_saved_count,
                                    newlySaved,
                                    newlySaved,
                                )
                                onShowMessage(msg)
                            }
                        }
                    },
                    onTextMessageSelected = { texts ->
                        exportDispatcher.sendTextMessage(texts.joinToString("\n\n"))
                    },
                    onEmailSelected = { texts ->
                        exportDispatcher.sendEmail(result.kind.label, texts.joinToString("\n\n"))
                    },
                    onSaveToDriveSelected = { texts ->
                        val slug = result.kind.name.lowercase()
                        exportDispatcher.saveToDriveOrFiles(
                            "skullsword-$slug.txt",
                            texts.joinToString("\n\n"),
                        )
                    },
                    onQuickShareSelected = { texts ->
                        exportDispatcher.sendQuickShare(
                            result.kind.label,
                            texts.joinToString("\n\n"),
                        )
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
                        scope.launch { clipboard.copyPlainText(result.text) }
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
                    onTextMessage = {
                        exportDispatcher.sendTextMessage(result.text)
                    },
                    onEmail = {
                        exportDispatcher.sendEmail(result.kind.label, result.text)
                    },
                    onSaveToDrive = {
                        val slug = result.kind.name.lowercase()
                        exportDispatcher.saveToDriveOrFiles("skullsword-$slug.txt", result.text)
                    },
                    onQuickShare = {
                        exportDispatcher.sendQuickShare(result.kind.label, result.text)
                    },
                )
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideScreen = maxWidth >= TWO_PANE_BREAKPOINT
            if (isWideScreen) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                        .testTag("two_pane_layout"),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.45f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        controlsPane()
                    }
                    Column(
                        modifier = Modifier
                            .weight(0.55f)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        outputPane()
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    controlsPane()
                    Spacer(Modifier.height(4.dp))
                    outputPane()
                }
            }
        }
    }
}

private val TWO_PANE_BREAKPOINT = 600.dp

@Composable
private fun GeneratorControlsPane(
    loreState: LoreLoadState,
    baseWord: String,
    onBaseWordChange: (String) -> Unit,
    selectedMaterial: ItemMaterial,
    onSelectMaterial: (ItemMaterial) -> Unit,
    isBatchMode: Boolean,
    onBatchModeChange: (Boolean) -> Unit,
    buttonsEnabled: Boolean,
    onRetryLoadLore: () -> Unit,
    onRoll: (GeneratorKind) -> Unit,
) {
    when (loreState) {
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
                        loreState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Button(onClick = onRetryLoadLore) {
                        Text(stringResource(R.string.action_retry))
                    }
                }
            }
        }
        LoreLoadState.Ready -> Unit
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = stringResource(R.string.base_word_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = baseWord,
            onValueChange = onBaseWordChange,
            placeholder = { Text(stringResource(R.string.base_word_placeholder)) },
            trailingIcon = {
                if (baseWord.isNotEmpty()) {
                    IconButton(onClick = { onBaseWordChange("") }) {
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
    }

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
                    onClick = { onSelectMaterial(material) },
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
            onClick = { onBatchModeChange(false) },
            label = { Text(stringResource(R.string.roll_mode_single)) },
        )
        FilterChip(
            selected = isBatchMode,
            onClick = { onBatchModeChange(true) },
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
            onClick = { onRoll(GeneratorKind.ITEM) },
        )
        CategoryTileButton(
            kind = GeneratorKind.LOCATION,
            enabled = buttonsEnabled,
            modifier = Modifier.weight(1f),
            onClick = { onRoll(GeneratorKind.LOCATION) },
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
            onClick = { onRoll(GeneratorKind.SITE) },
        )
        CategoryTileButton(
            kind = GeneratorKind.CREATURE,
            enabled = buttonsEnabled,
            modifier = Modifier.weight(1f),
            onClick = { onRoll(GeneratorKind.CREATURE) },
        )
    }

    Button(
        onClick = { onRoll(GeneratorKind.ADVENTURE) },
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
private fun OutputActionToolbar(
    isSaved: Boolean,
    onReroll: () -> Unit,
    onCopy: () -> Unit,
    onSave: () -> Unit,
    onTextMessage: () -> Unit,
    onEmail: () -> Unit,
    onSaveToDrive: () -> Unit,
    onQuickShare: () -> Unit,
) {
    var showShareSheet by remember { mutableStateOf(false) }

    if (showShareSheet) {
        ExportBottomSheet(
            onDismissRequest = { showShareSheet = false },
            onTextMessage = onTextMessage,
            onEmail = onEmail,
            onSaveToDrive = onSaveToDrive,
            onQuickShare = onQuickShare,
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).testTag("output_action_toolbar"),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ToolbarVectorButton(
            icon = Icons.Filled.Refresh,
            label = stringResource(R.string.action_reroll),
            contentDescription = stringResource(R.string.cd_reroll),
            modifier = Modifier.weight(1f),
            onClick = onReroll,
        )
        ToolbarDrawableButton(
            iconRes = R.drawable.ic_content_copy,
            label = stringResource(R.string.action_copy),
            contentDescription = stringResource(R.string.cd_copy),
            modifier = Modifier.weight(1f),
            onClick = onCopy,
        )
        if (isSaved) {
            ToolbarVectorButton(
                icon = Icons.Filled.Star,
                label = stringResource(R.string.action_saved),
                contentDescription = stringResource(R.string.cd_saved_to_history),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
                onClick = onSave,
            )
        } else {
            ToolbarDrawableButton(
                iconRes = R.drawable.ic_star_outline,
                label = stringResource(R.string.action_save),
                contentDescription = stringResource(R.string.cd_save_to_history),
                modifier = Modifier.weight(1f),
                onClick = onSave,
            )
        }
        ToolbarVectorButton(
            icon = Icons.Filled.Share,
            label = stringResource(R.string.action_share),
            contentDescription = stringResource(R.string.cd_share),
            modifier = Modifier.weight(1f),
            onClick = { showShareSheet = true },
        )
    }
}

@Composable
private fun ToolbarVectorButton(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {
                this.contentDescription = contentDescription
            }
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ToolbarDrawableButton(
    iconRes: Int,
    label: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {
                this.contentDescription = contentDescription
            }
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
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
    onTextMessage: () -> Unit,
    onEmail: () -> Unit,
    onSaveToDrive: () -> Unit,
    onQuickShare: () -> Unit,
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

            OutputActionToolbar(
                isSaved = result.isSaved,
                onReroll = onReroll,
                onCopy = onCopy,
                onSave = onSave,
                onTextMessage = onTextMessage,
                onEmail = onEmail,
                onSaveToDrive = onSaveToDrive,
                onQuickShare = onQuickShare,
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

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
        pluralStringResource(R.plurals.customize_parts_locked, lockedCount, lockedCount)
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
    onCopySelected: (List<String>) -> Unit,
    onSaveSelected: (Set<Int>) -> Unit,
    onTextMessageSelected: (List<String>) -> Unit,
    onEmailSelected: (List<String>) -> Unit,
    onSaveToDriveSelected: (List<String>) -> Unit,
    onQuickShareSelected: (List<String>) -> Unit,
) {
    var selectedIndices by remember(result.kind, result.text) {
        mutableStateOf(emptySet<Int>())
    }
    val allSelectedSaved = selectedIndices.isNotEmpty() &&
        selectedIndices.all { idx -> result.batchItems.getOrNull(idx)?.isSaved == true }

    fun activeTexts(): List<String> = if (selectedIndices.isNotEmpty()) {
        selectedIndices.sorted().mapNotNull { idx -> result.batchItems.getOrNull(idx)?.text }
    } else {
        result.batchItems.map { it.text }
    }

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

            OutputActionToolbar(
                isSaved = allSelectedSaved,
                onReroll = onRerollAll,
                onCopy = { onCopySelected(activeTexts()) },
                onSave = { onSaveSelected(selectedIndices) },
                onTextMessage = { onTextMessageSelected(activeTexts()) },
                onEmail = { onEmailSelected(activeTexts()) },
                onSaveToDrive = { onSaveToDriveSelected(activeTexts()) },
                onQuickShare = { onQuickShareSelected(activeTexts()) },
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (selectedIndices.isEmpty()) {
                        stringResource(R.string.batch_tap_to_select)
                    } else {
                        pluralStringResource(
                            R.plurals.batch_selected_count,
                            selectedIndices.size,
                            selectedIndices.size,
                        )
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selectedIndices.isEmpty()) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.weight(1f),
                )
                if (selectedIndices.size < result.batchItems.size) {
                    TextButton(
                        onClick = { selectedIndices = result.batchItems.indices.toSet() },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    ) {
                        Text(stringResource(R.string.action_select_all))
                    }
                }
                if (selectedIndices.isNotEmpty()) {
                    TextButton(
                        onClick = { selectedIndices = emptySet() },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    ) {
                        Text(stringResource(R.string.action_clear_selection))
                    }
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(bottom = 8.dp),
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                result.batchItems.forEachIndexed { index, item ->
                    val isSelected = index in selectedIndices
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(role = Role.Checkbox) {
                                selectedIndices = if (isSelected) {
                                    selectedIndices - index
                                } else {
                                    selectedIndices + index
                                }
                            }
                            .testTag("batch_item_$index"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        },
                        border = if (isSelected) {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                        } else {
                            null
                        },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = null,
                                modifier = Modifier.padding(top = 2.dp, end = 8.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${index + 1}. ${item.text}",
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                                if (item.isSaved) {
                                    Row(
                                        modifier = Modifier
                                            .padding(top = 4.dp)
                                            .testTag("batch_item_saved_$index"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            Icons.Filled.Star,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            stringResource(R.string.batch_saved_badge),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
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
