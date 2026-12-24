package com.edgegesture.evilgodxu.screens.settings.component.dialog

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.edgegesture.evilgodxu.R
import com.edgegesture.evilgodxu.data.settings.ThemeMode
import com.edgegesture.evilgodxu.ui.component.AppDialog
import com.edgegesture.evilgodxu.ui.component.DialogOption

// 主题选择对话框
@Composable
fun ThemeSelectionDialog(
    currentTheme: ThemeMode,
    onDismiss: () -> Unit,
    onThemeSelected: (ThemeMode) -> Unit
) {
    AppDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.settings_theme_dialog_title),
    ) {
        ThemeMode.entries.forEach { themeMode ->
            DialogOption(
                label = when (themeMode) {
                    ThemeMode.SYSTEM -> stringResource(R.string.settings_theme_system)
                    ThemeMode.DARK -> stringResource(R.string.settings_theme_dark)
                    ThemeMode.LIGHT -> stringResource(R.string.settings_theme_light)
                },
                selected = currentTheme == themeMode,
                onClick = { onThemeSelected(themeMode) },
            )
        }
    }
}
