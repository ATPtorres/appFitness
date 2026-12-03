package com.tapelog.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutReorderingTest {

    @Test
    fun movePlacesItemAtTargetIndexPreservingOthers() {
        val ids = listOf(10L, 20L, 30L, 40L)

        assertEquals(listOf(20L, 30L, 10L, 40L), WorkoutReordering.move(ids, 0, 2))
        assertEquals(listOf(40L, 10L, 20L, 30L), WorkoutReordering.move(ids, 3, 0))
    }

    @Test
    fun moveIgnoresInvalidIndexesAndNoOps() {
        val ids = listOf(10L, 20L, 30L)

        assertEquals(ids, WorkoutReordering.move(ids, -1, 1))
        assertEquals(ids, WorkoutReordering.move(ids, 0, 9))
        assertEquals(ids, WorkoutReordering.move(ids, 1, 1))
    }

    @Test
    fun targetIndexOnlyChangesWhenCrossingANeighbourCentre() {
        val centers = listOf(1L to 100f, 2L to 300f, 3L to 500f)

        assertEquals(0, WorkoutReordering.targetIndex(centers, draggedId = 1L, draggedCenter = 160f))
        assertEquals(1, WorkoutReordering.targetIndex(centers, draggedId = 1L, draggedCenter = 320f))
        assertEquals(2, WorkoutReordering.targetIndex(centers, draggedId = 1L, draggedCenter = 520f))
        assertEquals(1, WorkoutReordering.targetIndex(centers, draggedId = 2L, draggedCenter = 480f))
        assertEquals(0, WorkoutReordering.targetIndex(centers, draggedId = 2L, draggedCenter = 90f))
        assertEquals(0, WorkoutReordering.targetIndex(listOf(1L to 100f), draggedId = 1L, draggedCenter = 100f))
    }

    @Test
    fun restAlertsRepeatThreeTimesEveryFifteenSeconds() {
        val endAt = 1_000_000L

        assertEquals(listOf(endAt, endAt + 15_000L, endAt + 30_000L), WorkoutRestAlerts.alertTimes(endAt))
        assertFalse(WorkoutRestAlerts.isDue(endAt, 0, endAt - 1))
        assertTrue(WorkoutRestAlerts.isDue(endAt, 0, endAt))
        assertTrue(WorkoutRestAlerts.isDue(endAt, 1, endAt + 15_000L))
        assertFalse(WorkoutRestAlerts.isDue(endAt, 1, endAt + 14_999L))
        assertFalse(WorkoutRestAlerts.isDue(endAt, 3, endAt + 45_000L))
    }
}
