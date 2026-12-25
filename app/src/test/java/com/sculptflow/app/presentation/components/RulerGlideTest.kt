package com.sculptflow.app.presentation.components

import androidx.compose.animation.core.exponentialDecay
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** The height ruler's flick: worked out in pixels, landing on a whole tick. */
class RulerGlideTest {

    private val decay = exponentialDecay<Float>()
    private val pxPerCm = 36f // 12 dp at 3x

    @Test
    fun `a hard flick travels many ticks, not one`() {
        val end = flingRestTick(decay, startSteps = 40f, velocityPxPerSec = 4000f, pxPerStep = pxPerCm, totalSteps = 100)
        assertTrue(end - 40 > 10, "hard flick moved only ${end - 40} ticks")
    }

    @Test
    fun `a gentle flick travels a little and the direction follows the finger`() {
        val up = flingRestTick(decay, 40f, -600f, pxPerCm, 100)
        val down = flingRestTick(decay, 40f, 600f, pxPerCm, 100)
        assertTrue(up < 40 && down > 40)
        assertTrue(down - 40 < 10)
    }

    @Test
    fun `it lands on a whole tick inside the ruler`() {
        assertEquals(100, flingRestTick(decay, 95f, 20000f, pxPerCm, 100))
        assertEquals(0, flingRestTick(decay, 5f, -20000f, pxPerCm, 100))
        assertEquals(40, flingRestTick(decay, 40.3f, 0f, pxPerCm, 100))
    }

    @Test
    fun `longer glides take longer, never past 1_1 s`() {
        assertEquals(280, glideDurationMs(0f))
        assertTrue(glideDurationMs(10f) in 281..1099)
        assertEquals(1100, glideDurationMs(80f))
    }
}
