package com.edgegesture.evilgodxu.screens.gesture.service.expandpanel

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.edgegesture.evilgodxu.data.gesture.ExpandPanelAnimationSpeed
import com.edgegesture.evilgodxu.data.gesture.ExpandPanelPosition
import com.edgegesture.evilgodxu.data.gesture.ExpandPanelShortcutsState
import com.edgegesture.evilgodxu.data.gesture.gestureSettingsFlow
import com.edgegesture.evilgodxu.data.gesture.resolvedPanelAnimationSpeed
import com.edgegesture.evilgodxu.screens.settings.ThemeMode
import com.edgegesture.evilgodxu.ui.theme.DarkColorScheme
import com.edgegesture.evilgodxu.ui.theme.LightColorScheme
import kotlinx.coroutines.flow.Flow

// 【5.3.0-25】峦鸣抽屉使用的 quint 曲线（decelerate_quint / accelerate_quint），
// 纯算术实现，避免依赖插值器资源；位移 / 缩放 / 渐显三件套共用同一条曲线。
private val QuintOut = Easing { fraction ->
    val t = 1f - fraction
    1f - t * t * t * t * t
}
private val QuintIn = Easing { fraction ->
    fraction * fraction * fraction * fraction * fraction
}

@Composable
fun ExpandPanelOverlay(
    shortcutsFlow: Flow<ExpandPanelShortcutsState>,
    themeModeFlow: Flow<ThemeMode>,
    onShortcutSet: (index: Int, packageName: String?) -> Unit,
    onFreeformToggle: (Int, Boolean) -> Unit,
    onDismiss: () -> Unit,
    onDismissAnimationEnd: () -> Unit = onDismiss,
    // 【EG-FEATURE】显示位置（默认保持上游的底部居中）
    position: ExpandPanelPosition = ExpandPanelPosition.BOTTOM_CENTER,
    offsetDp: Int = 0,
    // 【EG-FEATURE 5.2.2-11】弹出动画时长档位
    animationSpeed: ExpandPanelAnimationSpeed = ExpandPanelAnimationSpeed.NORMAL
) {
    var currentShortcuts by remember { mutableStateOf(ExpandPanelShortcutsState()) }
    var themeMode by remember { mutableStateOf(ThemeMode.SYSTEM) }
    var isVisible by remember { mutableStateOf(false) }
    var isDismissing by remember { mutableStateOf(false) }
    val configuration = LocalConfiguration.current
    val context = LocalContext.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isSystemInDarkTheme = (configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    // 【5.3.0-25】三档只在设置页提供；面板这里只订阅偏好流读取当前档位
    var speed by remember { mutableStateOf(animationSpeed) }
    val currentSpeed by rememberUpdatedState(speed)
    LaunchedEffect(Unit) {
        context.gestureSettingsFlow().collect { speed = it.resolvedPanelAnimationSpeed() }
    }

    // 触发进入动画
    LaunchedEffect(Unit) {
        isVisible = true
    }

    // 处理关闭动画完成后的回调：等待时长随档位变化，避免半途移除窗口
    LaunchedEffect(isDismissing) {
        if (isDismissing) {
            kotlinx.coroutines.delay(currentSpeed.dismissDelayMs)
            onDismissAnimationEnd()
        }
    }

    // 固定 Flow 实例：调用方每次组合可能传入新实例（DataStore 数据源相同），
    // 若直接用作 LaunchedEffect key 会导致重复收集
    val rememberedShortcutsFlow = remember { shortcutsFlow }
    val rememberedThemeModeFlow = remember { themeModeFlow }

    LaunchedEffect(rememberedShortcutsFlow) {
        rememberedShortcutsFlow.collect { state ->
            currentShortcuts = state
        }
    }

    LaunchedEffect(rememberedThemeModeFlow) {
        rememberedThemeModeFlow.collect { mode ->
            themeMode = mode
        }
    }

    val isDarkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme
    }

    val colorScheme = if (isDarkTheme) DarkColorScheme else LightColorScheme

    // 【5.3.0-25】峦鸣抽屉式弹出：位移 + 缩放 + 渐显三件套，三档只变时长。
    // 抽屉 dialog_enter.xml 是位移 20%p + alpha(220ms) + scale 0.92→1.0(280ms)，
    // 插值 decelerate_quint；这里位移取卡片自身高度的 20%，九宫格 TOP_*
    // 从上方来、其余从下方来，渐显/渐隐时长取位移时长的 0.8 倍。
    val fromTop = position.name.startsWith("TOP")
    val slideOffset: (Int) -> Int = { fullHeight ->
        val distance = (fullHeight * 0.2f).toInt()
        if (fromTop) -distance else distance
    }
    val enterFadeMs = (speed.enterMs * 0.8f).toInt()
    val exitFadeMs = (speed.exitMs * 0.8f).toInt()
    val enterTransition = slideInVertically(
        initialOffsetY = slideOffset,
        animationSpec = tween(durationMillis = speed.enterMs, easing = QuintOut)
    ) + fadeIn(
        initialAlpha = 0f,
        animationSpec = tween(durationMillis = enterFadeMs, easing = QuintOut)
    ) + scaleIn(
        initialScale = 0.92f,
        animationSpec = tween(durationMillis = speed.enterMs, easing = QuintOut)
    )
    val exitTransition = slideOutVertically(
        targetOffsetY = slideOffset,
        animationSpec = tween(durationMillis = speed.exitMs, easing = QuintIn)
    ) + fadeOut(
        animationSpec = tween(durationMillis = exitFadeMs, easing = QuintIn)
    ) + scaleOut(
        targetScale = 0.92f,
        animationSpec = tween(durationMillis = speed.exitMs, easing = QuintIn)
    )

    MaterialTheme(colorScheme = colorScheme) {
        val dismissWithAnimation = {
            isDismissing = true
            isVisible = false
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { dismissWithAnimation() }
                ),
            contentAlignment = position.toAlignment()
        ) {
            AnimatedVisibility(
                visible = isVisible,
                enter = enterTransition,
                exit = exitTransition
            ) {
                Surface(
                    modifier = if (isLandscape) {
                        Modifier
                            .widthIn(max = 480.dp)
                            .fillMaxWidth(0.7f)
                            .padding(horizontal = 12.dp, vertical = 16.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { /* 阻止点击穿透 */ }
                            )
                            .offset(
                                x = panelOffsetX(position, offsetDp),
                                y = panelOffsetY(position, offsetDp)
                            )
                    } else {
                        Modifier
                            .fillMaxWidth(0.92f)
                            .padding(horizontal = 12.dp, vertical = 16.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { /* 阻止点击穿透 */ }
                            )
                            .offset(
                                x = panelOffsetX(position, offsetDp),
                                y = panelOffsetY(position, offsetDp)
                            )
                    },
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                    shadowElevation = 8.dp
                ) {
                    ExpandPanelContent(
                        shortcuts = currentShortcuts.shortcuts,
                        freeformFlags = currentShortcuts.freeformFlags,
                        shortcutUris = currentShortcuts.shortcutUris,
                        shortcutLabels = currentShortcuts.shortcutLabels,
                        onShortcutSet = onShortcutSet,
                        onFreeformToggle = onFreeformToggle,
                        onDismiss = { dismissWithAnimation() }
                    )
                }
            }
        }
    }
}

