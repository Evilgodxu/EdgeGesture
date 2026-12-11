package com.edgegesture.evilgodxu.screens.gesture.service

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import com.edgegesture.evilgodxu.appContainer
import com.edgegesture.evilgodxu.data.gesture.GestureAction
import com.edgegesture.evilgodxu.data.gesture.GestureSettingsState
import com.edgegesture.evilgodxu.data.gesture.GestureSettingsKeys
import com.edgegesture.evilgodxu.data.gesture.gestureDataStore
import com.edgegesture.evilgodxu.data.gesture.gestureSettingsFlow
import com.edgegesture.evilgodxu.data.gesture.toGestureSettingsState
import com.edgegesture.evilgodxu.data.launchblock.LaunchBlockRule
import com.edgegesture.evilgodxu.data.launchblock.LaunchBlockState
import com.edgegesture.evilgodxu.data.launchblock.launchBlockFlow
import com.edgegesture.evilgodxu.data.launchblock.updateLaunchBlockRule
import com.edgegesture.evilgodxu.data.shizuku.ShizukuManager
import com.edgegesture.evilgodxu.log.CrashLogManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import rikka.shizuku.Shizuku

class EdgeGestureAccessibilityService : AccessibilityService(), AccessibilityGestureDetector.GestureCallback {

