package com.tapelog.app.ui.history

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tapelog.app.TapelogApp
import com.tapelog.app.core.Format
import com.tapelog.app.core.TapeGreen
import com.tapelog.app.core.TapeOutline
import com.tapelog.app.core.TapeRed
import com.tapelog.app.core.TapeSurface
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.core.TapeTextSecondary
import com.tapelog.app.core.TapeType
import com.tapelog.app.core.TapeYellow
import com.tapelog.app.data.local.RecordWithPhotos
import com.tapelog.app.data.local.MeasurementRecordEntity
import com.tapelog.app.ui.common.EmptyState
import com.tapelog.app.ui.common.PhotoThumb
import com.tapelog.app.ui.common.SectionCard
import com.tapelog.app.ui.common.TapeChip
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
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionCard(title = "Evolución · ${metric.label}") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HistoryMetric.entries.forEach { option ->
                        TapeChip(
                            label = option.label,
                            selected = metric == option,
                            onClick = { metric = option },
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30, 90, 365).forEach { days ->
                        TapeChip(
                            label = "${days}d",
                            selected = rangeDays == days,
                            onClick = { rangeDays = days },
                        )
                    }
                    TapeChip(
                        label = "Todo",
                        selected = rangeDays == null,
                        onClick = { rangeDays = null },
                    )
                }
                Spacer(Modifier.height(12.dp))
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
        Column(Modifier.fillMaxWidth()) {
            Text(
                Format.dateTime(r.timestamp),
                color = TapeYellow,
                style = TapeType.CaptionStrong,
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Peso ${Format.num(r.weightKg)} kg", color = TapeText, style = TapeType.Numeric)
                Text("PGC ${Format.percent(r.effectivePgc)}", color = TapeTextSecondary, style = TapeType.Numeric)
            }
            Spacer(Modifier.height(3.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Cintura ${Format.num(r.waistCm)} cm", color = TapeTextMuted, style = TapeType.Caption)
                Text("Cuello ${Format.num(r.neckCm)} cm", color = TapeTextMuted, style = TapeType.Caption)
            }
        }
        if (rwp.photos.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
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
        Text("No hay datos de ${metric.label.lowercase()} en este período.", color = TapeTextMuted, style = TapeType.Body)
        return
    }
    val values = points.map { it.second }
    val minValue = values.minOrNull() ?: 0.0
    val maxValue = values.maxOrNull() ?: 0.0
    val first = points.first().second
    val last = points.last().second
    val delta = last - first

    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text("Último", color = TapeTextMuted, style = TapeType.Overline)
            Spacer(Modifier.height(2.dp))
            Text("${Format.num(last)} ${metric.unit}", color = TapeYellow, style = TapeType.MetricSmall)
        }
        Column(Modifier.weight(1.4f)) {
            Text("Cambio en el período", color = TapeTextMuted, style = TapeType.Overline)
            Spacer(Modifier.height(2.dp))
            Text(
                Format.signed(delta, 1, metric.unit),
                color = when {
                    delta > 0.0 -> TapeGreen
                    delta < 0.0 -> TapeRed
                    else -> TapeTextMuted
                },
                style = TapeType.MetricSmall,
            )
        }
        Column(Modifier.weight(0.7f)) {
            Text("Registros", color = TapeTextMuted, style = TapeType.Overline)
            Spacer(Modifier.height(2.dp))
            Text(points.size.toString(), color = TapeText, style = TapeType.MetricSmall)
        }
    }
    if (points.size >= 2) {
        Box(
            modifier = Modifier
                .padding(top = 12.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(TapeSurface)
                .padding(horizontal = 4.dp, vertical = 8.dp),
        ) {
            Canvas(Modifier.fillMaxWidth().height(170.dp)) {
                val pad = 14f
                val stepX = (size.width - pad * 2) / (points.size - 1)
                val range = (maxValue - minValue).takeIf { it > 0.0001 } ?: 1.0
                fun yOf(value: Double): Float {
                    val normalized = ((value - minValue) / range).toFloat()
                    return size.height - pad - normalized * (size.height - pad * 2)
                }
                repeat(4) { index ->
                    val y = pad + (size.height - pad * 2) * index / 3f
                    drawLine(
                        color = TapeOutline.copy(alpha = 0.55f),
                        start = Offset(pad, y),
                        end = Offset(size.width - pad, y),
                        strokeWidth = 1f,
                    )
                }
                val path = Path()
                val areaPath = Path()
                points.forEachIndexed { index, point ->
                    val x = pad + index * stepX
                    val y = yOf(point.second)
                    if (index == 0) {
                        path.moveTo(x, y)
                        areaPath.moveTo(x, size.height - pad)
                        areaPath.lineTo(x, y)
                    } else {
                        path.lineTo(x, y)
                        areaPath.lineTo(x, y)
                    }
                }
                areaPath.lineTo(pad + (points.size - 1) * stepX, size.height - pad)
                areaPath.close()
                drawPath(areaPath, color = TapeYellow.copy(alpha = 0.10f))
                drawPath(path, color = TapeYellow, style = Stroke(width = 5f))
                points.forEachIndexed { index, point ->
                    val center = Offset(pad + index * stepX, yOf(point.second))
                    drawCircle(color = TapeYellow, radius = if (index == points.lastIndex) 7f else 5f, center = center)
                }
            }
        }
    } else {
        Spacer(Modifier.height(8.dp))
        Text("Añade otro registro para ver la tendencia.", color = TapeTextMuted, style = TapeType.Body)
    }
    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Mín ${Format.num(minValue)} ${metric.unit}", color = TapeTextMuted, style = TapeType.Caption)
        Text("Máx ${Format.num(maxValue)} ${metric.unit}", color = TapeTextMuted, style = TapeType.Caption)
    }
}
