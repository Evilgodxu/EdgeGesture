package com.edgegesture.evilgodxu.screens.gesture.component.config

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AdsClick
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edgegesture.evilgodxu.R
import com.edgegesture.evilgodxu.data.gesture.GestureSettingsState
import com.edgegesture.evilgodxu.screens.gesture.component.action.getActionDisplayName
import com.edgegesture.evilgodxu.ui.theme.AppShape

// 高级手势区块：背面双击与触发反馈/小白条二级页入口
@Composable
fun AdvancedGestureSection(
    backTapEnabled: Boolean,
    backTapDescription: String,
    onClick: () -> Unit,
    onEdgeAppearanceClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.advanced_gesture_section_title),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, top = 20.dp, bottom = 10.dp),
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AdvancedEntryCard(
                icon = Icons.Outlined.AdsClick,
                title = stringResource(R.string.advanced_gesture_back_tap_title),
                subtitle = backTapDescription,
                statusText = stringResource(
                    if (backTapEnabled) {
                        R.string.advanced_gesture_back_tap_enabled
                    } else {
                        R.string.advanced_gesture_back_tap_disabled
                    }
                ),
                statusActive = backTapEnabled,
                onClick = onClick,
            )
            Spacer(modifier = Modifier.height(10.dp))
            AdvancedEntryCard(
                icon = Icons.Outlined.WbTwilight,
                title = stringResource(R.string.edge_appearance_entry_title),
                subtitle = stringResource(R.string.edge_appearance_entry_subtitle),
                statusText = null,
                statusActive = false,
                onClick = onEdgeAppearanceClick,
            )
        }
    }
}

@Composable
private fun AdvancedEntryCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    statusText: String?,
    statusActive: Boolean,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth(0.95f)
            .clickable(onClick = onClick),
        shape = AppShape.Container,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.primary,
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (statusText != null) {
                Text(
                    text = statusText,
                    fontSize = 11.sp,
                    color = if (statusActive) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier
                        .background(
                            color = if (statusActive) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            shape = RoundedCornerShape(10.dp),
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// 背面双击摘要描述：未启用时只显示灵敏度与范围，启用时附带动作名
@Composable
fun buildBackTapDescription(settings: GestureSettingsState): String {
    if (!settings.backTapEnabled) {
        return stringResource(
            R.string.back_tap_summary_no_action,
            settings.backTapSensitivity,
            settings.backTapRange,
        )
    }
    val actionName = getActionDisplayName(settings.backTapAction)
    return stringResource(
        R.string.back_tap_summary_with_action,
        settings.backTapSensitivity,
        settings.backTapRange,
        actionName,
    )
}
