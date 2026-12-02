package com.tapelog.app.data

import com.tapelog.app.data.local.StrengthRecordDao
import com.tapelog.app.data.local.StrengthRecordEntity
import kotlinx.coroutines.flow.Flow

class StrengthRecordRepository(private val dao: StrengthRecordDao) {
    val records: Flow<List<StrengthRecordEntity>> = dao.observeAll()

    suspend fun get(id: Long): StrengthRecordEntity? = dao.get(id)

    suspend fun all(): List<StrengthRecordEntity> = dao.allRecords()

    suspend fun save(record: StrengthRecordEntity): Long {
        require(record.timestamp > 0L) { "La fecha del registro no es válida." }
        val values = listOf(record.squat1rmKg, record.bench1rmKg, record.deadlift1rmKg).filterNotNull()
        require(values.isNotEmpty()) { "Registra al menos un básico." }
        require(values.all { it.isFinite() && it > 0.0 && it <= 1000.0 }) { "Los pesos deben estar entre 0 y 1000 kg." }
        require(record.note.length <= 500) { "La nota no puede superar 500 caracteres." }
        return if (record.id == 0L) dao.insert(record) else {
            dao.update(record)
            record.id
        }
    }

    suspend fun delete(record: StrengthRecordEntity) = dao.delete(record)

    suspend fun wipeAll() = dao.clearAll()
}