    companion object {
        private const val MAX_ATTACH_FAILURES = 3
        private const val RESTART_DELAY_MS = 1500L

        private var weakInstance: java.lang.ref.WeakReference<EdgeGestureAccessibilityService>? = null

        fun getInstance(): EdgeGestureAccessibilityService? = weakInstance?.get()

        fun isAvailable(): Boolean = weakInstance?.get() != null

        fun startGesture(context: Context) {
            getInstance()?.requestGestureSync()
        }

        fun stopGesture(context: Context) {
            getInstance()?.stopGestureInternal()
        }

        fun updateSettings(context: Context) {
            getInstance()?.refreshSettings()
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val edgeViewMutex = Mutex()
    private var settings: GestureSettingsState = GestureSettingsState()
    private val settingsProvider: () -> GestureSettingsState = {
        val s = settings
        if (s.doubleSwipeEnabled && !isLandscapeMode()) {
            s.copy(doubleSwipeEnabled = false)
        } else {
            s
        }
    }

    private lateinit var edgeViewManager: AccessibilityEdgeViewManager
    private lateinit var feedbackOverlayManager: EdgeFeedbackOverlayManager
    private lateinit var actionExecutor: AccessibilityActionExecutor
    private lateinit var gestureDetector: AccessibilityGestureDetector
    private var backTapDetector: BackTapDetector? = null

    // 检测当前是否为横屏模式（二次滑动仅需在横屏下生效）
    private fun isLandscapeMode(): Boolean {
        return resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    }

    private val settingsReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                "ACTION_UPDATE_SETTINGS" -> refreshSettings()
            }
        }
    }

    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_ON,
                Intent.ACTION_USER_PRESENT -> backTapDetector?.setScreenOn(true)
                Intent.ACTION_SCREEN_OFF -> {
                    backTapDetector?.setScreenOn(false)
                }
            }
        }
    }

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != Intent.ACTION_BATTERY_CHANGED) return
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
            val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
            isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL ||
                    plugged != 0
            updateBackTapPauseState()
        }
    }

    private var settingsFlowJob: kotlinx.coroutines.Job? = null
    private var launchBlockFlowJob: kotlinx.coroutines.Job? = null
    private val imeTouchGate = ImeTouchGate { enabled ->
        if (enabled) edgeViewManager.enableEdgeViewsTouch() else edgeViewManager.disableEdgeViewsTouch()
    }

    private fun requestGestureSync() {
        serviceScope.launch {
            if (!::edgeViewManager.isInitialized) return@launch
            edgeViewMutex.withLock {
                val latestSettings = gestureSettingsFlow().first()
                settings = latestSettings
                withContext(Dispatchers.Main) {
                    if (latestSettings.gestureEnabled) {
                        edgeViewManager.removeEdgeViews()
                        edgeViewManager.createEdgeViews(latestSettings, settingsProvider)
                        edgeViewManager.showEdgeViews(latestSettings)
                        // 重建出的窗口不带触摸禁用标志，需重新下发输入法状态
                        imeTouchGate.invalidate()
                        checkKeyboardVisibility()
                    } else {
                        edgeViewManager.removeEdgeViews()
                    }
                    // 小白条只受自身开关控制，与手势开关无关；反馈带随设置同步几何与配色
                    feedbackOverlayManager.sync(latestSettings)
                }
            }
        }
    }

    // 停止手势：显式移除边缘视图，不依赖 DataStore 写入的异步完成，
    // 避免关闭开关后立即同步读到旧值导致视图残留
    private fun stopGestureInternal() {
        serviceScope.launch {
            if (!::edgeViewManager.isInitialized) return@launch
            edgeViewMutex.withLock {
                withContext(Dispatchers.Main) {
                    edgeViewManager.removeEdgeViews()
                }
            }
        }
    }

    // 边缘视图添加失败后的重启保护
    private var consecutiveAttachFailures = 0
    private val restartHandler = Handler(Looper.getMainLooper())
    private val launchBlockHandler = Handler(Looper.getMainLooper())
    private var pendingBlockAction: Runnable? = null
    private var pendingKillAction: Runnable? = null
    private val restartRunnable = Runnable {
        if (!isAvailable()) return@Runnable
        consecutiveAttachFailures = 0
        startGesture(this@EdgeGestureAccessibilityService)
    }

    // 背面双击自动暂停状态
    @Volatile private var isCharging = false

    // 启动拦截相关
    private var launchBlockState: LaunchBlockState = LaunchBlockState()
    private var currentPackage: String? = null
    // 桌面（Launcher）包名，用于识别拦截来源是否为桌面
    private val homePackage: String? by lazy {
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo?.packageName
    }
    // 防呆：每个启动者当前连续终止次数
    private val launcherKillCount = mutableMapOf<String, Int>()
    // 防呆：每个启动者冷却截止时间
    private val launcherCooldownUntil = mutableMapOf<String, Long>()

    override fun onServiceConnected() {
        super.onServiceConnected()
        weakInstance = java.lang.ref.WeakReference(this)

        // 重置连续失败计数，每次服务重新连接都从头开始
        consecutiveAttachFailures = 0


        actionExecutor = AccessibilityActionExecutor(this)
        gestureDetector = AccessibilityGestureDetector(this)
        feedbackOverlayManager = EdgeFeedbackOverlayManager(this)
        edgeViewManager = AccessibilityEdgeViewManager(
            this,
            gestureDetector,
            { onEdgeViewAttachFailed() },
            { position, segmentIndex, pressed ->
                feedbackOverlayManager.onPressed(position, segmentIndex, pressed)
            },
            { position, segmentIndex, deltaX, deltaY ->
                feedbackOverlayManager.onEdgeDrag(position, segmentIndex, deltaX, deltaY)
            },
        )

        // 初始化 Shizuku
        ShizukuManager.init(this)

        registerReceiver(settingsReceiver, IntentFilter("ACTION_UPDATE_SETTINGS"), Context.RECEIVER_NOT_EXPORTED)

        val screenFilter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        registerReceiver(screenStateReceiver, screenFilter, Context.RECEIVER_NOT_EXPORTED)

        val batteryFilter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        registerReceiver(batteryReceiver, batteryFilter, Context.RECEIVER_NOT_EXPORTED)

        startSettingsFlow()
        startLaunchBlockFlow()

        serviceScope.launch {
            // 黑名单初始化由 initializeWithScan() 中的 initBlacklistFromApps() 完成，
            // 它会根据实际权限状态正确处理（有权限时扫描全部系统应用，无权限时使用已扫描的可启动应用兜底）
            loadSettings()
            requestGestureSync()
        }

        // 初始化完成后延迟检查键盘状态，确保在 startSettingsFlow()
        // 完成边缘视图创建后同步键盘可见性。
        Handler(Looper.getMainLooper()).postDelayed({
            checkKeyboardVisibility()
        }, 1000)

        // 预加载应用列表到缓存，确保扩展面板的应用选择器能快速显示
        // 在后台线程执行，避免阻塞服务启动
        serviceScope.launch {
            val repository = appContainer.appRepository
            repository.initializeWithScan()
        }
    }

    private fun startLaunchBlockFlow() {
        launchBlockFlowJob = launchBlockFlow()
            .flowOn(Dispatchers.IO)
            .onEach { state ->
                launchBlockState = state
            }
            .launchIn(serviceScope)
    }

    private fun startSettingsFlow() {
        settingsFlowJob = gestureSettingsFlow()
            .flowOn(Dispatchers.IO)
            .onEach { newSettings ->
                val oldSettings = settings
                settings = newSettings

                // 背面双击和启动拦截随边缘手势总开关启停
                val effectiveOldSettings = oldSettings.copy(
                    backTapEnabled = oldSettings.backTapEnabled && oldSettings.gestureEnabled
                )
                val effectiveNewSettings = newSettings.copy(
                    backTapEnabled = newSettings.backTapEnabled && newSettings.gestureEnabled
                )
                updateBackTapDetector(effectiveOldSettings, effectiveNewSettings)

                if (effectiveNewSettings.backTapEnabled) {
                    updateBackTapPauseState()
                }

                // 只有影响触发区几何或总开关的变化才重建边缘窗口。
                // 外观类设置（反馈宽度/颜色/透明度、小白条）只同步悬浮层，
                // 避免调一次滑杆就把全部边缘窗口拆掉重建
                if (requiresEdgeRebuild(oldSettings, newSettings)) {
                    requestGestureSync()
                } else {
                    serviceScope.launch {
                        withContext(Dispatchers.Main) {
                            if (::feedbackOverlayManager.isInitialized) {
                                feedbackOverlayManager.sync(newSettings)
                            }
                        }
                    }
                }
            }
            .launchIn(serviceScope)
    }

    // 触发区窗口的几何与显隐相关字段，任一变化都需要重建边缘视图
    private fun requiresEdgeRebuild(old: GestureSettingsState, new: GestureSettingsState): Boolean =
        old.gestureEnabled != new.gestureEnabled ||
            old.hideOverlay != new.hideOverlay ||
            old.edgeAppearance.segmentGap != new.edgeAppearance.segmentGap ||
            old.leftEdgeWidth != new.leftEdgeWidth ||
            old.leftEdgeHeightPercent != new.leftEdgeHeightPercent ||
            old.leftEdgePositionPercent != new.leftEdgePositionPercent ||
            old.leftSegmentCount != new.leftSegmentCount ||
            old.rightEdgeWidth != new.rightEdgeWidth ||
            old.rightEdgeHeightPercent != new.rightEdgeHeightPercent ||
            old.rightEdgePositionPercent != new.rightEdgePositionPercent ||
            old.rightSegmentCount != new.rightSegmentCount ||
            old.bottomEdgeHeight != new.bottomEdgeHeight ||
            old.bottomEdgeWidthPercent != new.bottomEdgeWidthPercent ||
            old.bottomSegmentCount != new.bottomSegmentCount


    private fun updateBackTapDetector(old: GestureSettingsState, new: GestureSettingsState) {
        val enabledChanged = old.backTapEnabled != new.backTapEnabled
        val paramsChanged = old.backTapSensitivity != new.backTapSensitivity ||
            old.backTapRange != new.backTapRange
        val actionChanged = old.backTapAction != new.backTapAction
        val modeChanged = old.backTapMode != new.backTapMode

        if (enabledChanged) {
            if (new.backTapEnabled) {
                startBackTapDetector(new)
            } else {
                stopBackTapDetector()
            }
        } else if ((paramsChanged || actionChanged) && new.backTapEnabled) {
            backTapDetector?.stop()
            startBackTapDetector(new)
        } else if (modeChanged && new.backTapEnabled) {
            backTapDetector?.setMode(new.backTapMode)
        }
    }

    private fun startBackTapDetector(s: GestureSettingsState) {
        backTapDetector?.stop()
        backTapDetector = BackTapDetector(this) {
            actionExecutor.performAction(
                s.backTapAction,
                settings,
                s.launchAppTargets[GestureSettingsKeys.BACK_TAP_ACTION.name],
                s.launchAppFreeform[GestureSettingsKeys.BACK_TAP_ACTION.name] == true,
                s.remindMinutes[GestureSettingsKeys.BACK_TAP_ACTION.name]
            )
        }.also {
            it.setMode(s.backTapMode)
            it.setScreenOn(isScreenOn())
            it.start(s.backTapSensitivity, s.backTapRange)
        }
    }

    private fun stopBackTapDetector() {
        backTapDetector?.stop()
        backTapDetector = null
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        actionExecutor.onAccessibilityEvent(event)

        event?.let {
            when (it.eventType) {
                AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED,
                AccessibilityEvent.TYPE_WINDOWS_CHANGED -> {
                    checkKeyboardVisibility()
                    checkAppLaunch(it)
                }
                AccessibilityEvent.TYPE_VIEW_FOCUSED -> checkInputFieldFocused(it)
                // 其余事件类型（公告、朗读进度等）不参与手势与拦截判定
                else -> Unit
            }
        }
    }

    // 检测应用启动并执行拦截
    private fun checkAppLaunch(event: AccessibilityEvent) {
        if (!settings.gestureEnabled || !launchBlockState.enabled || launchBlockState.rules.isEmpty()) return

        val newPackage = event.packageName?.toString() ?: return
        if (newPackage == currentPackage) return

        // 排除本应用自身
        if (newPackage == packageName) return

        val previousPackage = currentPackage
        currentPackage = newPackage

        // 排除本应用作为启动者的情况
        if (previousPackage == packageName) return

        // 检查是否需要拦截
        val matchedRule = launchBlockState.rules.find { rule ->
            // 检查目标应用是否匹配
            val targetMatch = newPackage.contains(rule.targetApp, ignoreCase = true) ||
                rule.targetApp.contains(newPackage, ignoreCase = true)

            if (!targetMatch) return@find false

            // 如果指定了启动者，检查启动者是否匹配
            if (rule.launcherApp.isNotBlank() && previousPackage != null) {
                previousPackage.contains(rule.launcherApp, ignoreCase = true) ||
                    rule.launcherApp.contains(previousPackage, ignoreCase = true)
            } else {
                true // 未指定启动者，只匹配目标
            }
        }

        if (matchedRule != null) {
            blockLaunch(matchedRule, previousPackage, newPackage)
        }
    }

    private fun blockLaunch(rule: LaunchBlockRule, launcherPackage: String?, targetPackage: String) {
        serviceScope.launch { appContainer.gestureStatsRepository.incrementBlockCount() }
        // 检查被启动者是否为系统应用
        val isTargetSystemApp = targetPackage.let { pkg ->
            try {
                val appInfo = packageManager.getApplicationInfo(pkg, 0)
                (appInfo.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0
            } catch (e: Exception) {
                CrashLogManager.logException("EdgeGestureAccessibilityService", "获取被启动者应用信息失败", e)
                false
            }
        }

        // 仅在规则启用时执行拦截
        pendingBlockAction?.let(launchBlockHandler::removeCallbacks)
        pendingKillAction?.let(launchBlockHandler::removeCallbacks)
        pendingBlockAction = null
        pendingKillAction = null
        // 终止被启动者会移除其任务，系统随即露出上一个应用，无需再额外触发切换
        val willKillTarget = rule.enableKillTarget && (!isTargetSystemApp || rule.allowKillSystemApp)
        if (rule.enabled && !willKillTarget) {
            val blockAction = Runnable {
                pendingBlockAction = null
                if (!isAvailable() || currentPackage != targetPackage) return@Runnable
                returnFromBlockedApp(launcherPackage)
            }
            pendingBlockAction = blockAction
            if (rule.blockDelay > 0) {
                launchBlockHandler.postDelayed(blockAction, rule.blockDelay.toLong())
            } else {
                blockAction.run()
            }
        }

        // 终止被启动者进程（由 enableKillTarget 开关控制）
        if (willKillTarget) {
            val killAction = Runnable {
                pendingKillAction = null
                if (!isAvailable() || currentPackage != targetPackage) return@Runnable
                // 终止失败时无任务可移除，兜底切换以离开被拦截应用
                if (!killAppProcess(targetPackage) && rule.enabled) {
                    returnFromBlockedApp(launcherPackage)
                }
            }
            pendingKillAction = killAction
            if (rule.blockDelay > 0) {
                launchBlockHandler.postDelayed(killAction, rule.blockDelay.toLong())
            } else {
                killAction.run()
            }
        }

        // 直接终止启动者（每次触发规则都终止，带防呆）
        if (rule.enableKillOnFrequentLaunch && launcherPackage != null) {
            killLauncher(launcherPackage, rule)
        }

        // 更新规则统计
        serviceScope.launch {
            val updatedRule = rule.copy(launchCount = rule.launchCount + 1)
            updateLaunchBlockRule(updatedRule)
        }
    }

    // 拦截后返回本次拦截的来源应用：来源为桌面时直接回到桌面，
    // 来源为其他应用时严格切回该应用，避免切换到无关应用
    private fun returnFromBlockedApp(launcherPackage: String?) {
        if (launcherPackage != null && launcherPackage != homePackage &&
            actionExecutor.switchToApp(launcherPackage)
        ) {
            return
        }
        performGlobalAction(GLOBAL_ACTION_HOME)
    }

    // 终止启动者进程（带防呆：连续最多终止5次，之后冷却15秒）
    private fun killLauncher(launcherPackage: String, rule: LaunchBlockRule) {
        val now = System.currentTimeMillis()

        // 检查是否在冷却中
        val cooldownEnd = launcherCooldownUntil[launcherPackage] ?: 0L
        if (now < cooldownEnd) return

        // 检查连续终止次数
        val count = launcherKillCount[launcherPackage] ?: 0
        if (count >= 5) {
            // 达到上限，进入15秒冷却
            launcherCooldownUntil[launcherPackage] = now + 15000L
            launcherKillCount[launcherPackage] = 0
            return
        }

        // 检查是否为系统应用
        val isSystemApp = try {
            val appInfo = packageManager.getApplicationInfo(launcherPackage, 0)
            (appInfo.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0
        } catch (e: Exception) {
            CrashLogManager.logException("EdgeGestureAccessibilityService", "获取启动者应用信息失败", e)
            false
        }

        if (isSystemApp && !rule.allowKillSystemApp) return

        killAppProcess(launcherPackage)
        launcherKillCount[launcherPackage] = count + 1
    }

    // 与系统最近任务滑掉一致：通过 Shizuku 移除该应用的任务，失败记录日志并返回 false
    private fun killAppProcess(packageName: String): Boolean {
        if (!ShizukuManager.isAvailable()) {
            CrashLogManager.logException("EdgeGestureAccessibilityService", "Shizuku 不可用，无法移除系统最近任务: $packageName")
            return false
        }
        if (!ShizukuManager.removePackageTasks(packageName)) {
            CrashLogManager.logException("EdgeGestureAccessibilityService", "移除系统最近任务失败: $packageName")
            return false
        }
        return true
    }

    // 检测输入法是否弹出
    // 优先通过 AccessibilityService.getWindows() 检测 TYPE_INPUT_METHOD 窗口，
    // 该方式能即时响应 TYPE_WINDOWS_CHANGED 事件，WindowInsets 更新有延迟。
    // getWindows() 受 accessibility_service_config.xml 的 canRetrieveWindowContent 与
    // flagRetrieveInteractiveWindows 共同约束，缺任一项都会返回空列表。
    // 兜底使用已附着的边缘视图的 WindowInsets，适配 getWindows() 为空的情况。
    private fun checkKeyboardVisibility() {
        // 方法1：通过 AccessibilityService.getWindows() 快速确认键盘可见
        // 注意：此方法在部分设备上可能不返回 IME 窗口，因此仅用于正向确认，不作为否定判断依据
        val windowList = windows
        if (windowList.isNotEmpty()) {
            if (windowList.any { windowInfo ->
                    windowInfo.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD
                }) {
                updateKeyboardState(true)
                return
            }
        }

        // 方法2：通过已附着的 View 的 WindowInsets 检测（主要方案，兼容所有版本）
        val edgeView = edgeViewManager.getFirstAttachedView()
        if (edgeView != null) {
            val insets = edgeView.rootWindowInsets
            if (insets != null) {
                val isImeVisible = insets.isVisible(android.view.WindowInsets.Type.ime())
                updateKeyboardState(isImeVisible)
            }
        }
    }

    // 检测输入框是否获得焦点，作为输入法显示的辅助判断
    private fun checkInputFieldFocused(event: AccessibilityEvent) {
        val className = event.className?.toString() ?: return
        val isInputField = isInputFieldClass(className)

        if (isInputField && !imeTouchGate.isImeVisible) {
            // 输入框获得焦点，延迟检查输入法窗口（输入法弹出可能有动画延迟）
            Handler(Looper.getMainLooper()).postDelayed({
                checkKeyboardVisibility()
            }, 200)
        }
    }

    // 判断类名是否为输入框类型
    private fun isInputFieldClass(className: String): Boolean {
        return className.contains("EditText", ignoreCase = true) ||
            className.contains("TextInput", ignoreCase = true) ||
            className.contains("SearchView", ignoreCase = true) ||
            className.contains("AutoCompleteTextView", ignoreCase = true) ||
            className.contains("ComposeUiNode", ignoreCase = true) // Jetpack Compose 输入框
    }

    private fun updateKeyboardState(visible: Boolean) {
        imeTouchGate.update(visible, settings.avoidKeyboardOverlap)
    }

    // 根据充电状态决定暂停或恢复背面双击
    private fun updateBackTapPauseState() {
        val shouldPause = settings.backTapPauseOnCharging && isCharging
        backTapDetector?.let {
            if (shouldPause) it.pause() else it.resume()
        }
    }

    // 边缘视图 addView 抛出 BadTokenException 时的重启保护
    private fun onEdgeViewAttachFailed() {
        consecutiveAttachFailures++

        if (consecutiveAttachFailures >= MAX_ATTACH_FAILURES) {
            disableSelf()
            return
        }

        restartHandler.removeCallbacks(restartRunnable)
        requestGestureSync()
        restartHandler.postDelayed(restartRunnable, RESTART_DELAY_MS)
    }

    override fun onInterrupt() {}

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // 延迟更新布局，等待系统完成配置切换
        Handler(Looper.getMainLooper()).postDelayed({
            serviceScope.launch {
                edgeViewMutex.withLock {
                    withContext(Dispatchers.Main) {
                        if (settings.gestureEnabled && edgeViewManager.isViewAttached()) {
                            edgeViewManager.updateEdgeViewsLayout(settings)
                        }
                        if (::feedbackOverlayManager.isInitialized) {
                            feedbackOverlayManager.sync(settings)
                        }
                    }
                }
            }
        }, 100)
    }

    override fun onUnbind(intent: Intent?): Boolean {
        weakInstance = null
        restartHandler.removeCallbacks(restartRunnable)
        pendingBlockAction?.let(launchBlockHandler::removeCallbacks)
        pendingKillAction?.let(launchBlockHandler::removeCallbacks)
        pendingBlockAction = null
        pendingKillAction = null
        launchBlockHandler.removeCallbacksAndMessages(null)
        unregisterReceiver(settingsReceiver)
        unregisterReceiver(screenStateReceiver)
        unregisterReceiver(batteryReceiver)
        settingsFlowJob?.cancel()
        launchBlockFlowJob?.cancel()
        stopBackTapDetector()
        if (::edgeViewManager.isInitialized) {
            edgeViewManager.removeEdgeViews()
        }
        if (::feedbackOverlayManager.isInitialized) {
            feedbackOverlayManager.release()
        }
        actionExecutor.cleanup()
        serviceScope.cancel()
        return super.onUnbind(intent)
    }

    private fun isScreenOn(): Boolean {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.isInteractive
    }

    override fun onGestureAction(action: GestureAction, launchAppTarget: String?, useFreeform: Boolean, remindMinutes: Int?) {
        // 动作可能切走界面导致触摸序列中断，延迟兜底复位，不打断正在播的淡出
        if (::feedbackOverlayManager.isInitialized) {
            feedbackOverlayManager.scheduleDismiss()
        }
        actionExecutor.performAction(action, settings, launchAppTarget, useFreeform, remindMinutes)
    }

    private suspend fun loadSettings() {
        val prefs = gestureDataStore.data.first()
        settings = prefs.toGestureSettingsState()
    }

    fun refreshSettings() {
        requestGestureSync()
    }
}
