package com.edgegesture.evilgodxu.data.gesture

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.content.res.XmlResourceParser
import android.net.Uri
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.edgegesture.evilgodxu.R
import org.xmlpull.v1.XmlPullParser

/**
 * 【EG-FEATURE】通用快捷方式目录（参考 MyGesture / Vivid 的 Shortcut 动作）。
 *
 * 四条公开来源，合并成一个可搜索的单列列表：
 *   ⓪ 峦鸣抽屉：每个抽屉是 ShortcutManagerCompat 发布的【动态】快捷方式，
 *      普通 App 无权用 LauncherApps 枚举。抽屉为第三方留下的是
 *      ACTION_CREATE_SHORTCUT 选择器（CreateShortcutActivity，返回带
 *      folderdrawer://collection/<id> 的 Intent）与 CollectionLauncherActivity
 *      公开路由。这里把选择器结果记住，形成可直接点选、可搜索的抽屉条目。
 *   ① 内置保底入口：少量稳定入口，用 egbuiltin: 标记交给执行器复用已有实现；
 *   ② 静态 App Shortcuts：读取目标应用 Manifest 声明的 android.app.shortcuts
 *      元数据（shortcuts.xml），解析 shortcutId / 标签 / intent 后自行构造 Intent；
 *   ③ 传统 picker：queryIntentActivities(ACTION_CREATE_SHORTCUT) 列出所有可
 *      「创建快捷方式」的 Activity，由用户配置后取回 EXTRA_SHORTCUT_INTENT。
 *
 * 铁律：不读控件树、不截屏、不注入手势、不调用 shell / 隐藏 API、不申请默认
 * 桌面角色、不新增任何权限，也不接触受保护应用的界面内容。仅使用 PackageManager
 * 的公开查询能力与公开 Intent 启动；抽屉入口属于 SHORTCUT 动作，微信前台仍由
 * FeatureActionGuard 静默拦截。
 *
 * 已知边界：② 只能拿到静态快捷方式，动态 / 固定快捷方式拿不到；指向未导出
 * Activity 的条目无法由第三方启动，这里会标记 launchable=false 供 UI 置灰。
 * ③ 在 Android 8+ 有部分应用改返回 EXTRA_PIN_ITEM_REQUEST，非桌面应用接不住，
 * 这类 picker 的结果会被忽略。⓪ 的抽屉列表需要用户先在抽屉自己的选择器里
 * 选一次，之后即可在本列表中直接复用。
 */
data class ShortcutItem(
    val id: String,
    val label: String,
    val group: Int,
    val uri: String,
    val launchable: Boolean,
    val pickerComponent: String? = null
)

object ShortcutCatalog {
    const val GROUP_BUILTIN = 0
    const val GROUP_STATIC = 1
    const val GROUP_PICKER = 2
    const val GROUP_DRAWER = 3

    private const val META_SHORTCUTS = "android.app.shortcuts"
    private const val URI_SEPARATOR = "\n"

    // 峦鸣抽屉（afoocn/luanmingAPPsDrawer）公开约定，见其 Manifest / CollectionLauncherActivity
    private const val DRAWER_PKG = "com.fengnian.folderdrawer"
    private const val DRAWER_LAUNCHER = "$DRAWER_PKG.CollectionLauncherActivity"
    private const val DRAWER_PICKER = "$DRAWER_PKG.CreateShortcutActivity"
    private const val DRAWER_ACTION = "com.fengnian.folderdrawer.LAUNCH_COLLECTION"
    private const val DRAWER_DATA_PREFIX = "folderdrawer://collection/"
    private const val DRAWER_EXTRA_ID = "collection_id"
    private const val DRAWER_DIALER_ID = -2L
    private const val MAX_SAVED_DRAWERS = 30

