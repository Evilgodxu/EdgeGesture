package com.edgegesture.evilgodxu.data.gesture

import android.content.Context
import android.content.pm.ApplicationInfo
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

val Context.gestureDataStore: DataStore<Preferences> by preferencesDataStore(name = "gesture_settings")

object GestureSettingsKeys {
    val GESTURE_ENABLED = booleanPreferencesKey("gesture_enabled")
    val HIDE_OVERLAY = booleanPreferencesKey("hide_overlay")
    val HIDE_FROM_RECENTS = booleanPreferencesKey("hide_from_recents")
    val AVOID_KEYBOARD_OVERLAP = booleanPreferencesKey("avoid_keyboard_overlap")

    // 左侧边缘设置
    val LEFT_EDGE_WIDTH = intPreferencesKey("left_edge_width")
    val LEFT_EDGE_HEIGHT_PERCENT = intPreferencesKey("left_edge_height_percent")
    val LEFT_EDGE_POSITION_PERCENT = intPreferencesKey("left_edge_position_percent")
    val LEFT_SEGMENT_COUNT = intPreferencesKey("left_segment_count")

    // 右侧边缘设置
    val RIGHT_EDGE_WIDTH = intPreferencesKey("right_edge_width")
    val RIGHT_EDGE_HEIGHT_PERCENT = intPreferencesKey("right_edge_height_percent")
    val RIGHT_EDGE_POSITION_PERCENT = intPreferencesKey("right_edge_position_percent")
    val RIGHT_SEGMENT_COUNT = intPreferencesKey("right_segment_count")

    // 底部边缘设置
    val BOTTOM_EDGE_HEIGHT = intPreferencesKey("bottom_edge_height")
    val BOTTOM_EDGE_WIDTH_PERCENT = intPreferencesKey("bottom_edge_width_percent")
    val BOTTOM_SEGMENT_COUNT = intPreferencesKey("bottom_segment_count")

    // 手势操作设置（第1段）
    val LEFT_SWIPE_RIGHT = stringPreferencesKey("left_swipe_right")
    val LEFT_SWIPE_RIGHT_LONG = stringPreferencesKey("left_swipe_right_long")
    val LEFT_SWIPE_UP = stringPreferencesKey("left_swipe_up")
    val LEFT_SWIPE_UP_LONG = stringPreferencesKey("left_swipe_up_long")
    val LEFT_SWIPE_DOWN = stringPreferencesKey("left_swipe_down")
    val LEFT_SWIPE_DOWN_LONG = stringPreferencesKey("left_swipe_down_long")

    val RIGHT_SWIPE_LEFT = stringPreferencesKey("right_swipe_left")
    val RIGHT_SWIPE_LEFT_LONG = stringPreferencesKey("right_swipe_left_long")
    val RIGHT_SWIPE_UP = stringPreferencesKey("right_swipe_up")
    val RIGHT_SWIPE_UP_LONG = stringPreferencesKey("right_swipe_up_long")
    val RIGHT_SWIPE_DOWN = stringPreferencesKey("right_swipe_down")
    val RIGHT_SWIPE_DOWN_LONG = stringPreferencesKey("right_swipe_down_long")

    val BOTTOM_SWIPE_UP = stringPreferencesKey("bottom_swipe_up")
    val BOTTOM_SWIPE_UP_LONG = stringPreferencesKey("bottom_swipe_up_long")
    val BOTTOM_SWIPE_LEFT = stringPreferencesKey("bottom_swipe_left")
    val BOTTOM_SWIPE_LEFT_LONG = stringPreferencesKey("bottom_swipe_left_long")
    val BOTTOM_SWIPE_RIGHT = stringPreferencesKey("bottom_swipe_right")
    val BOTTOM_SWIPE_RIGHT_LONG = stringPreferencesKey("bottom_swipe_right_long")

    // 左侧手势操作设置（第2段）
    val LEFT_2_SWIPE_RIGHT = stringPreferencesKey("left_2_swipe_right")
    val LEFT_2_SWIPE_RIGHT_LONG = stringPreferencesKey("left_2_swipe_right_long")
    val LEFT_2_SWIPE_UP = stringPreferencesKey("left_2_swipe_up")
    val LEFT_2_SWIPE_UP_LONG = stringPreferencesKey("left_2_swipe_up_long")
    val LEFT_2_SWIPE_DOWN = stringPreferencesKey("left_2_swipe_down")
    val LEFT_2_SWIPE_DOWN_LONG = stringPreferencesKey("left_2_swipe_down_long")

    // 左侧手势操作设置（第3段）
    val LEFT_3_SWIPE_RIGHT = stringPreferencesKey("left_3_swipe_right")
    val LEFT_3_SWIPE_RIGHT_LONG = stringPreferencesKey("left_3_swipe_right_long")
    val LEFT_3_SWIPE_UP = stringPreferencesKey("left_3_swipe_up")
    val LEFT_3_SWIPE_UP_LONG = stringPreferencesKey("left_3_swipe_up_long")
    val LEFT_3_SWIPE_DOWN = stringPreferencesKey("left_3_swipe_down")
    val LEFT_3_SWIPE_DOWN_LONG = stringPreferencesKey("left_3_swipe_down_long")

    // 右侧手势操作设置（第2段）
    val RIGHT_2_SWIPE_LEFT = stringPreferencesKey("right_2_swipe_left")
    val RIGHT_2_SWIPE_LEFT_LONG = stringPreferencesKey("right_2_swipe_left_long")
    val RIGHT_2_SWIPE_UP = stringPreferencesKey("right_2_swipe_up")
    val RIGHT_2_SWIPE_UP_LONG = stringPreferencesKey("right_2_swipe_up_long")
    val RIGHT_2_SWIPE_DOWN = stringPreferencesKey("right_2_swipe_down")
    val RIGHT_2_SWIPE_DOWN_LONG = stringPreferencesKey("right_2_swipe_down_long")

    // 右侧手势操作设置（第3段）
    val RIGHT_3_SWIPE_LEFT = stringPreferencesKey("right_3_swipe_left")
    val RIGHT_3_SWIPE_LEFT_LONG = stringPreferencesKey("right_3_swipe_left_long")
    val RIGHT_3_SWIPE_UP = stringPreferencesKey("right_3_swipe_up")
    val RIGHT_3_SWIPE_UP_LONG = stringPreferencesKey("right_3_swipe_up_long")
    val RIGHT_3_SWIPE_DOWN = stringPreferencesKey("right_3_swipe_down")
    val RIGHT_3_SWIPE_DOWN_LONG = stringPreferencesKey("right_3_swipe_down_long")

    // 底部手势操作设置（第2段）
    val BOTTOM_2_SWIPE_UP = stringPreferencesKey("bottom_2_swipe_up")
    val BOTTOM_2_SWIPE_UP_LONG = stringPreferencesKey("bottom_2_swipe_up_long")
    val BOTTOM_2_SWIPE_LEFT = stringPreferencesKey("bottom_2_swipe_left")
    val BOTTOM_2_SWIPE_LEFT_LONG = stringPreferencesKey("bottom_2_swipe_left_long")
    val BOTTOM_2_SWIPE_RIGHT = stringPreferencesKey("bottom_2_swipe_right")
    val BOTTOM_2_SWIPE_RIGHT_LONG = stringPreferencesKey("bottom_2_swipe_right_long")

    // 底部手势操作设置（第3段）
    val BOTTOM_3_SWIPE_UP = stringPreferencesKey("bottom_3_swipe_up")
    val BOTTOM_3_SWIPE_UP_LONG = stringPreferencesKey("bottom_3_swipe_up_long")
    val BOTTOM_3_SWIPE_LEFT = stringPreferencesKey("bottom_3_swipe_left")
    val BOTTOM_3_SWIPE_LEFT_LONG = stringPreferencesKey("bottom_3_swipe_left_long")
    val BOTTOM_3_SWIPE_RIGHT = stringPreferencesKey("bottom_3_swipe_right")
    val BOTTOM_3_SWIPE_RIGHT_LONG = stringPreferencesKey("bottom_3_swipe_right_long")

