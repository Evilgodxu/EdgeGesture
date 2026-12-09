package com.edgegesture.evilgodxu.screens.gesture.service

import com.edgegesture.evilgodxu.data.gesture.ExpandPanelPosition
import com.edgegesture.evilgodxu.data.gesture.ExpandPanelAnimationSpeed
import com.edgegesture.evilgodxu.data.gesture.resolvedPanelAnimationSpeed
import com.edgegesture.evilgodxu.data.gesture.resolvedPanelPosition
import kotlinx.coroutines.flow.first

import android.accessibilityservice.AccessibilityService
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import com.edgegesture.evilgodxu.App
import androidx.core.net.toUri
import com.edgegesture.evilgodxu.R
import com.edgegesture.evilgodxu.data.gesture.GestureAction
import com.edgegesture.evilgodxu.data.gesture.GestureSettingsKeys
import com.edgegesture.evilgodxu.data.gesture.GestureSettingsState
import com.edgegesture.evilgodxu.data.gesture.ShortcutLauncher
import com.edgegesture.evilgodxu.data.gesture.expandPanelShortcutsFlow
import com.edgegesture.evilgodxu.data.gesture.notesSettingsFlow
import com.edgegesture.evilgodxu.data.gesture.saveNotesText
import com.edgegesture.evilgodxu.data.gesture.gestureDataStore
import com.edgegesture.evilgodxu.data.gesture.saveExpandPanelShortcut
import com.edgegesture.evilgodxu.data.gesture.saveExpandPanelShortcutFreeform
import com.edgegesture.evilgodxu.data.permission.PermissionMonitor
import com.edgegesture.evilgodxu.data.permission.PermissionType
import com.edgegesture.evilgodxu.data.settings.ThemeMode
import com.edgegesture.evilgodxu.log.CrashLogManager
import com.edgegesture.evilgodxu.screens.gesture.service.expandpanel.ExpandPanelPermissionCallback
import com.edgegesture.evilgodxu.screens.gesture.service.expandpanel.ExpandPanelViewManager
import com.edgegesture.evilgodxu.screens.gesture.service.notes.NotesOverlayViewManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import com.edgegesture.evilgodxu.util.WeChatGuard
import com.edgegesture.evilgodxu.util.FeatureActionGuard

