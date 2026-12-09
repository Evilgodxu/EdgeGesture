package com.edgegesture.evilgodxu.screens.gesture

import android.Manifest
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.edgegesture.evilgodxu.data.permission.PermissionType
import com.edgegesture.evilgodxu.screens.gesture.assembly.GestureSettingsAssembly
import com.edgegesture.evilgodxu.screens.gesture.component.header.GestureSettingsHeader
import com.edgegesture.evilgodxu.screens.gesture.service.EdgeGestureAccessibilityService
import com.edgegesture.evilgodxu.ui.adaptive.currentWindowSizeClass
import com.edgegesture.evilgodxu.utils.localization.findActivity

// 页面入口：只做状态连接、权限判定与副作用，布局交给组装器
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
    onNavigateToFeatureSettings: () -> Unit = {},
    viewModel: GestureSettingsViewModel = viewModel(),
) {
    val context = LocalContext.current
    val activity = context.findActivity()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val statsPeriod by viewModel.statsPeriod.collectAsStateWithLifecycle()
    val settings = uiState.settings
    val lifecycleOwner = LocalLifecycleOwner.current
    val windowSizeClass = currentWindowSizeClass()

    if (uiState.isLoading) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
        return
    }

    // 通知权限申请 launcher
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { isGranted ->
        viewModel.setNotificationGranted(isGranted)
    }

    // 监听生命周期，用户从系统设置返回时刷新权限状态
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshAccessibilityState()
                viewModel.refreshPermissions()
                viewModel.stopPermissionMonitor()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.stopPermissionMonitor()
        }
    }

    Scaffold(
        topBar = {
            GestureSettingsHeader(onNavigateToSettings = onNavigateToSettings)
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        GestureSettingsAssembly(
            uiState = uiState,
            settings = settings,
            stats = stats,
            statsPeriod = statsPeriod,
            windowSizeClass = windowSizeClass,
            onStatsPeriodSelected = viewModel::setStatsPeriod,
            onToggleService = { enable ->
                if (enable && !uiState.isAccessibilityEnabled) {
                    // 未授权无障碍：跳转系统设置并开始监控授权结果
                    activity?.let { viewModel.startPermissionMonitor(PermissionType.ACCESSIBILITY, it) }
                    context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                } else {
                    viewModel.setGestureEnabled(enable)
                    if (enable) {
                        EdgeGestureAccessibilityService.startGesture(context)
                    } else {
                        EdgeGestureAccessibilityService.stopGesture(context)
                    }
                }
            },
            onRequestAccessibility = {
                activity?.let { viewModel.startPermissionMonitor(PermissionType.ACCESSIBILITY, it) }
                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            },
            onRequestOverlay = {
                activity?.let {
                    viewModel.startPermissionMonitor(PermissionType.OVERLAY, it)
                    it.startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            "package:${context.packageName}".toUri(),
                        ),
                    )
                }
            },
            onRequestNotification = {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            },
            onRequestBattery = {
                // 【EG-FEATURE 5.3.0-18 口径】主用系统「电池优化」列表页；
                // 部分 ROM 只支持直接请求白名单，作为二级回落。
                // 统一 context.startActivity + NEW_TASK，且权限监控必须在跳转之后启动。
                val primary = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                val fallback = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                    .setData("package:${context.packageName}".toUri())
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                val opened = try {
                    context.startActivity(primary)
                    true
                } catch (e: Exception) {
                    try {
                        context.startActivity(fallback)
                        true
                    } catch (e2: Exception) {
                        false
                    }
                }
                if (opened) {
                    activity?.let { viewModel.startPermissionMonitor(PermissionType.BATTERY_OPTIMIZATION, it) }
                }
            },
            onRequestQueryPackages = {
                activity?.let {
                    viewModel.startPermissionMonitor(PermissionType.QUERY_ALL_PACKAGES, it)
                    it.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = "package:${context.packageName}".toUri()
                        },
                    )
                }
            },
            onNavigateToSettings = onNavigateToSettings,
            onNavigateToBlacklist = onNavigateToBlacklist,
            onNavigateToLaunchBlock = onNavigateToLaunchBlock,
            onNavigateToBackTap = onNavigateToBackTap,
            onNavigateToLeftEdge = onNavigateToLeftEdge,
            onNavigateToRightEdge = onNavigateToRightEdge,
            onNavigateToBottomEdge = onNavigateToBottomEdge,
            onNavigateToExpandPanel = onNavigateToExpandPanel,
            onNavigateToFeatureSettings = onNavigateToFeatureSettings,
            onHideOverlayChange = viewModel::setHideOverlay,
            onHideFromRecentsChange = viewModel::setHideFromRecents,
            onAvoidKeyboardOverlapChange = viewModel::setAvoidKeyboardOverlap,
            onVibrationEnabledChange = viewModel::setVibrationEnabled,
            onDoubleSwipeEnabledChange = viewModel::setDoubleSwipeEnabled,
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(innerPadding)
                .padding(innerPadding),
        )
    }
}
