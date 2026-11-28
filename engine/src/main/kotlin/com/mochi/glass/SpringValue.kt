package com.mochi.glass

import kotlin.math.PI
import kotlin.math.abs

/**
 * One number that moves toward [target] like a spring. Defined the way iOS does it:
 * a [response] time (roughly how long it takes, in seconds) and a damping ratio
 * (1 = no overshoot, below 1 = bounces). Pure maths, no Android classes.
 */
class SpringValue(response: Float, dampingRatio: Float, initialValue: Float = 0f) {

    var value: Float = initialValue
        private set
    var velocity: Float = 0f
        private set
    var target: Float = initialValue

    private val omega = (2.0 * PI / response.coerceAtLeast(MIN_RESPONSE)).toFloat()
    private val damping = 2f * dampingRatio.coerceAtLeast(MIN_DAMPING) * omega

    /** True when the value sits on the target and is not moving. */
    val isAtRest: Boolean get() = value == target && velocity == 0f

    /** Jump to [newValue] and stop. */
    fun snapTo(newValue: Float) {
        value = newValue
        target = newValue
        velocity = 0f
    }

    /**
     * Advance by [dtSeconds] (clamped to [MAX_STEP]; zero, negative or NaN does nothing).
     * Returns true while still moving, false once it has settled on the target.
     */
    fun step(dtSeconds: Float): Boolean {
        if (isAtRest) return false
        if (!(dtSeconds > 0f)) return true
        var remaining = dtSeconds.coerceAtMost(MAX_STEP)
        while (remaining > 0f) {
            val h = if (remaining < SUBSTEP) remaining else SUBSTEP
            val accel = -omega * omega * (value - target) - damping * velocity
            velocity += accel * h
            value += velocity * h
            remaining -= h
        }
        if (abs(value - target) < REST_DISTANCE && abs(velocity) < REST_VELOCITY) {
            value = target
            velocity = 0f
            return false
        }
        return true
    }

    private companion object {
        const val MIN_RESPONSE = 0.05f
        const val MIN_DAMPING = 0.05f
        const val SUBSTEP = 1f / 240f
        const val MAX_STEP = 1f / 20f
        const val REST_DISTANCE = 0.001f
        const val REST_VELOCITY = 0.01f
    }
}
