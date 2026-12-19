package com.tapelog.app.ui.detail

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tapelog.app.TapelogApp
import com.tapelog.app.core.Format
import com.tapelog.app.core.TapeRed
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.core.TapeType
import com.tapelog.app.data.ReportCard
import com.tapelog.app.data.local.RecordWithPhotos
import com.tapelog.app.domain.calc.BodyComposition
import com.tapelog.app.domain.calc.Indices
import com.tapelog.app.domain.model.Profile
import com.tapelog.app.ui.common.FfmiRankCard
import com.tapelog.app.ui.common.PhotoThumb
import com.tapelog.app.ui.common.RowButton
import com.tapelog.app.ui.common.ScreenScaffold
import com.tapelog.app.ui.common.SecondaryButton
import com.tapelog.app.ui.common.SectionCard
import com.tapelog.app.ui.common.StatBlock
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

    val baseline = remember(rwp, records) {
        val sorted = records.sortedByDescending { it.record.timestamp }
        val idx = sorted.indexOfFirst { it.record.id == recordId }
        sorted.getOrNull(idx + 1)
    }

    ScreenScaffold(title = "Detalle del registro", onBack = onBack) { padding ->
        if (rwp == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                Text("Cargando…", color = TapeTextMuted, style = TapeType.Body)
            }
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
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SectionCard(title = Format.dateTime(r.timestamp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        StatBlock(
                            label = "Peso",
                            value = Format.num(r.weightKg),
                            unit = "kg",
                            modifier = Modifier.weight(1f),
                            accent = true,
                        )
                        StatBlock(
                            label = "% PGC",
                            value = Format.percent(pgc),
                            unit = "",
                            modifier = Modifier.weight(1f),
                        )
                        StatBlock(
                            label = "FFM",
                            value = if (comp != null) Format.num(comp.ffmKg) else "--",
                            unit = "kg",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        StatBlock(
                            label = "Grasa",
                            value = if (comp != null) Format.num(comp.fatMassKg) else "--",
                            unit = "kg",
                            modifier = Modifier.weight(1f),
                        )
                        StatBlock(
                            label = "FFMI br.",
                            value = if (comp != null) Format.num(comp.ffmiRaw) else "--",
                            unit = "",
                            modifier = Modifier.weight(1f),
                        )
                        StatBlock(
                            label = "FFMI n.",
                            value = if (comp != null) Format.num(comp.ffmiNormalized) else "--",
                            unit = "",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        StatBlock(
                            label = "Cintura/Cadera",
                            value = if (whr != null) Format.num(whr, 2) else "--",
                            unit = "",
                            modifier = Modifier.weight(1f),
                        )
                        StatBlock(
                            label = "Cintura/Estatura",
                            value = if (whtr != null) Format.num(whtr, 2) else "--",
                            unit = "",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (r.note.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Text("Nota: ${r.note}", color = TapeTextMuted, style = TapeType.Body)
                    }
                }
            }

            if (comp != null) {
                item { FfmiRankCard(comp.ffmiNormalized) }
            }

            item {
                SectionCard(title = "Medidas (cm)") {
                    val measures = listOf(
                        "Cuello" to r.neckCm, "Cintura" to r.waistCm, "Cadera" to r.hipsCm,
                        "Pecho" to r.chestCm, "Bajo pecho" to r.underbustCm, "Brazo" to r.armCm,
                        "Antebrazo" to r.forearmCm, "Muslo" to r.thighCm, "Pantorrilla" to r.calfCm,
                    )
                    measures.forEach { (label, value) ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                            Text(label, color = TapeTextMuted, style = TapeType.Body, modifier = Modifier.weight(1f))
                            Text(Format.num(value), color = TapeText, style = TapeType.Numeric)
                        }
                    }
                }
            }

            if (rwp!!.photos.isNotEmpty()) {
                item {
                    SectionCard(title = "Fotos") {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            rwp!!.photos.forEach { photo ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    PhotoThumb(
                                        filePath = photo.relativePath,
                                        onClick = { onOpenPhoto(photo.id) },
                                        modifier = Modifier.size(96.dp),
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(photo.type.label, color = TapeTextMuted, style = TapeType.Caption)
                                }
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
                    SecondaryButton(
                        text = "Eliminar registro",
                        onClick = { confirmDelete = true },
                        modifier = Modifier.fillMaxWidth(),
                        contentColor = TapeRed,
                    )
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
                TextButton(
                    onClick = {
                        scope.launch {
                            rwp?.let { container.repository.delete(it) }
                            onBack()
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = TapeRed),
                ) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } },
        )
    }
}
