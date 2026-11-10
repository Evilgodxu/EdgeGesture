package com.edgegesture.evilgodxu.screens.gesture.service

import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.graphics.drawable.Icon
import android.net.Uri
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.edgegesture.evilgodxu.R
import com.edgegesture.evilgodxu.data.gesture.gestureSettingsFlow
import com.edgegesture.evilgodxu.data.gesture.saveGestureEnabled
import com.edgegesture.evilgodxu.data.permission.PermissionMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 【EG-FEATURE 5.3.0-24】系统快速设置栏（Quick Settings）里的手势总开关磁贴。
 *
 * 语义与设置页总开关完全一致：直接读写既有的 `gesture_enabled` 键，
 * 生效链路复用服务层 `gestureSettingsFlow()` → `requestGestureSync()`。
 * 不新增偏好键、不新增权限、不执行任何手势动作、不读取窗口内容。
 *
 * 三态：
 *  · 无障碍未授权 → INACTIVE（可点），单击跳系统无障碍设置页，**不写键**；
 *  · 已授权 + 开 → ACTIVE，单击写 false；
 *  · 已授权 + 关 → INACTIVE，单击写 true。
 * 已核实：总开关置 false 只移除边缘 View，不会停用无障碍服务 / 不会掉系统授权，
 * 所以磁贴可以来回切，再打开不需要重新去系统设置页授权。
 *
 * 主动模式（ACTIVE_TILE）：只在磁贴可见 / 被点击 / requestListeningState 时
 * 短暂绑定，不 collect Flow、不轮询、不注册广播、不常驻监听。
 */
class GestureTileService : TileService() {

    override fun onTileAdded() {
        super.onTileAdded()
        TileService.requestListeningState(
            this,
            ComponentName(this, GestureTileService::class.java)
        )
    }

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        tileScope.launch {
            // 与设置页一致：授权判定同时看服务实例与系统设置串
            val granted = withContext(Dispatchers.IO) {
                PermissionMonitor(this@GestureTileService).isAccessibilityGranted()
            }
            if (!granted) {
                // 第三方应用无法代码开启无障碍服务，只能跳系统设置页
                val jump = Runnable { launchAccessibilitySettings() }
                if (isSecure) unlockAndRun(jump) else jump.run()
                return@launch
            }

            val current = withContext(Dispatchers.IO) {
                gestureSettingsFlow().first().gestureEnabled
            }
            val next = !current
            saveGestureEnabled(next)
            // 与设置页 onToggleService 保持一致：显式建/删边缘 View，
            // 不依赖 DataStore 写盘的异步完成，避免视觉残留
            if (next) {
                EdgeGestureAccessibilityService.startGesture(this@GestureTileService)
            } else {
                EdgeGestureAccessibilityService.stopGesture(this@GestureTileService)
            }
            applyTileState(granted = true, enabled = next)
            // 主动模式下让系统重新绑定一次，追平 DataStore 的最终值
            TileService.requestListeningState(
                this@GestureTileService,
                ComponentName(this@GestureTileService, GestureTileService::class.java)
            )
        }
    }

    /** onStartListening 时各读一次，不订阅、不轮询。 */
    private fun refreshTile() {
        tileScope.launch {
            val granted = withContext(Dispatchers.IO) {
                PermissionMonitor(this@GestureTileService).isAccessibilityGranted()
            }
            val enabled = withContext(Dispatchers.IO) {
                gestureSettingsFlow().first().gestureEnabled
            }
            applyTileState(granted, enabled)
        }
    }

    private fun applyTileState(granted: Boolean, enabled: Boolean) {
        val tile = qsTile ?: return
        tile.state = if (granted && enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.subtitle = getString(
            when {
                !granted -> R.string.qs_tile_subtitle_need_permission
                enabled -> R.string.qs_tile_subtitle_on
                else -> R.string.qs_tile_subtitle_off
            }
        )
        tile.icon = Icon.createWithResource(this, R.drawable.ic_qs_gesture)
        tile.updateTile()
    }

    /**
     * Android 14 / targetSdk 34+ 起传入 Intent 的那个重载调用即抛异常，
     * 必须使用 PendingIntent 重载并带 FLAG_ACTIVITY_NEW_TASK。
     * 逐个尝试候选页，全部失败再落到应用详情，沿用 5.3.0-18 的跳转回落思路。
     */
    private fun launchAccessibilitySettings() {
        val candidates = listOf(
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
            Intent(Settings.ACTION_SETTINGS),
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                .setData(Uri.parse("package:$packageName"))
        )
        candidates.forEachIndexed { index, candidate ->
            val intent = Intent(candidate).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val pending = PendingIntent.getActivity(
                this,
                0x5100 + index,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            try {
                startActivityAndCollapse(pending)
                return
            } catch (e: ActivityNotFoundException) {
                // 该 ROM 没有这个页面，尝试下一个候选
            } catch (e: SecurityException) {
                // 该 ROM 限制直接拉起此页面，尝试下一个候选
            } catch (e: Exception) {
                // PendingIntent 发送失败，继续回落
            }
        }
    }

    private companion object {
        // 磁贴是绑定服务，点击后系统可能很快解绑；协程只做「一次读 + 一次写 +
        // 一次刷磁贴」这类短任务，用进程级作用域保证写盘完成。它不是常驻监听：
        // 不 collect Flow、不轮询、不注册广播、不持有长时间运行任务。
        val tileScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    }
}
