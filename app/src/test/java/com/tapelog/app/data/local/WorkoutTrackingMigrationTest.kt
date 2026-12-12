package com.tapelog.app.data.local

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Valida la migración 8 → 9:
 * - las series existentes pasan a modo repeticiones sin perder datos;
 * - se añade la duración y el modo de seguimiento por serie;
 * - los ejercicios de rutina recuerdan el modo y la duración objetivo.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WorkoutTrackingMigrationTest {

    @Test
    fun migrationAddsTrackingModeAndDurationDefaults() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteDatabase(DB_NAME)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(DB_NAME)
                .callback(object : SupportSQLiteOpenHelper.Callback(8) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        createV8Schema(db)
                        db.execSQL(
                            "INSERT INTO workout_sets(id, workoutExerciseId, setNumber, weightKg, repetitions, rir, isCompleted, setType) " +
                                "VALUES (1, 1, 1, 100.0, 8, 2.0, 1, 'EFFECTIVE')"
                        )
                        db.execSQL(
                            "INSERT INTO workout_routine_exercises(id, routineId, exerciseId, orderIndex, targetSets, targetReps, suggestedWeightKg, restSeconds, notes) " +
                                "VALUES (1, 1, 1, 0, 3, '8-12', 60.0, 90, '')"
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )

        try {
            val db = helper.writableDatabase
            db.beginTransaction()
            try {
                TapelogDatabase.MIGRATION_8_9.migrate(db)
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }

            val setColumns = columnDefaults(db, "workout_sets")
            assertEquals("'REPS'", setColumns["trackingType"])
            assertTrue(setColumns.containsKey("durationSeconds"))

            db.query(
                "SELECT trackingType, durationSeconds, weightKg, repetitions FROM workout_sets WHERE id = 1"
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("REPS", cursor.getString(0))
                assertTrue(cursor.isNull(1))
                assertEquals(100.0, cursor.getDouble(2), 0.0001)
                assertEquals(8, cursor.getInt(3))
            }

            val routineColumns = columnDefaults(db, "workout_routine_exercises")
            assertEquals("'REPS'", routineColumns["targetType"])
            assertTrue(routineColumns.containsKey("targetDurationSeconds"))

            db.query(
                "SELECT targetType, targetDurationSeconds, targetReps FROM workout_routine_exercises WHERE id = 1"
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("REPS", cursor.getString(0))
                assertTrue(cursor.isNull(1))
                assertEquals("8-12", cursor.getString(2))
            }
        } finally {
            helper.close()
            context.deleteDatabase(DB_NAME)
        }
    }

    private fun columnDefaults(db: SupportSQLiteDatabase, table: String): Map<String, String?> {
        val columns = mutableMapOf<String, String?>()
        db.query("PRAGMA table_info($table)").use { cursor ->
            while (cursor.moveToNext()) {
                columns[cursor.getString(1)] = cursor.getString(4)
            }
        }
        return columns
    }

    /** Tablas mínimas con el esquema 8 real para poder aplicar los ALTER TABLE. */
    private fun createV8Schema(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE workout_sets (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, workoutExerciseId INTEGER NOT NULL, " +
                "setNumber INTEGER NOT NULL, weightKg REAL, repetitions INTEGER, rir REAL, " +
                "isCompleted INTEGER NOT NULL, completedAt INTEGER, " +
                "setType TEXT NOT NULL DEFAULT 'EFFECTIVE')"
        )
        db.execSQL(
            "CREATE TABLE workout_routine_exercises (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, routineId INTEGER NOT NULL, exerciseId INTEGER NOT NULL, " +
                "orderIndex INTEGER NOT NULL, targetSets INTEGER NOT NULL, targetReps TEXT NOT NULL, " +
                "suggestedWeightKg REAL, restSeconds INTEGER NOT NULL, supersetGroupId TEXT, notes TEXT NOT NULL)"
        )
    }

    private companion object {
        const val DB_NAME = "migration_8_9_test.db"
    }
}
