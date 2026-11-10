package com.edgegesture.evilgodxu.data.gesture

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

// 扩展面板槽位：应用包名 / 快捷方式目标。二者互斥，一个槽位只存一种。
object ExpandPanelSettingsKeys {
    private const val PREFIX = "expand_panel_shortcut_"

    val SHORTCUT_1 = stringPreferencesKey("${PREFIX}1")
    val SHORTCUT_2 = stringPreferencesKey("${PREFIX}2")
    val SHORTCUT_3 = stringPreferencesKey("${PREFIX}3")
    val SHORTCUT_4 = stringPreferencesKey("${PREFIX}4")
    val SHORTCUT_5 = stringPreferencesKey("${PREFIX}5")
    val SHORTCUT_6 = stringPreferencesKey("${PREFIX}6")
    val SHORTCUT_7 = stringPreferencesKey("${PREFIX}7")
    val SHORTCUT_8 = stringPreferencesKey("${PREFIX}8")

    val ALL_KEYS = listOf(SHORTCUT_1, SHORTCUT_2, SHORTCUT_3, SHORTCUT_4, SHORTCUT_5, SHORTCUT_6, SHORTCUT_7, SHORTCUT_8)
}

// 【EG-FEATURE 5.2.2-11】槽位快捷方式目标（Intent URI）与展示名，按槽位独立
object ExpandPanelTargetKeys {
    private const val PREFIX = "expand_panel_target_"
    val ALL_KEYS: List<Preferences.Key<String>> =
        (1..8).map { stringPreferencesKey("$PREFIX$it") }

    fun forSlot(index: Int): Preferences.Key<String>? = ALL_KEYS.getOrNull(index)
}

object ExpandPanelLabelKeys {
    private const val PREFIX = "expand_panel_label_"
    val ALL_KEYS: List<Preferences.Key<String>> =
        (1..8).map { stringPreferencesKey("$PREFIX$it") }

    fun forSlot(index: Int): Preferences.Key<String>? = ALL_KEYS.getOrNull(index)
}

// 扩展面板快捷方式小窗启动开关存储键
object ExpandPanelFreeformKeys {
    private const val PREFIX = "expand_panel_shortcut_freeform_"

    val FREEFORM_1 = booleanPreferencesKey("${PREFIX}1")
    val FREEFORM_2 = booleanPreferencesKey("${PREFIX}2")
    val FREEFORM_3 = booleanPreferencesKey("${PREFIX}3")
    val FREEFORM_4 = booleanPreferencesKey("${PREFIX}4")
    val FREEFORM_5 = booleanPreferencesKey("${PREFIX}5")
    val FREEFORM_6 = booleanPreferencesKey("${PREFIX}6")
    val FREEFORM_7 = booleanPreferencesKey("${PREFIX}7")
    val FREEFORM_8 = booleanPreferencesKey("${PREFIX}8")

    val ALL_KEYS = listOf(FREEFORM_1, FREEFORM_2, FREEFORM_3, FREEFORM_4, FREEFORM_5, FREEFORM_6, FREEFORM_7, FREEFORM_8)
}

// 扩展面板槽位状态
data class ExpandPanelShortcutsState(
    val shortcuts: List<String?> = List(8) { null },
    val freeformFlags: List<Boolean> = List(8) { false },
    val shortcutUris: List<String?> = List(8) { null },
    val shortcutLabels: List<String?> = List(8) { null }
)

// 扩展面板槽位数据流
fun Context.expandPanelShortcutsFlow(): Flow<ExpandPanelShortcutsState> = gestureDataStore.data.map { prefs ->
    val uris = ExpandPanelTargetKeys.ALL_KEYS.map { key -> prefs[key] }
    ExpandPanelShortcutsState(
        // 快捷方式优先：即便旧数据里残留包名，也一律按快捷方式槽位解释
        shortcuts = ExpandPanelSettingsKeys.ALL_KEYS.mapIndexed { index, key ->
            if (uris.getOrNull(index) != null) null else prefs[key]
        },
        freeformFlags = ExpandPanelFreeformKeys.ALL_KEYS.map { key -> prefs[key] ?: false },
        shortcutUris = uris,
        shortcutLabels = ExpandPanelLabelKeys.ALL_KEYS.map { key -> prefs[key] }
    )
}

