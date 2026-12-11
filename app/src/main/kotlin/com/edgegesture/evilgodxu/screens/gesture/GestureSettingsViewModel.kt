package com.edgegesture.evilgodxu.screens.gesture

import android.Manifest
import android.app.Activity
import android.app.Application
import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.edgegesture.evilgodxu.data.gesture.BackTapMode
import com.edgegesture.evilgodxu.data.gesture.EdgeAppearance
import com.edgegesture.evilgodxu.data.gesture.GestureAction
import com.edgegesture.evilgodxu.data.gesture.GestureSettingsState
import com.edgegesture.evilgodxu.data.gesture.gestureSettingsFlow
import com.edgegesture.evilgodxu.data.gesture.saveBarBottomMargin
import com.edgegesture.evilgodxu.data.gesture.saveBarColor
import com.edgegesture.evilgodxu.data.gesture.saveBarHeight
import com.edgegesture.evilgodxu.data.gesture.saveBarVisible
import com.edgegesture.evilgodxu.data.gesture.saveBarWidth
import com.edgegesture.evilgodxu.data.gesture.saveDoubleSwipeEnabled
import com.edgegesture.evilgodxu.data.gesture.saveFeedbackSegmentColor
import com.edgegesture.evilgodxu.data.gesture.saveFeedbackEnabled
import com.edgegesture.evilgodxu.data.gesture.saveFeedbackTransparency
import com.edgegesture.evilgodxu.data.gesture.saveFeedbackWidth
import com.edgegesture.evilgodxu.data.gesture.saveSegmentGap
import com.edgegesture.evilgodxu.data.gesture.saveGestureEnabled
import com.edgegesture.evilgodxu.data.gesture.saveAvoidKeyboardOverlap
import com.edgegesture.evilgodxu.data.gesture.saveBackTapAction
import com.edgegesture.evilgodxu.data.gesture.saveBackTapEnabled
import com.edgegesture.evilgodxu.data.gesture.saveBackTapMode
import com.edgegesture.evilgodxu.data.gesture.saveBackTapPauseOnCharging
import com.edgegesture.evilgodxu.data.gesture.saveBackTapRange
import com.edgegesture.evilgodxu.data.gesture.saveBackTapSensitivity
import com.edgegesture.evilgodxu.data.gesture.saveHideFromRecents
import com.edgegesture.evilgodxu.data.gesture.saveHideOverlay
import com.edgegesture.evilgodxu.data.gesture.saveVibrationEnabled
import com.edgegesture.evilgodxu.appContainer
import com.edgegesture.evilgodxu.data.gesture.GestureStats
import com.edgegesture.evilgodxu.data.gesture.StatsPeriod
import com.edgegesture.evilgodxu.data.permission.PermissionMonitor
import com.edgegesture.evilgodxu.data.permission.PermissionType
import com.edgegesture.evilgodxu.log.CrashLogManager
import com.edgegesture.evilgodxu.screens.gesture.service.EdgeGestureAccessibilityService
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// 手势设置页面 ViewModel，管理手势开关、边缘尺寸、手势动作等设置状态
class GestureSettingsViewModel(
    application: Application,
) : AndroidViewModel(application) {

    private val context get() = getApplication<Application>().applicationContext
    private val permissionMonitor = PermissionMonitor(context)

    // 手势统计：数据来自统计仓库，页面只读
    private val statsRepository = context.appContainer.gestureStatsRepository

    val stats: StateFlow<GestureStats> = statsRepository.stats.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = GestureStats(),
    )

    val statsPeriod: StateFlow<StatsPeriod> = statsRepository.period.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StatsPeriod.DAY_1,
    )

    fun setStatsPeriod(period: StatsPeriod) {
        viewModelScope.launch { statsRepository.setPeriod(period) }
    }

    // 独立的无障碍权限状态流，用于实时刷新
    private val _accessibilityEnabledFlow = MutableStateFlow(isAccessibilityServiceEnabled(context))

    // 权限状态流
    private val _permissionsFlow = MutableStateFlow(PermissionsState())

    // 权限监控任务
    private var permissionMonitorJob: Job? = null

    data class PermissionsState(
        val overlayGranted: Boolean = false,
        val notificationGranted: Boolean = false,
        val batteryOptimized: Boolean = false,
        val queryAllPackagesGranted: Boolean = false,
    )

    val uiState: StateFlow<GestureSettingsUiState> = combine(
        context.gestureSettingsFlow(),
        _accessibilityEnabledFlow,
        _permissionsFlow,
    ) { settings, isAccessibilityEnabled, permissions ->
        // 当无障碍权限未启用时，强制手势开关为关闭状态
        // 避免重复安装或权限被撤销后开关状态不一致的问题
        val effectiveGestureEnabled = settings.gestureEnabled && isAccessibilityEnabled
        GestureSettingsUiState(
            isLoading = false,
            settings = settings.copy(gestureEnabled = effectiveGestureEnabled),
            isAccessibilityEnabled = isAccessibilityEnabled,
            overlayGranted = permissions.overlayGranted,
            notificationGranted = permissions.notificationGranted,
            batteryOptimized = permissions.batteryOptimized,
            queryAllPackagesGranted = permissions.queryAllPackagesGranted,
        )
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = GestureSettingsUiState(isLoading = true),
        )

    init {
        refreshPermissions()
    }

    // 开始监控指定权限，授权后自动返回应用
    fun startPermissionMonitor(permissionType: PermissionType, activity: Activity) {
        // 取消之前的监控
        permissionMonitorJob?.cancel()

        permissionMonitorJob = viewModelScope.launch {
            permissionMonitor.monitorPermission(permissionType, intervalMs = 500)
                .collect { granted ->
                    if (granted) {
                        // 权限已授权，刷新状态并返回应用
                        refreshPermissions()
                        // 将应用带回前台
                        bringAppToFront(activity)
                        // 如果是查询应用权限，重置黑名单初始化标志并重新扫描
                        // 以便用完整权限重新初始化黑名单（包含所有系统应用）
                        if (permissionType == PermissionType.QUERY_ALL_PACKAGES) {
                            context.appContainer.appRepository.onQueryPermissionGranted()
                        }
                        permissionMonitorJob?.cancel()
                    }
                }
        }
    }

    // 将应用带回前台
    private fun bringAppToFront(activity: Activity) {
        val intent = activity.packageManager.getLaunchIntentForPackage(activity.packageName)
        intent?.let {
            it.flags = android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    android.content.Intent.FLAG_ACTIVITY_NEW_TASK
            activity.startActivity(it)
        }
    }

    // 停止权限监控
    fun stopPermissionMonitor() {
        permissionMonitorJob?.cancel()
        permissionMonitorJob = null
    }

    // 刷新无障碍服务状态，在从系统设置返回时调用
    fun refreshAccessibilityState() {
        _accessibilityEnabledFlow.value = isAccessibilityServiceEnabled(context)
    }

    // 刷新所有权限状态
    fun refreshPermissions() {
        val overlay = Settings.canDrawOverlays(context)
        val notification = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        val battery = isIgnoringBatteryOptimizations(context)
        val queryAllPackages = hasQueryAllPackagesPermission(context)

        _permissionsFlow.value = PermissionsState(
            overlayGranted = overlay,
            notificationGranted = notification,
            batteryOptimized = battery,
            queryAllPackagesGranted = queryAllPackages,
        )
    }

    // 设置通知权限状态
    fun setNotificationGranted(granted: Boolean) {
        _permissionsFlow.value = _permissionsFlow.value.copy(notificationGranted = granted)
    }

    // 检查是否忽略电池优化
    private fun isIgnoringBatteryOptimizations(ctx: android.content.Context): Boolean {
        val powerManager = ctx.getSystemService(android.content.Context.POWER_SERVICE) as PowerManager
        return powerManager.isIgnoringBatteryOptimizations(ctx.packageName)
    }

    // 检查是否有查询所有应用权限
    private fun hasQueryAllPackagesPermission(ctx: android.content.Context): Boolean {
        return try {
            val pm = ctx.packageManager
            val apps = pm.getInstalledApplications(0)
            apps.isNotEmpty() && apps.any { it.packageName != ctx.packageName }
        } catch (e: Exception) {
            CrashLogManager.logException("GestureSettingsViewModel", "获取已安装应用列表失败", e)
            false
        }
    }

    // 设置手势总开关
    fun setGestureEnabled(enabled: Boolean) {
        viewModelScope.launch {
            context.saveGestureEnabled(enabled)
        }
    }

    // 设置隐藏悬浮窗
    fun setHideOverlay(hide: Boolean) {
        viewModelScope.launch {
            context.saveHideOverlay(hide)
        }
    }

    // 设置隐藏最近任务
    fun setHideFromRecents(hide: Boolean) {
        viewModelScope.launch {
            context.saveHideFromRecents(hide)
        }
    }

    // 设置避免输入法遮挡
    fun setAvoidKeyboardOverlap(enabled: Boolean) {
        viewModelScope.launch {
            context.saveAvoidKeyboardOverlap(enabled)
        }
    }

    // 设置背面双击开关
    fun setBackTapEnabled(enabled: Boolean) {
        viewModelScope.launch {
            context.saveBackTapEnabled(enabled)
        }
    }

    // 设置背面双击灵敏度
    fun setBackTapSensitivity(sensitivity: Int) {
        viewModelScope.launch {
            context.saveBackTapSensitivity(sensitivity)
        }
    }

    // 设置背面双击检测范围
    fun setBackTapRange(range: Int) {
        viewModelScope.launch {
            context.saveBackTapRange(range)
        }
    }

    // 设置背面双击操作
    fun setBackTapAction(action: GestureAction) {
        viewModelScope.launch {
            context.saveBackTapAction(action)
        }
    }

    // 设置背面双击工作模式
    fun setBackTapMode(mode: BackTapMode) {
        viewModelScope.launch {
            context.saveBackTapMode(mode)
        }
    }

    // 设置充电时暂停背面双击
    fun setBackTapPauseOnCharging(pause: Boolean) {
        viewModelScope.launch {
            context.saveBackTapPauseOnCharging(pause)
        }
    }

    // 设置震动反馈开关
    fun setVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            context.saveVibrationEnabled(enabled)
            EdgeGestureAccessibilityService.updateSettings(context)
        }
    }

    // 设置二次滑动开关
    fun setDoubleSwipeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            context.saveDoubleSwipeEnabled(enabled)
        }
    }

    // 触发反馈与小白条的设置：每条事件对应一次落库，颜色与透明度互不覆盖
    fun onEdgeAppearanceEvent(event: EdgeAppearanceEvent) {
        viewModelScope.launch {
            when (event) {
                is EdgeAppearanceEvent.SetFeedbackEnabled ->
                    context.saveFeedbackEnabled(event.enabled)

                is EdgeAppearanceEvent.SetFeedbackWidth -> context.saveFeedbackWidth(event.widthDp)
                is EdgeAppearanceEvent.SetFeedbackSegmentColor ->
                    context.saveFeedbackSegmentColor(event.segmentIndex, event.color)
                is EdgeAppearanceEvent.SetFeedbackTransparency ->
                    context.saveFeedbackTransparency(event.transparency)
                is EdgeAppearanceEvent.SetSegmentGap -> context.saveSegmentGap(event.gapDp)

                is EdgeAppearanceEvent.SetBarVisible -> context.saveBarVisible(event.visible)
                is EdgeAppearanceEvent.SetBarWidth -> context.saveBarWidth(event.widthDp)
                is EdgeAppearanceEvent.SetBarHeight -> context.saveBarHeight(event.heightDp)
                is EdgeAppearanceEvent.SetBarBottomMargin ->
                    context.saveBarBottomMargin(event.marginDp)

                is EdgeAppearanceEvent.SetBarColor -> context.saveBarColor(event.color)
            }
        }
    }

}

// 检查无障碍服务是否已启用
private fun isAccessibilityServiceEnabled(context: android.content.Context): Boolean {
    // 服务实例存活说明无障碍服务正在运行，这是权限已生效的直接证据；
    // 系统设置串在个别机型上可能读取不到或滞后，不能作为唯一判断依据
    if (EdgeGestureAccessibilityService.isAvailable()) return true
    val enabledServices = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
    ) ?: return false
    // 按组件全名精确匹配，避免包名前缀相同的服务被误判
    val expected = ComponentName(
        context,
        EdgeGestureAccessibilityService::class.java
    ).flattenToString()
    return enabledServices.split(':').any { it.equals(expected, ignoreCase = true) }
}
