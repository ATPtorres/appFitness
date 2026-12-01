package com.tapelog.app.ui.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.data.local.ExerciseEntity
import com.tapelog.app.data.local.WorkoutSetEntity
import com.tapelog.app.ui.common.ScreenScaffold
import com.tapelog.app.ui.common.SectionCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WorkoutsScreen(viewModel: WorkoutViewModel) {
    val state by viewModel.state.collectAsState()
    var showCreateExercise by remember { mutableStateOf(false) }
    var showAddExercise by remember { mutableStateOf(false) }

    ScreenScaffold(title = "Entrenamientos") { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.activeSession == null) {
                item {
                    SectionCard(title = "Entrenamiento") {
                        Text("Registra tus sesiones, ejercicios y series en un solo lugar.")
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = viewModel::startSession, modifier = Modifier.fillMaxWidth()) {
                            Text("Empezar nuevo entrenamiento")
                        }
                    }
                }
                item {
                    SectionCard(title = "Mis ejercicios") {
                        OutlinedButton(onClick = { showCreateExercise = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("Crear ejercicio")
                        }
                        if (state.exercises.isEmpty()) {
                            Text("Todavía no tienes ejercicios. Crea el primero para comenzar.", color = TapeTextMuted)
                        } else {
                            state.exercises.forEach { exercise ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(exercise.name)
                                        exercise.primaryMuscle?.takeIf { it.isNotBlank() }?.let {
                                            Text(it, color = TapeTextMuted)
                                        }
                                    }
                                    TextButton(onClick = { viewModel.archiveExercise(exercise) }) {
                                        Text("Archivar")
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    SectionCard(title = "Sesiones recientes") {
                        val recent = state.sessions.filter { it.status == "COMPLETED" }.take(5)
                        if (recent.isEmpty()) Text("Tus entrenamientos completados aparecerán aquí.", color = TapeTextMuted)
                        recent.forEach { session ->
                            Text(
                                SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.getDefault())
                                    .format(Date(session.startedAt))
                            )
                        }
                    }
                }
            } else {
                item {
                    SectionCard(title = "Sesión en curso") {
                        Text("Iniciada: " + SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(state.activeSession!!.startedAt)))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Unidad: " + state.activeSession!!.unit)
                            TextButton(onClick = viewModel::changeUnit) {
                                Text("Cambiar a " + if (state.activeSession!!.unit == "KG") "lb" else "kg")
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { showAddExercise = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("Agregar ejercicio")
                        }
                        OutlinedButton(onClick = viewModel::finishSession, modifier = Modifier.fillMaxWidth()) {
                            Text("Finalizar entrenamiento")
                        }
                    }
                }
                if (state.sessionItems.isEmpty()) {
                    item { Text("Agrega tu primer ejercicio para comenzar a registrar series.", color = TapeTextMuted) }
                }
                items(state.sessionItems, key = { it.item.id }) { item ->
                    WorkoutExerciseCard(
                        item = item,
                        unit = state.activeSession!!.unit,
                        onAddSet = { viewModel.addSet(item.item.id) },
                        onSaveNote = { viewModel.saveExerciseNote(item.item, it) },
                        onSaveSet = viewModel::saveSet,
                        onCompleteSet = viewModel::completeSet,
                    )
                }
            }
            state.error?.let { error ->
                item {
                    Card(colors = CardDefaults.cardColors()) {
                        Column(Modifier.padding(12.dp)) {
                            Text(error)
                            TextButton(onClick = viewModel::clearError) { Text("Cerrar") }
                        }
                    }
                }
            }
        }
    }

    if (showCreateExercise) {
        CreateExerciseDialog(
            onDismiss = { showCreateExercise = false },
            onCreate = { name, muscle ->
                viewModel.createExercise(name, muscle)
                showCreateExercise = false
            },
        )
    }
    if (showAddExercise) {
        AddExerciseDialog(
            exercises = state.exercises,
            onDismiss = { showAddExercise = false },
            onSelect = {
                viewModel.addExercise(it.id)
                showAddExercise = false
            },
            onCreate = {
                showAddExercise = false
                showCreateExercise = true
            },
        )
    }
}

