package com.tapelog.app.domain

import com.tapelog.app.data.local.StrengthRecordEntity
import com.tapelog.app.domain.model.Lift
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StrengthStatsTest {

    private fun record(
        id: Long,
        timestamp: Long,
        squat: Double? = null,
        bench: Double? = null,
        deadlift: Double? = null,
    ) = StrengthRecordEntity(
        id = id,
        timestamp = timestamp,
        squat1rmKg = squat,
        bench1rmKg = bench,
        deadlift1rmKg = deadlift,
    )

    @Test
    fun sbdTotalRequiresAllThreeLifts() {
        assertNull(StrengthStats.sbdTotalKg(record(1, 10, squat = 100.0, bench = 80.0)))
        assertEquals(320.0, StrengthStats.sbdTotalKg(record(1, 10, 120.0, 80.0, 120.0))!!, 0.0001)
    }

    @Test
    fun personalRecordsUseBestValueAndFirstDate() {
        val records = listOf(
            record(1, 100, squat = 100.0, bench = 80.0, deadlift = 140.0),
            record(2, 200, squat = 120.0, bench = 85.0, deadlift = 140.0),
            record(3, 300, squat = 120.0, bench = 82.5, deadlift = 150.0),
        )
        val prs = StrengthStats.personalRecords(records)

        assertEquals(120.0, prs.squat.valueKg!!, 0.0001)
        assertEquals(200L, prs.squat.achievedAt)
        assertEquals(85.0, prs.bench.valueKg!!, 0.0001)
        assertEquals(200L, prs.bench.achievedAt)
        assertEquals(150.0, prs.deadlift.valueKg!!, 0.0001)
        assertEquals(300L, prs.deadlift.achievedAt)
        assertEquals(352.5, prs.total.valueKg!!, 0.0001)
        assertEquals(300L, prs.total.achievedAt)
    }

    @Test
    fun newPrLiftsDetectsImprovementsOverPreviousRecords() {
        val records = listOf(
            record(1, 100, squat = 100.0, bench = 80.0, deadlift = 140.0),
            record(2, 200, squat = 100.0, bench = 90.0, deadlift = 130.0),
        )
        assertEquals(setOf(Lift.BENCH), StrengthStats.newPrLifts(records, records[1]))
        assertTrue(StrengthStats.newPrLifts(records, records[0]) == setOf(Lift.SQUAT, Lift.BENCH, Lift.DEADLIFT))
    }

    @Test
    fun prRecordIdsOnlyIncludesRecordsThatSetAPr() {
        val records = listOf(
            record(1, 100, squat = 100.0, bench = 80.0),
            record(2, 200, squat = 100.0, bench = 80.0),
            record(3, 300, squat = 110.0, bench = 80.0),
        )
        assertEquals(setOf(1L, 3L), StrengthStats.prRecordIds(records))
    }

    @Test
    fun seriesSkipEmptyLiftsAndSortByDate() {
        val records = listOf(
            record(2, 200, bench = 85.0),
            record(1, 100, bench = 80.0),
            record(3, 300),
        )
        val series = StrengthStats.series(records, Lift.BENCH)
        assertEquals(listOf(100L, 200L), series.map { it.timestamp })
        assertEquals(listOf(80.0, 85.0), series.map { it.value })

        val total = StrengthStats.totalSeries(
            listOf(
                record(1, 100, 100.0, 80.0, 140.0),
                record(2, 200, 100.0, 80.0),
                record(3, 300, 100.0, 85.0, 150.0),
            )
        )
        assertEquals(listOf(100L, 300L), total.map { it.timestamp })
        assertEquals(listOf(320.0, 335.0), total.map { it.value })
    }
}
