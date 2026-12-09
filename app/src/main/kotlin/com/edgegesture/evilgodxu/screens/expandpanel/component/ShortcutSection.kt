package com.edgegesture.evilgodxu.screens.expandpanel.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.edgegesture.evilgodxu.R
import com.edgegesture.evilgodxu.data.gesture.ExpandPanelShortcutsState
import com.edgegesture.evilgodxu.screens.gesture.service.expandpanel.ShortcutsGrid
import com.edgegesture.evilgodxu.ui.component.SectionCard

// 快捷方式区块：槽位网格，空槽位 / 点击已有应用 / 点击已放快捷方式都进入槽位分流
// 【5.3.3-34】把 state.shortcutUris / shortcutLabels 与 onLaunchShortcut 接回网格，
// 否则 5.3.2 重构后已放快捷方式的槽位既不显示、也点不开。
@Composable
fun ShortcutSection(
    state: ExpandPanelShortcutsState?,
    onPickShortcut: (Int) -> Unit,
    onSaveShortcut: (Int, String?) -> Unit,
    onFreeformToggle: (Int, Boolean) -> Unit,
) {
    SectionCard(
        title = stringResource(R.string.expand_panel_shortcuts_title),
        titleTopPadding = 0.dp,
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            if (state != null) {
                ShortcutsGrid(
                    shortcuts = state.shortcuts,
                    freeformFlags = state.freeformFlags,
                    shortcutUris = state.shortcutUris,
                    shortcutLabels = state.shortcutLabels,
                    showTitle = false,
                    onShortcutSet = { index, packageName ->
                        if (packageName == null) {
                            // 空槽位点击或长按已有槽位 → 先选「放什么」
                            onPickShortcut(index)
                        } else {
                            // 直接传入包名保存（来自外部恢复等场景）
                            onSaveShortcut(index, packageName)
                        }
                    },
                    onLaunchApp = { _, index ->
                        onPickShortcut(index)
                    },
                    onLaunchShortcut = { _, index ->
                        onPickShortcut(index)
                    },
                    onFreeformToggle = onFreeformToggle,
                )
            }
        }
    }
}
