package com.tapelog.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import androidx.room.Embedded
import com.tapelog.app.domain.model.PhotoType

/**
 * Registro de progreso. Las medidas en cm, el peso y los 1RM en kg internamente;
 * la UI convierte a lb cuando el perfil lo pide.
 */
@Entity(tableName = "records")
data class MeasurementRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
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
    /** % PGC ingresado manualmente para sobrescribir/comparar. */
    val bodyFatPctManual: Double? = null,
    /** % PGC calculado por el método de la Marina. */
    val bodyFatPctComputed: Double? = null,
    val squat1rmKg: Double? = null,
    val bench1rmKg: Double? = null,
    val deadlift1rmKg: Double? = null,
) {
    /** PGC efectivo: manual si existe, si no el calculado. */
    val effectivePgc: Double? get() = bodyFatPctManual ?: bodyFatPctComputed
}

@Entity(
    tableName = "photos",
    foreignKeys = [ForeignKey(
        entity = MeasurementRecordEntity::class,
        parentColumns = ["id"],
        childColumns = ["recordId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("recordId")]
)
data class RecordPhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recordId: Long,
    /** Ruta relativa a filesDir, p. ej. "photos/12/abc.jpg". */
    val relativePath: String,
    val createdAt: Long = System.currentTimeMillis(),
    /** Frente / Perfil / Espalda. Las fotos antiguas quedan como UNKNOWN. */
    @ColumnInfo(defaultValue = "UNKNOWN") val photoType: String = PhotoType.UNKNOWN.name,
) {
    val type: PhotoType get() = PhotoType.fromStorage(photoType)
}

data class RecordWithPhotos(
    @Embedded val record: MeasurementRecordEntity,
    @Relation(parentColumn = "id", entityColumn = "recordId")
    val photos: List<RecordPhotoEntity>,
)
