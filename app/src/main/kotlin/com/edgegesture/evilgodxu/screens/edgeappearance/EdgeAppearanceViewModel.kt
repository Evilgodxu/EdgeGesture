package com.edgegesture.evilgodxu.screens.edgeappearance

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.edgegesture.evilgodxu.data.gesture.GestureSettingsState
import com.edgegesture.evilgodxu.data.gesture.gestureSettingsFlow
import com.edgegesture.evilgodxu.data.gesture.saveBarBottomMargin
import com.edgegesture.evilgodxu.data.gesture.saveBarColor
import com.edgegesture.evilgodxu.data.gesture.saveBarHeight
import com.edgegesture.evilgodxu.data.gesture.saveBarVisible
import com.edgegesture.evilgodxu.data.gesture.saveBarWidth
import com.edgegesture.evilgodxu.data.gesture.saveFeedbackEnabled
import com.edgegesture.evilgodxu.data.gesture.saveFeedbackSegmentColor
import com.edgegesture.evilgodxu.data.gesture.saveFeedbackTransparency
import com.edgegesture.evilgodxu.data.gesture.saveFeedbackWidth
import com.edgegesture.evilgodxu.data.gesture.saveSegmentGap
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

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

// 反馈与小白条二级页 ViewModel：订阅手势设置流，集中处理该页的所有保存操作
class EdgeAppearanceViewModel(
    application: Application,
) : AndroidViewModel(application) {

    private val context get() = getApplication<Application>().applicationContext

    val settings: StateFlow<GestureSettingsState?> = context.gestureSettingsFlow()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null,
        )

    fun onEdgeAppearanceEvent(event: EdgeAppearanceEvent) {
        viewModelScope.launch {
            when (event) {
                is EdgeAppearanceEvent.SetFeedbackEnabled ->
                    context.saveFeedbackEnabled(event.enabled)

                is EdgeAppearanceEvent.SetFeedbackWidth -> context.saveFeedbackWidth(event.widthDp)
                is EdgeAppearanceEvent.SetFeedbackSegmentColor ->
                    context.saveFeedbackSegmentColor(event.segmentIndex, event.color)

                is EdgeAppearanceEvent.SetFeedbackTransparency ->
                    context.saveFeedbackTransparency(event.transparency)

                is EdgeAppearanceEvent.SetSegmentGap -> context.saveSegmentGap(event.gapDp)
                is EdgeAppearanceEvent.SetBarVisible -> context.saveBarVisible(event.visible)
                is EdgeAppearanceEvent.SetBarWidth -> context.saveBarWidth(event.widthDp)
                is EdgeAppearanceEvent.SetBarHeight -> context.saveBarHeight(event.heightDp)
                is EdgeAppearanceEvent.SetBarBottomMargin ->
                    context.saveBarBottomMargin(event.marginDp)

                is EdgeAppearanceEvent.SetBarColor -> context.saveBarColor(event.color)
            }
        }
    }
}
