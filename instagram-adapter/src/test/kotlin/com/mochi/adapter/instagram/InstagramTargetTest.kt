package com.mochi.adapter.instagram

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InstagramTargetTest {
    @Test fun acceptsOnlyTheInstagramMainProcess() {
        assertTrue(InstagramTarget.isMainProcess("com.instagram.android", "com.instagram.android"))
        assertFalse(InstagramTarget.isMainProcess("com.instagram.android", "com.instagram.android:mqtt"))
        assertFalse(InstagramTarget.isMainProcess("com.example.other", "com.example.other"))
        assertFalse(InstagramTarget.isMainProcess(null, null))
    }
    @Test fun tabSelectionUsesTheFirstSelectedTab() {
        assertEquals(2, InstagramTarget.selectedIndex(listOf(false, false, true, false)))
    }
    @Test fun tabSelectionFallsBackToFirstTabWhenStateIsUnavailable() {
        assertEquals(0, InstagramTarget.selectedIndex(listOf(false, false, false)))
        assertEquals(0, InstagramTarget.selectedIndex(emptyList()))
    }
    @Test fun tabResourceNamesRemainStableAndOrdered() {
        assertEquals(
            listOf("feed_tab", "clips_tab", "direct_tab", "search_tab", "profile_tab"),
            InstagramTarget.navigationTabResourceNames,
        )
    }
}