// 【EG-FEATURE】九宫格位置 → Compose 对齐方式
private fun ExpandPanelPosition.toAlignment(): Alignment = when (this) {
    ExpandPanelPosition.TOP_START -> Alignment.TopStart
    ExpandPanelPosition.TOP_CENTER -> Alignment.TopCenter
    ExpandPanelPosition.TOP_END -> Alignment.TopEnd
    ExpandPanelPosition.CENTER_START -> Alignment.CenterStart
    ExpandPanelPosition.CENTER -> Alignment.Center
    ExpandPanelPosition.CENTER_END -> Alignment.CenterEnd
    ExpandPanelPosition.BOTTOM_START -> Alignment.BottomStart
    ExpandPanelPosition.BOTTOM_CENTER -> Alignment.BottomCenter
    ExpandPanelPosition.BOTTOM_END -> Alignment.BottomEnd
}

// 水平偏移：靠左往右推、靠右往左推，表示「距该侧边缘的距离」
private fun panelOffsetX(position: ExpandPanelPosition, offsetDp: Int): Dp = when (position) {
    ExpandPanelPosition.TOP_START, ExpandPanelPosition.CENTER_START, ExpandPanelPosition.BOTTOM_START -> offsetDp.dp
    ExpandPanelPosition.TOP_END, ExpandPanelPosition.CENTER_END, ExpandPanelPosition.BOTTOM_END -> (-offsetDp).dp
    else -> 0.dp
}

// 垂直偏移：靠上往下推、靠下往上推，居中时也向下推
private fun panelOffsetY(position: ExpandPanelPosition, offsetDp: Int): Dp = when (position) {
    ExpandPanelPosition.TOP_START, ExpandPanelPosition.TOP_CENTER, ExpandPanelPosition.TOP_END -> offsetDp.dp
    ExpandPanelPosition.BOTTOM_START, ExpandPanelPosition.BOTTOM_CENTER, ExpandPanelPosition.BOTTOM_END -> (-offsetDp).dp
    ExpandPanelPosition.CENTER -> offsetDp.dp
    else -> 0.dp
}