    // 【EG-FEATURE 5.2.2-12】往复滑动手势：每边每段 2 个槽位，共 18 个键。
    // 左/右边缘 = 上→下 / 下→上；底边 = 左→右 / 右→左。
    // 键名沿用 <edge>[_段号]_swipe_ 前缀，DataConfigManager 导出白名单天然覆盖，无需改动。
    val LEFT_SWIPE_REVERSAL_FIRST = stringPreferencesKey("left_swipe_reversal_first")
    val LEFT_SWIPE_REVERSAL_SECOND = stringPreferencesKey("left_swipe_reversal_second")
    val LEFT_2_SWIPE_REVERSAL_FIRST = stringPreferencesKey("left_2_swipe_reversal_first")
    val LEFT_2_SWIPE_REVERSAL_SECOND = stringPreferencesKey("left_2_swipe_reversal_second")
    val LEFT_3_SWIPE_REVERSAL_FIRST = stringPreferencesKey("left_3_swipe_reversal_first")
    val LEFT_3_SWIPE_REVERSAL_SECOND = stringPreferencesKey("left_3_swipe_reversal_second")
    val RIGHT_SWIPE_REVERSAL_FIRST = stringPreferencesKey("right_swipe_reversal_first")
    val RIGHT_SWIPE_REVERSAL_SECOND = stringPreferencesKey("right_swipe_reversal_second")
    val RIGHT_2_SWIPE_REVERSAL_FIRST = stringPreferencesKey("right_2_swipe_reversal_first")
    val RIGHT_2_SWIPE_REVERSAL_SECOND = stringPreferencesKey("right_2_swipe_reversal_second")
    val RIGHT_3_SWIPE_REVERSAL_FIRST = stringPreferencesKey("right_3_swipe_reversal_first")
    val RIGHT_3_SWIPE_REVERSAL_SECOND = stringPreferencesKey("right_3_swipe_reversal_second")
    val BOTTOM_SWIPE_REVERSAL_FIRST = stringPreferencesKey("bottom_swipe_reversal_first")
    val BOTTOM_SWIPE_REVERSAL_SECOND = stringPreferencesKey("bottom_swipe_reversal_second")
    val BOTTOM_2_SWIPE_REVERSAL_FIRST = stringPreferencesKey("bottom_2_swipe_reversal_first")
    val BOTTOM_2_SWIPE_REVERSAL_SECOND = stringPreferencesKey("bottom_2_swipe_reversal_second")
    val BOTTOM_3_SWIPE_REVERSAL_FIRST = stringPreferencesKey("bottom_3_swipe_reversal_first")
    val BOTTOM_3_SWIPE_REVERSAL_SECOND = stringPreferencesKey("bottom_3_swipe_reversal_second")

    // 点击类手势设置（第1段）：单击、双击、长按（不滑动）
    val LEFT_TAP = stringPreferencesKey("left_tap")
    val LEFT_DOUBLE_TAP = stringPreferencesKey("left_double_tap")
    val LEFT_LONG_PRESS = stringPreferencesKey("left_long_press")
    val RIGHT_TAP = stringPreferencesKey("right_tap")
    val RIGHT_DOUBLE_TAP = stringPreferencesKey("right_double_tap")
    val RIGHT_LONG_PRESS = stringPreferencesKey("right_long_press")
    val BOTTOM_TAP = stringPreferencesKey("bottom_tap")
    val BOTTOM_DOUBLE_TAP = stringPreferencesKey("bottom_double_tap")
    val BOTTOM_LONG_PRESS = stringPreferencesKey("bottom_long_press")

    // 点击类手势设置（第2段）
    val LEFT_2_TAP = stringPreferencesKey("left_2_tap")
    val LEFT_2_DOUBLE_TAP = stringPreferencesKey("left_2_double_tap")
    val LEFT_2_LONG_PRESS = stringPreferencesKey("left_2_long_press")
    val RIGHT_2_TAP = stringPreferencesKey("right_2_tap")
    val RIGHT_2_DOUBLE_TAP = stringPreferencesKey("right_2_double_tap")
    val RIGHT_2_LONG_PRESS = stringPreferencesKey("right_2_long_press")
    val BOTTOM_2_TAP = stringPreferencesKey("bottom_2_tap")
    val BOTTOM_2_DOUBLE_TAP = stringPreferencesKey("bottom_2_double_tap")
    val BOTTOM_2_LONG_PRESS = stringPreferencesKey("bottom_2_long_press")

    // 点击类手势设置（第3段）
    val LEFT_3_TAP = stringPreferencesKey("left_3_tap")
    val LEFT_3_DOUBLE_TAP = stringPreferencesKey("left_3_double_tap")
    val LEFT_3_LONG_PRESS = stringPreferencesKey("left_3_long_press")
    val RIGHT_3_TAP = stringPreferencesKey("right_3_tap")
    val RIGHT_3_DOUBLE_TAP = stringPreferencesKey("right_3_double_tap")
    val RIGHT_3_LONG_PRESS = stringPreferencesKey("right_3_long_press")
    val BOTTOM_3_TAP = stringPreferencesKey("bottom_3_tap")
    val BOTTOM_3_DOUBLE_TAP = stringPreferencesKey("bottom_3_double_tap")
    val BOTTOM_3_LONG_PRESS = stringPreferencesKey("bottom_3_long_press")

    // 背面双击设置
    val BACK_TAP_ENABLED = booleanPreferencesKey("back_tap_enabled")
    val BACK_TAP_SENSITIVITY = intPreferencesKey("back_tap_sensitivity")
    val BACK_TAP_RANGE = intPreferencesKey("back_tap_range")
    val BACK_TAP_ACTION = stringPreferencesKey("back_tap_action")
    val BACK_TAP_MODE = stringPreferencesKey("back_tap_mode")
    val BACK_TAP_PAUSE_ON_CHARGING = booleanPreferencesKey("back_tap_pause_on_charging")

    val APP_SWITCH_BLACKLIST = stringSetPreferencesKey("app_switch_blacklist")
    val BLACKLIST_INITIALIZED = booleanPreferencesKey("blacklist_initialized")
    val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
    val DOUBLE_SWIPE_ENABLED = booleanPreferencesKey("double_swipe_enabled")
    // 【EG-FEATURE 5.2.2-13】长按与滑动的先后次序总开关（全局）：
    // false = 先长按后滑动（默认，兼容旧习惯）；true = 先滑动再长按
    val SWIPE_THEN_HOLD = booleanPreferencesKey("swipe_then_hold")
    // 【EG-FEATURE 5.2.2-16】行为参数：滑动阈值 / 双击时间 / 按住超时 / 越阈值即触发
    val SWIPE_THRESHOLD_PX = intPreferencesKey("swipe_threshold_px")
    val DOUBLE_TAP_TIMEOUT_MS = intPreferencesKey("double_tap_timeout_ms")
    val HOLD_TIMEOUT_MS = intPreferencesKey("hold_timeout_ms")
    val TRIGGER_ON_THRESHOLD = booleanPreferencesKey("trigger_on_threshold")
    // 【EG-FEATURE 功能层】新增设置键
    val VIBRATION_MODE = stringPreferencesKey("vibration_mode")
    val VIBRATION_STRENGTH = intPreferencesKey("vibration_strength")
    val EXPAND_PANEL_POSITION = stringPreferencesKey("expand_panel_position")
    val EXPAND_PANEL_OFFSET_DP = intPreferencesKey("expand_panel_offset_dp")
    // 【EG-FEATURE 5.2.2-11】扩展面板弹出动画时长档位（fast / normal / elegant）
    val EXPAND_PANEL_ANIMATION_SPEED = stringPreferencesKey("expand_panel_animation_speed")
    // 【EG-FEATURE 功能层】通用快捷方式：目标 Intent URI 与展示名
    val SHORTCUT_INTENT_URI = stringPreferencesKey("shortcut_intent_uri")
    val SHORTCUT_LABEL = stringPreferencesKey("shortcut_label")
    // 【EG-FEATURE 功能层】峦鸣抽屉选择器返回过的抽屉，按 label\turi 逐行保存，便于搜索复用
    val SHORTCUT_SAVED_ENTRIES = stringPreferencesKey("shortcut_saved_entries")
    // 【EG-FEATURE 5.2.2-10】SHORTCUT 目标改按手势槽位独立保存：
    // 键名 = 动作键名 + 后缀。上面两个全局键仅作旧配置回落，新版本不再写入。
    const val SHORTCUT_TARGET_SUFFIX = "__shortcut_target"
    const val SHORTCUT_LABEL_SUFFIX = "__shortcut_label"

    fun shortcutTargetKey(slotKey: String): Preferences.Key<String> =
        stringPreferencesKey(slotKey + SHORTCUT_TARGET_SUFFIX)

    fun shortcutLabelKey(slotKey: String): Preferences.Key<String> =
        stringPreferencesKey(slotKey + SHORTCUT_LABEL_SUFFIX)

    // 分段手势开关：每个边缘 3 段共 9 个键，未写入即默认关闭
    private val SEGMENT_ENABLED_KEYS: Map<EdgePosition, List<Preferences.Key<Boolean>>> = mapOf(
        EdgePosition.LEFT to listOf(
            booleanPreferencesKey("segment_enabled_left_1"),
            booleanPreferencesKey("segment_enabled_left_2"),
            booleanPreferencesKey("segment_enabled_left_3")
        ),
        EdgePosition.RIGHT to listOf(
            booleanPreferencesKey("segment_enabled_right_1"),
            booleanPreferencesKey("segment_enabled_right_2"),
            booleanPreferencesKey("segment_enabled_right_3")
        ),
        EdgePosition.BOTTOM to listOf(
            booleanPreferencesKey("segment_enabled_bottom_1"),
            booleanPreferencesKey("segment_enabled_bottom_2"),
            booleanPreferencesKey("segment_enabled_bottom_3")
        )
    )

