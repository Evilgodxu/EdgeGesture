package com.edgegesture.evilgodxu.screens.gesture

import com.edgegesture.evilgodxu.data.gesture.VibrationMode
import com.edgegesture.evilgodxu.screens.gesture.components.VibrationFeedbackCard

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.BatteryFull
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PictureInPicture
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.AdsClick
import androidx.compose.material.icons.outlined.Dangerous
import androidx.compose.material.icons.outlined.SwipeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog

import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import com.edgegesture.evilgodxu.R
import kotlinx.coroutines.launch

import com.edgegesture.evilgodxu.data.gesture.GestureAction
import com.edgegesture.evilgodxu.data.gesture.GestureSettingsKeys
import com.edgegesture.evilgodxu.data.gesture.GestureSettingsState
import com.edgegesture.evilgodxu.data.gesture.GestureStats
import com.edgegesture.evilgodxu.data.gesture.GestureStatsManager
import com.edgegesture.evilgodxu.data.gesture.StatsPeriod
import com.edgegesture.evilgodxu.data.permission.PermissionType
import com.edgegesture.evilgodxu.screens.gesture.service.EdgeGestureAccessibilityService
import com.edgegesture.evilgodxu.ui.adaptive.currentWindowSizeClass
import com.edgegesture.evilgodxu.screens.gesture.components.ActionSelectionDialog
import com.edgegesture.evilgodxu.screens.gesture.components.EdgeGestureSection
import com.edgegesture.evilgodxu.screens.gesture.components.GestureSettingsSwitchItem
import com.edgegesture.evilgodxu.screens.gesture.components.PermissionCard
import com.edgegesture.evilgodxu.screens.gesture.components.PermissionGroupCard
import com.edgegesture.evilgodxu.screens.gesture.components.getActionDisplayName
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun GestureSettingsScreen(
    onNavigateToSettings: () -> Unit,
    onNavigateToBlacklist: () -> Unit = {},
    onNavigateToLaunchBlock: () -> Unit = {},
    onNavigateToBackTap: () -> Unit = {},
    onNavigateToLeftEdge: () -> Unit = {},
    onNavigateToRightEdge: () -> Unit = {},
    onNavigateToBottomEdge: () -> Unit = {},
    onNavigateToExpandPanel: () -> Unit = {},
    viewModel: GestureSettingsViewModel = viewModel(),
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings = uiState.settings
    val lifecycleOwner = LocalLifecycleOwner.current
    val windowSizeClass = currentWindowSizeClass()

    // 加载状态处理
    if (uiState.isLoading) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
        return
    }

    var waitingForSystemSetting by remember { mutableStateOf(false) }

    // rememberUpdatedState 确保在 DisposableEffect 中也能获取到最新的 waitingForSystemSetting 值
    val currentWaitingState by rememberUpdatedState(waitingForSystemSetting)
    val setWaitingState = { value: Boolean ->
        waitingForSystemSetting = value
    }

    // 通知权限申请 launcher
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        viewModel.setNotificationGranted(isGranted)
    }

    // 监听生命周期，用户从系统设置返回时刷新权限状态
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                // 用户可能刚从系统设置页返回，需要刷新权限状态
                viewModel.refreshAccessibilityState()
                viewModel.refreshPermissions()
                if (currentWaitingState) {
                    setWaitingState(false)
                }
                // 页面返回时停止权限监控
                viewModel.stopPermissionMonitor()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            // 页面销毁时停止权限监控
            viewModel.stopPermissionMonitor()
        }
    }

    Scaffold(
        topBar = {
            EdgeGestureHeader(onNavigateToSettings = onNavigateToSettings)
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        GestureSettingsContent(
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(innerPadding)
                .padding(innerPadding),
            uiState = uiState,
            settings = settings,
            viewModel = viewModel,
            windowSizeClass = windowSizeClass,
            activity = activity,
            notificationPermissionLauncher = notificationPermissionLauncher,
            onNavigateToSettings = onNavigateToSettings,
            onNavigateToBlacklist = onNavigateToBlacklist,
            onNavigateToLaunchBlock = onNavigateToLaunchBlock,
            onNavigateToBackTap = onNavigateToBackTap,
            onNavigateToLeftEdge = onNavigateToLeftEdge,
            onNavigateToRightEdge = onNavigateToRightEdge,
            onNavigateToBottomEdge = onNavigateToBottomEdge,
            onNavigateToExpandPanel = onNavigateToExpandPanel,
        )
    }

}

