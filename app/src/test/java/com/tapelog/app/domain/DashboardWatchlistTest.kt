package com.tapelog.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardWatchlistTest {

    @Test
    fun defaultOrderMatchesSpecification() {
        assertEquals(
            listOf(
                ProgressMetric.WEIGHT,
                ProgressMetric.BODY_FAT,
                ProgressMetric.FFMI,
                ProgressMetric.FFM,
                ProgressMetric.BENCH,
                ProgressMetric.SQUAT,
                ProgressMetric.DEADLIFT,
            ),
            DashboardWatchlist.DEFAULT,
        )
    }

    @Test
    fun absentConfigurationUsesDefaultAndEmptySelectionStaysEmpty() {
        assertEquals(DashboardWatchlist.DEFAULT, DashboardWatchlist.parse(null))
        assertTrue(DashboardWatchlist.parse("").isEmpty())
    }

    @Test
    fun parseKeepsOrderRemovesUnknownAndDuplicates() {
        val parsed = DashboardWatchlist.parse("BENCH,WEIGHT,BENCH,UNKNOWN,FFMI")
        assertEquals(listOf(ProgressMetric.BENCH, ProgressMetric.WEIGHT, ProgressMetric.FFMI), parsed)
        assertEquals("BENCH,WEIGHT,FFMI", DashboardWatchlist.serialize(parsed))
    }
}
