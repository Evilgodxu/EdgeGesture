package com.edgegesture.evilgodxu.screens.edgeappearance

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.edgegesture.evilgodxu.data.gesture.EdgeAppearance
import com.edgegesture.evilgodxu.screens.edgeappearance.assembly.EdgeAppearanceAssembly

// 页面入口：连接设置流与外观事件，布局交给组装器
@Composable
fun EdgeAppearanceScreen(
    onNavigateBack: () -> Unit,
    viewModel: EdgeAppearanceViewModel = viewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val current = settings

    EdgeAppearanceAssembly(
        appearance = current?.edgeAppearance ?: EdgeAppearance(),
        segmentCount = current?.let {
            maxOf(it.leftSegmentCount, it.rightSegmentCount, it.bottomSegmentCount)
        } ?: 1,
        bottomSegmentCount = current?.bottomSegmentCount ?: 1,
        onEvent = viewModel::onEdgeAppearanceEvent,
        onBack = onNavigateBack,
    )
}
