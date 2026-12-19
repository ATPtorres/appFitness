package com.tapelog.app.ui.calc

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tapelog.app.TapelogApp
import com.tapelog.app.core.Format
import com.tapelog.app.core.TapeOutline
import com.tapelog.app.core.TapeSurface
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextSecondary
import com.tapelog.app.core.TapeType
import com.tapelog.app.core.TapeYellow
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
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SectionCard(title = "Ritmo de progreso entre dos fechas") {
                    Box(Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(TapeSurface)
                                .border(1.dp, TapeOutline, RoundedCornerShape(12.dp))
                                .clickable { metricMenu = true }
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "Métrica: ${metric.label}",
                                color = TapeText,
                                style = TapeType.BodyStrong,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = TapeTextSecondary)
                        }
                        DropdownMenu(expanded = metricMenu, onDismissRequest = { metricMenu = false }) {
                            Metric.entries.forEach { m ->
                                DropdownMenuItem(
                                    text = { Text(m.label, style = TapeType.Body) },
                                    onClick = { metric = m; metricMenu = false },
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Registro A", color = TapeTextSecondary, style = TapeType.Body, modifier = Modifier.weight(1f))
                        Text(a?.let { Format.date(it.timestamp) } ?: "--", color = TapeText, style = TapeType.Numeric)
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Registro B", color = TapeTextSecondary, style = TapeType.Body, modifier = Modifier.weight(1f))
                        Text(b?.let { Format.date(it.timestamp) } ?: "--", color = TapeText, style = TapeType.Numeric)
                    }
                    RecordPicker(sorted, idA) { idA = it }
                    RecordPicker(sorted, idB) { idB = it }
                    Spacer(Modifier.height(10.dp))
                    if (rate != null) {
                        Surface(
                            color = TapeSurface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, TapeOutline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "Cambio total: ${Format.signed(rate.changeTotal, 2, metric.unit)}",
                                    color = TapeText,
                                    style = TapeType.BodyStrong,
                                )
                                Text(
                                    "Días transcurridos: ${rate.daysBetween}",
                                    color = TapeTextSecondary,
                                    style = TapeType.Caption,
                                )
                                Text(
                                    "Promedio por semana: ${Format.signed(rate.perWeek, 2, metric.unit + "/sem")}",
                                    color = TapeYellow,
                                    style = TapeType.MetricSmall,
                                )
                                Text(
                                    "Promedio por día: ${Format.signed(rate.perDay, 2, metric.unit + "/día")}",
                                    color = TapeTextSecondary,
                                    style = TapeType.Caption,
                                )
                            }
                        }
                    } else {
                        Text(
                            "Selecciona dos registros con la métrica disponible.",
                            color = TapeTextSecondary,
                            style = TapeType.Body,
                        )
                    }
                }
            }
            item {
                SectionCard(title = "Índices del último registro") {
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Cintura / cadera (WHR)", color = TapeTextSecondary, style = TapeType.Body, modifier = Modifier.weight(1f))
                        Text(Format.num(whr, 2), color = TapeYellow, style = TapeType.MetricSmall)
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Cintura / estatura (WHtR)", color = TapeTextSecondary, style = TapeType.Body, modifier = Modifier.weight(1f))
                        Text(Format.num(whtr, 2), color = TapeYellow, style = TapeType.MetricSmall)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Referencia WHtR: <0.50 bajo riesgo · 0.50–0.59 elevado · ≥0.60 alto (orientativo).",
                        color = TapeTextSecondary,
                        style = TapeType.Caption,
                    )
                }
            }
        }
    }
}

@Composable
private fun RecordPicker(records: List<com.tapelog.app.data.local.RecordWithPhotos>, selectedId: Long, onPick: (Long) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth().padding(top = 6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(TapeSurface)
                .border(1.dp, TapeOutline, RoundedCornerShape(12.dp))
                .clickable { open = true }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                records.firstOrNull { it.record.id == selectedId }?.let { Format.dateTime(it.record.timestamp) } ?: "Elegir fecha",
                color = TapeText,
                style = TapeType.Numeric,
                modifier = Modifier.weight(1f),
            )
            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = TapeTextSecondary)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            records.sortedByDescending { it.record.timestamp }.forEach { rwp ->
                DropdownMenuItem(
                    text = { Text(Format.dateTime(rwp.record.timestamp), style = TapeType.Body) },
                    onClick = { onPick(rwp.record.id); open = false },
                )
            }
        }
    }
}
