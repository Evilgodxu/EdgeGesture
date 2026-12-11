package com.edgegesture.evilgodxu.screens.gesture

// 触发反馈与底部小白条的设置事件：界面只上报意图，落库映射由 ViewModel 承担。
// 颜色与透明度分开成事件，避免一次写入把另一项覆盖回旧值
sealed interface EdgeAppearanceEvent {
    data class SetFeedbackEnabled(val enabled: Boolean) : EdgeAppearanceEvent
    data class SetFeedbackWidth(val widthDp: Int) : EdgeAppearanceEvent
    // 段号从 0 起：0/1/2 对应第1/2/3段
    data class SetFeedbackSegmentColor(val segmentIndex: Int, val color: Int) : EdgeAppearanceEvent
    data class SetFeedbackTransparency(val transparency: Int) : EdgeAppearanceEvent
    data class SetSegmentGap(val gapDp: Int) : EdgeAppearanceEvent
    data class SetBarVisible(val visible: Boolean) : EdgeAppearanceEvent
    data class SetBarWidth(val widthDp: Int) : EdgeAppearanceEvent
    data class SetBarHeight(val heightDp: Int) : EdgeAppearanceEvent
    data class SetBarBottomMargin(val marginDp: Int) : EdgeAppearanceEvent
    data class SetBarColor(val color: Int) : EdgeAppearanceEvent
}
