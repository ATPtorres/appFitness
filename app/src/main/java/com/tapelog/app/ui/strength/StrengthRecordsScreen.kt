package com.tapelog.app.ui.strength

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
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
import com.tapelog.app.data.local.StrengthRecordEntity
import com.tapelog.app.domain.PrEntry
import com.tapelog.app.domain.SeriesPoint
import com.tapelog.app.domain.StrengthStats
import com.tapelog.app.domain.model.Lift
import com.tapelog.app.ui.common.EmptyState
import com.tapelog.app.ui.common.LineChart
import com.tapelog.app.ui.common.PrimaryButton
import com.tapelog.app.ui.common.ScreenScaffold
import com.tapelog.app.ui.common.SectionCard
import com.tapelog.app.ui.common.StatusChip
import com.tapelog.app.ui.common.TapeChip

private enum class StrengthChart(val label: String) {
    BENCH("Banca"),
    SQUAT("Sentadilla"),
    DEADLIFT("Peso muerto"),
    TOTAL("SBD total"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StrengthRecordsScreen(
    onBack: () -> Unit,
    onCreate: () -> Unit,
    onEdit: (Long) -> Unit,
) {
    val context = LocalContext.current
    val container = remember { (context.applicationContext as TapelogApp).container }
    val vm: StrengthViewModel = viewModel(factory = StrengthViewModelFactory(container.strengthRepository))
    val state by vm.state.collectAsStateWithLifecycle()
    val records = state.records
    val prs = remember(records) { StrengthStats.personalRecords(records) }
    val prIds = remember(records) { StrengthStats.prRecordIds(records) }
    val latest = records.maxByOrNull { it.timestamp }
    var chart by remember { mutableStateOf(StrengthChart.BENCH) }
    var pendingDelete by remember { mutableStateOf<StrengthRecordEntity?>(null) }

    val chartPoints: List<SeriesPoint> = remember(records, chart) {
        when (chart) {
            StrengthChart.BENCH -> StrengthStats.series(records, Lift.BENCH)
            StrengthChart.SQUAT -> StrengthStats.series(records, Lift.SQUAT)
            StrengthChart.DEADLIFT -> StrengthStats.series(records, Lift.DEADLIFT)
            StrengthChart.TOTAL -> StrengthStats.totalSeries(records)
        }
    }

    ScreenScaffold(title = "Strength Records", onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SectionCard(title = "Personal Records") {
                    Text(
                        "Récords actuales de tus básicos, separados de los Body Records.",
                        color = TapeTextMuted,
                        style = TapeType.Body,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        PrTile("Banca", prs.bench, Modifier.weight(1f))
                        PrTile("Sentadilla", prs.squat, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        PrTile("Peso muerto", prs.deadlift, Modifier.weight(1f))
                        PrTile("SBD total", prs.total, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(14.dp))
                    PrimaryButton("Añadir registro de fuerza", onCreate)
                    if (state.error != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(state.error!!, color = TapeRed, style = TapeType.Body)
                    }
                }
            }
            item {
                SectionCard(title = "Evolución de PRs") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        StrengthChart.entries.forEach { option ->
                            TapeChip(
                                label = option.label,
                                selected = chart == option,
                                onClick = { chart = option },
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    LineChart(points = chartPoints, color = TapeGreen, unit = "kg", height = 180.dp)
                }
            }
            if (records.isEmpty()) {
                item { EmptyState("Todavía no hay registros de fuerza.") }
            } else {
                item { Text("Historial", color = TapeYellow, style = TapeType.SectionTitle) }
                items(records, key = { it.id }) { record ->
                    StrengthRecordCard(
                        record = record,
                        isPrRecord = record.id in prIds,
                        isLatestPr = latest?.id == record.id && StrengthStats.newPrLifts(records, record).isNotEmpty(),
                        onEdit = { onEdit(record.id) },
                        onDelete = { pendingDelete = record },
                    )
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    pendingDelete?.let { record ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("¿Eliminar registro de fuerza?") },
            text = { Text("Se borrará el registro del ${Format.dateTime(record.timestamp)}. No se puede deshacer.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.delete(record)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = TapeRed),
                ) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun PrTile(label: String, entry: PrEntry, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = TapeCard),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, TapeOutline),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.EmojiEvents, null, tint = TapeYellow, modifier = Modifier.size(14.dp))
                Spacer(Modifier.size(6.dp))
                Text(label, color = TapeTextMuted, style = TapeType.CaptionStrong)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                entry.valueKg?.let { "${Format.num(it)} kg" } ?: "--",
                color = if (entry.valueKg != null) TapeText else TapeTextMuted,
                style = TapeType.MetricSmall,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                entry.achievedAt?.let { Format.date(it) } ?: "Sin registro",
                color = TapeTextMuted,
                style = TapeType.Caption,
            )
        }
    }
}

@Composable
private fun StrengthRecordCard(
    record: StrengthRecordEntity,
    isPrRecord: Boolean,
    isLatestPr: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    SectionCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                if (isPrRecord) {
                    Icon(Icons.Default.EmojiEvents, "Récord personal", tint = TapeYellow, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                }
                Text(
                    Format.dateTime(record.timestamp),
                    color = if (isPrRecord) TapeGreen else TapeText,
                    style = TapeType.BodyStrong,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isLatestPr) {
                Spacer(Modifier.size(8.dp))
                StatusChip("NUEVO PR", TapeGreen)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            StrengthValue("Banca", record.bench1rmKg, Modifier.weight(1f))
            StrengthValue("Sentadilla", record.squat1rmKg, Modifier.weight(1f))
            StrengthValue("Peso muerto", record.deadlift1rmKg, Modifier.weight(1f))
        }
        StrengthStats.sbdTotalKg(record)?.let { total ->
            Spacer(Modifier.height(8.dp))
            Text("SBD total: ${Format.num(total)} kg", color = TapeTextMuted, style = TapeType.Numeric)
        }
        if (record.note.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(record.note, color = TapeTextMuted, style = TapeType.Body)
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(
                onClick = onEdit,
                colors = ButtonDefaults.textButtonColors(contentColor = TapeYellow),
            ) { Text("Editar") }
            TextButton(
                onClick = onDelete,
                colors = ButtonDefaults.textButtonColors(contentColor = TapeRed),
            ) { Text("Eliminar") }
        }
    }
}

@Composable
private fun StrengthValue(label: String, value: Double?, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, color = TapeTextMuted, style = TapeType.Caption)
        Spacer(Modifier.height(2.dp))
        Text(
            value?.let { "${Format.num(it)} kg" } ?: "--",
            color = if (value != null) TapeText else TapeTextMuted,
            style = TapeType.MetricSmall,
        )
    }
}
