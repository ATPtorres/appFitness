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
 * Valida la migración 11 → 12 sobre una base v11 creada a mano.
 * - Las dominadas (pronas, supinas/chin-ups y neutras) pasan de `UPPER_BACK` a `LATS`.
 * - Solo se tocan las filas con el nombre de fábrica que siguen en `UPPER_BACK`.
 * - El resto de ejercicios y los músculos secundarios quedan intactos.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExercisePullUpMuscleMigrationTest {

    @Test
    fun migrationMovesPullUpsFromUpperBackToLats() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteDatabase(DB_NAME)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(DB_NAME)
                .callback(object : SupportSQLiteOpenHelper.Callback(11) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        createV11Schema(db)
                        db.execSQL("INSERT INTO workout_exercises(id, name, primaryMuscle, notes, isArchived, createdAt, preferredUnit, secondaryMuscles, category) VALUES (1, 'Dominadas pronas', 'UPPER_BACK', '', 0, 10, 'KG', 'BICEPS,FOREARMS', 'BODYWEIGHT')")
                        db.execSQL("INSERT INTO workout_exercises(id, name, primaryMuscle, notes, isArchived, createdAt, preferredUnit, secondaryMuscles, category) VALUES (2, 'Dominadas supinas (chin-ups)', 'UPPER_BACK', '', 0, 11, 'KG', 'BICEPS', 'BODYWEIGHT')")
                        db.execSQL("INSERT INTO workout_exercises(id, name, primaryMuscle, notes, isArchived, createdAt, preferredUnit, secondaryMuscles, category) VALUES (3, 'Dominadas neutras', 'UPPER_BACK', '', 1, 12, 'KG', '', 'BODYWEIGHT')")
                        db.execSQL("INSERT INTO workout_exercises(id, name, primaryMuscle, notes, isArchived, createdAt, preferredUnit, secondaryMuscles, category) VALUES (4, 'Remo inclinado con barra', 'UPPER_BACK', '', 0, 13, 'KG', 'BICEPS', 'GYM')")
                        db.execSQL("INSERT INTO workout_exercises(id, name, primaryMuscle, notes, isArchived, createdAt, preferredUnit, secondaryMuscles, category) VALUES (5, 'Dominadas pronas (con lastre)', 'UPPER_BACK', '', 0, 14, 'KG', 'BICEPS', 'BODYWEIGHT')")
                        db.execSQL("INSERT INTO workout_exercises(id, name, primaryMuscle, notes, isArchived, createdAt, preferredUnit, secondaryMuscles, category) VALUES (6, 'Dominadas neutras', 'LATS', '', 0, 15, 'KG', 'BICEPS', 'BODYWEIGHT')")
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
                TapelogDatabase.MIGRATION_11_12.migrate(db)
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }

            val primaries = mutableMapOf<Long, String>()
            db.query("SELECT id, primaryMuscle FROM workout_exercises ORDER BY id").use { cursor ->
                while (cursor.moveToNext()) primaries[cursor.getLong(0)] = cursor.getString(1)
            }
            assertEquals(6, primaries.size)
            assertEquals("LATS", primaries[1])
            assertEquals("LATS", primaries[2])
            assertEquals("LATS", primaries[3])
            // Reclasificación manual o renombrado: no se toca.
            assertEquals("UPPER_BACK", primaries[4])
            assertEquals("UPPER_BACK", primaries[5])
            // Ya estaba bien: se respeta.
            assertEquals("LATS", primaries[6])

            // Los secundarios y el resto de columnas no cambian.
            db.query("SELECT secondaryMuscles, category, isArchived FROM workout_exercises WHERE id = 1").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("BICEPS,FOREARMS", cursor.getString(0))
                assertEquals("BODYWEIGHT", cursor.getString(1))
                assertEquals(0, cursor.getInt(2))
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

    private fun createV11Schema(db: SupportSQLiteDatabase) {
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
        const val DB_NAME = "migration_11_12_test.db"
    }
}
