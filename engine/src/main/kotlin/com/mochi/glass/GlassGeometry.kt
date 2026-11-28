package com.mochi.glass

import kotlin.math.ceil
import kotlin.math.min

/** A plain rectangle in pixels (kept free of Android classes so it can be unit-tested). */
data class GlassRect(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
}

/** Pure layout maths for a glass surface. All inputs are expected to come from a sanitized config. */
object GlassGeometry {

    /** Blur radius of the outer shadow. */
    const val SHADOW_BLUR_DP = 6f

    /** How far the outer shadow is pushed down. */
    const val SHADOW_OFFSET_Y_DP = 2f

    /** Space kept free around the glass for the outer shadow. 0 when shadows are off. */
    fun shadowExtentPx(config: GlassConfig, density: Float): Float =
        if (config.shadowAlpha <= 0f) 0f else (SHADOW_BLUR_DP + SHADOW_OFFSET_Y_DP) * density

    /**
     * Where the glass sits inside bounds of [boundsWidth] x [boundsHeight] pixels:
     * centred, at the configured size (never larger than what is available after
     * leaving room for the shadow). Null when there is no room or [density] is not positive.
     */
    fun glassRect(boundsWidth: Float, boundsHeight: Float, config: GlassConfig, density: Float): GlassRect? {
        if (!(density > 0f)) return null
        val extent = shadowExtentPx(config, density)
        val availW = boundsWidth - 2f * extent
        val availH = boundsHeight - 2f * extent
        if (!(availW > 0f) || !(availH > 0f)) return null
        val w = config.widthDp?.let { (it * density).coerceAtMost(availW) } ?: availW
        val h = config.heightDp?.let { (it * density).coerceAtMost(availH) } ?: availH
        val left = extent + (availW - w) / 2f
        val top = extent + (availH - h) / 2f
        return GlassRect(left, top, left + w, top + h)
    }

    /** Corner radius in pixels. Fully rounded ends, or the configured radius capped to half the short side. */
    fun cornerRadiusPx(width: Float, height: Float, config: GlassConfig, density: Float): Float {
        val maxRadius = min(width, height) / 2f
        return if (config.cornerRadiusDp < 0f) maxRadius else (config.cornerRadiusDp * density).coerceAtMost(maxRadius)
    }

    /** Pixel size of the reduced-resolution background capture (at least 1x1). Null for an empty area. */
    fun backdropSize(width: Float, height: Float, scale: Float): Pair<Int, Int>? {
        if (!(width > 0f) || !(height > 0f) || !(scale > 0f)) return null
        return Pair(ceil(width * scale).toInt().coerceAtLeast(1), ceil(height * scale).toInt().coerceAtLeast(1))
    }
}
