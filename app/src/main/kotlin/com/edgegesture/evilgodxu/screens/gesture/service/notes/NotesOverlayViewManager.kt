package com.edgegesture.evilgodxu.screens.gesture.service.notes

import android.content.Context
import android.graphics.PixelFormat
import android.graphics.Rect
import android.view.Gravity
import android.view.KeyEvent
import android.view.ViewTreeObserver
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.edgegesture.evilgodxu.data.gesture.ExpandPanelAnimationSpeed
import com.edgegesture.evilgodxu.log.CrashLogManager

/**
 * 【5.3.0-27】临时记事簿悬浮窗。与 ExpandPanelViewManager 同构：
 * 服务层的 ComposeView + TYPE_ACCESSIBILITY_OVERLAY，只读自己保存的文本，
 * 不读界面、不截屏、不注入手势、不切走当前应用。
 *
 * 与扩展面板的两点差异：
 *  1) 不检查 WRITE_SETTINGS（记事簿不调亮度/音量），任何界面都能即刻弹出；
 *  2) 设置 softInputMode 让文本框能唤起软键盘。
 *
 * 【5.3.0-28】软键盘避让：targetSdk 34+ 的 ADJUST_RESIZE 对独立 overlay
 * 窗口不生效且已弃用，所以不再让系统 resize 窗口，改由自己按键盘高度
 * 给 Compose 根容器留底部空间。FLAG_LAYOUT_NO_LIMITS 会明确禁止系统做
 * IME 布局限制，必须去掉。Compose 侧读 WindowInsets.ime，同时这里用
 * OnGlobalLayoutListener + getWindowVisibleDisplayFrame() 自算一份兜底，
 * 两者取最大值，防部分 ROM 不给 overlay 窗口分发 IME insets。
 */
class NotesOverlayViewManager(
    private val context: Context,
    private val initialText: String,
    private val widthDp: Int,
    private val heightDp: Int,
    private val speed: ExpandPanelAnimationSpeed,
    private val onTextChange: (String) -> Unit,
    private val onDismiss: () -> Unit
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var composeView: ComposeView? = null
    private var imeLayoutListener: ViewTreeObserver.OnGlobalLayoutListener? = null

    // 【5.3.0-28】键盘高度兜底值（px）。overlay 窗口未必能稳定收到 IME insets，
    // 故与 Compose 的 WindowInsets.ime 并用，由 UI 侧取较大者。
    private val fallbackImeHeight = mutableStateOf(0)

    private val lifecycleOwner = object : LifecycleOwner {
        private val lifecycleRegistry = LifecycleRegistry(this)
        override val lifecycle: Lifecycle get() = lifecycleRegistry
        fun handleLifecycleEvent(event: Lifecycle.Event) = lifecycleRegistry.handleLifecycleEvent(event)
    }

    private val viewModelStoreOwner = object : ViewModelStoreOwner {
        private val store = ViewModelStore()
        override val viewModelStore: ViewModelStore get() = store
    }

    private val savedStateRegistryOwner = object : SavedStateRegistryOwner {
        private val controller = SavedStateRegistryController.create(this)
        override val savedStateRegistry: SavedStateRegistry get() = controller.savedStateRegistry
        override val lifecycle: Lifecycle get() = lifecycleOwner.lifecycle
        fun performAttach() = controller.performAttach()
        fun performRestore() = controller.performRestore(null)
    }

    fun show(): Boolean {
        if (composeView != null) return true

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_DIM_BEHIND,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
            dimAmount = 0.3f
            // 【5.3.0-28】自己管位移，避免系统 resize 与 quint 入场动画打架
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE or
                    WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
        }

        val view = ComposeView(context).apply {
            setContent {
                NotesOverlay(
                    initialText = initialText,
                    widthDp = widthDp,
                    heightDp = heightDp,
                    speed = speed,
                    keyboardHeightPx = fallbackImeHeight.value,
                    onTextChange = onTextChange,
                    onDismiss = { dismiss() },
                    onDismissAnimationEnd = { dismiss() }
                )
            }
        }

        savedStateRegistryOwner.performAttach()
        savedStateRegistryOwner.performRestore()
        view.setViewTreeLifecycleOwner(lifecycleOwner)
        view.setViewTreeViewModelStoreOwner(viewModelStoreOwner)
        view.setViewTreeSavedStateRegistryOwner(savedStateRegistryOwner)

        view.setOnKeyListener { _, keyCode, event ->
            if (keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                dismiss()
                true
            } else {
                false
            }
        }
        view.isFocusableInTouchMode = true
        view.requestFocus()

        composeView = view
        try {
            windowManager.addView(view, params)
        } catch (e: WindowManager.BadTokenException) {
            CrashLogManager.logException("NotesOverlayViewManager", "添加临时记事簿失败（窗口令牌失效）", e)
            composeView = null
            return false
        }
        lifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        // 【5.3.0-28】attach 之后再挂监听，此时 ViewTreeObserver 才是窗口的那一个。
        // 键盘弹出/收起期间布局逐帧变化，位移天然跟系统 IME 动画同步，不另加动画。
        val visibleFrame = Rect()
        val listener = ViewTreeObserver.OnGlobalLayoutListener {
            view.getWindowVisibleDisplayFrame(visibleFrame)
            val diff = view.height - visibleFrame.bottom
            val next = if (diff > 100) diff else 0
            if (fallbackImeHeight.value != next) fallbackImeHeight.value = next
        }
        imeLayoutListener = listener
        view.viewTreeObserver.addOnGlobalLayoutListener(listener)
        return true
    }

    fun dismiss() {
        val view = composeView ?: return
        imeLayoutListener?.let { listener ->
            if (view.viewTreeObserver.isAlive) {
                view.viewTreeObserver.removeOnGlobalLayoutListener(listener)
            }
        }
        imeLayoutListener = null
        fallbackImeHeight.value = 0
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(view.windowToken, 0)
        lifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        try {
            if (view.windowToken != null) {
                windowManager.removeView(view)
            }
        } catch (e: Exception) {
            CrashLogManager.logException("NotesOverlayViewManager", "移除临时记事簿失败", e)
        }
        composeView = null
        onDismiss()
    }
}
