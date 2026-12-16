package com.jrl755.skullsword.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jrl755.skullsword.R
import com.jrl755.skullsword.data.HistoryEntity
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HistoryScreen(
    viewModel: AdventureViewModel,
    onShowSnackbar: (message: String, actionLabel: String?, onAction: (() -> Unit)?) -> Unit = { _, _, _ -> },
) {
    val history by viewModel.savedHistory.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedKindName by rememberSaveable { mutableStateOf<String?>(null) }
    var showClearConfirm by rememberSaveable { mutableStateOf(false) }
    var editingEntryId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editingNoteDraft by rememberSaveable { mutableStateOf("") }

    val selectedKind = selectedKindName?.let(GeneratorKind::fromNameOrNull)
    val filteredHistory = remember(history, searchQuery, selectedKind) {
        val needle = searchQuery.trim()
        history.filter { entry ->
            val kindMatches = selectedKind == null || entry.kind == selectedKind.name
            val queryMatches = needle.isEmpty() ||
                entry.text.contains(needle, ignoreCase = true) ||
                entry.note.contains(needle, ignoreCase = true) ||
                GeneratorKind.displayLabel(entry.kind).contains(needle, ignoreCase = true)
            kindMatches && queryMatches
        }
    }
    val hasActiveFilter = searchQuery.isNotBlank() || selectedKind != null

    if (showClearConfirm) {
        val clearedMsg = stringResource(R.string.snackbar_history_cleared)
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text(stringResource(R.string.dialog_clear_title)) },
            text = { Text(stringResource(R.string.dialog_clear_body)) },
            confirmButton = {
                TextButton(
                    modifier = Modifier.testTag("confirm_clear_all"),
                    onClick = {
                        viewModel.clearAllHistory()
                        showClearConfirm = false
                        onShowSnackbar(clearedMsg, null, null)
                    },
                ) {
                    Text(stringResource(R.string.action_clear_all))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        if (history.isEmpty()) {
            EmptyHistory()
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text(stringResource(R.string.history_search_label)) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    Icons.Filled.Clear,
                                    contentDescription = stringResource(R.string.cd_clear_search),
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("history_search_input"),
                    singleLine = true,
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("history_filter_row"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = selectedKind == null,
                        onClick = { selectedKindName = null },
                        label = { Text(stringResource(R.string.filter_all)) },
                    )
                    GeneratorKind.entries.forEach { kind ->
                        FilterChip(
                            selected = selectedKind == kind,
                            onClick = {
                                selectedKindName = if (selectedKind == kind) null else kind.name
                            },
                            label = { Text(kind.label) },
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val headerText = if (hasActiveFilter) {
                        stringResource(
                            R.string.history_filtered_header,
                            filteredHistory.size,
                            history.size,
                        )
                    } else {
                        stringResource(R.string.history_count_header, history.size)
                    }
                    Text(
                        headerText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    if (filteredHistory.isNotEmpty()) {
                        TextButton(onClick = { shareHistoryMarkdown(context, filteredHistory) }) {
                            Text(stringResource(R.string.action_export))
                        }
                    }
                    TextButton(onClick = { showClearConfirm = true }) {
                        Text(stringResource(R.string.action_clear_all))
                    }
                }

                if (filteredHistory.isEmpty()) {
                    EmptyFilteredHistory(
                        onClearFilters = {
                            searchQuery = ""
                            selectedKindName = null
                        },
                    )
                } else {
                    val copiedMsg = stringResource(R.string.snackbar_copied)
                    val deletedMsg = stringResource(R.string.snackbar_deleted)
                    val noteSavedMsg = stringResource(R.string.snackbar_note_saved)
                    val undoLabel = stringResource(R.string.action_undo)
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(filteredHistory, key = { it.id }) { entry ->
                            val kind = GeneratorKind.fromNameOrNull(entry.kind)
                            val label = kind?.label ?: entry.kind
                            val isEditingNote = editingEntryId == entry.id
                            HistoryRow(
                                entry = entry,
                                kind = kind,
                                label = label,
                                isEditingNote = isEditingNote,
                                noteDraft = if (isEditingNote) editingNoteDraft else entry.note,
                                onNoteDraftChange = { editingNoteDraft = it },
                                onToggleEditNote = {
                                    if (isEditingNote) {
                                        editingEntryId = null
                                    } else {
                                        editingEntryId = entry.id
                                        editingNoteDraft = entry.note
                                    }
                                },
                                onSaveNote = {
                                    viewModel.updateHistoryNote(entry.id, editingNoteDraft)
                                    editingEntryId = null
                                    onShowSnackbar(noteSavedMsg, null, null)
                                },
                                onCancelEditNote = { editingEntryId = null },
                                onCopy = {
                                    clipboard.setText(AnnotatedString(entry.text))
                                    onShowSnackbar(copiedMsg, null, null)
                                },
                                onShare = { shareAdventureText(context, label, entry.text) },
                                onDelete = {
                                    if (isEditingNote) editingEntryId = null
                                    viewModel.deleteHistoryEntry(entry.id)
                                    onShowSnackbar(deletedMsg, undoLabel) {
                                        viewModel.restoreHistoryEntry(entry)
                                    }
                                },
                            )
                        }
                    }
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
            stringResource(R.string.empty_history_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            stringResource(R.string.empty_history_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun EmptyFilteredHistory(onClearFilters: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(R.string.empty_filtered_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            stringResource(R.string.empty_filtered_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
        )
        OutlinedButton(onClick = onClearFilters) {
            Text(stringResource(R.string.action_clear_filters))
        }
    }
}

@Composable
private fun HistoryRow(
    entry: HistoryEntity,
    kind: GeneratorKind?,
    label: String,
    isEditingNote: Boolean,
    noteDraft: String,
    onNoteDraftChange: (String) -> Unit,
    onToggleEditNote: () -> Unit,
    onSaveNote: () -> Unit,
    onCancelEditNote: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (kind != null) {
                    Icon(
                        painter = painterResource(kind.iconRes),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        formatTimestamp(entry.generatedAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onToggleEditNote) {
                    Icon(
                        Icons.Filled.Edit,
                        contentDescription = stringResource(R.string.cd_edit_note),
                        tint = if (isEditingNote || entry.note.isNotBlank()) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                IconButton(onClick = onCopy) {
                    Icon(
                        painter = painterResource(R.drawable.ic_content_copy),
                        contentDescription = stringResource(R.string.cd_copy),
                    )
                }
                IconButton(onClick = onShare) {
                    Icon(
                        Icons.Filled.Share,
                        contentDescription = stringResource(R.string.cd_share),
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = stringResource(R.string.cd_delete),
                    )
                }
            }
            SelectionContainer {
                Text(
                    entry.text,
                    modifier = Modifier.padding(top = 8.dp),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            if (!isEditingNote && entry.note.isNotBlank()) {
                Text(
                    text = stringResource(R.string.note_prefix, entry.note),
                    style = MaterialTheme.typography.bodyMedium,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .testTag("history_note_${entry.id}"),
                )
            }
            AnimatedVisibility(visible = isEditingNote) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = noteDraft,
                        onValueChange = onNoteDraftChange,
                        label = { Text(stringResource(R.string.dialog_note_title)) },
                        placeholder = { Text(stringResource(R.string.dialog_note_placeholder)) },
                        modifier = Modifier.fillMaxWidth().testTag("note_dialog_input"),
                        maxLines = 4,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = onCancelEditNote) {
                            Text(stringResource(R.string.action_cancel))
                        }
                        Spacer(Modifier.width(8.dp))
                        FilledTonalButton(
                            modifier = Modifier.testTag("note_dialog_save"),
                            onClick = onSaveNote,
                        ) {
                            Text(stringResource(R.string.action_save))
                        }
                    }
                }
            }
        }
    }
}

private val timestampPattern: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM d, yyyy h:mm a")

internal fun formatTimestamp(
    millis: Long,
    zoneId: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
): String = timestampPattern
    .withLocale(locale)
    .withZone(zoneId)
    .format(Instant.ofEpochMilli(millis))
