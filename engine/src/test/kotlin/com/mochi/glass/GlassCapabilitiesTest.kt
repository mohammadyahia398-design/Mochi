package com.mochi.glass

import org.junit.Assert.assertEquals
import org.junit.Test

class GlassCapabilitiesTest {

    @Test
    fun fullOnAndroid13WithHardwareDrawing() {
        assertEquals(GlassTier.FULL, GlassCapabilities.tierFor(33, true, lensFailed = false, backdropFailed = false))
        assertEquals(GlassTier.FULL, GlassCapabilities.tierFor(36, true, lensFailed = false, backdropFailed = false))
    }

    @Test
    fun blurOnlyWhenTheShaderIsMissingOrFailed() {
        assertEquals(GlassTier.BLUR_ONLY, GlassCapabilities.tierFor(32, true, lensFailed = false, backdropFailed = false))
        assertEquals(GlassTier.BLUR_ONLY, GlassCapabilities.tierFor(31, true, lensFailed = false, backdropFailed = false))
        assertEquals(GlassTier.BLUR_ONLY, GlassCapabilities.tierFor(36, true, lensFailed = true, backdropFailed = false))
    }

    @Test
    fun flatWhenNothingAdvancedCanRun() {
        assertEquals(GlassTier.FLAT, GlassCapabilities.tierFor(30, true, lensFailed = false, backdropFailed = false))
        assertEquals(GlassTier.FLAT, GlassCapabilities.tierFor(36, false, lensFailed = false, backdropFailed = false))
        assertEquals(GlassTier.FLAT, GlassCapabilities.tierFor(36, true, lensFailed = false, backdropFailed = true))
        assertEquals(GlassTier.FLAT, GlassCapabilities.tierFor(36, true, lensFailed = true, backdropFailed = true))
    }
}
