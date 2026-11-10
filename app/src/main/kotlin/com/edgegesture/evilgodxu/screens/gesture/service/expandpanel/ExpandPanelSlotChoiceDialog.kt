package com.edgegesture.evilgodxu.screens.gesture.service.expandpanel

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.edgegesture.evilgodxu.R
import com.edgegesture.evilgodxu.data.gesture.ExpandPanelLabelKeys
import com.edgegesture.evilgodxu.data.gesture.ExpandPanelTargetKeys
import com.edgegesture.evilgodxu.data.gesture.ShortcutCatalog
import com.edgegesture.evilgodxu.data.gesture.ShortcutItem
import com.edgegesture.evilgodxu.data.gesture.gestureDataStore
import com.edgegesture.evilgodxu.screens.gesture.components.ShortcutItemList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 【EG-FEATURE 5.2.2-11】扩展面板槽位的「放什么」分流对话框。
 * 一个槽位只放一种：应用（包名）或快捷方式（Intent URI），由调用方切换后续界面。
 */
@Composable
fun ExpandPanelSlotChoiceDialog(
    occupied: Boolean,
    onChooseApp: () -> Unit,
    onChooseShortcut: () -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.expand_panel_slot_choice_title),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                SlotChoiceRow(
                    text = stringResource(R.string.expand_panel_slot_choose_app),
                    onClick = onChooseApp
                )
                SlotChoiceRow(
                    text = stringResource(R.string.expand_panel_slot_choose_shortcut),
                    onClick = onChooseShortcut
                )
                if (occupied) {
                    SlotChoiceRow(
                        text = stringResource(R.string.expand_panel_slot_clear),
                        onClick = onClear
                    )
                }
            }
        },
        confirmButton = {}
    )
}

@Composable
private fun SlotChoiceRow(text: String, onClick: () -> Unit) {
    Text(
        text = text,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.primary
    )
}

/**
 * 【EG-FEATURE 5.2.2-11】悬浮面板里的快捷方式选择器。
 *
 * 与设置页的 ShortcutSelectionDialog 共用 ShortcutItemList（搜索 / 分组 / 置灰），
 * 但刻意不使用 rememberLauncherForActivityResult：悬浮窗跑在无障碍服务里，
 * 没有 ActivityResultRegistryOwner，注册会直接抛异常。因此这里只列「可直接
 * 启动」的条目（静态快捷方式、峦鸣抽屉已保存抽屉 / APP Dialer），需要
 * ACTION_CREATE_SHORTCUT 回传的 picker 与内置保底入口请到设置页选。
 */
@Composable
fun ExpandPanelShortcutPicker(
    slotIndex: Int,
    onDismiss: () -> Unit,
    onConfirmed: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var items by remember { mutableStateOf<List<ShortcutItem>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var selectedLabel by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(slotIndex) {
        val prefs = withContext(Dispatchers.IO) { context.gestureDataStore.data.first() }
        selectedLabel = ExpandPanelLabelKeys.forSlot(slotIndex)
            ?.let { prefs[it] }?.takeIf { it.isNotBlank() }
        items = withContext(Dispatchers.IO) { ShortcutCatalog.load(context, prefs) }
            .filter {
                it.pickerComponent == null &&
                    it.group != ShortcutCatalog.GROUP_BUILTIN &&
                    it.launchable
            }
        loaded = true
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.expand_panel_shortcut_picker_title),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.expand_panel_shortcut_picker_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ShortcutItemList(
                    items = items,
                    query = query,
                    onQueryChange = { query = it },
                    loaded = loaded,
                    selectedLabel = selectedLabel,
                    onItemClick = { item ->
                        val target = ExpandPanelTargetKeys.forSlot(slotIndex)
                        val label = ExpandPanelLabelKeys.forSlot(slotIndex)
                        if (target != null && label != null) {
                            scope.launch {
                                ShortcutCatalog.saveToKeys(
                                    context, target, label, item.uri, item.label
                                )
                                onConfirmed()
                            }
                        }
                    }
                )
            }
        },
        confirmButton = {}
    )
}
