package com.edgegesture.evilgodxu.data.shizuku

// WECHAT_SAFE_TEMPLATE_STUB
// 安全空实现：Shizuku 杀进程 / shell 命令能力已完全移除。
// 保留与上游一致的公开签名（含 ShizukuState 与 listener 类型），使所有调用方零改动、
// 上游更新后仍能编译；但绝不 ping binder、绝不绑定 UserService、绝不执行任何 shell 命令。
// 注：rikka.shizuku:api 仅作为 OnRequestPermissionResultListener 类型占位保留，
//     provider / AIDL / UserService / Manifest provider 声明均已由模板删除。

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import rikka.shizuku.Shizuku

sealed class ShizukuState {
    data object NotInstalled : ShizukuState()
    data object NotRunning : ShizukuState()
    data object Waiting : ShizukuState()
    data object Granted : ShizukuState()
    data object Denied : ShizukuState()
}

object ShizukuManager {

    private val _state = MutableStateFlow<ShizukuState>(ShizukuState.NotInstalled)
    val state: StateFlow<ShizukuState> = _state.asStateFlow()

    fun init(context: Context) {}
    fun addPermissionListener(listener: Shizuku.OnRequestPermissionResultListener) {}
    fun removePermissionListener(listener: Shizuku.OnRequestPermissionResultListener) {}
    fun requestPermission(requestCode: Int) { _state.value = ShizukuState.Denied }
    fun isAvailable(): Boolean = false
    fun unbindUserService() {}

    fun executeCommand(command: String): Result<String> =
        Result.failure(IllegalStateException("shell execution disabled by WeChat-safe template"))

    fun removePackageTasks(packageName: String): Boolean = false
}
