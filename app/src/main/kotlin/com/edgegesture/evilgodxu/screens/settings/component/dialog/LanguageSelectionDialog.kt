package com.edgegesture.evilgodxu.screens.settings.component.dialog

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.edgegesture.evilgodxu.R
import com.edgegesture.evilgodxu.data.settings.AppLanguage
import com.edgegesture.evilgodxu.ui.component.AppDialog
import com.edgegesture.evilgodxu.ui.component.DialogOption

// 语言选择对话框
@Composable
fun LanguageSelectionDialog(
    currentLanguage: AppLanguage,
    onDismiss: () -> Unit,
    onLanguageSelected: (AppLanguage) -> Unit
) {
    AppDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.settings_language_dialog_title),
    ) {
        AppLanguage.entries.forEach { language ->
            DialogOption(
                label = when (language) {
                    AppLanguage.SYSTEM -> stringResource(R.string.settings_language_system)
                    AppLanguage.CHINESE -> stringResource(R.string.settings_language_chinese)
                    AppLanguage.ENGLISH -> stringResource(R.string.settings_language_english)
                },
                selected = currentLanguage == language,
                onClick = { onLanguageSelected(language) },
            )
        }
    }
}
