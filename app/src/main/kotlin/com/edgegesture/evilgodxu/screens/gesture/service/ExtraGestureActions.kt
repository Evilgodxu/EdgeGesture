package com.edgegesture.evilgodxu.screens.gesture.service

import com.edgegesture.evilgodxu.log.CrashLogManager

/**
 * 【EG-FEATURE】补齐的系统动作实现（对应 Vivid Action Picker 的 App 分类）。
 *
 * 铁律约束：这里只调用 Android 公开 API —— 不读控件树、不截屏、不注入手势、
 * 不调用 shell / root / 隐藏 API，也不新增任何权限声明。
 * 刻意使用全限定名，避免引入新的 import 影响铁律闸门的符号解析。
 *
 * 微信 / QQ / 企业微信前台时，除「媒体播放/暂停」外的 7 项由 util/FeatureActionGuard
 * 在 AccessibilityActionExecutor.performAction 入口拦下，不在此处重复判断。
 */
object ExtraGestureActions {

    private const val TAG = "ExtraGestureActions"

    /** 媒体播放/暂停：与上一曲/下一曲一样走 AudioManager 的官方媒体键通道。 */
    fun mediaPlayPause(service: android.accessibilityservice.AccessibilityService) {
        try {
            val audio = service.getSystemService(android.content.Context.AUDIO_SERVICE)
                    as android.media.AudioManager
            audio.dispatchMediaKeyEvent(android.view.KeyEvent(
                android.view.KeyEvent.ACTION_DOWN,
                android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
            ))
            audio.dispatchMediaKeyEvent(android.view.KeyEvent(
                android.view.KeyEvent.ACTION_UP,
                android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
            ))
        } catch (e: Exception) {
            CrashLogManager.logException(TAG, "媒体播放/暂停失败", e)
        }
    }

    fun notifications(service: android.accessibilityservice.AccessibilityService) {
        try {
            service.performGlobalAction(
                android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS
            )
        } catch (e: Exception) {
            CrashLogManager.logException(TAG, "展开通知栏失败", e)
        }
    }

    fun quickSettings(service: android.accessibilityservice.AccessibilityService) {
        try {
            service.performGlobalAction(
                android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS
            )
        } catch (e: Exception) {
            CrashLogManager.logException(TAG, "展开快速设置失败", e)
        }
    }

    fun toggleSplitScreen(service: android.accessibilityservice.AccessibilityService) {
        try {
            service.performGlobalAction(
                android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN
            )
        } catch (e: Exception) {
            CrashLogManager.logException(TAG, "切换分屏失败", e)
        }
    }

    fun showVolumeControl(service: android.accessibilityservice.AccessibilityService) {
        try {
            val audio = service.getSystemService(android.content.Context.AUDIO_SERVICE)
                    as android.media.AudioManager
            audio.adjustStreamVolume(
                android.media.AudioManager.STREAM_MUSIC,
                android.media.AudioManager.ADJUST_SAME,
                android.media.AudioManager.FLAG_SHOW_UI
            )
        } catch (e: Exception) {
            CrashLogManager.logException(TAG, "显示音量面板失败", e)
        }
    }

    /** 自动旋转：需要 WRITE_SETTINGS，未授权时引导到系统设置页而不是静默失败。 */
    fun toggleAutoRotation(service: android.accessibilityservice.AccessibilityService) {
        try {
            if (!android.provider.Settings.System.canWrite(service)) {
                val intent = android.content.Intent(
                    android.provider.Settings.ACTION_MANAGE_WRITE_SETTINGS
                ).apply {
                    data = android.net.Uri.parse("package:${service.packageName}")
                    flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK
                }
                service.startActivity(intent)
                return
            }
            val resolver = service.contentResolver
            val current = android.provider.Settings.System.getInt(
                resolver,
                android.provider.Settings.System.ACCELEROMETER_ROTATION,
                0
            )
            android.provider.Settings.System.putInt(
                resolver,
                android.provider.Settings.System.ACCELEROMETER_ROTATION,
                if (current == 1) 0 else 1
            )
        } catch (e: Exception) {
            CrashLogManager.logException(TAG, "切换自动旋转失败", e)
        }
    }

    /** 相机：优先打开静态相机，无接收者时回退到拍照 Intent。 */
    fun camera(service: android.accessibilityservice.AccessibilityService) {
        try {
            service.startActivity(
                android.content.Intent(
                    android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA
                ).apply { flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK }
            )
        } catch (e: Exception) {
            try {
                service.startActivity(
                    android.content.Intent(
                        android.provider.MediaStore.ACTION_IMAGE_CAPTURE
                    ).apply { flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK }
                )
            } catch (e2: Exception) {
                CrashLogManager.logException(TAG, "启动相机失败", e2)
            }
        }
    }

    /** 输入法选择：第三方调用 showInputMethodPicker() 常静默失败，改用系统设置页。 */
    fun inputMethodPicker(service: android.accessibilityservice.AccessibilityService) {
        try {
            service.startActivity(
                android.content.Intent(
                    android.provider.Settings.ACTION_INPUT_METHOD_SETTINGS
                ).apply { flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK }
            )
        } catch (e: Exception) {
            CrashLogManager.logException(TAG, "打开输入法设置失败", e)
        }
    }
    /** 显示指定音频流的系统音量面板；ADJUST_SAME 不改变音量，只弹面板。 */
    private fun showStreamVolume(
        service: android.accessibilityservice.AccessibilityService,
        stream: Int
    ) {
        try {
            val audio = service.getSystemService(android.content.Context.AUDIO_SERVICE)
                    as android.media.AudioManager
            audio.adjustStreamVolume(
                stream,
                android.media.AudioManager.ADJUST_SAME,
                android.media.AudioManager.FLAG_SHOW_UI
            )
        } catch (e: Exception) {
            CrashLogManager.logException(TAG, "显示音量面板失败", e)
        }
    }

    fun voiceCallVolume(service: android.accessibilityservice.AccessibilityService) =
        showStreamVolume(service, android.media.AudioManager.STREAM_VOICE_CALL)

    fun notificationVolume(service: android.accessibilityservice.AccessibilityService) =
        showStreamVolume(service, android.media.AudioManager.STREAM_NOTIFICATION)

    fun systemVolume(service: android.accessibilityservice.AccessibilityService) =
        showStreamVolume(service, android.media.AudioManager.STREAM_SYSTEM)

    fun mediaVolume(service: android.accessibilityservice.AccessibilityService) =
        showStreamVolume(service, android.media.AudioManager.STREAM_MUSIC)

    /** 当前应用信息：只用无障碍事件记录的包名打开系统应用详情页，不读控件树。 */
    fun appInfo(service: android.accessibilityservice.AccessibilityService, packageName: String?) {
        try {
            val pkg = packageName?.takeIf { it.isNotBlank() } ?: service.packageName
            service.startActivity(
                android.content.Intent(
                    android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    android.net.Uri.parse("package:$pkg")
                ).apply { flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK }
            )
        } catch (e: Exception) {
            CrashLogManager.logException(TAG, "打开当前应用信息失败", e)
        }
    }
}
