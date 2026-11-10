package com.edgegesture.addon.diagnostics

// EDGE_GESTURE_ADDON_MODULE
// 示例模块：只证明「模块能被挂上、能被卸载、能过铁律校验」。
// 不读取任何界面内容、文字、控件、截图、按键；只写一个日志计数。

import android.content.Context
import android.util.Log
import com.edgegesture.addon.AddonRegistry
import com.edgegesture.addon.EdgeAddon

object DiagnosticsAddon : EdgeAddon {

    override val id: String = "diagnostics"

    override fun onServiceConnected(context: Context) {
        Log.i("EdgeGesture/Addon", "attached: " + id + "; active=" + AddonRegistry.activeIds().size)
    }

    override fun dispatchEvent() {
        if (AddonRegistry.eventCount() == 1L) {
            Log.i("EdgeGesture/Addon", "event pipeline ready: " + id)
        }
    }
}
