package com.tapelog.app.data

import android.content.Context
import android.net.Uri
import com.tapelog.app.data.local.MeasurementRecordEntity
import com.tapelog.app.data.local.RecordDao
import com.tapelog.app.data.local.RecordPhotoEntity
import com.tapelog.app.data.local.ExerciseEntity
import com.tapelog.app.data.local.WorkoutSessionEntity
import com.tapelog.app.data.local.WorkoutExerciseEntity
import com.tapelog.app.data.local.WorkoutSetEntity
import com.tapelog.app.data.local.WorkoutRoutineEntity
import com.tapelog.app.data.local.WorkoutRoutineExerciseEntity
import com.tapelog.app.data.local.RoutineFolderEntity
import com.tapelog.app.data.local.StrengthRecordDao
import com.tapelog.app.data.local.StrengthRecordEntity
import com.tapelog.app.domain.StrengthStats
import com.tapelog.app.domain.calc.BodyComposition
import com.tapelog.app.domain.model.ExerciseCategory
import com.tapelog.app.domain.model.MuscleGroup
import com.tapelog.app.domain.model.PhotoType
import com.tapelog.app.domain.model.SetDrops
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.io.byteInputStream
import kotlin.io.copyTo
import kotlin.io.inputStream
import kotlin.io.use
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@Serializable
data class RecordDto(
    val id: Long,
    val timestamp: Long,
    val weightKg: Double? = null,
    val heightCm: Double? = null,
    val neckCm: Double? = null,
    val waistCm: Double? = null,
    val hipsCm: Double? = null,
    val chestCm: Double? = null,
    val underbustCm: Double? = null,
    val armCm: Double? = null,
    val forearmCm: Double? = null,
    val thighCm: Double? = null,
    val calfCm: Double? = null,
    val note: String = "",
    val bodyFatPctManual: Double? = null,
    val bodyFatPctComputed: Double? = null,
    val squat1rmKg: Double? = null,
    val bench1rmKg: Double? = null,
    val deadlift1rmKg: Double? = null,
)

@Serializable
data class PhotoDto(
    val recordId: Long,
    val fileName: String,
    val createdAt: Long,
    val photoType: String = PhotoType.UNKNOWN.name,
)

@Serializable
data class StrengthRecordDto(val id: Long, val timestamp: Long, val squat1rmKg: Double? = null, val bench1rmKg: Double? = null, val deadlift1rmKg: Double? = null, val note: String = "")

@Serializable
data class ExerciseDto(val id: Long, val name: String, val primaryMuscle: String? = null, val notes: String = "", val isArchived: Boolean = false, val createdAt: Long, val preferredUnit: String = "KG", val secondaryMuscles: String = "", val category: String = "GYM", val description: String = "")

@Serializable
data class WorkoutSessionDto(val id: Long, val startedAt: Long, val endedAt: Long? = null, val status: String, val unit: String, val notes: String = "", val pausedAt: Long? = null, val totalPausedMillis: Long = 0, val restEndAt: Long? = null, val restRemainingMillis: Long? = null)

@Serializable
data class WorkoutExerciseDto(val id: Long, val sessionId: Long, val exerciseId: Long, val orderIndex: Int, val notes: String = "", val supersetGroupId: String? = null, val restSeconds: Int = 90, val unit: String = "KG")

/** El RIR es el único indicador de esfuerzo desde la versión 6 del respaldo. */
@Serializable
data class WorkoutSetDto(val id: Long, val workoutExerciseId: Long, val setNumber: Int, val weightKg: Double? = null, val repetitions: Int? = null, val rir: Double? = null, val isCompleted: Boolean = false, val completedAt: Long? = null, val setType: String = "EFFECTIVE", val durationSeconds: Int? = null, val trackingType: String = "REPS", val isFailure: Boolean = false, val dropsCsv: String = "")

@Serializable
data class RoutineFolderDto(val id: Long, val name: String, val createdAt: Long = 0L, val updatedAt: Long = 0L)

@Serializable
data class WorkoutRoutineDto(val id: Long, val name: String, val notes: String = "", val createdAt: Long, val updatedAt: Long, val folderId: Long? = null)

@Serializable
data class WorkoutRoutineExerciseDto(val id: Long, val routineId: Long, val exerciseId: Long, val orderIndex: Int, val targetSets: Int, val targetReps: String, val suggestedWeightKg: Double? = null, val restSeconds: Int, val supersetGroupId: String? = null, val notes: String = "", val targetType: String = "REPS", val targetDurationSeconds: Int? = null)

