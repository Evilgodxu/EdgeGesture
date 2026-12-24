package com.edgegesture.evilgodxu.screens.settings.component.dialog

import android.content.Intent
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.edgegesture.evilgodxu.R
import com.edgegesture.evilgodxu.log.CrashLogManager
import com.edgegesture.evilgodxu.ui.component.AppDialog
import com.edgegesture.evilgodxu.ui.component.AppDialogButton

// 捐赠对话框
@Composable
fun DonateDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    AppDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.settings_donate),
        buttons = {
            AppDialogButton(
                label = stringResource(R.string.settings_donate_alipay),
                primary = true,
                onClick = {
                    openAlipay(context)
                    onDismiss()
                },
            )
        },
    ) {
        Text(
            text = stringResource(R.string.settings_donate_thanks),
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private fun openAlipay(context: android.content.Context) {
    try {
        // 优先尝试使用支付宝 scheme 直接打开支付宝应用
        val alipayIntent = Intent(Intent.ACTION_VIEW).apply {
            data = "alipays://platformapi/startapp?appId=20000067&url=https://qr.alipay.com/fkx19806mp7pzmxerluwrfd".toUri()
        }
        context.startActivity(alipayIntent)
    } catch (e: Exception) {
        CrashLogManager.logException("DonateDialog", "打开支付宝失败", e)
        try {
            val browserIntent = Intent(Intent.ACTION_VIEW).apply {
                data = "https://qr.alipay.com/fkx19806mp7pzmxerluwrfd".toUri()
            }
            context.startActivity(browserIntent)
        } catch (e2: Exception) {
            CrashLogManager.logException("DonateDialog", "打开浏览器支付页失败", e2)
        }
    }
}
