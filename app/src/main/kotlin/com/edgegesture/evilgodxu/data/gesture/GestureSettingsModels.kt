package com.edgegesture.evilgodxu.data.gesture

enum class EdgePosition {
    LEFT, RIGHT, BOTTOM
}

// 触发反馈与底部小白条的外观设置。
// 静止态的触发区沿用既有渲染，这里只描述叠加的反馈层与提示条
data class EdgeAppearance(
    val feedbackEnabled: Boolean = true,
    val feedbackWidth: Int = DEFAULT_FEEDBACK_WIDTH,
    // 第1段反馈色，单段时即为整体反馈色
    val feedbackColor: Int = DEFAULT_FEEDBACK_COLOR,
    // 分段启用后第2、3段各自独立的反馈色，按段号在三边之间共享
    val feedbackColorSegment2: Int = DEFAULT_FEEDBACK_COLOR,
    val feedbackColorSegment3: Int = DEFAULT_FEEDBACK_COLOR,
    // 分段之间留出的缝隙（dp），同时作用于触发区、反馈带与小白条的分段
    val segmentGap: Int = DEFAULT_SEGMENT_GAP,
    // 透明度：100% 表示完全透明，0% 表示完全不透明
    val feedbackTransparency: Int = DEFAULT_FEEDBACK_TRANSPARENCY,
    val barVisible: Boolean = false,
    val barWidth: Int = DEFAULT_BAR_WIDTH,
    val barHeight: Int = DEFAULT_BAR_HEIGHT,
    val barBottomMargin: Int = DEFAULT_BAR_MARGIN,
    val barColor: Int = DEFAULT_BAR_COLOR,
) {
    // 段号从 0 起：0/1/2 对应第1/2/3段
    fun feedbackColorAt(segmentIndex: Int): Int = when (segmentIndex) {
        1 -> feedbackColorSegment2
        2 -> feedbackColorSegment3
        else -> feedbackColor
    }

    // 反馈带渲染色：颜色只存 RGB，透明度在这里换算成 alpha
    fun feedbackArgbAt(segmentIndex: Int): Int =
        withTransparency(feedbackColorAt(segmentIndex), feedbackTransparency)

    // 小白条渲染色：不透明度固定为系统手势条的观感，不单独暴露成设置项
    val barArgb: Int get() = withAlpha(barColor, BAR_ALPHA)

    companion object {
        const val DEFAULT_FEEDBACK_WIDTH = 12
        const val DEFAULT_FEEDBACK_COLOR = 0xFFFFFFFF.toInt()
        const val DEFAULT_FEEDBACK_TRANSPARENCY = 20
        const val DEFAULT_SEGMENT_GAP = 1
        const val DEFAULT_BAR_WIDTH = 144
        const val DEFAULT_BAR_HEIGHT = 4
        const val DEFAULT_BAR_MARGIN = 5
        const val DEFAULT_BAR_COLOR = 0xFFFFFFFF.toInt()
        const val BAR_ALPHA = 78

        const val FEEDBACK_WIDTH_RANGE_MIN = 5
        const val FEEDBACK_WIDTH_RANGE_MAX = 120
        const val TRANSPARENCY_RANGE_MIN = 0
        const val TRANSPARENCY_RANGE_MAX = 100
        const val SEGMENT_GAP_RANGE_MIN = 0
        const val SEGMENT_GAP_RANGE_MAX = 12
        const val BAR_WIDTH_RANGE_MIN = 40
        const val BAR_WIDTH_RANGE_MAX = 240
        const val BAR_HEIGHT_RANGE_MIN = 2
        const val BAR_HEIGHT_RANGE_MAX = 12
        const val BAR_MARGIN_RANGE_MIN = 0
        const val BAR_MARGIN_RANGE_MAX = 40
    }
}

// 用百分比 alpha 替换颜色的透明度通道，保留 RGB
internal fun withAlpha(argb: Int, alphaPercent: Int): Int {
    val alpha = (alphaPercent.coerceIn(0, 100) * 255 + 50) / 100
    return (argb and 0x00FFFFFF) or (alpha shl 24)
}

// 透明度语义：100% 完全透明，0% 完全不透明，与界面滑杆的读数一致
internal fun withTransparency(argb: Int, transparencyPercent: Int): Int =
    withAlpha(argb, 100 - transparencyPercent.coerceIn(0, 100))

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
    override val longPress: GestureAction = GestureAction.NONE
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
    override val longPress: GestureAction = GestureAction.NONE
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
    override val longPress: GestureAction = GestureAction.NONE
) : EdgeTapGestureConfig

data class GestureSettingsState(
    val gestureEnabled: Boolean = false,
    val hideOverlay: Boolean = false,
    val hideFromRecents: Boolean = false,
    val avoidKeyboardOverlap: Boolean = false,
    val vibrationEnabled: Boolean = false,
    val doubleSwipeEnabled: Boolean = false,
    val longPressDelayMs: Int = DEFAULT_LONG_PRESS_DELAY_MS,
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
    // 边缘外观：按边显隐、配色、触发态高亮与底部小白条
    val edgeAppearance: EdgeAppearance = EdgeAppearance(),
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
    val remindMinutes: Map<String, Int> = emptyMap()
) {
    companion object {
        const val DEFAULT_LONG_PRESS_DELAY_MS = 400
        const val LONG_PRESS_DELAY_MIN_MS = 100
        const val LONG_PRESS_DELAY_MAX_MS = 1000
        const val LONG_PRESS_DELAY_STEP_MS = 50
    }
}
