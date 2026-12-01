package com.tapelog.app.ui.history

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tapelog.app.TapelogApp
import com.tapelog.app.core.Format
import com.tapelog.app.core.TapeBlue
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.core.TapeYellow
import com.tapelog.app.core.tabularBody
import com.tapelog.app.data.local.RecordWithPhotos
import com.tapelog.app.data.local.MeasurementRecordEntity
import com.tapelog.app.domain.calc.Deltas
import com.tapelog.app.ui.common.EmptyState
import com.tapelog.app.ui.common.PhotoThumb
import com.tapelog.app.ui.common.SectionCard
import com.tapelog.app.ui.progress.ProgressViewModel
import com.tapelog.app.ui.progress.ProgressViewModelFactory

@Composable
fun HistoryScreen(
    onOpenDetail: (Long) -> Unit,
    onOpenPhoto: (Long) -> Unit,
) {
    val context = LocalContext.current
    val container = remember { (context.applicationContext as TapelogApp).container }
    val progressViewModel: ProgressViewModel = viewModel(factory = ProgressViewModelFactory(container))
    val progress by progressViewModel.uiState.collectAsStateWithLifecycle()
    val records = progress.records

    var metric by remember { mutableStateOf(HistoryMetric.WEIGHT) }
    var rangeDays by remember { mutableStateOf<Int?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionCard(title = "Evolución · ${metric.label}") {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HistoryMetric.entries.forEach { option ->
                        FilterChip(selected = metric == option, onClick = { metric = option }, label = { Text(option.label) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(30, 90, 365).forEach { days ->
                        FilterChip(selected = rangeDays == days, onClick = { rangeDays = days }, label = { Text("${days}d") })
                    }
                    FilterChip(selected = rangeDays == null, onClick = { rangeDays = null }, label = { Text("Todo") })
                }
                Spacer(Modifier.height(8.dp))
                HistoryChart(records, metric, rangeDays)
            }
        }
        if (records.isEmpty()) {
            item { EmptyState("Sin registros todavía.") }
        } else {
            items(records, key = { it.record.id }) { rwp ->
                RecordCard(rwp, onClick = { onOpenDetail(rwp.record.id) }, onPhoto = { onOpenPhoto(it) })
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun RecordCard(rwp: RecordWithPhotos, onClick: () -> Unit, onPhoto: (Long) -> Unit) {
    val r = rwp.record
    SectionCard(modifier = Modifier.clickable(onClick = onClick)) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(Format.dateTime(r.timestamp), color = TapeYellow, style = tabularBody)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Peso ${Format.num(r.weightKg)} kg", color = TapeText, style = tabularBody)
                    Text("PGC ${Format.percent(r.effectivePgc)}", color = TapeText, style = tabularBody)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Cintura ${Format.num(r.waistCm)} cm", color = TapeTextMuted, style = tabularBody)
                    Text("Cuello ${Format.num(r.neckCm)} cm", color = TapeTextMuted, style = tabularBody)
                }
                val lifts = listOfNotNull(
                    r.squat1rmKg?.let { "SQ ${Format.num(it)}" },
                    r.bench1rmKg?.let { "BP ${Format.num(it)}" },
                    r.deadlift1rmKg?.let { "DL ${Format.num(it)}" },
                )
                if (lifts.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(lifts.joinToString("  ·  "), color = TapeTextMuted, style = tabularBody)
                }
            }
        }
        if (rwp.photos.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rwp.photos.take(5).forEach { p ->
                    PhotoThumb(filePath = p.relativePath, onClick = { onPhoto(p.id) }, modifier = Modifier.size(64.dp))
                }
            }
        }
    }
}

private enum class HistoryMetric(
    val label: String,
    val unit: String,
    val value: (MeasurementRecordEntity) -> Double?,
) {
    WEIGHT("Peso", "kg", { it.weightKg }),
    WAIST("Cintura", "cm", { it.waistCm }),
    BODY_FAT("Grasa", "%", { it.effectivePgc }),
    SBD("SBD", "kg", { Deltas.totalSbdKg(it) }),
}

@Composable
private fun HistoryChart(records: List<RecordWithPhotos>, metric: HistoryMetric, rangeDays: Int?) {
    val now = System.currentTimeMillis()
    val cutoff = rangeDays?.let { now - it * 86_400_000L }
    val points = records.asSequence()
        .map { it.record }
        .filter { cutoff == null || it.timestamp >= cutoff }
        .mapNotNull { record -> metric.value(record)?.takeIf { it.isFinite() }?.let { record.timestamp to it } }
        .sortedBy { it.first }
        .toList()

    if (points.isEmpty()) {
        Text("No hay datos de ${metric.label.lowercase()} en este período.", color = TapeTextMuted, style = tabularBody)
        return
    }
    val values = points.map { it.second }
    val minValue = values.minOrNull() ?: 0.0
    val maxValue = values.maxOrNull() ?: 0.0
    val first = points.first().second
    val last = points.last().second
    val delta = last - first

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Column {
            Text("Último", color = TapeTextMuted, style = tabularBody)
            Text("${Format.num(last)} ${metric.unit}", color = TapeYellow, style = tabularBody)
        }
        Column {
            Text("Cambio en el período", color = TapeTextMuted, style = tabularBody)
            Text(Format.signed(delta, 1, metric.unit), color = if (delta == 0.0) TapeTextMuted else TapeText, style = tabularBody)
        }
        Column {
            Text("Registros", color = TapeTextMuted, style = tabularBody)
            Text(points.size.toString(), color = TapeText, style = tabularBody)
        }
    }
    if (points.size >= 2) {
        Canvas(Modifier.fillMaxWidth().height(170.dp).padding(top = 8.dp)) {
            val pad = 12f
            val stepX = (size.width - pad * 2) / (points.size - 1)
            val range = (maxValue - minValue).takeIf { it > 0.0001 } ?: 1.0
            fun yOf(value: Double): Float {
                val normalized = ((value - minValue) / range).toFloat()
                return size.height - pad - normalized * (size.height - pad * 2)
            }
            val path = Path()
            points.forEachIndexed { index, point ->
                val x = pad + index * stepX
                val y = yOf(point.second)
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, color = TapeBlue, style = Stroke(width = 4f))
            points.forEachIndexed { index, point ->
                drawCircle(color = TapeYellow, radius = 5f, center = Offset(pad + index * stepX, yOf(point.second)))
            }
        }
    } else {
        Text("Añade otro registro para ver la tendencia.", color = TapeTextMuted, style = tabularBody)
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Mín ${Format.num(minValue)} ${metric.unit}", color = TapeTextMuted, style = tabularBody)
        Text("Máx ${Format.num(maxValue)} ${metric.unit}", color = TapeTextMuted, style = tabularBody)
    }
}
