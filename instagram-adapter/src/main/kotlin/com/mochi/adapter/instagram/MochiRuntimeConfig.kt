package com.mochi.adapter.instagram

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.Bundle
import com.mochi.glass.GlassConfig

/**
 * Read-only IPC contract between the MOCHI settings process and the Instagram process.
 * Only visual settings cross this boundary; no credentials or arbitrary commands are exposed.
 */
object MochiRuntimeContract {
    const val AUTHORITY = "com.mochi.app.runtime"
    val SETTINGS_URI: Uri = Uri.parse("content://$AUTHORITY/settings/instagram")
    const val METHOD_READ_INSTAGRAM = "read_instagram_settings"
    const val SCHEMA_VERSION = 1

    const val KEY_SCHEMA = "schema"
    const val KEY_AVAILABLE = "available"
    const val KEY_ENABLED = "enabled"
    const val KEY_TRANSPARENCY = "transparency"
    const val KEY_BLUR = "blur"
    const val KEY_SATURATION = "saturation"
    const val KEY_COLOR = "color"
    const val KEY_HIGHLIGHT = "highlight"
    const val KEY_SHADOW = "shadow"
    const val KEY_REFLECTION = "reflection"
    const val KEY_CORNER = "corner"
    const val KEY_REFRACTION_HEIGHT = "refraction_height"
    const val KEY_REFRACTION_AMOUNT = "refraction_amount"
    const val KEY_CHROMATIC = "chromatic"
    const val KEY_ANIMATION = "animation"
    const val KEY_RESOLUTION = "resolution"
}

/** Fail-closed snapshot. A missing provider or invalid response never enables the adapter. */
data class InstagramRuntimeConfig(
    val available: Boolean = false,
    val enabled: Boolean = false,
    val glass: GlassConfig = GlassConfig().sanitized(),
) {
    val shouldApply: Boolean get() = available && enabled

    companion object {
        fun unavailable(): InstagramRuntimeConfig = InstagramRuntimeConfig()

        internal fun fromBundle(bundle: Bundle?): InstagramRuntimeConfig {
            if (bundle == null ||
                !bundle.getBoolean(MochiRuntimeContract.KEY_AVAILABLE, false) ||
                bundle.getInt(MochiRuntimeContract.KEY_SCHEMA, -1) != MochiRuntimeContract.SCHEMA_VERSION
            ) return unavailable()

            val config = GlassConfig(
                transparency = bundle.getFloat(MochiRuntimeContract.KEY_TRANSPARENCY, GlassConfig.DEFAULT_TRANSPARENCY),
                blurDp = bundle.getFloat(MochiRuntimeContract.KEY_BLUR, GlassConfig.DEFAULT_BLUR_DP),
                saturation = bundle.getFloat(MochiRuntimeContract.KEY_SATURATION, GlassConfig.DEFAULT_SATURATION),
                glassColor = bundle.getInt(MochiRuntimeContract.KEY_COLOR, GlassConfig.DARK_GLASS_COLOR),
                highlightIntensity = bundle.getFloat(MochiRuntimeContract.KEY_HIGHLIGHT, GlassConfig.DEFAULT_HIGHLIGHT),
                shadowIntensity = bundle.getFloat(MochiRuntimeContract.KEY_SHADOW, GlassConfig.DEFAULT_SHADOW),
                reflectionIntensity = bundle.getFloat(MochiRuntimeContract.KEY_REFLECTION, GlassConfig.DEFAULT_REFLECTION),
                cornerRadiusDp = bundle.getFloat(MochiRuntimeContract.KEY_CORNER, GlassConfig.CAPSULE),
                refractionHeightDp = bundle.getFloat(MochiRuntimeContract.KEY_REFRACTION_HEIGHT, GlassConfig.DEFAULT_REFRACTION_HEIGHT_DP),
                refractionAmountDp = bundle.getFloat(MochiRuntimeContract.KEY_REFRACTION_AMOUNT, GlassConfig.DEFAULT_REFRACTION_AMOUNT_DP),
                chromaticAberration = bundle.getFloat(MochiRuntimeContract.KEY_CHROMATIC, GlassConfig.DEFAULT_CHROMATIC),
                animationIntensity = bundle.getFloat(MochiRuntimeContract.KEY_ANIMATION, GlassConfig.DEFAULT_ANIMATION),
                backdropResolutionScale = bundle.getFloat(MochiRuntimeContract.KEY_RESOLUTION, GlassConfig.DEFAULT_RESOLUTION_SCALE),
            ).sanitized()

            return InstagramRuntimeConfig(
                available = true,
                enabled = bundle.getBoolean(MochiRuntimeContract.KEY_ENABLED, false),
                glass = config,
            )
        }
    }
}

/** One bounded IPC read. All failures are converted into a disabled snapshot. */
internal object InstagramRuntimeConfigClient {
    fun read(context: Context): InstagramRuntimeConfig = try {
        val response = context.contentResolver.call(
            MochiRuntimeContract.SETTINGS_URI,
            MochiRuntimeContract.METHOD_READ_INSTAGRAM,
            null,
            null,
        )
        InstagramRuntimeConfig.fromBundle(response)
    } catch (_: Exception) {
        InstagramRuntimeConfig.unavailable()
    }
}
