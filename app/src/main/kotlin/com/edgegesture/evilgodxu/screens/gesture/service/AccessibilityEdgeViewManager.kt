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
import com.edgegesture.evilgodxu.log.CrashLogManager

class AccessibilityEdgeViewManager(
    private val context: Context,
    private val gestureDetector: AccessibilityGestureDetector,
    private val onAttachFailed: ((WindowManager.BadTokenException) -> Unit)? = null,
    // 只透出按下与松开，用于叠加触发反馈层，不参与本类的绘制与判定；
    // 带上段号，反馈层才能只点亮被按下的那一段
    private val onEdgePressed: ((EdgePosition, Int, Boolean) -> Unit)? = null,
    // 只透出滑动位移，带上段号，用于底部提示条按被拖动的那一段跟随
    private val onEdgeDrag: ((EdgePosition, Int, Float, Float) -> Unit)? = null,
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    private var leftEdgeViews: MutableList<View> = mutableListOf()
    private var rightEdgeViews: MutableList<View> = mutableListOf()
    private var bottomEdgeViews: MutableList<View> = mutableListOf()

    private var leftParamsList: MutableList<WindowManager.LayoutParams> = mutableListOf()
    private var rightParamsList: MutableList<WindowManager.LayoutParams> = mutableListOf()
    private var bottomParamsList: MutableList<WindowManager.LayoutParams> = mutableListOf()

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
        updateScreenDimensions()

        // 先移除旧视图避免重复添加
        removeEdgeViews()

        // 创建左侧边缘触摸区域视图（根据段数动态创建）
        val leftWidthPx = (settings.leftEdgeWidth * density).toInt()
        edgeSegmentBounds(EdgePosition.LEFT, screenWidth, screenHeight, density, settings)
            .forEachIndexed { index, segment ->
                leftParamsList.add(
                    createLayoutParams(
                        width = leftWidthPx,
                        height = segment.length,
                        gravity = Gravity.START or Gravity.TOP,
                        x = 0,
                        y = segment.start,
                    )
                )
                leftEdgeViews.add(createEdgeView(EdgePosition.LEFT, index, settingsProvider))
            }

        // 创建右侧边缘触摸区域视图（根据段数动态创建）
        val rightWidthPx = (settings.rightEdgeWidth * density).toInt()
        edgeSegmentBounds(EdgePosition.RIGHT, screenWidth, screenHeight, density, settings)
            .forEachIndexed { index, segment ->
                rightParamsList.add(
                    createLayoutParams(
                        width = rightWidthPx,
                        height = segment.length,
                        gravity = Gravity.END or Gravity.TOP,
                        x = 0,
                        y = segment.start,
                    )
                )
                rightEdgeViews.add(createEdgeView(EdgePosition.RIGHT, index, settingsProvider))
            }

        // 创建底部边缘触摸区域视图（根据段数动态创建）
        val bottomHeightPx = (settings.bottomEdgeHeight * density).toInt()
        edgeSegmentBounds(EdgePosition.BOTTOM, screenWidth, screenHeight, density, settings)
            .forEachIndexed { index, segment ->
                bottomParamsList.add(
                    createLayoutParams(
                        width = segment.length,
                        height = bottomHeightPx,
                        gravity = Gravity.BOTTOM or Gravity.START,
                        x = segment.start,
                        y = 0,
                    )
                )
                bottomEdgeViews.add(createEdgeView(EdgePosition.BOTTOM, index, settingsProvider))
            }
    }

    private fun createLayoutParams(
        width: Int,
        height: Int,
        gravity: Int,
        x: Int,
        y: Int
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
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createEdgeView(position: EdgePosition, segmentIndex: Int, settingsProvider: () -> GestureSettingsState): View {
        val edgeView = View(context)
        edgeView.setBackgroundColor("#40FF0000".toColorInt())
        gestureDetector.setupGestureDetection(
            edgeView,
            position,
            segmentIndex,
            settingsProvider,
            { pressed -> onEdgePressed?.invoke(position, segmentIndex, pressed) },
            { deltaX, deltaY -> onEdgeDrag?.invoke(position, segmentIndex, deltaX, deltaY) },
        )
        return edgeView
    }

    fun showEdgeViews(settings: GestureSettingsState) {
        val alpha = if (settings.hideOverlay) 0f else 0.6f

        leftEdgeViews.forEachIndexed { index, view ->
            view.alpha = alpha
            if (view.windowToken == null) {
                val params = leftParamsList.getOrNull(index)
                if (params != null) {
                    safeAddView(view, params)
                }
            }
        }
        rightEdgeViews.forEachIndexed { index, view ->
            view.alpha = alpha
            if (view.windowToken == null) {
                val params = rightParamsList.getOrNull(index)
                if (params != null) {
                    safeAddView(view, params)
                }
            }
        }
        bottomEdgeViews.forEachIndexed { index, view ->
            view.alpha = alpha
            if (view.windowToken == null) {
                val params = bottomParamsList.getOrNull(index)
                if (params != null) {
                    safeAddView(view, params)
                }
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

    private fun applyEdgeBackground(view: View, hideOverlay: Boolean) {
        view.setBackgroundColor(
            if (hideOverlay) android.graphics.Color.TRANSPARENT else "#40FF0000".toColorInt()
        )
    }

    fun updateEdgeViewsLayout(settings: GestureSettingsState) {
        updateScreenDimensions()

        // 更新左侧边缘视图位置和尺寸
        val leftWidthPx = (settings.leftEdgeWidth * density).toInt()
        val leftSegments = edgeSegmentBounds(
            EdgePosition.LEFT, screenWidth, screenHeight, density, settings
        )
        leftEdgeViews.forEachIndexed { index, view ->
            val params = leftParamsList.getOrNull(index) ?: return@forEachIndexed
            val segment = leftSegments.getOrNull(index) ?: return@forEachIndexed
            params.width = leftWidthPx
            params.height = segment.length
            params.y = segment.start
            applyEdgeBackground(view, settings.hideOverlay)
            try {
                windowManager.updateViewLayout(view, params)
            } catch (e: Exception) {
                CrashLogManager.logException("AccessibilityEdgeViewManager", "更新左侧边缘视图布局失败", e)
            }
        }

        // 更新右侧边缘视图位置和尺寸
        val rightWidthPx = (settings.rightEdgeWidth * density).toInt()
        val rightSegments = edgeSegmentBounds(
            EdgePosition.RIGHT, screenWidth, screenHeight, density, settings
        )
        rightEdgeViews.forEachIndexed { index, view ->
            val params = rightParamsList.getOrNull(index) ?: return@forEachIndexed
            val segment = rightSegments.getOrNull(index) ?: return@forEachIndexed
            params.width = rightWidthPx
            params.height = segment.length
            params.y = segment.start
            applyEdgeBackground(view, settings.hideOverlay)
            try {
                windowManager.updateViewLayout(view, params)
            } catch (e: Exception) {
                CrashLogManager.logException("AccessibilityEdgeViewManager", "更新右侧边缘视图布局失败", e)
            }
        }

        // 更新底部边缘视图位置和尺寸
        val bottomHeightPx = (settings.bottomEdgeHeight * density).toInt()
        val bottomSegments = edgeSegmentBounds(
            EdgePosition.BOTTOM, screenWidth, screenHeight, density, settings
        )
        bottomEdgeViews.forEachIndexed { index, view ->
            val params = bottomParamsList.getOrNull(index) ?: return@forEachIndexed
            val segment = bottomSegments.getOrNull(index) ?: return@forEachIndexed
            params.width = segment.length
            params.height = bottomHeightPx
            params.x = segment.start
            applyEdgeBackground(view, settings.hideOverlay)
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

    // 禁用边缘视图的触摸事件，触摸会穿透到下层窗口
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

    // 恢复边缘视图的触摸事件
    fun enableEdgeViewsTouch() {
        val allViews = leftEdgeViews + rightEdgeViews + bottomEdgeViews
        val allParams = leftParamsList + rightParamsList + bottomParamsList

        allViews.forEachIndexed { index, view ->
            val params = allParams.getOrNull(index) ?: return@forEachIndexed
            // 移除 FLAG_NOT_TOUCHABLE 恢复触摸检测
            params.flags = params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
            try {
                windowManager.updateViewLayout(view, params)
            } catch (e: Exception) {
                CrashLogManager.logException("AccessibilityEdgeViewManager", "启用边缘视图触摸失败", e)
            }
        }
    }
}