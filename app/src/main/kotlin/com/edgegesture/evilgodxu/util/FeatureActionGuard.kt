package com.edgegesture.evilgodxu.util

/**
 * 【EG-FEATURE】功能层的微信前台二次拦截（只加严，不放松）。
 *
 * 铁律：绝不因本应用被微信风控或禁号。新增动作里，凡会在受保护应用
 * 界面上方覆盖系统面板、改变窗口状态、或主动拉起其它应用 / 应用内页面的，
 * 微信 / QQ / 企业微信前台时一律不执行；媒体播放/暂停属于与上一曲/下一曲
 * 同级的媒体键，不在拦截列表内。SHORTCUT 会主动切走界面，同样拦截。
 *
 * 这里刻意不修改减法层的 WeChatGuard.kt stub（它是铁律闸门的校验对象），
 * 只按 GestureAction.name 字符串判断：不引用任何微信包名、不读控件树、
 * 不截图、不注入手势、不记录任何界面内容。
 */
object FeatureActionGuard {

    private val BLOCKED_IN_PROTECTED_FOREGROUND = setOf(
        "NOTIFICATIONS",           // 通知栏会覆盖聊天界面
        "QUICK_SETTINGS",          // 快速设置面板
        "TOGGLE_SPLIT_SCREEN",     // 改变窗口状态
        "SHOW_VOLUME_CONTROL",     // 音量面板
        "TOGGLE_AUTO_ROTATION",    // 改变系统显示状态
        "CAMERA",                  // 主动拉起其它应用
        "INPUT_METHOD_PICKER",     // 主动拉起系统设置页
        "SHORTCUT",                // 【EG-FEATURE】通用快捷方式会主动切走当前界面
        // 【EG-FEATURE】4 路音量分流 + 当前应用信息：会弹系统面板 / 切走界面，微信前台一律不执行
        "VOICE_CALL_VOLUME",
        "NOTIFICATION_VOLUME",
        "SYSTEM_VOLUME",
        "MEDIA_VOLUME",
        "APP_INFO"
    )

    fun shouldBlock(actionName: String): Boolean = actionName in BLOCKED_IN_PROTECTED_FOREGROUND
}
