package com.edgegesture.evilgodxu.screens.settings.component.dialog

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edgegesture.evilgodxu.R
import com.edgegesture.evilgodxu.appContainer
import com.edgegesture.evilgodxu.ui.component.AppDialog
import com.edgegesture.evilgodxu.ui.component.AppDialogButton
import kotlinx.coroutines.launch

@Composable
fun GestureConfigDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showImportConfirm by remember { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<ByteArray?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    // 在组合阶段解析字符串资源，协程内无法调用 stringResource
    val exportFailedMessage = stringResource(R.string.gesture_config_export_failed)
    val exportErrorTemplate = stringResource(R.string.gesture_config_export_error)
    val exportSuccessMessage = stringResource(R.string.gesture_config_export_success)
    val importFailedReadMessage = stringResource(R.string.gesture_config_import_failed_read)
    val importErrorTemplate = stringResource(R.string.gesture_config_import_error)
    val emptyMessage = stringResource(R.string.gesture_config_empty)
    val importSuccessMessage = stringResource(R.string.gesture_config_import_success)

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use {
                    it.write(context.appContainer.configTransfer.export())
                } ?: error(exportFailedMessage)
            }.onFailure {
                message = exportErrorTemplate.format(it.message ?: "")
            }.onSuccess {
                message = exportSuccessMessage
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error(importFailedReadMessage)
            }.onFailure {
                message = importErrorTemplate.format(it.message ?: "")
            }.onSuccess {
                pendingImport = it
                showImportConfirm = true
            }
        }
    }

    AppDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.gesture_config_title),
        buttons = {
            AppDialogButton(
                label = stringResource(R.string.gesture_config_import),
                onClick = { importLauncher.launch(arrayOf("application/json", "text/json")) },
            )
            AppDialogButton(
                label = stringResource(R.string.gesture_config_export),
                primary = true,
                onClick = { exportLauncher.launch("edgegesture-config.json") },
            )
        },
    ) {
        Text(
            text = stringResource(R.string.gesture_config_desc),
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        message?.let {
            Text(
                text = it,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
            )
        }
    }

    if (showImportConfirm) {
        val closeConfirm = {
            showImportConfirm = false
            pendingImport = null
        }
        AppDialog(
            onDismiss = closeConfirm,
            title = stringResource(R.string.gesture_config_import_confirm_title),
            buttons = {
                AppDialogButton(
                    label = stringResource(R.string.dialog_cancel),
                    onClick = closeConfirm,
                )
                AppDialogButton(
                    label = stringResource(R.string.gesture_config_import_confirm_continue),
                    primary = true,
                    onClick = {
                        showImportConfirm = false
                        scope.launch {
                            runCatching {
                                context.appContainer.configTransfer.import(pendingImport ?: error(emptyMessage))
                            }.onFailure {
                                message = importErrorTemplate.format(it.message ?: "")
                            }.onSuccess {
                                message = importSuccessMessage
                            }
                            pendingImport = null
                        }
                    },
                )
            },
        ) {
            Text(
                text = stringResource(R.string.gesture_config_import_confirm_desc),
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
