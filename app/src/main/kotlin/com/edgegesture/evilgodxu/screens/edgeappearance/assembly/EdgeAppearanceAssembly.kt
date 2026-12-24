package com.edgegesture.evilgodxu.screens.edgeappearance.assembly

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.edgegesture.evilgodxu.R
import com.edgegesture.evilgodxu.data.gesture.EdgeAppearance
import com.edgegesture.evilgodxu.screens.edgeappearance.EdgeAppearanceEvent
import com.edgegesture.evilgodxu.screens.edgeappearance.component.config.EdgeAppearanceSection
import com.edgegesture.evilgodxu.ui.component.AppTopBar

// 反馈与小白条页组装器：顶栏 + 反馈与小白条配置卡片，单列滚动
@Composable
fun EdgeAppearanceAssembly(
    appearance: EdgeAppearance,
    segmentCount: Int,
    bottomSegmentCount: Int,
    onEvent: (EdgeAppearanceEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.edge_appearance_page_title),
                onBack = onBack,
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            EdgeAppearanceSection(
                appearance = appearance,
                segmentCount = segmentCount,
                bottomSegmentCount = bottomSegmentCount,
                onEvent = onEvent,
            )
        }
    }
}