@Composable
private fun WorkoutExerciseCard(
    item: WorkoutExerciseUiItem,
    unit: String,
    onAddSet: () -> Unit,
    onSaveNote: (String) -> Unit,
    onSaveSet: (WorkoutSetEntity, Double?, String) -> Unit,
    onCompleteSet: (WorkoutSetEntity, Double?, String) -> Unit,
) {
    SectionCard(title = item.exercise.name) {
        val previous = item.previousSets.filter { it.isCompleted }
        if (previous.isNotEmpty()) {
            val summary = previous.joinToString(" · ") { set ->
                val weight = set.weightKg?.let { kg ->
                    val value = if (unit == "LB") kg * 2.2046226218 else kg
                    formatNumber(value) + " " + unit
                } ?: "Peso corporal"
                weight + " × " + (set.repetitions?.toString() ?: "—")
            }
            Text("Sesión anterior: " + summary, color = TapeTextMuted)
        } else {
            Text("Sin registros anteriores", color = TapeTextMuted)
        }
        var exerciseNote by remember(item.item.id, item.item.notes) { mutableStateOf(item.item.notes) }
        OutlinedTextField(
            value = exerciseNote,
            onValueChange = { exerciseNote = it },
            label = { Text("Nota de este ejercicio") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2,
        )
        TextButton(onClick = { onSaveNote(exerciseNote) }) { Text("Guardar nota") }
        item.sets.forEach { set ->
            WorkoutSetEditor(
                set = set,
                unit = unit,
                onSave = onSaveSet,
                onComplete = onCompleteSet,
            )
        }
        OutlinedButton(onClick = onAddSet, modifier = Modifier.fillMaxWidth()) {
            Text("Agregar serie")
        }
    }
}

@Composable
private fun WorkoutSetEditor(
    set: WorkoutSetEntity,
    unit: String,
    onSave: (WorkoutSetEntity, Double?, String) -> Unit,
    onComplete: (WorkoutSetEntity, Double?, String) -> Unit,
) {
    val initialWeight = set.weightKg?.let {
        formatNumber(if (unit == "LB") it * 2.2046226218 else it)
    }.orEmpty()
    var weight by remember(set.id, set.weightKg, unit) { mutableStateOf(initialWeight) }
    var reps by remember(set.id, set.repetitions) { mutableStateOf(set.repetitions?.toString().orEmpty()) }
    var rpe by remember(set.id, set.rpe) { mutableStateOf(set.rpe?.let(::formatNumber).orEmpty()) }
    var rir by remember(set.id, set.rir) { mutableStateOf(set.rir?.let(::formatNumber).orEmpty()) }
    val weightValue = weight.replace(',', '.').toDoubleOrNull()
    val repsValue = reps.toIntOrNull()
    val edited = set.copy(
        repetitions = repsValue,
        rpe = rpe.replace(',', '.').toDoubleOrNull(),
        rir = rir.replace(',', '.').toDoubleOrNull(),
    )

    Card(colors = CardDefaults.cardColors()) {
        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Serie " + set.setNumber + if (set.isCompleted) " · Completada" else "")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = weight,
                    onValueChange = { weight = it },
                    label = { Text("Peso (" + unit + ")") },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = reps,
                    onValueChange = { reps = it },
                    label = { Text("Reps") },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = rpe,
                    onValueChange = { rpe = it },
                    label = { Text("RPE") },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = rir,
                    onValueChange = { rir = it },
                    label = { Text("RIR") },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
            }
            if (!set.isCompleted) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onSave(edited, weightValue, unit) },
                        modifier = Modifier.weight(1f),
                    ) { Text("Guardar") }
                    Button(
                        onClick = { onComplete(edited, weightValue, unit) },
                        enabled = repsValue != null && repsValue >= 0,
                        modifier = Modifier.weight(1f),
                    ) { Text("Completar") }
                }
            }
        }
    }
}

@Composable
private fun CreateExerciseDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String?) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var muscle by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nuevo ejercicio") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Nombre del ejercicio") }, singleLine = true)
                OutlinedTextField(muscle, { muscle = it }, label = { Text("Músculo principal (opcional)") }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(onClick = { onCreate(name, muscle.takeIf { it.isNotBlank() }) }, enabled = name.isNotBlank()) {
                Text("Crear")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun AddExerciseDialog(
    exercises: List<ExerciseEntity>,
    onDismiss: () -> Unit,
    onSelect: (ExerciseEntity) -> Unit,
    onCreate: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Agregar ejercicio") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (exercises.isEmpty()) Text("Primero crea un ejercicio.")
                exercises.forEach { exercise ->
                    TextButton(onClick = { onSelect(exercise) }, modifier = Modifier.fillMaxWidth()) {
                        Text(exercise.name + (exercise.primaryMuscle?.let { " · " + it } ?: ""))
                    }
                }
                OutlinedButton(onClick = onCreate, modifier = Modifier.fillMaxWidth()) {
                    Text("Crear ejercicio nuevo")
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } },
    )
}

private fun formatNumber(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString() else "%.2f".format(Locale.US, value)
