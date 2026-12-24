package com.edgegesture.evilgodxu.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edgegesture.evilgodxu.ui.theme.AppShape
import com.edgegesture.evilgodxu.ui.theme.AppSpacing

// 全局分组卡片：带标题的内容卡片，供各页面复用
@Composable
fun SectionCard(
    title: String,
    titleTopPadding: Dp = AppSpacing.SectionTop,
    content: @Composable () -> Unit
) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(
                start = 4.dp,
                top = titleTopPadding,
                bottom = AppSpacing.SectionBottom,
            )
        )
        Card(
            shape = AppShape.Container,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column { content() }
        }
    }
}
