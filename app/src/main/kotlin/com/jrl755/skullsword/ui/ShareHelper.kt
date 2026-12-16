package com.jrl755.skullsword.ui

import android.content.Context
import android.content.Intent
import com.jrl755.skullsword.R
import com.jrl755.skullsword.data.HistoryEntity
import java.time.ZoneId
import java.util.Locale

internal fun shareAdventureText(context: Context, subject: String, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(
        Intent.createChooser(intent, context.getString(R.string.share_chooser_title)),
    )
}

internal fun formatHistoryAsMarkdown(
    entries: List<HistoryEntity>,
    zoneId: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
): String = buildString {
    appendLine("# Skullsword Saved Adventures")
    entries.forEach { entry ->
        appendLine()
        val label = GeneratorKind.displayLabel(entry.kind)
        val timestamp = formatTimestamp(entry.generatedAt, zoneId = zoneId, locale = locale)
        appendLine("## $label — $timestamp")
        appendLine(entry.text)
        if (entry.note.isNotBlank()) {
            appendLine()
            appendLine("> Note: ${entry.note.trim()}")
        }
    }
}.trimEnd()

internal fun shareHistoryMarkdown(context: Context, entries: List<HistoryEntity>) {
    if (entries.isEmpty()) return
    shareAdventureText(
        context = context,
        subject = context.getString(R.string.share_export_subject),
        text = formatHistoryAsMarkdown(entries),
    )
}
