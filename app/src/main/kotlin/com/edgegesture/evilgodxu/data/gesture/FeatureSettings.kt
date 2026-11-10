package com.edgegesture.evilgodxu.data.gesture

import android.content.Context
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// 【EG-FEATURE 功能层】分段手势开关 / 震动模式 / 扩展面板位置的公共定义。
// 全部写入上游同一个 gestureDataStore，不新建数据库、不申请任何新权限。

/** 分段唯一标识：left_1 / right_2 / bottom_3 ... */
fun segmentId(position: EdgePosition, segmentIndex: Int): String =
    "${position.name.lowercase()}_${segmentIndex.coerceIn(0, 2) + 1}"

/** 震动反馈模式 */
enum class VibrationMode(val value: String) {
    /** 随系统设置：使用系统预设触感，遵循系统触感强度与开关 */
    SYSTEM("system"),

    /** 自定义：按用户设定的振幅震动 */
    CUSTOM("custom");

    companion object {
        fun from(value: String?): VibrationMode = entries.find { it.value == value } ?: SYSTEM
    }
}

/** 扩展面板在屏幕上的 9 个锚点位置（3x3 九宫格） */
enum class ExpandPanelPosition(val value: String) {
    TOP_START("top_start"),
    TOP_CENTER("top_center"),
    TOP_END("top_end"),
    CENTER_START("center_start"),
    CENTER("center"),
    CENTER_END("center_end"),
    BOTTOM_START("bottom_start"),
    BOTTOM_CENTER("bottom_center"),
    BOTTOM_END("bottom_end");

    companion object {
        fun from(value: String?): ExpandPanelPosition =
            entries.find { it.value == value } ?: BOTTOM_CENTER
    }
}

/** 该分段的手势总开关是否打开；默认未写入任何键 = 全部关闭 */
fun GestureSettingsState.isSegmentEnabled(position: EdgePosition, segmentIndex: Int): Boolean =
    segmentEnabled.contains(segmentId(position, segmentIndex))

fun GestureSettingsState.resolvedVibrationMode(): VibrationMode = VibrationMode.from(vibrationMode)

fun GestureSettingsState.resolvedPanelPosition(): ExpandPanelPosition =
    ExpandPanelPosition.from(expandPanelPosition)

/**
 * 【EG-FEATURE 5.2.2-11 / 5.3.0-25】扩展面板弹出 / 收起动画时长。
 * 照峦鸣抽屉的抽屉动画统一运动语言：进场 = 20% 自身高度位移 +
 * 0.92→1.0 缩放 + 渐显（quint-out 减速）；出场 = 同三件套反向
 * （quint-in 加速）。三档只变时长，不再各用一套曲线。
 * 渐显/渐隐时长取位移的 0.8 倍；dismissDelayMs 比出场时长多留 20ms，
 * 等动画播完再移除悬浮窗，避免半途闪断或空等。
 */
enum class ExpandPanelAnimationSpeed(
    val value: String,
    val enterMs: Int,
    val exitMs: Int,
    val dismissDelayMs: Long
) {
    FAST("fast", 150, 110, 130L),
    NORMAL("normal", 280, 200, 220L),
    ELEGANT("elegant", 420, 300, 320L);

    companion object {
        fun from(value: String?): ExpandPanelAnimationSpeed =
            entries.find { it.value == value } ?: NORMAL
    }
}

fun GestureSettingsState.resolvedPanelAnimationSpeed(): ExpandPanelAnimationSpeed =
    ExpandPanelAnimationSpeed.from(expandPanelAnimationSpeed)

// ---------------- 持久化 ----------------

/** 保存单个分段的手势开关（默认关闭，关闭时移除键） */
suspend fun Context.saveSegmentGestureEnabled(
    position: EdgePosition,
    segmentIndex: Int,
    enabled: Boolean
) = withContext(Dispatchers.IO) {
    val key = GestureSettingsKeys.segmentKey(position, segmentIndex)
    gestureDataStore.edit { prefs ->
        if (enabled) prefs[key] = true else prefs.minusAssign(key)
    }
}

suspend fun Context.saveVibrationMode(mode: VibrationMode) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        prefs[GestureSettingsKeys.VIBRATION_MODE] = mode.value
    }
}

suspend fun Context.saveVibrationStrength(strength: Int) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        prefs[GestureSettingsKeys.VIBRATION_STRENGTH] = strength.coerceIn(1, 255)
    }
}

suspend fun Context.saveExpandPanelPosition(position: ExpandPanelPosition) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        prefs[GestureSettingsKeys.EXPAND_PANEL_POSITION] = position.value
    }
}

suspend fun Context.saveExpandPanelOffsetDp(offset: Int) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        prefs[GestureSettingsKeys.EXPAND_PANEL_OFFSET_DP] = offset.coerceIn(0, 120)
    }
}

suspend fun Context.saveExpandPanelAnimationSpeed(speed: ExpandPanelAnimationSpeed) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        prefs[GestureSettingsKeys.EXPAND_PANEL_ANIMATION_SPEED] = speed.value
    }
}