    /**
     * 汇总四条来源，顺序即 UI 展示顺序（抽屉置顶）。在 IO 线程调用。
     * prefs 由调用方一次性读出，避免重复订阅 DataStore。
     */
    fun load(context: Context, prefs: Preferences): List<ShortcutItem> = buildList {
        addAll(drawerEntries(context, prefs))
        addAll(builtinEntries(context))
        addAll(staticShortcuts(context))
        addAll(
            legacyPickers(context).filterNot { it.pickerComponent == "$DRAWER_PKG/$DRAWER_PICKER" }
        )
    }

    /**
     * 【EG-FEATURE 5.2.2-10】当前槽位已选中的快捷方式展示名，供选择器顶部提示。
     * slotKey 是动作存储键名（如 right_double_tap）；只在纯旧配置时回落全局键。
     */
    fun currentLabel(prefs: Preferences, slotKey: String): String? {
        if (slotKey.isNotBlank()) {
            prefs[GestureSettingsKeys.shortcutLabelKey(slotKey)]
                ?.takeIf { it.isNotBlank() }?.let { return it }
        }
        // 【5.3.3-34】与执行器口径一致：本槽位没有标签时回落到旧全局标签，
        // 不再因「其它槽位存在按槽位键」就把显示名藏起来。
        return prefs[GestureSettingsKeys.SHORTCUT_LABEL]?.takeIf { it.isNotBlank() }
    }

    /**
     * 【EG-FEATURE 5.2.2-10】保存选中的快捷方式：目标按手势槽位独立存储，
     * 抽屉「已添加」池仍全局共享（它本就是所有手势共用的候选列表）。
     */
    suspend fun saveSelection(context: Context, slotKey: String, uri: String, label: String) {
        if (slotKey.isBlank()) {
            saveToKeys(
                context,
                GestureSettingsKeys.SHORTCUT_INTENT_URI,
                GestureSettingsKeys.SHORTCUT_LABEL,
                uri,
                label
            )
        } else {
            saveToKeys(
                context,
                GestureSettingsKeys.shortcutTargetKey(slotKey),
                GestureSettingsKeys.shortcutLabelKey(slotKey),
                uri,
                label
            )
        }
    }

    /**
     * 【EG-FEATURE 5.2.2-11】把选中的快捷方式写入任意一对「目标 / 标签」键。
     * 手势槽位与扩展面板槽位共用这段逻辑，抽屉「已添加」池仍然全局共享。
     */
    suspend fun saveToKeys(
        context: Context,
        targetKey: Preferences.Key<String>,
        labelKey: Preferences.Key<String>,
        uri: String,
        label: String
    ) {
        context.gestureDataStore.edit { prefs ->
            prefs[targetKey] = uri
            prefs[labelKey] = label
            if (isDrawerCollection(uri)) {
                val saved = parseSaved(prefs[GestureSettingsKeys.SHORTCUT_SAVED_ENTRIES].orEmpty())
                    .toMutableList()
                saved.removeAll { it.second == uri }
                saved.add(0, sanitizeLabel(label) to uri)
                prefs[GestureSettingsKeys.SHORTCUT_SAVED_ENTRIES] = saved
                    .take(MAX_SAVED_DRAWERS)
                    .joinToString(URI_SEPARATOR) { "${it.first}\t${it.second}" }
            }
        }
    }

    // ---------- ⓪ 峦鸣抽屉 ----------

