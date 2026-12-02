package com.tapelog.app.domain

import com.tapelog.app.data.local.MeasurementRecordEntity
import com.tapelog.app.data.local.StrengthRecordEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressAnalyticsTest {

    private val day = 86_400_000L
    private val now = 1_000L * day

    @Test
    fun bodyValueComputesCompositionMetrics() {
        val record = MeasurementRecordEntity(
            timestamp = now,
            weightKg = 80.0,
            heightCm = 180.0,
            bodyFatPctComputed = 20.0,
            chestCm = 100.0,
            waistCm = 82.0,
            armCm = 38.0,
            forearmCm = 30.0,
            thighCm = 60.0,
            calfCm = 39.0,
        )
        assertEquals(80.0, ProgressAnalytics.bodyValue(record, ProgressMetric.WEIGHT)!!, 0.0001)
        assertEquals(20.0, ProgressAnalytics.bodyValue(record, ProgressMetric.BODY_FAT)!!, 0.0001)
        assertEquals(100.0, ProgressAnalytics.bodyValue(record, ProgressMetric.CHEST)!!, 0.0001)
        assertEquals(82.0, ProgressAnalytics.bodyValue(record, ProgressMetric.WAIST)!!, 0.0001)
        assertEquals(38.0, ProgressAnalytics.bodyValue(record, ProgressMetric.ARM)!!, 0.0001)
        assertEquals(30.0, ProgressAnalytics.bodyValue(record, ProgressMetric.FOREARM)!!, 0.0001)
        assertEquals(60.0, ProgressAnalytics.bodyValue(record, ProgressMetric.THIGH)!!, 0.0001)
        assertEquals(39.0, ProgressAnalytics.bodyValue(record, ProgressMetric.CALF)!!, 0.0001)
        assertEquals(64.0, ProgressAnalytics.bodyValue(record, ProgressMetric.FFM)!!, 0.0001)
        val ffmi = ProgressAnalytics.bodyValue(record, ProgressMetric.FFMI)!!
        assertTrue(ffmi in 19.7..19.8)
    }

    @Test
    fun manualBodyFatOverridesComputedValue() {
        val record = MeasurementRecordEntity(
            timestamp = now,
            weightKg = 80.0,
            heightCm = 180.0,
            bodyFatPctManual = 15.0,
            bodyFatPctComputed = 20.0,
        )
        assertEquals(15.0, ProgressAnalytics.bodyValue(record, ProgressMetric.BODY_FAT)!!, 0.0001)
    }

    @Test
    fun bodyValueReturnsNullWhenCompositionIsIncomplete() {
        val record = MeasurementRecordEntity(timestamp = now, weightKg = 80.0)
        assertNull(ProgressAnalytics.bodyValue(record, ProgressMetric.FFMI))
        assertNull(ProgressAnalytics.bodyValue(record, ProgressMetric.FFM))
        assertEquals(null, ProgressAnalytics.bodyValue(record, ProgressMetric.SQUAT))
    }

    @Test
    fun strengthValueMapsLiftMetrics() {
        val record = StrengthRecordEntity(timestamp = now, squat1rmKg = 120.0, bench1rmKg = 90.0)
        assertEquals(120.0, ProgressAnalytics.strengthValue(record, ProgressMetric.SQUAT)!!, 0.0001)
        assertEquals(90.0, ProgressAnalytics.strengthValue(record, ProgressMetric.BENCH)!!, 0.0001)
        assertNull(ProgressAnalytics.strengthValue(record, ProgressMetric.DEADLIFT))
        assertNull(ProgressAnalytics.strengthValue(record, ProgressMetric.SBD_TOTAL))
        assertNull(ProgressAnalytics.strengthValue(record, ProgressMetric.WEIGHT))
        val complete = StrengthRecordEntity(timestamp = now, squat1rmKg = 120.0, bench1rmKg = 90.0, deadlift1rmKg = 150.0)
        assertEquals(360.0, ProgressAnalytics.strengthValue(complete, ProgressMetric.SBD_TOTAL)!!, 0.0001)
    }

    @Test
    fun filterByRangeKeepsPointsInsideCutoffAndSorts() {
        val points = listOf(
            SeriesPoint(now - 400L * day, 90.0),
            SeriesPoint(now - 20L * day, 80.0),
            SeriesPoint(now - 10L * day, 78.0),
        )
        assertEquals(listOf(80.0, 78.0), ProgressAnalytics.filterByRange(points, ProgressRange.D30, now).map { it.value })
        assertEquals(3, ProgressAnalytics.filterByRange(points, ProgressRange.ALL, now).size)
        val d90 = ProgressAnalytics.filterByRange(points, ProgressRange.D90, now)
        assertEquals(listOf(80.0, 78.0), d90.map { it.value })
    }

    @Test
    fun bodySeriesSkipsInvalidAndSorts() {
        val records = listOf(
            MeasurementRecordEntity(timestamp = now - day, weightKg = 78.0),
            MeasurementRecordEntity(timestamp = now - 5 * day, weightKg = 80.0),
            MeasurementRecordEntity(timestamp = now - 2 * day, weightKg = 79.0),
        )
        val series = ProgressAnalytics.bodySeries(records, ProgressMetric.WEIGHT, ProgressRange.ALL, now)
        assertEquals(listOf(80.0, 79.0, 78.0), series.map { it.value })
    }

    @Test
    fun summarizeComputesAbsoluteAndPercentageChange() {
        val summary = ProgressAnalytics.summarize(
            listOf(SeriesPoint(now - 10 * day, 80.0), SeriesPoint(now, 76.0))
        )
        assertEquals(80.0, summary.initial!!, 0.0001)
        assertEquals(76.0, summary.current!!, 0.0001)
        assertEquals(-4.0, summary.absChange!!, 0.0001)
        assertEquals(-5.0, summary.pctChange!!, 0.0001)
        assertEquals(2, summary.points)
        assertTrue(summary.hasData)
    }

    @Test
    fun summarizeWithoutBaseValueHasNoPercentage() {
        val summary = ProgressAnalytics.summarize(
            listOf(SeriesPoint(now - 10 * day, 0.0), SeriesPoint(now, 5.0))
        )
        assertEquals(0.0, summary.initial!!, 0.0001)
        assertEquals(5.0, summary.current!!, 0.0001)
        assertNull(summary.pctChange)
        assertFalse(ProgressAnalytics.summarize(emptyList()).hasData)
    }
}
