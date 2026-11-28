package com.mochi.glass

import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.ViewTreeObserver

/**
 * A ready-made view that shows a [GlassSurfaceDrawable] as its background, refreshes the
 * captured background before every frame, and gives press feedback (grow + glow).
 *
 * Set [backdropSource] to say what is behind the glass. Call [release] when the view is
 * no longer needed. The view is clickable by default so it receives the whole touch gesture.
 */
class GlassView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    private val pressEffect = GlassPressEffect(onChanged = { onPressChanged() })
    private val surface = GlassSurfaceDrawable(resources.displayMetrics.density, pressEffect = pressEffect)

    private var released = false

    private val preDrawListener = ViewTreeObserver.OnPreDrawListener {
        surface.updateBackdrop()
        true
    }

    /** The glass settings; invalid values are repaired automatically. */
    var config: GlassConfig
        get() = surface.config
        set(value) {
            surface.config = value
            pressEffect.animationIntensity = surface.config.animationIntensity
        }

    /** What is drawn behind the glass. Null = no capture (tint only). */
    var backdropSource: GlassBackdropSource?
        get() = surface.backdropSource
        set(value) {
            surface.backdropSource = value
            invalidate()
        }

    /** What the surface is really drawing right now. */
    val tier: GlassTier get() = surface.tier

    /** Turn press feedback off without changing [config]. */
    var pressFeedbackEnabled: Boolean = true

    init {
        background = surface
        isClickable = true
        pressEffect.animationIntensity = surface.config.animationIntensity
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!released) viewTreeObserver.addOnPreDrawListener(preDrawListener)
    }

    override fun onDetachedFromWindow() {
        val observer = viewTreeObserver
        if (observer.isAlive) observer.removeOnPreDrawListener(preDrawListener)
        pressEffect.cancel()
        super.onDetachedFromWindow()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (pressFeedbackEnabled) {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> pressEffect.onPress(event.x, event.y)
                MotionEvent.ACTION_MOVE -> pressEffect.onMove(event.x, event.y)
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> pressEffect.onRelease()
            }
        }
        return super.onTouchEvent(event)
    }

    /** Stop animations and free the captured background. The view cannot be reused afterwards. */
    fun release() {
        if (released) return
        released = true
        val observer = viewTreeObserver
        if (observer.isAlive) observer.removeOnPreDrawListener(preDrawListener)
        pressEffect.dispose()
        surface.release()
        scaleX = 1f
        scaleY = 1f
        isClickable = false
        isFocusable = false
        background = null
    }

    private fun onPressChanged() {
        val s = pressEffect.scale
        scaleX = s
        scaleY = s
        invalidate()
    }
}
