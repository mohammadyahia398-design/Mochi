package com.mochi.app.settings

import com.mochi.glass.GlassConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppGlassSettingsTest {
    @Test fun defaultsMatchTheInstagramAdapterStartingProfile() {
        val defaults = AppGlassSettings.defaultsFor(TargetApp.INSTAGRAM)
        assertFalse(defaults.enabled)
        assertEquals(0.72f, defaults.transparency, 0.0001f)
        assertEquals(12f, defaults.blurDp, 0.0001f)
        assertEquals(GlassConfig.CAPSULE, defaults.cornerRadiusDp, 0.0001f)
    }

    @Test fun unsupportedAppsStartDisabledAndHaveIndependentDefaults() {
        val whatsapp = AppGlassSettings.defaultsFor(TargetApp.WHATSAPP)
        val youtube = AppGlassSettings.defaultsFor(TargetApp.YOUTUBE)
        assertFalse(whatsapp.enabled)
        assertFalse(youtube.enabled)
        assertEquals(whatsapp, youtube)
    }

    @Test fun engineConfigSanitizesOutOfRangeValues() {
        val config = AppGlassSettings(
            transparency = 4f,
            blurDp = -10f,
            saturation = Float.NaN,
            refractionAmountDp = 200f,
        ).toGlassConfig()
        assertTrue(config.isValid)
        assertEquals(1f, config.transparency, 0.0001f)
        assertEquals(0f, config.blurDp, 0.0001f)
        assertEquals(GlassConfig.DEFAULT_SATURATION, config.saturation, 0.0001f)
        assertEquals(GlassConfig.MAX_REFRACTION_AMOUNT_DP, config.refractionAmountDp, 0.0001f)
    }

    @Test fun colorIsKeptAndCornerCapsuleIsPreserved() {
        val config = AppGlassSettings(
            glassColor = 0xFF153B63.toInt(),
            cornerRadiusDp = GlassConfig.CAPSULE,
        ).toGlassConfig()
        assertEquals(0xFF153B63.toInt(), config.glassColor)
        assertEquals(GlassConfig.CAPSULE, config.cornerRadiusDp, 0.0001f)
    }
}
