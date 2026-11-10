package com.edgegesture.evilgodxu.screens.gesture.components

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import com.edgegesture.evilgodxu.R
import com.edgegesture.evilgodxu.data.gesture.ShortcutCatalog
import com.edgegesture.evilgodxu.data.gesture.ShortcutItem
import com.edgegesture.evilgodxu.data.gesture.gestureDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 【EG-FEATURE】快捷方式选择器（单列滚动列表 + 顶部搜索）。
 *
 * 条目来自 ShortcutCatalog 的四条来源，搜索框按显示名 / 包名实时过滤；
 * 不可启动的条目标灰且不响应点击。选择结果写入 gestureDataStore。
 *
 * selectionKeys 非空时改为写入调用方指定的一对「目标 / 标签」键（扩展面板槽位），
 * 不再写手势槽位的 __shortcut_target；includeBuiltin=false 时隐藏内置保底入口。
 *
 * 注意：本组件使用 rememberLauncherForActivityResult，只能在 Activity 环境里用
 * （设置页）。悬浮面板运行在无障碍服务里，请用 expandpanel 包下不带 launcher 的
 * ExpandPanelShortcutPicker。
 */
@Suppress("DEPRECATION") // 旧式快捷方式常量在 minSdk 34 仍可用，仅高版本标记弃用
@Composable
fun ShortcutSelectionDialog(
    slotKey: String,
    onDismiss: () -> Unit,
    onConfirmed: () -> Unit,
    selectionKeys: Pair<Preferences.Key<String>, Preferences.Key<String>>? = null,
    includeBuiltin: Boolean = true
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var items by remember { mutableStateOf<List<ShortcutItem>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var selectedLabel by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(slotKey) {
        val prefs = withContext(Dispatchers.IO) { context.gestureDataStore.data.first() }
        selectedLabel = if (selectionKeys != null) {
            prefs[selectionKeys.second]?.takeIf { it.isNotBlank() }
        } else {
            ShortcutCatalog.currentLabel(prefs, slotKey)
        }
        items = withContext(Dispatchers.IO) { ShortcutCatalog.load(context, prefs) }
            .filter { includeBuiltin || it.group != ShortcutCatalog.GROUP_BUILTIN }
        loaded = true
    }

    val pickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        val data = result.data ?: return@rememberLauncherForActivityResult
        val target = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            data.getParcelableExtra(Intent.EXTRA_SHORTCUT_INTENT, Intent::class.java)
        } else {
            legacyShortcutIntent(data)
        }
        if (target != null) {
            val uri = target.toUri(0)
            val name = data.getStringExtra(Intent.EXTRA_SHORTCUT_NAME)
                ?: context.getString(R.string.shortcut_picker_title)
            scope.launch {
                // 抽屉选择器返回的 Intent 会被自动记住，下次直接出现在「峦鸣抽屉」分组
                if (selectionKeys != null) {
                    ShortcutCatalog.saveToKeys(
                        context, selectionKeys.first, selectionKeys.second, uri, name
                    )
                } else {
                    ShortcutCatalog.saveSelection(context, slotKey, uri, name)
                }
                onConfirmed()
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(R.string.shortcut_picker_title),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        },
        text = {
            ShortcutItemList(
                items = items,
                query = query,
                onQueryChange = { query = it },
                loaded = loaded,
                selectedLabel = selectedLabel,
                onItemClick = { item ->
                    val component = item.pickerComponent
                    if (component != null) {
                        val cn = ComponentName.unflattenFromString(component)
                        if (cn != null) {
                            pickerLauncher.launch(
                                Intent(Intent.ACTION_CREATE_SHORTCUT).setComponent(cn)
                            )
                        }
                    } else {
                        scope.launch {
                            if (selectionKeys != null) {
                                ShortcutCatalog.saveToKeys(
                                    context, selectionKeys.first, selectionKeys.second, item.uri, item.label
                                )
                            } else {
                                ShortcutCatalog.saveSelection(context, slotKey, item.uri, item.label)
                            }
                            onConfirmed()
                        }
                    }
                }
            )
        },
        confirmButton = {}
    )
}

/**
 * 【EG-FEATURE 5.2.2-11】抽出的列表 UI：设置页选择器与扩展面板共用，
 * 保证搜索 / 分组 / 置灰的行为完全一致。
 */
@Composable
fun ShortcutItemList(
    items: List<ShortcutItem>,
    query: String,
    onQueryChange: (String) -> Unit,
    loaded: Boolean,
    selectedLabel: String?,
    onItemClick: (ShortcutItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val shown = remember(items, query) {
        val q = query.trim()
        if (q.isEmpty()) items
        else items.filter { it.label.contains(q, ignoreCase = true) || it.id.contains(q, ignoreCase = true) }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            placeholder = { Text(stringResource(R.string.shortcut_search_hint)) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp)
        )
        selectedLabel?.let { name ->
            Text(
                text = stringResource(R.string.shortcut_current, name),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 8.dp, bottom = 6.dp),
                textAlign = TextAlign.Start,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when {
                !loaded -> {
                    Text(
                        stringResource(R.string.shortcut_loading),
                        modifier = Modifier.padding(16.dp)
                    )
                }
                items.isEmpty() -> {
                    Text(
                        stringResource(R.string.shortcut_empty),
                        modifier = Modifier.padding(16.dp)
                    )
                }
                shown.isEmpty() -> {
                    Text(
                        stringResource(R.string.shortcut_search_empty),
                        modifier = Modifier.padding(16.dp)
                    )
                }
                else -> {
                    shown.forEachIndexed { index, item ->
                        if (index == 0 || shown[index - 1].group != item.group) {
                            Text(
                                text = stringResource(
                                    when (item.group) {
                                        ShortcutCatalog.GROUP_DRAWER -> R.string.shortcut_group_drawer
                                        ShortcutCatalog.GROUP_BUILTIN -> R.string.shortcut_group_builtin
                                        ShortcutCatalog.GROUP_STATIC -> R.string.shortcut_group_static
                                        else -> R.string.shortcut_group_picker
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp, bottom = 4.dp),
                                textAlign = TextAlign.Start,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        val label = if (item.launchable) {
                            item.label
                        } else {
                            item.label + " (" + stringResource(R.string.shortcut_unavailable) + ")"
                        }
                        Text(
                            text = label,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 3.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                .alpha(if (item.launchable) 1f else 0.45f)
                                .clickable(enabled = item.launchable) { onItemClick(item) }
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Suppress("DEPRECATION")
private fun legacyShortcutIntent(data: Intent): Intent? =
    data.getParcelableExtra(Intent.EXTRA_SHORTCUT_INTENT)
