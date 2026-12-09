// 5.3.3 上游 Compose BOM 2026.11.01 弃用旧 Slider / BasicTextField 重载；功能行为不变，仅抑制弃用警告（项目 -Werror）
@file:Suppress("DEPRECATION")

package com.edgegesture.evilgodxu.screens.gesture.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.edgegesture.evilgodxu.R
import com.edgegesture.evilgodxu.data.gesture.ExpandPanelAnimationSpeed
import com.edgegesture.evilgodxu.data.gesture.ExpandPanelPosition
import com.edgegesture.evilgodxu.data.gesture.VibrationMode
import com.edgegesture.evilgodxu.screens.gesture.service.previewVibrationStrength
import kotlin.math.roundToInt

// 【EG-FEATURE 功能层】三个新设置项的界面组件。
// 只依赖 Material3 基础组件，不触碰无障碍服务、悬浮窗能力位或任何敏感 API。

/** 需求①：单个分段的手势总开关（默认关闭） */
@Composable
fun SegmentGestureSwitchCard(
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.feature_segment_switch_title),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.feature_segment_switch_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = enabled, onCheckedChange = onEnabledChange)
            }
            if (!enabled) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.feature_segment_disabled_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

/** 需求④：震动反馈 —— 主开关行与触发区域其它开关完全共用 GestureSettingsSwitchItem */
@Composable
fun VibrationFeedbackCard(
    vibrationEnabled: Boolean,
    vibrationMode: VibrationMode,
    vibrationStrength: Int,
    onEnabledChange: (Boolean) -> Unit,
    onModeChange: (VibrationMode) -> Unit,
    onStrengthChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Column(modifier = modifier.fillMaxWidth()) {
        // 【5.3.0-21】总开关不再自绘：标题字号、副标题、16dp/8dp 内边距与
        // AppSwitch 全部走同区域统一组件，避免这一项看起来像另一个模块。
        GestureSettingsSwitchItem(
            title = stringResource(R.string.settings_vibration_title),
            subtitle = stringResource(R.string.settings_vibration_desc),
            checked = vibrationEnabled,
            onCheckedChange = onEnabledChange
        )

        if (vibrationEnabled) {
            VibrationModeRow(
                label = stringResource(R.string.feature_vibration_mode_system),
                subtitle = stringResource(R.string.feature_vibration_system_desc),
                selected = vibrationMode == VibrationMode.SYSTEM,
                onClick = { onModeChange(VibrationMode.SYSTEM) }
            )
            VibrationModeRow(
                label = stringResource(R.string.feature_vibration_mode_custom),
                subtitle = stringResource(R.string.feature_vibration_custom_desc),
                selected = vibrationMode == VibrationMode.CUSTOM,
                onClick = { onModeChange(VibrationMode.CUSTOM) }
            )

            if (vibrationMode == VibrationMode.CUSTOM) {
                Text(
                    text = stringResource(R.string.feature_vibration_strength, vibrationStrength),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                var localStrength by remember(vibrationStrength) {
                    mutableFloatStateOf(vibrationStrength.toFloat())
                }
                Slider(
                    value = localStrength,
                    onValueChange = { localStrength = it },
                    valueRange = 1f..255f,
                    onValueChangeFinished = {
                        val value = localStrength.roundToInt()
                        onStrengthChange(value)
                        // 【5.2.2-8】松手即按新强度试振，强度是否生效当场可感知
                        context.previewVibrationStrength(value)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                )
            }
        }
    }
}

/**
 * 【5.3.0-21】选项行按 GestureSettingsSwitchItem 的版式复刻：
 * 左标题 bodyLarge + 左副标题 bodySmall/onSurfaceVariant，控件在行尾，
 * 外边距同为 horizontal 16dp / vertical 8dp；仅把 Switch 换成 RadioButton。
 */
@Composable
private fun VibrationModeRow(
    label: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        RadioButton(selected = selected, onClick = null)
    }
}

/** 需求③：扩展面板显示位置 —— 3x3 九宫格 + 距边缘偏移滑块 */
@Composable
fun ExpandPanelPositionCard(
    position: ExpandPanelPosition,
    offsetDp: Int,
    onPositionChange: (ExpandPanelPosition) -> Unit,
    onOffsetChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val labels = stringArrayResource(R.array.feature_panel_position_labels)
    val positions = ExpandPanelPosition.entries

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.feature_panel_position_title),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.feature_panel_position_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                for (row in 0..2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (col in 0..2) {
                            val index = row * 3 + col
                            val item = positions[index]
                            val selected = item == position
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surface
                                    )
                                    .clickable { onPositionChange(item) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = labels.getOrNull(index) ?: "",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (row < 2) Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.feature_panel_offset, offsetDp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold
        )
        var localOffset by remember(offsetDp) { mutableFloatStateOf(offsetDp.toFloat()) }
        Slider(
            value = localOffset,
            onValueChange = { localOffset = it },
            valueRange = 0f..120f,
            onValueChangeFinished = { onOffsetChange(localOffset.roundToInt()) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * 【EG-FEATURE 5.2.2-11 / 5.3.0-25】扩展面板弹出动画：极速 / 常速 / 优雅。
 * 三档只在设置页提供（悬浮面板内不再放切换，用户要求）；面板只订阅
 * 同一个偏好键，改完下次弹出即生效。三档运动语言一致，只是时长不同。
 */
@Composable
fun ExpandPanelAnimationCard(
    speed: ExpandPanelAnimationSpeed,
    onSpeedChange: (ExpandPanelAnimationSpeed) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.feature_animation_title),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.feature_animation_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ExpandPanelAnimationSpeed.entries.forEach { item ->
                val selected = item == speed
                val label = stringResource(
                    when (item) {
                        ExpandPanelAnimationSpeed.FAST -> R.string.feature_animation_fast
                        ExpandPanelAnimationSpeed.NORMAL -> R.string.feature_animation_normal
                        ExpandPanelAnimationSpeed.ELEGANT -> R.string.feature_animation_elegant
                    }
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .clickable { onSpeedChange(item) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