    private fun drawerEntries(context: Context, prefs: Preferences): List<ShortcutItem> {
        val pm = context.packageManager
        val installed = try {
            pm.getApplicationInfo(DRAWER_PKG, 0).enabled
        } catch (e: Exception) {
            false
        }
        if (!installed) return emptyList()

        val result = mutableListOf<ShortcutItem>()
        val pickerComponent = "$DRAWER_PKG/$DRAWER_PICKER"
        val pickerExported = try {
            pm.getActivityInfo(ComponentName(DRAWER_PKG, DRAWER_PICKER), 0).exported
        } catch (e: Exception) {
            false
        }
        result.add(
            ShortcutItem(
                id = "drawer:pick",
                label = context.getString(R.string.shortcut_drawer_pick),
                group = GROUP_DRAWER,
                uri = "",
                launchable = pickerExported,
                pickerComponent = pickerComponent
            )
        )

        val dialerUri = drawerCollectionUri(DRAWER_DIALER_ID)
        result.add(
            ShortcutItem(
                id = "drawer:dialer",
                label = context.getString(R.string.shortcut_drawer_dialer),
                group = GROUP_DRAWER,
                uri = dialerUri,
                launchable = isLaunchable(pm, dialerUri)
            )
        )

        parseSaved(prefs[GestureSettingsKeys.SHORTCUT_SAVED_ENTRIES].orEmpty())
            .forEach { (name, uri) ->
                result.add(
                    ShortcutItem(
                        id = "drawer:saved:$uri",
                        label = context.getString(R.string.shortcut_drawer_saved_prefix, name),
                        group = GROUP_DRAWER,
                        uri = uri,
                        launchable = isLaunchable(pm, uri)
                    )
                )
            }
        return result
    }

