package com.tapelog.app.ui.recomp

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tapelog.app.TapelogApp
import com.tapelog.app.core.Format
import com.tapelog.app.core.TapeCard
import com.tapelog.app.core.TapeGreen
import com.tapelog.app.core.TapeOutline
import com.tapelog.app.core.TapeRed
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.core.TapeType
import com.tapelog.app.core.TapeYellow
import com.tapelog.app.data.local.MeasurementRecordEntity
import com.tapelog.app.domain.calc.BodySnapshot
import com.tapelog.app.domain.calc.RecompositionAnalyzer
import com.tapelog.app.domain.calc.RecompositionResult
import com.tapelog.app.ui.common.ScreenScaffold
import com.tapelog.app.ui.common.SectionCard
import com.tapelog.app.ui.progress.ProgressViewModel
import com.tapelog.app.ui.progress.ProgressViewModelFactory

private data class SnapshotRecord(val snapshot: BodySnapshot, val timestamp: Long)

@Composable
fun RecompositionScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val container = remember { (context.applicationContext as TapelogApp).container }
    val vm: ProgressViewModel = viewModel(factory = ProgressViewModelFactory(container))
    val state by vm.uiState.collectAsStateWithLifecycle()

    val snapshots: List<SnapshotRecord> = remember(state.records) {
        state.records
            .mapNotNull { rwp ->
                val record: MeasurementRecordEntity = rwp.record
                RecompositionAnalyzer.snapshot(record.weightKg, record.effectivePgc)
                    ?.let { SnapshotRecord(it, record.timestamp) }
            }
            .sortedBy { it.timestamp }
    }
    val start = snapshots.firstOrNull()
    val current = snapshots.lastOrNull()
    val result = if (snapshots.size >= 2) RecompositionAnalyzer.analyze(start?.snapshot, current?.snapshot) else null

    ScreenScaffold(title = "Analizador de recomposición", onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (result == null || start == null || current == null) {
                item {
                    SectionCard(title = "Faltan datos") {
                        Text(
                            "Necesitas al menos dos registros con peso y % de grasa. El % sale del método de la Marina o de un valor manual.",
                            color = TapeTextMuted,
                            style = TapeType.Body,
                        )
                    }
                }
            } else {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        SnapshotCard("INICIO", start, Modifier.weight(1f))
                        SnapshotCard("ACTUAL", current, Modifier.weight(1f))
                    }
                }
                item { ResultCard(result) }
                item {
                    SectionCard(title = "Cómo leerlo") {
                        Text(
                            "La recomposición corporal consiste en perder grasa mientras ganas o mantienes masa magra. " +
                                "Un déficit moderado, proteína suficiente y entrenamiento de fuerza favorecen este resultado. " +
                                "Las variaciones de una semana a otra pueden ser ruido de medición: compara tendencias.",
                            color = TapeTextMuted,
                            style = TapeType.Body,
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun SnapshotCard(title: String, record: SnapshotRecord, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = TapeCard),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, TapeOutline),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(title, color = TapeYellow, style = TapeType.Overline)
            Text(Format.date(record.timestamp), color = TapeTextMuted, style = TapeType.Caption)
            Spacer(Modifier.height(10.dp))
            MetricLine("Peso", "${Format.num(record.snapshot.weightKg)} kg")
            MetricLine("% grasa", "${Format.num(record.snapshot.bodyFatPct)} %")
            MetricLine("Masa grasa", "${Format.num(record.snapshot.fatMassKg)} kg")
            MetricLine("Masa magra", "${Format.num(record.snapshot.leanMassKg)} kg")
        }
    }
}

@Composable
private fun MetricLine(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = TapeTextMuted, style = TapeType.Caption, modifier = Modifier.weight(1f))
        Text(value, color = TapeText, style = TapeType.NumericSmall)
    }
}

@Composable
private fun ResultCard(result: RecompositionResult) {
    SectionCard(title = "Resultado") {
        Text(
            when {
                result.isRecomposition -> "Recomposición: grasa abajo y masa magra arriba."
                result.fatChangeKg < 0.0 && result.leanChangeKg < 0.0 -> "Pérdida de grasa y también algo de masa magra."
                result.fatChangeKg > 0.0 && result.leanChangeKg > 0.0 -> "Ganancia de peso con más grasa y más músculo."
                else -> "Cambios de composición entre el inicio y el último registro."
            },
            color = TapeText,
            style = TapeType.Body,
        )
        Spacer(Modifier.height(12.dp))
        ChangeRow("Grasa perdida", result.fatLostKg, improvement = true)
        ChangeRow("Grasa ganada", result.fatGainedKg, improvement = false)
        ChangeRow("Masa magra ganada", result.leanGainedKg, improvement = true)
        ChangeRow("Masa magra perdida", result.leanLostKg, improvement = false)
        if (result.fatLostKg == 0.0 && result.fatGainedKg == 0.0 && result.leanGainedKg == 0.0 && result.leanLostKg == 0.0) {
            Spacer(Modifier.height(8.dp))
            Text("Sin cambios medibles entre ambos registros.", color = TapeTextMuted, style = TapeType.Body)
        }
    }
}

@Composable
private fun ChangeRow(label: String, value: Double, improvement: Boolean) {
    val hasValue = value > 0.0001
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = TapeTextMuted, style = TapeType.Body, modifier = Modifier.weight(1f))
        Text(
            if (hasValue) "${Format.num(value)} kg" else "--",
            color = when {
                !hasValue -> TapeTextMuted
                improvement -> TapeGreen
                else -> TapeRed
            },
            style = TapeType.Numeric,
        )
    }
}
