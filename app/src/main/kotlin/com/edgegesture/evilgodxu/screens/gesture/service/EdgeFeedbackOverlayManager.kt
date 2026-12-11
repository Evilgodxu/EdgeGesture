package com.edgegesture.evilgodxu.screens.gesture.service

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toDrawable
import androidx.core.graphics.withSave
import com.edgegesture.evilgodxu.data.gesture.EdgeAppearance
import com.edgegesture.evilgodxu.data.gesture.EdgePosition
import com.edgegesture.evilgodxu.data.gesture.GestureSettingsState
import com.edgegesture.evilgodxu.log.CrashLogManager

// 触发反馈与底部小白条的普通悬浮窗：TYPE_APPLICATION_OVERLAY，不占用无障碍悬浮层级。
// 反馈带只在按下时显示，静止态的触发区仍由 AccessibilityEdgeViewManager 负责，两者互不影响。
// 分段启用后反馈带按段独立建窗，每段使用自己的颜色
class EdgeFeedbackOverlayManager(private val context: Context) {

    private data class FeedbackKey(val position: EdgePosition, val segmentIndex: Int)

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private val feedbackViews = mutableMapOf<FeedbackKey, View>()
    private val feedbackParams = mutableMapOf<FeedbackKey, WindowManager.LayoutParams>()
    // 延迟淡出与收敛隐藏分开两条定时线：淡出只管视觉，隐藏由定时器保证，动画被打断也不会残留
    private val fadeRunnables = mutableMapOf<FeedbackKey, Runnable>()
    private val concealRunnables = mutableMapOf<FeedbackKey, Runnable>()
    // 位图按尺寸与颜色缓存，设置不变时不重复生成
    private val renderKeys = mutableMapOf<FeedbackKey, String>()

    private var barContainer: FrameLayout? = null
    private var barView: LinearLayout? = null
    private var barParams: WindowManager.LayoutParams? = null
    // 段数或配色变化时才重建小白条的分段视图
    private var barRenderKey = ""

    // 优先普通悬浮窗；没有悬浮窗权限时退回无障碍悬浮层，避免开关打开却毫无反应
    private var windowType = 0

    private var screenWidth = 0
    private var screenHeight = 0
    private var density = 1f
    private var lastSettings: GestureSettingsState? = null

    fun sync(settings: GestureSettingsState) {
        updateDimensions()
        lastSettings = settings

        val type = if (Settings.canDrawOverlays(context)) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
        }
        // 授权状态变化时窗口类型无法就地修改，先拆掉再按新类型重建
        if (windowType != 0 && windowType != type) removeAllWindows()
        windowType = type