    /** 按抽屉源码里的公开约定构造 Intent URI：显式组件 + data URI + id extra。 */
    private fun drawerCollectionUri(id: Long): String = Intent()
        .setClassName(DRAWER_PKG, DRAWER_LAUNCHER)
        .setAction(DRAWER_ACTION)
        .setData(Uri.parse("$DRAWER_DATA_PREFIX$id"))
        .putExtra(DRAWER_EXTRA_ID, id)
        .addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_NO_ANIMATION
        )
        .toUri(0)

    private fun isDrawerCollection(uri: String): Boolean =
        uri.contains(DRAWER_DATA_PREFIX) && uri.contains(DRAWER_PKG)

    private fun sanitizeLabel(label: String): String =
        label.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ').trim().take(60)

    private fun parseSaved(raw: String): List<Pair<String, String>> =
        raw.split(URI_SEPARATOR).mapNotNull { line ->
            val pos = line.indexOf('\t')
            if (pos <= 0) return@mapNotNull null
            val name = line.substring(0, pos).trim()
            val uri = line.substring(pos + 1).trim()
            if (name.isEmpty() || uri.isEmpty()) null else name to uri
        }

    // ---------- ① 内置保底入口 ----------

    private fun builtinEntries(context: Context): List<ShortcutItem> = listOf(
        builtin(context, "wechat_scan", R.string.shortcut_builtin_wechat_scan, "egbuiltin:wechat_scan", null),
        builtin(context, "alipay_scan", R.string.shortcut_builtin_alipay_scan, "egbuiltin:alipay_scan", null),
        builtin(context, "alipay_pay", R.string.shortcut_builtin_alipay_pay,
            "alipays://platformapi/startapp?appId=20000056", "alipays://platformapi/startapp?appId=20000056"),
        builtin(context, "camera", R.string.shortcut_builtin_camera, "egbuiltin:camera", null)
    )

    private fun builtin(
        context: Context,
        id: String,
        labelRes: Int,
        uri: String,
        schemeProbe: String?
    ): ShortcutItem {
        val launchable = if (schemeProbe == null) true else {
            try {
                context.packageManager.resolveActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(schemeProbe)), 0
                ) != null
            } catch (e: Exception) {
                false
            }
        }
        return ShortcutItem(id, context.getString(labelRes), GROUP_BUILTIN, uri, launchable)
    }

    // ---------- ② 静态 App Shortcuts ----------

    private fun staticShortcuts(context: Context): List<ShortcutItem> {
        val pm = context.packageManager
        val launchers = try {
            pm.queryIntentActivities(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),
                PackageManager.GET_META_DATA
            )
        } catch (e: Exception) {
            return emptyList()
        }
        val result = mutableListOf<ShortcutItem>()
        for (resolve in launchers) {
            val ai = resolve.activityInfo ?: continue
            val pkg = ai.packageName
            val parser = try {
                ai.loadXmlMetaData(pm, META_SHORTCUTS)
            } catch (e: Exception) {
                null
            } ?: continue
            try {
                val resources = try {
                    pm.getResourcesForApplication(pkg)
                } catch (e: Exception) {
                    null
                }
                val appLabel = try {
                    pm.getApplicationLabel(ai.applicationInfo).toString()
                } catch (e: Exception) {
                    pkg
                }
                var currentId: String? = null
                var currentLabel: String? = null
                var currentEnabled = true
                var currentIntents = mutableListOf<Intent>()

                fun flush() {
                    val sid = currentId
                    if (sid != null && currentEnabled && currentIntents.isNotEmpty()) {
                        val intents = currentIntents.toList()
                        result.add(
                            ShortcutItem(
                                id = "static:$pkg/$sid",
                                label = "$appLabel · ${currentLabel ?: sid}",
                                group = GROUP_STATIC,
                                uri = intents.joinToString(URI_SEPARATOR) { it.toUri(0) },
                                launchable = intents.all { isLaunchable(pm, it) }
                            )
                        )
                    }
                    currentId = null
                    currentLabel = null
                    currentEnabled = true
                    currentIntents = mutableListOf()
                }

                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT) {
                    if (event == XmlPullParser.START_TAG) {
                        when (parser.name) {
                            "shortcut" -> {
                                flush()
                                currentId = rawAttr(parser, "shortcutId")
                                currentLabel = textAttr(parser, "shortcutShortLabel", resources)
                                    ?: textAttr(parser, "shortcutLongLabel", resources)
                                currentEnabled = boolAttr(parser, "enabled", true)
                            }
                            "intent" -> {
                                currentIntents.add(parseShortcutIntent(parser, pkg, resources))
                            }
                            "extra" -> {
                                val key = rawAttr(parser, "key")
                                val value = textAttr(parser, "value", resources)
                                if (key != null && value != null && currentIntents.isNotEmpty()) {
                                    currentIntents.last().putExtra(key, value)
                                }
                            }
                        }
                    } else if (event == XmlPullParser.END_TAG && parser.name == "shortcut") {
                        flush()
                    }
                    event = parser.next()
                }
            } catch (e: Exception) {
                // 单个应用解析失败（命名空间/格式差异）不影响其余应用
            } finally {
                parser.close()
            }
        }
        return result.distinctBy { it.id }
    }

    private fun parseShortcutIntent(
        parser: XmlResourceParser,
        hostPackage: String,
        resources: Resources?
    ): Intent {
        val intent = Intent()
        rawAttr(parser, "action")?.let { intent.action = it }
        val targetPackage = rawAttr(parser, "targetPackage") ?: hostPackage
        val targetClass = rawAttr(parser, "targetClass")
        if (!targetClass.isNullOrEmpty()) {
            val cls = if (targetClass.startsWith(".")) targetPackage + targetClass else targetClass
            intent.setClassName(targetPackage, cls)
        }
        val data = rawAttr(parser, "data")
        val type = rawAttr(parser, "type")
        when {
            data != null && type != null -> intent.setDataAndType(Uri.parse(data), type)
            data != null -> intent.data = Uri.parse(data)
            type != null -> intent.type = type
        }
        rawAttr(parser, "categories")
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.forEach { intent.addCategory(it) }
        // <extra> 子标签由外层循环附加到本 Intent 上
        return intent
    }

    // ---------- ③ 传统 ACTION_CREATE_SHORTCUT picker ----------

    private fun legacyPickers(context: Context): List<ShortcutItem> {
        val pm = context.packageManager
        val activities = try {
            pm.queryIntentActivities(Intent(Intent.ACTION_CREATE_SHORTCUT), 0)
        } catch (e: Exception) {
            return emptyList()
        }
        return activities.mapNotNull { resolve ->
            val ai = resolve.activityInfo ?: return@mapNotNull null
            val name = try {
                resolve.loadLabel(pm).toString()
            } catch (e: Exception) {
                ai.packageName
            }
            ShortcutItem(
                id = "picker:${ai.packageName}/${ai.name}",
                label = context.getString(R.string.shortcut_picker_prefix, name),
                group = GROUP_PICKER,
                uri = "",
                launchable = ai.exported,
                pickerComponent = "${ai.packageName}/${ai.name}"
            )
        }.distinctBy { it.id }
    }

    // ---------- 公共工具 ----------

    /** 只对可解析、且目标组件已导出的 Intent 判为可启动，供 UI 置灰死项。 */
    private fun isLaunchable(pm: PackageManager, uri: String): Boolean {
        return try {
            isLaunchable(pm, Intent.parseUri(uri, 0))
        } catch (e: Exception) {
            false
        }
    }

    private fun isLaunchable(pm: PackageManager, intent: Intent): Boolean {
        return try {
            val component = intent.component
            if (component != null) {
                val info = pm.getActivityInfo(component, 0)
                if (!info.exported) return false
            }
            pm.resolveActivity(intent, 0) != null
        } catch (e: Exception) {
            false
        }
    }

    private fun attrIndex(parser: XmlResourceParser, name: String): Int {
        for (i in 0 until parser.attributeCount) {
            val n = parser.getAttributeName(i)
            if (n == name || n.substringAfterLast(":") == name) return i
        }
        return -1
    }

    private fun rawAttr(parser: XmlResourceParser, name: String): String? {
        val i = attrIndex(parser, name)
        return if (i >= 0) parser.getAttributeValue(i) else null
    }

    /** 属性可能是字面字符串，也可能是 @string 引用，两种情况都尽量还原成文本。 */
    private fun textAttr(parser: XmlResourceParser, name: String, resources: Resources?): String? {
        val i = attrIndex(parser, name)
        if (i < 0) return null
        val resId = parser.getAttributeResourceValue(i, 0)
        if (resId != 0 && resources != null) {
            try {
                return resources.getString(resId)
            } catch (e: Exception) {
                // 落到原始值
            }
        }
        val raw = parser.getAttributeValue(i)
        return if (raw != null && raw.startsWith("@")) null else raw
    }

    private fun boolAttr(parser: XmlResourceParser, name: String, fallback: Boolean): Boolean {
        val i = attrIndex(parser, name)
        return if (i >= 0) parser.getAttributeBooleanValue(i, fallback) else fallback
    }
}

