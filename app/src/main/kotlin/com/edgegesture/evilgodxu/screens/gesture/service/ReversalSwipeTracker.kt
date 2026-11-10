package com.edgegesture.evilgodxu.screens.gesture.service

import kotlin.math.abs

/**
 * 【EG-FEATURE 5.2.2-12】单次触摸内的「往复滑动」轨迹识别。
 *
 * 只读取 MotionEvent 的 rawX / rawY 与 eventTime：
 * 不读取控件树、不截屏、不注入手势、不申请权限、不改变无障碍能力位。
 *
 * 左 / 右边缘使用纵向轴：上→下 = FORWARD，下→上 = BACKWARD；
 * 底部边缘使用横向轴：左→右 = FORWARD，右→左 = BACKWARD。
 *
 * 判定参数固定（第一段与上游 swipeThreshold = 80px 对齐），不提供 UI 滑块：
 * 第一段 ≥ 80px、折返 ≥ 60px、总时长 ≤ 1000ms、副轴漂移 ≤ 0.6 × 主行程。
 */
internal class ReversalSwipeTracker(private val axis: Axis) {

    enum class Axis { VERTICAL, HORIZONTAL }

    /** FORWARD = 纵向「上→下」或横向「左→右」；BACKWARD = 反向。 */
    enum class Result { NONE, FORWARD, BACKWARD }

    companion object {
        const val FIRST_LEG_MIN_PX = 80f
        const val RETURN_LEG_MIN_PX = 60f
        const val MAX_DURATION_MS = 1000L
        const val CROSS_AXIS_RATIO = 0.6f
        /** 手指明显移动即撤销 200ms 长按定时器，避免长按动作抢在折返之前触发。 */
        const val MEANINGFUL_MOVE_PX = 24f
        private const val THIRD_TURN_MIN_PX = 60f
    }

    private var startX = 0f
    private var startY = 0f
    private var startTime = 0L
    private var lastMain = 0f
    private var extreme = 0f
    private var turnaround = 0f
    private var maxCross = 0f
    private var phase = 0
    private var invalid = false
    private var result = Result.NONE

    fun onDown(x: Float, y: Float, time: Long) {
        startX = x
        startY = y
        startTime = time
        lastMain = 0f
        extreme = 0f
        turnaround = 0f
        maxCross = 0f
        phase = 0
        invalid = false
        result = Result.NONE
    }

    /** 喂入一次 MOVE；返回主轴位移绝对值，供调用方决定是否提前撤销长按定时器。 */
    fun onMove(x: Float, y: Float, time: Long): Float {
        if (invalid) return 0f
        val main = if (axis == Axis.VERTICAL) y - startY else x - startX
        val cross = if (axis == Axis.VERTICAL) x - startX else y - startY
        lastMain = main
        if (time - startTime > MAX_DURATION_MS) {
            invalid = true
            return 0f
        }
        if (abs(cross) > maxCross) maxCross = abs(cross)

        when (phase) {
            0 -> if (abs(main) >= FIRST_LEG_MIN_PX) {
                phase = 1
                extreme = main
            }
            1 -> {
                // 沿第一方向继续推进时刷新最远点
                if (extreme > 0f && main > extreme) extreme = main
                if (extreme < 0f && main < extreme) extreme = main
                if (abs(main - extreme) >= RETURN_LEG_MIN_PX) {
                    phase = 2
                    turnaround = main
                    result = if (extreme < 0f) Result.FORWARD else Result.BACKWARD
                }
            }
            else -> {
                // 折返后又朝第一方向走远：属于多次往复，判为无效，避免误触发
                val firstDirection = if (extreme < 0f) -1f else 1f
                if ((main - turnaround) * firstDirection >= THIRD_TURN_MIN_PX) invalid = true
            }
        }
        return abs(main)
    }

    /** 松手裁决：只有「折返成立 + 时长合格 + 副轴漂移合格」才返回非 NONE。 */
    fun onUp(x: Float, y: Float, time: Long): Result {
        if (invalid) return Result.NONE
        onMove(x, y, time)
        if (invalid || phase != 2) return Result.NONE
        if (time - startTime > MAX_DURATION_MS) return Result.NONE
        val travel = maxOf(abs(extreme), FIRST_LEG_MIN_PX)
        if (maxCross > travel * CROSS_AXIS_RATIO) return Result.NONE
        return result
    }
}
