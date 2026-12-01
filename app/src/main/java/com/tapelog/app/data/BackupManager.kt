package com.tapelog.app.data

import android.content.Context
import android.net.Uri
import com.tapelog.app.data.local.MeasurementRecordEntity
import com.tapelog.app.data.local.RecordDao
import com.tapelog.app.data.local.RecordPhotoEntity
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
data class PhotoDto(val recordId: Long, val fileName: String, val createdAt: Long)

@Serializable
data class BackupDto(
    val version: Int = 1,
    val exportedAt: Long,
    val records: List<RecordDto>,
    val photos: List<PhotoDto>,
)

/**
 * Respaldo completo offline: ZIP con backup.json + imágenes de la carpeta photos/.
 * La importación restaura todos los registros y fotos (reemplaza el contenido actual).
 */
class BackupManager(
    private val dao: RecordDao,
    private val photoManager: PhotoManager,
    private val context: Context,
) {
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }

    suspend fun exportZip(uri: Uri) = withContext(Dispatchers.IO) {
        val records = dao.allRecordsAsc()
        val photos = records.flatMap { dao.photosFor(it.id) }
        val backup = BackupDto(
            exportedAt = System.currentTimeMillis(),
            records = records.map { it.toDto() },
            photos = photos.map { PhotoDto(it.recordId, it.relativePath.substringAfterLast('/'), it.createdAt) },
        )
        context.contentResolver.openOutputStream(uri)?.use { out ->
            ZipOutputStream(BufferedOutputStream(out)).use { zip ->
                zip.putNextEntry(ZipEntry("backup.json"))
                json.encodeToString(BackupDto.serializer(), backup).byteInputStream().copyTo(zip)
                zip.closeEntry()
                for (photo in photos) {
                    val bytes = photoManager.readBytes(photo.relativePath) ?: continue
                    zip.putNextEntry(ZipEntry("photos/${photo.recordId}/${photo.relativePath.substringAfterLast('/')}"))
                    bytes.inputStream().copyTo(zip)
                    zip.closeEntry()
                }
            }
        }
    }

    suspend fun importZip(uri: Uri) = withContext(Dispatchers.IO) {
        var backup: BackupDto? = null
        val imageBytes = mutableMapOf<String, ByteArray>()
        context.contentResolver.openInputStream(uri)?.use { input ->
            ZipInputStream(BufferedInputStream(input)).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    when {
                        entry.name == "backup.json" ->
                            backup = json.decodeFromString(BackupDto.serializer(), zip.readBytes().decodeToString())
                        entry.name.startsWith("photos/") ->
                            imageBytes[entry.name] = zip.readBytes()
                    }
                    entry = zip.nextEntry
                }
            }
        }
        val dto = backup ?: error("El archivo no contiene backup.json")
        dao.clearPhotos()
        dao.clearAll()
        photoManager.deleteAll()
        for (record in dto.records) dao.insert(record.toEntity())
        for (photo in dto.photos) {
            val bytes = imageBytes["photos/${photo.recordId}/${photo.fileName}"] ?: continue
            val rel = photoManager.writeRestoredImage(photo.recordId, photo.fileName, bytes)
            dao.insertPhoto(RecordPhotoEntity(recordId = photo.recordId, relativePath = rel, createdAt = photo.createdAt))
        }
    }

    /** Exportación plana de registros a CSV (sin fotos). */
    suspend fun exportCsv(uri: Uri) = withContext(Dispatchers.IO) {
        val records = dao.allRecordsAsc()
        val header = listOf(
            "id", "timestamp", "fecha", "weightKg", "neckCm", "waistCm", "hipsCm", "chestCm",
            "underbustCm", "armCm", "forearmCm", "thighCm", "calfCm", "pgcManual", "pgcComputed",
            "squat1rmKg", "bench1rmKg", "deadlift1rmKg", "note",
        ).joinToString(",")
        val lines = records.map { r ->
            listOf(
                r.id, r.timestamp, FormatDate.iso(r.timestamp), r.weightKg, r.neckCm, r.waistCm,
                r.hipsCm, r.chestCm, r.underbustCm, r.armCm, r.forearmCm, r.thighCm, r.calfCm,
                r.bodyFatPctManual, r.bodyFatPctComputed, r.squat1rmKg, r.bench1rmKg, r.deadlift1rmKg,
                "\"${r.note.replace("\"", "\"\"")}\"",
            ).joinToString(",")
        }
        context.contentResolver.openOutputStream(uri)?.use { out ->
            (listOf(header) + lines).joinToString("\n").byteInputStream().copyTo(out)
        }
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
