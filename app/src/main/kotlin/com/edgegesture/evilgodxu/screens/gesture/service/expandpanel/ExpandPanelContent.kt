package com.edgegesture.evilgodxu.screens.gesture.service.expandpanel

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.edgegesture.evilgodxu.data.gesture.ShortcutLauncher
import com.edgegesture.evilgodxu.data.gesture.clearExpandPanelSlot
import com.edgegesture.evilgodxu.screens.gesture.service.FreeformAppLauncher
import com.edgegesture.evilgodxu.util.WeChatGuard
import kotlinx.coroutines.launch

@Composable
fun ExpandPanelContent(
    shortcuts: List<String?>,
    freeformFlags: List<Boolean>,
    onShortcutSet: (index: Int, packageName: String?) -> Unit,
    onFreeformToggle: (Int, Boolean) -> Unit,
    onDismiss: () -> Unit,
    // 【EG-FEATURE 5.2.2-11 / 5.3.0-25】槽位快捷方式；动画档位只在设置页提供
    shortcutUris: List<String?> = emptyList(),
    shortcutLabels: List<String?> = emptyList()
) {
    var isAppPickerMode by remember { mutableStateOf(false) }
    var showSlotChoice by remember { mutableStateOf(false) }
    var showShortcutPicker by remember { mutableStateOf(false) }
    var selectedIndex by remember { mutableIntStateOf(-1) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val freeformAppLauncher = remember(context) { FreeformAppLauncher(context) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        AnimatedContent(
            targetState = isAppPickerMode,
            transitionSpec = {
                // 使用更轻量的弹簧动画替代 tween，提供更流畅的过渡体验
                if (targetState) {
                    // 进入应用选择器：从右向左滑入 + 淡入
                    (slideInHorizontally(
                        initialOffsetX = { fullWidth -> fullWidth },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    ) + fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMedium))).togetherWith(
                        slideOutHorizontally(
                            targetOffsetX = { fullWidth -> -fullWidth / 4 },
                            animationSpec = spring(stiffness = Spring.StiffnessMedium)
                        ) + fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMedium))
                    )
                } else {
                    // 返回主界面：从左向右滑入 + 淡入
                    (slideInHorizontally(
                        initialOffsetX = { fullWidth -> -fullWidth / 4 },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    ) + fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMedium))).togetherWith(
                        slideOutHorizontally(
                            targetOffsetX = { fullWidth -> fullWidth },
                            animationSpec = spring(stiffness = Spring.StiffnessMedium)
                        ) + fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMedium))
                    )
                }
            },
            label = "AppPickerTransition"
        ) { pickerMode ->
            if (pickerMode) {
                AppPickerScreen(
                    onAppSelected = { packageName ->
                        onShortcutSet(selectedIndex, packageName)
                        isAppPickerMode = false
                        selectedIndex = -1
                    },
                    onLaunchApp = { packageName ->
                        val launched = freeformAppLauncher.launch(packageName, false)
                        if (launched) {
                            onDismiss()
                        }
                    },
                    onCancel = {
                        isAppPickerMode = false
                        selectedIndex = -1
                    }
                )
            } else {
                Column {
                    VerticalSlidersSection()

                    Spacer(modifier = Modifier.height(12.dp))

                    ShortcutsGrid(
                        shortcuts = shortcuts,
                        freeformFlags = freeformFlags,
                        shortcutUris = shortcutUris,
                        shortcutLabels = shortcutLabels,
                        showTitle = false,
                        onShortcutSet = { index, packageName ->
                            if (packageName == null) {
                                selectedIndex = index
                                showSlotChoice = true
                            } else {
                                onShortcutSet(index, packageName)
                            }
                        },
                        onLaunchApp = { packageName, index ->
                            val useFreeform = freeformFlags.getOrElse(index) { false }
                            val launched = freeformAppLauncher.launch(packageName, useFreeform)
                            if (launched) {
                                onDismiss()
                            } else {
                                selectedIndex = index
                                showSlotChoice = true
                            }
                        },
                        onLaunchShortcut = { uri, _ ->
                            // 铁律：受保护应用前台一律静默，不因面板点击切走界面
                            val launched = if (WeChatGuard.isProtectedForeground()) {
                                false
                            } else {
                                ShortcutLauncher.launch(context, uri)
                            }
                            if (launched) onDismiss()
                        },
                        onFreeformToggle = onFreeformToggle
                    )
                }
            }
        }
    }

    if (showSlotChoice && selectedIndex >= 0) {
        ExpandPanelSlotChoiceDialog(
            occupied = shortcuts.getOrNull(selectedIndex) != null ||
                shortcutUris.getOrNull(selectedIndex) != null,
            onChooseApp = {
                showSlotChoice = false
                isAppPickerMode = true
            },
            onChooseShortcut = {
                showSlotChoice = false
                showShortcutPicker = true
            },
            onClear = {
                val index = selectedIndex
                scope.launch { context.clearExpandPanelSlot(index) }
                showSlotChoice = false
                selectedIndex = -1
            },
            onDismiss = {
                showSlotChoice = false
                selectedIndex = -1
            }
        )
    }

    if (showShortcutPicker && selectedIndex >= 0) {
        ExpandPanelShortcutPicker(
            slotIndex = selectedIndex,
            onDismiss = {
                showShortcutPicker = false
                selectedIndex = -1
            },
            onConfirmed = {
                showShortcutPicker = false
                selectedIndex = -1
            }
        )
    }
}
