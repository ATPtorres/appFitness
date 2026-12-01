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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionCard(title = "Evolución de peso (kg)") {
                WeightChart(records)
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

@Composable
private fun WeightChart(records: List<RecordWithPhotos>) {
    val points = records.sortedBy { it.record.timestamp }.filter { it.record.weightKg != null }
    if (points.size < 2) {
        Text("Se necesitan al menos 2 registros con peso para graficar.", color = TapeTextMuted, style = tabularBody)
        return
    }
    val weights = points.map { it.record.weightKg!! }
    val maxW = weights.max()
    val minW = weights.min()
    Canvas(Modifier.fillMaxWidth().height(160.dp)) {
        val pad = 16f
        val stepX = (size.width - pad * 2) / (points.size - 1)
        fun yOf(v: Double): Float {
            val range = (maxW - minW).takeIf { it > 0.01 } ?: 1.0
            val ratio = (v - minW) / range
            return size.height - pad - (ratio * (size.height - pad * 2)).toFloat()
        }
        val path = Path()
        points.forEachIndexed { i, rwp ->
            val x = pad + i * stepX
            val y = yOf(rwp.record.weightKg!!)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color = TapeBlue, style = Stroke(width = 4f))
        points.forEachIndexed { i, rwp ->
            drawCircle(
                color = TapeYellow,
                radius = 6f,
                center = Offset(pad + i * stepX, yOf(rwp.record.weightKg!!)),
            )
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Mín ${Format.num(minW)} kg", color = TapeTextMuted, style = tabularBody)
        Text("Máx ${Format.num(maxW)} kg", color = TapeTextMuted, style = tabularBody)
    }
}