@Composable
private fun GestureSettingsContent(
    modifier: Modifier = Modifier,
    uiState: GestureSettingsUiState,
    settings: GestureSettingsState,
    viewModel: GestureSettingsViewModel,
    windowSizeClass: WindowSizeClass,
    activity: Activity?,
    notificationPermissionLauncher: androidx.activity.result.ActivityResultLauncher<String>,
    onNavigateToSettings: () -> Unit,
    onNavigateToBlacklist: () -> Unit = {},
    onNavigateToLaunchBlock: () -> Unit = {},
    onNavigateToBackTap: () -> Unit = {},
    onNavigateToLeftEdge: () -> Unit = {},
    onNavigateToRightEdge: () -> Unit = {},
    onNavigateToBottomEdge: () -> Unit = {},
    onNavigateToExpandPanel: () -> Unit = {},
) {
    val context = LocalContext.current
    // 判断是否使用双列布局：横屏或大屏幕设备
    val useTwoPaneLayout = windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)

    if (useTwoPaneLayout) {
        // 双列布局：左侧开关，右侧手势设置
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            // 左侧列：警告卡片、权限卡片、开关组件
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                GestureSettingsSwitchesColumn(
                    uiState = uiState,
                    settings = settings,
                    viewModel = viewModel,
                    activity = activity,
                    notificationPermissionLauncher = notificationPermissionLauncher
                )

            }

            // 右侧列：手势设置折叠组件
            AnimatedVisibility(
                visible = settings.gestureEnabled,
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                ) {
                    GestureConfigSummaryCard(
                        settings = settings,
                        onLeftClick = onNavigateToLeftEdge,
                        onRightClick = onNavigateToRightEdge,
                        onBottomClick = onNavigateToBottomEdge
                    )

                    AdvancedGestureCard(
                        backTapEnabled = settings.backTapEnabled,
                        backTapDescription = buildBackTapDescription(settings),
                        onClick = onNavigateToBackTap
                    )

                    TriggerAreaSettingsCard(
                        hideOverlay = settings.hideOverlay,
                        hideFromRecents = settings.hideFromRecents,
                        avoidKeyboardOverlap = settings.avoidKeyboardOverlap,
                        vibrationEnabled = settings.vibrationEnabled,
                        vibrationMode = VibrationMode.from(settings.vibrationMode),
                        vibrationStrength = settings.vibrationStrength,
                        onVibrationModeChange = viewModel::setVibrationMode,
                        onVibrationStrengthChange = viewModel::setVibrationStrength,
                        doubleSwipeEnabled = settings.doubleSwipeEnabled,
                        swipeThenHold = settings.swipeThenHold,
                        onHideOverlayChange = viewModel::setHideOverlay,
                        onHideFromRecentsChange = viewModel::setHideFromRecents,
                        onAvoidKeyboardOverlapChange = viewModel::setAvoidKeyboardOverlap,
                        onVibrationEnabledChange = viewModel::setVibrationEnabled,
                        onDoubleSwipeEnabledChange = viewModel::setDoubleSwipeEnabled,
                        onSwipeThenHoldChange = viewModel::setSwipeThenHold,
                    )

                    ThresholdSettingsCard(settings = settings, viewModel = viewModel)

                    MoreGridCard(
                        onSettings = onNavigateToSettings,
                        onBlacklist = onNavigateToBlacklist,
                        onLaunchBlock = onNavigateToLaunchBlock,
                        onExpandPanel = onNavigateToExpandPanel
                    )
                }
            }
        }
    } else {
        // 单列布局：原始垂直布局
        Column(
            modifier = modifier.verticalScroll(rememberScrollState())
        ) {
            GestureSettingsSwitchesColumn(
                uiState = uiState,
                settings = settings,
                viewModel = viewModel,
                activity = activity,
                notificationPermissionLauncher = notificationPermissionLauncher
            )

            AnimatedVisibility(visible = settings.gestureEnabled) {
                GestureConfigSummaryCard(
                    settings = settings,
                    onLeftClick = onNavigateToLeftEdge,
                    onRightClick = onNavigateToRightEdge,
                    onBottomClick = onNavigateToBottomEdge
                )
            }

            AnimatedVisibility(visible = settings.gestureEnabled) {
                AdvancedGestureCard(
                    backTapEnabled = settings.backTapEnabled,
                    backTapDescription = buildBackTapDescription(settings),
                    onClick = onNavigateToBackTap
                )
            }

            AnimatedVisibility(visible = settings.gestureEnabled) {
                TriggerAreaSettingsCard(
                    hideOverlay = settings.hideOverlay,
                    hideFromRecents = settings.hideFromRecents,
                    avoidKeyboardOverlap = settings.avoidKeyboardOverlap,
                    vibrationEnabled = settings.vibrationEnabled,
                    vibrationMode = VibrationMode.from(settings.vibrationMode),
                    vibrationStrength = settings.vibrationStrength,
                    onVibrationModeChange = viewModel::setVibrationMode,
                    onVibrationStrengthChange = viewModel::setVibrationStrength,
                    doubleSwipeEnabled = settings.doubleSwipeEnabled,
                    swipeThenHold = settings.swipeThenHold,
                    onHideOverlayChange = viewModel::setHideOverlay,
                    onHideFromRecentsChange = viewModel::setHideFromRecents,
                    onAvoidKeyboardOverlapChange = viewModel::setAvoidKeyboardOverlap,
                    onVibrationEnabledChange = viewModel::setVibrationEnabled,
                    onDoubleSwipeEnabledChange = viewModel::setDoubleSwipeEnabled,
                    onSwipeThenHoldChange = viewModel::setSwipeThenHold,
                )
            }

            // 【EG-FEATURE 5.2.2-16】独立 AnimatedVisibility：content 不线性排列多个直接子项，
            // 两张 fillMaxWidth() 卡片塞进同一块会层叠（5.2.2-15 修过的布局 bug）
            AnimatedVisibility(visible = settings.gestureEnabled) {
                ThresholdSettingsCard(settings = settings, viewModel = viewModel)
            }

            AnimatedVisibility(visible = settings.gestureEnabled) {
                MoreGridCard(
                    onSettings = onNavigateToSettings,
                    onBlacklist = onNavigateToBlacklist,
                    onLaunchBlock = onNavigateToLaunchBlock,
                    onExpandPanel = onNavigateToExpandPanel
                )
            }
        }
    }
}

