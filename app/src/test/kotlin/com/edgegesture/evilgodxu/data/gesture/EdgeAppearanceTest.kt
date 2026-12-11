package com.edgegesture.evilgodxu.data.gesture

import org.junit.Assert.assertEquals
import org.junit.Test

// 触发反馈与小白条的渲染色合成规则
class EdgeAppearanceTest {

    @Test
    fun `alpha 按百分比换算且保留 RGB`() {
        val argb = withAlpha(0xFFFF0000.toInt(), 50)

        assertEquals(0x80FF0000.toInt(), argb)
        assertEquals(0xFF0000, argb and 0x00FFFFFF)
    }

    @Test
    fun `alpha 越界收敛到零与满值`() {
        assertEquals(0xFFFF0000.toInt(), withAlpha(0xFFFF0000.toInt(), 140))
        assertEquals(0x00FF0000, withAlpha(0xFFFF0000.toInt(), -20))
    }

    @Test
    fun `透明度百分比越大越透明`() {
        assertEquals(0x00FF0000, withTransparency(0xFFFF0000.toInt(), 100))
        assertEquals(0xFFFF0000.toInt(), withTransparency(0xFFFF0000.toInt(), 0))
        assertEquals(0x80FF0000.toInt(), withTransparency(0xFFFF0000.toInt(), 50))
    }

    @Test
    fun `反馈渲染色按透明度合成`() {
        val appearance = EdgeAppearance(
            feedbackColor = 0xFF00FF00.toInt(),
            feedbackTransparency = 20,
        )

        // 20% 透明度对应 80% 不透明
        assertEquals(withAlpha(0xFF00FF00.toInt(), 80), appearance.feedbackArgb)
    }

    @Test
    fun `小白条渲染色固定使用系统手势条观感`() {
        val appearance = EdgeAppearance(barColor = 0xFFFFFFFF.toInt())

        assertEquals(
            withAlpha(0xFFFFFFFF.toInt(), EdgeAppearance.BAR_ALPHA),
            appearance.barArgb,
        )
    }
}
