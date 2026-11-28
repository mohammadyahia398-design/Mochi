package com.mochi.glass

/**
 * Every adjustable value of a glass surface, in one immutable object.
 *
 * Adapters and the future settings screen build a [GlassConfig]; the engine always
 * applies [sanitized], so a bad value can never crash rendering. Use [errors] to
 * show messages to the user, and [sanitized] to get a safe copy.
 *
 * All sizes are in dp. All 0..1 values are fractions.
 */
data class GlassConfig(
    /** 0 = tint is fully opaque, 1 = no tint at all. Tint opacity is `1 - transparency`. */
    val transparency: Float = DEFAULT_TRANSPARENCY,
    /** Blur radius applied to the captured background. 0 = no blur. */
    val blurDp: Float = DEFAULT_BLUR_DP,
    /** Saturation of the captured background. 1 = unchanged. */
    val saturation: Float = DEFAULT_SATURATION,
    /** Glass tint colour. The alpha byte is ignored; use [transparency] instead. */
    val glassColor: Int = DARK_GLASS_COLOR,
    /** Strength of the angled rim light and the thin outline. 0 = none. */
    val highlightIntensity: Float = DEFAULT_HIGHLIGHT,
    /** Strength of the outer shadow and the inner edge shadow. 0 = none. */
    val shadowIntensity: Float = DEFAULT_SHADOW,
    /** Strength of the soft top-down light gradient on the surface. 0 = none. */
    val reflectionIntensity: Float = DEFAULT_REFLECTION,
    /** Corner radius, or [CAPSULE] for fully rounded ends. */
    val cornerRadiusDp: Float = CAPSULE,
    /** Fixed width; null = fill the available width. */
    val widthDp: Float? = null,
    /** Fixed height; null = fill the available height. */
    val heightDp: Float? = null,
    /** Width of the curved edge band that bends the background. 0 = no refraction. */
    val refractionHeightDp: Float = DEFAULT_REFRACTION_HEIGHT_DP,
    /** How far the background is displaced at the edge. 0 = no refraction. */
    val refractionAmountDp: Float = DEFAULT_REFRACTION_AMOUNT_DP,
    /** Colour fringing at the edge (prism effect). 0 = off, 1 = full. */
    val chromaticAberration: Float = DEFAULT_CHROMATIC,
    /** Scales press feedback (grow + glow). 0 = no animation at all. */
    val animationIntensity: Float = DEFAULT_ANIMATION,
    /**
     * Fraction of the real resolution used to capture and blur the background.
     * Lower = faster but softer. Blur hides the loss, so 0.33 is a good default.
     */
    val backdropResolutionScale: Float = DEFAULT_RESOLUTION_SCALE,
) {

    // ---- Values derived from the settings above (use on a sanitized config) ----

    /** Opacity of the glass tint, 0..1. */
    val tintAlpha: Float get() = 1f - transparency

    /** Opacity of the angled rim light. */
    val rimAlpha: Float get() = highlightIntensity

    /** Opacity of the thin uniform outline. */
    val edgeAlpha: Float get() = highlightIntensity * EDGE_ALPHA_FACTOR

    /** Opacity of the outer shadow. */
    val shadowAlpha: Float get() = shadowIntensity

    /** Opacity of the inner edge shadow. */
    val innerShadowAlpha: Float get() = shadowIntensity * INNER_SHADOW_FACTOR

    /** Opacity of the top light gradient. */
    val sheenAlpha: Float get() = reflectionIntensity * SHEEN_ALPHA_FACTOR

    /** True when the lens (edge refraction) should run. */
    val hasRefraction: Boolean get() = refractionHeightDp > 0f && refractionAmountDp > 0f

    /** Human-readable problems with this config; empty list = valid. */
    fun errors(): List<String> {
        val problems = ArrayList<String>()
        fun check(name: String, value: Float, min: Float, max: Float) {
            if (value.isNaN() || value < min || value > max) problems += "$name must be between $min and $max"
        }
        check("transparency", transparency, 0f, 1f)
        check("blurDp", blurDp, 0f, MAX_BLUR_DP)
        check("saturation", saturation, 0f, MAX_SATURATION)
        check("highlightIntensity", highlightIntensity, 0f, 1f)
        check("shadowIntensity", shadowIntensity, 0f, 1f)
        check("reflectionIntensity", reflectionIntensity, 0f, 1f)
        check("refractionHeightDp", refractionHeightDp, 0f, MAX_REFRACTION_HEIGHT_DP)
        check("refractionAmountDp", refractionAmountDp, 0f, MAX_REFRACTION_AMOUNT_DP)
        check("chromaticAberration", chromaticAberration, 0f, 1f)
        check("animationIntensity", animationIntensity, 0f, 1f)
        check("backdropResolutionScale", backdropResolutionScale, MIN_RESOLUTION_SCALE, 1f)
        if (cornerRadiusDp.isNaN() || (cornerRadiusDp != CAPSULE && (cornerRadiusDp < 0f || cornerRadiusDp > MAX_CORNER_DP))) {
            problems += "cornerRadiusDp must be CAPSULE (-1) or between 0 and $MAX_CORNER_DP"
        }
        widthDp?.let { check("widthDp", it, MIN_SIZE_DP, MAX_SIZE_DP) }
        heightDp?.let { check("heightDp", it, MIN_SIZE_DP, MAX_SIZE_DP) }
        return problems
    }

    /** True when [errors] is empty. */
    val isValid: Boolean get() = errors().isEmpty()

    /**
     * A safe copy: out-of-range values are clamped, NaN falls back to the default,
     * and the colour is made opaque. Always returns a valid config.
     */
    fun sanitized(): GlassConfig = GlassConfig(
        transparency = transparency.clean(0f, 1f, DEFAULT_TRANSPARENCY),
        blurDp = blurDp.clean(0f, MAX_BLUR_DP, DEFAULT_BLUR_DP),
        saturation = saturation.clean(0f, MAX_SATURATION, DEFAULT_SATURATION),
        glassColor = glassColor or OPAQUE_MASK,
        highlightIntensity = highlightIntensity.clean(0f, 1f, DEFAULT_HIGHLIGHT),
        shadowIntensity = shadowIntensity.clean(0f, 1f, DEFAULT_SHADOW),
        reflectionIntensity = reflectionIntensity.clean(0f, 1f, DEFAULT_REFLECTION),
        cornerRadiusDp = when {
            cornerRadiusDp.isNaN() || cornerRadiusDp < 0f -> CAPSULE
            else -> cornerRadiusDp.coerceAtMost(MAX_CORNER_DP)
        },
        widthDp = widthDp?.let { if (it.isNaN()) null else it.coerceIn(MIN_SIZE_DP, MAX_SIZE_DP) },
        heightDp = heightDp?.let { if (it.isNaN()) null else it.coerceIn(MIN_SIZE_DP, MAX_SIZE_DP) },
        refractionHeightDp = refractionHeightDp.clean(0f, MAX_REFRACTION_HEIGHT_DP, DEFAULT_REFRACTION_HEIGHT_DP),
        refractionAmountDp = refractionAmountDp.clean(0f, MAX_REFRACTION_AMOUNT_DP, DEFAULT_REFRACTION_AMOUNT_DP),
        chromaticAberration = chromaticAberration.clean(0f, 1f, DEFAULT_CHROMATIC),
        animationIntensity = animationIntensity.clean(0f, 1f, DEFAULT_ANIMATION),
        backdropResolutionScale = backdropResolutionScale.clean(MIN_RESOLUTION_SCALE, 1f, DEFAULT_RESOLUTION_SCALE),
    )

    private fun Float.clean(min: Float, max: Float, fallback: Float): Float =
        if (isNaN()) fallback else coerceIn(min, max)

    companion object {
        /** Use as [cornerRadiusDp] for fully rounded (pill) ends. */
        const val CAPSULE = -1f

        const val DEFAULT_TRANSPARENCY = 0.6f
        const val DEFAULT_BLUR_DP = 8f
        const val DEFAULT_SATURATION = 1.5f
        const val DEFAULT_HIGHLIGHT = 0.5f
        const val DEFAULT_SHADOW = 0.3f
        const val DEFAULT_REFLECTION = 0.5f
        const val DEFAULT_REFRACTION_HEIGHT_DP = 18f
        const val DEFAULT_REFRACTION_AMOUNT_DP = 16f
        const val DEFAULT_CHROMATIC = 1f
        const val DEFAULT_ANIMATION = 1f
        const val DEFAULT_RESOLUTION_SCALE = 0.33f

        const val MAX_BLUR_DP = 48f
        const val MAX_SATURATION = 3f
        const val MAX_CORNER_DP = 200f
        const val MAX_REFRACTION_HEIGHT_DP = 64f
        const val MAX_REFRACTION_AMOUNT_DP = 48f
        const val MIN_SIZE_DP = 1f
        const val MAX_SIZE_DP = 2000f
        const val MIN_RESOLUTION_SCALE = 0.1f

        private const val EDGE_ALPHA_FACTOR = 0.24f
        private const val INNER_SHADOW_FACTOR = 0.5f
        private const val SHEEN_ALPHA_FACTOR = 0.16f
        private const val OPAQUE_MASK = 0xFF000000.toInt()

        /** Near-black glass (good over dark themes). Same tint as the InstaGlass dark capsule. */
        val DARK_GLASS_COLOR: Int = 0xFF121212.toInt()

        /** Near-white glass (good over light themes). */
        val LIGHT_GLASS_COLOR: Int = 0xFFFAFAFA.toInt()
    }
}
