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
 * Valida la migración 6 → 7 sobre una base v6 creada a mano.
 * - Los textos libres heredados se mapean al catálogo MuscleGroup.
 * - Los valores nulos o desconocidos caen en UPPER_BACK.
 * - Las tablas hijas (series, ejercicios de sesión y de rutina) no pierden filas.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExerciseMuscleMigrationTest {

    @Test
    fun migrationStandardizesMusclesAndPreservesChildren() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteDatabase(DB_NAME)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(DB_NAME)
                .callback(object : SupportSQLiteOpenHelper.Callback(6) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        createV6Schema(db)
                        db.execSQL("INSERT INTO workout_exercises(id, name, primaryMuscle, notes, isArchived, createdAt) VALUES (1, 'Press banca', 'Pecho', '', 0, 10)")
                        db.execSQL("INSERT INTO workout_exercises(id, name, primaryMuscle, notes, isArchived, createdAt) VALUES (2, 'Prensa', 'Piernas', '', 0, 20)")
                        db.execSQL("INSERT INTO workout_exercises(id, name, primaryMuscle, notes, isArchived, createdAt) VALUES (3, 'Remo', NULL, '', 0, 30)")
                        db.execSQL("INSERT INTO workout_exercises(id, name, primaryMuscle, notes, isArchived, createdAt) VALUES (4, 'Face pull', 'texto libre', '', 0, 40)")
                        db.execSQL("INSERT INTO workout_sessions(id, startedAt, endedAt, status, unit, notes) VALUES (1, 100, 200, 'COMPLETED', 'KG', '')")
                        db.execSQL("INSERT INTO session_exercises(id, sessionId, exerciseId, orderIndex, notes, supersetGroupId, restSeconds) VALUES (1, 1, 1, 0, '', NULL, 90)")
                        db.execSQL("INSERT INTO session_exercises(id, sessionId, exerciseId, orderIndex, notes, supersetGroupId, restSeconds) VALUES (2, 1, 2, 1, '', NULL, 120)")
                        db.execSQL("INSERT INTO workout_sets(id, workoutExerciseId, setNumber, weightKg, repetitions, rpe, rir, isCompleted, completedAt, setType) VALUES (1, 1, 1, 60.0, 10, 8.0, NULL, 1, 150, 'EFFECTIVE')")
                        db.execSQL("INSERT INTO workout_sets(id, workoutExerciseId, setNumber, weightKg, repetitions, rpe, rir, isCompleted, completedAt, setType) VALUES (2, 2, 1, 100.0, 8, NULL, 2.0, 1, 160, 'EFFECTIVE')")
                        db.execSQL("INSERT INTO workout_routines(id, name, notes, createdAt, updatedAt) VALUES (1, 'Torso', '', 10, 10)")
                        db.execSQL("INSERT INTO workout_routine_exercises(id, routineId, exerciseId, orderIndex, targetSets, targetReps, suggestedWeightKg, restSeconds, supersetGroupId, notes) VALUES (1, 1, 1, 0, 3, '8-12', 60.0, 90, NULL, '')")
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
                TapelogDatabase.MIGRATION_6_7.migrate(db)
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }

            val muscles = mutableMapOf<Long, String>()
            db.query("SELECT id, primaryMuscle FROM workout_exercises ORDER BY id").use { cursor ->
                while (cursor.moveToNext()) muscles[cursor.getLong(0)] = cursor.getString(1)
            }
            assertEquals("CHEST", muscles[1])
            assertEquals("QUADS", muscles[2])
            assertEquals("UPPER_BACK", muscles[3])
            assertEquals("UPPER_BACK", muscles[4])

            db.query("PRAGMA table_info(workout_exercises)").use { cursor ->
                var notNull = -1
                while (cursor.moveToNext()) {
                    if (cursor.getString(1) == "primaryMuscle") notNull = cursor.getInt(3)
                }
                assertEquals(1, notNull)
            }

            db.query("SELECT COUNT(*) FROM session_exercises").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(2, cursor.getInt(0))
            }
            db.query("SELECT COUNT(*) FROM workout_sets").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(2, cursor.getInt(0))
            }
            db.query("SELECT exerciseId, restSeconds FROM session_exercises WHERE id = 2").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(2L, cursor.getLong(0))
                assertEquals(120, cursor.getInt(1))
            }
            db.query("SELECT exerciseId FROM workout_routine_exercises WHERE id = 1").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(1L, cursor.getLong(0))
            }
            assertTrue(db.query("PRAGMA foreign_key_check").use { !it.moveToFirst() })
        } finally {
            helper.close()
            context.deleteDatabase(DB_NAME)
        }
    }

    private fun createV6Schema(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE workout_exercises (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, primaryMuscle TEXT, " +
                "notes TEXT NOT NULL, isArchived INTEGER NOT NULL, createdAt INTEGER NOT NULL)"
        )
        db.execSQL("CREATE INDEX index_workout_exercises_name ON workout_exercises(name)")
        db.execSQL(
            "CREATE TABLE workout_sessions (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, startedAt INTEGER NOT NULL, endedAt INTEGER, " +
                "status TEXT NOT NULL, unit TEXT NOT NULL, notes TEXT NOT NULL)"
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
        db.execSQL(
            "CREATE TABLE workout_routines (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, notes TEXT NOT NULL, " +
                "createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE workout_routine_exercises (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, routineId INTEGER NOT NULL, exerciseId INTEGER NOT NULL, " +
                "orderIndex INTEGER NOT NULL, targetSets INTEGER NOT NULL, targetReps TEXT NOT NULL, suggestedWeightKg REAL, " +
                "restSeconds INTEGER NOT NULL, supersetGroupId TEXT, notes TEXT NOT NULL, " +
                "FOREIGN KEY(routineId) REFERENCES workout_routines(id) ON UPDATE NO ACTION ON DELETE CASCADE, " +
                "FOREIGN KEY(exerciseId) REFERENCES workout_exercises(id) ON UPDATE NO ACTION ON DELETE RESTRICT)"
        )
        db.execSQL("CREATE INDEX index_workout_routine_exercises_routineId ON workout_routine_exercises(routineId)")
        db.execSQL("CREATE INDEX index_workout_routine_exercises_exerciseId ON workout_routine_exercises(exerciseId)")
    }

    private companion object {
        const val DB_NAME = "migration_6_7_test.db"
    }
}
