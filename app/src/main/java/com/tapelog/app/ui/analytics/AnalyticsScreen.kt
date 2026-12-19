package com.tapelog.app.ui.analytics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tapelog.app.TapelogApp
import com.tapelog.app.core.Format
import com.tapelog.app.core.TapeSurface
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.core.TapeType
import com.tapelog.app.core.TapeYellow
import com.tapelog.app.domain.ProgressAnalytics
import com.tapelog.app.domain.ProgressMetric
import com.tapelog.app.domain.ProgressRange
import com.tapelog.app.domain.SeriesPoint
import com.tapelog.app.domain.SeriesSummary
import com.tapelog.app.ui.common.LineChart
import com.tapelog.app.ui.common.RowButton
import com.tapelog.app.ui.common.ScreenScaffold
import com.tapelog.app.ui.common.SectionCard
import com.tapelog.app.ui.common.TapeChip
import com.tapelog.app.ui.progress.ProgressViewModel
import com.tapelog.app.ui.progress.ProgressViewModelFactory

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalyticsScreen(initialMetric: ProgressMetric = ProgressMetric.WEIGHT, onBack: () -> Unit) {
    val context = LocalContext.current
    val container = remember { (context.applicationContext as TapelogApp).container }
    val vm: ProgressViewModel = viewModel(factory = ProgressViewModelFactory(container))
    val state by vm.uiState.collectAsStateWithLifecycle()

    var metric by remember(initialMetric) { mutableStateOf(initialMetric) }
    var range by remember { mutableStateOf(ProgressRange.D90) }

    val points: List<SeriesPoint> = remember(metric, range, state.records, state.strengthRecords, state.profile.heightCm) {
        if (metric.isStrength) {
            ProgressAnalytics.strengthSeries(state.strengthRecords, metric, range)
        } else {
            ProgressAnalytics.bodySeries(
                records = state.records.map { it.record },
                metric = metric,
                range = range,
                defaultHeightCm = state.profile.heightCm,
            )
        }
    }
    val summary = remember(points) { ProgressAnalytics.summarize(points) }

    ScreenScaffold(title = "Análisis de progreso", onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SectionCard(title = "Métrica") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ProgressMetric.entries.forEach { option ->
                            TapeChip(
                                label = option.label,
                                selected = metric == option,
                                onClick = { metric = option },
                            )
                        }
                    }
                }
            }
            item {
                SectionCard(title = "Período") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ProgressRange.entries.forEach { option ->
                            TapeChip(
                                label = option.label,
                                selected = range == option,
                                onClick = { range = option },
                            )
                        }
                    }
                }
            }
            item { SummaryCards(metric, summary, points) }
            item {
                SectionCard(title = "Evolución · ${metric.label}") {
                    LineChart(
                        points = points,
                        color = TapeYellow,
                        unit = metric.unit,
                        height = 210.dp,
                    )
                    if (metric.isStrength) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Los básicos provienen de Strength Records, separados de los Body Records.",
                            color = TapeTextMuted,
                            style = TapeType.Caption,
                        )
                    }
                    if (points.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.Bottom,
                        ) {
                            Text("${points.size} registros", color = TapeTextMuted, style = TapeType.Caption)
                            Text(
                                "Rango: ${Format.num(points.minOf { it.value })} – ${Format.num(points.maxOf { it.value })} ${metric.unit}",
                                color = TapeTextMuted,
                                style = TapeType.Caption,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
            item {
                RowButton(text = "Volver", onClick = onBack, modifier = Modifier.fillMaxWidth())
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun SummaryCards(metric: ProgressMetric, summary: SeriesSummary, points: List<SeriesPoint>) {
    SectionCard(title = "Resumen · ${metric.label}") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            SummaryStat("Valor actual", valueText(summary.current, metric.unit), Modifier.weight(1f), accent = true)
            SummaryStat("Valor inicial", valueText(summary.initial, metric.unit), Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            SummaryStat("Diferencia", signedText(summary.absChange, metric.unit), Modifier.weight(1f))
            SummaryStat("Diferencia %", signedText(summary.pctChange, "%", decimals = 2), Modifier.weight(1f))
        }
        if (points.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text(
                "Desde ${Format.date(points.first().timestamp)} hasta ${Format.date(points.last().timestamp)}",
                color = TapeTextMuted,
                style = TapeType.Caption,
            )
        } else {
            Spacer(Modifier.height(12.dp))
            Text("Sin registros en este período para ${metric.label.lowercase()}.", color = TapeTextMuted, style = TapeType.Caption)
        }
    }
}

@Composable
private fun SummaryStat(label: String, value: String, modifier: Modifier = Modifier, accent: Boolean = false) {
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(TapeSurface)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(label, color = TapeTextMuted, style = TapeType.Overline)
        Spacer(Modifier.height(4.dp))
        Text(
            value,
            color = if (accent) TapeYellow else TapeText,
            style = TapeType.MetricSmall,
        )
    }
}

private fun valueText(value: Double?, unit: String): String =
    if (value == null) "--" else if (unit.isBlank()) Format.num(value) else "${Format.num(value)} $unit"

private fun signedText(value: Double?, unit: String, decimals: Int = 1): String =
    if (value == null) "--" else if (unit.isBlank()) Format.signed(value, decimals) else Format.signed(value, decimals, unit)
