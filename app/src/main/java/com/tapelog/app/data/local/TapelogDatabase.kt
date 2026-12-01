package com.tapelog.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [MeasurementRecordEntity::class, RecordPhotoEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class TapelogDatabase : RoomDatabase() {
    abstract fun recordDao(): RecordDao

    companion object {
        @Volatile private var INSTANCE: TapelogDatabase? = null

        fun get(context: Context): TapelogDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TapelogDatabase::class.java,
                    "tapelog.db"
                ).build().also { INSTANCE = it }
            }
    }
}
