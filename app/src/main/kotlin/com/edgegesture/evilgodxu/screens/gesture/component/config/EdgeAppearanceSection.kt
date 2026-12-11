package com.edgegesture.evilgodxu.screens.gesture.component.config

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.edgegesture.evilgodxu.R
import com.edgegesture.evilgodxu.data.gesture.EdgeAppearance
import com.edgegesture.evilgodxu.screens.gesture.EdgeAppearanceEvent
import com.edgegesture.evilgodxu.ui.component.ColorPickerDialog
import com.edgegesture.evilgodxu.ui.component.SectionCard
import com.edgegesture.evilgodxu.ui.component.SwitchRow
import java.util.Locale
import kotlin.math.roundToInt

// 取色目标：同一个对话框服务分段反馈色与小白条颜色，确认后按目标回写对应设置
// 触发反馈与底部小白条的区块。
// 静止态的触发区渲染保持不变，这里只配置按下时才出现的反馈层与常驻提示条
private sealed interface ColorTarget {
    data class Feedback(val segmentIndex: Int) : ColorTarget
    data object Bar : ColorTarget
}

// 取色对话框只服务本区块，按区块内弹层处理，状态留在这里
// segmentCount：三边中最大的段数，决定要列出几段的独立配色
// bottomSegmentCount：底边段数，决定小白条是独立定宽还是跟随真实分段
@Composable
fun EdgeAppearanceSection(
    appearance: EdgeAppearance,
    segmentCount: Int,
    bottomSegmentCount: Int,
    onEvent: (EdgeAppearanceEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var colorTarget by remember { mutableStateOf<ColorTarget?>(null) }

    Column(modifier = modifier.fillMaxWidth()) {
        SectionCard(title = stringResource(R.string.trigger_feedback_section)) {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                SwitchRow(
                    title = stringResource(R.string.trigger_feedback_enabled_title),
                    subtitle = stringResource(R.string.trigger_feedback_enabled_desc),
                    checked = appearance.feedbackEnabled,
                    onCheckedChange = { onEvent(EdgeAppearanceEvent.SetFeedbackEnabled(it)) },
                )
                SliderSettingRow(
                    title = stringResource(R.string.trigger_feedback_width_title),
                    value = appearance.feedbackWidth,
                    range = EdgeAppearance.FEEDBACK_WIDTH_RANGE_MIN..
                        EdgeAppearance.FEEDBACK_WIDTH_RANGE_MAX,
                    unit = stringResource(R.string.unit_dp),
                    onValueChange = { onEvent(EdgeAppearanceEvent.SetFeedbackWidth(it)) },
                )
                if (segmentCount > 1) {
                    // 缝隙同时作用于触发区、反馈带与小白条，避免各层分段位置不一致
                    SliderSettingRow(
                        title = stringResource(R.string.trigger_feedback_segment_gap_title),
                        value = appearance.segmentGap,
                        range = EdgeAppearance.SEGMENT_GAP_RANGE_MIN..
                            EdgeAppearance.SEGMENT_GAP_RANGE_MAX,
                        unit = stringResource(R.string.unit_dp),
                        onValueChange = { onEvent(EdgeAppearanceEvent.SetSegmentGap(it)) },
                    )
                    // 分段后每段独立配色，段号与边缘配置页一致；单段时仍是整体反馈色
                    repeat(segmentCount) { index ->
                        ColorSettingRow(
                            title = stringResource(
                                R.string.trigger_feedback_segment_color_title,
                                index + 1,
                            ),
                            color = appearance.feedbackColorAt(index),
                            onClick = { colorTarget = ColorTarget.Feedback(index) },
                        )
                    }
                } else {
                    ColorSettingRow(
                        title = stringResource(R.string.trigger_feedback_color_title),
                        color = appearance.feedbackColor,
                        onClick = { colorTarget = ColorTarget.Feedback(0) },
                    )
                }
                SliderSettingRow(
                    title = stringResource(R.string.trigger_feedback_opacity_title),
                    value = appearance.feedbackTransparency,
                    range = EdgeAppearance.TRANSPARENCY_RANGE_MIN..
                        EdgeAppearance.TRANSPARENCY_RANGE_MAX,
                    unit = stringResource(R.string.unit_percent),
                    onValueChange = { onEvent(EdgeAppearanceEvent.SetFeedbackTransparency(it)) },
                )
            }
        }

        SectionCard(
            title = stringResource(R.string.bar_section),
            titleTopPadding = 12.dp,
        ) {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                SwitchRow(
                    title = stringResource(R.string.bar_visible_title),
                    subtitle = stringResource(R.string.bar_visible_desc),
                    checked = appearance.barVisible,
                    onCheckedChange = { onEvent(EdgeAppearanceEvent.SetBarVisible(it)) },
                )
                // 分段后小白条宽度由底边真实分段决定，宽度设置只在单段时生效
                if (bottomSegmentCount <= 1) {
                    SliderSettingRow(
                        title = stringResource(R.string.bar_width_title),
                        value = appearance.barWidth,
                        range = EdgeAppearance.BAR_WIDTH_RANGE_MIN..EdgeAppearance.BAR_WIDTH_RANGE_MAX,
                        unit = stringResource(R.string.unit_dp),
                        onValueChange = { onEvent(EdgeAppearanceEvent.SetBarWidth(it)) },
                    )
                }
                SliderSettingRow(
                    title = stringResource(R.string.bar_height_title),
                    value = appearance.barHeight,
                    range = EdgeAppearance.BAR_HEIGHT_RANGE_MIN..EdgeAppearance.BAR_HEIGHT_RANGE_MAX,
                    unit = stringResource(R.string.unit_dp),
                    onValueChange = { onEvent(EdgeAppearanceEvent.SetBarHeight(it)) },
                )
                SliderSettingRow(
                    title = stringResource(R.string.bar_margin_title),
                    value = appearance.barBottomMargin,
                    range = EdgeAppearance.BAR_MARGIN_RANGE_MIN..EdgeAppearance.BAR_MARGIN_RANGE_MAX,
                    unit = stringResource(R.string.unit_dp),
                    onValueChange = { onEvent(EdgeAppearanceEvent.SetBarBottomMargin(it)) },
                )
                ColorSettingRow(
                    title = stringResource(R.string.bar_color_title),
                    color = appearance.barColor,
                    onClick = { colorTarget = ColorTarget.Bar },
                )
            }
        }
    }

    colorTarget?.let { target ->
        val currentColor = when (target) {
            is ColorTarget.Feedback -> appearance.feedbackColorAt(target.segmentIndex)
            ColorTarget.Bar -> appearance.barColor
        }
        ColorPickerDialog(
            currentColor = Color(currentColor),
            onDismiss = { colorTarget = null },
            onConfirm = { picked ->
                val argb = picked.toArgb()
                when (target) {
                    is ColorTarget.Feedback -> onEvent(
                        EdgeAppearanceEvent.SetFeedbackSegmentColor(target.segmentIndex, argb)
                    )

                    ColorTarget.Bar -> onEvent(EdgeAppearanceEvent.SetBarColor(argb))
                }
                colorTarget = null
            },
        )
    }
}

