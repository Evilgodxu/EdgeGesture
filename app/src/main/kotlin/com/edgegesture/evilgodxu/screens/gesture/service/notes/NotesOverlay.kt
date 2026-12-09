// 5.3.3 上游 Compose BOM 2026.11.01 弃用旧 Slider / BasicTextField 重载；功能行为不变，仅抑制弃用警告（项目 -Werror）
@file:Suppress("DEPRECATION")

package com.edgegesture.evilgodxu.screens.gesture.service.notes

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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edgegesture.evilgodxu.R
import com.edgegesture.evilgodxu.data.gesture.ExpandPanelAnimationSpeed
import com.edgegesture.evilgodxu.ui.theme.DarkColorScheme
import com.edgegesture.evilgodxu.ui.theme.LightColorScheme

// 【5.3.0-27】与 5.3.0-25 扩展面板同一套运动语言：quint-out 进场 /
// quint-in 出场，位移 20% + 0.92 缩放 + 渐显，三档只变时长。
private val NotesQuintOut = Easing { fraction ->
    val t = 1f - fraction
    1f - t * t * t * t * t
}
private val NotesQuintIn = Easing { fraction ->
    fraction * fraction * fraction * fraction * fraction
}

/**
 * 临时记事簿浮窗内容：极简到只有一个文本框。
 * 没有标题栏、没有清空按钮、没有确定/取消；点浮窗外部即收起。
 * 文本由本地状态驱动，每次变化立刻交给 onTextChange 写盘，
 * 不订阅 DataStore 回写，避免光标跳动。
 */
@Composable
fun NotesOverlay(
    initialText: String,
    widthDp: Int,
    heightDp: Int,
    speed: ExpandPanelAnimationSpeed,
    // 【5.3.0-28】View 层测得的键盘高度兜底（px），与 IME insets 取较大者
    keyboardHeightPx: Int = 0,
    onTextChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onDismissAnimationEnd: () -> Unit = onDismiss
) {
    val configuration = LocalConfiguration.current
    val isDarkTheme =
        (configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    var text by remember { mutableStateOf(TextFieldValue(initialText)) }
    var isVisible by remember { mutableStateOf(false) }
    var isDismissing by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    // 【5.3.0-28】根容器按键盘高度留底部空间，卡片随即在「键盘上方剩余
    // 区域」居中（观感甲）；键盘收起时 padding 归零，自动回到屏幕中央。
    // 系统 IME insets 本身逐帧带动画，不再叠加额外位移动画，避免打架。
    val density = LocalDensity.current
    val imeBottomPx = maxOf(WindowInsets.ime.getBottom(density), keyboardHeightPx)
    val imeBottomDp = with(density) { imeBottomPx.toDp() }

    LaunchedEffect(Unit) {
        isVisible = true
        focusRequester.requestFocus()
    }
    LaunchedEffect(isDismissing) {
        if (isDismissing) {
            kotlinx.coroutines.delay(speed.dismissDelayMs)
            onDismissAnimationEnd()
        }
    }

    val slideOffset: (Int) -> Int = { (it * 0.2f).toInt() }
    val enterFadeMs = (speed.enterMs * 0.8f).toInt()
    val exitFadeMs = (speed.exitMs * 0.8f).toInt()
    val enterTransition = slideInVertically(
        initialOffsetY = slideOffset,
        animationSpec = tween(durationMillis = speed.enterMs, easing = NotesQuintOut)
    ) + fadeIn(
        initialAlpha = 0f,
        animationSpec = tween(durationMillis = enterFadeMs, easing = NotesQuintOut)
    ) + scaleIn(
        initialScale = 0.92f,
        animationSpec = tween(durationMillis = speed.enterMs, easing = NotesQuintOut)
    )
    val exitTransition = slideOutVertically(
        targetOffsetY = slideOffset,
        animationSpec = tween(durationMillis = speed.exitMs, easing = NotesQuintIn)
    ) + fadeOut(
        animationSpec = tween(durationMillis = exitFadeMs, easing = NotesQuintIn)
    ) + scaleOut(
        targetScale = 0.92f,
        animationSpec = tween(durationMillis = speed.exitMs, easing = NotesQuintIn)
    )

    MaterialTheme(colorScheme = if (isDarkTheme) DarkColorScheme else LightColorScheme) {
        val dismissWithAnimation = {
            isDismissing = true
            isVisible = false
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = imeBottomDp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { dismissWithAnimation() }
                ),
            contentAlignment = Alignment.Center
        ) {
            AnimatedVisibility(
                visible = isVisible,
                enter = enterTransition,
                exit = exitTransition
            ) {
                Surface(
                    modifier = Modifier
                        .width(widthDp.dp)
                        .height(heightDp.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { /* 阻止点击穿透 */ }
                        ),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                    shadowElevation = 8.dp
                ) {
                    BasicTextField(
                        value = text,
                        onValueChange = { newValue ->
                            text = newValue
                            onTextChange(newValue.text)
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                            .focusRequester(focusRequester),
                        textStyle = TextStyle(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 15.sp
                        ),
                        decorationBox = { innerTextField ->
                            Box {
                                if (text.text.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.notes_hint),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 15.sp
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )
                }
            }
        }
    }
}
