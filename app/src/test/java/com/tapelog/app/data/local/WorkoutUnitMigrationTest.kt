package com.tapelog.app.data.local

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Valida la migración 7 → 8:
 * - desaparece la columna RPE de las series;
 * - se conservan RIR, pesos, repeticiones y estado;
 * - cada ejercicio de sesión hereda la unidad de su sesión;
 * - la preferencia del catálogo hereda la unidad de la sesión más reciente.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WorkoutUnitMigrationTest {

    @Test
    fun migrationRemovesRpeAndBackfillsUnits() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteDatabase(DB_NAME)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(DB_NAME)
                .callback(object : SupportSQLiteOpenHelper.Callback(7) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        createV7Schema(db)
                        db.execSQL("INSERT INTO workout_exercises(id, name, primaryMuscle, notes, isArchived, createdAt) VALUES (1, 'Press banca', 'CHEST', '', 0, 10)")
                        db.execSQL("INSERT INTO workout_exercises(id, name, primaryMuscle, notes, isArchived, createdAt) VALUES (2, 'Remo', 'UPPER_BACK', '', 0, 20)")
                        db.execSQL("INSERT INTO workout_sessions(id, startedAt, endedAt, status, unit, notes, totalPausedMillis) VALUES (1, 100, 200, 'COMPLETED', 'LB', '', 0)")
                        db.execSQL("INSERT INTO workout_sessions(id, startedAt, endedAt, status, unit, notes, totalPausedMillis) VALUES (2, 300, 400, 'COMPLETED', 'KG', '', 0)")
                        db.execSQL("INSERT INTO session_exercises(id, sessionId, exerciseId, orderIndex, notes, supersetGroupId, restSeconds) VALUES (1, 1, 1, 0, '', NULL, 90)")
                        db.execSQL("INSERT INTO session_exercises(id, sessionId, exerciseId, orderIndex, notes, supersetGroupId, restSeconds) VALUES (2, 2, 2, 0, '', NULL, 120)")
                        db.execSQL("INSERT INTO workout_sets(id, workoutExerciseId, setNumber, weightKg, repetitions, rpe, rir, isCompleted, completedAt, setType) VALUES (1, 1, 1, 100.0, 8, 9.0, 2.0, 1, 150, 'EFFECTIVE')")
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )

        try {
            val db = helper.writableDatabase
            db.execSQL("PRAGMA foreign_keys = ON")
            db.beginTransaction()
            try {
                TapelogDatabase.MIGRATION_7_8.migrate(db)
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }

            var hasRpe = false
            db.query("PRAGMA table_info(workout_sets)").use { cursor ->
                while (cursor.moveToNext()) {
                    if (cursor.getString(1) == "rpe") hasRpe = true
                }
            }
            assertFalse(hasRpe)

            db.query("SELECT weightKg, repetitions, rir, isCompleted FROM workout_sets WHERE id = 1").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(100.0, cursor.getDouble(0), 0.0001)
                assertEquals(8, cursor.getInt(1))
                assertEquals(2.0, cursor.getDouble(2), 0.0001)
                assertEquals(1, cursor.getInt(3))
            }

            db.query("SELECT id, unit FROM session_exercises ORDER BY id").use { cursor ->
                val units = mutableMapOf<Long, String>()
                while (cursor.moveToNext()) units[cursor.getLong(0)] = cursor.getString(1)
                assertEquals("LB", units[1])
                assertEquals("KG", units[2])
            }

            db.query("SELECT id, preferredUnit FROM workout_exercises ORDER BY id").use { cursor ->
                val units = mutableMapOf<Long, String>()
                while (cursor.moveToNext()) units[cursor.getLong(0)] = cursor.getString(1)
                assertEquals("LB", units[1])
                assertEquals("KG", units[2])
            }

            assertTrue(db.query("PRAGMA foreign_key_check").use { !it.moveToFirst() })
        } finally {
            helper.close()
            context.deleteDatabase(DB_NAME)
        }
    }

    private fun createV7Schema(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE workout_exercises (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, primaryMuscle TEXT NOT NULL, " +
                "notes TEXT NOT NULL, isArchived INTEGER NOT NULL, createdAt INTEGER NOT NULL)"
        )
        db.execSQL("CREATE INDEX index_workout_exercises_name ON workout_exercises(name)")
        db.execSQL(
            "CREATE TABLE workout_sessions (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, startedAt INTEGER NOT NULL, endedAt INTEGER, " +
                "status TEXT NOT NULL, unit TEXT NOT NULL, notes TEXT NOT NULL, pausedAt INTEGER, " +
                "totalPausedMillis INTEGER NOT NULL, restEndAt INTEGER, restRemainingMillis INTEGER)"
        )
        db.execSQL(
            "CREATE TABLE session_exercises (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, sessionId INTEGER NOT NULL, exerciseId INTEGER NOT NULL, " +
                "orderIndex INTEGER NOT NULL, notes TEXT NOT NULL, supersetGroupId TEXT, restSeconds INTEGER NOT NULL DEFAULT 90, " +
                "FOREIGN KEY(sessionId) REFERENCES workout_sessions(id) ON UPDATE NO ACTION ON DELETE CASCADE, " +
                "FOREIGN KEY(exerciseId) REFERENCES workout_exercises(id) ON UPDATE NO ACTION ON DELETE RESTRICT)"
        )
        db.execSQL("CREATE INDEX index_session_exercises_sessionId ON session_exercises(sessionId)")
        db.execSQL("CREATE INDEX index_session_exercises_exerciseId ON session_exercises(exerciseId)")
        db.execSQL(
            "CREATE TABLE workout_sets (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, workoutExerciseId INTEGER NOT NULL, setNumber INTEGER NOT NULL, " +
                "weightKg REAL, repetitions INTEGER, rpe REAL, rir REAL, isCompleted INTEGER NOT NULL, completedAt INTEGER, " +
                "setType TEXT NOT NULL DEFAULT 'EFFECTIVE', " +
                "FOREIGN KEY(workoutExerciseId) REFERENCES session_exercises(id) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        db.execSQL("CREATE INDEX index_workout_sets_workoutExerciseId ON workout_sets(workoutExerciseId)")
    }

    private companion object {
        const val DB_NAME = "migration_7_8_test.db"
    }
}
