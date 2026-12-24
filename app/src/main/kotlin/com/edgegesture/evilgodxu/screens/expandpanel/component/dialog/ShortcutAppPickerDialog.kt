package com.edgegesture.evilgodxu.screens.expandpanel.component.dialog

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.edgegesture.evilgodxu.R
import com.edgegesture.evilgodxu.screens.gesture.service.expandpanel.AppPickerScreen
import com.edgegesture.evilgodxu.ui.component.AppDialog

// 快捷方式槽位的应用选择器：选中即保存，长按项可直接启动
@Composable
fun ShortcutAppPickerDialog(
    onAppSelected: (String) -> Unit,
    onLaunchApp: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AppDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.expand_panel_app_picker_title),
        onClose = onDismiss,
        scrollable = false,
    ) {
        AppPickerScreen(
            onAppSelected = onAppSelected,
            onLaunchApp = onLaunchApp,
            onCancel = onDismiss,
            showHeader = false,
        )
    }
}
