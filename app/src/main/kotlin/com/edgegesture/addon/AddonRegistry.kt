package com.edgegesture.addon

// EDGE_GESTURE_ADDON_REGISTRY
// 本文件由 edge-fork-template / apply_addon.py 按 addon-plan.json 生成，请勿手工修改。
// 加法层唯一注册表：上游只打 2 个孔，之后新增功能只改模块与 enabled_modules。
// 铁律：模块永远拿不到事件对象、控件树、截图或按键内容，只能收到一个无参数的通知。
// 受保护应用前台时一律不转发、不计数，由 WeChatGuard 单点裁决。

import android.content.Context
import com.edgegesture.evilgodxu.util.WeChatGuard

interface EdgeAddon {
    val id: String
    fun onServiceConnected(context: Context) {}
    fun dispatchEvent() {}
}

object AddonRegistry {

    private val eventCounter = java.util.concurrent.atomic.AtomicLong(0)

    private val addons: List<EdgeAddon> = listOf(
        com.edgegesture.addon.diagnostics.DiagnosticsAddon,  // diagnostics
    )

    private fun allowed(): Boolean = !WeChatGuard.isProtectedForeground()

    fun onServiceConnected(context: Context) {
        if (!allowed()) return
        addons.forEach { addon ->
            runCatching { addon.onServiceConnected(context) }
                .onFailure { android.util.Log.w("EdgeGesture/Addon", "attach failed: " + addon.id) }
        }
    }

    fun dispatchEvent() {
        if (!allowed()) return
        eventCounter.incrementAndGet()
        addons.forEach { addon -> runCatching { addon.dispatchEvent() } }
    }

    fun eventCount(): Long = eventCounter.get()

    fun activeIds(): List<String> = addons.map { it.id }
}
