package com.edgegesture.evilgodxu.screens.gesture.service

// WECHAT_SAFE_TEMPLATE_STUB
// 安全降级：自由窗口（HiddenApiBypass / setLaunchWindowingMode 隐藏 API）已完全移除。
// 保留 launch(packageName, useFreeform) 签名，调用方与 UI 开关零改动；
// useFreeform 被忽略，一律走官方 startActivity 常规启动。

import android.content.Context
import android.content.Intent

class FreeformAppLauncher(private val context: Context) {
    fun launch(packageName: String, useFreeform: Boolean = false): Boolean {
        return try {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)
                ?: return false
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }
}
