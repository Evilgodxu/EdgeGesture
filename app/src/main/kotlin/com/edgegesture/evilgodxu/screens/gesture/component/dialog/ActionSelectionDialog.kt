package com.edgegesture.evilgodxu.screens.gesture.component.dialog

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.edgegesture.evilgodxu.R
import com.edgegesture.evilgodxu.data.gesture.GestureAction
import com.edgegesture.evilgodxu.screens.gesture.components.ShortcutSelectionDialog

// 动作选择对话框
// 「定时提醒」不直接选中，而是展开二级对话框调整分钟数后回传
@Composable
fun ActionSelectionDialog(
    currentAction: GestureAction,
    currentRemindMinutes: Int,
    shortcutSlotKey: String = "",
    onDismiss: () -> Unit,
    onActionSelected: (GestureAction) -> Unit,
    onRemindConfirmed: (Int) -> Unit,
    getActionDisplayName: @Composable (GestureAction) -> String
) {
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var showRemindDialog by remember { mutableStateOf(false) }
    var showShortcutDialog by remember { mutableStateOf(false) }

    if (showRemindDialog) {
        // 二级对话框：调整定时提醒分钟数
        RemindTimerDialog(
            initialMinutes = currentRemindMinutes,
            onDismiss = { showRemindDialog = false },
            onConfirm = onRemindConfirmed
        )
        return
    }

    if (showShortcutDialog) {
        // 【EG-FEATURE】二级对话框：选择快捷方式（内置 / 静态 App Shortcuts / 传统 picker）
        ShortcutSelectionDialog(
            slotKey = shortcutSlotKey,
            onDismiss = { showShortcutDialog = false },
            onConfirmed = {
                showShortcutDialog = false
                onActionSelected(GestureAction.SHORTCUT)
            }
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(R.string.gesture_select_action_title),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 【EG-FEATURE 5.3.0】屏幕翻译枚举已由上游删除，小窗模式降级为普通启动，
                // 保留 FREEFORM_MODE 枚举兼容旧配置，但不再出现在选择列表。
                GestureAction.entries
                    .filter { it != GestureAction.FREEFORM_MODE }
                    .forEach { action ->
                    val isSelected = action == currentAction
                    Text(
                        text = getActionDisplayName(action),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                when {
                                    isSelected && isDarkTheme -> MaterialTheme.colorScheme.primaryContainer
                                    isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                    else -> MaterialTheme.colorScheme.surface
                                }
                            )
                            .clickable {
                                when (action) {
                                    // 定时提醒需先在二级对话框确定分钟数
                                    GestureAction.REMIND -> showRemindDialog = true
                                    // 【EG-FEATURE】快捷方式先选择目标，再回传 SHORTCUT
                                    GestureAction.SHORTCUT -> showShortcutDialog = true
                                    else -> onActionSelected(action)
                                }
                            }
                            .padding(vertical = 14.dp),
                        textAlign = TextAlign.Center,
                        color = when {
                            isSelected && isDarkTheme -> MaterialTheme.colorScheme.onPrimaryContainer
                            isSelected -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        },
        confirmButton = {}
    )
}
