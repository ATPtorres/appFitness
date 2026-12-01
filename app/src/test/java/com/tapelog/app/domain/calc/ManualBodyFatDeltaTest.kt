package com.tapelog.app.domain.calc

import com.tapelog.app.data.local.MeasurementRecordEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class ManualBodyFatDeltaTest {
    @Test
    fun manualValueTakesPrecedenceOverCalculatedValue() {
        val previous = MeasurementRecordEntity(timestamp = 1L, bodyFatPctManual = 16.0, bodyFatPctComputed = 13.0)
        val current = MeasurementRecordEntity(timestamp = 2L, bodyFatPctManual = 14.0, bodyFatPctComputed = 11.0)
        val row = Deltas.measures(previous, current).first { it.label.startsWith("Grasa") }
        assertEquals(16.0, row.previous!!, 0.0001)
        assertEquals(14.0, row.current!!, 0.0001)
    }
}
