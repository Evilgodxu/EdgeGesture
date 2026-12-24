package com.edgegesture.evilgodxu.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.edgegesture.evilgodxu.R
import com.edgegesture.evilgodxu.ui.theme.AppAlpha
import com.edgegesture.evilgodxu.ui.theme.AppShape
import com.edgegesture.evilgodxu.ui.theme.AppSpacing

private val DIALOG_CONTENT_MAX_HEIGHT = 320.dp
private val DIALOG_HEADER_HEIGHT = 32.dp
private val DIALOG_HEADER_ICON_SIZE = 32.dp

// 统一卡片对话框容器：12dp 圆角、浮层表面不透明度与横向留白
@Composable
fun DialogCard(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = AppShape.Container,
            color = MaterialTheme.colorScheme.surface.copy(alpha = AppAlpha.FloatingSurface),
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
        ) {
            content()
        }
    }
}

// 统一对话框：卡片 + 紧凑居中标题栏 + 滚动内容区 + 可选底部按钮行
@Composable
fun AppDialog(
    onDismiss: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    buttons: (@Composable RowScope.() -> Unit)? = null,
    // 列表自带 LazyColumn 时置 false，避免嵌套滚动测出无限高度
    scrollable: Boolean = true,
    contentHeightFraction: Float? = null,
    titleAlignment: TextAlign = TextAlign.Center,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scrollState = rememberScrollState()
    val windowHeight = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.height.toDp()
    }
    val fixedContentHeight = contentHeightFraction?.let { windowHeight * it }

    DialogCard(onDismiss = onDismiss) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(AppSpacing.Dialog),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AppDialogHeader(
                title = title,
                onBack = onBack,
                onClose = onClose,
                trailing = trailing,
                titleAlignment = titleAlignment,
            )
            Spacer(Modifier.height(AppSpacing.Gap))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        when {
                            fixedContentHeight != null && scrollable ->
                                Modifier.height(fixedContentHeight).verticalScroll(scrollState)
                            fixedContentHeight != null -> Modifier.height(fixedContentHeight)
                            scrollable ->
                                Modifier.heightIn(max = DIALOG_CONTENT_MAX_HEIGHT).verticalScroll(scrollState)
                            else -> Modifier
                        }
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = content,
            )
            if (buttons != null) {
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.widthIn(max = 200.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    content = buttons,
                )
            }
        }
    }
}

@Composable
private fun AppDialogHeader(
    title: String,
    onBack: (() -> Unit)?,
    onClose: (() -> Unit)?,
    trailing: (@Composable () -> Unit)?,
    titleAlignment: TextAlign,
) {
    val startReserve = if (onBack != null) DIALOG_HEADER_ICON_SIZE else 0.dp
    val endReserve = if (trailing != null || onClose != null) DIALOG_HEADER_ICON_SIZE else 0.dp
    val centered = titleAlignment == TextAlign.Center
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(DIALOG_HEADER_HEIGHT),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = title,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = titleAlignment,
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = if (centered) maxOf(startReserve, endReserve) else startReserve,
                    end = if (centered) maxOf(startReserve, endReserve) else endReserve,
                ),
        )
        if (onBack != null) {
            AppDialogHeaderIcon(
                iconRes = DialogHeaderIcon.Back,
                contentDescription = stringResource(R.string.nav_back),
                onClick = onBack,
                modifier = Modifier.align(Alignment.CenterStart),
            )
        }
        Row(
            modifier = Modifier.align(Alignment.CenterEnd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (trailing != null) trailing()
            if (onClose != null) {
                AppDialogHeaderIcon(
                    iconRes = DialogHeaderIcon.Close,
                    contentDescription = stringResource(R.string.dialog_cancel),
                    onClick = onClose,
                )
            }
        }
    }
}

private enum class DialogHeaderIcon { Back, Close }

@Composable
private fun AppDialogHeaderIcon(
    iconRes: DialogHeaderIcon,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(DIALOG_HEADER_ICON_SIZE)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = when (iconRes) {
                DialogHeaderIcon.Back -> Icons.AutoMirrored.Filled.ArrowBack
                DialogHeaderIcon.Close -> Icons.Filled.Close
            },
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

// 选项行：抬升底色 + 8dp 圆角，选中以 10% 主色底色与加粗表示
@Composable
fun DialogOption(
    label: String,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
    loading: Boolean = false,
    compact: Boolean = false,
) {
    val background = MaterialTheme.colorScheme.surfaceContainerHigh
    val selectionTint =
        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = AppAlpha.Selected) else Color.Transparent
    val contentColor = if (enabled) MaterialTheme.colorScheme.onSurface
    else MaterialTheme.colorScheme.onSurface.copy(alpha = AppAlpha.Disabled)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clip(AppShape.Option)
            .background(background)
            .background(selectionTint)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(
                horizontal = if (icon != null) 12.dp else 0.dp,
                vertical = if (compact) 4.dp else 14.dp,
            ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp),
            )
        }
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = if (icon != null) Alignment.CenterStart else Alignment.Center,
        ) {
            Text(
                text = label,
                modifier = Modifier.fillMaxWidth(),
                textAlign = if (icon != null) TextAlign.Start else TextAlign.Center,
                color = if (loading) Color.Transparent else contentColor,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            )
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

// 对话框底部实心按钮：放入 AppDialog 的 buttons 槽位，多按钮等宽排列
@Composable
fun RowScope.AppDialogButton(
    label: String,
    onClick: () -> Unit,
    primary: Boolean = false,
    danger: Boolean = false,
) {
    val background = when {
        primary -> MaterialTheme.colorScheme.primary
        danger -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    }
    val contentColor = when {
        primary -> MaterialTheme.colorScheme.onPrimary
        danger -> MaterialTheme.colorScheme.onError
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        modifier = Modifier.weight(1f),
        shape = AppShape.Control,
        color = background,
        onClick = onClick,
    ) {
        Text(
            text = label,
            color = contentColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 10.dp),
        )
    }
}