// 保存应用：清掉该槽位的快捷方式目标。packageName == null 表示清空整个槽位。
suspend fun Context.saveExpandPanelShortcut(index: Int, packageName: String?) = withContext(Dispatchers.IO) {
    val key = ExpandPanelSettingsKeys.ALL_KEYS.getOrNull(index) ?: return@withContext
    val target = ExpandPanelTargetKeys.forSlot(index)
    val label = ExpandPanelLabelKeys.forSlot(index)
    gestureDataStore.edit { prefs ->
        if (target != null) prefs.minusAssign(target)
        if (label != null) prefs.minusAssign(label)
        if (packageName == null) {
            prefs.minusAssign(key)
            val freeform = ExpandPanelFreeformKeys.ALL_KEYS.getOrNull(index)
            if (freeform != null) prefs.minusAssign(freeform)
        } else {
            prefs[key] = packageName
        }
    }
}

// 保存单个快捷方式的小窗启动开关
suspend fun Context.saveExpandPanelShortcutFreeform(index: Int, enabled: Boolean) = withContext(Dispatchers.IO) {
    val key = ExpandPanelFreeformKeys.ALL_KEYS.getOrNull(index) ?: return@withContext
    gestureDataStore.edit { prefs ->
        if (enabled) {
            prefs[key] = true
        } else {
            prefs.minusAssign(key)
        }
    }
}

// 【EG-FEATURE 5.2.2-11】保存快捷方式目标：清掉该槽位的应用包名与小窗开关
suspend fun Context.saveExpandPanelTarget(index: Int, uri: String, label: String) = withContext(Dispatchers.IO) {
    val target = ExpandPanelTargetKeys.forSlot(index) ?: return@withContext
    val name = ExpandPanelLabelKeys.forSlot(index) ?: return@withContext
    gestureDataStore.edit { prefs ->
        val app = ExpandPanelSettingsKeys.ALL_KEYS.getOrNull(index)
        if (app != null) prefs.minusAssign(app)
        val freeform = ExpandPanelFreeformKeys.ALL_KEYS.getOrNull(index)
        if (freeform != null) prefs.minusAssign(freeform)
        prefs[target] = uri
        prefs[name] = label
    }
}

// 清空单个槽位（应用 / 快捷方式 / 小窗开关全部移除）
suspend fun Context.clearExpandPanelSlot(index: Int) = withContext(Dispatchers.IO) {
    val app = ExpandPanelSettingsKeys.ALL_KEYS.getOrNull(index)
    val freeform = ExpandPanelFreeformKeys.ALL_KEYS.getOrNull(index)
    val target = ExpandPanelTargetKeys.forSlot(index)
    val label = ExpandPanelLabelKeys.forSlot(index)
    gestureDataStore.edit { prefs ->
        if (app != null) prefs.minusAssign(app)
        if (freeform != null) prefs.minusAssign(freeform)
        if (target != null) prefs.minusAssign(target)
        if (label != null) prefs.minusAssign(label)
    }
}

// 重置所有槽位
suspend fun Context.resetExpandPanelShortcuts() = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        ExpandPanelSettingsKeys.ALL_KEYS.forEach { key -> prefs.minusAssign(key) }
        ExpandPanelFreeformKeys.ALL_KEYS.forEach { key -> prefs.minusAssign(key) }
        ExpandPanelTargetKeys.ALL_KEYS.forEach { key -> prefs.minusAssign(key) }
        ExpandPanelLabelKeys.ALL_KEYS.forEach { key -> prefs.minusAssign(key) }
    }
}

// 清理指定包名的槽位（应用卸载时调用）
suspend fun Context.clearExpandPanelShortcut(packageName: String) = withContext(Dispatchers.IO) {
    gestureDataStore.edit { prefs ->
        ExpandPanelSettingsKeys.ALL_KEYS.forEachIndexed { index, key ->
            if (prefs[key] == packageName) {
                prefs.minusAssign(key)
                val freeformKey = ExpandPanelFreeformKeys.ALL_KEYS.getOrNull(index)
                if (freeformKey != null) prefs.minusAssign(freeformKey)
            }
        }
        ExpandPanelTargetKeys.ALL_KEYS.forEachIndexed { index, key ->
            if (prefs[key]?.contains(packageName) == true) {
                prefs.minusAssign(key)
                val labelKey = ExpandPanelLabelKeys.ALL_KEYS.getOrNull(index)
                if (labelKey != null) prefs.minusAssign(labelKey)
            }
        }
    }
}