// 颜色行：标题 + 十六进制值 + 色点，点击进入取色对话框
@Composable
private fun ColorSettingRow(
    title: String,
    color: Int,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = if (enabled) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = String.format(Locale.ROOT, "#%06X", color and 0xFFFFFF),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(Color(color))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
        )
    }
}

// 整数滑杆行：拖动只更新本地比例，松手才落库
@Composable
private fun SliderSettingRow(
    title: String,
    value: Int,
    range: IntRange,
    unit: String,
    onValueChange: (Int) -> Unit,
) {
    val span = (range.last - range.first).coerceAtLeast(1)
    val fraction = ((value - range.first).toFloat() / span).coerceIn(0f, 1f)
    var localFraction by remember(value) { mutableFloatStateOf(fraction) }
    val shownValue = (range.first + localFraction * span)
        .roundToInt()
        .coerceIn(range.first, range.last)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "$shownValue$unit",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
        }
        AppearanceSlider(
            fraction = localFraction,
            onFractionChange = { localFraction = it },
            onFractionChangeFinished = {
                val target = (range.first + localFraction * span)
                    .roundToInt()
                    .coerceIn(range.first, range.last)
                if (target != value) onValueChange(target)
            },
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
}

// 与全局 SliderTrack 同视觉的滑杆。按下事件在这里立刻消费，
// 页面垂直滚动因此不会把拖动抢走，这是本页滑杆曾经拖不动的原因
@Composable
private fun AppearanceSlider(
    fraction: Float,
    onFractionChange: (Float) -> Unit,
    onFractionChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    val surface = MaterialTheme.colorScheme.surface
    val trackHeight = 6.dp
    val thumbRadius = 9.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    onFractionChange((down.position.x / size.width).coerceIn(0f, 1f))

                    var tracked = true
                    while (tracked) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            tracked = false
                        } else {
                            change.consume()
                            onFractionChange(
                                (change.position.x / size.width).coerceIn(0f, 1f)
                            )
                        }
                    }
                    onFractionChangeFinished()
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val trackY = h / 2f
            val trackH = trackHeight.toPx()
            val thumbR = thumbRadius.toPx()
            val thumbX = w * fraction.coerceIn(0f, 1f)

            drawRoundRect(
                color = surfaceVariant,
                topLeft = Offset(0f, trackY - trackH / 2f),
                size = Size(w, trackH),
                cornerRadius = CornerRadius(trackH / 2f),
            )
            drawRoundRect(
                color = primary,
                topLeft = Offset(0f, trackY - trackH / 2f),
                size = Size(thumbX, trackH),
                cornerRadius = CornerRadius(trackH / 2f),
            )
            drawCircle(
                color = surface,
                radius = thumbR + 1.5.dp.toPx(),
                center = Offset(thumbX, trackY),
            )
            drawCircle(color = primary, radius = thumbR, center = Offset(thumbX, trackY))
        }
    }
}
