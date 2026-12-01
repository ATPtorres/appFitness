package com.tapelog.app.data

import com.tapelog.app.data.local.MeasurementRecordEntity
import com.tapelog.app.data.local.RecordPhotoEntity
import com.tapelog.app.data.local.RecordWithPhotos
import com.tapelog.app.data.local.RecordDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class RecordRepository(
    private val dao: RecordDao,
    private val photoManager: PhotoManager,
) {
    val records: Flow<List<RecordWithPhotos>> = dao.observeAllWithPhotos()

    suspend fun getWithPhotos(id: Long): RecordWithPhotos? = dao.getWithPhotos(id)
    suspend fun firstRecord(): MeasurementRecordEntity? = dao.firstRecord()
    suspend fun latestRecord(): MeasurementRecordEntity? = dao.latestRecord()
    suspend fun count(): Int = dao.count()

    /**
     * Crea o actualiza un registro.
     * @param pendingPhotos rutas relativas de fotos nuevas (carpeta pending) que mover al registro.
     * @param photoIdsToDelete ids de fotos existentes que se eliminan junto con su archivo.
     */
    suspend fun save(
        record: MeasurementRecordEntity,
        pendingPhotos: List<String> = emptyList(),
        photoIdsToDelete: List<Long> = emptyList(),
    ): Long {
        val recordId = if (record.id == 0L) {
            dao.insert(record)
        } else {
            dao.update(record)
            record.id
        }
        for (rel in pendingPhotos) {
            val finalRel = photoManager.movePendingToRecord(rel, recordId) ?: continue
            dao.insertPhoto(RecordPhotoEntity(recordId = recordId, relativePath = finalRel))
        }
        if (photoIdsToDelete.isNotEmpty()) {
            val existing = dao.photosFor(recordId)
            for (photo in existing.filter { it.id in photoIdsToDelete }) {
                photoManager.delete(photo.relativePath)
                dao.deletePhoto(photo)
            }
        }
        return recordId
    }

    suspend fun delete(recordWithPhotos: RecordWithPhotos) {
        recordWithPhotos.photos.forEach { photoManager.delete(it.relativePath) }
        dao.delete(recordWithPhotos.record)
    }

    suspend fun allAsc(): List<MeasurementRecordEntity> = dao.allRecordsAsc()

    /** Borra todos los registros y fotos (usado en ajustes con confirmación). */
    suspend fun wipeAll() {
        dao.clearPhotos()
        dao.clearAll()
        photoManager.deleteAll()
    }

    suspend fun getPhoto(photoId: Long): RecordPhotoEntity? =
        dao.allRecordsAsc().flatMap { dao.photosFor(it.id) }.firstOrNull { it.id == photoId }

    /** Registros ordenados cronológicamente para comparaciones. */
    suspend fun recordsList(): List<RecordWithPhotos> = records.first()
}
