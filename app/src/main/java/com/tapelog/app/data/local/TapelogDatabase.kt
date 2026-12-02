package com.tapelog.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        MeasurementRecordEntity::class,
        RecordPhotoEntity::class,
        ExerciseEntity::class,
        WorkoutSessionEntity::class,
        WorkoutExerciseEntity::class,
        WorkoutSetEntity::class,
        WorkoutRoutineEntity::class,
        WorkoutRoutineExerciseEntity::class,
        StrengthRecordEntity::class,
    ],
    version = 6,
    exportSchema = true,
)
abstract class TapelogDatabase : RoomDatabase() {
    abstract fun recordDao(): RecordDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun workoutRoutineDao(): WorkoutRoutineDao
    abstract fun strengthRecordDao(): StrengthRecordDao

    companion object {
        internal val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS workout_exercises (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        primaryMuscle TEXT,
                        notes TEXT NOT NULL,
                        isArchived INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_workout_exercises_name ON workout_exercises(name)")

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS workout_sessions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        startedAt INTEGER NOT NULL,
                        endedAt INTEGER,
                        status TEXT NOT NULL,
                        unit TEXT NOT NULL,
                        notes TEXT NOT NULL
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_workout_sessions_startedAt ON workout_sessions(startedAt)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_workout_sessions_status ON workout_sessions(status)")

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS session_exercises (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        sessionId INTEGER NOT NULL,
                        exerciseId INTEGER NOT NULL,
                        orderIndex INTEGER NOT NULL,
                        notes TEXT NOT NULL,
                        FOREIGN KEY(sessionId) REFERENCES workout_sessions(id) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(exerciseId) REFERENCES workout_exercises(id) ON UPDATE NO ACTION ON DELETE RESTRICT
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_session_exercises_sessionId ON session_exercises(sessionId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_session_exercises_exerciseId ON session_exercises(exerciseId)")

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS workout_sets (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        workoutExerciseId INTEGER NOT NULL,
                        setNumber INTEGER NOT NULL,
                        weightKg REAL,
                        repetitions INTEGER,
                        rpe REAL,
                        rir REAL,
                        isCompleted INTEGER NOT NULL,
                        completedAt INTEGER,
                        FOREIGN KEY(workoutExerciseId) REFERENCES session_exercises(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_workout_sets_workoutExerciseId ON workout_sets(workoutExerciseId)")
            }
        }

        internal val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE session_exercises ADD COLUMN supersetGroupId TEXT")
                db.execSQL("ALTER TABLE workout_sets ADD COLUMN setType TEXT NOT NULL DEFAULT 'EFFECTIVE'")
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS workout_routines (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        notes TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS workout_routine_exercises (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        routineId INTEGER NOT NULL,
                        exerciseId INTEGER NOT NULL,
                        orderIndex INTEGER NOT NULL,
                        targetSets INTEGER NOT NULL,
                        targetReps TEXT NOT NULL,
                        suggestedWeightKg REAL,
                        restSeconds INTEGER NOT NULL,
                        supersetGroupId TEXT,
                        notes TEXT NOT NULL,
                        FOREIGN KEY(routineId) REFERENCES workout_routines(id) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(exerciseId) REFERENCES workout_exercises(id) ON UPDATE NO ACTION ON DELETE RESTRICT
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_workout_routine_exercises_routineId ON workout_routine_exercises(routineId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_workout_routine_exercises_exerciseId ON workout_routine_exercises(exerciseId)")
            }
        }

        internal val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE workout_sessions ADD COLUMN pausedAt INTEGER")
                db.execSQL("ALTER TABLE workout_sessions ADD COLUMN totalPausedMillis INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE workout_sessions ADD COLUMN restEndAt INTEGER")
                db.execSQL("ALTER TABLE workout_sessions ADD COLUMN restRemainingMillis INTEGER")
                db.execSQL("ALTER TABLE session_exercises ADD COLUMN restSeconds INTEGER NOT NULL DEFAULT 90")
            }
        }

        internal val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS strength_records (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        timestamp INTEGER NOT NULL,
                        squat1rmKg REAL,
                        bench1rmKg REAL,
                        deadlift1rmKg REAL,
                        note TEXT NOT NULL
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_strength_records_timestamp ON strength_records(timestamp)")
                db.execSQL("""
                    INSERT INTO strength_records(timestamp, squat1rmKg, bench1rmKg, deadlift1rmKg, note)
                    SELECT timestamp, squat1rmKg, bench1rmKg, deadlift1rmKg, 'Migrado desde Body Records'
                    FROM records
                    WHERE squat1rmKg IS NOT NULL OR bench1rmKg IS NOT NULL OR deadlift1rmKg IS NOT NULL
                """.trimIndent())
            }
        }

        /** Añade el tipo de foto. Las fotos existentes quedan como UNKNOWN. */
        internal val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE photos ADD COLUMN photoType TEXT NOT NULL DEFAULT 'UNKNOWN'")
            }
        }

        @Volatile private var INSTANCE: TapelogDatabase? = null

        fun get(context: Context): TapelogDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TapelogDatabase::class.java,
                    "tapelog.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
