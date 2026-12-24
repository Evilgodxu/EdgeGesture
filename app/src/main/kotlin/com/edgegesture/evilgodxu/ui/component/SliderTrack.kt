package com.edgegesture.evilgodxu.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

// 自定义滑动条：只处理 0..1 的位置与手势，数值换算交给调用方。
// 各页面共用同一视觉与交互，避免每处重复画轨道与滑块
@Composable
fun SliderTrack(
    fraction: Float,
    onFractionChange: (Float) -> Unit,
    onFractionChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.surfaceVariant
    val thumbColor = MaterialTheme.colorScheme.primary
    val trackHeight = 4.dp
    val thumbSize = 16.dp
    val thumbCorner = 4.dp
    // pointerInput(Unit) 不会随重组重启，经 rememberUpdatedState 始终调用最新回调，
    // 避免回调捕获到 remember(key) 重建前的旧状态委托而拖不动滑块
    val currentOnFractionChange by rememberUpdatedState(onFractionChange)
    val currentOnFractionChangeFinished by rememberUpdatedState(onFractionChangeFinished)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(32.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    currentOnFractionChange((offset.x / size.width.toFloat()).coerceIn(0f, 1f))
                    currentOnFractionChangeFinished()
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = { currentOnFractionChangeFinished() },
                    onDragCancel = { currentOnFractionChangeFinished() },
                ) { change, _ ->
                    change.consume()
                    currentOnFractionChange((change.position.x / size.width.toFloat()).coerceIn(0f, 1f))
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val trackY = h / 2f
            val trackH = trackHeight.toPx()
            val thumbPx = thumbSize.toPx()
            val thumbX = w * fraction.coerceIn(0f, 1f)
            val thumbLeft = (thumbX - thumbPx / 2f).coerceIn(0f, (w - thumbPx).coerceAtLeast(0f))

            drawRoundRect(
                color = inactiveColor,
                topLeft = Offset(0f, trackY - trackH / 2f),
                size = Size(w, trackH),
                cornerRadius = CornerRadius(trackH / 2f),
            )
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(0f, trackY - trackH / 2f),
                size = Size(thumbX, trackH),
                cornerRadius = CornerRadius(trackH / 2f),
            )
            drawRoundRect(
                color = thumbColor,
                topLeft = Offset(thumbLeft, trackY - thumbPx / 2f),
                size = Size(thumbPx, thumbPx),
                cornerRadius = CornerRadius(thumbCorner.toPx()),
            )
        }
    }
}
