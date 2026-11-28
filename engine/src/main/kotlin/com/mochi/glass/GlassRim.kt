/*
 * Adapted from InstaGlass GlassRim.kt (MIT, Copyright (c) 2026 maciasdav,
 * https://github.com/maciasdav/InstaGlass), which follows Highlight.Default of
 * Kyant0/backdrop (Apache-2.0). Changes: no global settings object (values are
 * passed in), the shader is optional so a device without AGSL still gets the outline.
 * See NOTICE in the repository root.
 */
package com.mochi.glass

import android.graphics.BlendMode
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RuntimeShader
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * The bright edge of a glass shape: a thin angled rim light (shader, added to what is
 * underneath) and a thin uniform outline. Both are drawn on a canvas already clipped
 * to the shape, because the stroke is twice as wide and its outer half must be cut off.
 */
internal class GlassRim(private val density: Float) {

    private val shader: RuntimeShader? = try {
        RuntimeShader(GlassShaders.HIGHLIGHT)
    } catch (t: Throwable) {
        GlassLog.w("rim shader unavailable; only the outline will be drawn", t)
        null
    }

    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.WHITE
        blendMode = BlendMode.PLUS
        val blur = RIM_WIDTH_DP * density / 2f
        if (blur > 0f) maskFilter = BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL)
    }.also { paint -> shader?.let { paint.shader = it } }

    private val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.WHITE
    }

    /** True when the angled rim light can be drawn. */
    val hasRimLight: Boolean get() = shader != null

    /** Thin outline with the same brightness all around. */
    fun drawEdge(canvas: Canvas, path: Path, alpha: Float) {
        if (alpha <= 0f) return
        edgePaint.alpha = (alpha * 255).roundToInt().coerceIn(0, 255)
        edgePaint.strokeWidth = ceil(RIM_WIDTH_DP * density) * 2f
        canvas.drawPath(path, edgePaint)
    }

    /** Angled rim light along the edge of [path], a shape of [w] x [h] with its origin at 0,0. */
    fun drawRim(canvas: Canvas, path: Path, w: Float, h: Float, radius: Float, alpha: Float) {
        val s = shader ?: return
        if (alpha <= 0f) return
        rimPaint.alpha = (alpha * 255).roundToInt().coerceIn(0, 255)
        rimPaint.strokeWidth = ceil(RIM_WIDTH_DP * density) * 2f
        s.setFloatUniform("size", w, h)
        s.setFloatUniform("cornerRadii", floatArrayOf(radius, radius, radius, radius))
        s.setColorUniform("color", Color.WHITE)
        s.setFloatUniform("angle", Math.toRadians(LIGHT_ANGLE_DEG.toDouble()).toFloat())
        s.setFloatUniform("falloff", FALLOFF)
        canvas.drawPath(path, rimPaint)
    }

    private companion object {
        /** Stroke width of the rim and outline. */
        const val RIM_WIDTH_DP = 0.5f

        /** Light direction in degrees (45 = top-left and bottom-right edges glow). */
        const val LIGHT_ANGLE_DEG = 45f

        /** 1 = the glow fades linearly away from the light direction. */
        const val FALLOFF = 1f
    }
}
