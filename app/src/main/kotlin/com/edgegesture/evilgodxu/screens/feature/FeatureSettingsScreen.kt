package com.edgegesture.evilgodxu.screens.feature

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.edgegesture.evilgodxu.R
import com.edgegesture.evilgodxu.data.gesture.GestureSettingsState
import com.edgegesture.evilgodxu.data.gesture.gestureSettingsFlow
import com.edgegesture.evilgodxu.data.gesture.resolvedPanelAnimationSpeed
import com.edgegesture.evilgodxu.data.gesture.resolvedPanelPosition
import com.edgegesture.evilgodxu.data.gesture.resolvedVibrationMode
import com.edgegesture.evilgodxu.data.gesture.saveExpandPanelAnimationSpeed
import com.edgegesture.evilgodxu.data.gesture.saveExpandPanelOffsetDp
import com.edgegesture.evilgodxu.data.gesture.saveExpandPanelPosition
import com.edgegesture.evilgodxu.data.gesture.saveVibrationEnabled
import com.edgegesture.evilgodxu.data.gesture.saveVibrationMode
import com.edgegesture.evilgodxu.data.gesture.saveVibrationStrength
import com.edgegesture.evilgodxu.screens.gesture.components.ExpandPanelAnimationCard
import com.edgegesture.evilgodxu.screens.gesture.components.ExpandPanelPositionCard
import com.edgegesture.evilgodxu.screens.gesture.components.VibrationFeedbackCard
import com.edgegesture.evilgodxu.screens.gesture.service.EdgeGestureAccessibilityService
import kotlinx.coroutines.launch

// 【EG-FEATURE 5.3.2-32】功能层设置集中页。
// 5.3.2 把 5.3.0 的千行设置屏拆成 assembly/component，原先散落在主设置页、
// 扩展面板页的功能卡片失去挂载点。这里以独立路由统一挂载，避免侵入上游新结构。
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeatureSettingsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToNotes: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by context.gestureSettingsFlow().collectAsStateWithLifecycle(
        initialValue = GestureSettingsState()
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.feature_settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 组合手势「超时即执行」的行为说明：-29/-30 撤销后必须继续对用户可见，
            // 也让该文案不被 shrinkResources 摇掉。
            Text(
                text = stringResource(R.string.feature_threshold_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            VibrationFeedbackCard(
                vibrationEnabled = state.vibrationEnabled,
                vibrationMode = state.resolvedVibrationMode(),
                vibrationStrength = state.vibrationStrength,
                onEnabledChange = { enabled ->
                    scope.launch {
                        context.saveVibrationEnabled(enabled)
                        EdgeGestureAccessibilityService.updateSettings(context)
                    }
                },
                onModeChange = { mode -> scope.launch { context.saveVibrationMode(mode) } },
                onStrengthChange = { strength -> scope.launch { context.saveVibrationStrength(strength) } },
            )

            ExpandPanelPositionCard(
                position = state.resolvedPanelPosition(),
                offsetDp = state.expandPanelOffsetDp,
                onPositionChange = { position ->
                    scope.launch { context.saveExpandPanelPosition(position) }
                },
                onOffsetChange = { offset ->
                    scope.launch { context.saveExpandPanelOffsetDp(offset) }
                },
            )

            ExpandPanelAnimationCard(
                speed = state.resolvedPanelAnimationSpeed(),
                onSpeedChange = { speed ->
                    scope.launch { context.saveExpandPanelAnimationSpeed(speed) }
                },
            )

            Button(
                onClick = onNavigateToNotes,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.more_notes))
            }
        }
    }
}