    fun segmentKey(position: EdgePosition, segmentIndex: Int): Preferences.Key<Boolean> =
        SEGMENT_ENABLED_KEYS.getValue(position)[segmentIndex.coerceIn(0, 2)]

    fun readSegmentEnabled(prefs: Preferences): Set<String> =
        SEGMENT_ENABLED_KEYS.flatMap { (position, keys) ->
            keys.mapIndexedNotNull { index, key ->
                if (prefs[key] == true) segmentId(position, index) else null
            }
        }.toSet()

    // 启动应用动作的目标包名存储键后缀，实际键名为「动作键名 + 后缀」
    const val LAUNCH_APP_TARGET_SUFFIX = "__launch_app_target"

    // 启动应用动作的小窗启动标记存储键后缀，实际键名为「动作键名 + 后缀」
    const val LAUNCH_APP_FREEFORM_SUFFIX = "__launch_app_freeform"

    // 定时提醒动作的分钟数存储键后缀，实际键名为「动作键名 + 后缀」
    const val REMIND_MINUTES_SUFFIX = "__remind_minutes"

    // 定时提醒的默认分钟数
    const val DEFAULT_REMIND_MINUTES = 5

    // 手势动作存储键的唯一来源：按「边缘 + 分段(0..2) + 槽位(0..10)」解析
    // 槽位顺序与配置页列表一致：左/右边缘为 主方向短滑/长按、次方向短滑/长按、第三方向短滑/长按；
    // 底部边缘为上滑、左滑、右滑各短滑/长按；
    // 【EG-FEATURE 5.2.2-12】随后 6/7 为往复滑动，末尾 8/9/10 为单击/双击/长按。
    private val EDGE_KEYS: Map<EdgePosition, List<List<Preferences.Key<String>>>> = mapOf(
        EdgePosition.LEFT to listOf(
            listOf(LEFT_SWIPE_RIGHT, LEFT_SWIPE_RIGHT_LONG, LEFT_SWIPE_UP, LEFT_SWIPE_UP_LONG, LEFT_SWIPE_DOWN, LEFT_SWIPE_DOWN_LONG, LEFT_SWIPE_REVERSAL_FIRST, LEFT_SWIPE_REVERSAL_SECOND, LEFT_TAP, LEFT_DOUBLE_TAP, LEFT_LONG_PRESS),
            listOf(LEFT_2_SWIPE_RIGHT, LEFT_2_SWIPE_RIGHT_LONG, LEFT_2_SWIPE_UP, LEFT_2_SWIPE_UP_LONG, LEFT_2_SWIPE_DOWN, LEFT_2_SWIPE_DOWN_LONG, LEFT_2_SWIPE_REVERSAL_FIRST, LEFT_2_SWIPE_REVERSAL_SECOND, LEFT_2_TAP, LEFT_2_DOUBLE_TAP, LEFT_2_LONG_PRESS),
            listOf(LEFT_3_SWIPE_RIGHT, LEFT_3_SWIPE_RIGHT_LONG, LEFT_3_SWIPE_UP, LEFT_3_SWIPE_UP_LONG, LEFT_3_SWIPE_DOWN, LEFT_3_SWIPE_DOWN_LONG, LEFT_3_SWIPE_REVERSAL_FIRST, LEFT_3_SWIPE_REVERSAL_SECOND, LEFT_3_TAP, LEFT_3_DOUBLE_TAP, LEFT_3_LONG_PRESS)
        ),
        EdgePosition.RIGHT to listOf(
            listOf(RIGHT_SWIPE_LEFT, RIGHT_SWIPE_LEFT_LONG, RIGHT_SWIPE_UP, RIGHT_SWIPE_UP_LONG, RIGHT_SWIPE_DOWN, RIGHT_SWIPE_DOWN_LONG, RIGHT_SWIPE_REVERSAL_FIRST, RIGHT_SWIPE_REVERSAL_SECOND, RIGHT_TAP, RIGHT_DOUBLE_TAP, RIGHT_LONG_PRESS),
            listOf(RIGHT_2_SWIPE_LEFT, RIGHT_2_SWIPE_LEFT_LONG, RIGHT_2_SWIPE_UP, RIGHT_2_SWIPE_UP_LONG, RIGHT_2_SWIPE_DOWN, RIGHT_2_SWIPE_DOWN_LONG, RIGHT_2_SWIPE_REVERSAL_FIRST, RIGHT_2_SWIPE_REVERSAL_SECOND, RIGHT_2_TAP, RIGHT_2_DOUBLE_TAP, RIGHT_2_LONG_PRESS),
            listOf(RIGHT_3_SWIPE_LEFT, RIGHT_3_SWIPE_LEFT_LONG, RIGHT_3_SWIPE_UP, RIGHT_3_SWIPE_UP_LONG, RIGHT_3_SWIPE_DOWN, RIGHT_3_SWIPE_DOWN_LONG, RIGHT_3_SWIPE_REVERSAL_FIRST, RIGHT_3_SWIPE_REVERSAL_SECOND, RIGHT_3_TAP, RIGHT_3_DOUBLE_TAP, RIGHT_3_LONG_PRESS)
        ),
        EdgePosition.BOTTOM to listOf(
            listOf(BOTTOM_SWIPE_UP, BOTTOM_SWIPE_UP_LONG, BOTTOM_SWIPE_LEFT, BOTTOM_SWIPE_LEFT_LONG, BOTTOM_SWIPE_RIGHT, BOTTOM_SWIPE_RIGHT_LONG, BOTTOM_SWIPE_REVERSAL_FIRST, BOTTOM_SWIPE_REVERSAL_SECOND, BOTTOM_TAP, BOTTOM_DOUBLE_TAP, BOTTOM_LONG_PRESS),
            listOf(BOTTOM_2_SWIPE_UP, BOTTOM_2_SWIPE_UP_LONG, BOTTOM_2_SWIPE_LEFT, BOTTOM_2_SWIPE_LEFT_LONG, BOTTOM_2_SWIPE_RIGHT, BOTTOM_2_SWIPE_RIGHT_LONG, BOTTOM_2_SWIPE_REVERSAL_FIRST, BOTTOM_2_SWIPE_REVERSAL_SECOND, BOTTOM_2_TAP, BOTTOM_2_DOUBLE_TAP, BOTTOM_2_LONG_PRESS),
            listOf(BOTTOM_3_SWIPE_UP, BOTTOM_3_SWIPE_UP_LONG, BOTTOM_3_SWIPE_LEFT, BOTTOM_3_SWIPE_LEFT_LONG, BOTTOM_3_SWIPE_RIGHT, BOTTOM_3_SWIPE_RIGHT_LONG, BOTTOM_3_SWIPE_REVERSAL_FIRST, BOTTOM_3_SWIPE_REVERSAL_SECOND, BOTTOM_3_TAP, BOTTOM_3_DOUBLE_TAP, BOTTOM_3_LONG_PRESS)
        )
    )

    fun keyFor(position: EdgePosition, segmentIndex: Int, slot: Int): Preferences.Key<String> =
        EDGE_KEYS.getValue(position)[segmentIndex.coerceIn(0, 2)][slot.coerceIn(0, 10)]
}

// 手势动作枚举，显示名称通过 [getActionDisplayName] 函数从字符串资源获取，支持多语言
enum class GestureAction(val value: String) {
    NONE("none"),
    HOME("home"),
    RECENT("recent"),
    BACK("back"),
    LAST_APP("last_app"),
    PREVIOUS_TRACK("previous_track"),
    NEXT_TRACK("next_track"),
    FLASHLIGHT("flashlight"),
    VOICE_ASSISTANT("voice_assistant"),
    POWER_MENU("power_menu"),
    LOCK_SCREEN("lock_screen"),
    SCREENSHOT("screenshot"),
    FREEFORM_MODE("freeform_mode"),
    EXPAND_PANEL("expand_panel"),
    // 扫一扫
    ALIPAY_SCAN("alipay_scan"),
    WECHAT_SCAN("wechat_scan"),
    // 定时提醒，具体分钟数单独存储
    REMIND("remind"),
    // 启动指定应用，目标包名单独存储
    LAUNCH_APP("launch_app"),
    // 【EG-FEATURE】补齐的系统动作（全部走 Android 公开 API，零新增权限）
    MEDIA_PLAY_PAUSE("media_play_pause"),
    NOTIFICATIONS("notifications"),
    QUICK_SETTINGS("quick_settings"),
    TOGGLE_SPLIT_SCREEN("toggle_split_screen"),
    SHOW_VOLUME_CONTROL("show_volume_control"),
    TOGGLE_AUTO_ROTATION("toggle_auto_rotation"),
    CAMERA("camera"),
    INPUT_METHOD_PICKER("input_method_picker"),
    // 【EG-FEATURE】4 路音量分流 + 当前应用信息（全部走 Android 公开 API）
    VOICE_CALL_VOLUME("voice_call_volume"),
    NOTIFICATION_VOLUME("notification_volume"),
    SYSTEM_VOLUME("system_volume"),
    MEDIA_VOLUME("media_volume"),
    APP_INFO("app_info"),
    // 【EG-FEATURE】通用快捷方式，具体目标由 ShortcutCatalog 保存为 Intent URI
    SHORTCUT("shortcut"),
    // 【EG-FEATURE 5.3.0-27】临时记事簿：自有浮窗，供手势调用
    NOTES("notes");

