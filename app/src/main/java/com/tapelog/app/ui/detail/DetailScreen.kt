package com.tapelog.app.ui.detail

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tapelog.app.TapelogApp
import com.tapelog.app.core.Format
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.core.fromKg
import com.tapelog.app.core.tabularBody
import com.tapelog.app.data.ReportCard
import com.tapelog.app.data.local.RecordWithPhotos
import com.tapelog.app.domain.calc.BodyComposition
import com.tapelog.app.domain.calc.Deltas
import com.tapelog.app.domain.calc.Indices
import com.tapelog.app.domain.model.Lift
import com.tapelog.app.domain.model.Profile
import com.tapelog.app.ui.common.DeltaText
import com.tapelog.app.ui.common.PhotoThumb
import com.tapelog.app.ui.common.RowButton
import com.tapelog.app.ui.common.ScreenScaffold
import com.tapelog.app.ui.common.SectionCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(
    recordId: Long,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onCompare: () -> Unit,
    onOpenPhoto: (Long) -> Unit,
) {
    val context = LocalContext.current
    val container = remember { (context.applicationContext as TapelogApp).container }
    val scope = rememberCoroutineScope()
    val profile by container.profileStore.profile.collectAsStateWithLifecycle(Profile())
    val records by container.repository.records.collectAsStateWithLifecycle(emptyList())
    var rwp by remember { mutableStateOf<RecordWithPhotos?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(recordId, records.size) {
        rwp = container.repository.getWithPhotos(recordId)
    }

    val record = rwp?.record
    val baseline = remember(rwp, records) {
        val sorted = records.sortedByDescending { it.record.timestamp }
        val idx = sorted.indexOfFirst { it.record.id == recordId }
        sorted.getOrNull(idx + 1)
    }

    ScreenScaffold(title = "Detalle del registro", onBack = onBack) { padding ->
        if (rwp == null) {
            Text("Cargando…", modifier = Modifier.padding(padding), color = TapeTextMuted)
            return@ScreenScaffold
        }
        val r = rwp!!.record
        val unit = profile.preferredUnit
        val height = r.heightCm ?: profile.heightCm
        val pgc = r.effectivePgc
        val comp = if (r.weightKg != null && pgc != null && height != null) BodyComposition.compute(r.weightKg, pgc, height) else null
        val whr = Indices.whr(r.waistCm, r.hipsCm)
        val whtr = Indices.whtr(r.waistCm, height)

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SectionCard(title = Format.dateTime(r.timestamp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Stat("Peso", Format.num(r.weightKg), "kg")
                        Stat("% PGC", Format.percent(pgc), "")
                        Stat("FFM", if (comp != null) Format.num(comp.ffmKg) else "--", "kg")
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Stat("Grasa", if (comp != null) Format.num(comp.fatMassKg) else "--", "kg")
                        Stat("FFMI br.", if (comp != null) Format.num(comp.ffmiRaw) else "--", "")
                        Stat("FFMI n.", if (comp != null) Format.num(comp.ffmiNormalized) else "--", "")
                    }
                    if (comp != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(BodyComposition.ffmiReference(comp.ffmiNormalized), color = TapeTextMuted, style = tabularBody)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Stat("Cintura/Cadera", if (whr != null) Format.num(whr, 2) else "--", "")
                        Stat("Cintura/Estatura", if (whtr != null) Format.num(whtr, 2) else "--", "")
                    }
                    if (r.note.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text("Nota: ${r.note}", color = TapeTextMuted, style = tabularBody)
                    }
                }
            }

            item {
                SectionCard(title = "Medidas (cm)") {
                val measures = listOf(
                    "Cuello" to r.neckCm, "Cintura" to r.waistCm, "Cadera" to r.hipsCm,
                    "Pecho" to r.chestCm, "Bajo pecho" to r.underbustCm, "Brazo" to r.armCm,
                    "Antebrazo" to r.forearmCm, "Muslo" to r.thighCm, "Pantorrilla" to r.calfCm,
                )
                measures.forEach { (label, value) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                        Text(label, color = TapeTextMuted, style = tabularBody, modifier = Modifier.weight(1f))
                        Text(Format.num(value), color = TapeText, style = tabularBody)
                    }
                }
            }
            }

            item {
                SectionCard(title = "Básicos · 1RM (${unit.label})") {
                    Lift.entries.forEach { lift ->
                        val curr = when (lift) {
                            Lift.SQUAT -> r.squat1rmKg
                            Lift.BENCH -> r.bench1rmKg
                            Lift.DEADLIFT -> r.deadlift1rmKg
                        }?.fromKg(unit)
                        val prev = when (lift) {
                            Lift.SQUAT -> baseline?.record?.squat1rmKg
                            Lift.BENCH -> baseline?.record?.bench1rmKg
                            Lift.DEADLIFT -> baseline?.record?.deadlift1rmKg
                        }?.fromKg(unit)
                        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                            Text(lift.label, color = TapeTextMuted, style = tabularBody, modifier = Modifier.weight(1f))
                            Text("${Format.num(prev)} → ${Format.num(curr)}", color = TapeText, style = tabularBody, modifier = Modifier.padding(end = 14.dp))
                            DeltaText(abs = if (prev != null && curr != null) curr - prev else null, pct = null, unit = unit.label)
                        }
                    }
                    val tot = Deltas.totalSbdKg(r)?.fromKg(unit)
                    val totPrev = Deltas.totalSbdKg(baseline?.record)?.fromKg(unit)
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                        Text("SBD total", color = TapeText, style = tabularBody, modifier = Modifier.weight(1f))
                        Text(Format.num(tot), color = TapeText, style = tabularBody)
                    }
                }
            }

            if (rwp!!.photos.isNotEmpty()) {
                item {
                    SectionCard(title = "Fotos") {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            rwp!!.photos.forEach { photo ->
                                PhotoThumb(filePath = photo.relativePath, onClick = { onOpenPhoto(photo.id) }, modifier = Modifier.size(96.dp))
                            }
                        }
                    }
                }
            }

            item {
                SectionCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        RowButton(text = "Editar", onClick = { onEdit(r.id) }, modifier = Modifier.weight(1f))
                        RowButton(text = "Comparar", onClick = onCompare, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        val clipboard = LocalClipboardManager.current
                        RowButton(text = "Copiar resumen", onClick = {
                            clipboard.setText(AnnotatedString(ReportCard.buildPlainText(baseline?.record, r, profile, unit.label)))
                            Toast.makeText(context, "Resumen copiado al portapapeles", Toast.LENGTH_SHORT).show()
                        }, modifier = Modifier.weight(1f))
                        RowButton(text = "Guardar PNG", onClick = {
                            scope.launch {
                                val bmp = ReportCard.generateCompareBitmap(baseline?.record, r, profile, "TapeLog · Registro")
                                val uri = withContext(Dispatchers.IO) {
                                    ReportCard.savePng(context, bmp, "tapelog_${r.id}.png")
                                }
                                Toast.makeText(context, if (uri != null) "PNG guardado" else "No se pudo guardar", Toast.LENGTH_SHORT).show()
                            }
                        }, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                    RowButton(text = "Eliminar registro", onClick = { confirmDelete = true })
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("¿Eliminar registro?") },
            text = { Text("Se borrarán también sus fotos. Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        rwp?.let { container.repository.delete(it) }
                        onBack()
                    }
                }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun Stat(label: String, value: String, unit: String) {
    Column {
        Text(label, color = TapeTextMuted, style = tabularBody)
        Text("$value ${unit.let { if (it.isBlank()) "" else it }}", color = TapeText, style = tabularBody)
    }
}
