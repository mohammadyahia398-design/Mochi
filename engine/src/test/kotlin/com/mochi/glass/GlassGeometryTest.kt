package com.mochi.glass

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class GlassGeometryTest {

    private val noShadow = GlassConfig(shadowIntensity = 0f)

    @Test
    fun fillsTheBoundsWhenNoSizeIsSet() {
        val rect = GlassGeometry.glassRect(300f, 100f, noShadow, 2f)!!
        assertEquals(0f, rect.left, 0f)
        assertEquals(0f, rect.top, 0f)
        assertEquals(300f, rect.width, 0f)
        assertEquals(100f, rect.height, 0f)
    }

    @Test
    fun leavesRoomForTheShadow() {
        val extent = (GlassGeometry.SHADOW_BLUR_DP + GlassGeometry.SHADOW_OFFSET_Y_DP) * 2f
        val rect = GlassGeometry.glassRect(300f, 100f, GlassConfig(shadowIntensity = 0.3f), 2f)!!
        assertEquals(extent, rect.left, 0.001f)
        assertEquals(300f - 2f * extent, rect.width, 0.001f)
        assertEquals(extent, GlassGeometry.shadowExtentPx(GlassConfig(shadowIntensity = 0.3f), 2f), 0.001f)
        assertEquals(0f, GlassGeometry.shadowExtentPx(noShadow, 2f), 0f)
    }

    @Test
    fun fixedSizeIsCentredAndConvertedFromDp() {
        val rect = GlassGeometry.glassRect(400f, 200f, noShadow.copy(widthDp = 100f, heightDp = 40f), 2f)!!
        assertEquals(200f, rect.width, 0.001f)
        assertEquals(80f, rect.height, 0.001f)
        assertEquals(100f, rect.left, 0.001f)
        assertEquals(60f, rect.top, 0.001f)
    }

    @Test
    fun fixedSizeNeverExceedsTheBounds() {
        val rect = GlassGeometry.glassRect(100f, 50f, noShadow.copy(widthDp = 500f, heightDp = 500f), 1f)!!
        assertEquals(100f, rect.width, 0f)
        assertEquals(50f, rect.height, 0f)
    }

    @Test
    fun emptyOrInvalidInputGivesNull() {
        assertNull(GlassGeometry.glassRect(0f, 100f, noShadow, 2f))
        assertNull(GlassGeometry.glassRect(100f, 100f, noShadow, 0f))
        assertNull(GlassGeometry.glassRect(100f, 100f, noShadow, Float.NaN))
        assertNull(GlassGeometry.glassRect(10f, 10f, GlassConfig(shadowIntensity = 1f), 2f))
        assertNotNull(GlassGeometry.glassRect(100f, 100f, noShadow, 1f))
    }

    @Test
    fun capsuleRadiusIsHalfTheShortSide() {
        assertEquals(25f, GlassGeometry.cornerRadiusPx(300f, 50f, GlassConfig(), 2f), 0f)
        assertEquals(25f, GlassGeometry.cornerRadiusPx(50f, 300f, GlassConfig(), 2f), 0f)
    }

    @Test
    fun fixedRadiusIsConvertedAndCapped() {
        assertEquals(40f, GlassGeometry.cornerRadiusPx(300f, 200f, GlassConfig(cornerRadiusDp = 20f), 2f), 0f)
        assertEquals(100f, GlassGeometry.cornerRadiusPx(300f, 200f, GlassConfig(cornerRadiusDp = 200f), 2f), 0f)
        assertEquals(0f, GlassGeometry.cornerRadiusPx(300f, 200f, GlassConfig(cornerRadiusDp = 0f), 2f), 0f)
    }

    @Test
    fun backdropSizeRoundsUpAndIsAtLeastOne() {
        assertEquals(Pair(150, 25), GlassGeometry.backdropSize(300f, 50f, 0.5f))
        assertEquals(Pair(151, 26), GlassGeometry.backdropSize(301f, 51f, 0.5f))
        assertEquals(Pair(1, 1), GlassGeometry.backdropSize(1f, 1f, 0.1f))
        assertNull(GlassGeometry.backdropSize(0f, 10f, 0.5f))
        assertNull(GlassGeometry.backdropSize(10f, 10f, 0f))
    }
}
