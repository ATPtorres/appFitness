package com.tapelog.app.ui.strength

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tapelog.app.TapelogApp
import com.tapelog.app.core.Format
import com.tapelog.app.core.TapeGreen
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.core.TapeYellow
import com.tapelog.app.core.tabularBody
import com.tapelog.app.data.local.StrengthRecordEntity
import com.tapelog.app.ui.common.EmptyState
import com.tapelog.app.ui.common.NumField
import com.tapelog.app.ui.common.PrimaryButton
import com.tapelog.app.ui.common.ScreenScaffold
import com.tapelog.app.ui.common.SectionCard
import com.tapelog.app.ui.common.parseDouble
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope

@Composable
fun StrengthRecordsScreen(onBack: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val repository = remember { (context.applicationContext as TapelogApp).container.strengthRepository }
    val records by repository.records.collectAsStateWithLifecycle(emptyList())
    var showEditor by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val bestSquat = records.mapNotNull { it.squat1rmKg }.maxOrNull()
    val bestBench = records.mapNotNull { it.bench1rmKg }.maxOrNull()
    val bestDeadlift = records.mapNotNull { it.deadlift1rmKg }.maxOrNull()

    ScreenScaffold(title = "Strength Records", onBack = onBack) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                SectionCard(title = "Historial de PRs") {
                    Text("Registra tus básicos por separado de tus medidas corporales.", color = TapeTextMuted, style = tabularBody)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        BestStat("Banca", bestBench, Modifier.weight(1f))
                        BestStat("Sentadilla", bestSquat, Modifier.weight(1f))
                        BestStat("Peso muerto", bestDeadlift, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton("Añadir registro de fuerza", { showEditor = true })
                }
            }
            if (records.isEmpty()) {
                item { EmptyState("Todavía no hay registros de fuerza.") }
            } else {
                item { Text("Evolución", color = TapeYellow, style = tabularBody) }
                items(records, key = { it.id }) { record ->
                    StrengthRecordCard(record, bestSquat, bestBench, bestDeadlift, onDelete = { scope.launch { repository.delete(record) } })
                }
            }
        }
    }
    if (showEditor) {
        StrengthRecordDialog(
            onDismiss = { showEditor = false },
            onSave = { squat, bench, deadlift, note ->
                scope.launch {
                    repository.save(StrengthRecordEntity(squat1rmKg = squat, bench1rmKg = bench, deadlift1rmKg = deadlift, note = note.trim()))
                    showEditor = false
                }
            },
        )
    }
}

@Composable
private fun BestStat(label: String, value: Double?, modifier: Modifier) {
    Column(modifier) {
        Text(label, color = TapeTextMuted, fontSize = 11.sp)
        Text(value?.let { "${Format.num(it)} kg" } ?: "--", color = TapeYellow, style = tabularBody)
        Text("PR histórico", color = TapeTextMuted, fontSize = 10.sp)
    }
}

@Composable
private fun StrengthRecordCard(record: StrengthRecordEntity, squatBest: Double?, benchBest: Double?, deadliftBest: Double?, onDelete: () -> Unit) {
    SectionCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(Format.dateTime(record.timestamp), color = TapeYellow, style = tabularBody)
            TextButton(onClick = onDelete) { Text("Eliminar") }
        }
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            StrengthValue("Banca", record.bench1rmKg, benchBest, Modifier.weight(1f))
            StrengthValue("Sentadilla", record.squat1rmKg, squatBest, Modifier.weight(1f))
            StrengthValue("Peso muerto", record.deadlift1rmKg, deadliftBest, Modifier.weight(1f))
        }
        if (record.note.isNotBlank()) { Spacer(Modifier.height(8.dp)); Text(record.note, color = TapeTextMuted, style = tabularBody) }
    }
}

@Composable
private fun StrengthValue(label: String, value: Double?, best: Double?, modifier: Modifier) {
    Column(modifier) {
        Text(label, color = TapeTextMuted, fontSize = 11.sp)
        Text(value?.let { "${Format.num(it)} kg" } ?: "--", color = if (value != null && value == best) TapeGreen else TapeText, style = tabularBody)
        if (value != null && value == best) Text("PR", color = TapeGreen, fontSize = 10.sp)
    }
}

@Composable
private fun StrengthRecordDialog(onDismiss: () -> Unit, onSave: (Double?, Double?, Double?, String) -> Unit) {
    var squat by remember { mutableStateOf("") }
    var bench by remember { mutableStateOf("") }
    var deadlift by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nuevo Strength Record") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Puedes registrar uno o varios básicos.", color = TapeTextMuted, style = tabularBody)
                NumField("Banca (kg)", bench, { bench = it }, modifier = Modifier.fillMaxWidth())
                NumField("Sentadilla (kg)", squat, { squat = it }, modifier = Modifier.fillMaxWidth())
                NumField("Peso muerto (kg)", deadlift, { deadlift = it }, modifier = Modifier.fillMaxWidth())
                NumField("Nota", note, { note = it }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(squat.parseDouble(), bench.parseDouble(), deadlift.parseDouble(), note) }, enabled = listOf(squat, bench, deadlift).any { it.parseDouble() != null }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

