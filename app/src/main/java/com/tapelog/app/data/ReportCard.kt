package com.tapelog.app.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.tapelog.app.core.Format
import com.tapelog.app.core.fromKg
import com.tapelog.app.data.local.MeasurementRecordEntity
import com.tapelog.app.domain.calc.BodyComposition
import com.tapelog.app.domain.calc.Deltas
import com.tapelog.app.domain.model.Profile
import kotlin.io.use
import java.io.File
import java.io.FileOutputStream

/**
 * Genera la tarjeta PNG de comparativa y el resumen de texto plano (portapapeles).
 */
object ReportCard {

    private data class Row(val label: String, val prev: String, val curr: String, val delta: String)

    fun buildPlainText(
        prev: MeasurementRecordEntity?,
        curr: MeasurementRecordEntity,
        profile: Profile,
        unitLabel: String,
    ): String {
        val sb = StringBuilder()
        sb.appendLine("TAPALOG — COMPARATIVA")
        sb.appendLine("Actual: ${Format.dateTime(curr.timestamp)}")
        if (prev != null) sb.appendLine("Anterior: ${Format.dateTime(prev.timestamp)}")
        sb.appendLine("--------------------------------")
        val height = curr.heightCm ?: profile.heightCm
        val pgc = curr.effectivePgc
        if (curr.weightKg != null && pgc != null && height != null) {
            val comp = BodyComposition.compute(curr.weightKg, pgc, height)
            sb.appendLine("Peso: ${Format.num(curr.weightKg)} kg | PGC: ${Format.percent(pgc)}")
            sb.appendLine("Grasa: ${Format.num(comp.fatMassKg)} kg | FFM: ${Format.num(comp.ffmKg)} kg")
            sb.appendLine("FFMI bruto: ${Format.num(comp.ffmiRaw)} | FFMI norm.: ${Format.num(comp.ffmiNormalized)}")
        }
        sb.appendLine("--------------------------------")
        Deltas.measures(prev, curr).forEach { row ->
            if (row.current != null || row.previous != null) {
                sb.appendLine("${row.label}: ${Format.num(row.previous)} -> ${Format.num(row.current)} ${row.unit} (${Format.signed(row.absDiff, 1, row.unit)})")
            }
        }
        sb.appendLine("--------------------------------")
        com.tapelog.app.domain.model.Lift.entries.forEach { lift ->
            val prevKg = when (lift) {
                com.tapelog.app.domain.model.Lift.SQUAT -> prev?.squat1rmKg
                com.tapelog.app.domain.model.Lift.BENCH -> prev?.bench1rmKg
                com.tapelog.app.domain.model.Lift.DEADLIFT -> prev?.deadlift1rmKg
            }
            val currKg = when (lift) {
                com.tapelog.app.domain.model.Lift.SQUAT -> curr.squat1rmKg
                com.tapelog.app.domain.model.Lift.BENCH -> curr.bench1rmKg
                com.tapelog.app.domain.model.Lift.DEADLIFT -> curr.deadlift1rmKg
            }
            if (currKg != null || prevKg != null) {
                val p = prevKg?.fromKg(profile.preferredUnit)
                val c = currKg?.fromKg(profile.preferredUnit)
                val diff = if (p != null && c != null) c - p else null
                sb.appendLine("${lift.label} 1RM: ${Format.num(p)} -> ${Format.num(c)} $unitLabel (${Format.signed(diff, 1, unitLabel)})")
            }
        }
        val total = Deltas.totalSbdKg(curr)
        if (total != null) sb.appendLine("SBD total: ${Format.num(total.fromKg(profile.preferredUnit))} $unitLabel")
        if (curr.note.isNotBlank()) sb.appendLine("Nota: ${curr.note}")
        return sb.toString()
    }

    fun generateCompareBitmap(
        prev: MeasurementRecordEntity?,
        curr: MeasurementRecordEntity,
        profile: Profile,
        title: String,
    ): Bitmap {
        val unit = profile.preferredUnit
        val rows = mutableListOf<Row>()
        Deltas.measures(prev, curr).forEach {
            if (it.current != null || it.previous != null) {
                rows.add(Row(it.label, Format.num(it.previous), Format.num(it.current), Format.signed(it.absDiff, 1, it.unit)))
            }
        }
        Deltas.lifts(prev, curr).forEach {
            val p = it.previous?.fromKg(unit)
            val c = it.current?.fromKg(unit)
            if (c != null || p != null) {
                rows.add(Row(it.label, Format.num(p), Format.num(c), Format.signed(if (p != null && c != null) c - p else null, 1, unit.label)))
            }
        }
        val total = Deltas.totalSbdKg(curr)
        val prevTotal = Deltas.totalSbdKg(prev)
        if (total != null) {
            rows.add(Row("SBD total", Format.num(prevTotal?.fromKg(unit)), Format.num(total.fromKg(unit)),
                Format.signed(if (prevTotal != null) total.fromKg(unit) - prevTotal.fromKg(unit) else null, 1, unit.label)))
        }

        val width = 1080
        val padding = 56
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#FFF024")
            textSize = 52f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#B8B8B8")
            textSize = 30f
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#F2F2F2")
            textSize = 32f
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#F2F2F2")
            textSize = 32f
            textAlign = Paint.Align.RIGHT
            fontFeatureSettings = "tnum"
        }
        val deltaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#2979FF")
            textSize = 30f
            textAlign = Paint.Align.RIGHT
            fontFeatureSettings = "tnum"
        }

        val headerH = 220
        val rowH = 58
        val height = headerH + rows.size * rowH + 120
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(android.graphics.Color.parseColor("#0D0D0D"))
        canvas.drawText(title, padding.toFloat(), 90f, titlePaint)
        canvas.drawText("Actual: ${Format.dateTime(curr.timestamp)}", padding.toFloat(), 145f, subPaint)
        if (prev != null) canvas.drawText("Comparado: ${Format.dateTime(prev.timestamp)}", padding.toFloat(), 188f, subPaint)

        var y = headerH + 20
        for (row in rows) {
            canvas.drawText(row.label, padding.toFloat(), y.toFloat(), labelPaint)
            val middle = "${row.prev}  →  ${row.curr}"
            canvas.drawText(middle, (width - padding - 220).toFloat(), y.toFloat(), valuePaint)
            canvas.drawText(row.delta, (width - padding).toFloat(), y.toFloat(), deltaPaint)
            y += rowH
        }
        canvas.drawText("TapeLog · ${Format.date(curr.timestamp)}", padding.toFloat(), (height - 40).toFloat(), subPaint)
        return bitmap
    }

    /** Guarda el PNG en la galería (Q+) o en filesDir/reports con URI de FileProvider. */
    fun savePng(context: Context, bitmap: Bitmap, displayName: String): Uri? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/TapeLog")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = context.contentResolver.insert(
                MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), values
            ) ?: return null
            context.contentResolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            context.contentResolver.update(uri, values, null, null)
            return uri
        } else {
            val dir = File(context.filesDir, "reports").apply { mkdirs() }
            val file = File(dir, displayName)
            FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
    }
}
