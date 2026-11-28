/*
 * The rendering pipeline here (reduced-resolution RenderNode of what is behind the
 * surface -> blur -> saturation -> lens shader -> tint -> rim light) is adapted from
 * InstaGlass CapsuleGlassDrawable.kt (MIT, Copyright (c) 2026 maciasdav,
 * https://github.com/maciasdav/InstaGlass). Everything Instagram-specific was removed:
 * the source of the background is now an interface, GlassBackdropSource. The shadows,
 * the light gradient and the tier fallback are new. See NOTICE in the repository root.
 */
package com.mochi.glass

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.BlurMaskFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.RenderEffect
import android.graphics.RenderNode
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.SystemClock
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Whatever lives behind a glass surface. An app adapter implements this; the engine
 * never knows which app it is.
 */
interface GlassBackdropSource {
    /** Colour painted first, under the captured content. TRANSPARENT = none. */
    val baseColor: Int get() = Color.TRANSPARENT

    /** False when there is nothing behind the glass to capture (the surface then draws only its tint). */
    fun hasBackdrop(): Boolean = true

    /**
     * Draw the content that sits behind the surface. The canvas is already scaled so
     * that its origin is the top-left corner of the glass and one unit is one real pixel
     * of the glass; just draw as if you were drawing the area behind the glass.
     */
    fun drawBackdrop(canvas: Canvas)
}

/**
 * A liquid-glass surface as a [Drawable]. Use it as a view background (see [GlassView])
 * or draw it directly. Main thread only.
 *
 * Call [updateBackdrop] before each frame (for example from an OnPreDrawListener) to
 * refresh the captured background, and [release] when finished.
 *
 * The drawable ignores [setAlpha] and [setColorFilter]; use [GlassConfig.transparency].
 */