/**
 * 【EG-FEATURE】按已保存的 Intent URI 启动快捷方式。
 * 多个 URI 表示快捷方式声明的返回栈，用 startActivities 还原；
 * 目标组件未导出或已消失时捕获异常并降级为打开该应用主界面。
 */
object ShortcutLauncher {
    fun launch(context: Context, stored: String): Boolean {
        val parts = stored.split("\n").map { it.trim() }.filter { it.isNotBlank() }
        if (parts.isEmpty()) return false
        return try {
            val intents = parts.map {
                Intent.parseUri(it, 0).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            }
            if (intents.size == 1) {
                context.startActivity(intents.first())
            } else {
                context.startActivities(intents.toTypedArray())
            }
            true
        } catch (e: Exception) {
            fallback(context, parts)
        }
    }

    /** 【5.3.3-34】多段返回栈里从后往前找第一份带显式组件的 Intent，避免只取最后一段时拿不到包名。 */
    private fun fallback(context: Context, parts: List<String>): Boolean {
        return try {
            val pkg = parts.asReversed().firstNotNullOfOrNull { part ->
                runCatching { Intent.parseUri(part, 0).component?.packageName }.getOrNull()
            }
            val main = if (pkg != null) context.packageManager.getLaunchIntentForPackage(pkg) else null
            if (main == null) {
                false
            } else {
                main.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(main)
                true
            }
        } catch (e: Exception) {
            false
        }
    }
}
