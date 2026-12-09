package com.edgegesture.evilgodxu.screens.expandpanel

// 【5.3.3-34】扩展面板设置页 UI 状态：
// pickerIndex         → 应用选择器
// slotChoiceIndex     → 「选应用 / 选快捷方式 / 清除」分流（5.3.2 重构时丢失，本版植回）
// shortcutPickerIndex → 指定快捷方式选择器（可调用峦鸣抽屉等第三方 picker）
data class ExpandPanelUiState(
    val pickerIndex: Int? = null,
    val slotChoiceIndex: Int? = null,
    val shortcutPickerIndex: Int? = null,
)
