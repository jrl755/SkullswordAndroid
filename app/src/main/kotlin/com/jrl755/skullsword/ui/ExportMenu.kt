package com.jrl755.skullsword.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jrl755.skullsword.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class ExportDispatcher(
    val sendTextMessage: (body: String) -> Unit,
    val sendEmail: (subject: String, body: String) -> Unit,
    val saveToDriveOrFiles: (suggestedFilename: String, content: String) -> Unit,
    val sendQuickShare: (subject: String, body: String) -> Unit,
)

@Composable
internal fun rememberExportDispatcher(
    onShowMessage: (String) -> Unit,
): ExportDispatcher {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val noEmailMsg = stringResource(R.string.snackbar_no_email_app)
    val noSmsMsg = stringResource(R.string.snackbar_no_sms_app)
    val savedFileMsg = stringResource(R.string.snackbar_saved_to_file)
    val saveFailedMsg = stringResource(R.string.snackbar_save_file_failed)
    val copiedMsg = stringResource(R.string.snackbar_copied)

    var pendingContent by remember { mutableStateOf<String?>(null) }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain"),
    ) { uri ->
        val content = pendingContent
        pendingContent = null
        if (uri == null || content == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                writeExportToUri(context, uri, content)
            }
            if (result.isSuccess) {
                onShowMessage(savedFileMsg)
            } else {
                onShowMessage(saveFailedMsg)
            }
        }
    }

    return remember(context, clipboard, createDocumentLauncher, noEmailMsg, noSmsMsg, copiedMsg) {
        ExportDispatcher(
            sendTextMessage = { body ->
                if (!textAdventureMessage(context, body)) {
                    clipboard.setText(AnnotatedString(body))
                    onShowMessage(noSmsMsg)
                }
            },
            sendEmail = { subject, body ->
                if (!emailAdventureText(context, subject, body)) {
                    clipboard.setText(AnnotatedString(body))
                    onShowMessage(noEmailMsg)
                }
            },
            saveToDriveOrFiles = { suggestedFilename, content ->
                pendingContent = content
                createDocumentLauncher.launch(suggestedFilename)
            },
            sendQuickShare = { subject, body ->
                if (!quickShareAdventureText(context, subject, body)) {
                    clipboard.setText(AnnotatedString(body))
                    onShowMessage(copiedMsg)
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExportBottomSheet(
    onDismissRequest: () -> Unit,
    onTextMessage: () -> Unit,
    onEmail: () -> Unit,
    onSaveToDrive: () -> Unit,
    onQuickShare: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.export_sheet_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Top,
            ) {
                ExportSheetVectorOption(
                    icon = Icons.AutoMirrored.Filled.Send,
                    label = stringResource(R.string.action_text_message),
                    modifier = Modifier.weight(1f).testTag("export_option_sms"),
                    onClick = {
                        onDismissRequest()
                        onTextMessage()
                    },
                )
                ExportSheetVectorOption(
                    icon = Icons.Filled.Email,
                    label = stringResource(R.string.action_email),
                    modifier = Modifier.weight(1f).testTag("export_option_email"),
                    onClick = {
                        onDismissRequest()
                        onEmail()
                    },
                )
                ExportSheetDrawableOption(
                    iconRes = R.drawable.ic_save_to_drive,
                    label = stringResource(R.string.action_save_to_drive),
                    modifier = Modifier.weight(1f).testTag("export_option_drive"),
                    onClick = {
                        onDismissRequest()
                        onSaveToDrive()
                    },
                )
                ExportSheetDrawableOption(
                    iconRes = R.drawable.ic_quick_share,
                    label = stringResource(R.string.action_quick_share),
                    modifier = Modifier.weight(1f).testTag("export_option_quick_share"),
                    onClick = {
                        onDismissRequest()
                        onQuickShare()
                    },
                )
            }
        }
    }
}

@Composable
private fun ExportSheetVectorOption(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    ExportSheetOptionShell(label = label, modifier = modifier, onClick = onClick) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(26.dp),
        )
    }
}

@Composable
private fun ExportSheetDrawableOption(
    iconRes: Int,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    ExportSheetOptionShell(label = label, modifier = modifier, onClick = onClick) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(26.dp),
        )
    }
}

@Composable
private fun ExportSheetOptionShell(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    iconContent: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            modifier = Modifier.size(56.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
        ) {
            Box(contentAlignment = Alignment.Center) {
                iconContent()
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
