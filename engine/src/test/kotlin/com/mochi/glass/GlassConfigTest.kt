package com.mochi.glass

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassConfigTest {

    @Test
    fun defaultsAreValid() {
        val config = GlassConfig()
        assertTrue(config.errors().isEmpty())
        assertTrue(config.isValid)
        assertEquals(config, config.sanitized())
    }

    @Test
    fun defaultValuesMatchTheReferenceLook() {
        val config = GlassConfig()
        assertEquals(0.4f, config.tintAlpha, 0.0001f)
        assertEquals(0.5f, config.rimAlpha, 0.0001f)
        assertEquals(0.12f, config.edgeAlpha, 0.0001f)
        assertEquals(GlassConfig.CAPSULE, config.cornerRadiusDp, 0f)
        assertTrue(config.hasRefraction)
        assertNull(config.widthDp)
        assertNull(config.heightDp)
    }

    @Test
    fun outOfRangeValuesAreReportedAndClamped() {
        val bad = GlassConfig(transparency = 1.5f, blurDp = -3f, saturation = 99f, animationIntensity = 2f)
        assertFalse(bad.isValid)
        assertEquals(4, bad.errors().size)
        val fixed = bad.sanitized()
        assertTrue(fixed.isValid)
        assertEquals(1f, fixed.transparency, 0f)
        assertEquals(0f, fixed.blurDp, 0f)
        assertEquals(GlassConfig.MAX_SATURATION, fixed.saturation, 0f)
        assertEquals(1f, fixed.animationIntensity, 0f)
    }

    @Test
    fun nanFallsBackToTheDefault() {
        val fixed = GlassConfig(transparency = Float.NaN, blurDp = Float.NaN, cornerRadiusDp = Float.NaN).sanitized()
        assertEquals(GlassConfig.DEFAULT_TRANSPARENCY, fixed.transparency, 0f)
        assertEquals(GlassConfig.DEFAULT_BLUR_DP, fixed.blurDp, 0f)
        assertEquals(GlassConfig.CAPSULE, fixed.cornerRadiusDp, 0f)
    }

    @Test
    fun infinityIsClampedNotKept() {
        val fixed = GlassConfig(blurDp = Float.POSITIVE_INFINITY, highlightIntensity = Float.NEGATIVE_INFINITY).sanitized()
        assertEquals(GlassConfig.MAX_BLUR_DP, fixed.blurDp, 0f)
        assertEquals(0f, fixed.highlightIntensity, 0f)
    }

    @Test
    fun cornerRadiusRules() {
        assertTrue(GlassConfig(cornerRadiusDp = 0f).isValid)
        assertTrue(GlassConfig(cornerRadiusDp = 24f).isValid)
        assertFalse(GlassConfig(cornerRadiusDp = -5f).isValid)
        assertFalse(GlassConfig(cornerRadiusDp = 500f).isValid)
        assertEquals(GlassConfig.CAPSULE, GlassConfig(cornerRadiusDp = -5f).sanitized().cornerRadiusDp, 0f)
        assertEquals(GlassConfig.MAX_CORNER_DP, GlassConfig(cornerRadiusDp = 500f).sanitized().cornerRadiusDp, 0f)
    }

    @Test
    fun sizeRules() {
        assertTrue(GlassConfig(widthDp = 120f, heightDp = 54f).isValid)
        assertFalse(GlassConfig(widthDp = 0f).isValid)
        assertFalse(GlassConfig(heightDp = 5000f).isValid)
        val fixed = GlassConfig(widthDp = 0f, heightDp = Float.NaN).sanitized()
        assertEquals(GlassConfig.MIN_SIZE_DP, fixed.widthDp!!, 0f)
        assertNull(fixed.heightDp)
    }

    @Test
    fun colourBecomesOpaque() {
        val fixed = GlassConfig(glassColor = 0x00FF0000).sanitized()
        assertEquals(0xFFFF0000.toInt(), fixed.glassColor)
    }

    @Test
    fun refractionNeedsBothHeightAndAmount() {
        assertFalse(GlassConfig(refractionHeightDp = 0f).hasRefraction)
        assertFalse(GlassConfig(refractionAmountDp = 0f).hasRefraction)
        assertTrue(GlassConfig(refractionHeightDp = 10f, refractionAmountDp = 10f).hasRefraction)
    }

    @Test
    fun resolutionScaleHasAFloor() {
        assertEquals(GlassConfig.MIN_RESOLUTION_SCALE, GlassConfig(backdropResolutionScale = 0f).sanitized().backdropResolutionScale, 0f)
    }
}
