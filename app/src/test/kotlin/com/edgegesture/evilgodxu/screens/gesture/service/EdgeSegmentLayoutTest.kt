package com.edgegesture.evilgodxu.screens.gesture.service

import com.edgegesture.evilgodxu.data.gesture.EdgeAppearance
import com.edgegesture.evilgodxu.data.gesture.EdgePosition
import com.edgegesture.evilgodxu.data.gesture.GestureSettingsState
import org.junit.Assert.assertEquals
import org.junit.Test

// 边缘分段布局：触发区、反馈带与小白条共用同一份段区间
class EdgeSegmentLayoutTest {

    @Test
    fun `单段时铺满整段触发区且不留缝隙`() {
        val settings = GestureSettingsState(
            leftSegmentCount = 1,
            leftEdgeHeightPercent = 60,
            leftEdgePositionPercent = 0,
            edgeAppearance = EdgeAppearance(segmentGap = 6),
        )

        val segments = edgeSegmentBounds(EdgePosition.LEFT, 1080, 2400, 1f, settings)

        assertEquals(listOf(EdgeSegmentBounds(0, 1440)), segments)
    }

    @Test
    fun `分段按缝隙排布且末段吸收整除余数`() {
        val settings = GestureSettingsState(
            leftSegmentCount = 3,
            leftEdgeHeightPercent = 60,
            leftEdgePositionPercent = 0,
            edgeAppearance = EdgeAppearance(segmentGap = 4),
        )

        val segments = edgeSegmentBounds(EdgePosition.LEFT, 1080, 2400, 1f, settings)

        // 总长 1440，缝隙 4*2，余数由末段吸收
        assertEquals(3, segments.size)
        assertEquals(0, segments[0].start)
        assertEquals(4, segments[1].start - (segments[0].start + segments[0].length))
        assertEquals(4, segments[2].start - (segments[1].start + segments[1].length))
        assertEquals(1440, segments.last().start + segments.last().length)
    }

    @Test
    fun `底边分段沿横向排布并按比例居中`() {
        val settings = GestureSettingsState(
            bottomSegmentCount = 2,
            bottomEdgeWidthPercent = 80,
            edgeAppearance = EdgeAppearance(segmentGap = 0),
        )

        val segments = edgeSegmentBounds(EdgePosition.BOTTOM, 1000, 2400, 1f, settings)

        assertEquals(EdgeSegmentBounds(100, 400), segments[0])
        assertEquals(EdgeSegmentBounds(500, 400), segments[1])
    }

    @Test
    fun `缝隙为零时段与段首尾相接`() {
        val settings = GestureSettingsState(
            rightSegmentCount = 3,
            rightEdgeHeightPercent = 100,
            rightEdgePositionPercent = 0,
            edgeAppearance = EdgeAppearance(segmentGap = 0),
        )

        val segments = edgeSegmentBounds(EdgePosition.RIGHT, 1080, 2400, 1f, settings)

        assertEquals(0, segments[0].start)
        assertEquals(segments[0].start + segments[0].length, segments[1].start)
        assertEquals(segments[1].start + segments[1].length, segments[2].start)
        assertEquals(2400, segments[2].start + segments[2].length)
    }
}
