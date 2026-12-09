package com.edgegesture.evilgodxu.util

/**
 * 【EG-FEATURE】功能层的微信前台二次拦截（只加严，不放松）。
 *
 * 铁律：绝不因本应用被微信风控或禁号。真正的防线是 4 个能力位全 false /
 * flagDefault / WeChatGuard.shouldSkip() 事件入口早退 / 零读屏截屏注入，
 * 与 startActivity 无关。这里刻意不修改减法层的 WeChatGuard.kt stub
 * （它是铁律闸门的校验对象），只按 GestureAction.name 字符串判断：
 * 不引用任何微信包名、不读控件树、不截图、不注入手势、不记录界面内容。
 *
 * 【5.3.0-28】按风险重新归类：微信没有能力禁止别的应用 startActivity，
 * 同类动作 LAUNCH_APP / LAST_APP / WECHAT_SCAN / ALIPAY_SCAN /
 * VOICE_ASSISTANT 一直放行。故 SHORTCUT / CAMERA / INPUT_METHOD_PICKER /
 * APP_INFO 一并放开，与「主动切走应用」口径对齐；此处只保留会在受保护
 * 应用界面上方覆盖系统面板、或改变窗口状态的动作。媒体播放/暂停属于
 * 与上一曲/下一曲同级的媒体键，不在拦截列表内。
 */
object FeatureActionGuard {

    private val BLOCKED_IN_PROTECTED_FOREGROUND = setOf(
        "NOTIFICATIONS",           // 通知栏会覆盖聊天界面
        "QUICK_SETTINGS",          // 快速设置面板
        "TOGGLE_SPLIT_SCREEN",     // 改变窗口状态
        "SHOW_VOLUME_CONTROL",     // 音量面板
        "TOGGLE_AUTO_ROTATION",    // 改变系统显示状态
        // 【EG-FEATURE】4 路音量分流：会弹系统面板，微信前台一律不执行
        "VOICE_CALL_VOLUME",
        "NOTIFICATION_VOLUME",
        "SYSTEM_VOLUME",
        "MEDIA_VOLUME"
    )

    fun shouldBlock(actionName: String): Boolean = actionName in BLOCKED_IN_PROTECTED_FOREGROUND
}
