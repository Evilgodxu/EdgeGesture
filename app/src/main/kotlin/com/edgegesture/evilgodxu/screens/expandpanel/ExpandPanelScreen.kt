package com.edgegesture.evilgodxu.screens.expandpanel

import com.edgegesture.evilgodxu.data.gesture.ExpandPanelLabelKeys
import com.edgegesture.evilgodxu.data.gesture.ExpandPanelPosition
import com.edgegesture.evilgodxu.data.gesture.ExpandPanelTargetKeys
import com.edgegesture.evilgodxu.data.gesture.resolvedPanelAnimationSpeed
import com.edgegesture.evilgodxu.data.gesture.resolvedPanelPosition
import com.edgegesture.evilgodxu.screens.gesture.components.ExpandPanelAnimationCard
import com.edgegesture.evilgodxu.screens.gesture.components.ExpandPanelPositionCard
import com.edgegesture.evilgodxu.screens.gesture.components.ShortcutSelectionDialog

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.edgegesture.evilgodxu.R
import com.edgegesture.evilgodxu.screens.gesture.service.expandpanel.AppPickerScreen
import com.edgegesture.evilgodxu.screens.gesture.service.expandpanel.ExpandPanelSlotChoiceDialog
import com.edgegesture.evilgodxu.screens.gesture.service.expandpanel.ShortcutsGrid
import com.edgegesture.evilgodxu.screens.gesture.service.expandpanel.VerticalSlidersSection
import com.edgegesture.evilgodxu.screens.gesture.service.FreeformAppLauncher
import androidx.lifecycle.viewmodel.compose.viewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpandPanelScreen(
    onNavigateBack: () -> Unit,
    viewModel: ExpandPanelViewModel = viewModel(),
) {
    val context = LocalContext.current
    val freeformAppLauncher = remember(context) { FreeformAppLauncher(context) }
    val shortcutsState by viewModel.shortcuts.collectAsStateWithLifecycle()
    val panelSettings by viewModel.settings.collectAsStateWithLifecycle()

    var showAppPicker by remember { mutableStateOf(false) }
    var showSlotChoice by remember { mutableStateOf(false) }
    var showShortcutPicker by remember { mutableStateOf(false) }
    var selectedIndex by remember { mutableIntStateOf(-1) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.more_expand_panel),
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.nav_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            // 【EG-FEATURE】扩展面板显示位置
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    ExpandPanelPositionCard(
                        position = panelSettings?.resolvedPanelPosition()
                            ?: ExpandPanelPosition.BOTTOM_CENTER,
                        offsetDp = panelSettings?.expandPanelOffsetDp ?: 0,
                        onPositionChange = viewModel::savePanelPosition,
                        onOffsetChange = viewModel::savePanelOffset
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 【EG-FEATURE 5.2.2-11】弹出动画时长：极速 / 常速 / 优雅
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    ExpandPanelAnimationCard(
                        speed = panelSettings?.resolvedPanelAnimationSpeed()
                            ?: com.edgegesture.evilgodxu.data.gesture.ExpandPanelAnimationSpeed.NORMAL,
                        onSpeedChange = viewModel::saveAnimationSpeed
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 系统控制卡片标题
            Text(
                text = stringResource(R.string.expand_panel_controls_title),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.2.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 10.dp)
            )

            // 系统控制卡片（亮度 + 音量）
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    VerticalSlidersSection()
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 槽位卡片标题
            Text(
                text = stringResource(R.string.expand_panel_shortcuts_title),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.2.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, bottom = 10.dp)
            )

            // 槽位卡片：应用与快捷方式共用 8 个格子
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    val state = shortcutsState
                    if (state != null) {
                        ShortcutsGrid(
                            shortcuts = state.shortcuts,
                            freeformFlags = state.freeformFlags,
                            shortcutUris = state.shortcutUris,
                            shortcutLabels = state.shortcutLabels,
                            showTitle = false,
                            onShortcutSet = { index, packageName ->
                                if (packageName == null) {
                                    // 空槽位点击 或 长按已有槽位 → 先选「放什么」
                                    selectedIndex = index
                                    showSlotChoice = true
                                } else {
                                    // 直接传入包名保存（来自外部恢复等场景）
                                    viewModel.saveShortcut(index, packageName)
                                }
                            },
                            onLaunchApp = { _, index ->
                                // 设置页点击已有槽位 → 打开分流对话框供用户更换
                                selectedIndex = index
                                showSlotChoice = true
                            },
                            onLaunchShortcut = { _, index ->
                                selectedIndex = index
                                showSlotChoice = true
                            },
                            onFreeformToggle = { index, enabled ->
                                viewModel.saveShortcutFreeform(index, enabled)
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    // 【EG-FEATURE 5.2.2-11】槽位分流：选应用 / 选快捷方式 / 清除
    if (showSlotChoice && selectedIndex >= 0) {
        ExpandPanelSlotChoiceDialog(
            occupied = shortcutsState?.shortcuts?.getOrNull(selectedIndex) != null ||
                shortcutsState?.shortcutUris?.getOrNull(selectedIndex) != null,
            onChooseApp = {
                showSlotChoice = false
                showAppPicker = true
            },
            onChooseShortcut = {
                showSlotChoice = false
                showShortcutPicker = true
            },
            onClear = {
                val index = selectedIndex
                viewModel.clearSlot(index)
                showSlotChoice = false
                selectedIndex = -1
            },
            onDismiss = {
                showSlotChoice = false
                selectedIndex = -1
            }
        )
    }

    // 应用选择器对话框
    if (showAppPicker && selectedIndex >= 0) {
        AlertDialog(
            onDismissRequest = {
                showAppPicker = false
                selectedIndex = -1
            },
            title = {
                Text(
                    text = stringResource(R.string.expand_panel_app_picker_title),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                AppPickerScreen(
                    onAppSelected = { packageName ->
                        // 必须提前捕获 selectedIndex，避免协程调度时被下方 reset 覆盖
                        val targetIndex = selectedIndex
                        viewModel.saveShortcut(targetIndex, packageName)
                        showAppPicker = false
                        selectedIndex = -1
                    },
                    onLaunchApp = { packageName ->
                        freeformAppLauncher.launch(packageName, false)
                        showAppPicker = false
                        selectedIndex = -1
                    },
                    onCancel = {
                        showAppPicker = false
                        selectedIndex = -1
                    }
                )
            },
            confirmButton = {}
        )
    }

    // 【EG-FEATURE 5.2.2-11】快捷方式选择器（Activity 环境，可用抽屉 picker）
    if (showShortcutPicker && selectedIndex >= 0) {
        val targetKey = ExpandPanelTargetKeys.forSlot(selectedIndex)
        val labelKey = ExpandPanelLabelKeys.forSlot(selectedIndex)
        if (targetKey != null && labelKey != null) {
            ShortcutSelectionDialog(
                slotKey = "expand_panel_slot_${selectedIndex + 1}",
                selectionKeys = targetKey to labelKey,
                includeBuiltin = false,
                onDismiss = {
                    showShortcutPicker = false
                    selectedIndex = -1
                },
                onConfirmed = {
                    showShortcutPicker = false
                    selectedIndex = -1
                }
            )
        }
    }
}
