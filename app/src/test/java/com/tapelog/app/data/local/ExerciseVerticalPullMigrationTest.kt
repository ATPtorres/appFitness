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
 * Valida la migración 12 → 13 sobre una base v12 creada a mano.
 * - El tirón vertical (jalones al pecho y pull-over) pasa de `UPPER_BACK` a `LATS`.
 * - El tirón horizontal (remos) y lo que ya estaba en otro grupo no cambian.
 * - Cada migración solo hace lo suyo: las dominadas las corrige la 11 → 12, no esta.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExerciseVerticalPullMigrationTest {

    @Test
    fun migrationMovesVerticalPullsFromUpperBackToLats() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteDatabase(DB_NAME)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(DB_NAME)
                .callback(object : SupportSQLiteOpenHelper.Callback(12) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        createV12Schema(db)
                        db.execSQL("INSERT INTO workout_exercises(id, name, primaryMuscle, notes, isArchived, createdAt, preferredUnit, secondaryMuscles, category) VALUES (1, 'Jalón al pecho agarre ancho', 'UPPER_BACK', '', 0, 10, 'KG', 'BICEPS,REAR_DELTS', 'GYM')")
                        db.execSQL("INSERT INTO workout_exercises(id, name, primaryMuscle, notes, isArchived, createdAt, preferredUnit, secondaryMuscles, category) VALUES (2, 'Jalón al pecho agarre neutro', 'UPPER_BACK', '', 0, 11, 'KG', 'BICEPS,REAR_DELTS', 'GYM')")
                        db.execSQL("INSERT INTO workout_exercises(id, name, primaryMuscle, notes, isArchived, createdAt, preferredUnit, secondaryMuscles, category) VALUES (3, 'Pull-over en polea alta', 'UPPER_BACK', '', 0, 12, 'KG', 'TRICEPS,CHEST', 'GYM')")
                        db.execSQL("INSERT INTO workout_exercises(id, name, primaryMuscle, notes, isArchived, createdAt, preferredUnit, secondaryMuscles, category) VALUES (4, 'Remo sentado en polea baja', 'UPPER_BACK', '', 0, 13, 'KG', 'BICEPS', 'GYM')")
                        db.execSQL("INSERT INTO workout_exercises(id, name, primaryMuscle, notes, isArchived, createdAt, preferredUnit, secondaryMuscles, category) VALUES (5, 'Dominadas pronas', 'UPPER_BACK', '', 0, 14, 'KG', 'BICEPS', 'BODYWEIGHT')")
                        db.execSQL("INSERT INTO workout_exercises(id, name, primaryMuscle, notes, isArchived, createdAt, preferredUnit, secondaryMuscles, category) VALUES (6, 'Jalón Al Pecho Agarre Ancho', 'UPPER_BACK', '', 0, 15, 'KG', '', 'GYM')")
                        db.execSQL("INSERT INTO workout_exercises(id, name, primaryMuscle, notes, isArchived, createdAt, preferredUnit, secondaryMuscles, category) VALUES (7, 'Press militar de pie con barra', 'FRONT_DELTS', '', 0, 16, 'KG', 'TRICEPS', 'GYM')")
                        db.execSQL("INSERT INTO workout_sessions(id, startedAt, endedAt, status, unit, notes) VALUES (1, 100, 200, 'COMPLETED', 'KG', '')")
                        db.execSQL("INSERT INTO session_exercises(id, sessionId, exerciseId, orderIndex, notes, supersetGroupId, restSeconds, unit) VALUES (1, 1, 1, 0, '', NULL, 90, 'KG')")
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
                TapelogDatabase.MIGRATION_12_13.migrate(db)
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }

            val primaries = mutableMapOf<Long, String>()
            db.query("SELECT id, primaryMuscle FROM workout_exercises ORDER BY id").use { cursor ->
                while (cursor.moveToNext()) primaries[cursor.getLong(0)] = cursor.getString(1)
            }
            assertEquals(7, primaries.size)
            assertEquals("LATS", primaries[1])
            assertEquals("LATS", primaries[2])
            assertEquals("LATS", primaries[3])
            // Tirón horizontal: sigue en espalda alta.
            assertEquals("UPPER_BACK", primaries[4])
            // Lo corrige la 11 → 12, no esta migración.
            assertEquals("UPPER_BACK", primaries[5])
            // Mayúsculas distintas: se reconoce igual.
            assertEquals("LATS", primaries[6])
            // Empuje vertical: sin cambios.
            assertEquals("FRONT_DELTS", primaries[7])

            // Los secundarios no cambian.
            db.query("SELECT secondaryMuscles, category FROM workout_exercises WHERE id = 1").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("BICEPS,REAR_DELTS", cursor.getString(0))
                assertEquals("GYM", cursor.getString(1))
            }

            // Las hijas y sus claves foráneas siguen intactas.
            db.query("SELECT COUNT(*) FROM session_exercises").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(1, cursor.getInt(0))
            }
            assertTrue(db.query("PRAGMA foreign_key_check").use { !it.moveToFirst() })
        } finally {
            helper.close()
            context.deleteDatabase(DB_NAME)
        }
    }

    private fun createV12Schema(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE workout_exercises (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, primaryMuscle TEXT NOT NULL, " +
                "notes TEXT NOT NULL, isArchived INTEGER NOT NULL, createdAt INTEGER NOT NULL, " +
                "preferredUnit TEXT NOT NULL DEFAULT 'KG', secondaryMuscles TEXT NOT NULL DEFAULT '', " +
                "category TEXT NOT NULL DEFAULT 'GYM')"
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
                "unit TEXT NOT NULL DEFAULT 'KG', " +
                "FOREIGN KEY(sessionId) REFERENCES workout_sessions(id) ON UPDATE NO ACTION ON DELETE CASCADE, " +
                "FOREIGN KEY(exerciseId) REFERENCES workout_exercises(id) ON UPDATE NO ACTION ON DELETE RESTRICT)"
        )
        db.execSQL("CREATE INDEX index_session_exercises_sessionId ON session_exercises(sessionId)")
        db.execSQL("CREATE INDEX index_session_exercises_exerciseId ON session_exercises(exerciseId)")
    }

    private companion object {
        const val DB_NAME = "migration_12_13_test.db"
    }
}
