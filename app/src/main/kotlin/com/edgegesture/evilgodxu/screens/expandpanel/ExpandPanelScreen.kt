package com.edgegesture.evilgodxu.screens.expandpanel

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.edgegesture.evilgodxu.data.gesture.ExpandPanelLabelKeys
import com.edgegesture.evilgodxu.data.gesture.ExpandPanelTargetKeys
import com.edgegesture.evilgodxu.screens.expandpanel.assembly.ExpandPanelAssembly
import com.edgegesture.evilgodxu.screens.expandpanel.component.dialog.ShortcutAppPickerDialog
import com.edgegesture.evilgodxu.screens.gesture.components.ShortcutSelectionDialog
import com.edgegesture.evilgodxu.screens.gesture.service.FreeformAppLauncher
import com.edgegesture.evilgodxu.screens.gesture.service.expandpanel.ExpandPanelSlotChoiceDialog

// 页面入口：状态与事件上提；槽位分流、应用选择器、快捷方式选择器挂在骨架层
// 【5.3.3-34】5.3.2 重构后本页只剩「选应用」，把 -11 的「槽位放指定快捷方式」植回。
@Composable
fun ExpandPanelScreen(
    onNavigateBack: () -> Unit,
    viewModel: ExpandPanelViewModel = viewModel(),
) {
    val context = LocalContext.current
    val freeformAppLauncher = remember(context) { FreeformAppLauncher(context) }
    val shortcuts by viewModel.shortcuts.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ExpandPanelAssembly(
        state = shortcuts,
        onBack = onNavigateBack,
        onPickShortcut = viewModel::showSlotChoice,
        onSaveShortcut = viewModel::saveShortcut,
        onFreeformToggle = viewModel::saveShortcutFreeform,
    )

    val slotChoiceIndex = uiState.slotChoiceIndex
    if (slotChoiceIndex != null) {
        ExpandPanelSlotChoiceDialog(
            occupied = shortcuts?.shortcuts?.getOrNull(slotChoiceIndex) != null ||
                shortcuts?.shortcutUris?.getOrNull(slotChoiceIndex) != null,
            onChooseApp = viewModel::chooseApp,
            onChooseShortcut = viewModel::chooseShortcut,
            onClear = { viewModel.clearSlot(slotChoiceIndex) },
            onDismiss = viewModel::dismissSlotChoice,
        )
    }

    val pickerIndex = uiState.pickerIndex
    if (pickerIndex != null) {
        ShortcutAppPickerDialog(
            onAppSelected = { packageName ->
                // 先落库再关闭：关闭会重置槽位下标
                viewModel.saveShortcut(pickerIndex, packageName)
                viewModel.dismissAppPicker()
            },
            onLaunchApp = { packageName ->
                freeformAppLauncher.launch(packageName, false)
                viewModel.dismissAppPicker()
            },
            onDismiss = viewModel::dismissAppPicker,
        )
    }

    val shortcutPickerIndex = uiState.shortcutPickerIndex
    if (shortcutPickerIndex != null) {
        val targetKey = ExpandPanelTargetKeys.forSlot(shortcutPickerIndex)
        val labelKey = ExpandPanelLabelKeys.forSlot(shortcutPickerIndex)
        if (targetKey != null && labelKey != null) {
            // 设置页是 Activity，可用 rememberLauncherForActivityResult 调起
            // 峦鸣抽屉等第三方 ACTION_CREATE_SHORTCUT 选择器；结果直接写入槽位键。
            ShortcutSelectionDialog(
                slotKey = "expand_panel_slot_${shortcutPickerIndex + 1}",
                selectionKeys = targetKey to labelKey,
                includeBuiltin = false,
                onDismiss = viewModel::dismissShortcutPicker,
                onConfirmed = viewModel::dismissShortcutPicker,
            )
        }
    }
}