@Composable
private fun GestureSettingsSwitchesColumn(
    uiState: GestureSettingsUiState,
    settings: GestureSettingsState,
    viewModel: GestureSettingsViewModel,
    activity: Activity?,
    notificationPermissionLauncher: androidx.activity.result.ActivityResultLauncher<String>
) {
    val context = LocalContext.current
    val stats by GestureStatsManager.stats.collectAsStateWithLifecycle()
    val statsPeriod by GestureStatsManager.period.collectAsStateWithLifecycle()
    // 手势配置数仅在设置变化时重新统计，避免每次重组全量遍历
    val totalGestureCount = remember(settings) { countNonNoneGestures(settings) }
    var showStatsPeriodDialog by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    // 统计周期选择对话框
    if (showStatsPeriodDialog) {
        StatsPeriodSelectionDialog(
            currentPeriod = statsPeriod,
            onDismiss = { showStatsPeriodDialog = false },
            onPeriodSelected = { period ->
                coroutineScope.launch {
                    GestureStatsManager.setPeriod(context, period)
                }
                showStatsPeriodDialog = false
            }
        )
    }

    // 启动服务状态卡片
    Text(
        text = stringResource(R.string.gesture_service_title),
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.2.sp
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 10.dp)
    )
    ServiceStatusCard(
        enabled = settings.gestureEnabled,
        isAccessibilityEnabled = uiState.isAccessibilityEnabled,
        totalSegments = settings.leftSegmentCount + settings.rightSegmentCount + settings.bottomSegmentCount,
        totalGestures = totalGestureCount,
        stats = stats,
        statsPeriod = statsPeriod,
        onToggleService = { enable ->
            if (enable && !uiState.isAccessibilityEnabled) {
                // 【EG-FEATURE 5.3.0-18】先跳转、后开监控：
                // 原先先开 500ms 轮询，监控首帧若判为已授权会立刻把刚打开的设置页抢回前台
                val opened = openAccessibilitySettings(context)
                if (opened && activity != null) {
                    viewModel.startPermissionMonitor(PermissionType.ACCESSIBILITY, activity)
                }
                return@ServiceStatusCard
            }
            viewModel.setGestureEnabled(enable)
            if (enable) {
                EdgeGestureAccessibilityService.startGesture(context)
            } else {
                EdgeGestureAccessibilityService.stopGesture(context)
            }
        },
        onLongPressStats = { showStatsPeriodDialog = true }
    )

    // 权限状态分组卡片（全部授权后自动隐藏）
    AnimatedVisibility(
        visible = !uiState.isAccessibilityEnabled || !uiState.allPermissionsGranted,
        enter = expandVertically(),
        exit = shrinkVertically()
    ) {
        Column {
            Text(
                text = stringResource(R.string.permission_status_title),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.2.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 20.dp, bottom = 10.dp)
            )

            PermissionGroupCard(
            modifier = Modifier.padding(vertical = 4.dp)
        ) {
        // 无障碍权限
        PermissionCard(
            title = stringResource(R.string.permission_accessibility_title),
            description = stringResource(R.string.permission_accessibility_desc),
            granted = uiState.isAccessibilityEnabled,
            onRequest = {
                val opened = openAccessibilitySettings(context)
                if (opened && activity != null) {
                    viewModel.startPermissionMonitor(PermissionType.ACCESSIBILITY, activity)
                }
            },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Security,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        )
        PermissionCard(
            title = stringResource(R.string.permission_overlay_title),
            description = stringResource(R.string.permission_overlay_desc),
            granted = uiState.overlayGranted,
            onRequest = {
                val opened = openSystemSettings(
                    context,
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        "package:${context.packageName}".toUri()
                    )
                )
                if (opened && activity != null) {
                    viewModel.startPermissionMonitor(PermissionType.OVERLAY, activity)
                }
            },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.PictureInPicture,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        )
        PermissionCard(
            title = stringResource(R.string.permission_notification_title),
            description = stringResource(R.string.permission_notification_desc),
            granted = uiState.notificationGranted,
            onRequest = {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        )
        PermissionCard(
            title = stringResource(R.string.permission_battery_title),
            description = stringResource(R.string.permission_battery_desc),
            granted = uiState.batteryOptimized,
            onRequest = {
                // 【EG-FEATURE 5.3.0-18】主用系统「电池优化」设置页，
                // 不再是直接弹请求白名单对话框
                val opened = openBatteryOptimizationSettings(context)
                if (opened && activity != null) {
                    viewModel.startPermissionMonitor(PermissionType.BATTERY_OPTIMIZATION, activity)
                }
            },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.BatteryFull,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        )
        PermissionCard(
            title = stringResource(R.string.permission_query_packages_title),
            description = stringResource(R.string.permission_query_packages_desc),
            granted = uiState.queryAllPackagesGranted,
            onRequest = {
                val opened = openSystemSettings(
                    context,
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        "package:${context.packageName}".toUri()
                    )
                )
                if (opened && activity != null) {
                    viewModel.startPermissionMonitor(PermissionType.QUERY_ALL_PACKAGES, activity)
                }
            },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Android,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        )
        }

        Spacer(modifier = Modifier.height(8.dp))
        }
    }

}

