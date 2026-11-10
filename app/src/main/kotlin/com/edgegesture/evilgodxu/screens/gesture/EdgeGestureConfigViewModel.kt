package com.edgegesture.evilgodxu.screens.gesture

import android.app.Application
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.edgegesture.evilgodxu.data.gesture.EdgePosition
import com.edgegesture.evilgodxu.data.gesture.GestureAction
import com.edgegesture.evilgodxu.data.gesture.GestureSettingsState
import com.edgegesture.evilgodxu.data.gesture.gestureSettingsFlow
import com.edgegesture.evilgodxu.data.gesture.saveBottomEdgeHeight
import com.edgegesture.evilgodxu.data.gesture.saveBottomEdgeWidthPercent
import com.edgegesture.evilgodxu.data.gesture.saveEdgeGesture
import com.edgegesture.evilgodxu.data.gesture.saveSegmentGestureEnabled
import com.edgegesture.evilgodxu.data.gesture.saveLaunchAppTarget
import com.edgegesture.evilgodxu.data.gesture.saveLaunchAppFreeform
import com.edgegesture.evilgodxu.data.gesture.saveLeftEdgeHeightPercent
import com.edgegesture.evilgodxu.data.gesture.saveLeftEdgePositionPercent
import com.edgegesture.evilgodxu.data.gesture.saveLeftEdgeWidth
import com.edgegesture.evilgodxu.data.gesture.saveLeftSegmentCount
import com.edgegesture.evilgodxu.data.gesture.saveRemindMinutes
import com.edgegesture.evilgodxu.data.gesture.saveRightEdgeHeightPercent
import com.edgegesture.evilgodxu.data.gesture.saveRightEdgePositionPercent
import com.edgegesture.evilgodxu.data.gesture.saveRightEdgeWidth
import com.edgegesture.evilgodxu.data.gesture.saveRightSegmentCount
import com.edgegesture.evilgodxu.data.gesture.saveBottomSegmentCount
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// 单边缘配置页 ViewModel：订阅手势设置流，集中处理该页的所有保存操作
class EdgeGestureConfigViewModel(
    application: Application,
) : AndroidViewModel(application) {

    private val context get() = getApplication<Application>().applicationContext

    val settings: StateFlow<GestureSettingsState?> = context.gestureSettingsFlow()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null,
        )

    // 保存边缘宽度（底部边缘对应高度槽）
    fun saveWidth(edgeType: EdgeType, value: Int) {
        viewModelScope.launch {
            when (edgeType) {
                EdgeType.LEFT -> context.saveLeftEdgeWidth(value)
                EdgeType.RIGHT -> context.saveRightEdgeWidth(value)
                EdgeType.BOTTOM -> context.saveBottomEdgeHeight(value)
            }
        }
    }

    // 保存边缘高度百分比（底部边缘对应宽度百分比槽）
    fun saveHeightPercent(edgeType: EdgeType, value: Int) {
        viewModelScope.launch {
            when (edgeType) {
                EdgeType.LEFT -> context.saveLeftEdgeHeightPercent(value)
                EdgeType.RIGHT -> context.saveRightEdgeHeightPercent(value)
                EdgeType.BOTTOM -> context.saveBottomEdgeWidthPercent(value)
            }
        }
    }

    // 保存边缘位置百分比（底部边缘无此设置）
    fun savePositionPercent(edgeType: EdgeType, value: Int) {
        viewModelScope.launch {
            when (edgeType) {
                EdgeType.LEFT -> context.saveLeftEdgePositionPercent(value)
                EdgeType.RIGHT -> context.saveRightEdgePositionPercent(value)
                EdgeType.BOTTOM -> {}
            }
        }
    }

    // 保存分段数量
    fun saveSegmentCount(edgeType: EdgeType, count: Int) {
        viewModelScope.launch {
            when (edgeType) {
                EdgeType.LEFT -> context.saveLeftSegmentCount(count)
                EdgeType.RIGHT -> context.saveRightSegmentCount(count)
                EdgeType.BOTTOM -> context.saveBottomSegmentCount(count)
            }
        }
    }

    // 【EG-FEATURE】保存分段手势开关
    fun saveSegmentEnabled(edgeType: EdgeType, segment: Int, enabled: Boolean) {
        val position = when (edgeType) {
            EdgeType.LEFT -> EdgePosition.LEFT
            EdgeType.RIGHT -> EdgePosition.RIGHT
            EdgeType.BOTTOM -> EdgePosition.BOTTOM
        }
        viewModelScope.launch {
            context.saveSegmentGestureEnabled(position, segment - 1, enabled)
        }
    }

    // 保存手势动作
    fun saveGestureAction(key: Preferences.Key<String>, action: GestureAction) {
        viewModelScope.launch {
            context.saveEdgeGesture(key, action)
        }
    }

    // 保存启动应用动作绑定的目标包名
    fun saveLaunchAppTarget(key: Preferences.Key<String>, packageName: String?) {
        viewModelScope.launch {
            context.saveLaunchAppTarget(key, packageName)
        }
    }

    // 保存启动应用动作是否以小窗模式启动
    fun saveLaunchAppFreeform(key: Preferences.Key<String>, enabled: Boolean) {
        viewModelScope.launch {
            context.saveLaunchAppFreeform(key, enabled)
        }
    }

    // 保存定时提醒动作的分钟数
    fun saveRemindMinutes(key: Preferences.Key<String>, minutes: Int) {
        viewModelScope.launch {
            context.saveRemindMinutes(key, minutes)
        }
    }
}