        if (settings.edgeAppearance.feedbackEnabled) {
            // 反馈窗口与可点击触发区按同一份分段布局建立，段数减少后多余的窗口一并移除
            val desired = buildSet {
                EdgePosition.entries.forEach { position ->
                    repeat(settings.segmentCountAt(position).coerceAtLeast(0)) { index ->
                        ensureFeedbackWindow(position, index, settings)
                        add(FeedbackKey(position, index))
                    }
                }
            }
            (feedbackViews.keys - desired).forEach(::removeFeedbackWindow)
        } else {
            removeFeedbackWindows()
        }
        updateBar(settings)
    }

    // 按下时淡入，松手后保持一拍再淡出。动画由 ViewPropertyAnimator 驱动，
    // 跟随设备刷新率，高刷屏不需要额外适配
    fun onPressed(position: EdgePosition, segmentIndex: Int, pressed: Boolean) {
        if (position == EdgePosition.BOTTOM) {
            // 提示条的跟随与回弹独立于触发反馈开关
            if (pressed) barView?.animate()?.cancel() else reboundBar()
        }

        val settings = lastSettings ?: return
        if (!settings.edgeAppearance.feedbackEnabled) return
        val key = FeedbackKey(position, segmentIndex)
        val view = feedbackViews[key] ?: return

        // 换段按下时立刻收掉同一边上先前的残留反馈，避免两段同时发光
        if (pressed) {
            feedbackViews.forEach { (other, otherView) ->
                if (other.position == position && other != key) hideImmediately(other, otherView)
            }
        }

        cancelPending(key)
        view.animate().cancel()
        if (pressed) {
            // 新一轮按下可能发生在上一次动作的兜底清扫之前，先撤销清扫
            mainHandler.removeCallbacks(orphanSweep)
            view.alpha = 0f
            view.visibility = View.VISIBLE
            view.animate()
                .alpha(1f)
                .setDuration(FADE_IN_MS)
                .setInterpolator(DecelerateInterpolator())
                .start()
            return
        }

        val fade = Runnable {
            fadeRunnables.remove(key)
            view.animate().cancel()
            view.animate()
                .alpha(0f)
                .setDuration(FADE_OUT_MS)
                .setInterpolator(DecelerateInterpolator())
                .start()
            val conceal = Runnable {
                concealRunnables.remove(key)
                view.animate().cancel()
                view.alpha = 1f
                view.visibility = View.INVISIBLE
            }
            concealRunnables[key] = conceal
            mainHandler.postDelayed(conceal, FADE_OUT_MS)
        }
        fadeRunnables[key] = fade
        mainHandler.postDelayed(fade, HOLD_MS)
    }

    // 底部滑动时小白条二维跟手：手指往哪滑就往哪偏一点，松手回弹原位
    fun onEdgeDrag(position: EdgePosition, deltaX: Float, deltaY: Float) {
        if (position != EdgePosition.BOTTOM) return
        val view = barView ?: return
        if (barContainer?.windowToken == null) return
        view.animate().cancel()
        val maxX = BAR_FOLLOW_MAX_X_DP * density
        val maxY = BAR_FOLLOW_MAX_Y_DP * density
        view.translationX = (deltaX * BAR_FOLLOW_DAMPING).coerceIn(-maxX, maxX)
        view.translationY = (deltaY * BAR_FOLLOW_DAMPING).coerceIn(-maxY, maxY)
    }

    private fun reboundBar() {
        val view = barView ?: return
        if (barContainer?.windowToken == null) return
        view.animate()
            .translationX(0f)
            .translationY(0f)
            .setDuration(BAR_REBOUND_MS)
            .setInterpolator(OvershootInterpolator(BAR_REBOUND_TENSION))
            .start()
    }

    // 动作执行后延迟兜底：界面可能被切走导致收不到 UP/CANCEL。
    // 必须晚于正常淡出结束，否则会把还没播完的动画直接掐掉
    fun scheduleDismiss() {
        mainHandler.removeCallbacks(orphanSweep)
        mainHandler.postDelayed(orphanSweep, ORPHAN_SWEEP_MS)
    }

    // 只复位没有待播动画的视图，正常流程早就隐藏，这里是卡住的那些
    private val orphanSweep = Runnable {
        feedbackViews.forEach { (key, view) ->
            if (fadeRunnables.containsKey(key) || concealRunnables.containsKey(key)) {
                return@forEach
            }
            view.animate().cancel()
            view.alpha = 1f
            view.visibility = View.INVISIBLE
        }
    }

    private fun hideImmediately(key: FeedbackKey, view: View) {
        cancelPending(key)
        view.animate().cancel()
        view.alpha = 1f
        view.visibility = View.INVISIBLE
    }

    private fun cancelPending(key: FeedbackKey) {
        fadeRunnables.remove(key)?.let(mainHandler::removeCallbacks)
        concealRunnables.remove(key)?.let(mainHandler::removeCallbacks)
    }

    fun release() {
        removeAllWindows()
        lastSettings = null
    }

    private fun updateDimensions() {
        val bounds = windowManager.currentWindowMetrics.bounds
        screenWidth = bounds.width()
        screenHeight = bounds.height()
        density = context.resources.displayMetrics.density
    }

    private fun ensureFeedbackWindow(
        position: EdgePosition,
        segmentIndex: Int,
        settings: GestureSettingsState,
    ) {
        val appearance = settings.edgeAppearance
        val segment = edgeSegmentBounds(position, screenWidth, screenHeight, density, settings)
            .getOrNull(segmentIndex) ?: return
        val thicknessPx = (appearance.feedbackWidth * density).toInt().coerceAtLeast(1)
        val widthPx: Int
        val heightPx: Int
        val gravity: Int
        val x: Int
        val y: Int

        when (position) {
            EdgePosition.LEFT -> {
                widthPx = thicknessPx
                heightPx = segment.length.coerceAtLeast(1)
                x = 0
                y = segment.start
                gravity = Gravity.START or Gravity.TOP
            }

            EdgePosition.RIGHT -> {
                widthPx = thicknessPx
                heightPx = segment.length.coerceAtLeast(1)
                x = 0
                y = segment.start
                gravity = Gravity.END or Gravity.TOP
            }

            EdgePosition.BOTTOM -> {
                widthPx = segment.length.coerceAtLeast(1)
                heightPx = thicknessPx
                x = segment.start
                y = 0
                gravity = Gravity.BOTTOM or Gravity.START
            }
        }

        val key = FeedbackKey(position, segmentIndex)
        val view = feedbackViews[key] ?: View(context).apply {
            visibility = View.INVISIBLE
        }
        val params = feedbackParams[key] ?: overlayParams(widthPx, heightPx, gravity, x, y).also {
            feedbackViews[key] = view
            feedbackParams[key] = it
            safeAdd(view, it)
        }

        params.width = widthPx
        params.height = heightPx
        params.gravity = gravity
        params.x = x
        params.y = y

        val argb = appearance.feedbackArgbAt(segmentIndex)
        val renderKey = "$widthPx:$heightPx:$argb"
        if (renderKeys[key] != renderKey) {
            view.background = featheredBand(position, widthPx, heightPx, argb)
            renderKeys[key] = renderKey
        }
        if (view.windowToken != null) safeUpdate(view, params)
    }

    private fun updateBar(settings: GestureSettingsState) {
        val appearance = settings.edgeAppearance
        if (!appearance.barVisible) {
            removeBar()
            return
        }
        val widthPx = (appearance.barWidth * density).toInt().coerceAtLeast(1)
        val heightPx = (appearance.barHeight * density).toInt().coerceAtLeast(1)
        // 窗口四周留出与跟随限幅等宽的透明余量，条在容器内移动才不会被窗口边界裁掉
        val padX = (BAR_FOLLOW_MAX_X_DP * density).toInt()
        val padY = (BAR_FOLLOW_MAX_Y_DP * density).toInt()
        val windowWidth = widthPx + padX * 2
        val windowHeight = heightPx + padY * 2

        val container = barContainer ?: FrameLayout(context).also { barContainer = it }
        val bar = barView ?: LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            container.addView(this, FrameLayout.LayoutParams(widthPx, heightPx, Gravity.CENTER))
            barView = this
        }

        (bar.layoutParams as? FrameLayout.LayoutParams)?.let { lp ->
            lp.width = widthPx
            lp.height = heightPx
            lp.gravity = Gravity.CENTER
            bar.layoutParams = lp
        }

        // 小白条跟随底边段数切分，段数、颜色与缝隙不变时不重建子视图
        val segmentCount = settings.bottomSegmentCount.coerceAtLeast(1)
        val renderKey = "$segmentCount:${appearance.segmentGap}:$heightPx:" +
            "${appearance.barArgb}:${appearance.barHeight}"
        if (barRenderKey != renderKey) {
            rebuildBarSegments(bar, segmentCount, appearance)
            barRenderKey = renderKey
        }

        val params = barParams ?: overlayParams(
            windowWidth,
            windowHeight,
            Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL,
            0,
            barOffsetPx(appearance) - padY,
        ).also {
            barParams = it
            safeAdd(container, it)
        }

        params.width = windowWidth
        params.height = windowHeight
        params.y = barOffsetPx(appearance) - padY
        bar.animate().cancel()
        bar.translationX = 0f
        bar.translationY = 0f
        if (container.windowToken != null) safeUpdate(container, params)
    }

    // 底边分段后小白条按同样段数切开，段间缝隙与触发区、反馈带一致
    private fun rebuildBarSegments(
        bar: LinearLayout,
        segmentCount: Int,
        appearance: EdgeAppearance,
    ) {
        bar.removeAllViews()
        val gapPx = if (segmentCount > 1) {
            (appearance.segmentGap * density).toInt()
        } else {
            0
        }
        repeat(segmentCount) { index ->
            val segment = View(context).apply { background = barSegmentDrawable(appearance) }
            val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
            if (index > 0) lp.marginStart = gapPx
            bar.addView(segment, lp)
        }
    }

    // Gravity.BOTTOM 下 y 表示距底部的距离，正值向上；写负值会把窗口推到底部之外
    private fun barOffsetPx(appearance: EdgeAppearance): Int =
        (appearance.barBottomMargin * density).toInt()

    // 反馈带：以边缘中点为圆心的椭圆径向渐变。
    // 用椭圆等值线而不是两轴独立线性衰减，亮度从边缘中点按弧形扩散，
    // 四个角落自然归零，不会出现直线边界造成的长方形感。
    // 分段时每段独占一个窗口，椭圆在段的两端归零，段间自然断开
    private fun featheredBand(
        position: EdgePosition,
        widthPx: Int,
        heightPx: Int,
        color: Int,
    ): Drawable {
        val w = (widthPx / BAND_DOWNSCALE).coerceAtLeast(1)
        val h = (heightPx / BAND_DOWNSCALE).coerceAtLeast(1)
        val bitmap = createBitmap(w, h)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val fadeColor = color and 0x00FFFFFF

        // 把单位圆按方向压缩成椭圆：横向为向内延伸的宽度，纵向为沿边缘的半长
        canvas.withSave {
            val centerX: Float
            val centerY: Float
            when (position) {
                EdgePosition.LEFT -> {
                    scale(w.toFloat(), h / 2f)
                    centerX = 0f
                    centerY = 1f
                }

                EdgePosition.RIGHT -> {
                    scale(w.toFloat(), h / 2f)
                    centerX = 1f
                    centerY = 1f
                }

                EdgePosition.BOTTOM -> {
                    scale(w / 2f, h.toFloat())
                    centerX = 1f
                    centerY = 1f
                }
            }
            paint.shader = RadialGradient(
                centerX,
                centerY,
                1f,
                // 中心保留一段实色，避免半透明色只有几何中心才够亮
                intArrayOf(color, color, fadeColor),
                floatArrayOf(0f, BAND_PLATEAU, 1f),
                Shader.TileMode.CLAMP,
            )
            drawCircle(centerX, centerY, 1f, paint)
        }

        return bitmap.toDrawable(context.resources)
    }

    private fun barSegmentDrawable(appearance: EdgeAppearance): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = appearance.barHeight * density / 2f
            setColor(appearance.barArgb)
            // 半透明白在浅色界面上会和背景融成一片，加一圈低对比描边保住轮廓
            setStroke(1, BAR_STROKE_COLOR)
        }

    private fun overlayParams(
        width: Int,
        height: Int,
        gravity: Int,
        x: Int,
        y: Int,
    ): WindowManager.LayoutParams = WindowManager.LayoutParams(
        width,
        height,
        windowType,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
        PixelFormat.TRANSLUCENT,
    ).apply {
        this.gravity = gravity
        this.x = x
        this.y = y
    }

    private fun removeFeedbackWindow(key: FeedbackKey) {
        cancelPending(key)
        feedbackViews.remove(key)?.let(::safeRemove)
        feedbackParams.remove(key)
        renderKeys.remove(key)
    }

    private fun removeFeedbackWindows() {
        feedbackViews.keys.toList().forEach(::removeFeedbackWindow)
        // 兜底：清掉没有对应窗口却仍在排队的定时线
        fadeRunnables.values.forEach(mainHandler::removeCallbacks)
        fadeRunnables.clear()
        concealRunnables.values.forEach(mainHandler::removeCallbacks)
        concealRunnables.clear()
    }

    private fun removeBar() {
        barContainer?.let { safeRemove(it) }
        barContainer = null
        barView = null
        barParams = null
        barRenderKey = ""
    }

    private fun removeAllWindows() {
        removeFeedbackWindows()
        removeBar()
    }

    private fun safeAdd(view: View, params: WindowManager.LayoutParams) {
        try {
            windowManager.addView(view, params)
        } catch (e: WindowManager.BadTokenException) {
            CrashLogManager.logException("EdgeFeedbackOverlayManager", "添加悬浮反馈窗失败（缺少悬浮窗权限）", e)
        } catch (e: SecurityException) {
            CrashLogManager.logException("EdgeFeedbackOverlayManager", "添加悬浮反馈窗缺少权限", e)
        } catch (e: IllegalStateException) {
            CrashLogManager.logException("EdgeFeedbackOverlayManager", "添加悬浮反馈窗失败", e)
        }
    }

    private fun safeUpdate(view: View, params: WindowManager.LayoutParams) {
        try {
            windowManager.updateViewLayout(view, params)
        } catch (e: Exception) {
            CrashLogManager.logException("EdgeFeedbackOverlayManager", "更新悬浮反馈窗失败", e)
        }
    }

    private fun safeRemove(view: View) {
        try {
            if (view.windowToken != null) windowManager.removeView(view)
        } catch (e: Exception) {
            CrashLogManager.logException("EdgeFeedbackOverlayManager", "移除悬浮反馈窗失败", e)
        }
    }

    private companion object {
        // 提示条二维跟随的阻尼与限幅，以及松手回弹
        const val BAR_FOLLOW_DAMPING = 0.28f
        const val BAR_FOLLOW_MAX_X_DP = 24f
        const val BAR_FOLLOW_MAX_Y_DP = 14f
        const val BAR_REBOUND_MS = 380L
        const val BAR_REBOUND_TENSION = 1.4f
        // 触发反馈的整段时长控制在 600ms 上下：淡入不突兀，淡出看得清
        const val HOLD_MS = 150L
        const val FADE_IN_MS = 180L
        const val FADE_OUT_MS = 320L
        // 兜底清扫要晚于淡出结束，避免掐掉正常动画
        const val ORPHAN_SWEEP_MS = 1200L
        // 渐变位图按半分辨率生成再拉伸，省内存且视觉无损
        const val BAND_DOWNSCALE = 2
        // 椭圆径向渐变中心保持实色的比例，决定弧心亮区的范围
        const val BAND_PLATEAU = 0.55f
        const val BAR_STROKE_COLOR = 0x59000000
    }
}
