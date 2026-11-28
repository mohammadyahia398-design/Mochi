package com.mochi.adapter.instagram

import com.mochi.glass.GlassConfig
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InstagramRuntimeConfigTest {
    @Test fun unavailableProviderFailsClosed() {
        assertFalse(InstagramRuntimeConfig.unavailable().shouldApply)
    }

    @Test fun disabledSettingNeverInstallsTheOverlay() {
        assertFalse(InstagramRuntimeConfig(available = true, enabled = false).shouldApply)
    }

    @Test fun onlyAvailableAndEnabledSettingsActivateTheAdapter() {
        assertTrue(InstagramRuntimeConfig(available = true, enabled = true).shouldApply)
    }

    @Test fun incomingConfigIsSanitizedBeforeItReachesTheRenderer() {
        val safe = GlassConfig(blurDp = Float.POSITIVE_INFINITY, transparency = Float.NaN).sanitized()
        assertTrue(safe.isValid)
        assertEqualsDefaults(safe)
    }

    private fun assertEqualsDefaults(config: GlassConfig) {
        org.junit.Assert.assertEquals(GlassConfig.MAX_BLUR_DP, config.blurDp, 0f)
        org.junit.Assert.assertEquals(GlassConfig.DEFAULT_TRANSPARENCY, config.transparency, 0f)
    }
}