@Serializable
data class BackupDto(
    /** Versión 9: categoría por ejercicio (Gimnasio / Calistenia). Se aceptan desde la versión 1. */
    val version: Int = 9,
    val exportedAt: Long,
    val records: List<RecordDto>,
    val photos: List<PhotoDto>,
    val exercises: List<ExerciseDto> = emptyList(),
    val workoutSessions: List<WorkoutSessionDto> = emptyList(),
    val sessionExercises: List<WorkoutExerciseDto> = emptyList(),
    val workoutSets: List<WorkoutSetDto> = emptyList(),
    val routineFolders: List<RoutineFolderDto> = emptyList(),
    val workoutRoutines: List<WorkoutRoutineDto> = emptyList(),
    val routineExercises: List<WorkoutRoutineExerciseDto> = emptyList(),
    val strengthRecords: List<StrengthRecordDto> = emptyList(),
)

/**
 * Respaldo completo offline: ZIP con backup.json + imágenes de la carpeta photos/.
 * La importación restaura todos los registros y fotos (reemplaza el contenido actual).
 * Los respaldos anteriores a la versión 5 (sin tipo de foto) siguen siendo válidos;
 * las fotos se restauran como "Sin clasificar".
 */
class BackupManager(
    private val dao: RecordDao,
    private val photoManager: PhotoManager,
    private val workoutRepository: WorkoutRepository,
    private val workoutRoutineRepository: WorkoutRoutineRepository,
    private val strengthDao: StrengthRecordDao,
    private val context: Context,
) {
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }

    suspend fun exportZip(uri: Uri) = withContext(Dispatchers.IO) {
        val records = dao.allRecordsAsc()
        val photos = records.flatMap { dao.photosFor(it.id) }
        require(photos.size <= 2000) { "Hay demasiadas fotografías para un único respaldo." }
        val photoFiles = photos.map { photo ->
            val file = photoManager.resolve(photo.relativePath)
            require(file.isFile) { "No se encontró una fotografía registrada. El respaldo no se generó." }
            require(file.length() <= 10L * 1024 * 1024) { "Una fotografía supera el tamaño máximo permitido." }
            photo to file
        }
        require(photoFiles.sumOf { it.second.length() } <= 60L * 1024 * 1024) {
            "Las fotografías superan el tamaño máximo del respaldo."
        }
        val backup = BackupDto(
            exportedAt = System.currentTimeMillis(),
            records = records.map { it.toDto() },
            photos = photoFiles.map { (photo, _) ->
                PhotoDto(photo.recordId, photo.relativePath.substringAfterLast('/'), photo.createdAt, photo.photoType)
            },
            exercises = workoutRepository.allExercisesForBackup().map {
                ExerciseDto(it.id, it.name, it.muscleGroup.name, it.notes, it.isArchived, it.createdAt, it.preferredUnit, it.secondaryMuscles, it.exerciseCategory.name, it.description)
            },
            workoutSessions = workoutRepository.allSessionsForBackup().map {
                WorkoutSessionDto(it.id, it.startedAt, it.endedAt, it.status, it.unit, it.notes, it.pausedAt, it.totalPausedMillis, it.restEndAt, it.restRemainingMillis)
            },
            sessionExercises = workoutRepository.allSessionExercisesForBackup().map {
                WorkoutExerciseDto(it.id, it.sessionId, it.exerciseId, it.orderIndex, it.notes, it.supersetGroupId, it.restSeconds, it.unit)
            },
            workoutSets = workoutRepository.allSetsForBackup().map {
                WorkoutSetDto(it.id, it.workoutExerciseId, it.setNumber, it.weightKg, it.repetitions, it.rir, it.isCompleted, it.completedAt, it.setType, it.durationSeconds, it.trackingType, it.isFailure, it.dropsCsv)
            },
            routineFolders = workoutRoutineRepository.allFoldersForBackup().map {
                RoutineFolderDto(it.id, it.name, it.createdAt, it.updatedAt)
            },
            workoutRoutines = workoutRoutineRepository.allRoutinesForBackup().map {
                WorkoutRoutineDto(it.id, it.name, it.notes, it.createdAt, it.updatedAt, it.folderId)
            },
            routineExercises = workoutRoutineRepository.allRoutineExercisesForBackup().map {
                WorkoutRoutineExerciseDto(it.id, it.routineId, it.exerciseId, it.orderIndex, it.targetSets,
                    it.targetReps, it.suggestedWeightKg, it.restSeconds, it.supersetGroupId, it.notes,
                    it.targetType, it.targetDurationSeconds)
            },
            strengthRecords = strengthDao.allRecords().map { StrengthRecordDto(it.id, it.timestamp, it.squat1rmKg, it.bench1rmKg, it.deadlift1rmKg, it.note) },
        )
        val output = context.contentResolver.openOutputStream(uri)
            ?: error("No se pudo abrir el destino del respaldo.")
        output.use { raw ->
            ZipOutputStream(BufferedOutputStream(raw)).use { zip ->
                zip.putNextEntry(ZipEntry("backup.json"))
                val manifest = json.encodeToString(BackupDto.serializer(), backup).toByteArray(Charsets.UTF_8)
                require(manifest.size <= 8 * 1024 * 1024) { "Los datos superan el tamaño permitido para el respaldo." }
                zip.write(manifest)
                zip.closeEntry()
                photoFiles.forEach { (photo, file) ->
                    zip.putNextEntry(ZipEntry("photos/${photo.recordId}/${photo.relativePath.substringAfterLast('/')}"))
                    file.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
            }
        }
    }

    suspend fun importZip(uri: Uri) = withContext(Dispatchers.IO) {
        val manifest = java.io.ByteArrayOutputStream()
        val images = linkedMapOf<String, ByteArray>()
        val names = mutableSetOf<String>()
        var totalBytes = 0L
        var count = 0
        val input = context.contentResolver.openInputStream(uri)
            ?: error("No se pudo abrir el archivo ZIP.")
        input.use { stream ->
            ZipInputStream(BufferedInputStream(stream)).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    if (!entry.isDirectory) {
                        count++
                        require(count <= 2000) { "El ZIP contiene demasiados archivos." }
                        require(names.add(entry.name)) { "El ZIP contiene entradas duplicadas." }
                        val isManifest = entry.name == "backup.json"
                        val match = Regex("^photos/([0-9]+)/([A-Za-z0-9._-]+)$").matchEntire(entry.name)
                        require(isManifest || match != null) { "Ruta no permitida en el ZIP." }
                        val limit = if (isManifest) 8 * 1024 * 1024 else 10 * 1024 * 1024
                        val data = java.io.ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        var entryBytes = 0
                        while (true) {
                            val n = zip.read(buffer)
                            if (n < 0) break
                            entryBytes += n
                            require(entryBytes <= limit) { "Una entrada supera el tamaño permitido." }
                            data.write(buffer, 0, n)
                        }
                        totalBytes += entryBytes
                        require(totalBytes <= 70L * 1024 * 1024) { "El respaldo es demasiado grande." }
                        if (isManifest) {
                            require(manifest.size() == 0) { "Manifiesto duplicado." }
                            manifest.write(data.toByteArray())
                        } else {
                            images[entry.name] = data.toByteArray()
                        }
                    }
                    zip.closeEntry()
                }
            }
        }
        require(manifest.size() > 0) { "El archivo no contiene backup.json." }
        val dto = json.decodeFromString(BackupDto.serializer(), manifest.toByteArray().decodeToString())
        require(dto.version in 1..9) { "Versión de respaldo no compatible: ${dto.version}." }
        require(dto.records.size <= 2000) { "Demasiados registros." }
        require(dto.photos.size <= 2000) { "Demasiadas fotografías." }
        val ids = dto.records.map { it.id }
        require(ids.all { it > 0L } && ids.toSet().size == ids.size) { "IDs de registros inválidos o duplicados." }
        val photoKeys = dto.photos.map { "${it.recordId}/${it.fileName}" }
        require(photoKeys.toSet().size == photoKeys.size) { "El manifiesto contiene fotografías duplicadas." }
        require(dto.photos.all { photo ->
            photo.recordId in ids &&
                photo.fileName.isNotBlank() && photo.fileName != "." && photo.fileName != ".." &&
                '/' !in photo.fileName && '\\' !in photo.fileName &&
                photo.fileName.matches(Regex("^[A-Za-z0-9._-]+$"))
        }) { "Referencias de fotografías inválidas." }
        val allowedPhotoTypes = PhotoType.entries.map { it.name }.toSet()
        require(dto.photos.all { it.photoType in allowedPhotoTypes }) { "Tipo de fotografía no válido en el respaldo." }
        require(dto.photos.all { photo ->
            images.containsKey("photos/${photo.recordId}/${photo.fileName}")
        }) { "Faltan imágenes declaradas en el respaldo." }
        if (dto.version >= 2) {
            val exerciseIds = dto.exercises.map { it.id }
            val sessionIds = dto.workoutSessions.map { it.id }
            val sessionExerciseIds = dto.sessionExercises.map { it.id }
            val setIds = dto.workoutSets.map { it.id }
            require(exerciseIds.all { it > 0 } && exerciseIds.toSet().size == exerciseIds.size) { "IDs de ejercicios inválidos o duplicados." }
            require(sessionIds.all { it > 0 } && sessionIds.toSet().size == sessionIds.size) { "IDs de sesiones inválidos o duplicados." }
            require(sessionExerciseIds.all { it > 0 } && sessionExerciseIds.toSet().size == sessionExerciseIds.size) { "IDs de ejercicios de sesión inválidos o duplicados." }
            require(setIds.all { it > 0 } && setIds.toSet().size == setIds.size) { "IDs de series inválidos o duplicados." }
            require(dto.exercises.all { it.name.isNotBlank() && it.name.length <= 80 && it.preferredUnit in setOf("KG", "LB") && isValidMuscleCsv(it.secondaryMuscles) && it.description.length <= 4000 }) { "Nombres de ejercicios inválidos." }
            require(dto.workoutSessions.all {
                it.startedAt > 0 && (it.endedAt == null || it.endedAt >= it.startedAt) &&
                    it.status in setOf("ACTIVE", "COMPLETED") && it.unit in setOf("KG", "LB") &&
                    (it.pausedAt == null || it.pausedAt >= it.startedAt) && it.totalPausedMillis >= 0L &&
                    (it.restEndAt == null || it.restEndAt >= 0L) && (it.restRemainingMillis == null || it.restRemainingMillis >= 0L) &&
                    (it.restEndAt == null || it.restRemainingMillis == null)
            }) { "El respaldo contiene sesiones inválidas." }
            require(dto.sessionExercises.all {
                it.sessionId in sessionIds && it.exerciseId in exerciseIds && it.orderIndex >= 0 &&
                    it.restSeconds in 0..3600 && it.unit in setOf("KG", "LB")
            }) { "El respaldo contiene relaciones de ejercicios inválidas." }
            require(dto.workoutSets.all {
                it.workoutExerciseId in sessionExerciseIds && it.setNumber > 0 &&
                    (it.weightKg == null || (it.weightKg.isFinite() && it.weightKg >= 0.0)) &&
                    (it.repetitions == null || it.repetitions >= 0) &&
                    (it.durationSeconds == null || it.durationSeconds in 0..86_400) &&
                    it.trackingType in setOf("REPS", "TIME") && isValidDropsCsv(it.dropsCsv) &&
                    (it.rir == null || it.rir in 0.0..10.0) && it.setType in setOf("WARMUP", "EFFECTIVE")
            }) { "El respaldo contiene series inválidas." }
        }

        val strengthIds = dto.strengthRecords.map { it.id }
        require(strengthIds.all { it > 0 } && strengthIds.toSet().size == strengthIds.size) { "IDs de fuerza inválidos o duplicados." }
        require(dto.strengthRecords.all { record ->
            record.timestamp > 0 && record.note.length <= 500 &&
                listOf(record.squat1rmKg, record.bench1rmKg, record.deadlift1rmKg)
                    .filterNotNull().all { it.isFinite() && it > 0.0 && it <= 1000.0 }
        }) { "El respaldo contiene registros de fuerza inválidos." }

        dto.records.forEach { record ->
            val numbers = listOf(
                record.weightKg, record.heightCm, record.neckCm, record.waistCm, record.hipsCm,
                record.chestCm, record.underbustCm, record.armCm, record.forearmCm, record.thighCm,
                record.calfCm, record.bodyFatPctManual, record.bodyFatPctComputed,
                record.squat1rmKg, record.bench1rmKg, record.deadlift1rmKg,
            )
            require(numbers.filterNotNull().all { it.isFinite() && it >= 0.0 }) {
                "El respaldo contiene valores numéricos inválidos."
            }
            require(listOf(record.bodyFatPctManual, record.bodyFatPctComputed)
                .filterNotNull().all { it <= 100.0 }) { "Porcentaje de grasa fuera de rango." }
        }

        val restored = mutableListOf<RecordPhotoEntity>()
        val created = mutableListOf<String>()
        try {
            dto.photos.forEach { photo ->
                val key = "photos/${photo.recordId}/${photo.fileName}"
                val bytes = images[key] ?: return@forEach
                val relative = photoManager.writeRestoredImage(photo.recordId, bytes)
                created += relative
                restored += RecordPhotoEntity(
                    recordId = photo.recordId,
                    relativePath = relative,
                    createdAt = photo.createdAt,
                    photoType = PhotoType.fromStorage(photo.photoType).name,
                )
            }
            dao.replaceAll(dto.records.map { it.toEntity() }, restored)
            strengthDao.clearAll()
            val restoredStrength = if (dto.strengthRecords.isNotEmpty()) {
                dto.strengthRecords.map { StrengthRecordEntity(it.id, it.timestamp, it.squat1rmKg, it.bench1rmKg, it.deadlift1rmKg, it.note) }
            } else {
                legacyStrengthFromRecords(dto.records)
            }
            if (restoredStrength.isNotEmpty()) strengthDao.insertRecords(restoredStrength)
            if (dto.version >= 2) {
                val sessionUnits = dto.workoutSessions.associate { it.id to if (it.unit == "LB") "LB" else "KG" }
                val sessionStarts = dto.workoutSessions.associate { it.id to it.startedAt }
                val legacyExerciseUnits = dto.sessionExercises
                    .groupBy { it.exerciseId }
                    .mapValues { (_, items) ->
                        items.maxByOrNull { sessionStarts[it.sessionId] ?: 0L }
                            ?.let { sessionUnits[it.sessionId] }
                            ?: "KG"
                    }
                workoutRepository.restoreWorkoutData(
                    exercises = dto.exercises.map {
                        ExerciseEntity(
                            id = it.id,
                            name = it.name,
                            primaryMuscle = MuscleGroup.fromLegacy(it.primaryMuscle).name,
                            notes = it.notes,
                            isArchived = it.isArchived,
                            createdAt = it.createdAt,
                            preferredUnit = if (dto.version >= 6) {
                                if (it.preferredUnit == "LB") "LB" else "KG"
                            } else {
                                legacyExerciseUnits[it.id] ?: "KG"
                            },
                            secondaryMuscles = MuscleGroup.toCsv(MuscleGroup.fromCsv(it.secondaryMuscles)),
                            description = it.description.trim(),
                            category = if (dto.version >= 9) {
                                ExerciseCategory.fromLegacy(it.category).name
                            } else {
                                ExerciseCategory.DEFAULT.name
                            },
                        )
                    },
                    sessions = dto.workoutSessions.map {
                        WorkoutSessionEntity(
                            id = it.id,
                            startedAt = it.startedAt,
                            endedAt = it.endedAt,
                            status = it.status,
                            unit = it.unit,
                            notes = it.notes,
                            pausedAt = it.pausedAt,
                            totalPausedMillis = it.totalPausedMillis,
                            restEndAt = it.restEndAt,
                            restRemainingMillis = it.restRemainingMillis,
                        )
                    },
                    sessionExercises = dto.sessionExercises.map {
                        WorkoutExerciseEntity(
                            id = it.id,
                            sessionId = it.sessionId,
                            exerciseId = it.exerciseId,
                            orderIndex = it.orderIndex,
                            notes = it.notes,
                            supersetGroupId = it.supersetGroupId,
                            restSeconds = it.restSeconds,
                            unit = if (dto.version >= 6) {
                                if (it.unit == "LB") "LB" else "KG"
                            } else {
                                sessionUnits[it.sessionId] ?: "KG"
                            },
                        )
                    },
                    sets = dto.workoutSets.map {
                        WorkoutSetEntity(
                            id = it.id,
                            workoutExerciseId = it.workoutExerciseId,
                            setNumber = it.setNumber,
                            weightKg = it.weightKg,
                            repetitions = it.repetitions,
                            rir = it.rir,
                            isCompleted = it.isCompleted,
                            completedAt = it.completedAt,
                            setType = it.setType,
                            durationSeconds = it.durationSeconds,
                            trackingType = it.trackingType,
                            isFailure = it.isFailure,
                            dropsCsv = it.dropsCsv,
                        )
                    },
                )
                if (dto.version >= 3) {
                    val folderIds = dto.routineFolders.map { it.id }
                    val routineIds = dto.workoutRoutines.map { it.id }
                    val routineExerciseIds = dto.routineExercises.map { it.id }
                    require(folderIds.all { it > 0 } && folderIds.toSet().size == folderIds.size) { "IDs de carpetas inválidos." }
                    require(dto.routineFolders.all { it.name.isNotBlank() && it.name.length <= 60 }) { "Nombre de carpeta inválido." }
                    require(routineIds.all { it > 0 } && routineIds.toSet().size == routineIds.size) { "IDs de rutinas inválidos." }
                    require(routineExerciseIds.all { it > 0 } && routineExerciseIds.toSet().size == routineExerciseIds.size) { "IDs de ejercicios de rutina inválidos." }
                    require(dto.workoutRoutines.all { it.name.isNotBlank() && it.name.length <= 80 && (it.folderId == null || it.folderId in folderIds) }) { "Nombre de rutina inválido." }
                    require(dto.routineExercises.all {
                        it.routineId in routineIds && it.exerciseId in dto.exercises.map { ex -> ex.id } &&
                            it.orderIndex >= 0 && it.targetSets in 1..20 &&
                            it.targetType in setOf("REPS", "TIME") &&
                            (if (it.targetType == "TIME") (it.targetDurationSeconds ?: 0) in 1..86_400 else it.targetReps.isNotBlank()) &&
                            it.restSeconds in 0..3600 && (it.suggestedWeightKg == null || (it.suggestedWeightKg.isFinite() && it.suggestedWeightKg >= 0.0))
                    }) { "El respaldo contiene ejercicios de rutina inválidos." }
                    workoutRoutineRepository.restore(
                        folders = dto.routineFolders.map { RoutineFolderEntity(it.id, it.name, it.createdAt, it.updatedAt) },
                        routines = dto.workoutRoutines.map { WorkoutRoutineEntity(it.id, it.name, it.notes, it.createdAt, it.updatedAt, it.folderId) },
                        exercises = dto.routineExercises.map { WorkoutRoutineExerciseEntity(it.id, it.routineId, it.exerciseId,
                            it.orderIndex, it.targetSets, it.targetReps, it.suggestedWeightKg, it.restSeconds,
                            it.supersetGroupId, it.notes, it.targetType, it.targetDurationSeconds) },
                    )
                }
            }
            if (dto.version < 2) {
                workoutRepository.restoreWorkoutData(emptyList(), emptyList(), emptyList(), emptyList())
            }
            if (dto.version < 3) {
                workoutRoutineRepository.restore(emptyList(), emptyList(), emptyList())
            }
            // Rellena descripciones de fábrica ausentes en respaldos antiguos sin pisar las propias.
            workoutRepository.ensureDefaultCatalog()
            val activeSession = workoutRepository.activeSession()
            if (activeSession?.restEndAt != null && activeSession.pausedAt == null) {
                RestTimerNotifications.schedule(context, activeSession.id, activeSession.restEndAt)
            } else {
                RestTimerNotifications.cancel(context)
            }
        } catch (error: Throwable) {
            created.forEach(photoManager::delete)
            throw error
        }
        photoManager.deleteAllExcept(created)
    }

    /** Exportación plana de registros corporales a CSV (sin fotos ni fuerza). */
    suspend fun exportCsv(uri: Uri) = withContext(Dispatchers.IO) {
        val records = dao.allRecordsAsc()
        val header = listOf(
            "id", "timestamp", "fecha", "weightKg", "neckCm", "waistCm", "hipsCm", "chestCm",
            "underbustCm", "armCm", "forearmCm", "thighCm", "calfCm", "pgcManual", "pgcComputed",
            "ffmiNormalizado", "squat1rmKg", "bench1rmKg", "deadlift1rmKg", "note",
        ).joinToString(",")
        val lines = records.map { r ->
            val ffmi = if (r.weightKg != null && r.effectivePgc != null && r.heightCm != null && r.heightCm > 0.0) {
                BodyComposition.compute(r.weightKg, r.effectivePgc!!, r.heightCm).ffmiNormalized
            } else null
            listOf(
                r.id, r.timestamp, FormatDate.iso(r.timestamp), r.weightKg, r.neckCm, r.waistCm,
                r.hipsCm, r.chestCm, r.underbustCm, r.armCm, r.forearmCm, r.thighCm, r.calfCm,
                r.bodyFatPctManual, r.bodyFatPctComputed, ffmi, r.squat1rmKg, r.bench1rmKg, r.deadlift1rmKg,
                "\"${r.note.replace("\"", "\"\"")}\"",
            ).joinToString(",")
        }
        val output = context.contentResolver.openOutputStream(uri)
            ?: error("No se pudo abrir el destino del CSV.")
        output.use { out ->
            (listOf(header) + lines).joinToString("\n").byteInputStream().copyTo(out)
        }
    }

    /** Exportación plana de Strength Records a CSV. */
    suspend fun exportStrengthCsv(uri: Uri) = withContext(Dispatchers.IO) {
        val records = strengthDao.allRecords()
        val header = listOf(
            "id", "timestamp", "fecha", "squat1rmKg", "bench1rmKg", "deadlift1rmKg", "sbdTotalKg", "note",
        ).joinToString(",")
        val lines = records.map { r ->
            listOf(
                r.id, r.timestamp, FormatDate.iso(r.timestamp), r.squat1rmKg, r.bench1rmKg, r.deadlift1rmKg,
                StrengthStats.sbdTotalKg(r),
                "\"${r.note.replace("\"", "\"\"")}\"",
            ).joinToString(",")
        }
        val output = context.contentResolver.openOutputStream(uri)
            ?: error("No se pudo abrir el destino del CSV de fuerza.")
        output.use { out ->
            (listOf(header) + lines).joinToString("\n").byteInputStream().copyTo(out)
        }
    }

    /** Exporta entrenos/sesiones/series a un ZIP con CSVs. */
    suspend fun exportTrainingCsvZip(uri: Uri) = withContext(Dispatchers.IO) {
        val sessions = workoutDaoAllSessions()
        val exercises = workoutRepository.allExercisesForBackup()
        val sessionExercises = workoutRepository.allSessionExercisesForBackup()
        val sets = workoutRepository.allSetsForBackup()
        val routines = workoutRoutineRepository.allRoutinesForBackup()
        val routineExercises = workoutRoutineRepository.allRoutineExercisesForBackup()
        val exerciseNameById = exercises.associate { it.id to it.name }

        fun esc(value: Any?): String = "\"" + (value?.toString() ?: "").replace("\"", "\"\"") + "\""

        val sessionsCsv = buildString {
            appendLine("id,startedAt,endedAt,status,unit,notes,totalPausedMillis")
            sessions.forEach { s ->
                appendLine(listOf(s.id, s.startedAt, s.endedAt, esc(s.status), esc(s.unit), esc(s.notes), s.totalPausedMillis).joinToString(","))
            }
        }
        val exercisesCsv = buildString {
            appendLine("sessionExerciseId,sessionId,exerciseId,exerciseName,orderIndex,unit,restSeconds,supersetGroupId,notes")
            sessionExercises.forEach { se ->
                appendLine(listOf(se.id, se.sessionId, se.exerciseId, esc(exerciseNameById[se.exerciseId] ?: ""), se.orderIndex, esc(se.unit), se.restSeconds, esc(se.supersetGroupId), esc(se.notes)).joinToString(","))
            }
        }
        val setsCsv = buildString {
            appendLine("setId,sessionExerciseId,sessionId,exerciseName,setNumber,type,trackingType,weightKg,repetitions,durationSeconds,rir,isCompleted,isFailure,dropsCsv,completedAt")
            val sessionIdByExercise = sessionExercises.associate { it.id to it.sessionId }
            val nameBySessionExercise = sessionExercises.associate { it.id to (exerciseNameById[it.exerciseId] ?: "") }
            sets.forEach { st ->
                appendLine(listOf(
                    st.id, st.workoutExerciseId, sessionIdByExercise[st.workoutExerciseId], esc(nameBySessionExercise[st.workoutExerciseId] ?: ""),
                    st.setNumber, esc(st.setType), esc(st.trackingType), st.weightKg, st.repetitions, st.durationSeconds, st.rir,
                    st.isCompleted, st.isFailure, esc(st.dropsCsv), st.completedAt,
                ).joinToString(","))
            }
        }
        val routinesCsv = buildString {
            appendLine("routineId,name,folderId,notes,createdAt,updatedAt")
            routines.forEach { r -> appendLine(listOf(r.id, esc(r.name), r.folderId, esc(r.notes), r.createdAt, r.updatedAt).joinToString(",")) }
        }
        val routineExercisesCsv = buildString {
            appendLine("id,routineId,exerciseId,exerciseName,orderIndex,targetSets,targetReps,targetType,targetDurationSeconds,restSeconds,suggestedWeightKg,supersetGroupId")
            routineExercises.forEach { re ->
                appendLine(listOf(re.id, re.routineId, re.exerciseId, esc(exerciseNameById[re.exerciseId] ?: ""), re.orderIndex, re.targetSets, esc(re.targetReps), esc(re.targetType), re.targetDurationSeconds, re.restSeconds, re.suggestedWeightKg, esc(re.supersetGroupId)).joinToString(","))
            }
        }

        val output = context.contentResolver.openOutputStream(uri)
            ?: error("No se pudo abrir el destino del CSV.")
        ZipOutputStream(output).use { zip ->
            fun entry(name: String, content: String) {
                zip.putNextEntry(ZipEntry(name))
                content.byteInputStream().copyTo(zip)
                zip.closeEntry()
            }
            entry("sessions.csv", sessionsCsv)
            entry("session_exercises.csv", exercisesCsv)
            entry("sets.csv", setsCsv)
            entry("routines.csv", routinesCsv)
            entry("routine_exercises.csv", routineExercisesCsv)
        }
    }

    private suspend fun workoutDaoAllSessions() = workoutRepository.allSessionsForBackup()

    /** Valida que todos los identificadores de la lista de músculos existan en el catálogo. */
    private fun isValidMuscleCsv(csv: String): Boolean =
        csv.isBlank() || csv.split(',').filter { it.isNotBlank() }.all { MuscleGroup.fromStorage(it) != null }

    /** Valida el CSV de drops: pesoKg:repeticiones[:completado] separados por punto y coma. */
    private fun isValidDropsCsv(csv: String): Boolean {
        if (csv.isBlank()) return true
        if (csv.length > 800) return false
        return csv.split(';').all { segment ->
            val parts = segment.trim().split(':')
            if (parts.size !in 2..3) return@all false
            val weight = parts[0].trim().toDoubleOrNull()
            val reps = parts[1].trim().toIntOrNull()
            val completedOk = when (parts.getOrNull(2)?.trim()) {
                null, "", "0", "1", "true", "false" -> true
                else -> false
            }
            weight != null && weight.isFinite() && weight >= 0.0 && reps != null && reps in 0..10_000 && completedOk
        }
    }

    /** Respaldos previos a la separación: los 1RM vivían en el registro corporal. */
    private fun legacyStrengthFromRecords(records: List<RecordDto>): List<StrengthRecordEntity> =        records.filter { it.squat1rmKg != null || it.bench1rmKg != null || it.deadlift1rmKg != null }
            .map {
                StrengthRecordEntity(
                    timestamp = it.timestamp,
                    squat1rmKg = it.squat1rmKg,
                    bench1rmKg = it.bench1rmKg,
                    deadlift1rmKg = it.deadlift1rmKg,
                    note = "Migrado desde Body Records",
                )
            }

    private fun MeasurementRecordEntity.toDto() = RecordDto(
        id = id, timestamp = timestamp, weightKg = weightKg, heightCm = heightCm,
        neckCm = neckCm, waistCm = waistCm, hipsCm = hipsCm, chestCm = chestCm,
        underbustCm = underbustCm, armCm = armCm, forearmCm = forearmCm, thighCm = thighCm,
        calfCm = calfCm, note = note, bodyFatPctManual = bodyFatPctManual,
        bodyFatPctComputed = bodyFatPctComputed, squat1rmKg = squat1rmKg,
        bench1rmKg = bench1rmKg, deadlift1rmKg = deadlift1rmKg,
    )

    private fun RecordDto.toEntity() = MeasurementRecordEntity(
        id = id, timestamp = timestamp, weightKg = weightKg, heightCm = heightCm,
        neckCm = neckCm, waistCm = waistCm, hipsCm = hipsCm, chestCm = chestCm,
        underbustCm = underbustCm, armCm = armCm, forearmCm = forearmCm, thighCm = thighCm,
        calfCm = calfCm, note = note, bodyFatPctManual = bodyFatPctManual,
        bodyFatPctComputed = bodyFatPctComputed, squat1rmKg = squat1rmKg,
        bench1rmKg = bench1rmKg, deadlift1rmKg = deadlift1rmKg,
    )

    private object FormatDate {
        fun iso(ms: Long): String = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US).format(java.util.Date(ms))
    }
}
