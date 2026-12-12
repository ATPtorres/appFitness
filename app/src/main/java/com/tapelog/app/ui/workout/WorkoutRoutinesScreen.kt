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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tapelog.app.core.TapeRed
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.data.local.RoutineFolderEntity
import com.tapelog.app.data.local.WorkoutRoutineExerciseEntity
import com.tapelog.app.data.local.WorkoutRoutineWithExercises
import com.tapelog.app.data.local.WorkoutSetEntity
import com.tapelog.app.domain.MuscleVolumeWeighting
import com.tapelog.app.domain.RoutineDurationEstimator
import com.tapelog.app.ui.common.FormLegend
import com.tapelog.app.ui.common.ScreenScaffold
import com.tapelog.app.ui.common.SectionCard

@Composable
fun WorkoutRoutinesScreen(
    viewModel: WorkoutViewModel,
    onBack: () -> Unit,
    onOpenActive: () -> Unit,
) {
    val state by viewModel.state.collectAsState()

    var showCreateExercise by remember { mutableStateOf(false) }
    var routinePickerFor by remember { mutableStateOf<Long?>(null) }
    var showCreateRoutine by remember { mutableStateOf(false) }
    var newRoutineName by remember { mutableStateOf("") }
    var newRoutineFolderId by remember { mutableStateOf<Long?>(null) }
    var routineTarget by remember { mutableStateOf<Pair<Long, Long>?>(null) }
    var routineSets by remember { mutableStateOf("3") }
    var routineReps by remember { mutableStateOf("8-12") }
    var routineWeight by remember { mutableStateOf("") }
    var routineRest by remember { mutableStateOf("90") }
    var routineMode by remember { mutableStateOf(WorkoutSetEntity.TYPE_REPS) }
    var routineDuration by remember { mutableStateOf("45") }
    var pendingRoutineRemoval by remember { mutableStateOf<WorkoutRoutineExerciseEntity?>(null) }
    var showFolders by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var renameFolderTarget by remember { mutableStateOf<RoutineFolderEntity?>(null) }
    var renameFolderDraft by remember { mutableStateOf("") }
    var pendingFolderRemoval by remember { mutableStateOf<RoutineFolderEntity?>(null) }
    var moveRoutineTarget by remember { mutableStateOf<WorkoutRoutineWithExercises?>(null) }
    var volumeRoutineTarget by remember { mutableStateOf<WorkoutRoutineWithExercises?>(null) }

    ScreenScaffold(title = "Rutinas", onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SectionCard(title = "Gestionar rutinas") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showCreateRoutine = true }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.padding(horizontal = 2.dp))
                            Text("Crear rutina")
                        }
                        OutlinedButton(onClick = { showFolders = true }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Folder, contentDescription = null)
                            Spacer(Modifier.padding(horizontal = 2.dp))
                            Text("Carpetas (${state.folders.size})")
                        }
                    }
                    if (state.routines.isEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text("Guarda plantillas para iniciar entrenamientos más rápido.", color = TapeTextMuted)
                    }
                }
            }

            val folderIds = state.folders.map { it.id }.toSet()
            val groups = buildList {
                state.folders.forEach { folder ->
                    val routines = state.routines.filter { it.routine.folderId == folder.id }
                    if (routines.isNotEmpty()) add(folder.name to routines)
                }
                val loose = state.routines.filter { it.routine.folderId == null || it.routine.folderId !in folderIds }
                if (loose.isNotEmpty()) add("Sin carpeta" to loose)
            }

            groups.forEach { (groupName, routines) ->
                item {
                    Text(groupName, color = TapeTextMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                item {
                    SectionCard {
                        routines.forEach { routine ->
                            RoutineEditorCard(
                                routine = routine,
                                exercises = state.exercises,
                                onStart = {
                                    viewModel.startRoutine(routine.routine.id)
                                    onOpenActive()
                                },
                                onAddExercise = { routinePickerFor = routine.routine.id },
                                onDuplicate = { viewModel.duplicateRoutine(routine.routine.id) },
                                onVolume = { volumeRoutineTarget = routine },
                                onMove = { moveRoutineTarget = routine },
                                onDelete = { viewModel.deleteRoutine(routine.routine.id) },
                                onToggleSuperset = { templateId -> viewModel.toggleRoutineSuperset(routine.routine.id, templateId) },
                                onRemoveTemplate = { pendingRoutineRemoval = it },
                            )
                            HorizontalDivider(modifier = Modifier.padding(top = 8.dp))
                        }
                    }
                }
            }
        }
    }

    // --- dialogs ---
    if (showCreateRoutine) {
        AlertDialog(
            onDismissRequest = { showCreateRoutine = false },
            title = { Text("Nueva rutina") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newRoutineName,
                        onValueChange = { newRoutineName = it },
                        label = { Text("Nombre de la rutina *") },
                        singleLine = true,
                    )
                    if (state.folders.isNotEmpty()) {
                        Text("Carpeta (opcional)", color = TapeTextMuted, fontSize = 12.sp)
                        FilterChip(selected = newRoutineFolderId == null, onClick = { newRoutineFolderId = null }, label = { Text("Sin carpeta") })
                        state.folders.forEach { folder ->
                            FilterChip(selected = newRoutineFolderId == folder.id, onClick = { newRoutineFolderId = folder.id }, label = { Text(folder.name) })
                        }
                    }
                    FormLegend()
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.createRoutine(newRoutineName, folderId = newRoutineFolderId)
                        newRoutineName = ""
                        newRoutineFolderId = null
                        showCreateRoutine = false
                    },
                    enabled = newRoutineName.isNotBlank(),
                ) { Text("Crear") }
            },
            dismissButton = { TextButton(onClick = { showCreateRoutine = false }) { Text("Cancelar") } },
        )
    }

    routinePickerFor?.let { routineId ->
        ExercisePickerDialog(
            title = "Añadir a la rutina",
            exercises = state.exercises,
            onSelect = { exercise ->
                routinePickerFor = null
                routineTarget = routineId to exercise.id
            },
            onDismiss = { routinePickerFor = null },
            onCreate = {
                routinePickerFor = null
                showCreateExercise = true
            },
        )
    }

    if (routineTarget != null) {
        val target = routineTarget!!
        val targetUnit = state.exercises.firstOrNull { it.id == target.second }?.unit?.name ?: state.preferredUnit.name
        AlertDialog(
            onDismissRequest = { routineTarget = null },
            title = { Text("Configurar ejercicio de rutina") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Modo de las series *", color = TapeTextMuted, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = routineMode == WorkoutSetEntity.TYPE_REPS, onClick = { routineMode = WorkoutSetEntity.TYPE_REPS }, label = { Text("Repeticiones") })
                        FilterChip(selected = routineMode == WorkoutSetEntity.TYPE_TIME, onClick = { routineMode = WorkoutSetEntity.TYPE_TIME }, label = { Text("Tiempo") })
                    }
                    OutlinedTextField(value = routineSets, onValueChange = { routineSets = it.filter { ch -> ch.isDigit() } }, label = { Text("Series *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    if (routineMode == WorkoutSetEntity.TYPE_TIME) {
                        OutlinedTextField(value = routineDuration, onValueChange = { routineDuration = it.filter { ch -> ch.isDigit() } }, label = { Text("Duración objetivo (segundos) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    } else {
                        OutlinedTextField(value = routineReps, onValueChange = { routineReps = it }, label = { Text("Repeticiones objetivo *") }, singleLine = true)
                    }
                    OutlinedTextField(value = routineWeight, onValueChange = { routineWeight = it }, label = { Text("Peso sugerido ($targetUnit) · opcional") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    OutlinedTextField(value = routineRest, onValueChange = { routineRest = it.filter { ch -> ch.isDigit() } }, label = { Text("Descanso (segundos)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    val previewSets = routineSets.toIntOrNull() ?: 0
                    val previewRest = routineRest.toIntOrNull() ?: 0
                    val previewExec = if (routineMode == WorkoutSetEntity.TYPE_TIME) (routineDuration.toIntOrNull() ?: 0) else RoutineDurationEstimator.EXECUTION_SECONDS_PER_SET
                    val previewSeconds = previewExec * previewSets + previewRest * (previewSets - 1).coerceAtLeast(0)
                    Text("Duración estimada de este bloque: ${RoutineDurationEstimator.format(previewSeconds)} (incluye descansos y 1 min base por serie de repeticiones).", color = TapeTextMuted, fontSize = 11.sp)
                    FormLegend(text = "Series y modo son obligatorios. El resto es opcional.")
                }
            },
            confirmButton = {
                val durationValid = routineMode == WorkoutSetEntity.TYPE_REPS || (routineDuration.toIntOrNull() ?: 0) in 1..86_400
                TextButton(
                    onClick = {
                        viewModel.addExerciseToRoutine(
                            target.first, target.second,
                            routineSets.toIntOrNull() ?: 3,
                            routineReps,
                            routineWeight.replace(',', '.').toDoubleOrNull(),
                            targetUnit,
                            routineRest.toIntOrNull() ?: 90,
                            targetType = routineMode,
                            targetDurationSeconds = routineDuration.toIntOrNull(),
                        )
                        routineTarget = null
                        routineSets = "3"; routineReps = "8-12"; routineWeight = ""; routineRest = "90"
                        routineMode = WorkoutSetEntity.TYPE_REPS; routineDuration = "45"
                    },
                    enabled = (routineSets.toIntOrNull() ?: 0) in 1..20 &&
                        (routineMode == WorkoutSetEntity.TYPE_TIME || routineReps.isNotBlank()) &&
                        durationValid &&
                        (routineRest.toIntOrNull() ?: -1) in 0..3600 &&
                        (routineWeight.isBlank() || (routineWeight.replace(',', '.').toDoubleOrNull()?.let { it >= 0.0 } == true)),
                ) { Text("Añadir") }
            },
            dismissButton = { TextButton(onClick = { routineTarget = null }) { Text("Cancelar") } },
        )
    }

    pendingRoutineRemoval?.let { template ->
        val name = state.exercises.firstOrNull { it.id == template.exerciseId }?.name ?: "este ejercicio"
        ConfirmDeleteDialog(
            title = "¿Eliminar este ejercicio?",
            message = "Se quitará «$name» de la rutina. Los entrenamientos ya registrados no cambian.",
            onConfirm = { viewModel.removeExerciseFromRoutine(template); pendingRoutineRemoval = null },
            onDismiss = { pendingRoutineRemoval = null },
        )
    }

    if (showFolders) {
        AlertDialog(
            onDismissRequest = { showFolders = false },
            title = { Text("Carpetas de rutinas") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Crea carpetas ilimitadas para separar estructuras (Torso/Pierna, Full Body, Push/Pull/Legs o las tuyas).", color = TapeTextMuted, fontSize = 12.sp)
                    OutlinedTextField(value = newFolderName, onValueChange = { newFolderName = it }, label = { Text("Nueva carpeta") }, singleLine = true)
                    TextButton(onClick = { viewModel.createFolder(newFolderName); newFolderName = "" }, enabled = newFolderName.isNotBlank()) { Text("Añadir carpeta") }
                    if (state.folders.isEmpty()) {
                        Text("Todavía no hay carpetas.", color = TapeTextMuted, fontSize = 12.sp)
                    }
                    state.folders.forEach { folder ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(folder.name, fontSize = 14.sp)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { renameFolderTarget = folder; renameFolderDraft = folder.name }) { Text("Renombrar") }
                                IconButton(onClick = { pendingFolderRemoval = folder }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Eliminar carpeta", tint = TapeRed)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showFolders = false }) { Text("Listo") } },
        )
    }

    renameFolderTarget?.let { folder ->
        AlertDialog(
            onDismissRequest = { renameFolderTarget = null },
            title = { Text("Renombrar carpeta") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = renameFolderDraft, onValueChange = { renameFolderDraft = it }, label = { Text("Nombre de la carpeta *") }, singleLine = true)
                    FormLegend()
                }
            },
            confirmButton = { TextButton(onClick = { viewModel.renameFolder(folder.id, renameFolderDraft); renameFolderTarget = null }, enabled = renameFolderDraft.isNotBlank()) { Text("Guardar") } },
            dismissButton = { TextButton(onClick = { renameFolderTarget = null }) { Text("Cancelar") } },
        )
    }

    pendingFolderRemoval?.let { folder ->
        ConfirmDeleteDialog(
            title = "¿Eliminar la carpeta «${folder.name}»?",
            message = "Las rutinas no se borran: volverán a «Sin carpeta».",
            onConfirm = { viewModel.deleteFolder(folder.id); pendingFolderRemoval = null },
            onDismiss = { pendingFolderRemoval = null },
        )
    }

    moveRoutineTarget?.let { routine ->
        AlertDialog(
            onDismissRequest = { moveRoutineTarget = null },
            title = { Text("Mover «${routine.routine.name}»") },
            text = {
                Column {
                    TextButton(onClick = { viewModel.moveRoutineToFolder(routine.routine.id, null); moveRoutineTarget = null }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (routine.routine.folderId == null) "Sin carpeta ✓" else "Sin carpeta")
                    }
                    state.folders.forEach { folder ->
                        TextButton(onClick = { viewModel.moveRoutineToFolder(routine.routine.id, folder.id); moveRoutineTarget = null }, modifier = Modifier.fillMaxWidth()) {
                            Text(if (routine.routine.folderId == folder.id) "${folder.name} ✓" else folder.name)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { moveRoutineTarget = null }) { Text("Cerrar") } },
        )
    }

    volumeRoutineTarget?.let { routine ->
        MuscleVolumeDialog(
            title = "Volumen de «${routine.routine.name}»",
            entries = routineMuscleVolume(
                routine = routine,
                exercises = state.exercises,
                primaryWeight = state.primaryMuscleWeight,
                secondaryWeight = state.secondaryMuscleWeight,
            ),
            primaryWeight = state.primaryMuscleWeight,
            secondaryWeight = state.secondaryMuscleWeight,
            onDismiss = { volumeRoutineTarget = null },
        )
    }

    if (showCreateExercise) {
        ExerciseEditorDialog(
            onDismiss = { showCreateExercise = false },
            onSave = { name, muscle, secondary, unit ->
                viewModel.createExercise(name, muscle, secondary, preferredUnit = unit.name)
                showCreateExercise = false
            },
        )
    }

    state.error?.let { error ->
        AlertDialog(
            onDismissRequest = viewModel::clearError,
            title = { Text("No se pudo completar la acción") },
            text = { Text(error) },
            confirmButton = { TextButton(onClick = viewModel::clearError) { Text("Entendido") } },
        )
    }
}

@Composable
private fun RoutineEditorCard(
    routine: WorkoutRoutineWithExercises,
    exercises: List<com.tapelog.app.data.local.ExerciseEntity>,
    onStart: () -> Unit,
    onAddExercise: () -> Unit,
    onDuplicate: () -> Unit,
    onVolume: () -> Unit,
    onMove: () -> Unit,
    onDelete: () -> Unit,
    onToggleSuperset: (Long) -> Unit,
    onRemoveTemplate: (WorkoutRoutineExerciseEntity) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(routine.routine.name, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text("${routine.exercises.size} ejercicios", color = TapeTextMuted, fontSize = 12.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("≈ ${RoutineDurationEstimator.format(RoutineDurationEstimator.estimateSeconds(routine.exercises))}", color = TapeTextMuted, fontSize = 11.sp)
            Text("${routine.exercises.sumOf { it.targetSets }} series", color = TapeTextMuted, fontSize = 11.sp)
        }
        if (routine.routine.notes.isNotBlank()) {
            Text(routine.routine.notes, color = TapeTextMuted, fontSize = 12.sp)
        }
        routine.exercises.sortedBy { it.orderIndex }.forEachIndexed { index, template ->
            val exerciseName = exercises.firstOrNull { it.id == template.exerciseId }?.name ?: "Ejercicio"
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text("• $exerciseName", fontSize = 13.sp)
                    Text(
                        if (template.isTimed) "${template.targetSets} × ${template.targetDurationSeconds ?: 0}s · ${template.restSeconds}s descanso"
                        else "${template.targetSets} × ${template.targetReps} · ${template.restSeconds}s",
                        color = TapeTextMuted, fontSize = 11.sp,
                    )
                }
                if (index < routine.exercises.size - 1) {
                    TextButton(onClick = { onToggleSuperset(template.id) }) {
                        Text(if (template.supersetGroupId == null) "Superserie ↓" else "Quitar grupo", fontSize = 11.sp)
                    }
                }
                IconButton(onClick = { onRemoveTemplate(template) }) {
                    Icon(Icons.Default.Delete, contentDescription = "Quitar ejercicio", tint = TapeRed)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TextButton(onClick = onStart) { Text("Iniciar") }
            TextButton(onClick = onAddExercise) { Text("Añadir ejercicio") }
            TextButton(onClick = onDuplicate) { Text("Duplicar") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TextButton(onClick = onVolume) { Text("Volumen muscular") }
            TextButton(onClick = onMove) { Text("Mover a carpeta") }
            TextButton(onClick = onDelete) { Text("Eliminar", color = TapeRed) }
        }
    }
}

private fun routineMuscleVolume(
    routine: WorkoutRoutineWithExercises,
    exercises: List<com.tapelog.app.data.local.ExerciseEntity>,
    primaryWeight: Double,
    secondaryWeight: Double,
): List<com.tapelog.app.domain.MuscleVolumeEntry> {
    val byId = exercises.associateBy { it.id }
    return MuscleVolumeWeighting.routineVolume(
        templates = routine.exercises,
        musclesByExercise = routine.exercises.mapNotNull { template ->
            byId[template.exerciseId]?.let { ex -> template.exerciseId to (ex.muscleGroup to ex.secondaryMuscleGroups) }
        }.toMap(),
        primaryWeight = primaryWeight,
        secondaryWeight = secondaryWeight,
    )
}
