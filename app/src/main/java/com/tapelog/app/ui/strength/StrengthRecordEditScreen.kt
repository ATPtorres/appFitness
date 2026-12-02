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
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tapelog.app.TapelogApp
import com.tapelog.app.core.Format
import com.tapelog.app.core.TapeRed
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.core.tabularBody
import com.tapelog.app.data.local.StrengthRecordEntity
import com.tapelog.app.ui.common.NumField
import com.tapelog.app.ui.common.PrimaryButton
import com.tapelog.app.ui.common.ScreenScaffold
import com.tapelog.app.ui.common.SectionCard
import com.tapelog.app.ui.common.parseDouble

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StrengthRecordEditScreen(
    recordId: Long,
    onSaved: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val container = remember { (context.applicationContext as TapelogApp).container }
    val vm: StrengthViewModel = viewModel(factory = StrengthViewModelFactory(container.strengthRepository))
    val state by vm.state.collectAsStateWithLifecycle()

    var timestamp by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var squat by remember { mutableStateOf("") }
    var bench by remember { mutableStateOf("") }
    var deadlift by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }

    LaunchedEffect(recordId) {
        vm.clearError()
        if (recordId > 0L) {
            vm.get(recordId)?.let { record ->
                timestamp = record.timestamp
                squat = record.squat1rmKg?.let { Format.num(it) } ?: ""
                bench = record.bench1rmKg?.let { Format.num(it) } ?: ""
                deadlift = record.deadlift1rmKg?.let { Format.num(it) } ?: ""
                note = record.note
            }
        }
    }

    ScreenScaffold(
        title = if (recordId > 0L) "Editar fuerza" else "Nuevo registro de fuerza",
        onBack = onBack,
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SectionCard(title = "Fecha y nota") {
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text(Format.dateTime(timestamp), style = tabularBody, color = TapeText, modifier = Modifier.weight(1f))
                        TextButton(onClick = { showDatePicker = true }) { Text("Cambiar fecha") }
                    }
                    Spacer(Modifier.height(6.dp))
                    NumField("Nota breve", note, { note = it }, modifier = Modifier.fillMaxWidth())
                }
            }
            item {
                SectionCard(title = "Básicos (1RM en kg)") {
                    Text(
                        "Registra uno o varios levantamientos. Los pesos se guardan en kg.",
                        color = TapeTextMuted,
                        style = tabularBody,
                    )
                    Spacer(Modifier.height(10.dp))
                    NumField("Press banca", bench, { bench = it }, unit = "kg", modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    NumField("Sentadilla", squat, { squat = it }, unit = "kg", modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    NumField("Peso muerto", deadlift, { deadlift = it }, unit = "kg", modifier = Modifier.fillMaxWidth())
                }
            }
            item {
                val message = localError.ifBlank { state.error ?: "" }
                if (message.isNotBlank()) {
                    Text(message, color = TapeRed, style = tabularBody)
                    Spacer(Modifier.height(8.dp))
                }
                PrimaryButton(
                    text = "Guardar registro",
                    onClick = {
                        localError = ""
                        val texts = listOf(squat, bench, deadlift)
                        if (texts.any { it.isNotBlank() && it.parseDouble() == null }) {
                            localError = "Corrige los campos numéricos antes de guardar."
                            return@PrimaryButton
                        }
                        val values = texts.map { it.parseDouble() }
                        if (values.all { it == null }) {
                            localError = "Registra al menos un básico."
                            return@PrimaryButton
                        }
                        if (values.filterNotNull().any { !it.isFinite() || it <= 0.0 || it > 1000.0 }) {
                            localError = "Los pesos deben estar entre 0 y 1000 kg."
                            return@PrimaryButton
                        }
                        if (note.length > 500) {
                            localError = "La nota no puede superar 500 caracteres."
                            return@PrimaryButton
                        }
                        vm.save(
                            StrengthRecordEntity(
                                id = recordId,
                                timestamp = timestamp,
                                squat1rmKg = squat.parseDouble(),
                                bench1rmKg = bench.parseDouble(),
                                deadlift1rmKg = deadlift.parseDouble(),
                                note = note.trim(),
                            ),
                            onSuccess = onSaved,
                        )
                    },
                )
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showDatePicker) {
        val dateState = rememberDatePickerState(initialSelectedDateMillis = timestamp)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dateState.selectedDateMillis?.let { timestamp = it }
                    showDatePicker = false
                }) { Text("Aceptar") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancelar") } },
        ) {
            DatePicker(state = dateState)
        }
    }
}