@Composable
private fun EdgeGestureHeader(
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Layers,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "EdgeGesture",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        IconButton(onClick = onNavigateToSettings) {
            Icon(
                imageVector = Icons.Outlined.Settings,
                contentDescription = stringResource(R.string.settings_title),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * 统计所有非 NONE 的手势动作总数
 */
private fun countNonNoneGestures(settings: GestureSettingsState): Int {
    var count = 0
    // 左侧第1段
    with(settings.leftEdge) {
        if (swipeRight != GestureAction.NONE) count++
        if (swipeRightLong != GestureAction.NONE) count++
        if (swipeUp != GestureAction.NONE) count++
        if (swipeUpLong != GestureAction.NONE) count++
        if (swipeDown != GestureAction.NONE) count++
        if (swipeDownLong != GestureAction.NONE) count++
        if (tap != GestureAction.NONE) count++
        if (doubleTap != GestureAction.NONE) count++
        if (longPress != GestureAction.NONE) count++
        if (reversalFirst != GestureAction.NONE) count++
        if (reversalSecond != GestureAction.NONE) count++
    }
    // 左侧第2段
    if (settings.leftSegmentCount >= 2) {
        with(settings.leftEdgeSegment2) {
            if (swipeRight != GestureAction.NONE) count++
            if (swipeRightLong != GestureAction.NONE) count++
            if (swipeUp != GestureAction.NONE) count++
            if (swipeUpLong != GestureAction.NONE) count++
            if (swipeDown != GestureAction.NONE) count++
            if (swipeDownLong != GestureAction.NONE) count++
            if (tap != GestureAction.NONE) count++
            if (doubleTap != GestureAction.NONE) count++
            if (longPress != GestureAction.NONE) count++
            if (reversalFirst != GestureAction.NONE) count++
            if (reversalSecond != GestureAction.NONE) count++
        }
    }
    // 左侧第3段
    if (settings.leftSegmentCount >= 3) {
        with(settings.leftEdgeSegment3) {
            if (swipeRight != GestureAction.NONE) count++
            if (swipeRightLong != GestureAction.NONE) count++
            if (swipeUp != GestureAction.NONE) count++
            if (swipeUpLong != GestureAction.NONE) count++
            if (swipeDown != GestureAction.NONE) count++
            if (swipeDownLong != GestureAction.NONE) count++
            if (tap != GestureAction.NONE) count++
            if (doubleTap != GestureAction.NONE) count++
            if (longPress != GestureAction.NONE) count++
            if (reversalFirst != GestureAction.NONE) count++
            if (reversalSecond != GestureAction.NONE) count++
        }
    }
    // 右侧第1段
    with(settings.rightEdge) {
        if (swipeLeft != GestureAction.NONE) count++
        if (swipeLeftLong != GestureAction.NONE) count++
        if (swipeUp != GestureAction.NONE) count++
        if (swipeUpLong != GestureAction.NONE) count++
        if (swipeDown != GestureAction.NONE) count++
        if (swipeDownLong != GestureAction.NONE) count++
        if (tap != GestureAction.NONE) count++
        if (doubleTap != GestureAction.NONE) count++
        if (longPress != GestureAction.NONE) count++
        if (reversalFirst != GestureAction.NONE) count++
        if (reversalSecond != GestureAction.NONE) count++
    }
    // 右侧第2段
    if (settings.rightSegmentCount >= 2) {
        with(settings.rightEdgeSegment2) {
            if (swipeLeft != GestureAction.NONE) count++
            if (swipeLeftLong != GestureAction.NONE) count++
            if (swipeUp != GestureAction.NONE) count++
            if (swipeUpLong != GestureAction.NONE) count++
            if (swipeDown != GestureAction.NONE) count++
            if (swipeDownLong != GestureAction.NONE) count++
            if (tap != GestureAction.NONE) count++
            if (doubleTap != GestureAction.NONE) count++
            if (longPress != GestureAction.NONE) count++
            if (reversalFirst != GestureAction.NONE) count++
            if (reversalSecond != GestureAction.NONE) count++
        }
    }
    // 右侧第3段
    if (settings.rightSegmentCount >= 3) {
        with(settings.rightEdgeSegment3) {
            if (swipeLeft != GestureAction.NONE) count++
            if (swipeLeftLong != GestureAction.NONE) count++
            if (swipeUp != GestureAction.NONE) count++
            if (swipeUpLong != GestureAction.NONE) count++
            if (swipeDown != GestureAction.NONE) count++
            if (swipeDownLong != GestureAction.NONE) count++
            if (tap != GestureAction.NONE) count++
            if (doubleTap != GestureAction.NONE) count++
            if (longPress != GestureAction.NONE) count++
            if (reversalFirst != GestureAction.NONE) count++
            if (reversalSecond != GestureAction.NONE) count++
        }
    }
    // 底部第1段
    with(settings.bottomEdge) {
        if (swipeUp != GestureAction.NONE) count++
        if (swipeUpLong != GestureAction.NONE) count++
        if (swipeLeft != GestureAction.NONE) count++
        if (swipeLeftLong != GestureAction.NONE) count++
        if (swipeRight != GestureAction.NONE) count++
        if (swipeRightLong != GestureAction.NONE) count++
        if (tap != GestureAction.NONE) count++
        if (doubleTap != GestureAction.NONE) count++
        if (longPress != GestureAction.NONE) count++
        if (reversalFirst != GestureAction.NONE) count++
        if (reversalSecond != GestureAction.NONE) count++
    }
    // 底部第2段
    if (settings.bottomSegmentCount >= 2) {
        with(settings.bottomEdgeSegment2) {
            if (swipeUp != GestureAction.NONE) count++
            if (swipeUpLong != GestureAction.NONE) count++
            if (swipeLeft != GestureAction.NONE) count++
            if (swipeLeftLong != GestureAction.NONE) count++
            if (swipeRight != GestureAction.NONE) count++
            if (swipeRightLong != GestureAction.NONE) count++
            if (tap != GestureAction.NONE) count++
            if (doubleTap != GestureAction.NONE) count++
            if (longPress != GestureAction.NONE) count++
            if (reversalFirst != GestureAction.NONE) count++
            if (reversalSecond != GestureAction.NONE) count++
        }
    }
    // 底部第3段
    if (settings.bottomSegmentCount >= 3) {
        with(settings.bottomEdgeSegment3) {
            if (swipeUp != GestureAction.NONE) count++
            if (swipeUpLong != GestureAction.NONE) count++
            if (swipeLeft != GestureAction.NONE) count++
            if (swipeLeftLong != GestureAction.NONE) count++
            if (swipeRight != GestureAction.NONE) count++
            if (swipeRightLong != GestureAction.NONE) count++
            if (tap != GestureAction.NONE) count++
            if (doubleTap != GestureAction.NONE) count++
            if (longPress != GestureAction.NONE) count++
            if (reversalFirst != GestureAction.NONE) count++
            if (reversalSecond != GestureAction.NONE) count++
        }
    }
    return count
}

/**
 * 【EG-FEATURE 5.3.0-18】统一打开系统设置页。
 *
 * 部分国产 ROM 缺少标准 Action 对应的 Activity，或限制直接拉起设置页；
 * 逐个尝试候选页，全部失败再落到「应用详情」，避免点击「去授权」无反应或崩溃。
 * 统一补 FLAG_ACTIVITY_NEW_TASK，兼容非 Activity 的 Context。
 */
private fun openSystemSettings(context: Context, vararg intents: Intent): Boolean {
    for (candidate in intents) {
        try {
            context.startActivity(Intent(candidate).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return true
        } catch (e: ActivityNotFoundException) {
            // 该 ROM 没有这个页面，尝试下一个候选
        } catch (e: SecurityException) {
            // 该 ROM 限制直接拉起此页面，尝试下一个候选
        }
    }
    return try {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                .setData("package:${context.packageName}".toUri())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        true
    } catch (e: Exception) {
        false
    }
}

/** 系统「无障碍」授权页；带系统设置首页回落。 */
private fun openAccessibilitySettings(context: Context): Boolean =
    openSystemSettings(
        context,
        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
        Intent(Settings.ACTION_SETTINGS)
    )

/** 系统「电池优化」设置页；部分 ROM 只支持直接请求白名单，作为二级回落。 */
private fun openBatteryOptimizationSettings(context: Context): Boolean =
    openSystemSettings(
        context,
        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
            .setData("package:${context.packageName}".toUri())
    )

/**
 * 启动服务状态卡片
 * 匹配新版 UI 设计：状态标题 + 圆点指示器 + 按钮 + 统计信息
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ServiceStatusCard(
    enabled: Boolean,
    isAccessibilityEnabled: Boolean,
    totalSegments: Int,
    totalGestures: Int,
    stats: GestureStats,
    statsPeriod: StatsPeriod,
    onToggleService: (Boolean) -> Unit,
    onLongPressStats: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 8.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            // 状态标题 + 圆点指示器 + 运行时长
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (enabled) stringResource(R.string.gesture_service_running)
                           else stringResource(R.string.gesture_service_stopped),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Light,
                        letterSpacing = 2.sp
                    ),
                    color = if (enabled) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                )
                // 状态圆点
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(
                            color = if (enabled) Color(0xFF3FB950)
                                    else MaterialTheme.colorScheme.error,
                            shape = RoundedCornerShape(50)
                        )
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // 副标题
            Text(
                text = stringResource(R.string.gesture_service_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(20.dp))

            // 启动/停止 按钮
            Button(
                onClick = { onToggleService(!enabled) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (enabled) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.primary,
                    contentColor = if (enabled) MaterialTheme.colorScheme.onError
                                   else MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(
                    imageVector = if (enabled) Icons.Default.Stop else Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (enabled) stringResource(R.string.gesture_service_stop)
                           else stringResource(R.string.gesture_service_start),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 统计信息网格（含长按切换周期）
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        // onClick 为空实现仅为支撑长按手势，单击本身无实际作用
                        onClick = {},
                        onLongClick = onLongPressStats
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    // 段数统计
                    StatItem(
                        icon = {
                            Box(
                                modifier = Modifier.size(20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp, 20.dp)
                                        .border(
                                            1.5.dp,
                                            MaterialTheme.colorScheme.onSurfaceVariant,
                                            RoundedCornerShape(3.dp)
                                        )
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterStart)
                                            .size(2.dp, 10.dp)
                                            .background(
                                                MaterialTheme.colorScheme.primary,
                                                RoundedCornerShape(1.dp)
                                            )
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterEnd)
                                            .size(2.dp, 10.dp)
                                            .background(
                                                MaterialTheme.colorScheme.primary,
                                                RoundedCornerShape(1.dp)
                                            )
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .size(8.dp, 2.dp)
                                            .background(
                                                MaterialTheme.colorScheme.primary,
                                                RoundedCornerShape(1.dp)
                                            )
                                    )
                                }
                            }
                        },
                        value = totalSegments.toString(),
                        label = stringResource(R.string.edge_segment_count)
                    )

                    // 手势配置数统计
                    StatItem(
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.SwipeUp,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        value = totalGestures.toString(),
                        label = stringResource(R.string.gesture_count_label)
                    )

                    // 统计周期手势次数
                    StatItem(
                        icon = {
                            Icon(
                                imageVector = Icons.Filled.DataUsage,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        value = stats.gestureCount.toString(),
                        label = stringResource(R.string.stats_gesture_count)
                    )

                    // 统计周期拦截次数
                    StatItem(
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.Dangerous,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        value = stats.blockCount.toString(),
                        label = stringResource(R.string.stats_block_count)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // 周期指示器（可点击切换）
                Text(
                    text = stringResource(
                        R.string.stats_period_hint
                    ) + stringResource(
                        when (statsPeriod) {
                            StatsPeriod.DAY_1 -> R.string.stats_period_1d
                            StatsPeriod.DAY_7 -> R.string.stats_period_7d
                            StatsPeriod.DAY_30 -> R.string.stats_period_30d
                        }
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }
        }
        }
    }
}

/**
 * 手势波浪图标 - 匹配新版 UI 设计
 * SVG: circle(cx=4,cy=12,r=2) + cubic bezier wave
 */
@Composable
private fun GestureWaveIcon(
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Canvas(modifier = modifier.size(20.dp)) {
        val w = size.width
        val h = size.height
        val strokeWidth = 1.8.dp.toPx()
        val halfH = h / 2f

        // 左侧圆点
        drawCircle(
            color = tint,
            radius = 2.dp.toPx(),
            center = Offset(5.dp.toPx(), halfH)
        )

        // 波浪路径 (cubic bezier)
        val path = Path().apply {
            val startX = 9.dp.toPx()
            val cp1x = 9.dp.toPx() + 2.dp.toPx()
            val cp2x = 9.dp.toPx() + 6.dp.toPx()
            val endX = 9.dp.toPx() + 8.dp.toPx()
            val amplitude = 6.dp.toPx()

            moveTo(startX, halfH)
            cubicTo(
                cp1x, halfH - amplitude,
                cp2x, halfH - amplitude,
                endX, halfH
            )
            // 第二段波浪 (smooth cubic)
            val cp3x = endX + 6.dp.toPx()
            val endX2 = endX + 8.dp.toPx()
            cubicTo(
                cp3x, halfH + amplitude,
                cp3x, halfH + amplitude,
                endX2, halfH
            )
        }

        drawPath(
            path = path,
            color = tint,
            style = Stroke(
                width = strokeWidth,
                cap = StrokeCap.Round
            )
        )
    }
}

@Composable
private fun StatItem(
    icon: @Composable () -> Unit,
    value: String,
    label: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        icon()
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.SemiBold
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * 构建背面双击摘要描述文字
 */
@Composable
private fun buildBackTapDescription(settings: GestureSettingsState): String {
    if (!settings.backTapEnabled) {
        return stringResource(R.string.back_tap_summary_no_action, settings.backTapSensitivity, settings.backTapRange)
    }
    val actionName = getActionDisplayName(settings.backTapAction)
    return stringResource(R.string.back_tap_summary_with_action, settings.backTapSensitivity, settings.backTapRange, actionName)
}

@Composable
private fun GestureConfigSummaryCard(
    settings: GestureSettingsState,
    modifier: Modifier = Modifier,
    onLeftClick: (() -> Unit)? = null,
    onRightClick: (() -> Unit)? = null,
    onBottomClick: (() -> Unit)? = null
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.gesture_config_section_title),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, top = 20.dp, bottom = 10.dp)
        )

        SummaryCard(
            icon = {
                val accent = MaterialTheme.colorScheme.primary
                val outline = MaterialTheme.colorScheme.outlineVariant
                val phoneBg = MaterialTheme.colorScheme.surface
                Canvas(modifier = Modifier.size(width = 26.dp, height = 42.dp)) {
                    val pw = size.width * 0.82f
                    val ph = size.height * 0.85f
                    val px = (size.width - pw) / 2f
                    val py = (size.height - ph) / 2f
                    val cr = 3.dp.toPx()
                    // phone background fill
                    drawRoundRect(
                        color = phoneBg,
                        topLeft = Offset(px, py),
                        size = Size(pw, ph),
                        cornerRadius = CornerRadius(cr)
                    )
                    // phone outline border
                    drawRoundRect(
                        color = outline,
                        topLeft = Offset(px, py),
                        size = Size(pw, ph),
                        cornerRadius = CornerRadius(cr),
                        style = Stroke(2.dp.toPx())
                    )
                    // left edge zone: 3px wide, 50% height, at 25% from top
                    val edgeW = 3.dp.toPx()
                    val edgeH = ph * 0.5f
                    val edgeTop = py + ph * 0.25f
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(px + 1.dp.toPx(), edgeTop),
                        size = Size(edgeW, edgeH),
                        cornerRadius = CornerRadius(1.dp.toPx())
                    )
                }
            },
            title = stringResource(R.string.gesture_config_left),
            onClick = onLeftClick
        )

        SummaryCard(
            icon = {
                val accent = MaterialTheme.colorScheme.primary
                val outline = MaterialTheme.colorScheme.outlineVariant
                val phoneBg = MaterialTheme.colorScheme.surface
                Canvas(modifier = Modifier.size(width = 26.dp, height = 42.dp)) {
                    val pw = size.width * 0.82f
                    val ph = size.height * 0.85f
                    val px = (size.width - pw) / 2f
                    val py = (size.height - ph) / 2f
                    val cr = 3.dp.toPx()
                    drawRoundRect(
                        color = phoneBg,
                        topLeft = Offset(px, py),
                        size = Size(pw, ph),
                        cornerRadius = CornerRadius(cr)
                    )
                    drawRoundRect(
                        color = outline,
                        topLeft = Offset(px, py),
                        size = Size(pw, ph),
                        cornerRadius = CornerRadius(cr),
                        style = Stroke(2.dp.toPx())
                    )
                    // right edge zone: 3px wide, 50% height, at 25% from top
                    val edgeW = 3.dp.toPx()
                    val edgeH = ph * 0.5f
                    val edgeTop = py + ph * 0.25f
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(px + pw - edgeW - 1.dp.toPx(), edgeTop),
                        size = Size(edgeW, edgeH),
                        cornerRadius = CornerRadius(1.dp.toPx())
                    )
                }
            },
            title = stringResource(R.string.gesture_config_right),
            onClick = onRightClick
        )

        SummaryCard(
            icon = {
                val accent = MaterialTheme.colorScheme.primary
                val outline = MaterialTheme.colorScheme.outlineVariant
                val phoneBg = MaterialTheme.colorScheme.surface
                Canvas(modifier = Modifier.size(width = 26.dp, height = 42.dp)) {
                    val pw = size.width * 0.82f
                    val ph = size.height * 0.85f
                    val px = (size.width - pw) / 2f
                    val py = (size.height - ph) / 2f
                    val cr = 3.dp.toPx()
                    drawRoundRect(
                        color = phoneBg,
                        topLeft = Offset(px, py),
                        size = Size(pw, ph),
                        cornerRadius = CornerRadius(cr)
                    )
                    drawRoundRect(
                        color = outline,
                        topLeft = Offset(px, py),
                        size = Size(pw, ph),
                        cornerRadius = CornerRadius(cr),
                        style = Stroke(2.dp.toPx())
                    )
                    // bottom edge zone: 3px tall, 50% width, at 25% from left
                    val edgeH = 3.dp.toPx()
                    val edgeW = pw * 0.5f
                    val edgeLeft = px + pw * 0.25f
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(edgeLeft, py + ph - edgeH - 1.dp.toPx()),
                        size = Size(edgeW, edgeH),
                        cornerRadius = CornerRadius(1.dp.toPx())
                    )
                }
            },
            title = stringResource(R.string.gesture_config_bottom),
            onClick = onBottomClick
        )
    }
}

