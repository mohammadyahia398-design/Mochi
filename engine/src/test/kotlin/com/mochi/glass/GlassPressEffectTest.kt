package com.mochi.glass

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassPressEffectTest {

    /** A scheduler that only runs frames when the test says so. */
    private class FakeScheduler : FrameScheduler {
        var pending: FrameTick? = null
        var scheduled = 0
        var cancelled = 0
        private var now = 0L

        override fun schedule(tick: FrameTick) {
            pending = tick
            scheduled++
        }

        override fun cancel() {
            pending = null
            cancelled++
        }

        /** Run one 16 ms frame if one is waiting. Returns false when no frame was requested. */
        fun frame(): Boolean {
            val tick = pending ?: return false
            pending = null
            now += 16_000_000L
            tick.onFrame(now)
            return true
        }

        fun runUntilIdle(limit: Int = 600): Int {
            var frames = 0
            while (frames < limit && frame()) frames++
            return frames
        }
    }

    private var changes = 0
    private val scheduler = FakeScheduler()
    private val effect = GlassPressEffect(onChanged = { changes++ }, scheduler = scheduler)

    @Test
    fun noFramesAreRequestedAtRest() {
        assertFalse(effect.isAnimating)
        assertEquals(0, scheduler.scheduled)
        assertEquals(1f, effect.scale, 0f)
        assertEquals(0f, effect.glowAlpha, 0f)
    }

    @Test
    fun pressGrowsThenSettlesAndStopsRequestingFrames() {
        effect.onPress(10f, 20f)
        assertTrue(effect.isAnimating)
        assertEquals(10f, effect.touchX, 0f)
        assertEquals(20f, effect.touchY, 0f)
        val frames = scheduler.runUntilIdle()
        assertTrue(frames in 5..599)
        assertFalse(effect.isAnimating)
        assertNull(scheduler.pending)
        assertEquals(1f, effect.amount, 0f)
        assertEquals(1.02f, effect.scale, 0.0001f)
        assertEquals(0.25f, effect.glowAlpha, 0.0001f)
        assertTrue(changes > 0)
    }

    @Test
    fun releaseReturnsToRest() {
        effect.onPress(0f, 0f)
        scheduler.runUntilIdle()
        effect.onRelease()
        assertTrue(effect.isAnimating)
        scheduler.runUntilIdle()
        assertEquals(0f, effect.amount, 0f)
        assertEquals(1f, effect.scale, 0f)
        assertFalse(effect.isAnimating)
    }

    @Test
    fun zeroIntensityNeverAnimates() {
        effect.animationIntensity = 0f
        effect.onPress(5f, 5f)
        assertFalse(effect.isAnimating)
        assertNull(scheduler.pending)
        assertEquals(1f, effect.scale, 0f)
        assertEquals(0f, effect.glowAlpha, 0f)
        effect.onRelease()
        assertNull(scheduler.pending)
    }

    @Test
    fun intensityIsClampedAndScalesTheEffect() {
        effect.animationIntensity = 5f
        assertEquals(1f, effect.animationIntensity, 0f)
        effect.animationIntensity = Float.NaN
        assertEquals(1f, effect.animationIntensity, 0f)
        effect.animationIntensity = 0.5f
        effect.onPress(0f, 0f)
        scheduler.runUntilIdle()
        assertEquals(1.01f, effect.scale, 0.0001f)
        assertEquals(0.125f, effect.glowAlpha, 0.0001f)
    }

    @Test
    fun cancelStopsAtOnceAndResets() {
        effect.onPress(0f, 0f)
        scheduler.frame()
        effect.cancel()
        assertFalse(effect.isAnimating)
        assertNull(scheduler.pending)
        assertEquals(0f, effect.amount, 0f)
        assertEquals(1f, effect.scale, 0f)
    }

    @Test
    fun disposeStopsEverythingForGood() {
        effect.onPress(0f, 0f)
        assertNotNull(scheduler.pending)
        effect.dispose()
        assertNull(scheduler.pending)
        assertFalse(effect.isAnimating)
        val scheduledBefore = scheduler.scheduled
        effect.onPress(1f, 1f)
        effect.onRelease()
        effect.onMove(2f, 2f)
        effect.cancel()
        assertEquals(scheduledBefore, scheduler.scheduled)
        assertFalse(effect.isAnimating)
    }

    @Test
    fun movingTheFingerUpdatesTheGlowPosition() {
        effect.onPress(1f, 1f)
        effect.onMove(30f, 40f)
        assertEquals(30f, effect.touchX, 0f)
        assertEquals(40f, effect.touchY, 0f)
    }

    @Test
    fun pressingTwiceDoesNotStackFrameRequests() {
        effect.onPress(0f, 0f)
        effect.onPress(1f, 1f)
        assertEquals(1, scheduler.scheduled)
    }
}
