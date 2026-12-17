package com.jrl755.skullsword.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import androidx.core.net.toUri
import com.jrl755.skullsword.R
import com.jrl755.skullsword.data.HistoryEntity
import java.time.ZoneId
import java.util.Locale

internal suspend fun Clipboard.copyPlainText(text: String) {
    setClipEntry(ClipEntry(ClipData.newPlainText("Skullsword", text)))
}

internal fun buildQuickShareIntent(context: Context, subject: String, body: String): Intent {
    val baseSend = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
    }
    val candidates = context.packageManager.queryIntentActivities(baseSend, 0)
    val quickShareMatch = candidates.firstOrNull { info ->
        val pkg = info.activityInfo.packageName.lowercase()
        val cls = info.activityInfo.name.lowercase()
        (pkg == "com.google.android.gms" && ("nearby" in cls || "quickshare" in cls || "sharing" in cls)) ||
            pkg == "com.samsung.android.app.sharelive"
    }
    return if (quickShareMatch != null) {
        Intent(baseSend).apply {
            component = ComponentName(
                quickShareMatch.activityInfo.packageName,
                quickShareMatch.activityInfo.name,
            )
        }
    } else {
        Intent.createChooser(baseSend, context.getString(R.string.action_quick_share))
    }
}

internal fun quickShareAdventureText(context: Context, subject: String, body: String): Boolean =
    try {
        context.startActivity(buildQuickShareIntent(context, subject, body))
        true
    } catch (_: ActivityNotFoundException) {
        false
    }

/**
 * Builds an email-only intent (`ACTION_SENDTO` with `mailto:`) so Android routes
 * exclusively to email clients rather than browsers or generic share targets.
 */
internal fun buildEmailIntent(subject: String, body: String): Intent =
    Intent(Intent.ACTION_SENDTO).apply {
        data = "mailto:".toUri()
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
    }

/**
 * Builds an SMS/text-messaging intent (`ACTION_SENDTO` with `smsto:`) so Android
 * routes directly to the user's messaging app with [body] prefilled.
 */
internal fun buildSmsIntent(body: String): Intent =
    Intent(Intent.ACTION_SENDTO).apply {
        data = "smsto:".toUri()
        putExtra("sms_body", body)
    }

/**
 * Launches the user's email client with [subject] and [body].
 * Returns true if an email client handled the intent, or false if none is installed.
 */
internal fun emailAdventureText(context: Context, subject: String, body: String): Boolean =
    try {
        context.startActivity(buildEmailIntent(subject, body))
        true
    } catch (_: ActivityNotFoundException) {
        false
    }

/**
 * Launches the user's SMS / text messaging app with [body] prefilled.
 * Returns true if a messaging app handled the intent, or false if none is installed.
 */
internal fun textAdventureMessage(context: Context, body: String): Boolean =
    try {
        context.startActivity(buildSmsIntent(body))
        true
    } catch (_: ActivityNotFoundException) {
        false
    }

/**
 * Writes [content] as UTF-8 text to a Storage Access Framework document [uri]
 * (e.g., Google Drive or local Files selected via CreateDocument).
 */
internal fun writeExportToUri(context: Context, uri: Uri, content: String): Result<Unit> =
    runCatching {
        context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { writer ->
            writer.write(content)
        } ?: error("Unable to open destination file")
    }

/** Clean plain-text formatting for SMS / text messages without Markdown syntax. */
internal fun formatHistoryAsPlainText(entries: List<HistoryEntity>): String = buildString {
    entries.forEachIndexed { index, entry ->
        if (index > 0) {
            appendLine()
            appendLine()
        }
        val label = GeneratorKind.displayLabel(entry.kind)
        if (entries.size > 1) {
            appendLine("${index + 1}. $label")
        } else {
            appendLine(label)
        }
        append(entry.text)
        if (entry.note.isNotBlank()) {
            appendLine()
            append("Note: ${entry.note.trim()}")
        }
    }
}

/** Structured Markdown formatting for Drive `.md` exports, Email, and campaign notes. */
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
