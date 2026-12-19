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
 * Valida la migración 13 → 14 sobre una base v13 creada a mano:
 * - añade `workout_exercises.description TEXT NOT NULL DEFAULT ''`,
 * - las filas existentes quedan con descripción vacía y conservan el resto de sus datos,
 * - las tablas hijas y sus claves foráneas siguen intactas.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExerciseDescriptionMigrationTest {

    @Test
    fun migrationAddsEmptyDescriptionWithoutTouchingExistingData() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteDatabase(DB_NAME)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(DB_NAME)
                .callback(object : SupportSQLiteOpenHelper.Callback(13) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        createV13Schema(db)
                        db.execSQL("INSERT INTO workout_exercises(id, name, primaryMuscle, notes, isArchived, createdAt, preferredUnit, secondaryMuscles, category) VALUES (1, 'Press banca', 'CHEST', 'nota', 0, 10, 'KG', 'TRICEPS,FRONT_DELTS', 'GYM')")
                        db.execSQL("INSERT INTO workout_exercises(id, name, primaryMuscle, notes, isArchived, createdAt, preferredUnit, secondaryMuscles, category) VALUES (2, 'Dominadas pronas', 'LATS', '', 1, 20, 'LB', 'BICEPS,FOREARMS', 'BODYWEIGHT')")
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
                TapelogDatabase.MIGRATION_13_14.migrate(db)
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }

            var notNull = -1
            var defaultValue: String? = null
            db.query("PRAGMA table_info(workout_exercises)").use { cursor ->
                while (cursor.moveToNext()) {
                    if (cursor.getString(1) == "description") {
                        notNull = cursor.getInt(3)
                        defaultValue = if (cursor.isNull(4)) null else cursor.getString(4)
                    }
                }
            }
            assertEquals(1, notNull)
            assertEquals("''", defaultValue)

            val rows = mutableMapOf<Long, ExerciseRow>()
            db.query("SELECT id, name, primaryMuscle, notes, isArchived, preferredUnit, secondaryMuscles, category, description FROM workout_exercises ORDER BY id").use { cursor ->
                while (cursor.moveToNext()) {
                    rows[cursor.getLong(0)] = ExerciseRow(
                        name = cursor.getString(1),
                        primary = cursor.getString(2),
                        notes = cursor.getString(3),
                        archived = cursor.getInt(4) == 1,
                        unit = cursor.getString(5),
                        secondary = cursor.getString(6),
                        category = cursor.getString(7),
                        description = cursor.getString(8),
                    )
                }
            }
            assertEquals(2, rows.size)
            assertEquals(
                ExerciseRow("Press banca", "CHEST", "nota", false, "KG", "TRICEPS,FRONT_DELTS", "GYM", ""),
                rows[1],
            )
            assertEquals(
                ExerciseRow("Dominadas pronas", "LATS", "", true, "LB", "BICEPS,FOREARMS", "BODYWEIGHT", ""),
                rows[2],
            )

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

    private data class ExerciseRow(
        val name: String,
        val primary: String,
        val notes: String,
        val archived: Boolean,
        val unit: String,
        val secondary: String,
        val category: String,
        val description: String,
    )

    private fun createV13Schema(db: SupportSQLiteDatabase) {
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
        const val DB_NAME = "migration_13_14_test.db"
    }
}