class AccessibilityActionExecutor(
    private val service: AccessibilityService
) : ExpandPanelPermissionCallback {

    // 主题来源是应用级仓库，服务只读装配器需要的流
    private fun themeModeFlow(): Flow<ThemeMode> =
        (service.application as App).container.settingsRepository.settings.map { it.themeMode }
    // 最近使用在前的前台应用历史；只收可启动且未加入切换黑名单的应用，
    // 「上一个应用」按这份历史定位
    private val appHistory = ArrayDeque<String>()
    // 当前前台应用；停留在被过滤的应用（含桌面）或不可识别窗口时为 null
    private var currentApp: String? = null

    // 桌面（含第三方启动器）：作为前台状态参与判定，但不作为切换目标
    private val homePackages: Set<String> by lazy {
        service.packageManager.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
            PackageManager.ResolveInfoFlags.of(0L)
        ).mapNotNull { it.activityInfo?.packageName }.toSet()
    }

    private val appContainer = (service.application as App).container

    private var flashlightOn = false
    private val cameraManager = service.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private val freeformAppLauncher = FreeformAppLauncher(service)

    private var expandPanelViewManager: ExpandPanelViewManager? = null
    // 【5.3.0-27】临时记事簿浮窗（再次触发同一手势即收起）
    private var notesViewManager: NotesOverlayViewManager? = null
    private var pendingExpandPanelShow = false
    // 【5.3.0-22 F3】等待 WRITE_SETTINGS 授权期间复用触发时那一帧的 settings 快照，
    // 授权回来后不必再同步读盘。
    private var pendingPanelSettings: GestureSettingsState? = null
    private val permissionMonitor = PermissionMonitor(service)
    private val executorScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // 等待权限监控任务
    private var writeSettingsMonitorJob: kotlinx.coroutines.Job? = null

    @Volatile private var blacklistSnapshot: Set<String> = emptySet()

    init {
        executorScope.launch {
            (service as Context).gestureDataStore.data
                .map { prefs -> prefs[GestureSettingsKeys.APP_SWITCH_BLACKLIST] ?: emptySet() }
                .collect { blacklistSnapshot = it }
        }
    }

    fun performAction(
        action: GestureAction,
        settings: GestureSettingsState,
        launchAppTarget: String? = null,
        useFreeform: Boolean = false,
        remindMinutes: Int? = null,
        shortcutTarget: String? = null
    ) {
        if (action == GestureAction.NONE) return
        if (WeChatGuard.isProtectedForeground() && WeChatGuard.isUnsafeAction(action.name)) return
        // 【EG-FEATURE】功能层新增动作：受保护应用前台时不覆盖界面 / 不改变窗口状态
        if (WeChatGuard.isProtectedForeground() && FeatureActionGuard.shouldBlock(action.name)) return

        vibrate(settings)
        executorScope.launch { appContainer.gestureStatsRepository.incrementGestureCount() }

        when (action) {
            GestureAction.HOME -> {
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
            }
            GestureAction.RECENT -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS)
            GestureAction.BACK -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
            GestureAction.LAST_APP -> switchToLastApp()
            GestureAction.PREVIOUS_TRACK -> sendMediaKeyEvent(android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            GestureAction.NEXT_TRACK -> sendMediaKeyEvent(android.view.KeyEvent.KEYCODE_MEDIA_NEXT)
            GestureAction.FLASHLIGHT -> toggleFlashlight()
            GestureAction.VOICE_ASSISTANT -> launchVoiceAssistant()
            GestureAction.POWER_MENU -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG)
            GestureAction.LOCK_SCREEN -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
            GestureAction.SCREENSHOT -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
            GestureAction.FREEFORM_MODE -> launchCurrentAppInFreeform()
            GestureAction.EXPAND_PANEL -> showExpandPanel(settings)
            // 【5.3.0-27】临时记事簿：与扩展面板同构的自有浮窗
            GestureAction.NOTES -> showNotes()
            GestureAction.ALIPAY_SCAN -> launchScanAlipay()
            GestureAction.WECHAT_SCAN -> launchScanWechat()
            GestureAction.REMIND -> scheduleReminder(remindMinutes ?: GestureSettingsKeys.DEFAULT_REMIND_MINUTES)
            GestureAction.LAUNCH_APP -> launchAppTarget?.let { launchApp(it, useFreeform) }
            // 【EG-FEATURE】Vivid Action Picker 补齐的 8 个系统动作
            GestureAction.MEDIA_PLAY_PAUSE -> ExtraGestureActions.mediaPlayPause(service)
            GestureAction.NOTIFICATIONS -> ExtraGestureActions.notifications(service)
            GestureAction.QUICK_SETTINGS -> ExtraGestureActions.quickSettings(service)
            GestureAction.TOGGLE_SPLIT_SCREEN -> ExtraGestureActions.toggleSplitScreen(service)
            GestureAction.SHOW_VOLUME_CONTROL -> ExtraGestureActions.showVolumeControl(service)
            GestureAction.TOGGLE_AUTO_ROTATION -> ExtraGestureActions.toggleAutoRotation(service)
            GestureAction.CAMERA -> ExtraGestureActions.camera(service)
            GestureAction.INPUT_METHOD_PICKER -> ExtraGestureActions.inputMethodPicker(service)
            // 【EG-FEATURE】4 路音量分流 + 当前应用信息（微信前台由 FeatureActionGuard 拦下）
            GestureAction.VOICE_CALL_VOLUME -> ExtraGestureActions.voiceCallVolume(service)
            GestureAction.NOTIFICATION_VOLUME -> ExtraGestureActions.notificationVolume(service)
            GestureAction.SYSTEM_VOLUME -> ExtraGestureActions.systemVolume(service)
            GestureAction.MEDIA_VOLUME -> ExtraGestureActions.mediaVolume(service)
            GestureAction.APP_INFO -> ExtraGestureActions.appInfo(service, currentApp)
            // 【EG-FEATURE】通用快捷方式：启动用户在选择器里保存的目标
            GestureAction.SHORTCUT -> launchSelectedShortcut(shortcutTarget)
            GestureAction.NONE -> {}
        }
    }

    // 【EG-FEATURE】通用快捷方式：读取已保存的目标并启动
    private fun launchSelectedShortcut(target: String?) {
        // 【EG-FEATURE 5.2.2-10】目标由 detector 按手势槽位解析后传入；
        // 未传（或旧配置）时回落到 5.2.2-9 及以前的全局键。
        val uri = target?.takeIf { it.isNotBlank() }
            ?: runBlocking { service.gestureDataStore.data.first() }[
                GestureSettingsKeys.SHORTCUT_INTENT_URI
            ].orEmpty()
        when (uri) {
            "" -> Unit
            // 内置入口复用执行器里已验证的实现，新目录文件不含任何受保护包名
            "egbuiltin:wechat_scan" -> launchScanWechat()
            "egbuiltin:alipay_scan" -> launchScanAlipay()
            "egbuiltin:camera" -> ExtraGestureActions.camera(service)
            else -> ShortcutLauncher.launch(service, uri)
        }
    }

    // 【5.3.0-22 F3】扩展面板显示位置 / 偏移 / 动画时长直接取 performAction
    // 已传入的内存 settings 快照。原先每次展示面板都在主线程 runBlocking
    // 同步读盘并跑一遍完整的 toGestureSettingsState()，只为了取这 3 个字段。
    private fun readPanelOptions(settings: GestureSettingsState):
            Triple<ExpandPanelPosition, Int, ExpandPanelAnimationSpeed> = Triple(
        settings.resolvedPanelPosition(),
        settings.expandPanelOffsetDp,
        settings.resolvedPanelAnimationSpeed()
    )

    private fun showExpandPanel(settings: GestureSettingsState) {
        if (expandPanelViewManager != null) {
            expandPanelViewManager?.dismiss()
            return
        }
        val options = readPanelOptions(settings)
        val manager = ExpandPanelViewManager(
            context = service,
            shortcutsFlow = service.expandPanelShortcutsFlow(),
            themeModeFlow = themeModeFlow(),
            onShortcutSet = { index, packageName ->
                kotlinx.coroutines.runBlocking {
                    service.saveExpandPanelShortcut(index, packageName)
                }
            },
            onFreeformToggle = { index, enabled ->
                kotlinx.coroutines.runBlocking {
                    service.saveExpandPanelShortcutFreeform(index, enabled)
                }
            },
            onDismiss = {
                expandPanelViewManager = null
            },
            permissionCallback = this,
            panelPosition = options.first,
            panelOffsetDp = options.second,
            panelAnimationSpeed = options.third
        )
        expandPanelViewManager = manager
        val shown = manager.show()
        if (!shown) {
            // 权限未授予，等待用户授权后自动显示；复用同一份 settings 快照
            pendingPanelSettings = settings
            expandPanelViewManager = null
        }
    }

    // 【5.3.0-27】临时记事簿：只在打开时读一次轻量流（4 个键），不订阅全局
    // 设置流，避免逐字输入触发边缘视图重建；内容由浮窗本地状态驱动。
    private fun showNotes() {
        if (notesViewManager != null) {
            notesViewManager?.dismiss()
            return
        }
        val state = runBlocking { service.notesSettingsFlow().first() }
        val manager = NotesOverlayViewManager(
            context = service,
            initialText = state.text,
            widthDp = state.widthDp,
            heightDp = state.heightDp,
            speed = state.speed,
            onTextChange = { text -> executorScope.launch { service.saveNotesText(text) } },
            onDismiss = { notesViewManager = null }
        )
        notesViewManager = manager
        if (!manager.show()) notesViewManager = null
    }

    // 实现 ExpandPanelPermissionCallback 接口
    override fun onRequestWriteSettings(): Boolean {
        // 启动权限监控，授权后自动显示扩展面板
        startWriteSettingsMonitor()
        // 跳转到系统设置页
        val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
            data = "package:${service.packageName}".toUri()
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        service.startActivity(intent)
        return true
    }

    // 启动修改系统设置权限监控，授权后自动返回上一个应用并显示扩展面板
    private fun startWriteSettingsMonitor() {
        // 取消之前的监控
        writeSettingsMonitorJob?.cancel()
        pendingExpandPanelShow = true

        writeSettingsMonitorJob = executorScope.launch {
            permissionMonitor.monitorPermission(PermissionType.WRITE_SETTINGS, intervalMs = 500)
                .collect { granted ->
                    if (granted && pendingExpandPanelShow) {
                        pendingExpandPanelShow = false
                        // 权限已授予，在主线程先返回上一个应用，再显示扩展面板
                        kotlinx.coroutines.withContext(Dispatchers.Main) {
                            returnToPreviousAppAndShowExpandPanel()
                        }
                        writeSettingsMonitorJob?.cancel()
                    }
                }
        }
    }

    // 返回上一个应用并显示扩展面板
    private fun returnToPreviousAppAndShowExpandPanel() {
        // 先切换到上一个应用
        switchToLastApp()
        // 延迟后显示扩展面板，确保应用切换完成
        Handler(Looper.getMainLooper()).postDelayed({
            showExpandPanelAfterPermissionGranted()
        }, 300)
    }

    // 权限授予后显示扩展面板
    private fun showExpandPanelAfterPermissionGranted() {
        if (expandPanelViewManager != null) return
        // 正常情况下由 showExpandPanel() 在等待授权时写入；极端路径回落到默认配置，
        // 保证面板仍能显示，且不再做主线程同步读盘。
        val settings = pendingPanelSettings ?: GestureSettingsState()
        val options = readPanelOptions(settings)
        val manager = ExpandPanelViewManager(
            context = service,
            shortcutsFlow = service.expandPanelShortcutsFlow(),
            themeModeFlow = themeModeFlow(),
            onShortcutSet = { index, packageName ->
                kotlinx.coroutines.runBlocking {
                    service.saveExpandPanelShortcut(index, packageName)
                }
            },
            onFreeformToggle = { index, enabled ->
                kotlinx.coroutines.runBlocking {
                    service.saveExpandPanelShortcutFreeform(index, enabled)
                }
            },
            onDismiss = {
                expandPanelViewManager = null
            },
            permissionCallback = this,
            panelPosition = options.first,
            panelOffsetDp = options.second,
            panelAnimationSpeed = options.third
        )
        expandPanelViewManager = manager
        val shown = manager.show()
        if (!shown) {
            expandPanelViewManager = null
        }
    }

    fun dismissExpandPanel() {
        expandPanelViewManager?.dismiss()
        expandPanelViewManager = null
        pendingExpandPanelShow = false
        pendingPanelSettings = null
        writeSettingsMonitorJob?.cancel()
    }

    // 清理资源
    fun cleanup() {
        dismissExpandPanel()
        notesViewManager?.dismiss()
        notesViewManager = null
        writeSettingsMonitorJob?.cancel()
        writeSettingsMonitorJob = null
        executorScope.cancel()
    }

    // 监听窗口变化事件，维护前台应用历史
    fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (WeChatGuard.shouldSkip(event?.packageName)) return

        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            event?.eventType != AccessibilityEvent.TYPE_WINDOWS_CHANGED
        ) return

        val packageName = event.packageName?.toString() ?: return
        if (packageName == service.packageName) return

        if (packageName in homePackages) {
            // 只有窗口状态变化才视为「回到桌面」，避免桌面后台窗口变化误判；
            // 桌面不占历史位，但作为前台状态清空当前应用
            if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
                currentApp = null
            }
            return
        }
        if (packageName == currentApp) return

        // 有启动入口说明是用户能打开的应用，否则是输入法、系统面板等临时窗口
        val launchable = service.packageManager.getLaunchIntentForPackage(packageName) != null

        if (packageName in blacklistSnapshot) {
            // 被过滤的应用同样不占历史位：从这类应用触发时回到最近使用的应用，
            // 而不是沿历史再往前跳一格；临时窗口则完全忽略，不改变当前应用
            if (launchable && event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
                currentApp = null
            }
            return
        }
        // 只记录可启动的应用：输入法、系统面板等临时窗口无法作为切换目标，
        // 记入后会让「上一个应用」锁死在一个启动不起来的包上
        if (!launchable) return

        recordForeground(packageName)
    }

    // 记录前台应用：移到历史最前，超出上限时丢弃最旧项
    private fun recordForeground(packageName: String) {
        appHistory.remove(packageName)
        appHistory.addFirst(packageName)
        while (appHistory.size > APP_HISTORY_LIMIT) {
            appHistory.removeLast()
        }
        currentApp = packageName
    }

    private fun launchCurrentAppInFreeform() {
        // 在桌面时沿用进入桌面前的应用，与历史栈的定位保持一致
        val packageName = currentApp ?: appHistory.firstOrNull() ?: return
        if (packageName == service.packageName) return
        freeformAppLauncher.launch(packageName, useFreeform = true)
    }

    // 切回上一个应用：历史栈中当前应用之后的第一项。
    // 当前在桌面时回退到历史栈顶，即回到进入桌面前的应用；
    // 历史中没有更早的应用时不做任何操作，不额外拉起最近任务。
    // 返回值表示是否成功切换，供调用方决定是否需要兜底
    fun switchToLastApp(target: String? = null): Boolean {
        val preferred = target?.takeIf { it.isNotBlank() && it !in blacklistSnapshot }
        val pkg = preferred ?: previousAppTarget() ?: return false
        if (!launchApp(pkg)) return false
        recordForeground(pkg)
        return true
    }

    // 取历史栈中当前应用的下一个可用应用；当前不在已知应用内时取历史最前
    private fun previousAppTarget(): String? {
        val currentIndex = currentApp?.let { appHistory.indexOf(it) } ?: -1
        val candidate = if (currentIndex < 0) {
            appHistory.firstOrNull()
        } else {
            appHistory.getOrNull(currentIndex + 1)
        } ?: return null
        return candidate.takeIf { it != currentApp && it !in blacklistSnapshot }
    }

    // 切回指定应用（用于启动拦截后返回来源应用）：只启动该应用，不回退到其他应用。
    // 返回值表示是否成功切换，供调用方决定是否需要兜底
    fun switchToApp(packageName: String): Boolean {
        if (packageName.isBlank() || !launchApp(packageName)) return false
        recordForeground(packageName)
        return true
    }

    fun invalidateBlacklistCache() {
    }

    fun launchApp(packageName: String, useFreeform: Boolean = false): Boolean {
        if (useFreeform) return freeformAppLauncher.launch(packageName, useFreeform = true)
        return try {
            val launchIntent = service.packageManager.getLaunchIntentForPackage(packageName)
            if (launchIntent != null) {
                launchIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
                service.startActivity(launchIntent)
                true
            } else {
                false
            }
        } catch (e: Exception) {
            CrashLogManager.logException("AccessibilityActionExecutor", "启动应用失败", e)
            false
        }
    }

    private fun sendMediaKeyEvent(keyCode: Int) {
        try {
            val audioManager = service.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
            audioManager.dispatchMediaKeyEvent(android.view.KeyEvent(
                android.view.KeyEvent.ACTION_DOWN, keyCode
            ))
            audioManager.dispatchMediaKeyEvent(android.view.KeyEvent(
                android.view.KeyEvent.ACTION_UP, keyCode
            ))
        } catch (e: Exception) {
            CrashLogManager.logException("AccessibilityActionExecutor", "发送媒体按键失败", e)
        }
    }

    private fun toggleFlashlight() {
        try {
            val cameraId = cameraManager.cameraIdList.find { id ->
                val characteristics = cameraManager.getCameraCharacteristics(id)
                characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            cameraId?.let { id ->
                flashlightOn = !flashlightOn
                cameraManager.setTorchMode(id, flashlightOn)
            }
        } catch (e: CameraAccessException) {
            CrashLogManager.logException("AccessibilityActionExecutor", "切换手电筒失败", e)
        }
    }

    private fun launchVoiceAssistant() {
        try {
            val intent = Intent(Intent.ACTION_ASSIST).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                addCategory(Intent.CATEGORY_DEFAULT)
            }
            service.startActivity(intent)
        } catch (e: Exception) {
            CrashLogManager.logException("AccessibilityActionExecutor", "启动语音助手失败", e)
        }
    }

    // 【EG-FEATURE】震动反馈统一走功能层：随系统 / 自定义强度
    private fun vibrate(settings: GestureSettingsState) {
        service.performGestureVibration(settings)
    }

    // ============================================================
    // 扫一扫
    // ============================================================

    // 微信扫一扫：LauncherUI + From.Scaner.Shortcut extra
    private fun launchScanWechat() {
        try {
            val intent = Intent().apply {
                component = ComponentName("com.tencent.mm", "com.tencent.mm.ui.LauncherUI")
                putExtra("LauncherUI.From.Scaner.Shortcut", true)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            service.startActivity(intent)
            return
        } catch (e: Exception) {
            CrashLogManager.logException("AccessibilityActionExecutor", "打开微信扫一扫失败", e)
        }

        // 备用 BaseCaptureUI（部分微信版本）
        try {
            val intent = Intent().apply {
                component = ComponentName("com.tencent.mm", "com.tencent.mm.plugin.scanner.ui.BaseCaptureUI")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            service.startActivity(intent)
            return
        } catch (e: Exception) {
            CrashLogManager.logException("AccessibilityActionExecutor", "打开微信扫一扫备用页面失败", e)
        }

        // 兜底：打开微信
        try {
            val launchIntent = service.packageManager.getLaunchIntentForPackage("com.tencent.mm")
            if (launchIntent != null) {
                launchIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                service.startActivity(launchIntent)
            }
        } catch (e: Exception) {
            CrashLogManager.logException("AccessibilityActionExecutor", "打开微信失败", e)
        }
    }

    // 支付宝扫一扫
    private fun launchScanAlipay() {
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                data = "alipays://platformapi/startapp?saId=10000007".toUri()
                setPackage("com.eg.android.AlipayGphone")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            service.startActivity(intent)
        } catch (e: Exception) {
            CrashLogManager.logException("AccessibilityActionExecutor", "打开支付宝扫一扫失败", e)
            try {
                val launchIntent = service.packageManager.getLaunchIntentForPackage("com.eg.android.AlipayGphone")
                if (launchIntent != null) {
                    launchIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    service.startActivity(launchIntent)
                }
            } catch (e2: Exception) {
                CrashLogManager.logException("AccessibilityActionExecutor", "打开支付宝失败", e2)
            }
        }
    }

    // ============================================================
    // 延时提醒
    // ============================================================

    private fun scheduleReminder(minutes: Int) {
        // 开关模式：检查是否已有同一时长的待触发闹钟
        val alarmIntent = Intent(service, RemindAlarmReceiver::class.java).apply {
            action = RemindAlarmReceiver.ACTION_REMIND
            putExtra(RemindAlarmReceiver.EXTRA_MINUTES, minutes)
        }
        val existingPI = PendingIntent.getBroadcast(
            service,
            REMIND_REQUEST_CODE_BASE + minutes,
            alarmIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existingPI != null) {
            // 已有闹钟 → 注销
            cancelRemind(minutes, existingPI)
            return
        }

        // 没有闹钟 → 创建
        showRemindFeedback(minutes)
        scheduleOwnAlarm(minutes)
    }

    private fun showRemindFeedback(minutes: Int) {
        try {
            Toast.makeText(
                service,
                service.resources.getQuantityString(R.plurals.gesture_remind_feedback, minutes, minutes),
                Toast.LENGTH_SHORT
            ).show()
        } catch (e: Exception) {
            CrashLogManager.logException("AccessibilityActionExecutor", "显示提醒反馈失败", e)
        }
    }

    private fun cancelRemind(minutes: Int, pi: PendingIntent) {
        try {
            val alarmManager = service.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.cancel(pi)
            pi.cancel()
        } catch (e: Exception) {
            CrashLogManager.logException("AccessibilityActionExecutor", "取消提醒闹钟失败", e)
        }
        try {
            Toast.makeText(
                service,
                service.resources.getQuantityString(R.plurals.gesture_remind_cancelled, minutes, minutes),
                Toast.LENGTH_SHORT
            ).show()
        } catch (e: Exception) {
            CrashLogManager.logException("AccessibilityActionExecutor", "显示取消提醒反馈失败", e)
        }
    }

    // minSdk 34 下 USE_EXACT_ALARM 已覆盖精确闹钟授权，此告警为误报
    @android.annotation.SuppressLint("MissingPermission")
    private fun scheduleOwnAlarm(minutes: Int) {
        try {
            val alarmManager = service.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val triggerTime = System.currentTimeMillis() + minutes * 60 * 1000L

            val intent = Intent(service, RemindAlarmReceiver::class.java).apply {
                action = RemindAlarmReceiver.ACTION_REMIND
                putExtra(RemindAlarmReceiver.EXTRA_MINUTES, minutes)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                service,
                REMIND_REQUEST_CODE_BASE + minutes,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerTime,
                pendingIntent
            )
        } catch (e: SecurityException) {
            CrashLogManager.logException("AccessibilityActionExecutor", "设置精确闹钟失败（无精确闹钟权限）", e)
            // 没有 USE_EXACT_ALARM 权限时，使用非精确闹钟
            try {
                val alarmManager = service.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                val triggerTime = System.currentTimeMillis() + minutes * 60 * 1000L
                val intent = Intent(service, RemindAlarmReceiver::class.java).apply {
                    action = RemindAlarmReceiver.ACTION_REMIND
                    putExtra(RemindAlarmReceiver.EXTRA_MINUTES, minutes)
                }
                val pendingIntent = PendingIntent.getBroadcast(
                    service,
                    REMIND_REQUEST_CODE_BASE + minutes,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
            } catch (e2: Exception) {
                CrashLogManager.logException("AccessibilityActionExecutor", "设置普通闹钟失败", e2)
            }
        } catch (e: Exception) {
            CrashLogManager.logException("AccessibilityActionExecutor", "设置提醒闹钟失败", e)
        }
    }

    companion object {
        private const val TAG = "ActionExecutor"
        private const val REMIND_REQUEST_CODE_BASE = 3000
        // 前台应用历史的保留条数，只影响「上一个应用」能回溯的深度
        private const val APP_HISTORY_LIMIT = 10
    }
}
