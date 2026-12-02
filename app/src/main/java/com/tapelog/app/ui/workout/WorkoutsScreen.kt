package com.tapelog.app.ui.workout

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import com.tapelog.app.domain.WorkoutTimerMath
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
import com.tapelog.app.domain.model.MuscleGroup
import com.tapelog.app.ui.common.ScreenScaffold
import com.tapelog.app.ui.common.SectionCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WorkoutsScreen(viewModel: WorkoutViewModel) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var notificationsGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        notificationsGranted = it
    }
    LaunchedEffect(state.activeSession?.id) {
        while (state.activeSession != null) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }
    var showAnalytics by remember { mutableStateOf(false) }
    var showCreateExercise by remember { mutableStateOf(false) }
    var showAddExercise by remember { mutableStateOf(false) }
    var showCreateRoutine by remember { mutableStateOf(false) }
    var newRoutineName by remember { mutableStateOf("") }
    var routineTarget by remember { mutableStateOf<Pair<Long, Long>?>(null) }
    var routineSets by remember { mutableStateOf("3") }
    var routineReps by remember { mutableStateOf("8-12") }
    var routineWeight by remember { mutableStateOf("") }
    var routineRest by remember { mutableStateOf("90") }

    ScreenScaffold(title = "Entrenamientos") { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = { showAnalytics = false }) { Text(if (showAnalytics) "← Entrenamientos" else "Entrenamientos") }
                    TextButton(onClick = { showAnalytics = true }) { Text("Estadísticas") }
                }
            }
            if (showAnalytics) {
                item { WorkoutAnalyticsContent(rows = state.analyticsRows, sessions = state.sessions) }
            } else if (state.activeSession == null) {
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
                    SectionCard(title = "Rutinas") {
                        OutlinedButton(onClick = { showCreateRoutine = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("Crear rutina")
                        }
                        if (state.routines.isEmpty()) Text("Guarda plantillas para iniciar entrenamientos más rápido.", color = TapeTextMuted)
                        state.routines.forEach { routine ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(routine.routine.name)
                                if (routine.routine.notes.isNotBlank()) Text(routine.routine.notes, color = TapeTextMuted)
                                routine.exercises.sortedBy { it.orderIndex }.forEachIndexed { index, template ->
                                    val exerciseName = state.exercises.firstOrNull { it.id == template.exerciseId }?.name ?: "Ejercicio"
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text("• $exerciseName · ${template.targetSets} × ${template.targetReps}")
                                        if (index < routine.exercises.size - 1) {
                                            TextButton(onClick = { viewModel.toggleRoutineSuperset(routine.routine.id, template.id) }) {
                                                Text(if (template.supersetGroupId == null) "Superserie ↓" else "Quitar grupo")
                                            }
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TextButton(onClick = { viewModel.startRoutine(routine.routine.id) }) { Text("Iniciar") }
                                    TextButton(onClick = { viewModel.duplicateRoutine(routine.routine.id) }) { Text("Duplicar") }
                                    TextButton(onClick = { viewModel.deleteRoutine(routine.routine.id) }) { Text("Eliminar") }
                                }
                                Text("Añadir ejercicio:")
                                state.exercises.forEach { exercise ->
                                    TextButton(onClick = { routineTarget = routine.routine.id to exercise.id }) {
                                        Text("+ ${exercise.name}")
                                    }
                                }
                            }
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
                                        Text(exercise.muscleGroup.displayName, color = TapeTextMuted)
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
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.getDefault()).format(Date(session.startedAt)))
                                TextButton(onClick = { viewModel.duplicateSession(session.id) }) { Text("Repetir") }
                            }
                        }
                    }
                }
            } else {
                item {
                    SectionCard(title = "Sesión en curso") {
                        val active = state.activeSession!!
                        Text("Iniciada: " + SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(active.startedAt)))
                        Text(
                            "Tiempo de sesión: " + formatTimer(WorkoutTimerMath.sessionElapsedMillis(active, nowMillis)),
                            style = androidx.compose.material3.MaterialTheme.typography.headlineSmall,
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Unidad: " + active.unit)
                            TextButton(onClick = viewModel::changeUnit) {
                                Text("Cambiar a " + if (active.unit == "KG") "lb" else "kg")
                            }
                        }
                        Button(
                            onClick = if (active.pausedAt == null) viewModel::pauseSession else viewModel::resumeSession,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(if (active.pausedAt == null) "Pausar entrenamiento" else "Reanudar entrenamiento") }
                        if (active.restEndAt != null || active.restRemainingMillis != null) {
                            val remaining = WorkoutTimerMath.restRemainingMillis(active, nowMillis)
                            SectionCard(title = "Descanso") {
                                Text(
                                    if (remaining > 0L) formatTimer(remaining) else "Descanso terminado",
                                    style = androidx.compose.material3.MaterialTheme.typography.headlineMedium,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(onClick = { viewModel.adjustRest(-15) }) { Text("-15 s") }
                                    OutlinedButton(onClick = { viewModel.adjustRest(15) }) { Text("+15 s") }
                                    if (active.pausedAt == null) {
                                        TextButton(onClick = if (active.restEndAt != null) viewModel::pauseRest else viewModel::resumeRest) {
                                            Text(if (active.restEndAt != null) "Pausar" else "Reanudar")
                                        }
                                    } else {
                                        Text("Se reanudará al reanudar el entrenamiento", color = TapeTextMuted)
                                    }
                                    TextButton(onClick = viewModel::skipRest) { Text("Saltar") }
                                }
                            }
                        }
                        if (Build.VERSION.SDK_INT >= 33 && !notificationsGranted) {
                            Text("Permite las notificaciones para recibir el aviso cuando termine el descanso, incluso con la pantalla bloqueada.", color = TapeTextMuted)
                            OutlinedButton(
                                onClick = { notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text("Activar alertas") }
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
                        onToggleSetType = viewModel::toggleSetType,
                        onToggleSuperset = { viewModel.toggleSuperset(item.item) },
                        onSaveGroup = { viewModel.saveExerciseGroup(item.item, it) },
                        onMove = { viewModel.moveExercise(item.item, it) },
                        onSetRest = { seconds -> viewModel.setExerciseRest(item.item, seconds) },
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

    if (showCreateRoutine) {
        AlertDialog(
            onDismissRequest = { showCreateRoutine = false },
            title = { Text("Nueva rutina") },
            text = { OutlinedTextField(newRoutineName, { newRoutineName = it }, label = { Text("Nombre") }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.createRoutine(newRoutineName)
                    newRoutineName = ""
                    showCreateRoutine = false
                }, enabled = newRoutineName.isNotBlank()) { Text("Crear") }
            },
            dismissButton = { TextButton(onClick = { showCreateRoutine = false }) { Text("Cancelar") } },
        )
    }
    if (routineTarget != null) {
        AlertDialog(
            onDismissRequest = { routineTarget = null },
            title = { Text("Configurar ejercicio de rutina") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(routineSets, { routineSets = it }, label = { Text("Series") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    OutlinedTextField(routineReps, { routineReps = it }, label = { Text("Repeticiones objetivo") }, singleLine = true)
                    OutlinedTextField(routineWeight, { routineWeight = it }, label = { Text("Peso sugerido (${state.preferredUnit.name}) · opcional") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    OutlinedTextField(routineRest, { routineRest = it }, label = { Text("Descanso (segundos)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val target = routineTarget!!
                    viewModel.addExerciseToRoutine(target.first, target.second, routineSets.toIntOrNull() ?: 3,
                        routineReps, routineWeight.replace(',', '.').toDoubleOrNull(), state.preferredUnit.name,
                        routineRest.toIntOrNull() ?: 90)
                    routineTarget = null
                    routineSets = "3"; routineReps = "8-12"; routineWeight = ""; routineRest = "90"
                }, enabled = (routineSets.toIntOrNull() ?: 0) in 1..20 && routineReps.isNotBlank() &&
                    (routineRest.toIntOrNull() ?: -1) in 0..3600 &&
                    (routineWeight.isBlank() || (routineWeight.replace(',', '.').toDoubleOrNull()?.let { it >= 0.0 } == true))) { Text("Añadir") }
            },
            dismissButton = { TextButton(onClick = { routineTarget = null }) { Text("Cancelar") } },
        )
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
    state.lastSummary?.let { summary ->
        AlertDialog(
            onDismissRequest = viewModel::dismissSummary,
            title = { Text("Resumen del entrenamiento") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Duración: ${formatTimer(summary.durationMillis)}")
                    Text("Volumen: ${formatNumber(summary.volumeKg)} kg")
                    Text("Series efectivas: ${summary.completedSets}")
                    Text("Récords: ${summary.records}")
                    summary.previousVolumeKg?.let { previous ->
                        val delta = summary.volumeDeltaPercent
                        Text("Anterior: ${formatNumber(previous)} kg · ${delta?.let { formatNumber(it) + "%" } ?: "—"}")
                    }
                    summary.previousCompletedSets?.let { Text("Series anteriores: $it") }
                }
            },
            confirmButton = { TextButton(onClick = viewModel::dismissSummary) { Text("Listo") } },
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
    onToggleSetType: (WorkoutSetEntity) -> Unit,
    onToggleSuperset: () -> Unit,
    onSaveGroup: (String) -> Unit,
    onMove: (Int) -> Unit,
    onSetRest: (Int) -> Unit,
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
        TextButton(onClick = onToggleSuperset) { Text(if (item.item.supersetGroupId == null) "Vincular con el siguiente (superserie)" else "Quitar de superserie") }
        var group by remember(item.item.id, item.item.supersetGroupId) { mutableStateOf(item.item.supersetGroupId.orEmpty()) }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(group, { group = it }, label = { Text("Grupo / circuito") }, modifier = Modifier.weight(1f), singleLine = true)
            TextButton(onClick = { onSaveGroup(group) }) { Text("Guardar") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TextButton(onClick = { onMove(-1) }) { Text("↑") }
            TextButton(onClick = { onMove(1) }) { Text("↓") }
            Text("Reordena durante la sesión", color = TapeTextMuted)
        }
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Descanso automático: ${item.item.restSeconds} s", color = TapeTextMuted)
            Row {
                TextButton(onClick = { onSetRest((item.item.restSeconds - 15).coerceAtLeast(0)) }) { Text("-15") }
                TextButton(onClick = { onSetRest((item.item.restSeconds + 15).coerceAtMost(3600)) }) { Text("+15") }
            }
        }
        item.sets.forEach { set ->
            WorkoutSetEditor(
                set = set,
                unit = unit,
                onSave = onSaveSet,
                onAutoSave = onSaveSet,
                onComplete = onCompleteSet,
                onToggleType = onToggleSetType,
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
    onAutoSave: (WorkoutSetEntity, Double?, String) -> Unit,
    onComplete: (WorkoutSetEntity, Double?, String) -> Unit,
    onToggleType: (WorkoutSetEntity) -> Unit,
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
    LaunchedEffect(weight, reps, rpe, rir, set.isCompleted) {
        if (!set.isCompleted) {
            delay(250L)
            onAutoSave(edited, weightValue, unit)
        }
    }

    Card(colors = CardDefaults.cardColors()) {
        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text((if (set.setType == WorkoutSetEntity.TYPE_WARMUP) "Calentamiento " else "Efectiva ") + set.setNumber + if (set.isCompleted) " · Completada" else "")
                TextButton(onClick = { onToggleType(set) }, enabled = !set.isCompleted) { Text("Cambiar tipo") }
            }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateExerciseDialog(
    onDismiss: () -> Unit,
    onCreate: (String, MuscleGroup) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var muscle by remember { mutableStateOf<MuscleGroup?>(null) }
    var muscleMenu by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nuevo ejercicio") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Nombre del ejercicio") }, singleLine = true)
                ExposedDropdownMenuBox(expanded = muscleMenu, onExpandedChange = { muscleMenu = it }) {
                    OutlinedTextField(
                        value = muscle?.displayName.orEmpty(),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Músculo principal") },
                        placeholder = { Text("Selecciona un grupo") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = muscleMenu) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
                        singleLine = true,
                    )
                    ExposedDropdownMenu(expanded = muscleMenu, onDismissRequest = { muscleMenu = false }) {
                        MuscleGroup.entries.forEach { group ->
                            DropdownMenuItem(
                                text = { Text(group.displayName) },
                                onClick = { muscle = group; muscleMenu = false },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { muscle?.let { onCreate(name, it) } },
                enabled = name.isNotBlank() && muscle != null,
            ) { Text("Crear") }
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
                        Text(exercise.name + " · " + exercise.muscleGroup.displayName)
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

private fun formatTimer(milliseconds: Long): String {
    val totalSeconds = (milliseconds / 1000L).coerceAtLeast(0L)
    return "%02d:%02d".format(Locale.US, totalSeconds / 60L, totalSeconds % 60L)
}

private fun formatNumber(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString() else "%.2f".format(Locale.US, value)