    companion object {
        fun fromValue(value: String): GestureAction = entries.find { it.value == value } ?: NONE
    }
}

enum class EdgePosition {
    LEFT, RIGHT, BOTTOM
}

enum class BackTapMode(val value: String) {
    ALWAYS("always"),
    SCREEN_OFF("screen_off"),
    SCREEN_ON("screen_on");

    companion object {
        fun fromValue(value: String): BackTapMode = entries.find { it.value == value } ?: ALWAYS
    }
}

data class EdgeGestureConfig(
    val swipe: GestureAction = GestureAction.NONE,
    val swipeLong: GestureAction = GestureAction.NONE
)

// 边缘分段的点击类手势槽位：单击、双击、长按（不滑动），供手势解析与配置页共用
interface EdgeTapGestureConfig {
    val tap: GestureAction
    val doubleTap: GestureAction
    val longPress: GestureAction
    // 【EG-FEATURE 5.2.2-12】往复滑动：左右边缘上→下/下→上，底边左→右/右→左
    val reversalFirst: GestureAction
    val reversalSecond: GestureAction
}

data class LeftEdgeConfig(
    val swipeRight: GestureAction = GestureAction.BACK,
    val swipeRightLong: GestureAction = GestureAction.LAST_APP,
    val swipeUp: GestureAction = GestureAction.PREVIOUS_TRACK,
    val swipeUpLong: GestureAction = GestureAction.POWER_MENU,
    val swipeDown: GestureAction = GestureAction.SCREENSHOT,
    val swipeDownLong: GestureAction = GestureAction.LOCK_SCREEN,
    override val tap: GestureAction = GestureAction.NONE,
    override val doubleTap: GestureAction = GestureAction.NONE,
    override val longPress: GestureAction = GestureAction.NONE,
    override val reversalFirst: GestureAction = GestureAction.NONE,
    override val reversalSecond: GestureAction = GestureAction.NONE
) : EdgeTapGestureConfig

data class RightEdgeConfig(
    val swipeLeft: GestureAction = GestureAction.BACK,
    val swipeLeftLong: GestureAction = GestureAction.LAST_APP,
    val swipeUp: GestureAction = GestureAction.NEXT_TRACK,
    val swipeUpLong: GestureAction = GestureAction.FLASHLIGHT,
    val swipeDown: GestureAction = GestureAction.VOICE_ASSISTANT,
    val swipeDownLong: GestureAction = GestureAction.EXPAND_PANEL,
    override val tap: GestureAction = GestureAction.NONE,
    override val doubleTap: GestureAction = GestureAction.NONE,
    override val longPress: GestureAction = GestureAction.NONE,
    override val reversalFirst: GestureAction = GestureAction.NONE,
    override val reversalSecond: GestureAction = GestureAction.NONE
) : EdgeTapGestureConfig

data class BottomEdgeConfig(
    val swipeUp: GestureAction = GestureAction.HOME,
    val swipeUpLong: GestureAction = GestureAction.RECENT,
    val swipeLeft: GestureAction = GestureAction.LAST_APP,
    val swipeLeftLong: GestureAction = GestureAction.NONE,
    val swipeRight: GestureAction = GestureAction.LAST_APP,
    val swipeRightLong: GestureAction = GestureAction.NONE,
    override val tap: GestureAction = GestureAction.NONE,
    override val doubleTap: GestureAction = GestureAction.NONE,
    override val longPress: GestureAction = GestureAction.NONE,
    override val reversalFirst: GestureAction = GestureAction.NONE,
    override val reversalSecond: GestureAction = GestureAction.NONE
) : EdgeTapGestureConfig

data class GestureSettingsState(
    val gestureEnabled: Boolean = false,
    val hideOverlay: Boolean = false,
    val hideFromRecents: Boolean = false,
    val avoidKeyboardOverlap: Boolean = false,
    val vibrationEnabled: Boolean = false,
    // 【EG-FEATURE 功能层】震动模式/强度、扩展面板位置、分段开关
    val vibrationMode: String = "system",
    val vibrationStrength: Int = 128,
    val expandPanelPosition: String = "bottom_center",
    val expandPanelOffsetDp: Int = 0,
    val expandPanelAnimationSpeed: String = "normal",
    val segmentEnabled: Set<String> = emptySet(),
    val doubleSwipeEnabled: Boolean = false,
    // 【EG-FEATURE 5.2.2-13】true = 先滑到位再停住；false = 先停住再滑
    val swipeThenHold: Boolean = false,
    // 【EG-FEATURE 5.2.2-16】行为参数默认值与 5.2.2-13 的硬编码完全一致，老用户升级零回归
    val swipeThresholdPx: Int = 80,
    val doubleTapTimeoutMs: Int = 300,
    val holdTimeoutMs: Int = 200,
    val triggerOnThreshold: Boolean = false,
    // 背面双击设置
    val backTapEnabled: Boolean = false,
    val backTapSensitivity: Int = 5,
    val backTapRange: Int = 5,
    val backTapAction: GestureAction = GestureAction.HOME,
    val backTapMode: BackTapMode = BackTapMode.ALWAYS,
    val backTapPauseOnCharging: Boolean = false,
    // 左侧边缘尺寸设置
    val leftEdgeWidth: Int = 20,
    val leftEdgeHeightPercent: Int = 60,
    val leftEdgePositionPercent: Int = 90,
    val leftSegmentCount: Int = 1,
    // 右侧边缘尺寸设置
    val rightEdgeWidth: Int = 20,
    val rightEdgeHeightPercent: Int = 60,
    val rightEdgePositionPercent: Int = 90,
    val rightSegmentCount: Int = 1,
    // 底部边缘尺寸设置
    val bottomEdgeHeight: Int = 20,
    val bottomEdgeWidthPercent: Int = 80,
    val bottomSegmentCount: Int = 1,
    // 手势配置（第1段）
    val leftEdge: LeftEdgeConfig = LeftEdgeConfig(),
    val rightEdge: RightEdgeConfig = RightEdgeConfig(),
    val bottomEdge: BottomEdgeConfig = BottomEdgeConfig(),
    // 手势配置（第2段）
    val leftEdgeSegment2: LeftEdgeConfig = LeftEdgeConfig(
        swipeRight = GestureAction.NONE,
        swipeRightLong = GestureAction.NONE,
        swipeUp = GestureAction.NONE,
        swipeUpLong = GestureAction.NONE,
        swipeDown = GestureAction.NONE,
        swipeDownLong = GestureAction.NONE
    ),
    val rightEdgeSegment2: RightEdgeConfig = RightEdgeConfig(
        swipeLeft = GestureAction.NONE,
        swipeLeftLong = GestureAction.NONE,
        swipeUp = GestureAction.NONE,
        swipeUpLong = GestureAction.NONE,
        swipeDown = GestureAction.NONE,
        swipeDownLong = GestureAction.NONE
    ),
    val bottomEdgeSegment2: BottomEdgeConfig = BottomEdgeConfig(
        swipeUp = GestureAction.NONE,
        swipeUpLong = GestureAction.NONE,
        swipeLeft = GestureAction.NONE,
        swipeLeftLong = GestureAction.NONE,
        swipeRight = GestureAction.NONE,
        swipeRightLong = GestureAction.NONE
    ),
    // 手势配置（第3段）
    val leftEdgeSegment3: LeftEdgeConfig = LeftEdgeConfig(
        swipeRight = GestureAction.NONE,
        swipeRightLong = GestureAction.NONE,
        swipeUp = GestureAction.NONE,
        swipeUpLong = GestureAction.NONE,
        swipeDown = GestureAction.NONE,
        swipeDownLong = GestureAction.NONE
    ),
    val rightEdgeSegment3: RightEdgeConfig = RightEdgeConfig(
        swipeLeft = GestureAction.NONE,
        swipeLeftLong = GestureAction.NONE,
        swipeUp = GestureAction.NONE,
        swipeUpLong = GestureAction.NONE,
        swipeDown = GestureAction.NONE,
        swipeDownLong = GestureAction.NONE
    ),
    val bottomEdgeSegment3: BottomEdgeConfig = BottomEdgeConfig(
        swipeUp = GestureAction.NONE,
        swipeUpLong = GestureAction.NONE,
        swipeLeft = GestureAction.NONE,
        swipeLeftLong = GestureAction.NONE,
        swipeRight = GestureAction.NONE,
        swipeRightLong = GestureAction.NONE
    ),
    // 启动应用动作绑定的目标包名，key 为动作存储键名
    val launchAppTargets: Map<String, String> = emptyMap(),
    // 启动应用动作是否以小窗模式启动，key 为动作存储键名，仅记录开启项
    val launchAppFreeform: Map<String, Boolean> = emptyMap(),
    // 定时提醒动作的分钟数，key 为动作存储键名，缺省时使用 [GestureSettingsKeys.DEFAULT_REMIND_MINUTES]
    val remindMinutes: Map<String, Int> = emptyMap(),
    // 【EG-FEATURE 5.2.2-10】每个手势槽位各自绑定的快捷方式目标 Intent URI
    val shortcutTargets: Map<String, String> = emptyMap(),
    // 每个手势槽位绑定的快捷方式展示名
    val shortcutLabels: Map<String, String> = emptyMap(),
    // 5.2.2-9 及以前写入的全局目标：仅当全库尚无任何按槽位目标时回落
    val legacyShortcutTarget: String? = null,
    val legacyShortcutLabel: String? = null
)

