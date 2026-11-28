package com.mochi.glass

import android.view.Choreographer

/** Called once per display frame. */
fun interface FrameTick {
    fun onFrame(frameTimeNanos: Long)
}

/** Asks for the next frame. Abstracted so tests can drive time by hand. */
interface FrameScheduler {
    /** Call [tick] once on the next frame (replaces any call already waiting). */
    fun schedule(tick: FrameTick)

    /** Drop the waiting call, if any. */
    fun cancel()
}

/** Real scheduler backed by Android's Choreographer (use on the main thread). */
class ChoreographerFrameScheduler : FrameScheduler {
    private var pending: Choreographer.FrameCallback? = null

    override fun schedule(tick: FrameTick) {
        cancel()
        val callback = Choreographer.FrameCallback { frameTimeNanos ->
            pending = null
            tick.onFrame(frameTimeNanos)
        }
        pending = callback
        Choreographer.getInstance().postFrameCallback(callback)
    }

    override fun cancel() {
        pending?.let { Choreographer.getInstance().removeFrameCallback(it) }
        pending = null
    }
}

/**
 * Press feedback for a glass surface: while a finger is down, [amount] springs
 * toward 1 (the surface grows a little and a glow follows the finger); on release
 * it springs back to 0 with a small bounce.
 *
 * It only runs frames while something is moving, and stops by itself when settled.
 * Call [dispose] when the surface is no longer needed. Main thread only.
 */
class GlassPressEffect(
    private val onChanged: () -> Unit,
    private val scheduler: FrameScheduler = ChoreographerFrameScheduler(),
) {
    private val spring = SpringValue(RESPONSE_SECONDS, DAMPING_RATIO)
    private val tick = FrameTick { onFrame(it) }
    private var running = false
    private var disposed = false
    private var lastFrameNanos = -1L

    /** Scales scale-up and glow, 0..1. At 0 nothing animates and no frames are requested. */
    var animationIntensity: Float = 1f
        set(value) {
            field = if (value.isNaN()) 1f else value.coerceIn(0f, 1f)
            if (field == 0f) settleNow()
        }

    /** Where the finger is, in the surface's own pixels. */
    var touchX: Float = 0f
        private set
    var touchY: Float = 0f
        private set

    /** Press progress; 0 = at rest, 1 = fully pressed (may overshoot a little while bouncing). */
    val amount: Float get() = spring.value

    /** View scale to apply (1 at rest). */
    val scale: Float get() = 1f + PRESS_SCALE * animationIntensity * amount

    /** Opacity of the glow under the finger, 0..1. */
    val glowAlpha: Float get() = GLOW_ALPHA * animationIntensity * amount.coerceIn(0f, 1f)

    /** True while frames are being requested. */
    val isAnimating: Boolean get() = running

    fun onPress(x: Float, y: Float) {
        if (disposed) return
        touchX = x
        touchY = y
        spring.target = 1f
        begin()
    }

    fun onMove(x: Float, y: Float) {
        if (disposed) return
        touchX = x
        touchY = y
        if (animationIntensity == 0f) return
        onChanged()
    }

    fun onRelease() {
        if (disposed) return
        spring.target = 0f
        begin()
    }

    /** Stop immediately and return to rest (for example when the view leaves the screen). */
    fun cancel() {
        if (disposed) return
        scheduler.cancel()
        running = false
        lastFrameNanos = -1L
        spring.snapTo(0f)
        onChanged()
    }

    /** Stop for good and release the scheduler. Later calls do nothing. */
    fun dispose() {
        disposed = true
        scheduler.cancel()
        running = false
    }

    private fun begin() {
        if (animationIntensity == 0f) {
            settleNow()
            return
        }
        if (!running) {
            running = true
            lastFrameNanos = -1L
            scheduler.schedule(tick)
        }
    }

    private fun settleNow() {
        scheduler.cancel()
        running = false
        lastFrameNanos = -1L
        spring.snapTo(spring.target)
        onChanged()
    }

    private fun onFrame(frameTimeNanos: Long) {
        if (disposed) return
        val dt = if (lastFrameNanos < 0L) FIRST_FRAME_SECONDS else (frameTimeNanos - lastFrameNanos) / NANOS_PER_SECOND
        lastFrameNanos = frameTimeNanos
        val moving = spring.step(dt)
        onChanged()
        if (moving) {
            scheduler.schedule(tick)
        } else {
            running = false
            lastFrameNanos = -1L
        }
    }

    private companion object {
        const val RESPONSE_SECONDS = 0.22f
        const val DAMPING_RATIO = 0.72f
        const val PRESS_SCALE = 0.02f
        const val GLOW_ALPHA = 0.25f
        const val FIRST_FRAME_SECONDS = 1f / 60f
        const val NANOS_PER_SECOND = 1_000_000_000f
    }
}
