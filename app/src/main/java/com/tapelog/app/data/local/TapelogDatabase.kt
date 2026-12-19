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
        RoutineFolderEntity::class,
        StrengthRecordEntity::class,
    ],
    version = 14,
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

        /**
         * Estandariza el músculo principal con los identificadores de MuscleGroup.
         * La columna pasa a NOT NULL; los valores libres heredados se mapean al catálogo
         * y cualquier valor desconocido cae en UPPER_BACK para no perder ejercicios.
         */
        internal val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE workout_exercises_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        primaryMuscle TEXT NOT NULL,
                        notes TEXT NOT NULL,
                        isArchived INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    INSERT INTO workout_exercises_new(id, name, primaryMuscle, notes, isArchived, createdAt)
                    SELECT id, name,
                        CASE
                            WHEN primaryMuscle IS NULL OR TRIM(primaryMuscle) = '' THEN 'UPPER_BACK'
                            WHEN LOWER(TRIM(primaryMuscle)) IN ('chest', 'pecho', 'pectoral', 'pectorales') THEN 'CHEST'
                            WHEN LOWER(TRIM(primaryMuscle)) IN ('lats', 'dorsal', 'dorsales', 'lat') THEN 'LATS'
                            WHEN LOWER(TRIM(primaryMuscle)) IN ('upper_back', 'espalda alta', 'espalda', 'back') THEN 'UPPER_BACK'
                            WHEN LOWER(TRIM(primaryMuscle)) IN ('traps', 'trapecio', 'trapecios') THEN 'TRAPS'
                            WHEN LOWER(TRIM(primaryMuscle)) IN ('lateral_delts', 'hombro lateral', 'deltoide lateral') THEN 'LATERAL_DELTS'
                            WHEN LOWER(TRIM(primaryMuscle)) IN ('rear_delts', 'hombro posterior', 'deltoide posterior') THEN 'REAR_DELTS'
                            WHEN LOWER(TRIM(primaryMuscle)) IN ('front_delts', 'hombro anterior', 'hombro', 'hombros', 'deltoides', 'deltoide anterior') THEN 'FRONT_DELTS'
                            WHEN LOWER(TRIM(primaryMuscle)) IN ('triceps', 'tríceps', 'triceps braquial') THEN 'TRICEPS'
                            WHEN LOWER(TRIM(primaryMuscle)) IN ('biceps', 'bíceps', 'biceps braquial') THEN 'BICEPS'
                            WHEN LOWER(TRIM(primaryMuscle)) IN ('neck', 'cuello') THEN 'NECK'
                            WHEN LOWER(TRIM(primaryMuscle)) IN ('lower_back', 'espalda baja', 'lumbares') THEN 'LOWER_BACK'
                            WHEN LOWER(TRIM(primaryMuscle)) IN ('quads', 'cuadriceps', 'cuádriceps', 'piernas', 'pierna') THEN 'QUADS'
                            WHEN LOWER(TRIM(primaryMuscle)) IN ('hamstrings', 'isquiotibiales', 'femoral', 'femorales') THEN 'HAMSTRINGS'
                            WHEN LOWER(TRIM(primaryMuscle)) IN ('glutes', 'glúteos', 'gluteos', 'gluteo') THEN 'GLUTES'
                            WHEN LOWER(TRIM(primaryMuscle)) IN ('calves', 'gemelos', 'gemelo') THEN 'CALVES'
                            WHEN LOWER(TRIM(primaryMuscle)) IN ('soleus', 'sóleo', 'soleo') THEN 'SOLEUS'
                            WHEN LOWER(TRIM(primaryMuscle)) IN ('adductors', 'aductores') THEN 'ADDUCTORS'
                            WHEN LOWER(TRIM(primaryMuscle)) IN ('abductors', 'abductores') THEN 'ABDUCTORS'
                            WHEN LOWER(TRIM(primaryMuscle)) IN ('forearms', 'antebrazo', 'antebrazos') THEN 'FOREARMS'
                            ELSE 'UPPER_BACK'
                        END,
                        notes, isArchived, createdAt
                    FROM workout_exercises
                """.trimIndent())
                // Conserva las tablas hijas sin claves foráneas mientras se reconstruye la padre.
                db.execSQL("CREATE TABLE session_exercises_tmp AS SELECT * FROM session_exercises")
                db.execSQL("CREATE TABLE workout_sets_tmp AS SELECT * FROM workout_sets")
                db.execSQL("CREATE TABLE workout_routine_exercises_tmp AS SELECT * FROM workout_routine_exercises")
                db.execSQL("DROP TABLE workout_sets")
                db.execSQL("DROP TABLE session_exercises")
                db.execSQL("DROP TABLE workout_routine_exercises")
                db.execSQL("DROP TABLE workout_exercises")
                db.execSQL("ALTER TABLE workout_exercises_new RENAME TO workout_exercises")
                db.execSQL("CREATE INDEX index_workout_exercises_name ON workout_exercises(name)")

                db.execSQL("""
                    CREATE TABLE session_exercises (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        sessionId INTEGER NOT NULL,
                        exerciseId INTEGER NOT NULL,
                        orderIndex INTEGER NOT NULL,
                        notes TEXT NOT NULL,
                        supersetGroupId TEXT,
                        restSeconds INTEGER NOT NULL DEFAULT 90,
                        FOREIGN KEY(sessionId) REFERENCES workout_sessions(id) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(exerciseId) REFERENCES workout_exercises(id) ON UPDATE NO ACTION ON DELETE RESTRICT
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX index_session_exercises_sessionId ON session_exercises(sessionId)")
                db.execSQL("CREATE INDEX index_session_exercises_exerciseId ON session_exercises(exerciseId)")
                db.execSQL("""
                    CREATE TABLE workout_sets (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        workoutExerciseId INTEGER NOT NULL,
                        setNumber INTEGER NOT NULL,
                        weightKg REAL,
                        repetitions INTEGER,
                        rpe REAL,
                        rir REAL,
                        isCompleted INTEGER NOT NULL,
                        completedAt INTEGER,
                        setType TEXT NOT NULL DEFAULT 'EFFECTIVE',
                        FOREIGN KEY(workoutExerciseId) REFERENCES session_exercises(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX index_workout_sets_workoutExerciseId ON workout_sets(workoutExerciseId)")
                db.execSQL("""
                    CREATE TABLE workout_routine_exercises (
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
                db.execSQL("CREATE INDEX index_workout_routine_exercises_routineId ON workout_routine_exercises(routineId)")
                db.execSQL("CREATE INDEX index_workout_routine_exercises_exerciseId ON workout_routine_exercises(exerciseId)")

                db.execSQL("""
                    INSERT INTO session_exercises(id, sessionId, exerciseId, orderIndex, notes, supersetGroupId, restSeconds)
                    SELECT id, sessionId, exerciseId, orderIndex, notes, supersetGroupId, restSeconds FROM session_exercises_tmp
                """.trimIndent())
                db.execSQL("""
                    INSERT INTO workout_sets(id, workoutExerciseId, setNumber, weightKg, repetitions, rpe, rir, isCompleted, completedAt, setType)
                    SELECT id, workoutExerciseId, setNumber, weightKg, repetitions, rpe, rir, isCompleted, completedAt, setType FROM workout_sets_tmp
                """.trimIndent())
                db.execSQL("""
                    INSERT INTO workout_routine_exercises(id, routineId, exerciseId, orderIndex, targetSets, targetReps, suggestedWeightKg, restSeconds, supersetGroupId, notes)
                    SELECT id, routineId, exerciseId, orderIndex, targetSets, targetReps, suggestedWeightKg, restSeconds, supersetGroupId, notes FROM workout_routine_exercises_tmp
                """.trimIndent())
                db.execSQL("DROP TABLE session_exercises_tmp")
                db.execSQL("DROP TABLE workout_sets_tmp")
                db.execSQL("DROP TABLE workout_routine_exercises_tmp")
            }
        }

        /**
         * Unidad por ejercicio y eliminación de RPE.
         * - `workout_exercises.preferredUnit` conserva la preferencia entre sesiones; de fábrica
         *   hereda la unidad de la última sesión que usó el ejercicio.
         * - `session_exercises.unit` mantiene la unidad visible de cada ejercicio en la sesión.
         * - `workout_sets` se reconstruye sin `rpe`: todo el sistema queda basado en RIR.
         */
        internal val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE workout_exercises ADD COLUMN preferredUnit TEXT NOT NULL DEFAULT 'KG'")
                db.execSQL("""
                    UPDATE workout_exercises SET preferredUnit = COALESCE((
                        SELECT s.unit FROM session_exercises AS se
                        INNER JOIN workout_sessions AS s ON s.id = se.sessionId
                        WHERE se.exerciseId = workout_exercises.id
                        ORDER BY COALESCE(s.endedAt, s.startedAt) DESC
                        LIMIT 1
                    ), 'KG')
                """.trimIndent())
                db.execSQL("ALTER TABLE session_exercises ADD COLUMN unit TEXT NOT NULL DEFAULT 'KG'")
                db.execSQL("""
                    UPDATE session_exercises SET unit = COALESCE((
                        SELECT unit FROM workout_sessions WHERE id = sessionId
                    ), 'KG')
                """.trimIndent())

                db.execSQL("""
                    CREATE TABLE workout_sets_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        workoutExerciseId INTEGER NOT NULL,
                        setNumber INTEGER NOT NULL,
                        weightKg REAL,
                        repetitions INTEGER,
                        rir REAL,
                        isCompleted INTEGER NOT NULL,
                        completedAt INTEGER,
                        setType TEXT NOT NULL DEFAULT 'EFFECTIVE',
                        FOREIGN KEY(workoutExerciseId) REFERENCES session_exercises(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("""
                    INSERT INTO workout_sets_new(id, workoutExerciseId, setNumber, weightKg, repetitions, rir, isCompleted, completedAt, setType)
                    SELECT id, workoutExerciseId, setNumber, weightKg, repetitions, rir, isCompleted, completedAt, setType FROM workout_sets
                """.trimIndent())
                db.execSQL("DROP TABLE workout_sets")
                db.execSQL("ALTER TABLE workout_sets_new RENAME TO workout_sets")
                db.execSQL("CREATE INDEX index_workout_sets_workoutExerciseId ON workout_sets(workoutExerciseId)")
            }
        }

        /**
         * Series por repeticiones o por tiempo.
         * - `trackingType` decide qué dato manda en cada serie.
         * - `durationSeconds` guarda el tiempo de ejecución de isométricos.
         * - Las rutinas recuerdan el modo y el objetivo para crear series coherentes.
         */
        internal val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE workout_sets ADD COLUMN trackingType TEXT NOT NULL DEFAULT 'REPS'")
                db.execSQL("ALTER TABLE workout_sets ADD COLUMN durationSeconds INTEGER")
                db.execSQL("ALTER TABLE workout_routine_exercises ADD COLUMN targetType TEXT NOT NULL DEFAULT 'REPS'")
                db.execSQL("ALTER TABLE workout_routine_exercises ADD COLUMN targetDurationSeconds INTEGER")
            }
        }

        /**
         * Fase 2: series al fallo y dropsets, músculos secundarios y carpetas de rutinas.
         * - `secondaryMuscles` guarda identificadores separados por comas.
         * - `isFailure` marca series llevadas al fallo; `dropsCsv` guarda las bajadas del dropset.
         * - `routine_folders` organiza las rutinas y `folderId` las asigna a una carpeta.
         */
        internal val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE workout_exercises ADD COLUMN secondaryMuscles TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE workout_sets ADD COLUMN isFailure INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE workout_sets ADD COLUMN dropsCsv TEXT NOT NULL DEFAULT ''")
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS routine_folders (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("ALTER TABLE workout_routines ADD COLUMN folderId INTEGER")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_workout_routines_folderId ON workout_routines(folderId)")
            }
        }

        /**
         * Categoría por ejercicio (Gimnasio / Calistenia) para clasificar el catálogo.
         * Los ejercicios existentes quedan como `GYM`, que es el caso habitual de datos previos.
         */
        internal val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE workout_exercises ADD COLUMN category TEXT NOT NULL DEFAULT 'GYM'")
            }
        }

        /**
         * Las dominadas son un ejercicio de tirón vertical: el músculo principal pasa de
         * `UPPER_BACK` (espalda alta) a `LATS` (dorsal), igual que en el catálogo de fábrica.
         * Solo se tocan las filas con el nombre de fábrica y que siguen en `UPPER_BACK`;
         * si el usuario renombró o reclasificó el ejercicio, se respeta su dato.
         */
        internal val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    UPDATE workout_exercises
                    SET primaryMuscle = 'LATS'
                    WHERE primaryMuscle = 'UPPER_BACK'
                      AND LOWER(TRIM(name)) IN (
                          'dominadas pronas',
                          'dominadas supinas (chin-ups)',
                          'dominadas neutras'
                      )
                    """.trimIndent()
                )
            }
        }

        /**
         * El tirón vertical va a dorsal: los jalones al pecho (agarre ancho y neutro) y el
         * pull-over en polea alta pasan de `UPPER_BACK` a `LATS`, como en el catálogo de fábrica.
         * El tirón horizontal (remos) sigue en `UPPER_BACK`. Solo se tocan las filas con el
         * nombre de fábrica que siguen en `UPPER_BACK`; lo que el usuario haya reclasificado
         * o renombrado se respeta.
         */
        internal val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    UPDATE workout_exercises
                    SET primaryMuscle = 'LATS'
                    WHERE primaryMuscle = 'UPPER_BACK'
                      AND LOWER(TRIM(name)) IN (
                          'jalón al pecho agarre ancho',
                          'jalón al pecho agarre neutro',
                          'pull-over en polea alta'
                      )
                    """.trimIndent()
                )
            }
        }

        internal val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE workout_exercises ADD COLUMN description TEXT NOT NULL DEFAULT ''")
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
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
