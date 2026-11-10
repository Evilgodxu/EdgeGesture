package com.edgegesture.evilgodxu.util

// WECHAT_SAFE_TEMPLATE_STUB
// 微信安全隔离层（本文件由 edge-fork-template 注入，非上游代码）。
// 铁律：绝不因本应用被微信风控或禁号。
// 原则：
//   1. 微信 / QQ / 企业微信前台时，无障碍事件一律早退，只读包名，绝不读控件树、绝不截图。
//   2. 任何涉及截图、读屏、强杀、隐藏 API 的动作，在受保护应用前台时一律拒绝执行。
//   3. 审计只记「已跳过事件次数」，绝不记录任何界面内容、文字、控件、图片。

object WeChatGuard {

    private val PROTECTED_PACKAGES = setOf(
        "com.tencent.mm",        // 微信
        "com.tencent.mobileqq",  // QQ
        "com.tencent.tim",       // TIM
        "com.tencent.wework",    // 企业微信
        "com.tencent.weixin"     // 微信（部分发行渠道）
    )

    // 受保护应用前台时禁止执行的动作（按 GestureAction.name 匹配，避免引入枚举依赖）
    private val UNSAFE_ACTIONS = setOf(
        "SCREENSHOT",       // 微信前台截图会命中「截图获取聊天记录」风控口径
        "TRANSLATE",        // 屏幕翻译（本模板已移除实现，双重保险）
        "FREEFORM_MODE",    // 隐藏 API 小窗（本模板已降级，双重保险）
        "KILL_APP",         // 强杀进程
        "TASK_PANEL"        // 任务面板（会覆盖显示在聊天界面上）
    )

    @Volatile
    private var foregroundPackage: String? = null
    private val skippedEvents = java.util.concurrent.atomic.AtomicLong(0)

    /** 只记录前台应用包名，不记录任何界面内容。 */
    fun noteForeground(pkg: String?) {
        foregroundPackage = pkg
    }

    fun isProtectedForeground(): Boolean {
        val p = foregroundPackage ?: return false
        return p in PROTECTED_PACKAGES
    }

    /** 所有无障碍事件入口必须第一时间调用；返回 true 表示必须立即 return。 */
    fun shouldSkip(pkg: CharSequence?): Boolean {
        val p = pkg?.toString() ?: return false
        return if (p in PROTECTED_PACKAGES) {
            skippedEvents.incrementAndGet()
            true
        } else {
            false
        }
    }

    fun isUnsafeAction(actionName: String): Boolean = actionName in UNSAFE_ACTIONS

    /** 供「关于 / 安全模式」页展示，仅一个计数，无任何内容。 */
    fun skippedEventCount(): Long = skippedEvents.get()
}