@Composable
private fun AdvancedGestureCard(
    backTapEnabled: Boolean,
    backTapDescription: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.advanced_gesture_section_title),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, top = 20.dp, bottom = 10.dp)
        )

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .then(
                        if (onClick != null) Modifier.clickable { onClick() }
                        else Modifier
                    ),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                            imageVector = Icons.Outlined.AdsClick,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.advanced_gesture_back_tap_title),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = backTapDescription,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // 状态标签
                    Text(
                        text = if (backTapEnabled) stringResource(R.string.advanced_gesture_back_tap_enabled)
                               else stringResource(R.string.advanced_gesture_back_tap_disabled),
                        fontSize = 11.sp,
                        color = if (backTapEnabled) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .background(
                                color = if (backTapEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                        else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )

                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(
    icon: @Composable () -> Unit,
    title: String,
    onClick: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 4.dp)
                .then(
                    if (onClick != null) Modifier.clickable { onClick() }
                    else Modifier
                ),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier.size(40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    icon()
                }

                Text(
                    text = title,
                    modifier = Modifier.weight(1f),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// 【EG-FEATURE 5.2.2-16】行为参数卡片：三个可调阈值 + 越阈值即触发
@Composable
private fun ThresholdSettingsCard(
    settings: GestureSettingsState,
    viewModel: GestureSettingsViewModel,
    modifier: Modifier = Modifier
) {
    var swipeThreshold by remember(settings.swipeThresholdPx) {
        mutableStateOf(settings.swipeThresholdPx.toFloat())
    }
    var doubleTapTimeout by remember(settings.doubleTapTimeoutMs) {
        mutableStateOf(settings.doubleTapTimeoutMs.toFloat())
    }
    var holdTimeout by remember(settings.holdTimeoutMs) {
        mutableStateOf(settings.holdTimeoutMs.toFloat())
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.feature_threshold_card_title),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, top = 20.dp, bottom = 10.dp)
        )
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(0.95f),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ThresholdSlider(
                        label = stringResource(R.string.feature_swipe_threshold_title),
                        value = swipeThreshold,
                        range = 30f..160f,
                        steps = 25,
                        unit = "px",
                        onValueChange = { swipeThreshold = it },
                        onFinished = { viewModel.setSwipeThresholdPx(swipeThreshold.toInt()) }
                    )
                    ThresholdSlider(
                        label = stringResource(R.string.feature_double_tap_timeout_title),
                        value = doubleTapTimeout,
                        range = 100f..500f,
                        steps = 39,
                        unit = "ms",
                        onValueChange = { doubleTapTimeout = it },
                        onFinished = { viewModel.setDoubleTapTimeoutMs(doubleTapTimeout.toInt()) }
                    )
                    ThresholdSlider(
                        label = stringResource(R.string.feature_hold_timeout_title),
                        value = holdTimeout,
                        range = 100f..600f,
                        steps = 49,
                        unit = "ms",
                        onValueChange = { holdTimeout = it },
                        onFinished = { viewModel.setHoldTimeoutMs(holdTimeout.toInt()) }
                    )
                    GestureSettingsSwitchItem(
                        title = stringResource(R.string.feature_trigger_on_threshold_title),
                        subtitle = stringResource(R.string.feature_trigger_on_threshold_desc),
                        checked = settings.triggerOnThreshold,
                        onCheckedChange = viewModel::setTriggerOnThreshold
                    )
                    Text(
                        text = stringResource(R.string.feature_threshold_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ThresholdSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    unit: String,
    onValueChange: (Float) -> Unit,
    onFinished: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "$label  ${value.toInt()} $unit",
            style = MaterialTheme.typography.bodyLarge
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            steps = steps,
            onValueChangeFinished = onFinished,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun TriggerAreaSettingsCard(
    hideOverlay: Boolean,
    hideFromRecents: Boolean,
    avoidKeyboardOverlap: Boolean,
    vibrationEnabled: Boolean,
    // 【EG-FEATURE 功能层】震动模式与自定义强度
    vibrationMode: VibrationMode,
    vibrationStrength: Int,
    onVibrationModeChange: (VibrationMode) -> Unit,
    onVibrationStrengthChange: (Int) -> Unit,
    doubleSwipeEnabled: Boolean,
    // 【EG-FEATURE 5.2.2-13】全局顺序开关
    swipeThenHold: Boolean,
    onHideOverlayChange: (Boolean) -> Unit,
    onHideFromRecentsChange: (Boolean) -> Unit,
    onAvoidKeyboardOverlapChange: (Boolean) -> Unit,
    onVibrationEnabledChange: (Boolean) -> Unit,
    onDoubleSwipeEnabledChange: (Boolean) -> Unit,
    onSwipeThenHoldChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.trigger_area_settings_title),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, top = 20.dp, bottom = 10.dp)
        )

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(0.95f),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 隐藏显示
                    GestureSettingsSwitchItem(
                        title = stringResource(R.string.gesture_hide_overlay_title),
                        subtitle = stringResource(R.string.gesture_hide_overlay_desc),
                        checked = hideOverlay,
                        onCheckedChange = onHideOverlayChange
                    )

                    // 隐藏后台
                    GestureSettingsSwitchItem(
                        title = stringResource(R.string.gesture_hide_recents_title),
                    subtitle = stringResource(R.string.gesture_hide_recents_desc),
                    checked = hideFromRecents,
                    onCheckedChange = onHideFromRecentsChange
                )

                // 避免遮挡
                GestureSettingsSwitchItem(
                    title = stringResource(R.string.gesture_avoid_keyboard_overlap_title),
                    subtitle = stringResource(R.string.gesture_avoid_keyboard_overlap_desc),
                    checked = avoidKeyboardOverlap,
                    onCheckedChange = onAvoidKeyboardOverlapChange
                )

                // 震动反馈（【EG-FEATURE】总开关 + 随系统/自定义 + 强度滑块）
                VibrationFeedbackCard(
                    vibrationEnabled = vibrationEnabled,
                    vibrationMode = vibrationMode,
                    vibrationStrength = vibrationStrength,
                    onEnabledChange = onVibrationEnabledChange,
                    onModeChange = onVibrationModeChange,
                    onStrengthChange = onVibrationStrengthChange
                )

                // 二次滑动
                GestureSettingsSwitchItem(
                    title = stringResource(R.string.gesture_double_swipe_title),
                    subtitle = stringResource(R.string.gesture_double_swipe_desc),
                    checked = doubleSwipeEnabled,
                    onCheckedChange = onDoubleSwipeEnabledChange
                )

                // 【EG-FEATURE 5.2.2-13】长按与滑动的先后次序（全局）
                GestureSettingsSwitchItem(
                    title = stringResource(R.string.gesture_swipe_then_hold_title),
                    subtitle = stringResource(R.string.gesture_swipe_then_hold_desc),
                    checked = swipeThenHold,
                    onCheckedChange = onSwipeThenHoldChange
                )
            }
        }
    }
    }
}

