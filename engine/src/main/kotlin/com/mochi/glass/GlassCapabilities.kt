package com.mochi.glass

import android.os.Build

/** How much of the glass effect can actually be drawn right now. */
enum class GlassTier {
    /** Background capture + blur + saturation + edge refraction (shader) + shader rim light. */
    FULL,

    /** Background capture + blur + saturation, but no refraction (shader unavailable or failed). */
    BLUR_ONLY,

    /** No background capture: a flat tinted surface with gradient, shadow and outline only. */
    FLAT,
}

/** Decides the [GlassTier]. The decision is a pure function so it can be unit-tested. */
object GlassCapabilities {
    /** RenderEffect (blur, colour filter) exists from Android 12 (API 31). */
    const val MIN_SDK_BLUR = 31

    /** RuntimeShader (AGSL) exists from Android 13 (API 33). */
    const val MIN_SDK_SHADER = 33

    fun tierFor(sdkInt: Int, hardwareAccelerated: Boolean, lensFailed: Boolean, backdropFailed: Boolean): GlassTier = when {
        !hardwareAccelerated || backdropFailed || sdkInt < MIN_SDK_BLUR -> GlassTier.FLAT
        sdkInt < MIN_SDK_SHADER || lensFailed -> GlassTier.BLUR_ONLY
        else -> GlassTier.FULL
    }

    /** The tier this device can reach at best (assuming hardware drawing and no runtime failures). */
    fun bestTier(): GlassTier = tierFor(Build.VERSION.SDK_INT, true, lensFailed = false, backdropFailed = false)
}
