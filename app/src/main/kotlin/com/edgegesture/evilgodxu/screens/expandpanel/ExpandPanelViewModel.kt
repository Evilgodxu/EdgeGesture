package com.edgegesture.evilgodxu.screens.expandpanel

import com.edgegesture.evilgodxu.data.gesture.ExpandPanelAnimationSpeed
import com.edgegesture.evilgodxu.data.gesture.ExpandPanelPosition
import com.edgegesture.evilgodxu.data.gesture.GestureSettingsState
import com.edgegesture.evilgodxu.data.gesture.clearExpandPanelSlot
import com.edgegesture.evilgodxu.data.gesture.gestureSettingsFlow
import com.edgegesture.evilgodxu.data.gesture.saveExpandPanelAnimationSpeed
import com.edgegesture.evilgodxu.data.gesture.saveExpandPanelOffsetDp
import com.edgegesture.evilgodxu.data.gesture.saveExpandPanelPosition

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.edgegesture.evilgodxu.data.gesture.ExpandPanelShortcutsState
import com.edgegesture.evilgodxu.data.gesture.expandPanelShortcutsFlow
import com.edgegesture.evilgodxu.data.gesture.saveExpandPanelShortcut
import com.edgegesture.evilgodxu.data.gesture.saveExpandPanelShortcutFreeform
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// 扩展面板设置页 ViewModel：订阅快捷方式配置流，集中处理快捷方式保存
class ExpandPanelViewModel(
    application: Application,
) : AndroidViewModel(application) {

    private val context get() = getApplication<Application>().applicationContext

    val shortcuts: StateFlow<ExpandPanelShortcutsState?> = context.expandPanelShortcutsFlow()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null,
        )

    // 【EG-FEATURE】显示位置与偏移同样来自 gestureDataStore
    val settings: StateFlow<GestureSettingsState?> = context.gestureSettingsFlow()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null,
        )

    // 保存单个快捷方式（包名为 null 时清空槽位）
    fun saveShortcut(index: Int, packageName: String?) {
        viewModelScope.launch {
            context.saveExpandPanelShortcut(index, packageName)
        }
    }

    // 保存单个快捷方式的小窗启动开关
    fun saveShortcutFreeform(index: Int, enabled: Boolean) {
        viewModelScope.launch {
            context.saveExpandPanelShortcutFreeform(index, enabled)
        }
    }

    // 【EG-FEATURE】保存扩展面板显示位置 / 距边缘偏移
    fun savePanelPosition(position: ExpandPanelPosition) {
        viewModelScope.launch {
            context.saveExpandPanelPosition(position)
        }
    }

    fun savePanelOffset(offset: Int) {
        viewModelScope.launch {
            context.saveExpandPanelOffsetDp(offset)
        }
    }

    // 【EG-FEATURE 5.2.2-11】弹出动画时长档位
    fun saveAnimationSpeed(speed: ExpandPanelAnimationSpeed) {
        viewModelScope.launch {
            context.saveExpandPanelAnimationSpeed(speed)
        }
    }

    // 【EG-FEATURE 5.2.2-11】清空单个槽位（应用 / 快捷方式 / 小窗开关）
    fun clearSlot(index: Int) {
        viewModelScope.launch {
            context.clearExpandPanelSlot(index)
        }
    }
}
