package com.mochi.adapter.instagram

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InstagramTargetTest {
    @Test fun pillTargetSnapsInitiallyAndDoesNotEmitUnchangedFrames() {
        val tracker = PillTargetTracker()
        val first = tracker.update(0, 10f, 20f)
        assertEquals(PillTargetUpdate(10f, 20f, false), first)
        assertEquals(null, tracker.update(0, 10f, 20f))
    }

    @Test fun pillTargetAnimatesOnlyWhenSelectionChanges() {
        val tracker = PillTargetTracker()
        tracker.update(0, 10f, 20f)
        assertEquals(PillTargetUpdate(30f, 20f, true), tracker.update(1, 30f, 20f))
        assertEquals(null, tracker.update(1, 30f, 20f))
    }

    @Test fun pillTargetSnapsWhenLayoutMovesWithoutSelectionChange() {
        val tracker = PillTargetTracker()
        tracker.update(2, 10f, 20f)
        assertEquals(PillTargetUpdate(12f, 24f, false), tracker.update(2, 12f, 24f))
    }

    @Test fun pillTargetCanRetargetAnAnimationWhenSelectionChangesAgain() {
        val tracker = PillTargetTracker()
        tracker.update(0, 10f, 20f)
        assertEquals(PillTargetUpdate(20f, 20f, true), tracker.update(1, 20f, 20f))
        assertEquals(PillTargetUpdate(30f, 20f, true), tracker.update(2, 30f, 20f))
    }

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