// 从 Preferences 读取手势动作，统一默认值处理
private fun Preferences.readAction(key: Preferences.Key<String>, default: GestureAction): GestureAction =
    GestureAction.fromValue(this[key] ?: default.value)

// 【5.3.0-22 F2】按槽位存储的附属参数（动作目标包名 / 小窗标记 / 提醒分钟数 /
// 快捷方式 URI 与展示名）。原先是 5 个各自全表扫描 Preferences 的私有函数，
// 且 toGestureSettingsState() 里 shortcut 两个还各被调用 2 次 —— 每次发射要
// 全表遍历 7 遍。这里合并为一次遍历，取值与过滤条件与原实现逐条等价。
private class SlotValueMaps(
    val launchAppTargets: Map<String, String>,
    val launchAppFreeform: Map<String, Boolean>,
    val remindMinutes: Map<String, Int>,
    val shortcutTargets: Map<String, String>,
    val shortcutLabels: Map<String, String>
)

private fun Preferences.readSlotValueMaps(): SlotValueMaps {
    val launchAppTargets = mutableMapOf<String, String>()
    val launchAppFreeform = mutableMapOf<String, Boolean>()
    val remindMinutes = mutableMapOf<String, Int>()
    val shortcutTargets = mutableMapOf<String, String>()
    val shortcutLabels = mutableMapOf<String, String>()
    for ((key, value) in asMap().entries) {
        val name = key.name
        when {
            name.endsWith(GestureSettingsKeys.LAUNCH_APP_TARGET_SUFFIX) ->
                (value as? String)?.takeIf { it.isNotBlank() }?.let {
                    launchAppTargets[name.removeSuffix(GestureSettingsKeys.LAUNCH_APP_TARGET_SUFFIX)] = it
                }
            name.endsWith(GestureSettingsKeys.LAUNCH_APP_FREEFORM_SUFFIX) ->
                (value as? Boolean)?.let {
                    launchAppFreeform[name.removeSuffix(GestureSettingsKeys.LAUNCH_APP_FREEFORM_SUFFIX)] = it
                }
            name.endsWith(GestureSettingsKeys.REMIND_MINUTES_SUFFIX) ->
                (value as? Int)?.let {
                    remindMinutes[name.removeSuffix(GestureSettingsKeys.REMIND_MINUTES_SUFFIX)] = it
                }
            name.endsWith(GestureSettingsKeys.SHORTCUT_TARGET_SUFFIX) ->
                (value as? String)?.takeIf { it.isNotBlank() }?.let {
                    shortcutTargets[name.removeSuffix(GestureSettingsKeys.SHORTCUT_TARGET_SUFFIX)] = it
                }
            name.endsWith(GestureSettingsKeys.SHORTCUT_LABEL_SUFFIX) ->
                (value as? String)?.takeIf { it.isNotBlank() }?.let {
                    shortcutLabels[name.removeSuffix(GestureSettingsKeys.SHORTCUT_LABEL_SUFFIX)] = it
                }
        }
    }
    return SlotValueMaps(launchAppTargets, launchAppFreeform, remindMinutes, shortcutTargets, shortcutLabels)
}

