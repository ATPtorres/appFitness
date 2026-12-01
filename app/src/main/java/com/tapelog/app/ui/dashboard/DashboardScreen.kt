package com.tapelog.app.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tapelog.app.TapelogApp
import com.tapelog.app.core.Format
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.core.fromKg
import com.tapelog.app.core.tabularBody
import com.tapelog.app.data.local.RecordWithPhotos
import com.tapelog.app.domain.calc.BodyComposition
import com.tapelog.app.domain.calc.Deltas
import com.tapelog.app.domain.calc.DeltaRow
import com.tapelog.app.domain.model.CompareBaseline
import com.tapelog.app.domain.model.Lift
import com.tapelog.app.domain.model.Profile
import com.tapelog.app.ui.common.DeltaText
import com.tapelog.app.ui.common.EmptyState
import com.tapelog.app.ui.common.PhotoThumb
import com.tapelog.app.ui.common.PrimaryButton
import com.tapelog.app.ui.common.RowButton
import com.tapelog.app.ui.common.SectionCard
import com.tapelog.app.ui.common.StatBlock
import com.tapelog.app.ui.nav.Routes
import com.tapelog.app.ui.progress.ProgressViewModel
import com.tapelog.app.ui.progress.ProgressViewModelFactory

@Composable
fun DashboardScreen(
    onNewRecord: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenCompare: () -> Unit,
    onOpenCalc: (String) -> Unit,
    onOpenDetail: (Long) -> Unit,
    onOpenPhoto: (Long) -> Unit,
) {
    val context = LocalContext.current
    val container = remember { (context.applicationContext as TapelogApp).container }
    val progressViewModel: ProgressViewModel = viewModel(factory = ProgressViewModelFactory(container))
    val progress by progressViewModel.uiState.collectAsStateWithLifecycle()
    val records = progress.records
    val profile = progress.profile

    val sortedDesc = records.sortedByDescending { it.record.timestamp }
    val latest = sortedDesc.firstOrNull()
    var customBaselineId by remember { mutableLongStateOf(-1L) }

    val baseline = when {
        customBaselineId >= 0 -> records.firstOrNull { it.record.id == customBaselineId }
        profile.compareBaseline == CompareBaseline.FIRST -> records.minByOrNull { it.record.timestamp }
        else -> sortedDesc.getOrNull(1)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text("TapeLog", style = tabularBody, color = TapeText, modifier = Modifier.padding(bottom = 2.dp))
                    Text("Bitácora personal de progreso", color = TapeTextMuted, style = tabularBody)
                }
            }
        }

        if (latest == null) {
            item {
                EmptyState("Aún no hay registros.\nCrea el primero para registrar peso, medidas, fuerza y fotos.")
            }
        } else {
            val latestRec = latest.record
            val height = latestRec.heightCm ?: profile.heightCm
            val pgc = latestRec.effectivePgc
            val comp = if (latestRec.weightKg != null && pgc != null && height != null)
                BodyComposition.compute(latestRec.weightKg, pgc, height) else null
            val latestPhotos = latest.photos

            item {
                SectionCard(title = "Último registro · ${Format.date(latestRec.timestamp)}") {
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp), modifier = Modifier.fillMaxWidth()) {
                        StatBlock("Peso", Format.num(latestRec.weightKg), "kg", Modifier.weight(1f), accent = true)
                        StatBlock("% PGC", Format.percent(pgc), "", Modifier.weight(1f))
                        StatBlock("FFM", if (comp != null) Format.num(comp.ffmKg) else "--", "kg", Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        StatBlock("Grasa", if (comp != null) Format.num(comp.fatMassKg) else "--", "kg")
                        StatBlock("FFMI bruto", if (comp != null) Format.num(comp.ffmiRaw) else "--", "")
                        StatBlock("FFMI norm.", if (comp != null) Format.num(comp.ffmiNormalized) else "--", "")
                    }
                    if (latestRec.note.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text("Nota: ${latestRec.note}", color = TapeTextMuted, style = tabularBody)
                    }
                }
            }

            item {
                val oldest = records.minByOrNull { it.record.timestamp }?.record
                val trackingDays = oldest?.let { ((latestRec.timestamp - it.timestamp).coerceAtLeast(0L) / 86_400_000L) }
                val weightChange = if (baseline?.record?.weightKg != null && latestRec.weightKg != null) {
                    latestRec.weightKg!! - baseline.record.weightKg!!
                } else null
                SectionCard(title = "Resumen general") {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        StatBlock("Registros", records.size.toString(), "", Modifier.weight(1f), accent = true)
                        StatBlock("Seguimiento", trackingDays?.let { "${it}d" } ?: "--", "", Modifier.weight(1f))
                        StatBlock("Cambio peso", Format.signed(weightChange, 1, "kg"), "", Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (oldest != null) "Desde ${Format.date(oldest.timestamp)} · referencia: ${baseline?.let { Format.date(it.record.timestamp) } ?: "sin referencia"}"
                        else "Aún no hay suficiente historial.",
                        color = TapeTextMuted,
                        style = tabularBody,
                    )
                }
            }

            item {
                SectionCard(title = "Comparativa de deltas") {
                    BaselineChips(
                        records = records,
                        baseline = baseline,
                        customBaselineId = customBaselineId,
                        onPickCustom = { customBaselineId = it },
                        onClearCustom = { customBaselineId = -1L },
                    )
                    Spacer(Modifier.height(8.dp))
                    val measureRows = Deltas.measures(baseline?.record, latestRec)
                        .filter { it.current != null || it.previous != null }
                    measureRows.forEach { row -> DeltaLine(row) }

                    val unit = profile.preferredUnit
                    val liftRows = Lift.entries.mapNotNull { lift ->
                        val prev = liftValue(baseline?.record, lift)?.fromKg(unit)
                        val curr = liftValue(latestRec, lift)?.fromKg(unit)
                        if (prev == null && curr == null) null
                        else DeltaRow(lift.label, prev, curr, unit.label)
                    }
                    if (liftRows.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text("Básicos (1RM)", color = com.tapelog.app.core.TapeYellow, style = tabularBody)
                        liftRows.forEach { row -> DeltaLine(row) }
                        val totCurr = Deltas.totalSbdKg(latestRec)?.fromKg(unit)
                        val totPrev = Deltas.totalSbdKg(baseline?.record)?.fromKg(unit)
                        if (totCurr != null) {
                            DeltaLine(DeltaRow("SBD total", totPrev, totCurr, unit.label))
                        }
                    }
                }
            }

            if (latestPhotos.isNotEmpty()) {
                item {
                    SectionCard(title = "Fotos recientes") {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            latestPhotos.take(6).forEach { photo ->
                                PhotoThumb(
                                    filePath = photo.relativePath,
                                    onClick = { onOpenPhoto(photo.id) },
                                    modifier = Modifier.size(72.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            PrimaryButton(text = "+ Nuevo registro", onClick = onNewRecord)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RowButton(text = "Historial", onClick = onOpenHistory, modifier = Modifier.weight(1f))
                RowButton(text = "Comparativa", onClick = onOpenCompare, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RowButton(text = "FFMI", onClick = { onOpenCalc(Routes.CALC_FFMI) }, modifier = Modifier.weight(1f))
                RowButton(text = "Calorías", onClick = { onOpenCalc(Routes.CALC_CALORIES) }, modifier = Modifier.weight(1f))
                RowButton(text = "1RM", onClick = { onOpenCalc(Routes.CALC_ONERM) }, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RowButton(text = "Discos / Descanso", onClick = { onOpenCalc(Routes.CALC_PLATES) }, modifier = Modifier.weight(1f))
                RowButton(text = "Comparar fotos", onClick = { onOpenCalc(Routes.CALC_PHOTOS) }, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

private fun liftValue(r: com.tapelog.app.data.local.MeasurementRecordEntity?, lift: Lift): Double? = when (lift) {
    Lift.SQUAT -> r?.squat1rmKg
    Lift.BENCH -> r?.bench1rmKg
    Lift.DEADLIFT -> r?.deadlift1rmKg
}

@Composable
private fun DeltaLine(row: DeltaRow) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(row.label, color = TapeTextMuted, style = tabularBody, modifier = Modifier.weight(1f))
        Text(
            "${Format.num(row.previous)} → ${Format.num(row.current)}",
            color = TapeText,
            style = tabularBody,
            modifier = Modifier.padding(end = 14.dp),
        )
        DeltaText(abs = row.absDiff, pct = row.pctDiff, unit = row.unit)
    }
}

@Composable
private fun BaselineChips(
    records: List<RecordWithPhotos>,
    baseline: RecordWithPhotos?,
    customBaselineId: Long,
    onPickCustom: (Long) -> Unit,
    onClearCustom: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        FilterChip(selected = customBaselineId < 0, onClick = onClearCustom, label = { Text("Anterior / inicio") })
        FilterChip(selected = customBaselineId >= 0, onClick = { menuOpen = true }, label = { Text("Elegir fecha") })
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            records.sortedByDescending { it.record.timestamp }.forEach { rwp ->
                DropdownMenuItem(
                    text = { Text(Format.date(rwp.record.timestamp)) },
                    onClick = { onPickCustom(rwp.record.id); menuOpen = false },
                )
            }
        }
    }
    if (baseline != null) {
        Text("Referencia: ${Format.date(baseline.record.timestamp)}", color = TapeTextMuted, style = tabularBody)
    }
}
