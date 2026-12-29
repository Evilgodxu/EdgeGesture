package com.edgegesture.evilgodxu.screens.gesture.component.config

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import com.edgegesture.evilgodxu.ui.theme.AppShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edgegesture.evilgodxu.R
import com.edgegesture.evilgodxu.data.gesture.GestureSettingsState
import com.edgegesture.evilgodxu.ui.component.SliderTrack
import com.edgegesture.evilgodxu.ui.component.SwitchRow
import kotlin.math.roundToInt

// 触发区设置区块：悬浮层显示、后台隐藏、键盘避让、震动、二次滑动与长按延迟滑杆
@Composable
fun TriggerAreaSection(
    hideOverlay: Boolean,
    hideFromRecents: Boolean,
    avoidKeyboardOverlap: Boolean,
    vibrationEnabled: Boolean,
    doubleSwipeEnabled: Boolean,
    longPressDelayMs: Int,
    onHideOverlayChange: (Boolean) -> Unit,
    onHideFromRecentsChange: (Boolean) -> Unit,
    onAvoidKeyboardOverlapChange: (Boolean) -> Unit,
    onVibrationEnabledChange: (Boolean) -> Unit,
    onDoubleSwipeEnabledChange: (Boolean) -> Unit,
    onLongPressDelayChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.trigger_area_settings_title),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, top = 20.dp, bottom = 10.dp),
        )

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(0.95f),
                shape = AppShape.Container,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SwitchRow(
                        title = stringResource(R.string.gesture_hide_overlay_title),
                        subtitle = stringResource(R.string.gesture_hide_overlay_desc),
                        checked = hideOverlay,
                        onCheckedChange = onHideOverlayChange,
                    )
                    SwitchRow(
                        title = stringResource(R.string.gesture_hide_recents_title),
                        subtitle = stringResource(R.string.gesture_hide_recents_desc),
                        checked = hideFromRecents,
                        onCheckedChange = onHideFromRecentsChange,
                    )
                    SwitchRow(
                        title = stringResource(R.string.gesture_avoid_keyboard_overlap_title),
                        subtitle = stringResource(R.string.gesture_avoid_keyboard_overlap_desc),
                        checked = avoidKeyboardOverlap,
                        onCheckedChange = onAvoidKeyboardOverlapChange,
                    )
                    SwitchRow(
                        title = stringResource(R.string.settings_vibration_title),
                        subtitle = stringResource(R.string.settings_vibration_desc),
                        checked = vibrationEnabled,
                        onCheckedChange = onVibrationEnabledChange,
                    )
                    SwitchRow(
                        title = stringResource(R.string.gesture_double_swipe_title),
                        subtitle = stringResource(R.string.gesture_double_swipe_desc),
                        checked = doubleSwipeEnabled,
                        onCheckedChange = onDoubleSwipeEnabledChange,
                    )
                    LongPressDelaySliderRow(
                        valueMs = longPressDelayMs,
                        onValueChange = onLongPressDelayChange,
                    )
                }
            }
        }
    }
}

@Composable
private fun LongPressDelaySliderRow(
    valueMs: Int,
    onValueChange: (Int) -> Unit,
) {
    val min = GestureSettingsState.LONG_PRESS_DELAY_MIN_MS
    val max = GestureSettingsState.LONG_PRESS_DELAY_MAX_MS
    val step = GestureSettingsState.LONG_PRESS_DELAY_STEP_MS
    val span = (max - min).coerceAtLeast(1)
    var localValue by remember(valueMs) { mutableIntStateOf(valueMs.coerceIn(min, max)) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.gesture_long_press_delay_title),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.gesture_long_press_delay_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = "${localValue}ms",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        SliderTrack(
            fraction = ((localValue - min).toFloat() / span).coerceIn(0f, 1f),
            onFractionChange = { ratio ->
                val raw = min + ratio * span
                val snapped = ((raw - min) / step).roundToInt() * step + min
                localValue = snapped.coerceIn(min, max)
            },
            onFractionChangeFinished = {
                if (localValue != valueMs) onValueChange(localValue)
            },
        )
    }
}