// 从 Preferences 构建 GestureSettingsState，统一默认值处理
fun Preferences.toGestureSettingsState(): GestureSettingsState {
    // 【5.3.0-22 F2】全表只扫一次，5 类附属参数与 2 个 legacy 回落共用这一份结果
    val slots = readSlotValueMaps()
    return GestureSettingsState(
        gestureEnabled = this[GestureSettingsKeys.GESTURE_ENABLED] ?: false,
        hideOverlay = this[GestureSettingsKeys.HIDE_OVERLAY] ?: false,
        hideFromRecents = this[GestureSettingsKeys.HIDE_FROM_RECENTS] ?: false,
        avoidKeyboardOverlap = this[GestureSettingsKeys.AVOID_KEYBOARD_OVERLAP] ?: false,
        vibrationEnabled = this[GestureSettingsKeys.VIBRATION_ENABLED] ?: false,
        vibrationMode = this[GestureSettingsKeys.VIBRATION_MODE] ?: "system",
        vibrationStrength = (this[GestureSettingsKeys.VIBRATION_STRENGTH] ?: 128).coerceIn(1, 255),
        expandPanelPosition = this[GestureSettingsKeys.EXPAND_PANEL_POSITION] ?: "bottom_center",
        expandPanelOffsetDp = (this[GestureSettingsKeys.EXPAND_PANEL_OFFSET_DP] ?: 0).coerceIn(0, 120),
        expandPanelAnimationSpeed = this[GestureSettingsKeys.EXPAND_PANEL_ANIMATION_SPEED] ?: "normal",
        segmentEnabled = GestureSettingsKeys.readSegmentEnabled(this),
        doubleSwipeEnabled = this[GestureSettingsKeys.DOUBLE_SWIPE_ENABLED] ?: false,
        swipeThenHold = this[GestureSettingsKeys.SWIPE_THEN_HOLD] ?: false,
        swipeThresholdPx = (this[GestureSettingsKeys.SWIPE_THRESHOLD_PX] ?: 80).coerceIn(30, 160),
        doubleTapTimeoutMs = (this[GestureSettingsKeys.DOUBLE_TAP_TIMEOUT_MS] ?: 300).coerceIn(100, 500),
        holdTimeoutMs = (this[GestureSettingsKeys.HOLD_TIMEOUT_MS] ?: 200).coerceIn(100, 600),
        triggerOnThreshold = this[GestureSettingsKeys.TRIGGER_ON_THRESHOLD] ?: false,
        // 背面双击
        backTapEnabled = this[GestureSettingsKeys.BACK_TAP_ENABLED] ?: false,
        backTapSensitivity = this[GestureSettingsKeys.BACK_TAP_SENSITIVITY] ?: 5,
        backTapRange = this[GestureSettingsKeys.BACK_TAP_RANGE] ?: 5,
        backTapAction = readAction(GestureSettingsKeys.BACK_TAP_ACTION, GestureAction.HOME),
        backTapMode = BackTapMode.fromValue(this[GestureSettingsKeys.BACK_TAP_MODE] ?: BackTapMode.ALWAYS.value),
        backTapPauseOnCharging = this[GestureSettingsKeys.BACK_TAP_PAUSE_ON_CHARGING] ?: false,
        // 左侧边缘尺寸
        leftEdgeWidth = this[GestureSettingsKeys.LEFT_EDGE_WIDTH] ?: 20,
        leftEdgeHeightPercent = this[GestureSettingsKeys.LEFT_EDGE_HEIGHT_PERCENT] ?: 60,
        leftEdgePositionPercent = this[GestureSettingsKeys.LEFT_EDGE_POSITION_PERCENT] ?: 90,
        leftSegmentCount = this[GestureSettingsKeys.LEFT_SEGMENT_COUNT] ?: 1,
        // 右侧边缘尺寸
        rightEdgeWidth = this[GestureSettingsKeys.RIGHT_EDGE_WIDTH] ?: 20,
        rightEdgeHeightPercent = this[GestureSettingsKeys.RIGHT_EDGE_HEIGHT_PERCENT] ?: 60,
        rightEdgePositionPercent = this[GestureSettingsKeys.RIGHT_EDGE_POSITION_PERCENT] ?: 90,
        rightSegmentCount = this[GestureSettingsKeys.RIGHT_SEGMENT_COUNT] ?: 1,
        // 底部边缘尺寸
        bottomEdgeHeight = this[GestureSettingsKeys.BOTTOM_EDGE_HEIGHT] ?: 20,
        bottomEdgeWidthPercent = this[GestureSettingsKeys.BOTTOM_EDGE_WIDTH_PERCENT] ?: 80,
        bottomSegmentCount = this[GestureSettingsKeys.BOTTOM_SEGMENT_COUNT] ?: 1,
        // 手势配置（第1段）
        leftEdge = LeftEdgeConfig(
            swipeRight = readAction(GestureSettingsKeys.LEFT_SWIPE_RIGHT, GestureAction.BACK),
            swipeRightLong = readAction(GestureSettingsKeys.LEFT_SWIPE_RIGHT_LONG, GestureAction.LAST_APP),
            swipeUp = readAction(GestureSettingsKeys.LEFT_SWIPE_UP, GestureAction.PREVIOUS_TRACK),
            swipeUpLong = readAction(GestureSettingsKeys.LEFT_SWIPE_UP_LONG, GestureAction.POWER_MENU),
            swipeDown = readAction(GestureSettingsKeys.LEFT_SWIPE_DOWN, GestureAction.SCREENSHOT),
            swipeDownLong = readAction(GestureSettingsKeys.LEFT_SWIPE_DOWN_LONG, GestureAction.LOCK_SCREEN),
            reversalFirst = readAction(GestureSettingsKeys.LEFT_SWIPE_REVERSAL_FIRST, GestureAction.NONE),
            reversalSecond = readAction(GestureSettingsKeys.LEFT_SWIPE_REVERSAL_SECOND, GestureAction.NONE),
            tap = readAction(GestureSettingsKeys.LEFT_TAP, GestureAction.NONE),
            doubleTap = readAction(GestureSettingsKeys.LEFT_DOUBLE_TAP, GestureAction.NONE),
            longPress = readAction(GestureSettingsKeys.LEFT_LONG_PRESS, GestureAction.NONE)
        ),
        rightEdge = RightEdgeConfig(
            swipeLeft = readAction(GestureSettingsKeys.RIGHT_SWIPE_LEFT, GestureAction.BACK),
            swipeLeftLong = readAction(GestureSettingsKeys.RIGHT_SWIPE_LEFT_LONG, GestureAction.LAST_APP),
            swipeUp = readAction(GestureSettingsKeys.RIGHT_SWIPE_UP, GestureAction.NEXT_TRACK),
            swipeUpLong = readAction(GestureSettingsKeys.RIGHT_SWIPE_UP_LONG, GestureAction.FLASHLIGHT),
            swipeDown = readAction(GestureSettingsKeys.RIGHT_SWIPE_DOWN, GestureAction.VOICE_ASSISTANT),
            swipeDownLong = readAction(GestureSettingsKeys.RIGHT_SWIPE_DOWN_LONG, GestureAction.EXPAND_PANEL),
            reversalFirst = readAction(GestureSettingsKeys.RIGHT_SWIPE_REVERSAL_FIRST, GestureAction.NONE),
            reversalSecond = readAction(GestureSettingsKeys.RIGHT_SWIPE_REVERSAL_SECOND, GestureAction.NONE),
            tap = readAction(GestureSettingsKeys.RIGHT_TAP, GestureAction.NONE),
            doubleTap = readAction(GestureSettingsKeys.RIGHT_DOUBLE_TAP, GestureAction.NONE),
            longPress = readAction(GestureSettingsKeys.RIGHT_LONG_PRESS, GestureAction.NONE)
        ),
        bottomEdge = BottomEdgeConfig(
            swipeUp = readAction(GestureSettingsKeys.BOTTOM_SWIPE_UP, GestureAction.HOME),
            swipeUpLong = readAction(GestureSettingsKeys.BOTTOM_SWIPE_UP_LONG, GestureAction.RECENT),
            swipeLeft = readAction(GestureSettingsKeys.BOTTOM_SWIPE_LEFT, GestureAction.LAST_APP),
            swipeLeftLong = readAction(GestureSettingsKeys.BOTTOM_SWIPE_LEFT_LONG, GestureAction.NONE),
            swipeRight = readAction(GestureSettingsKeys.BOTTOM_SWIPE_RIGHT, GestureAction.LAST_APP),
            swipeRightLong = readAction(GestureSettingsKeys.BOTTOM_SWIPE_RIGHT_LONG, GestureAction.NONE),
            reversalFirst = readAction(GestureSettingsKeys.BOTTOM_SWIPE_REVERSAL_FIRST, GestureAction.NONE),
            reversalSecond = readAction(GestureSettingsKeys.BOTTOM_SWIPE_REVERSAL_SECOND, GestureAction.NONE),
            tap = readAction(GestureSettingsKeys.BOTTOM_TAP, GestureAction.NONE),
            doubleTap = readAction(GestureSettingsKeys.BOTTOM_DOUBLE_TAP, GestureAction.NONE),
            longPress = readAction(GestureSettingsKeys.BOTTOM_LONG_PRESS, GestureAction.NONE)
        ),
        // 手势配置（第2段）
        leftEdgeSegment2 = LeftEdgeConfig(
            swipeRight = readAction(GestureSettingsKeys.LEFT_2_SWIPE_RIGHT, GestureAction.NONE),
            swipeRightLong = readAction(GestureSettingsKeys.LEFT_2_SWIPE_RIGHT_LONG, GestureAction.NONE),
            swipeUp = readAction(GestureSettingsKeys.LEFT_2_SWIPE_UP, GestureAction.NONE),
            swipeUpLong = readAction(GestureSettingsKeys.LEFT_2_SWIPE_UP_LONG, GestureAction.NONE),
            swipeDown = readAction(GestureSettingsKeys.LEFT_2_SWIPE_DOWN, GestureAction.NONE),
            swipeDownLong = readAction(GestureSettingsKeys.LEFT_2_SWIPE_DOWN_LONG, GestureAction.NONE),
            reversalFirst = readAction(GestureSettingsKeys.LEFT_2_SWIPE_REVERSAL_FIRST, GestureAction.NONE),
            reversalSecond = readAction(GestureSettingsKeys.LEFT_2_SWIPE_REVERSAL_SECOND, GestureAction.NONE),
            tap = readAction(GestureSettingsKeys.LEFT_2_TAP, GestureAction.NONE),
            doubleTap = readAction(GestureSettingsKeys.LEFT_2_DOUBLE_TAP, GestureAction.NONE),
            longPress = readAction(GestureSettingsKeys.LEFT_2_LONG_PRESS, GestureAction.NONE)
        ),
        rightEdgeSegment2 = RightEdgeConfig(
            swipeLeft = readAction(GestureSettingsKeys.RIGHT_2_SWIPE_LEFT, GestureAction.NONE),
            swipeLeftLong = readAction(GestureSettingsKeys.RIGHT_2_SWIPE_LEFT_LONG, GestureAction.NONE),
            swipeUp = readAction(GestureSettingsKeys.RIGHT_2_SWIPE_UP, GestureAction.NONE),
            swipeUpLong = readAction(GestureSettingsKeys.RIGHT_2_SWIPE_UP_LONG, GestureAction.NONE),
            swipeDown = readAction(GestureSettingsKeys.RIGHT_2_SWIPE_DOWN, GestureAction.NONE),
            swipeDownLong = readAction(GestureSettingsKeys.RIGHT_2_SWIPE_DOWN_LONG, GestureAction.NONE),
            reversalFirst = readAction(GestureSettingsKeys.RIGHT_2_SWIPE_REVERSAL_FIRST, GestureAction.NONE),
            reversalSecond = readAction(GestureSettingsKeys.RIGHT_2_SWIPE_REVERSAL_SECOND, GestureAction.NONE),
            tap = readAction(GestureSettingsKeys.RIGHT_2_TAP, GestureAction.NONE),
            doubleTap = readAction(GestureSettingsKeys.RIGHT_2_DOUBLE_TAP, GestureAction.NONE),
            longPress = readAction(GestureSettingsKeys.RIGHT_2_LONG_PRESS, GestureAction.NONE)
        ),
        bottomEdgeSegment2 = BottomEdgeConfig(
            swipeUp = readAction(GestureSettingsKeys.BOTTOM_2_SWIPE_UP, GestureAction.NONE),
            swipeUpLong = readAction(GestureSettingsKeys.BOTTOM_2_SWIPE_UP_LONG, GestureAction.NONE),
            swipeLeft = readAction(GestureSettingsKeys.BOTTOM_2_SWIPE_LEFT, GestureAction.NONE),
            swipeLeftLong = readAction(GestureSettingsKeys.BOTTOM_2_SWIPE_LEFT_LONG, GestureAction.NONE),
            swipeRight = readAction(GestureSettingsKeys.BOTTOM_2_SWIPE_RIGHT, GestureAction.NONE),
            swipeRightLong = readAction(GestureSettingsKeys.BOTTOM_2_SWIPE_RIGHT_LONG, GestureAction.NONE),
            reversalFirst = readAction(GestureSettingsKeys.BOTTOM_2_SWIPE_REVERSAL_FIRST, GestureAction.NONE),
            reversalSecond = readAction(GestureSettingsKeys.BOTTOM_2_SWIPE_REVERSAL_SECOND, GestureAction.NONE),
            tap = readAction(GestureSettingsKeys.BOTTOM_2_TAP, GestureAction.NONE),
            doubleTap = readAction(GestureSettingsKeys.BOTTOM_2_DOUBLE_TAP, GestureAction.NONE),
            longPress = readAction(GestureSettingsKeys.BOTTOM_2_LONG_PRESS, GestureAction.NONE)
        ),
        // 手势配置（第3段）
        leftEdgeSegment3 = LeftEdgeConfig(
            swipeRight = readAction(GestureSettingsKeys.LEFT_3_SWIPE_RIGHT, GestureAction.NONE),
            swipeRightLong = readAction(GestureSettingsKeys.LEFT_3_SWIPE_RIGHT_LONG, GestureAction.NONE),
            swipeUp = readAction(GestureSettingsKeys.LEFT_3_SWIPE_UP, GestureAction.NONE),
            swipeUpLong = readAction(GestureSettingsKeys.LEFT_3_SWIPE_UP_LONG, GestureAction.NONE),
            swipeDown = readAction(GestureSettingsKeys.LEFT_3_SWIPE_DOWN, GestureAction.NONE),
            swipeDownLong = readAction(GestureSettingsKeys.LEFT_3_SWIPE_DOWN_LONG, GestureAction.NONE),
            reversalFirst = readAction(GestureSettingsKeys.LEFT_3_SWIPE_REVERSAL_FIRST, GestureAction.NONE),
            reversalSecond = readAction(GestureSettingsKeys.LEFT_3_SWIPE_REVERSAL_SECOND, GestureAction.NONE),
            tap = readAction(GestureSettingsKeys.LEFT_3_TAP, GestureAction.NONE),
            doubleTap = readAction(GestureSettingsKeys.LEFT_3_DOUBLE_TAP, GestureAction.NONE),
            longPress = readAction(GestureSettingsKeys.LEFT_3_LONG_PRESS, GestureAction.NONE)
        ),
        rightEdgeSegment3 = RightEdgeConfig(
            swipeLeft = readAction(GestureSettingsKeys.RIGHT_3_SWIPE_LEFT, GestureAction.NONE),
            swipeLeftLong = readAction(GestureSettingsKeys.RIGHT_3_SWIPE_LEFT_LONG, GestureAction.NONE),
            swipeUp = readAction(GestureSettingsKeys.RIGHT_3_SWIPE_UP, GestureAction.NONE),
            swipeUpLong = readAction(GestureSettingsKeys.RIGHT_3_SWIPE_UP_LONG, GestureAction.NONE),
            swipeDown = readAction(GestureSettingsKeys.RIGHT_3_SWIPE_DOWN, GestureAction.NONE),
            swipeDownLong = readAction(GestureSettingsKeys.RIGHT_3_SWIPE_DOWN_LONG, GestureAction.NONE),
            reversalFirst = readAction(GestureSettingsKeys.RIGHT_3_SWIPE_REVERSAL_FIRST, GestureAction.NONE),
            reversalSecond = readAction(GestureSettingsKeys.RIGHT_3_SWIPE_REVERSAL_SECOND, GestureAction.NONE),
            tap = readAction(GestureSettingsKeys.RIGHT_3_TAP, GestureAction.NONE),
            doubleTap = readAction(GestureSettingsKeys.RIGHT_3_DOUBLE_TAP, GestureAction.NONE),
            longPress = readAction(GestureSettingsKeys.RIGHT_3_LONG_PRESS, GestureAction.NONE)
        ),
        bottomEdgeSegment3 = BottomEdgeConfig(
            swipeUp = readAction(GestureSettingsKeys.BOTTOM_3_SWIPE_UP, GestureAction.NONE),
            swipeUpLong = readAction(GestureSettingsKeys.BOTTOM_3_SWIPE_UP_LONG, GestureAction.NONE),
            swipeLeft = readAction(GestureSettingsKeys.BOTTOM_3_SWIPE_LEFT, GestureAction.NONE),
            swipeLeftLong = readAction(GestureSettingsKeys.BOTTOM_3_SWIPE_LEFT_LONG, GestureAction.NONE),
            swipeRight = readAction(GestureSettingsKeys.BOTTOM_3_SWIPE_RIGHT, GestureAction.NONE),
            swipeRightLong = readAction(GestureSettingsKeys.BOTTOM_3_SWIPE_RIGHT_LONG, GestureAction.NONE),
            reversalFirst = readAction(GestureSettingsKeys.BOTTOM_3_SWIPE_REVERSAL_FIRST, GestureAction.NONE),
            reversalSecond = readAction(GestureSettingsKeys.BOTTOM_3_SWIPE_REVERSAL_SECOND, GestureAction.NONE),
            tap = readAction(GestureSettingsKeys.BOTTOM_3_TAP, GestureAction.NONE),
            doubleTap = readAction(GestureSettingsKeys.BOTTOM_3_DOUBLE_TAP, GestureAction.NONE),
            longPress = readAction(GestureSettingsKeys.BOTTOM_3_LONG_PRESS, GestureAction.NONE)
        ),
        launchAppTargets = slots.launchAppTargets,
        launchAppFreeform = slots.launchAppFreeform,
        remindMinutes = slots.remindMinutes,
        shortcutTargets = slots.shortcutTargets,
        shortcutLabels = slots.shortcutLabels,
        // 【5.3.3-34】旧全局键始终作为回落：从 -9 之前升级，或在 -32/-33
        //（漏传槽位键）里配过快捷方式的用户，重新配置某一个槽位后，
        // 其余仍依赖全局键的槽位不该突然失效。
        legacyShortcutTarget = this[GestureSettingsKeys.SHORTCUT_INTENT_URI]?.takeIf { it.isNotBlank() },
        legacyShortcutLabel = this[GestureSettingsKeys.SHORTCUT_LABEL]?.takeIf { it.isNotBlank() }
    )
}

