package com.mochi.app.settings

import com.mochi.glass.GlassConfig

/**
 * User-owned settings for one target application.
 * Values mirror the shared engine but remain independent for each app.
 */
data class AppGlassSettings(
    val enabled: Boolean = false,
    val transparency: Float = 0.72f,
    val blurDp: Float = 12f,
    val saturation: Float = 1.3f,
    val glassColor: Int = GlassConfig.DARK_GLASS_COLOR,
    val highlightIntensity: Float = 0.72f,
    val shadowIntensity: Float = 0.38f,
    val reflectionIntensity: Float = 0.68f,
    val cornerRadiusDp: Float = GlassConfig.CAPSULE,
    val refractionHeightDp: Float = 16f,
    val refractionAmountDp: Float = 10f,
    val chromaticAberration: Float = 0.25f,
    val animationIntensity: Float = 0.55f,
    val backdropResolutionScale: Float = 0.33f,
) {
    fun toGlassConfig(): GlassConfig = GlassConfig(
        transparency = transparency,
        blurDp = blurDp,
        saturation = saturation,
        glassColor = glassColor,
        highlightIntensity = highlightIntensity,
        shadowIntensity = shadowIntensity,
        reflectionIntensity = reflectionIntensity,
        cornerRadiusDp = cornerRadiusDp,
        refractionHeightDp = refractionHeightDp,
        refractionAmountDp = refractionAmountDp,
        chromaticAberration = chromaticAberration,
        animationIntensity = animationIntensity,
        backdropResolutionScale = backdropResolutionScale,
    ).sanitized()

    companion object {
        fun defaultsFor(app: TargetApp): AppGlassSettings = when (app) {
            TargetApp.INSTAGRAM -> AppGlassSettings()
            else -> AppGlassSettings(enabled = false)
        }
    }
}
