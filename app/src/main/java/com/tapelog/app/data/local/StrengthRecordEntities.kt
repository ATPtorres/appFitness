package com.tapelog.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Registro independiente de fuerza. Los pesos se guardan siempre en kg. */
@Entity(tableName = "strength_records", indices = [Index("timestamp")])
data class StrengthRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val squat1rmKg: Double? = null,
    val bench1rmKg: Double? = null,
    val deadlift1rmKg: Double? = null,
    val note: String = "",
)

