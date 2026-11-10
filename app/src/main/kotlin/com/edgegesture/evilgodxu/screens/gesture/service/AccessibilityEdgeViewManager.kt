package com.edgegesture.evilgodxu.screens.gesture.service

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.core.graphics.toColorInt
import com.edgegesture.evilgodxu.data.gesture.GestureSettingsState
import com.edgegesture.evilgodxu.data.gesture.EdgePosition
import com.edgegesture.evilgodxu.data.gesture.isSegmentEnabled
import com.edgegesture.evilgodxu.log.CrashLogManager

class AccessibilityEdgeViewManager(
    private val context: Context,
    private val gestureDetector: AccessibilityGestureDetector,
    private val onAttachFailed: ((WindowManager.BadTokenException) -> Unit)? = null
) {
    companion object {
        // 开启段沿用上游半透明红；【EG-FEATURE】关闭段改为半透明灰，
        // 调试预览时一眼可辨该段触摸已停用。两者都受「隐藏可视触发区」总开关约束。
        private val ACTIVE_OVERLAY_COLOR = "#40FF0000".toColorInt()
        private val DISABLED_OVERLAY_COLOR = "#40888888".toColorInt()
    }

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    private var leftEdgeViews: MutableList<View> = mutableListOf()
    private var rightEdgeViews: MutableList<View> = mutableListOf()
    private var bottomEdgeViews: MutableList<View> = mutableListOf()

    private var leftParamsList: MutableList<WindowManager.LayoutParams> = mutableListOf()
    private var rightParamsList: MutableList<WindowManager.LayoutParams> = mutableListOf()
    private var bottomParamsList: MutableList<WindowManager.LayoutParams> = mutableListOf()

    // 最近一次创建/刷新视图所用的设置。键盘收起恢复触摸时按各段开关复原，
    // 避免把本来关闭的分段重新变成可触摸。
    private var lastSettings: GestureSettingsState? = null

    private var screenWidth: Int = 0
    private var screenHeight: Int = 0
    private var density: Float = 1f

    fun updateScreenDimensions() {
        val metrics = windowManager.currentWindowMetrics
        val bounds = metrics.bounds
        screenWidth = bounds.width()
        screenHeight = bounds.height()
        density = context.resources.displayMetrics.density
    }

    fun createEdgeViews(settings: GestureSettingsState, settingsProvider: () -> GestureSettingsState) {
        lastSettings = settings
        updateScreenDimensions()

        // 先移除旧视图避免重复添加
        removeEdgeViews()

        // 创建左侧边缘触摸区域视图（根据段数动态创建）
        val leftWidthPx = (settings.leftEdgeWidth * density).toInt()
        val leftTotalHeightPx = (screenHeight * settings.leftEdgeHeightPercent / 100)
        val leftBaseY = ((screenHeight - leftTotalHeightPx) * settings.leftEdgePositionPercent / 100)
        val leftGapPx = if (settings.leftSegmentCount > 1) (1 * density).toInt() else 0
        val leftSegmentHeight = if (settings.leftSegmentCount > 1) {
            (leftTotalHeightPx - leftGapPx * (settings.leftSegmentCount - 1)) / settings.leftSegmentCount
        } else {
            leftTotalHeightPx
        }

        for (i in 0 until settings.leftSegmentCount) {
            val y = leftBaseY + i * leftSegmentHeight + i * leftGapPx
            val height = if (i == settings.leftSegmentCount - 1) {
                leftTotalHeightPx - i * leftSegmentHeight - i * leftGapPx
            } else {
                leftSegmentHeight
            }
            val params = createLayoutParams(
                width = leftWidthPx,
                height = height,
                gravity = Gravity.START or Gravity.TOP,
                x = 0,
                y = y,
                touchEnabled = settings.isSegmentEnabled(EdgePosition.LEFT, i)
            )
            leftParamsList.add(params)
            leftEdgeViews.add(createEdgeView(EdgePosition.LEFT, i, settings, settingsProvider))
        }

        // 创建右侧边缘触摸区域视图（根据段数动态创建）
        val rightWidthPx = (settings.rightEdgeWidth * density).toInt()
        val rightTotalHeightPx = (screenHeight * settings.rightEdgeHeightPercent / 100)
        val rightBaseY = ((screenHeight - rightTotalHeightPx) * settings.rightEdgePositionPercent / 100)
        val rightGapPx = if (settings.rightSegmentCount > 1) (1 * density).toInt() else 0
        val rightSegmentHeight = if (settings.rightSegmentCount > 1) {
            (rightTotalHeightPx - rightGapPx * (settings.rightSegmentCount - 1)) / settings.rightSegmentCount
        } else {
            rightTotalHeightPx
        }

        for (i in 0 until settings.rightSegmentCount) {
            val y = rightBaseY + i * rightSegmentHeight + i * rightGapPx
            val height = if (i == settings.rightSegmentCount - 1) {
                rightTotalHeightPx - i * rightSegmentHeight - i * rightGapPx
            } else {
                rightSegmentHeight
            }
            val params = createLayoutParams(
                width = rightWidthPx,
                height = height,
                gravity = Gravity.END or Gravity.TOP,
                x = 0,
                y = y,
                touchEnabled = settings.isSegmentEnabled(EdgePosition.RIGHT, i)
            )
            rightParamsList.add(params)
            rightEdgeViews.add(createEdgeView(EdgePosition.RIGHT, i, settings, settingsProvider))
        }

        // 创建底部边缘触摸区域视图（根据段数动态创建）
        val bottomHeightPx = (settings.bottomEdgeHeight * density).toInt()
        val bottomTotalWidthPx = (screenWidth * settings.bottomEdgeWidthPercent / 100)
        val bottomGapPx = if (settings.bottomSegmentCount > 1) (1 * density).toInt() else 0
        val bottomSegmentWidth = if (settings.bottomSegmentCount > 1) {
            (bottomTotalWidthPx - bottomGapPx * (settings.bottomSegmentCount - 1)) / settings.bottomSegmentCount
        } else {
            bottomTotalWidthPx
        }
        val bottomBaseX = (screenWidth - bottomTotalWidthPx) / 2

        for (i in 0 until settings.bottomSegmentCount) {
            val x = bottomBaseX + i * bottomSegmentWidth + i * bottomGapPx
            val width = if (i == settings.bottomSegmentCount - 1) {
                bottomTotalWidthPx - i * bottomSegmentWidth - i * bottomGapPx
            } else {
                bottomSegmentWidth
            }
            val params = createLayoutParams(
                width = width,
                height = bottomHeightPx,
                gravity = Gravity.BOTTOM or Gravity.START,
                x = x,
                y = 0,
                touchEnabled = settings.isSegmentEnabled(EdgePosition.BOTTOM, i)
            )
            bottomParamsList.add(params)
            bottomEdgeViews.add(createEdgeView(EdgePosition.BOTTOM, i, settings, settingsProvider))
        }
    }

    private fun createLayoutParams(
        width: Int,
        height: Int,
        gravity: Int,
        x: Int,
        y: Int,
        touchEnabled: Boolean
    ): WindowManager.LayoutParams {
        return WindowManager.LayoutParams(
            width,
            height,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSPARENT
        ).apply {
            this.gravity = gravity
            this.x = x
            this.y = y
            // 【EG-FEATURE】分段关闭时该窗口不接收任何触摸，触摸穿透到下层应用/系统
            if (!touchEnabled) {
                this.flags = this.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createEdgeView(
        position: EdgePosition,
        segmentIndex: Int,
        settings: GestureSettingsState,
        settingsProvider: () -> GestureSettingsState
    ): View {
        return View(context).apply {
            setBackgroundColor(overlayColor(settings.hideOverlay, settings.isSegmentEnabled(position, segmentIndex)))
            gestureDetector.setupGestureDetection(this, position, segmentIndex, settingsProvider)
        }
    }

    private fun overlayColor(hideOverlay: Boolean, segmentEnabled: Boolean): Int = when {
        hideOverlay -> android.graphics.Color.TRANSPARENT
        segmentEnabled -> ACTIVE_OVERLAY_COLOR
        else -> DISABLED_OVERLAY_COLOR
    }

    /**
     * 【EG-FEATURE】按分段开关同步该段视图的触摸能力与调试预览颜色。
     * 只改 params.flags 与背景，窗口布局由调用方统一提交，避免重复 updateViewLayout。
     */
    private fun applySegmentState(
        view: View,
        params: WindowManager.LayoutParams?,
        settings: GestureSettingsState,
        position: EdgePosition,
        segmentIndex: Int
    ) {
        val enabled = settings.isSegmentEnabled(position, segmentIndex)
        if (params != null) {
            params.flags = if (enabled) {
                params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
            } else {
                params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            }
        }
        view.setBackgroundColor(overlayColor(settings.hideOverlay, enabled))
    }

    fun showEdgeViews(settings: GestureSettingsState) {
        lastSettings = settings
        val alpha = if (settings.hideOverlay) 0f else 0.6f

        leftEdgeViews.forEachIndexed { index, view ->
            view.alpha = alpha
            val params = leftParamsList.getOrNull(index)
            applySegmentState(view, params, settings, EdgePosition.LEFT, index)
            if (view.windowToken == null) {
                if (params != null) safeAddView(view, params)
            } else if (params != null) {
                safeUpdateViewLayout(view, params, "刷新左侧分段触摸状态")
            }
        }
        rightEdgeViews.forEachIndexed { index, view ->
            view.alpha = alpha
            val params = rightParamsList.getOrNull(index)
            applySegmentState(view, params, settings, EdgePosition.RIGHT, index)
            if (view.windowToken == null) {
                if (params != null) safeAddView(view, params)
            } else if (params != null) {
                safeUpdateViewLayout(view, params, "刷新右侧分段触摸状态")
            }
        }
        bottomEdgeViews.forEachIndexed { index, view ->
            view.alpha = alpha
            val params = bottomParamsList.getOrNull(index)
            applySegmentState(view, params, settings, EdgePosition.BOTTOM, index)
            if (view.windowToken == null) {
                if (params != null) safeAddView(view, params)
            } else if (params != null) {
                safeUpdateViewLayout(view, params, "刷新底部分段触摸状态")
            }
        }
    }

    private fun safeAddView(view: View, params: WindowManager.LayoutParams) {
        try {
            windowManager.addView(view, params)
        } catch (e: WindowManager.BadTokenException) {
            CrashLogManager.logException("AccessibilityEdgeViewManager", "添加边缘触摸视图失败（窗口令牌失效）", e)
            onAttachFailed?.invoke(e)
        } catch (e: IllegalStateException) {
            CrashLogManager.logException("AccessibilityEdgeViewManager", "添加边缘触摸视图失败", e)
        }
    }

    private fun safeUpdateViewLayout(view: View, params: WindowManager.LayoutParams, what: String) {
        try {
            windowManager.updateViewLayout(view, params)
        } catch (e: Exception) {
            CrashLogManager.logException("AccessibilityEdgeViewManager", what + "失败", e)
        }
    }

    fun removeEdgeViews() {
        leftEdgeViews.forEach { view ->
            try {
                if (view.windowToken != null) windowManager.removeView(view)
            } catch (e: Exception) {
                CrashLogManager.logException("AccessibilityEdgeViewManager", "移除左侧边缘视图失败", e)
            }
        }
        rightEdgeViews.forEach { view ->
            try {
                if (view.windowToken != null) windowManager.removeView(view)
            } catch (e: Exception) {
                CrashLogManager.logException("AccessibilityEdgeViewManager", "移除右侧边缘视图失败", e)
            }
        }
        bottomEdgeViews.forEach { view ->
            try {
                if (view.windowToken != null) windowManager.removeView(view)
            } catch (e: Exception) {
                CrashLogManager.logException("AccessibilityEdgeViewManager", "移除底部边缘视图失败", e)
            }
        }
        leftEdgeViews.clear()
        rightEdgeViews.clear()
        bottomEdgeViews.clear()
        leftParamsList.clear()
        rightParamsList.clear()
        bottomParamsList.clear()
    }

    fun updateEdgeViewsLayout(settings: GestureSettingsState) {
        lastSettings = settings
        updateScreenDimensions()

        // 更新左侧边缘视图位置和尺寸
        val leftWidthPx = (settings.leftEdgeWidth * density).toInt()
        val leftTotalHeightPx = (screenHeight * settings.leftEdgeHeightPercent / 100)
        val leftBaseY = ((screenHeight - leftTotalHeightPx) * settings.leftEdgePositionPercent / 100)
        val leftGapPx = if (settings.leftSegmentCount > 1) (1 * density).toInt() else 0
        val leftSegmentHeight = if (settings.leftSegmentCount > 1) {
            (leftTotalHeightPx - leftGapPx * (settings.leftSegmentCount - 1)) / settings.leftSegmentCount
        } else {
            leftTotalHeightPx
        }

        leftEdgeViews.forEachIndexed { index, view ->
            val params = leftParamsList.getOrNull(index) ?: return@forEachIndexed
            val y = leftBaseY + index * leftSegmentHeight + index * leftGapPx
            val height = if (index == settings.leftSegmentCount - 1) {
                leftTotalHeightPx - index * leftSegmentHeight - index * leftGapPx
            } else {
                leftSegmentHeight
            }
            params.width = leftWidthPx
            params.height = height
            params.y = y
            applySegmentState(view, params, settings, EdgePosition.LEFT, index)
            try {
                windowManager.updateViewLayout(view, params)
            } catch (e: Exception) {
                CrashLogManager.logException("AccessibilityEdgeViewManager", "更新左侧边缘视图布局失败", e)
            }
        }

        // 更新右侧边缘视图位置和尺寸
        val rightWidthPx = (settings.rightEdgeWidth * density).toInt()
        val rightTotalHeightPx = (screenHeight * settings.rightEdgeHeightPercent / 100)
        val rightBaseY = ((screenHeight - rightTotalHeightPx) * settings.rightEdgePositionPercent / 100)
        val rightGapPx = if (settings.rightSegmentCount > 1) (1 * density).toInt() else 0
        val rightSegmentHeight = if (settings.rightSegmentCount > 1) {
            (rightTotalHeightPx - rightGapPx * (settings.rightSegmentCount - 1)) / settings.rightSegmentCount
        } else {
            rightTotalHeightPx
        }

        rightEdgeViews.forEachIndexed { index, view ->
            val params = rightParamsList.getOrNull(index) ?: return@forEachIndexed
            val y = rightBaseY + index * rightSegmentHeight + index * rightGapPx
            val height = if (index == settings.rightSegmentCount - 1) {
                rightTotalHeightPx - index * rightSegmentHeight - index * rightGapPx
            } else {
                rightSegmentHeight
            }
            params.width = rightWidthPx
            params.height = height
            params.y = y
            applySegmentState(view, params, settings, EdgePosition.RIGHT, index)
            try {
                windowManager.updateViewLayout(view, params)
            } catch (e: Exception) {
                CrashLogManager.logException("AccessibilityEdgeViewManager", "更新右侧边缘视图布局失败", e)
            }
        }

        // 更新底部边缘视图位置和尺寸
        val bottomHeightPx = (settings.bottomEdgeHeight * density).toInt()
        val bottomTotalWidthPx = (screenWidth * settings.bottomEdgeWidthPercent / 100)
        val bottomGapPx = if (settings.bottomSegmentCount > 1) (1 * density).toInt() else 0
        val bottomSegmentWidth = if (settings.bottomSegmentCount > 1) {
            (bottomTotalWidthPx - bottomGapPx * (settings.bottomSegmentCount - 1)) / settings.bottomSegmentCount
        } else {
            bottomTotalWidthPx
        }
        val bottomBaseX = (screenWidth - bottomTotalWidthPx) / 2

        bottomEdgeViews.forEachIndexed { index, view ->
            val params = bottomParamsList.getOrNull(index) ?: return@forEachIndexed
            val x = bottomBaseX + index * bottomSegmentWidth + index * bottomGapPx
            val width = if (index == settings.bottomSegmentCount - 1) {
                bottomTotalWidthPx - index * bottomSegmentWidth - index * bottomGapPx
            } else {
                bottomSegmentWidth
            }
            params.width = width
            params.height = bottomHeightPx
            params.x = x
            applySegmentState(view, params, settings, EdgePosition.BOTTOM, index)
            try {
                windowManager.updateViewLayout(view, params)
            } catch (e: Exception) {
                CrashLogManager.logException("AccessibilityEdgeViewManager", "更新底部边缘视图布局失败", e)
            }
        }
    }

    fun isViewAttached(): Boolean = leftEdgeViews.isNotEmpty() && leftEdgeViews.firstOrNull()?.windowToken != null

    // 获取第一个已附着的边缘视图，用于查询 WindowInsets 等信息
    fun getFirstAttachedView(): View? {
        return (leftEdgeViews + rightEdgeViews + bottomEdgeViews).firstOrNull { it.isAttachedToWindow }
    }

    // 禁用边缘视图的触摸事件，触摸会穿透到下层窗口（键盘弹出期间整体停用）
    fun disableEdgeViewsTouch() {
        val allViews = leftEdgeViews + rightEdgeViews + bottomEdgeViews
        val allParams = leftParamsList + rightParamsList + bottomParamsList

        allViews.forEachIndexed { index, view ->
            val params = allParams.getOrNull(index) ?: return@forEachIndexed
            // 添加 FLAG_NOT_TOUCHABLE 使触摸事件穿透到下层
            params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            try {
                windowManager.updateViewLayout(view, params)
            } catch (e: Exception) {
                CrashLogManager.logException("AccessibilityEdgeViewManager", "禁用边缘视图触摸失败", e)
            }
        }
    }

    // 【EG-FEATURE】恢复边缘视图的触摸事件：按各段开关重新计算，
    // 不能直接清除全部 FLAG_NOT_TOUCHABLE，否则键盘收起后会复活已关闭的分段。
    fun enableEdgeViewsTouch() {
        lastSettings?.let { showEdgeViews(it) }
    }
}
