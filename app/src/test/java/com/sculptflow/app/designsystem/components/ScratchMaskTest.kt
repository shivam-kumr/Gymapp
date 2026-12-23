package com.sculptflow.app.designsystem.components

import androidx.compose.ui.geometry.Offset
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ScratchMaskTest {
    private val points = List(10) { Offset(it * 10f, 0f) }

    @Test
    fun `a fast swipe clears everything between its two ends`() {
        val mask = ScratchMask(points, radius = 5f)
        mask.rub(Offset(0f, 0f), Offset(90f, 0f))
        assertEquals(1f, mask.fraction, 0f)
    }

    @Test
    fun `rubbing the same spot twice counts once`() {
        val mask = ScratchMask(points, radius = 5f)
        repeat(2) { mask.rub(Offset(20f, 0f), Offset(20f, 0f)) }
        assertEquals(0.1f, mask.fraction, 0.001f)
    }

    @Test
    fun `a swipe beside the points clears nothing`() {
        val mask = ScratchMask(points, radius = 5f)
        mask.rub(Offset(0f, 9f), Offset(90f, 9f))
        assertEquals(0f, mask.fraction, 0f)
    }
}