// 【5.3.0-22 F1】统计计数（daily_gesture_* / stats_period）写在同一个
// gestureDataStore 里，但完全不参与 GestureSettingsState 的构建：每次手势
// 写盘都会让下面的 map 产出一个与上次「内容完全相同」的 State，进而触发
// 服务层无条件 requestGestureSync() —— 全量重解析 + 主线程销毁重建全部
// 边缘悬浮窗。distinctUntilChanged() 依据 data class 的内容 equals 过滤掉
// 这类「值没变」的发射；用户真正改设置时 State 会变，照常发射。
fun Context.gestureSettingsFlow(): Flow<GestureSettingsState> = gestureDataStore.data
    .map { prefs -> prefs.toGestureSettingsState() }
    .distinctUntilChanged()

suspend fun Context.saveGestureEnabled(enabled: Boolean) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        prefs[GestureSettingsKeys.GESTURE_ENABLED] = enabled
    }
}

suspend fun Context.saveHideOverlay(hide: Boolean) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        prefs[GestureSettingsKeys.HIDE_OVERLAY] = hide
    }
}

suspend fun Context.saveHideFromRecents(hide: Boolean) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        prefs[GestureSettingsKeys.HIDE_FROM_RECENTS] = hide
    }
}

suspend fun Context.saveAvoidKeyboardOverlap(enabled: Boolean) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        prefs[GestureSettingsKeys.AVOID_KEYBOARD_OVERLAP] = enabled
    }
}

// 左侧边缘尺寸设置
suspend fun Context.saveLeftEdgeWidth(width: Int) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        prefs[GestureSettingsKeys.LEFT_EDGE_WIDTH] = width.coerceIn(10, 50)
    }
}

suspend fun Context.saveLeftEdgeHeightPercent(percent: Int) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        prefs[GestureSettingsKeys.LEFT_EDGE_HEIGHT_PERCENT] = percent.coerceIn(20, 100)
    }
}

suspend fun Context.saveLeftEdgePositionPercent(percent: Int) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        prefs[GestureSettingsKeys.LEFT_EDGE_POSITION_PERCENT] = percent.coerceIn(0, 100)
    }
}

suspend fun Context.saveLeftSegmentCount(count: Int) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        prefs[GestureSettingsKeys.LEFT_SEGMENT_COUNT] = count.coerceIn(1, 3)
    }
}

// 右侧边缘尺寸设置
suspend fun Context.saveRightEdgeWidth(width: Int) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        prefs[GestureSettingsKeys.RIGHT_EDGE_WIDTH] = width.coerceIn(10, 50)
    }
}

suspend fun Context.saveRightEdgeHeightPercent(percent: Int) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        prefs[GestureSettingsKeys.RIGHT_EDGE_HEIGHT_PERCENT] = percent.coerceIn(20, 100)
    }
}

suspend fun Context.saveRightEdgePositionPercent(percent: Int) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        prefs[GestureSettingsKeys.RIGHT_EDGE_POSITION_PERCENT] = percent.coerceIn(0, 100)
    }
}

