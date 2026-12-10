package com.example.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class RouteScrollMemoryTest {

    @Test
    fun store_saveAndGetForRestore_roundTripsSnapshot() {
        val store = RouteScrollMemoryStore()
        val snap = RouteScrollSnapshot(
            anchorKey = "paper_42",
            firstVisibleItemIndex = 7,
            firstVisibleItemScrollOffset = 24,
            filterSignature = "all|"
        )

        store.save("folder:root", snap)

        assertEquals(snap, store.getSnapshot("folder:root"))
        assertEquals(snap, store.getForRestore("folder:root", "all|"))
    }

    @Test
    fun store_blankRouteKey_isIgnoredSafely() {
        val store = RouteScrollMemoryStore()
        store.save("", RouteScrollSnapshot(firstVisibleItemIndex = 3))
        store.save("   ", RouteScrollSnapshot(firstVisibleItemIndex = 3))

        assertEquals(0, store.size())
        assertNull(store.getSnapshot(""))
        assertNull(store.getForRestore("   "))
    }

    @Test
    fun store_lruEviction_evictsOldestUnaccessedEntryWhenExceedingMax() {
        val store = RouteScrollMemoryStore(maxEntries = 2)
        store.save("r1", RouteScrollSnapshot(firstVisibleItemIndex = 1))
        store.save("r2", RouteScrollSnapshot(firstVisibleItemIndex = 2))
        // Touch r1 so r2 becomes eldest
        assertNotNull(store.getSnapshot("r1"))
        store.save("r3", RouteScrollSnapshot(firstVisibleItemIndex = 3))

        assertEquals(2, store.size())
        assertNotNull(store.getSnapshot("r1"))
        assertNull(store.getSnapshot("r2"))
        assertNotNull(store.getSnapshot("r3"))
    }

    @Test
    fun store_markForward_clearsSnapshotAndForcesTopOnceOnRestore() {
        val store = RouteScrollMemoryStore()
        store.save("folder:10", RouteScrollSnapshot(anchorKey = "p_1", firstVisibleItemIndex = 5))

        store.markForward("folder:10")
        assertNull(store.getSnapshot("folder:10"))
        // First getForRestore returns null and consumes forceTop flag
        assertNull(store.getForRestore("folder:10"))

        // Saving after child mounts allows subsequent restores (e.g. rotation)
        val afterMount = RouteScrollSnapshot(anchorKey = "p_2", firstVisibleItemIndex = 2)
        store.save("folder:10", afterMount)
        assertEquals(afterMount, store.getForRestore("folder:10"))
    }

    @Test
    fun store_markForwardPrefix_clearsAllMatchingChildRoutes() {
        val store = RouteScrollMemoryStore()
        store.save("vocab:lang:English", RouteScrollSnapshot(firstVisibleItemIndex = 4))
        store.save("vocab:level:English:B1", RouteScrollSnapshot(firstVisibleItemIndex = 9))
        store.save("vocab:root", RouteScrollSnapshot(firstVisibleItemIndex = 3))

        store.markForwardPrefix("vocab:level:")

        assertNull(store.getSnapshot("vocab:level:English:B1"))
        assertNotNull(store.getSnapshot("vocab:lang:English"))
        assertNotNull(store.getSnapshot("vocab:root"))
    }

    @Test
    fun store_markBack_cancelsForceTopAndPreservesParentSnapshot() {
        val store = RouteScrollMemoryStore()
        val parentSnap = RouteScrollSnapshot(anchorKey = "folder_7", firstVisibleItemIndex = 6, firstVisibleItemScrollOffset = 18)
        store.save("folder:root", parentSnap)

        store.markForward("folder:root")
        // Re-save parent snapshot and verify markBack preserves restoration
        store.save("folder:root", parentSnap)
        store.markForward("folder:child_7")
        store.markBack("folder:root")

        assertEquals(parentSnap, store.getForRestore("folder:root"))
        assertNull(store.getForRestore("folder:child_7"))
    }

    @Test
    fun store_filterSignatureMismatch_invalidatesAndClearsSnapshot() {
        val store = RouteScrollMemoryStore()
        store.save(
            "tab:master:12",
            RouteScrollSnapshot(anchorKey = "master_q_4_5", firstVisibleItemIndex = 8, filterSignature = "all|")
        )

        val restored = store.getForRestore("tab:master:12", currentFilterSignature = "missing_key|")

        assertNull(restored)
        assertNull(store.getSnapshot("tab:master:12"))
    }

    @Test
    fun compositeRowKey_and_resolveRestoredItemIndex_handlesOneAndTwoColumnTransitions() {
        assertEquals("folder_abc_1", compositeRowKey(listOf("folder_abc_1")))
        assertEquals("row|folder_xyz|folder_abc_1", compositeRowKey(listOf("folder_xyz", "folder_abc_1")))

        // 1-col -> 2-col transition
        val twoColKeys = listOf(
            "header",
            "row|folder_1|folder_2",
            "row|folder_xyz|folder_abc_1",
            "row|paper_12_3|paper_12_4"
        )
        val snapFromOneCol = RouteScrollSnapshot(anchorKey = "folder_abc_1", firstVisibleItemIndex = 5)
        assertEquals(2, resolveRestoredItemIndex(snapFromOneCol, twoColKeys))

        // IDs with underscores match intact without false splitting
        val snapUnderscoreId = RouteScrollSnapshot(anchorKey = "paper_12_3", firstVisibleItemIndex = 1)
        assertEquals(3, resolveRestoredItemIndex(snapUnderscoreId, twoColKeys))

        // 2-col -> 1-col transition
        val oneColKeys = listOf(
            "header",
            "folder_1",
            "folder_2",
            "folder_xyz",
            "folder_abc_1"
        )
        val snapFromTwoCol = RouteScrollSnapshot(anchorKey = "row|folder_xyz|folder_abc_1", firstVisibleItemIndex = 2)
        assertEquals(3, resolveRestoredItemIndex(snapFromTwoCol, oneColKeys))

        // Exact match takes priority over composite token scan
        val snapExact = RouteScrollSnapshot(anchorKey = "row|folder_xyz|folder_abc_1", firstVisibleItemIndex = 0)
        assertEquals(2, resolveRestoredItemIndex(snapExact, twoColKeys))
    }

    @Test
    fun resolveRestoredItemIndex_missingAnchorOrEmptyList_clampsSafely() {
        assertEquals(0, resolveRestoredItemIndex(RouteScrollSnapshot(anchorKey = "missing", firstVisibleItemIndex = 4), emptyList()))

        val keys = listOf("a", "b", "c")
        assertEquals(2, resolveRestoredItemIndex(RouteScrollSnapshot(anchorKey = "deleted_item", firstVisibleItemIndex = 10), keys))
        assertEquals(0, resolveRestoredItemIndex(RouteScrollSnapshot(anchorKey = null, firstVisibleItemIndex = -5), keys))
    }

    @Test
    fun resolveRestoredScrollValue_preservesExactWhenCloseAndScalesProportionallyOnShift() {
        assertEquals(0, resolveRestoredScrollValue(RouteScrollSnapshot(rawScrollValue = 300, rawMaxValue = 1000), 0))

        // Small maxValue delta (<= 64px) uses exact coerced value
        val nearSnap = RouteScrollSnapshot(rawScrollValue = 420, rawMaxValue = 1000)
        assertEquals(420, resolveRestoredScrollValue(nearSnap, 1040))
        assertEquals(950, resolveRestoredScrollValue(RouteScrollSnapshot(rawScrollValue = 1200, rawMaxValue = 1000), 950))

        // Significant maxValue change scales proportionally
        val shiftedSnap = RouteScrollSnapshot(rawScrollValue = 500, rawMaxValue = 1000)
        assertEquals(1000, resolveRestoredScrollValue(shiftedSnap, 2000))
        assertEquals(250, resolveRestoredScrollValue(shiftedSnap, 500))
    }
}
