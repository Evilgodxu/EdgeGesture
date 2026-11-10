package com.edgegesture.evilgodxu.screens.gesture.service

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import com.edgegesture.evilgodxu.data.gesture.BottomEdgeConfig
import com.edgegesture.evilgodxu.data.gesture.EdgePosition
import com.edgegesture.evilgodxu.data.gesture.EdgeTapGestureConfig
import com.edgegesture.evilgodxu.data.gesture.GestureAction
import com.edgegesture.evilgodxu.data.gesture.GestureSettingsKeys
import com.edgegesture.evilgodxu.data.gesture.GestureSettingsState
import com.edgegesture.evilgodxu.data.gesture.LeftEdgeConfig
import com.edgegesture.evilgodxu.data.gesture.RightEdgeConfig
import com.edgegesture.evilgodxu.data.gesture.VibrationMode
import com.edgegesture.evilgodxu.data.gesture.isSegmentEnabled
import com.edgegesture.evilgodxu.data.gesture.resolvedVibrationMode
import kotlin.math.abs

class AccessibilityGestureDetector(
    private val callback: GestureCallback
) {

    interface GestureCallback {
        fun onGestureAction(
            action: GestureAction,
            launchAppTarget: String?,
            useFreeform: Boolean,
            remindMinutes: Int?,
            shortcutTarget: String?
        )
    }

    // 手势解析结果：动作 + 启动应用动作绑定的目标包名 + 是否以小窗模式启动 + 定时提醒分钟数
    private data class ResolvedGesture(
        val action: GestureAction,
        val launchAppTarget: String?,
        val useFreeform: Boolean,
        val remindMinutes: Int?,
        // 【EG-FEATURE 5.2.2-10】该槽位绑定的快捷方式目标 Intent URI
        val shortcutTarget: String? = null
    )

    enum class SwipeDirection {
        UP, DOWN, LEFT, RIGHT
    }

    // 点击类手势类型，对应配置页槽位 8（单击）/9（双击）/10（长按）
    private enum class TapType { SINGLE, DOUBLE, LONG_PRESS }

    @SuppressLint("ClickableViewAccessibility")
    fun setupGestureDetection(
        view: View,
        position: EdgePosition,
        segmentIndex: Int,
        settingsProvider: () -> GestureSettingsState
    ) {
        var startX = 0f
        var startY = 0f
        var isSwipeStarted = false
        // 二次滑动模式下的待确认方向，跨触摸会话持久保持
        var pendingDirection: SwipeDirection? = null
        // 长按（不滑动）动作是否已在定时器中派发
        var isLongPressActionTriggered = false
        // 本次触摸是否为双击的第二次点击
        var isSecondTap = false
        // 【EG-FEATURE 5.2.2-16】越阈值即触发已成功派发普通滑动
        var thresholdTriggered = false
        // 【EG-FEATURE 5.2.2-12】往复滑动轨迹识别：左右边缘纵向、底边横向
        val tracker = ReversalSwipeTracker(
            if (position == EdgePosition.BOTTOM) ReversalSwipeTracker.Axis.HORIZONTAL
            else ReversalSwipeTracker.Axis.VERTICAL
        )
        // 仅当该段任一往复槽位配置了动作时才启用往复裁决
        var armedForTouch = false
        // 【EG-FEATURE 5.2.2-13】该段是否配置了任一「长按 X 滑」动作。
        // 【EG-FEATURE 5.3.0-19】不再用于抑制超时派发，仅保留给 ACTION_UP 的
        // 纯长按回落裁决；超时阶段改按「纯长按槽是否配动作」精判。
        var holdSwipeConfigured = false
        // 轨迹时间轴：按下 / 首次明显移动 / 最后一次明显移动
        var downTime = 0L
        var firstMoveTime = 0L
        var lastMoveTime = 0L
        var lastMoveMain = 0f
        var maxMoveAbs = 0f
        // 【EG-FEATURE 5.2.2-16】滑动阈值 / 双击时间 / 按住超时改为运行时读取用户设置，
        // 默认值仍是 80px / 300ms / 200ms，与 5.2.2-13 的硬编码行为一致。
        // 【5.3.0-26】判定「手指仍在移动」的最小位移（像素）：提到 8px，
        // 按住时手指的细微抖动不再刷新时间轴（计时已不由 MOVE 重排）。
        val moveEpsilon = 8f
        val tapSlop = ViewConfiguration.get(view.context).scaledTouchSlop.toFloat()

        // 【EG-FEATURE 5.3.0-19】按住超时恢复为「执行时机」：到点即按当前
        // 轨迹派发已可确定的手势，不再一律等 ACTION_UP。
        // 最后一次位移（超时回调判方向用）
        var lastDeltaX = 0f
        var lastDeltaY = 0f
        // 一次触摸只做一次长按震动（「先滑再长按」只在滑到位时起算一次）
        var holdVibrationFired = false
        // 【EG-FEATURE 5.3.0-20】默认「先长按后滑」模式下，超时到点且手指
        // 未滑动时确认长按阶段成立；之后 MOVE 滑动达标即派发长按滑动，
        // 不再等 ACTION_UP 松手。
        var holdBeforeArmed = false
        // 【EG-FEATURE 5.3.0-26】「先滑动再长按」：方向/阈值确认时一次性
        // 起算按住超时，后续微动不再重排，避免「越滑越迟钝」。
        var holdSwipeArmed = false
        var armedDirection: SwipeDirection? = null
        var holdRetryUsed = false
        // 局部函数 onHoldTimeout() 需要重排同一个 Runnable；用先声明的
        // 可变引用承接，赋值在 holdTimeoutRunnable 定义之后完成。
        var retryHoldTimeout: (() -> Unit)? = null

        val handler = Handler(Looper.getMainLooper())

        /**
         * 【EG-FEATURE 5.3.0-20 / 5.3.0-26】按住超时统一裁决：两种长按顺序
         * 都由超时驱动，只要涉及长按就不再依赖 ACTION_UP 松手。
         *
         *  - 手指未构成滑动 + 纯长按槽配了动作 -> 立即派发纯长按；
         *    槽为空：默认「先长按后滑」置 holdBeforeArmed，确认长按阶段
         *    成立，之后滑动在 MOVE 阶段立即派发长按滑动。
         *  - 「先滑再长按」：首次达到滑动阈值且方向明确时锁定方向并
         *    一次性起算超时，手指后续微动不再重排；到点即用锁定方向
         *    派发长按滑动（按槽位精判，不再按往复轴一刀切排除）。
         *  - 默认「先长按后滑」若在超时前就已开始滑动，说明没有先按住，
         *    仍由 ACTION_UP 用完整轨迹裁决为普通滑动。
         */
        fun fireHoldSwipe(direction: SwipeDirection, s: GestureSettingsState): Boolean {
            if (resolveAction(position, segmentIndex, direction, true, s) == GestureAction.NONE) {
                return false
            }
            if (s.doubleSwipeEnabled && pendingDirection != direction) {
                // 二次滑动：第一次只记方向，等第二次同方向再执行
                pendingDirection = direction
                return false
            }
            pendingDirection = null
            isLongPressActionTriggered = true
            dispatchSwipe(position, segmentIndex, direction, true, s)
            return true
        }

        fun onHoldTimeout() {
            val s = settingsProvider()
            if (!s.isSegmentEnabled(position, segmentIndex)) return
            if (s.vibrationEnabled && !holdVibrationFired) {
                holdVibrationFired = true
                if (s.resolvedVibrationMode() == VibrationMode.SYSTEM) {
                    view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                } else {
                    view.context.performGestureVibration(s, 80L)
                }
            }
            if (isLongPressActionTriggered || thresholdTriggered) return

            val moved = maxMoveAbs >= s.swipeThresholdPx.toFloat()
            if (!moved) {
                val gesture = resolveTapGesture(position, segmentIndex, TapType.LONG_PRESS, s)
                if (gesture.action != GestureAction.NONE) {
                    isLongPressActionTriggered = true
                    callback.onGestureAction(
                        gesture.action, gesture.launchAppTarget, gesture.useFreeform,
                        gesture.remindMinutes, gesture.shortcutTarget
                    )
                } else if (!s.swipeThenHold) {
                    // 【EG-FEATURE 5.3.0-20】超时已确认长按阶段成立；后续滑动
                    // 在 MOVE 阶段直接执行长按滑动，不再等 ACTION_UP 松手。
                    holdBeforeArmed = true
                }
                return
            }

            if (!s.swipeThenHold) return
            // 【EG-FEATURE 5.3.0-26】先滑再长按：用阈值确认那一刻锁定的
            // 方向派发；定时器起算点已在 MOVE 阶段确定，不再被后续微动推迟。
            if (holdSwipeArmed) {
                val direction = armedDirection
                    ?: resolveSwipeDirection(lastDeltaX, lastDeltaY)
                val fired = fireHoldSwipe(direction, s)
                if (!fired && !holdRetryUsed && s.doubleSwipeEnabled &&
                    pendingDirection == direction &&
                    !isLongPressActionTriggered && !thresholdTriggered
                ) {
                    // 二次滑动：第一次只记方向，再给同一次触摸一次超时机会
                    holdRetryUsed = true
                    retryHoldTimeout?.invoke()
                }
                return
            }
            val direction = resolveSwipeDirection(lastDeltaX, lastDeltaY)
            fireHoldSwipe(direction, s)
        }
        // DOWN 启动、MOVE 仅在首次滑到位时重排一次、UP/CANCEL 取消
        val holdTimeoutRunnable = Runnable { onHoldTimeout() }
        retryHoldTimeout = {
            handler.postDelayed(holdTimeoutRunnable, settingsProvider().holdTimeoutMs.toLong())
        }
        // 已配置双击时，单击动作延迟到双击窗口结束后才触发
        var pendingSingleTap: Runnable? = null

        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    // 【EG-FEATURE】分段开关关闭时该段触摸彻底停用：不消费事件、不建长按定时器。
                    // 与边缘视图的 FLAG_NOT_TOUCHABLE 构成双保险。
                    if (!settingsProvider().isSegmentEnabled(position, segmentIndex)) {
                        return@setOnTouchListener false
                    }
                    val pendingSingle = pendingSingleTap
                    if (pendingSingle != null) {
                        handler.removeCallbacks(pendingSingle)
                        pendingSingleTap = null
                        isSecondTap = true
                    } else {
                        isSecondTap = false
                    }
                    tracker.onDown(event.rawX, event.rawY, event.eventTime)
                    val settings = settingsProvider()
                    armedForTouch = reversalArmed(position, segmentIndex, settings)
                    holdSwipeConfigured = hasHoldSwipeConfig(position, segmentIndex, settings)
                    startX = event.rawX
                    startY = event.rawY
                    downTime = event.eventTime
                    firstMoveTime = 0L
                    lastMoveTime = downTime
                    lastMoveMain = 0f
                    maxMoveAbs = 0f
                    isSwipeStarted = false
                    isLongPressActionTriggered = false
                    thresholdTriggered = false
                    holdVibrationFired = false
                    lastDeltaX = 0f
                    lastDeltaY = 0f
                    holdBeforeArmed = false
                    holdSwipeArmed = false
                    armedDirection = null
                    holdRetryUsed = false

                    // 【EG-FEATURE 5.3.0-19】超时定时器在按下时启动，到点即裁决派发；
                    // 【5.3.0-26】「先滑再长按」在首次滑到位时重排一次，之后不再重排。
                    handler.removeCallbacks(holdTimeoutRunnable)
                    handler.postDelayed(holdTimeoutRunnable, settings.holdTimeoutMs.toLong())
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val deltaX = event.rawX - startX
                    val deltaY = event.rawY - startY
                    val moveSettings = settingsProvider()
                    val swipeThreshold = moveSettings.swipeThresholdPx.toFloat()
                    // 主轴：左右边缘取 Y，底边取 X；时间轴由本函数独立记录，
                    // 不依赖 tracker 返回值（tracker 超时后置无效，长按滑动仍应可裁决）。
                    val main = if (position == EdgePosition.BOTTOM) deltaX else deltaY
                    val mainAbs = abs(main)
                    if (mainAbs > maxMoveAbs) maxMoveAbs = mainAbs

                    tracker.onMove(event.rawX, event.rawY, event.eventTime)
                    if (firstMoveTime == 0L && mainAbs >= ReversalSwipeTracker.MEANINGFUL_MOVE_PX) {
                        firstMoveTime = event.eventTime
                    }
                    lastDeltaX = deltaX
                    lastDeltaY = deltaY
                    // 【EG-FEATURE 5.3.0-26】「先滑再长按」：只在首次达到
                    // 滑动阈值且主轴方向明确时一次性起算按住超时；此后手指
                    // 继续微动不再重排，总延迟 = 滑到位 + holdTimeout。
                    if (moveSettings.swipeThenHold &&
                        !holdSwipeArmed &&
                        !isLongPressActionTriggered &&
                        !thresholdTriggered &&
                        mainAbs >= swipeThreshold
                    ) {
                        val direction = resolveSwipeDirection(deltaX, deltaY)
                        val isVertical = direction == SwipeDirection.UP || direction == SwipeDirection.DOWN
                        val mainAxis = if (isVertical) abs(deltaY) else abs(deltaX)
                        val crossAxis = if (isVertical) abs(deltaX) else abs(deltaY)
                        if (mainAxis >= 1.5f * crossAxis) {
                            holdSwipeArmed = true
                            armedDirection = direction
                            handler.removeCallbacks(holdTimeoutRunnable)
                            handler.postDelayed(
                                holdTimeoutRunnable,
                                moveSettings.holdTimeoutMs.toLong()
                            )
                        }
                    }
                    if (abs(main - lastMoveMain) >= moveEpsilon) {
                        lastMoveTime = event.eventTime
                        lastMoveMain = main
                    }

                    if (!isSwipeStarted &&
                        (abs(deltaX) > swipeThreshold || abs(deltaY) > swipeThreshold)
                    ) {
                        isSwipeStarted = true
                        // 【EG-FEATURE 5.2.2-16】越阈值即触发（默认关）。
                        // 修复 5.2.2-14 的三处问题：
                        //  1) 原实现无条件置 thresholdTriggered，即使该方向是空槽位也会
                        //     短路 ACTION_UP，导致这一滑彻底没反应；
                        //  2) 原用 !armedForTouch && !holdSwipeConfigured 整段排除，
                        //     配了往复或长按滑动的段（本应用核心功能）开关形同虚设；
                        //  3) 原用越阈值瞬时位移判向，斜滑容易触发错槽位。
                        // 现在：先解析槽位，只有动作非 NONE、方向主轴明确、且该方向
                        // 不构成组合手势时才真正派发；否则一律回落 ACTION_UP 统一裁决。
                        if (moveSettings.triggerOnThreshold && !thresholdTriggered) {
                            val direction = resolveSwipeDirection(deltaX, deltaY)
                            val isVertical = direction == SwipeDirection.UP || direction == SwipeDirection.DOWN
                            val mainAxis = if (isVertical) abs(deltaY) else abs(deltaX)
                            val crossAxis = if (isVertical) abs(deltaX) else abs(deltaY)
                            if (mainAxis > swipeThreshold &&
                                mainAxis >= 1.5f * crossAxis &&
                                canFireEarly(position, segmentIndex, direction, moveSettings)
                            ) {
                                val gesture = resolveGesture(position, segmentIndex, direction, false, moveSettings)
                                if (gesture.action != GestureAction.NONE) {
                                    // 二次滑动：只有「第二次同方向」能在 MOVE 阶段派发；
                                    // 第一次只记方向，不置位，让 ACTION_UP 正常裁决。
                                    val fireEarly = if (moveSettings.doubleSwipeEnabled) {
                                        pendingDirection == direction
                                    } else true
                                    if (fireEarly) {
                                        pendingDirection = null
                                        thresholdTriggered = true
                                        handler.removeCallbacks(holdTimeoutRunnable)
                                        callback.onGestureAction(
                                            gesture.action, gesture.launchAppTarget,
                                            gesture.useFreeform, gesture.remindMinutes,
                                            gesture.shortcutTarget
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 【EG-FEATURE 5.3.0-20】默认「先长按后滑」：超时已确认长按
                    // 阶段成立，之后主轴位移达标且方向明确即在 MOVE 阶段派发
                    // 长按滑动，不必等 ACTION_UP 松手。空槽位不派发，继续
                    // 留给 ACTION_UP 的普通滑动裁决。
                    if (holdBeforeArmed &&
                        !isLongPressActionTriggered &&
                        !thresholdTriggered &&
                        mainAbs >= swipeThreshold
                    ) {
                        val direction = resolveSwipeDirection(deltaX, deltaY)
                        val isVertical = direction == SwipeDirection.UP || direction == SwipeDirection.DOWN
                        val mainAxis = if (isVertical) abs(deltaY) else abs(deltaX)
                        val crossAxis = if (isVertical) abs(deltaX) else abs(deltaY)
                        if (mainAxis >= 1.5f * crossAxis && fireHoldSwipe(direction, moveSettings)) {
                            handler.removeCallbacks(holdTimeoutRunnable)
                        }
                    }
                    isSwipeStarted
                }
                MotionEvent.ACTION_UP -> {
                    val deltaX = event.rawX - startX
                    val deltaY = event.rawY - startY
                    val absDeltaX = abs(deltaX)
                    val absDeltaY = abs(deltaY)
                    val upTime = event.eventTime

                    handler.removeCallbacks(holdTimeoutRunnable)

                    // 【EG-FEATURE 5.2.2-16】MOVE 阶段已成功派发，松手不再重复裁决
                    if (thresholdTriggered) {
                        return@setOnTouchListener true
                    }

                    // 【EG-FEATURE 5.3.0-19】超时阶段已派发（纯长按 / 长按滑动），
                    // 松手不再重复裁决
                    if (isLongPressActionTriggered) {
                        return@setOnTouchListener true
                    }

                    // 【EG-FEATURE 5.2.2-12】往复优先：命中即消费事件，
                    // 并清掉跨会话的待确认方向。
                    if (armedForTouch) {
                        val reversal = tracker.onUp(event.rawX, event.rawY, upTime)
                        if (reversal != ReversalSwipeTracker.Result.NONE) {
                            pendingDirection = null
                            dispatchReversal(position, segmentIndex, reversal, settingsProvider())
                            return@setOnTouchListener true
                        }
                    }

                    val settings = settingsProvider()
                    val swipeThreshold = settings.swipeThresholdPx.toFloat()
                    val holdTimeout = settings.holdTimeoutMs.toLong()
                    val isSwipe = absDeltaX > swipeThreshold || absDeltaY > swipeThreshold

                    if (isSwipe) {
                        // 【EG-FEATURE 5.2.2-13 / 5.3.0-26】停顿段位置决定「长按 X 滑」
                        // 还是「普通 X 滑」；主路径已由超时派发，这里只作为未派发时的
                        // ACTION_UP 回落裁决：
                        // 默认（先长按后滑动）= 按下先停够再滑；
                        // 开启总开关（先滑动再长按）= 滑到位后停够。
                        val holdBefore = firstMoveTime != 0L &&
                            firstMoveTime - downTime >= holdTimeout
                        val holdAfter = upTime - lastMoveTime >= holdTimeout
                        val isLongPress = if (settings.swipeThenHold) holdAfter else holdBefore
                        // 以起止点总位移裁定向，与 MOVE 阶段共用同一判向基准
                        val direction = resolveSwipeDirection(deltaX, deltaY)
                        if (settings.doubleSwipeEnabled) {
                            if (pendingDirection == direction) {
                                dispatchSwipe(position, segmentIndex, direction, isLongPress, settings)
                                pendingDirection = null
                            } else {
                                pendingDirection = direction
                            }
                        } else {
                            dispatchSwipe(position, segmentIndex, direction, isLongPress, settings)
                        }
                    } else if (absDeltaX <= tapSlop && absDeltaY <= tapSlop) {
                        // 【EG-FEATURE 5.2.2-13】该段配了长按 X 滑时，纯长按延后到松手裁决：
                        // 全程未构成滑动且触摸时长达标 → 纯长按。
                        if (holdSwipeConfigured && upTime - downTime >= holdTimeout) {
                            val gesture = resolveTapGesture(position, segmentIndex, TapType.LONG_PRESS, settings)
                            if (gesture.action != GestureAction.NONE) {
                                callback.onGestureAction(gesture.action, gesture.launchAppTarget, gesture.useFreeform, gesture.remindMinutes, gesture.shortcutTarget)
                            }
                            return@setOnTouchListener true
                        }
                        if (isSecondTap) {
                            // 第二次点击：触发双击动作（单击已在按下阶段取消）
                            val gesture = resolveTapGesture(position, segmentIndex, TapType.DOUBLE, settings)
                            if (gesture.action != GestureAction.NONE) {
                                callback.onGestureAction(gesture.action, gesture.launchAppTarget, gesture.useFreeform, gesture.remindMinutes, gesture.shortcutTarget)
                            }
                        } else {
                            val doubleGesture = resolveTapGesture(position, segmentIndex, TapType.DOUBLE, settings)
                            val singleGesture = resolveTapGesture(position, segmentIndex, TapType.SINGLE, settings)
                            if (doubleGesture.action != GestureAction.NONE) {
                                // 已配置双击：单击延迟到双击窗口结束，避免与双击冲突
                                val runnable = Runnable {
                                    pendingSingleTap = null
                                    if (singleGesture.action != GestureAction.NONE) {
                                        callback.onGestureAction(singleGesture.action, singleGesture.launchAppTarget, singleGesture.useFreeform, singleGesture.remindMinutes, singleGesture.shortcutTarget)
                                    }
                                }
                                pendingSingleTap = runnable
                                handler.postDelayed(runnable, settings.doubleTapTimeoutMs.toLong())
                            } else if (singleGesture.action != GestureAction.NONE) {
                                // 未配置双击：单击立即触发
                                callback.onGestureAction(singleGesture.action, singleGesture.launchAppTarget, singleGesture.useFreeform, singleGesture.remindMinutes, singleGesture.shortcutTarget)
                            }
                        }
                    }
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    handler.removeCallbacks(holdTimeoutRunnable)
                    pendingDirection = null
                    thresholdTriggered = false
                    holdBeforeArmed = false
                    holdSwipeArmed = false
                    armedDirection = null
                    holdRetryUsed = false
                    false
                }
                else -> false
            }
        }
    }

    // 【EG-FEATURE 5.2.2-13】该段是否配置了任一「长按 X 滑」动作。
    // 【EG-FEATURE 5.3.0-20】仅保留给 ACTION_UP 的纯长按回落裁决；
    // 超时与 MOVE 阶段一律按「该方向槽位是否配动作」精判，不整段连坐。
    private fun hasHoldSwipeConfig(
        position: EdgePosition,
        segmentIndex: Int,
        settings: GestureSettingsState
    ): Boolean {
        val directions = when (position) {
            EdgePosition.LEFT -> listOf(SwipeDirection.RIGHT, SwipeDirection.UP, SwipeDirection.DOWN)
            EdgePosition.RIGHT -> listOf(SwipeDirection.LEFT, SwipeDirection.UP, SwipeDirection.DOWN)
            EdgePosition.BOTTOM -> listOf(SwipeDirection.UP, SwipeDirection.LEFT, SwipeDirection.RIGHT)
        }
        return directions.any {
            resolveAction(position, segmentIndex, it, true, settings) != GestureAction.NONE
        }
    }

    // 【EG-FEATURE 5.2.2-16】该方向能否安全地在越阈值时提前派发普通滑动。
    // 组合手势必须等 ACTION_UP 用完整轨迹裁决，所以按「方向 + 往复轴」精确排除，
    // 而不是像 5.2.2-14 那样整段一刀切。左右边缘的往复是纵向（上/下），
    // 底边是横向（左/右）；只有落在往复轴上的方向才需要等松手。
    private fun canFireEarly(
        position: EdgePosition,
        segmentIndex: Int,
        direction: SwipeDirection,
        settings: GestureSettingsState
    ): Boolean {
        if (!settings.isSegmentEnabled(position, segmentIndex)) return false
        // 该方向配了「长按 X 滑」：停顿段可能把普通滑变成长按滑，必须等松手
        if (resolveAction(position, segmentIndex, direction, true, settings) != GestureAction.NONE) return false
        // 该段配了往复，且当前方向落在往复轴上：可能是往复的起手段，必须等松手
        if (reversalArmed(position, segmentIndex, settings)) {
            val reversalIsHorizontal = position == EdgePosition.BOTTOM
            val directionIsHorizontal = direction == SwipeDirection.LEFT || direction == SwipeDirection.RIGHT
            if (reversalIsHorizontal == directionIsHorizontal) return false
        }
        return true
    }

    // 依据起止点位移判定主方向，纵向/横向互斥
    private fun resolveSwipeDirection(deltaX: Float, deltaY: Float): SwipeDirection {
        return if (abs(deltaY) > abs(deltaX)) {
            if (deltaY > 0) SwipeDirection.DOWN else SwipeDirection.UP
        } else {
            if (deltaX > 0) SwipeDirection.RIGHT else SwipeDirection.LEFT
        }
    }

    // 解析并派发滑动类手势（含长按+滑动）
    private fun dispatchSwipe(
        position: EdgePosition,
        segmentIndex: Int,
        direction: SwipeDirection,
        isLongPress: Boolean,
        settings: GestureSettingsState
    ) {
        val gesture = resolveGesture(position, segmentIndex, direction, isLongPress, settings)
        if (gesture.action != GestureAction.NONE) {
            callback.onGestureAction(gesture.action, gesture.launchAppTarget, gesture.useFreeform, gesture.remindMinutes, gesture.shortcutTarget)
        }
    }

    private fun resolveAction(
        position: EdgePosition,
        segmentIndex: Int,
        direction: SwipeDirection,
        isLongPress: Boolean,
        settings: GestureSettingsState
    ): GestureAction {
        return when (position) {
            EdgePosition.LEFT -> resolveLeftEdgeAction(segmentIndex, direction, isLongPress, settings)
            EdgePosition.RIGHT -> resolveRightEdgeAction(segmentIndex, direction, isLongPress, settings)
            EdgePosition.BOTTOM -> resolveBottomEdgeAction(segmentIndex, direction, isLongPress, settings)
        }
    }

    // 解析手势对应的动作及其启动应用目标
    private fun resolveGesture(
        position: EdgePosition,
        segmentIndex: Int,
        direction: SwipeDirection,
        isLongPress: Boolean,
        settings: GestureSettingsState
    ): ResolvedGesture {
        // 【EG-FEATURE】分段手势开关默认关闭，关闭时该段所有滑动/长按滑动不生效
        if (!settings.isSegmentEnabled(position, segmentIndex)) {
            return ResolvedGesture(GestureAction.NONE, null, false, null)
        }
        val action = resolveAction(position, segmentIndex, direction, isLongPress, settings)
        val target = if (action == GestureAction.LAUNCH_APP) {
            slotOf(position, direction, isLongPress)?.let { slot ->
                settings.launchAppTargets[GestureSettingsKeys.keyFor(position, segmentIndex, slot).name]
            }
        } else {
            null
        }
        val useFreeform = if (action == GestureAction.LAUNCH_APP) {
            slotOf(position, direction, isLongPress)?.let { slot ->
                settings.launchAppFreeform[GestureSettingsKeys.keyFor(position, segmentIndex, slot).name] == true
            } ?: false
        } else {
            false
        }
        val remindMinutes = if (action == GestureAction.REMIND) {
            slotOf(position, direction, isLongPress)?.let { slot ->
                settings.remindMinutes[GestureSettingsKeys.keyFor(position, segmentIndex, slot).name]
            }
        } else {
            null
        }
        val shortcutTarget = if (action == GestureAction.SHORTCUT) {
            slotOf(position, direction, isLongPress)?.let { slot ->
                settings.shortcutTargets[GestureSettingsKeys.keyFor(position, segmentIndex, slot).name]
            } ?: settings.legacyShortcutTarget
        } else {
            null
        }
        return ResolvedGesture(action, target, useFreeform, remindMinutes, shortcutTarget)
    }

    // 解析点击类手势对应的动作及其启动应用目标
    private fun resolveTapGesture(
        position: EdgePosition,
        segmentIndex: Int,
        tapType: TapType,
        settings: GestureSettingsState
    ): ResolvedGesture {
        val config = tapConfig(position, segmentIndex, settings)
        val action = when (tapType) {
            TapType.SINGLE -> config.tap
            TapType.DOUBLE -> config.doubleTap
            TapType.LONG_PRESS -> config.longPress
        }
        return resolveSlotGesture(position, segmentIndex, slotOfTap(tapType), action, settings)
    }

    // 【EG-FEATURE 5.2.2-12】按槽位统一解析动作附带目标（应用包名 / 小窗 / 提醒分钟 / 快捷方式 URI）
    private fun resolveSlotGesture(
        position: EdgePosition,
        segmentIndex: Int,
        slot: Int,
        action: GestureAction,
        settings: GestureSettingsState
    ): ResolvedGesture {
        // 【EG-FEATURE】分段手势开关默认关闭，关闭时该段所有手势不生效
        if (!settings.isSegmentEnabled(position, segmentIndex)) {
            return ResolvedGesture(GestureAction.NONE, null, false, null)
        }
        val keyName = GestureSettingsKeys.keyFor(position, segmentIndex, slot).name
        val target = if (action == GestureAction.LAUNCH_APP) settings.launchAppTargets[keyName] else null
        val useFreeform = if (action == GestureAction.LAUNCH_APP) {
            settings.launchAppFreeform[keyName] == true
        } else {
            false
        }
        val remindMinutes = if (action == GestureAction.REMIND) settings.remindMinutes[keyName] else null
        val shortcutTarget = if (action == GestureAction.SHORTCUT) {
            settings.shortcutTargets[keyName] ?: settings.legacyShortcutTarget
        } else {
            null
        }
        return ResolvedGesture(action, target, useFreeform, remindMinutes, shortcutTarget)
    }

    // 【EG-FEATURE 5.2.2-12】往复滑动命中后的派发
    private fun dispatchReversal(
        position: EdgePosition,
        segmentIndex: Int,
        result: ReversalSwipeTracker.Result,
        settings: GestureSettingsState
    ) {
        val config = tapConfig(position, segmentIndex, settings)
        val action = if (result == ReversalSwipeTracker.Result.FORWARD) {
            config.reversalFirst
        } else {
            config.reversalSecond
        }
        val gesture = resolveSlotGesture(
            position, segmentIndex, slotOfReversal(result), action, settings
        )
        if (gesture.action != GestureAction.NONE) {
            callback.onGestureAction(
                gesture.action, gesture.launchAppTarget, gesture.useFreeform,
                gesture.remindMinutes, gesture.shortcutTarget
            )
        }
    }

    // 【EG-FEATURE 5.2.2-12】该段是否启用往复裁决：两个新槽位任一已配置动作
    private fun reversalArmed(
        position: EdgePosition,
        segmentIndex: Int,
        settings: GestureSettingsState
    ): Boolean {
        if (!settings.isSegmentEnabled(position, segmentIndex)) return false
        val config = tapConfig(position, segmentIndex, settings)
        return config.reversalFirst != GestureAction.NONE ||
            config.reversalSecond != GestureAction.NONE
    }

    // 取指定边缘分段的点击类手势配置
    private fun tapConfig(
        position: EdgePosition,
        segmentIndex: Int,
        settings: GestureSettingsState
    ): EdgeTapGestureConfig = when (position) {
        EdgePosition.LEFT -> leftEdgeConfig(segmentIndex, settings)
        EdgePosition.RIGHT -> rightEdgeConfig(segmentIndex, settings)
        EdgePosition.BOTTOM -> bottomEdgeConfig(segmentIndex, settings)
    }

    // 方向与长按标识映射到配置页的槽位序号（0/1 主方向、2/3 次方向、4/5 第三方向），方向不属于该边缘时返回 null
    private fun slotOf(position: EdgePosition, direction: SwipeDirection, isLongPress: Boolean): Int? {
        val base = when (position) {
            EdgePosition.LEFT -> when (direction) {
                SwipeDirection.RIGHT -> 0
                SwipeDirection.UP -> 2
                SwipeDirection.DOWN -> 4
                else -> null
            }
            EdgePosition.RIGHT -> when (direction) {
                SwipeDirection.LEFT -> 0
                SwipeDirection.UP -> 2
                SwipeDirection.DOWN -> 4
                else -> null
            }
            EdgePosition.BOTTOM -> when (direction) {
                SwipeDirection.UP -> 0
                SwipeDirection.LEFT -> 2
                SwipeDirection.RIGHT -> 4
                else -> null
            }
        }
        return base?.let { it + if (isLongPress) 1 else 0 }
    }

    // 点击类手势映射到配置页的槽位序号（单击 8、双击 9、长按 10）
    private fun slotOfTap(tapType: TapType): Int = when (tapType) {
        TapType.SINGLE -> 8
        TapType.DOUBLE -> 9
        TapType.LONG_PRESS -> 10
    }

    // 【EG-FEATURE 5.2.2-12】往复滑动槽位：6 = FORWARD，7 = BACKWARD
    private fun slotOfReversal(result: ReversalSwipeTracker.Result): Int =
        if (result == ReversalSwipeTracker.Result.FORWARD) 6 else 7

    private fun leftEdgeConfig(segmentIndex: Int, settings: GestureSettingsState): LeftEdgeConfig =
        when (segmentIndex) {
            1 -> settings.leftEdgeSegment2
            2 -> settings.leftEdgeSegment3
            else -> settings.leftEdge
        }

    private fun rightEdgeConfig(segmentIndex: Int, settings: GestureSettingsState): RightEdgeConfig =
        when (segmentIndex) {
            1 -> settings.rightEdgeSegment2
            2 -> settings.rightEdgeSegment3
            else -> settings.rightEdge
        }

    private fun bottomEdgeConfig(segmentIndex: Int, settings: GestureSettingsState): BottomEdgeConfig =
        when (segmentIndex) {
            1 -> settings.bottomEdgeSegment2
            2 -> settings.bottomEdgeSegment3
            else -> settings.bottomEdge
        }

    private fun resolveLeftEdgeAction(
        segmentIndex: Int,
        direction: SwipeDirection,
        isLongPress: Boolean,
        settings: GestureSettingsState
    ): GestureAction {
        val config = leftEdgeConfig(segmentIndex, settings)
        return when (direction) {
            SwipeDirection.RIGHT -> if (isLongPress) config.swipeRightLong else config.swipeRight
            SwipeDirection.UP -> if (isLongPress) config.swipeUpLong else config.swipeUp
            SwipeDirection.DOWN -> if (isLongPress) config.swipeDownLong else config.swipeDown
            else -> GestureAction.NONE
        }
    }

    private fun resolveRightEdgeAction(
        segmentIndex: Int,
        direction: SwipeDirection,
        isLongPress: Boolean,
        settings: GestureSettingsState
    ): GestureAction {
        val config = rightEdgeConfig(segmentIndex, settings)
        return when (direction) {
            SwipeDirection.LEFT -> if (isLongPress) config.swipeLeftLong else config.swipeLeft
            SwipeDirection.UP -> if (isLongPress) config.swipeUpLong else config.swipeUp
            SwipeDirection.DOWN -> if (isLongPress) config.swipeDownLong else config.swipeDown
            else -> GestureAction.NONE
        }
    }

    private fun resolveBottomEdgeAction(
        segmentIndex: Int,
        direction: SwipeDirection,
        isLongPress: Boolean,
        settings: GestureSettingsState
    ): GestureAction {
        val config = bottomEdgeConfig(segmentIndex, settings)
        return when (direction) {
            SwipeDirection.UP -> if (isLongPress) config.swipeUpLong else config.swipeUp
            SwipeDirection.LEFT -> if (isLongPress) config.swipeLeftLong else config.swipeLeft
            SwipeDirection.RIGHT -> if (isLongPress) config.swipeRightLong else config.swipeRight
            else -> GestureAction.NONE
        }
    }

}
