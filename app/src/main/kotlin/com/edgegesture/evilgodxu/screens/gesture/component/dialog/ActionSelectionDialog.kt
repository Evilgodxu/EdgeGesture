package com.edgegesture.evilgodxu.screens.gesture.component.dialog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.edgegesture.evilgodxu.R
import com.edgegesture.evilgodxu.data.gesture.GestureAction
import com.edgegesture.evilgodxu.ui.component.AppDialog
import com.edgegesture.evilgodxu.ui.component.DialogOption

// 动作选择对话框：统一走 AppDialog + DialogOption
// 「定时提醒」不直接选中，而是展开二级对话框调整分钟数后回传
@Composable
fun ActionSelectionDialog(
    currentAction: GestureAction,
    currentRemindMinutes: Int,
    onDismiss: () -> Unit,
    onActionSelected: (GestureAction) -> Unit,
    onRemindConfirmed: (Int) -> Unit,
    getActionDisplayName: @Composable (GestureAction) -> String
) {
    var showRemindDialog by remember { mutableStateOf(false) }

    if (showRemindDialog) {
        // 二级对话框：调整定时提醒分钟数
        RemindTimerDialog(
            initialMinutes = currentRemindMinutes,
            onDismiss = { showRemindDialog = false },
            onConfirm = onRemindConfirmed
        )
        return
    }

    AppDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.gesture_select_action_title),
    ) {
        GestureAction.entries.forEach { action ->
            DialogOption(
                label = getActionDisplayName(action),
                selected = action == currentAction,
                onClick = {
                    if (action == GestureAction.REMIND) {
                        // 定时提醒需先在二级对话框确定分钟数
                        showRemindDialog = true
                    } else {
                        onActionSelected(action)
                    }
                },
            )
        }
    }
}
