package com.tapelog.app.ui.calc

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tapelog.app.TapelogApp
import com.tapelog.app.core.Format
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.core.tabularBody
import com.tapelog.app.domain.calc.Indices
import com.tapelog.app.ui.common.ScreenScaffold
import com.tapelog.app.ui.common.SectionCard

private enum class Metric(val label: String, val unit: String, val selector: (com.tapelog.app.data.local.MeasurementRecordEntity) -> Double?) {
    PESO("Peso corporal", "kg", { it.weightKg }),
    CINTURA("Cintura", "cm", { it.waistCm }),
    PGC("% grasa (Marina/manual)", "%", { it.effectivePgc });
}

@Composable
fun MiscCalcScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val container = remember { (context.applicationContext as TapelogApp).container }
    val records by container.repository.records.collectAsStateWithLifecycle(emptyList())
    val sorted = records.sortedBy { it.record.timestamp }

    var idA by remember { mutableLongStateOf(sorted.firstOrNull()?.record?.id ?: -1L) }
    var idB by remember { mutableLongStateOf(sorted.lastOrNull()?.record?.id ?: -1L) }
    LaunchedEffect(records) {
        val ids = sorted.map { it.record.id }.toSet()
        if (idA !in ids) idA = sorted.firstOrNull()?.record?.id ?: -1L
        if (idB !in ids) idB = sorted.lastOrNull()?.record?.id ?: -1L
    }

    var metric by remember { mutableStateOf(Metric.PESO) }
    var metricMenu by remember { mutableStateOf(false) }

    val a = records.firstOrNull { it.record.id == idA }?.record
    val b = records.firstOrNull { it.record.id == idB }?.record
    val rate = a?.let { first -> b?.let { second ->
        Indices.weeklyRate(first.timestamp, second.timestamp, metric.selector(first), metric.selector(second))
    } }

    val latest = sorted.lastOrNull()?.record
    val whr = Indices.whr(latest?.waistCm, latest?.hipsCm)
    val whtr = Indices.whtr(latest?.waistCm, latest?.heightCm)

    ScreenScaffold(title = "Ritmo e índices rápidos", onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SectionCard(title = "Ritmo de progreso entre dos fechas") {
                    TextButton(onClick = { metricMenu = true }) { Text("Métrica: ${metric.label}", color = TapeText) }
                    DropdownMenu(expanded = metricMenu, onDismissRequest = { metricMenu = false }) {
                        Metric.entries.forEach { m ->
                            DropdownMenuItem(text = { Text(m.label) }, onClick = { metric = m; metricMenu = false })
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Text("Registro A", color = TapeTextMuted, style = tabularBody, modifier = Modifier.weight(1f))
                        Text(a?.let { Format.date(it.timestamp) } ?: "--", color = TapeText, style = tabularBody)
                    }
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Text("Registro B", color = TapeTextMuted, style = tabularBody, modifier = Modifier.weight(1f))
                        Text(b?.let { Format.date(it.timestamp) } ?: "--", color = TapeText, style = tabularBody)
                    }
                    RecordPicker(sorted, idA) { idA = it }
                    RecordPicker(sorted, idB) { idB = it }
                    Spacer(Modifier.height(8.dp))
                    if (rate != null) {
                        Text("Cambio total: ${Format.signed(rate.changeTotal, 2, metric.unit)}", color = TapeText, style = tabularBody)
                        Text("Días transcurridos: ${rate.daysBetween}", color = TapeTextMuted, style = tabularBody)
                        Text("Promedio por semana: ${Format.signed(rate.perWeek, 2, metric.unit + "/sem")}", color = TapeText, style = tabularBody)
                        Text("Promedio por día: ${Format.signed(rate.perDay, 2, metric.unit + "/día")}", color = TapeTextMuted, style = tabularBody)
                    } else Text("Selecciona dos registros con la métrica disponible.", color = TapeTextMuted, style = tabularBody)
                }
            }
            item {
                SectionCard(title = "Índices del último registro") {
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Text("Cintura / cadera (WHR)", color = TapeTextMuted, style = tabularBody, modifier = Modifier.weight(1f))
                        Text(Format.num(whr, 2), color = TapeText, style = tabularBody)
                    }
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Text("Cintura / estatura (WHtR)", color = TapeTextMuted, style = tabularBody, modifier = Modifier.weight(1f))
                        Text(Format.num(whtr, 2), color = TapeText, style = tabularBody)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Referencia WHtR: <0.50 bajo riesgo · 0.50–0.59 elevado · ≥0.60 alto (orientativo).",
                        color = TapeTextMuted, style = tabularBody,
                    )
                }
            }
        }
    }
}

@Composable
private fun RecordPicker(records: List<com.tapelog.app.data.local.RecordWithPhotos>, selectedId: Long, onPick: (Long) -> Unit) {
    var open by remember { mutableStateOf(false) }
    TextButton(onClick = { open = true }) {
        Text(records.firstOrNull { it.record.id == selectedId }?.let { Format.dateTime(it.record.timestamp) } ?: "Elegir fecha", color = TapeText)
    }
    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
        records.sortedByDescending { it.record.timestamp }.forEach { rwp ->
            DropdownMenuItem(text = { Text(Format.dateTime(rwp.record.timestamp)) }, onClick = { onPick(rwp.record.id); open = false })
        }
    }
}
