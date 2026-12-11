package com.edgegesture.evilgodxu.screens.gesture.service

import com.edgegesture.evilgodxu.data.gesture.EdgePosition
import com.edgegesture.evilgodxu.data.gesture.GestureSettingsState

// 单段沿边方向的区间（像素）：左右边为纵向位置与高度，底边为横向位置与宽度
internal data class EdgeSegmentBounds(val start: Int, val length: Int)

// 沿边分段：可点击触发区与触发反馈层共用同一份布局，段的起止位置必须一致，
// 否则反馈带会盖到相邻段上。段间缝隙取自外观设置，末段吸收整除余数避免末尾短一截
internal fun edgeSegmentBounds(
    position: EdgePosition,
    screenWidth: Int,
    screenHeight: Int,
    density: Float,
    settings: GestureSettingsState,
): List<EdgeSegmentBounds> {
    val total: Int
    val count: Int
    val base: Int
    when (position) {
        EdgePosition.LEFT -> {
            total = screenHeight * settings.leftEdgeHeightPercent / 100
            count = settings.leftSegmentCount
            base = (screenHeight - total) * settings.leftEdgePositionPercent / 100
        }

        EdgePosition.RIGHT -> {
            total = screenHeight * settings.rightEdgeHeightPercent / 100
            count = settings.rightSegmentCount
            base = (screenHeight - total) * settings.rightEdgePositionPercent / 100
        }

        EdgePosition.BOTTOM -> {
            total = screenWidth * settings.bottomEdgeWidthPercent / 100
            count = settings.bottomSegmentCount
            base = (screenWidth - total) / 2
        }
    }
    if (count <= 0) return emptyList()

    val gap = if (count > 1) {
        (settings.edgeAppearance.segmentGap * density).toInt()
    } else {
        0
    }
    val segmentLength = if (count > 1) (total - gap * (count - 1)) / count else total
    return List(count) { index ->
        val start = base + index * segmentLength + index * gap
        val length = if (index == count - 1) {
            total - index * segmentLength - index * gap
        } else {
            segmentLength
        }
        EdgeSegmentBounds(start, length)
    }
}

internal fun GestureSettingsState.segmentCountAt(position: EdgePosition): Int = when (position) {
    EdgePosition.LEFT -> leftSegmentCount
    EdgePosition.RIGHT -> rightSegmentCount
    EdgePosition.BOTTOM -> bottomSegmentCount
}
