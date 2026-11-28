package com.mochi.glass

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpringValueTest {

    private fun run(spring: SpringValue, seconds: Float): Float {
        var peak = spring.value
        var t = 0f
        while (t < seconds) {
            spring.step(1f / 60f)
            if (spring.value > peak) peak = spring.value
            t += 1f / 60f
        }
        return peak
    }

    @Test
    fun startsAtRest() {
        val spring = SpringValue(0.25f, 0.8f, 3f)
        assertTrue(spring.isAtRest)
        assertEquals(3f, spring.value, 0f)
        assertFalse(spring.step(1f / 60f))
    }

    @Test
    fun reachesItsTargetAndStops() {
        val spring = SpringValue(0.25f, 0.8f)
        spring.target = 1f
        assertFalse(spring.isAtRest)
        run(spring, 3f)
        assertEquals(1f, spring.value, 0f)
        assertEquals(0f, spring.velocity, 0f)
        assertTrue(spring.isAtRest)
    }

    @Test
    fun criticalDampingDoesNotOvershoot() {
        val spring = SpringValue(0.3f, 1f)
        spring.target = 1f
        assertTrue(run(spring, 3f) <= 1.001f)
    }

    @Test
    fun lowDampingOvershootsThenSettles() {
        val spring = SpringValue(0.3f, 0.4f)
        spring.target = 1f
        assertTrue(run(spring, 0.5f) > 1.02f)
        run(spring, 4f)
        assertEquals(1f, spring.value, 0f)
    }

    @Test
    fun snapJumpsAndStops() {
        val spring = SpringValue(0.25f, 0.8f)
        spring.target = 1f
        spring.step(0.016f)
        spring.snapTo(0.5f)
        assertEquals(0.5f, spring.value, 0f)
        assertEquals(0.5f, spring.target, 0f)
        assertTrue(spring.isAtRest)
    }

    @Test
    fun badTimeStepsChangeNothing() {
        val spring = SpringValue(0.25f, 0.8f)
        spring.target = 1f
        spring.step(0f)
        spring.step(-1f)
        spring.step(Float.NaN)
        assertEquals(0f, spring.value, 0f)
    }

    @Test
    fun hugeTimeStepStaysStable() {
        val spring = SpringValue(0.05f, 0.5f)
        spring.target = 1f
        spring.step(10f)
        assertTrue(spring.value in -1f..2f)
    }
}