@Composable
private fun MoreGridCard(
    modifier: Modifier = Modifier,
    onExpandPanel: (() -> Unit)? = null,
    onBlacklist: (() -> Unit)? = null,
    onLaunchBlock: (() -> Unit)? = null,
    onSettings: (() -> Unit)? = null
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.more_section_title),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, top = 20.dp, bottom = 10.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MoreGridItem(
                icon = {
                    Icon(
                        imageVector = Icons.Filled.GridView,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                label = stringResource(R.string.more_expand_panel),
                onClick = onExpandPanel,
                modifier = Modifier.weight(1f)
            )

            MoreGridItem(
                icon = {
                    Icon(
                        imageVector = Icons.Filled.Block,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                label = stringResource(R.string.more_blacklist),
                onClick = onBlacklist,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MoreGridItem(
                icon = {
                    Icon(
                        imageVector = Icons.Filled.Security,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                label = stringResource(R.string.more_launch_block),
                onClick = onLaunchBlock,
                modifier = Modifier.weight(1f)
            )

            MoreGridItem(
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                label = stringResource(R.string.more_settings),
                onClick = onSettings,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun MoreGridItem(
    icon: @Composable () -> Unit,
    label: String,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp)
            )
            .then(
                if (onClick != null) Modifier.clickable { onClick() }
                else Modifier
            )
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        icon()
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

const val REQUEST_OVERLAY = 1001

// 统计周期选择对话框
@Composable
private fun StatsPeriodSelectionDialog(
    currentPeriod: StatsPeriod,
    onDismiss: () -> Unit,
    onPeriodSelected: (StatsPeriod) -> Unit
) {
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.stats_period_title),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                StatsPeriod.entries.forEach { period ->
                    val isSelected = currentPeriod == period
                    Text(
                        text = stringResource(
                            when (period) {
                                StatsPeriod.DAY_1 -> R.string.stats_period_1d
                                StatsPeriod.DAY_7 -> R.string.stats_period_7d
                                StatsPeriod.DAY_30 -> R.string.stats_period_30d
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                when {
                                    isSelected && isDarkTheme -> MaterialTheme.colorScheme.primaryContainer
                                    isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                    else -> MaterialTheme.colorScheme.surface
                                }
                            )
                            .clickable { onPeriodSelected(period) }
                            .padding(vertical = 14.dp),
                        textAlign = TextAlign.Center,
                        color = when {
                            isSelected && isDarkTheme -> MaterialTheme.colorScheme.onPrimaryContainer
                            isSelected -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        },
        confirmButton = {}
    )
}