suspend fun Context.saveRightSegmentCount(count: Int) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        prefs[GestureSettingsKeys.RIGHT_SEGMENT_COUNT] = count.coerceIn(1, 3)
    }
}

// 底部边缘尺寸设置
suspend fun Context.saveBottomEdgeHeight(height: Int) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        prefs[GestureSettingsKeys.BOTTOM_EDGE_HEIGHT] = height.coerceIn(10, 50)
    }
}

suspend fun Context.saveBottomEdgeWidthPercent(percent: Int) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        prefs[GestureSettingsKeys.BOTTOM_EDGE_WIDTH_PERCENT] = percent.coerceIn(20, 100)
    }
}

suspend fun Context.saveBottomSegmentCount(count: Int) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        prefs[GestureSettingsKeys.BOTTOM_SEGMENT_COUNT] = count.coerceIn(1, 3)
    }
}

// 保存单个手势动作
suspend fun Context.saveEdgeGesture(key: Preferences.Key<String>, action: GestureAction) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        prefs[key] = action.value
    }
}

// 保存启动应用动作绑定的目标包名，传 null 或空白清除绑定
suspend fun Context.saveLaunchAppTarget(actionKey: Preferences.Key<String>, packageName: String?) = withContext(Dispatchers.IO) {
    val targetKey = stringPreferencesKey(actionKey.name + GestureSettingsKeys.LAUNCH_APP_TARGET_SUFFIX)
    gestureDataStore.edit { prefs ->
        if (packageName.isNullOrBlank()) {
            prefs.minusAssign(targetKey)
        } else {
            prefs[targetKey] = packageName
        }
    }
}

// 保存启动应用动作的小窗启动标记，关闭时清除存储避免冗余
suspend fun Context.saveLaunchAppFreeform(actionKey: Preferences.Key<String>, enabled: Boolean) = withContext(Dispatchers.IO) {
    val flagKey = booleanPreferencesKey(actionKey.name + GestureSettingsKeys.LAUNCH_APP_FREEFORM_SUFFIX)
    gestureDataStore.edit { prefs ->
        if (enabled) {
            prefs[flagKey] = true
        } else {
            prefs.minusAssign(flagKey)
        }
    }
}

// 保存定时提醒动作的分钟数
suspend fun Context.saveRemindMinutes(actionKey: Preferences.Key<String>, minutes: Int) = withContext(Dispatchers.IO) {
    val minutesKey = intPreferencesKey(actionKey.name + GestureSettingsKeys.REMIND_MINUTES_SUFFIX)
    gestureDataStore.edit { prefs ->
        prefs[minutesKey] = minutes
    }
}

fun Context.appSwitchBlacklistFlow(): Flow<Set<String>> = gestureDataStore.data.map { prefs ->
    prefs[GestureSettingsKeys.APP_SWITCH_BLACKLIST] ?: emptySet()
}

suspend fun Context.saveAppSwitchBlacklist(blacklist: Set<String>) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        prefs[GestureSettingsKeys.APP_SWITCH_BLACKLIST] = blacklist
    }
}

suspend fun Context.addToAppSwitchBlacklist(packageNames: Set<String>) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        val current = prefs[GestureSettingsKeys.APP_SWITCH_BLACKLIST] ?: emptySet()
        prefs[GestureSettingsKeys.APP_SWITCH_BLACKLIST] = current + packageNames
    }
}

suspend fun Context.removeFromAppSwitchBlacklist(packageNames: Set<String>) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        val current = prefs[GestureSettingsKeys.APP_SWITCH_BLACKLIST] ?: emptySet()
        prefs[GestureSettingsKeys.APP_SWITCH_BLACKLIST] = current - packageNames
    }
}

// 初始化黑名单，将所有系统应用（包括无入口的）和本应用加入黑名单
// 有 QUERY_ALL_PACKAGES 权限时通过 getSystemAppPackages() 获取全部系统应用；
// 无权限或调用失败时使用已扫描的可启动系统应用兜底。
//
// 采用"合并"策略而非"回退"策略：
// - launcherApps 作为基础集合（来自已扫描的系统应用，总是由 AppRepository 传入）
// - getSystemAppPackages() 补充获取无入口的系统应用（可能因权限或瞬态异常失败）
// - 两者取并集，确保黑名单始终包含所有已知系统应用
suspend fun Context.initBlacklistIfNeeded(launcherApps: Set<String>? = null) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        // 自愈检测：如果已初始化但黑名单中只有本应用（竞态导致的损坏状态），则重新初始化
        val currentBlacklist = prefs[GestureSettingsKeys.APP_SWITCH_BLACKLIST] ?: emptySet()
        val onlySelf = currentBlacklist.size == 1 && currentBlacklist.contains(packageName)

        if (prefs[GestureSettingsKeys.BLACKLIST_INITIALIZED] != true || onlySelf) {
            // 以 launcherApps 为基础（来自已扫描的应用列表，最可靠）
            val apps = launcherApps?.toMutableSet() ?: mutableSetOf()
            // 补充获取系统应用（含无入口的），可能因权限不足或瞬态异常失败
            runCatching { getSystemAppPackages() }.getOrNull()?.let { systemApps ->
                apps.addAll(systemApps)
            }
            // 确保本应用始终在黑名单中
            apps.add(packageName)
            prefs[GestureSettingsKeys.APP_SWITCH_BLACKLIST] = apps
            prefs[GestureSettingsKeys.BLACKLIST_INITIALIZED] = true
        }
    }
}

// 重置黑名单初始化标志，用于用户重新授予 QUERY_ALL_PACKAGES 后重新初始化
suspend fun Context.resetBlacklistInitialized() = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        prefs.remove(GestureSettingsKeys.BLACKLIST_INITIALIZED)
    }
}

suspend fun Context.saveVibrationEnabled(enabled: Boolean) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        prefs[GestureSettingsKeys.VIBRATION_ENABLED] = enabled
    }
}

suspend fun Context.saveDoubleSwipeEnabled(enabled: Boolean) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        prefs[GestureSettingsKeys.DOUBLE_SWIPE_ENABLED] = enabled
    }
}

// 【EG-FEATURE 5.2.2-13】长按与滑动顺序总开关
suspend fun Context.saveSwipeThenHold(enabled: Boolean) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        prefs[GestureSettingsKeys.SWIPE_THEN_HOLD] = enabled
    }
}

// 【EG-FEATURE 5.2.2-16】行为参数保存（滑块只在松手时落盘，避免拖动中反复重建边缘视图）
suspend fun Context.saveSwipeThresholdPx(value: Int) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        prefs[GestureSettingsKeys.SWIPE_THRESHOLD_PX] = value.coerceIn(30, 160)
    }
}

suspend fun Context.saveDoubleTapTimeoutMs(value: Int) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        prefs[GestureSettingsKeys.DOUBLE_TAP_TIMEOUT_MS] = value.coerceIn(100, 500)
    }
}

suspend fun Context.saveHoldTimeoutMs(value: Int) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        prefs[GestureSettingsKeys.HOLD_TIMEOUT_MS] = value.coerceIn(100, 600)
    }
}

suspend fun Context.saveTriggerOnThreshold(enabled: Boolean) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        prefs[GestureSettingsKeys.TRIGGER_ON_THRESHOLD] = enabled
    }
}

// 背面双击设置
suspend fun Context.saveBackTapEnabled(enabled: Boolean) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        prefs[GestureSettingsKeys.BACK_TAP_ENABLED] = enabled
    }
}

suspend fun Context.saveBackTapSensitivity(sensitivity: Int) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        prefs[GestureSettingsKeys.BACK_TAP_SENSITIVITY] = sensitivity.coerceIn(1, 10)
    }
}

suspend fun Context.saveBackTapRange(range: Int) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        prefs[GestureSettingsKeys.BACK_TAP_RANGE] = range.coerceIn(1, 10)
    }
}

suspend fun Context.saveBackTapAction(action: GestureAction) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        prefs[GestureSettingsKeys.BACK_TAP_ACTION] = action.value
    }
}

suspend fun Context.saveBackTapMode(mode: BackTapMode) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        prefs[GestureSettingsKeys.BACK_TAP_MODE] = mode.value
    }
}

suspend fun Context.saveBackTapPauseOnCharging(pause: Boolean) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        prefs[GestureSettingsKeys.BACK_TAP_PAUSE_ON_CHARGING] = pause
    }
}

private fun Context.getSystemAppPackages(): Set<String> {
    val pm = packageManager
    val systemApps = mutableSetOf<String>()
    val installedApps = pm.getInstalledApplications(0)
    for (app in installedApps) {
        if (app.flags and ApplicationInfo.FLAG_SYSTEM != 0 ||
            app.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP != 0) {
            systemApps.add(app.packageName)
        }
    }
    return systemApps
}
