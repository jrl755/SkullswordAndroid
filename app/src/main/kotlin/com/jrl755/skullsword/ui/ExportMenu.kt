package com.jrl755.skullsword.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.jrl755.skullsword.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class ExportDispatcher(
    val sendTextMessage: (body: String) -> Unit,
    val sendEmail: (subject: String, body: String) -> Unit,
    val saveToDriveOrFiles: (suggestedFilename: String, content: String) -> Unit,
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

    return remember(context, clipboard, createDocumentLauncher, noEmailMsg, noSmsMsg) {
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
        )
    }
}

@Composable
internal fun ExportDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    onTextMessage: () -> Unit,
    onEmail: () -> Unit,
    onSaveToDrive: () -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
    ) {
        DropdownMenuItem(
            modifier = Modifier.testTag("export_option_sms"),
            leadingIcon = {
                Icon(
                    Icons.AutoMirrored.Filled.Send,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            },
            text = { Text(stringResource(R.string.action_text_message)) },
            onClick = {
                onDismissRequest()
                onTextMessage()
            },
        )
        DropdownMenuItem(
            modifier = Modifier.testTag("export_option_email"),
            leadingIcon = {
                Icon(
                    Icons.Filled.Email,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            },
            text = { Text(stringResource(R.string.action_email)) },
            onClick = {
                onDismissRequest()
                onEmail()
            },
        )
        DropdownMenuItem(
            modifier = Modifier.testTag("export_option_drive"),
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_save_to_drive),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            },
            text = { Text(stringResource(R.string.action_save_to_drive)) },
            onClick = {
                onDismissRequest()
                onSaveToDrive()
            },
        )
    }
}
