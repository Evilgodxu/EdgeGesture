package com.edgegesture.evilgodxu.data.app

// 应用信息数据类
// 精简字段优化序列化性能和内存占用
// iconPath 为本地缓存图标路径，空表示未缓存
data class AppInfo(
    val packageName: String,
    val appName: String,
    val isSystemApp: Boolean,
    val iconPath: String = "",
)