class GlassSurfaceDrawable(
    private val density: Float,
    config: GlassConfig = GlassConfig(),
    backdropSource: GlassBackdropSource? = null,
    var pressEffect: GlassPressEffect? = null,
) : Drawable() {

    /** The active settings. Invalid values are repaired with [GlassConfig.sanitized]. */
    var config: GlassConfig = config.sanitized()
        set(value) {
            val clean = value.sanitized()
            if (clean == field) return
            field = clean
            configVersion++
            // A changed configuration gets one fresh attempt at compiling the lens shader.
            lensFailed = false
            invalidateSelf()
        }

    /** What is really being drawn right now (see [GlassTier]). */
    val tier: GlassTier
        get() = GlassCapabilities.tierFor(Build.VERSION.SDK_INT, lastCanvasHardware, lensFailed, backdropFailed)

    private val backdropNode = RenderNode("mochi-glass-backdrop")
    private val rim = GlassRim(density)
    private var lensShader: RuntimeShader? = null
    private var lensIsDispersion = false

    private val shapePath = Path()
    private val tintPaint = Paint()
    private val sheenPaint = Paint()
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glowMatrix = Matrix()
    private var glowShader: RadialGradient? = null
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        maskFilter = BlurMaskFilter(GlassGeometry.SHADOW_BLUR_DP * density, BlurMaskFilter.Blur.NORMAL)
    }
    private val innerShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = INNER_SHADOW_STROKE_DP * 2f * density
        maskFilter = BlurMaskFilter(INNER_SHADOW_BLUR_DP * density, BlurMaskFilter.Blur.NORMAL)
    }

    private var configVersion = 0
    private var effectVersion = -1
    private var effectW = 0
    private var effectH = 0
    private var recorded = false
    private var released = false
    private var lensFailed = false
    private var backdropFailed = false
    private var backdropFailureCount = 0
    private var nextBackdropRetryAtMs = 0L

    /** Replace the source safely and allow a previously failed capture to recover. */
    var backdropSource: GlassBackdropSource? = backdropSource
        set(value) {
            if (field === value) return
            field = value
            recorded = false
            backdropFailed = false
            backdropFailureCount = 0
            nextBackdropRetryAtMs = 0L
            invalidateSelf()
        }
    private var lastCanvasHardware = true
    private var sheenHeight = -1f
    private var sheenAlpha = -1f

    /** Re-record the background behind the surface. Cheap enough to call on every frame. */
    fun updateBackdrop() {
        if (released) return
        val source = backdropSource ?: run {
            recorded = false
            return
        }
        // Capture failures are isolated, but not permanent: retry with bounded backoff.
        if (backdropFailed && SystemClock.uptimeMillis() < nextBackdropRetryAtMs) return
        try {
            if (!source.hasBackdrop()) {
                val needsRedraw = recorded || backdropFailed
                recorded = false
                backdropFailed = false
                backdropFailureCount = 0
                nextBackdropRetryAtMs = 0L
                if (needsRedraw) invalidateSelf()
                return
            }
            val rect = currentRect() ?: return
            record(source, rect)
            backdropFailed = false
            backdropFailureCount = 0
            nextBackdropRetryAtMs = 0L
        } catch (t: Throwable) {
            recorded = false
            backdropFailed = true
            backdropFailureCount = (backdropFailureCount + 1).coerceAtMost(8)
            val delayMs = (250L shl (backdropFailureCount - 1)).coerceAtMost(MAX_BACKDROP_RETRY_DELAY_MS)
            nextBackdropRetryAtMs = SystemClock.uptimeMillis() + delayMs
            GlassLog.w("background capture failed; the glass is degraded and will retry safely", t)
            invalidateSelf()
        }
    }

    /** Free the captured background and detach from the source and press effect. The drawable draws nothing afterwards. */
    fun release() {
        released = true
        backdropNode.discardDisplayList()
        lensShader = null
        backdropSource = null
        pressEffect = null
        recorded = false
    }

    private fun currentRect(): GlassRect? {
        val b = bounds
        return GlassGeometry.glassRect(b.width().toFloat(), b.height().toFloat(), config, density)
    }

    private fun record(source: GlassBackdropSource, rect: GlassRect) {
        val cfg = config
        val size = GlassGeometry.backdropSize(rect.width, rect.height, cfg.backdropResolutionScale) ?: return
        val w = size.first
        val h = size.second
        val sx = w / rect.width
        val sy = h / rect.height

        backdropNode.setPosition(0, 0, w, h)
        val canvas = backdropNode.beginRecording(w, h)
        try {
            val base = source.baseColor
            if (Color.alpha(base) != 0) canvas.drawColor(base)
            canvas.scale(sx, sy)
            source.drawBackdrop(canvas)
        } finally {
            backdropNode.endRecording()
        }
        recorded = true

        if (w != effectW || h != effectH || effectVersion != configVersion) {
            val radius = GlassGeometry.cornerRadiusPx(rect.width, rect.height, cfg, density) * sx
            backdropNode.setRenderEffect(buildEffect(cfg, w, h, sx, radius))
            effectW = w
            effectH = h
            effectVersion = configVersion
        }
    }

    /** Blur, then saturation, then lens (the same order as the InstaGlass reference). */
    private fun buildEffect(cfg: GlassConfig, w: Int, h: Int, scale: Float, radius: Float): RenderEffect? {
        var effect: RenderEffect? = null

        val blurPx = cfg.blurDp * density * scale
        if (blurPx > 0f) {
            effect = RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
        }

        if (cfg.saturation != 1f) {
            val matrix = ColorMatrix()
            matrix.setSaturation(cfg.saturation)
            val saturate = RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(matrix))
            val inner = effect
            effect = if (inner == null) saturate else RenderEffect.createChainEffect(saturate, inner)
        }

        if (cfg.hasRefraction && !lensFailed) {
            try {
                val lens = lensEffect(cfg, w, h, scale, radius)
                val inner = effect
                effect = if (inner == null) lens else RenderEffect.createChainEffect(lens, inner)
            } catch (t: Throwable) {
                lensFailed = true
                GlassLog.w("lens shader failed; refraction is disabled", t)
            }
        }
        return effect
    }

    private fun lensEffect(cfg: GlassConfig, w: Int, h: Int, scale: Float, radius: Float): RenderEffect {
        val dispersion = cfg.chromaticAberration > 0f
        var shader = lensShader
        if (shader == null || lensIsDispersion != dispersion) {
            shader = RuntimeShader(if (dispersion) GlassShaders.REFRACTION_DISPERSION else GlassShaders.REFRACTION)
            lensShader = shader
            lensIsDispersion = dispersion
        }
        shader.setFloatUniform("size", w.toFloat(), h.toFloat())
        shader.setFloatUniform("offset", 0f, 0f)
        shader.setFloatUniform("cornerRadii", floatArrayOf(radius, radius, radius, radius))
        shader.setFloatUniform("refractionHeight", cfg.refractionHeightDp * density * scale)
        shader.setFloatUniform("refractionAmount", -cfg.refractionAmountDp * density * scale)
        shader.setFloatUniform("depthEffect", 1f)
        if (dispersion) shader.setFloatUniform("chromaticAberration", cfg.chromaticAberration)
        return RenderEffect.createRuntimeShaderEffect(shader, "content")
    }

    override fun draw(canvas: Canvas) {
        if (released) return
        val rect = currentRect() ?: return
        val cfg = config
        lastCanvasHardware = canvas.isHardwareAccelerated

        val w = rect.width
        val h = rect.height
        val radius = GlassGeometry.cornerRadiusPx(w, h, cfg, density)
        shapePath.rewind()
        shapePath.addRoundRect(0f, 0f, w, h, radius, radius, Path.Direction.CW)

        val saved = canvas.save()
        canvas.translate(bounds.left + rect.left, bounds.top + rect.top)
        drawOuterShadow(canvas, cfg, w, h, radius)
        canvas.clipPath(shapePath)
        if (tier == GlassTier.FLAT) {
            drawFlatSurface(canvas, cfg, w, h)
        } else {
            drawGlassSurface(canvas, cfg, w, h, radius)
        }
        canvas.restoreToCount(saved)
    }

    /** Soft shadow under the glass, cut out of the glass area so it does not darken the glass itself. */
    private fun drawOuterShadow(canvas: Canvas, cfg: GlassConfig, w: Float, h: Float, radius: Float) {
        if (cfg.shadowAlpha <= 0f) return
        val saved = canvas.save()
        canvas.clipOutPath(shapePath)
        shadowPaint.color = Color.argb((cfg.shadowAlpha * 255).roundToInt().coerceIn(0, 255), 0, 0, 0)
        val dy = GlassGeometry.SHADOW_OFFSET_Y_DP * density
        canvas.drawRoundRect(0f, dy, w, h + dy, radius, radius, shadowPaint)
        canvas.restoreToCount(saved)
    }

    private fun drawGlassSurface(canvas: Canvas, cfg: GlassConfig, w: Float, h: Float, radius: Float) {
        // 1. What is behind the glass (blurred, saturated, refracted), if it was captured.
        if (recorded && effectW > 0 && effectH > 0) {
            val saveCount = canvas.save()
            try {
                canvas.scale(w / effectW, h / effectH)
                canvas.drawRenderNode(backdropNode)
            } catch (t: RuntimeException) {
                // A stale or invalid RenderNode must degrade the surface, never crash the host app.
                recorded = false
                backdropFailed = true
                backdropFailureCount = (backdropFailureCount + 1).coerceAtMost(8)
                val delayMs = (250L shl (backdropFailureCount - 1)).coerceAtMost(MAX_BACKDROP_RETRY_DELAY_MS)
                nextBackdropRetryAtMs = SystemClock.uptimeMillis() + delayMs
                GlassLog.w("captured backdrop draw failed; using the safe tinted surface", t)
            } finally {
                canvas.restoreToCount(saveCount)
            }
        }
        // 2. Colour tint.
        tintPaint.color = cfg.glassColor
        tintPaint.alpha = (cfg.tintAlpha * 255).roundToInt().coerceIn(0, 255)
        canvas.drawRect(0f, 0f, w, h, tintPaint)
        // 3. Light gradient, press glow, inner shadow, outline and rim light.
        drawSheen(canvas, cfg, w, h)
        drawGlow(canvas)
        drawInnerShadow(canvas, cfg)
        rim.drawEdge(canvas, shapePath, cfg.edgeAlpha)
        rim.drawRim(canvas, shapePath, w, h, radius, cfg.rimAlpha)
    }

    /** Fallback: a mostly opaque tinted surface with gradient, glow and outline. No capture, no blur, no lens. */
    private fun drawFlatSurface(canvas: Canvas, cfg: GlassConfig, w: Float, h: Float) {
        tintPaint.color = cfg.glassColor
        tintPaint.alpha = (max(cfg.tintAlpha, FLAT_MIN_TINT_ALPHA) * 255).roundToInt().coerceIn(0, 255)
        canvas.drawRect(0f, 0f, w, h, tintPaint)
        drawSheen(canvas, cfg, w, h)
        drawGlow(canvas)
        rim.drawEdge(canvas, shapePath, cfg.edgeAlpha)
    }

    /** Soft reflection: white at the top fading to nothing by 55% of the height. */
    private fun drawSheen(canvas: Canvas, cfg: GlassConfig, w: Float, h: Float) {
        val alpha = cfg.sheenAlpha
        if (alpha <= 0f) return
        if (sheenHeight != h || sheenAlpha != alpha) {
            sheenPaint.shader = LinearGradient(
                0f, 0f, 0f, h * SHEEN_EXTENT,
                Color.argb((alpha * 255).roundToInt().coerceIn(0, 255), 255, 255, 255),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP,
            )
            sheenHeight = h
            sheenAlpha = alpha
        }
        canvas.drawRect(0f, 0f, w, h, sheenPaint)
    }

    /** Light under the finger while pressed. One shared gradient is moved around, so nothing is allocated per frame. */
    private fun drawGlow(canvas: Canvas) {
        val press = pressEffect ?: return
        val alpha = press.glowAlpha
        if (alpha <= 0f) return
        val rect = currentRect() ?: return
        var shader = glowShader
        if (shader == null) {
            shader = RadialGradient(0f, 0f, GLOW_RADIUS_DP * density, Color.WHITE, Color.TRANSPARENT, Shader.TileMode.CLAMP)
            glowShader = shader
            glowPaint.shader = shader
        }
        glowMatrix.setTranslate(press.touchX - bounds.left - rect.left, press.touchY - bounds.top - rect.top)
        shader.setLocalMatrix(glowMatrix)
        glowPaint.alpha = (alpha * 255).roundToInt().coerceIn(0, 255)
        canvas.drawPaint(glowPaint)
    }

    /** Darkening just inside the lower edge: the outline is blurred and shifted up, so mostly its lower part stays inside. */
    private fun drawInnerShadow(canvas: Canvas, cfg: GlassConfig) {
        val alpha = cfg.innerShadowAlpha
        if (alpha <= 0f) return
        innerShadowPaint.color = Color.argb((alpha * 255).roundToInt().coerceIn(0, 255), 0, 0, 0)
        canvas.save()
        canvas.translate(0f, -INNER_SHADOW_SHIFT_DP * density)
        canvas.drawPath(shapePath, innerShadowPaint)
        canvas.restore()
    }

    override fun setAlpha(alpha: Int) = Unit

    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    private companion object {
        const val FLAT_MIN_TINT_ALPHA = 0.85f
        const val SHEEN_EXTENT = 0.55f
        const val GLOW_RADIUS_DP = 64f
        const val INNER_SHADOW_STROKE_DP = 3f
        const val INNER_SHADOW_BLUR_DP = 4f
        const val INNER_SHADOW_SHIFT_DP = 2f
        const val MAX_BACKDROP_RETRY_DELAY_MS = 8_000L
    }
}
