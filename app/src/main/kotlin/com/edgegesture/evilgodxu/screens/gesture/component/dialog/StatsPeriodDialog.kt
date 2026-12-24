package com.edgegesture.evilgodxu.screens.gesture.component.dialog

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.edgegesture.evilgodxu.R
import com.edgegesture.evilgodxu.data.gesture.StatsPeriod
import com.edgegesture.evilgodxu.ui.component.AppDialog
import com.edgegesture.evilgodxu.ui.component.DialogOption

// 统计周期选择对话框
@Composable
fun StatsPeriodDialog(
    currentPeriod: StatsPeriod,
    onDismiss: () -> Unit,
    onPeriodSelected: (StatsPeriod) -> Unit,
) {
    AppDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.stats_period_title),
    ) {
        StatsPeriod.entries.forEach { period ->
            DialogOption(
                label = stringResource(period.labelRes()),
                selected = currentPeriod == period,
                onClick = { onPeriodSelected(period) },
            )
        }
    }
}

// 周期对应的文案资源
internal fun StatsPeriod.labelRes(): Int = when (this) {
    StatsPeriod.DAY_1 -> R.string.stats_period_1d
    StatsPeriod.DAY_7 -> R.string.stats_period_7d
    StatsPeriod.DAY_30 -> R.string.stats_period_30d
}
