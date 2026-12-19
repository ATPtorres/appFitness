package com.tapelog.app.ui.detail

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.tapelog.app.TapelogApp
import com.tapelog.app.core.Format
import com.tapelog.app.core.TapeOutline
import com.tapelog.app.core.TapeSurface
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.core.TapeType
import com.tapelog.app.data.ReportCard
import com.tapelog.app.domain.calc.DeltaRow
import com.tapelog.app.domain.calc.Deltas
import com.tapelog.app.domain.calc.Indices
import com.tapelog.app.ui.common.DeltaText
import com.tapelog.app.ui.common.PrimaryButton
import com.tapelog.app.ui.common.RowButton
import com.tapelog.app.ui.common.ScreenScaffold
import com.tapelog.app.ui.common.SectionCard
import com.tapelog.app.ui.progress.ProgressViewModel
import com.tapelog.app.ui.progress.ProgressViewModelFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CompareScreen(onBack: () -> Unit, onOpenPhoto: (Long) -> Unit) {
    val context = LocalContext.current
    val container = remember { (context.applicationContext as TapelogApp).container }
    val scope = rememberCoroutineScope()
    val progressViewModel: ProgressViewModel = viewModel(factory = ProgressViewModelFactory(container))
    val progress by progressViewModel.uiState.collectAsStateWithLifecycle()
    val profile = progress.profile
    val records = progress.records

    val sorted = records.sortedBy { it.record.timestamp }
    var idA by remember { mutableLongStateOf(sorted.firstOrNull()?.record?.id ?: -1L) }
    var idB by remember { mutableLongStateOf(sorted.lastOrNull()?.record?.id ?: -1L) }
    LaunchedEffect(records) {
        val ids = records.map { it.record.id }.toSet()
        if (idA !in ids) idA = sorted.firstOrNull()?.record?.id ?: -1L
        if (idB !in ids) idB = sorted.lastOrNull()?.record?.id ?: -1L
    }
    val a = records.firstOrNull { it.record.id == idA }
    val b = records.firstOrNull { it.record.id == idB }

    ScreenScaffold(title = "Comparativa de registros", onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SectionCard(title = "Selección de fechas") {
                    RecordSelector("Registro A (anterior)", sorted, idA) { idA = it }
                    Spacer(Modifier.height(10.dp))
                    RecordSelector("Registro B (actual)", sorted, idB) { idB = it }
                }
            }

            if (a != null && b != null) {
                val ar = a.record
                val br = b.record
                item {
                    SectionCard(title = "Medidas") {
                        Deltas.measures(ar, br).filter { it.current != null || it.previous != null }
                            .forEach { row -> CompareRow(row) }
                    }
                }
                item {
                    SectionCard(title = "Ritmo de cambio (promedio semanal)") {
                        listOf(
                            "Peso (kg)" to (ar.weightKg to br.weightKg),
                            "Cintura (cm)" to (ar.waistCm to br.waistCm),
                            "% PGC" to (ar.effectivePgc to br.effectivePgc),
                        ).forEach { (label, pair) ->
                            val rate = Indices.weeklyRate(ar.timestamp, br.timestamp, pair.first, pair.second)
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(label, color = TapeTextMuted, style = TapeType.Body, modifier = Modifier.weight(1f))
                                if (rate != null) {
                                    Text(
                                        "${Format.signed(rate.changeTotal)} · ${Format.signed(rate.perWeek, 2, "/sem")}",
                                        color = TapeText,
                                        style = TapeType.Numeric,
                                    )
                                } else {
                                    Text("--", color = TapeTextMuted, style = TapeType.Numeric)
                                }
                            }
                        }
                    }
                }
                item {
                    SectionCard(title = "Fotos lado a lado") {
                        val photoA = a.photos.firstOrNull()
                        val photoB = b.photos.firstOrNull()
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text(Format.date(ar.timestamp), color = TapeTextMuted, style = TapeType.Caption)
                                Spacer(Modifier.height(4.dp))
                                if (photoA != null) {
                                    AsyncImage(
                                        model = container.photoManager.resolve(photoA.relativePath),
                                        contentDescription = "Foto A",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(180.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .border(1.dp, TapeOutline, RoundedCornerShape(12.dp))
                                            .clickableNoRipple { onOpenPhoto(photoA.id) },
                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                    )
                                } else Text("Sin foto", color = TapeTextMuted, style = TapeType.Body)
                            }
                            Column(Modifier.weight(1f)) {
                                Text(Format.date(br.timestamp), color = TapeTextMuted, style = TapeType.Caption)
                                Spacer(Modifier.height(4.dp))
                                if (photoB != null) {
                                    AsyncImage(
                                        model = container.photoManager.resolve(photoB.relativePath),
                                        contentDescription = "Foto B",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(180.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .border(1.dp, TapeOutline, RoundedCornerShape(12.dp))
                                            .clickableNoRipple { onOpenPhoto(photoB.id) },
                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                    )
                                } else Text("Sin foto", color = TapeTextMuted, style = TapeType.Body)
                            }
                        }
                    }
                }
                item {
                    SectionCard {
                        val clipboard = LocalClipboardManager.current
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            RowButton(text = "Copiar resumen", onClick = {
                                clipboard.setText(AnnotatedString(ReportCard.buildPlainText(ar, br, profile, profile.preferredUnit.label)))
                                Toast.makeText(context, "Resumen copiado", Toast.LENGTH_SHORT).show()
                            }, modifier = Modifier.weight(1f))
                            PrimaryButton(text = "Exportar PNG", onClick = {
                                scope.launch {
                                    val bmp = ReportCard.generateCompareBitmap(ar, br, profile, "TapeLog · Comparativa")
                                    val uri = withContext(Dispatchers.IO) {
                                        ReportCard.savePng(context, bmp, "tapelog_compare_${br.id}.png")
                                    }
                                    Toast.makeText(context, if (uri != null) "PNG guardado en galería" else "No se pudo guardar", Toast.LENGTH_SHORT).show()
                                }
                            }, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

private fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier =
    this.clickable(onClick = onClick)

@Composable
private fun CompareRow(row: DeltaRow) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(row.label, color = TapeTextMuted, style = TapeType.Body, modifier = Modifier.weight(1f))
        Text(
            "${Format.num(row.previous)} → ${Format.num(row.current)}",
            color = TapeText, style = TapeType.Numeric, modifier = Modifier.padding(end = 12.dp),
        )
        DeltaText(abs = row.absDiff, pct = row.pctDiff, unit = row.unit)
    }
}

@Composable
private fun RecordSelector(
    label: String,
    records: List<com.tapelog.app.data.local.RecordWithPhotos>,
    selectedId: Long,
    onPick: (Long) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val selected = records.firstOrNull { it.record.id == selectedId }
    Column {
        Text(label, color = TapeTextMuted, style = TapeType.CaptionStrong)
        Spacer(Modifier.height(5.dp))
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(TapeSurface)
                    .border(1.dp, TapeOutline, RoundedCornerShape(14.dp))
                    .clickable { open = true }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    selected?.let { Format.dateTime(it.record.timestamp) } ?: "Sin registros",
                    color = TapeText,
                    style = TapeType.BodyStrong,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = TapeTextMuted,
                )
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                records.sortedByDescending { it.record.timestamp }.forEach { rwp ->
                    DropdownMenuItem(text = { Text(Format.dateTime(rwp.record.timestamp)) }, onClick = {
                        onPick(rwp.record.id); open = false
                    })
                }
            }
        }
    }
}
