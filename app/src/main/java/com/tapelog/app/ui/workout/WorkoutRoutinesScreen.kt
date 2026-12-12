package com.tapelog.app.ui.workout

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tapelog.app.core.TapeBlue
import com.tapelog.app.core.TapeGreen
import com.tapelog.app.core.TapeOutline
import com.tapelog.app.core.TapeRed
import com.tapelog.app.core.TapeSurface
import com.tapelog.app.core.TapeSurfaceVariant
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.core.TapeYellow
import com.tapelog.app.data.local.RoutineFolderEntity
import com.tapelog.app.data.local.WorkoutRoutineExerciseEntity
import com.tapelog.app.data.local.WorkoutRoutineWithExercises
import com.tapelog.app.data.local.WorkoutSetEntity
import com.tapelog.app.domain.MuscleVolumeWeighting
import com.tapelog.app.domain.RoutineDurationEstimator
import com.tapelog.app.ui.common.FormLegend
import com.tapelog.app.ui.common.ScreenScaffold
import com.tapelog.app.ui.common.SectionCard

private const val NO_FOLDER_ID = -1L

@Composable
fun WorkoutRoutinesScreen(
    viewModel: WorkoutViewModel,
    onBack: () -> Unit,
    onOpenActive: () -> Unit,
) {
    val state by viewModel.state.collectAsState()

    var selectedFolderId by remember { mutableStateOf<Long?>(null) } // null = root, -1 = Sin carpeta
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
    var showCreateFolder by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var renameFolderTarget by remember { mutableStateOf<RoutineFolderEntity?>(null) }
    var renameFolderDraft by remember { mutableStateOf("") }
    var pendingFolderRemoval by remember { mutableStateOf<RoutineFolderEntity?>(null) }
    var moveRoutineTarget by remember { mutableStateOf<WorkoutRoutineWithExercises?>(null) }
    var volumeRoutineTarget by remember { mutableStateOf<WorkoutRoutineWithExercises?>(null) }
    var manageRoutineTarget by remember { mutableStateOf<WorkoutRoutineWithExercises?>(null) }

    val folderIds = state.folders.map { it.id }.toSet()
    val routinesByFolder = state.folders.associate { folder -> folder.id to state.routines.filter { it.routine.folderId == folder.id } }
    val looseRoutines = state.routines.filter { it.routine.folderId == null || it.routine.folderId !in folderIds }

    val selectedFolderName = when (selectedFolderId) {
        null -> "Rutinas"
        NO_FOLDER_ID -> "Sin carpeta"
        else -> state.folders.firstOrNull { it.id == selectedFolderId }?.name ?: "Carpeta"
    }
    val selectedRoutines: List<WorkoutRoutineWithExercises> = when (selectedFolderId) {
        null -> emptyList()
        NO_FOLDER_ID -> looseRoutines
        else -> routinesByFolder[selectedFolderId] ?: emptyList()
    }

    ScreenScaffold(
        title = selectedFolderName,
        onBack = {
            if (selectedFolderId != null) selectedFolderId = null else onBack()
        },
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (selectedFolderId == null) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { newRoutineFolderId = null; showCreateRoutine = true }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.size(4.dp))
                            Text("Rutina")
                        }
                        OutlinedButton(onClick = { showCreateFolder = true }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Folder, contentDescription = null)
                            Spacer(Modifier.size(4.dp))
                            Text("Carpeta")
                        }
                    }
                }

                // Folder blocks
                items(state.folders, key = { "folder_${it.id}" }) { folder ->
                    val count = routinesByFolder[folder.id]?.size ?: 0
                    FolderBlock(
                        name = folder.name,
                        count = count,
                        onClick = { selectedFolderId = folder.id },
                        onRename = { renameFolderTarget = folder; renameFolderDraft = folder.name },
                        onDelete = { pendingFolderRemoval = folder },
                    )
                }

                item(span = { GridItemSpan(maxLineSpan) }, key = "sin_carpeta_block") {
                    FolderBlockWide(
                        name = "Sin carpeta",
                        count = looseRoutines.size,
                        subtitle = if (looseRoutines.isEmpty()) "Rutinas sin carpeta aparecerán aquí" else "Rutinas sueltas",
                        onClick = { selectedFolderId = NO_FOLDER_ID },
                    )
                }

                if (state.routines.isEmpty() && state.folders.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text("Crea una carpeta o una rutina para empezar.", color = TapeTextMuted, fontSize = 13.sp)
                    }
                }
            } else {
                // Inside folder: actions
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                newRoutineFolderId = selectedFolderId.takeIf { it != NO_FOLDER_ID }
                                showCreateRoutine = true
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.size(4.dp))
                            Text("Crear rutina")
                        }
                    }
                }

                if (selectedRoutines.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text("No hay rutinas en esta carpeta.", color = TapeTextMuted, fontSize = 13.sp)
                    }
                } else {
                    items(selectedRoutines, key = { it.routine.id }) { routine ->
                        RoutineSquareBlock(
                            routine = routine,
                            onClick = { manageRoutineTarget = routine },
                        )
                    }
                }
            }
        }
    }

    // --- Dialogs ---
    if (showCreateFolder) {
        AlertDialog(
            onDismissRequest = { showCreateFolder = false },
            title = { Text("Nueva carpeta") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newFolderName, onValueChange = { newFolderName = it }, label = { Text("Nombre de la carpeta *") }, singleLine = true)
                    FormLegend()
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.createFolder(newFolderName); newFolderName = ""; showCreateFolder = false }, enabled = newFolderName.isNotBlank()) { Text("Crear") }
            },
            dismissButton = { TextButton(onClick = { showCreateFolder = false }) { Text("Cancelar") } },
        )
    }

    if (showCreateRoutine) {
        AlertDialog(
            onDismissRequest = { showCreateRoutine = false },
            title = { Text("Nueva rutina") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newRoutineName, onValueChange = { newRoutineName = it }, label = { Text("Nombre de la rutina *") }, singleLine = true)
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
                        newRoutineName = ""; newRoutineFolderId = null; showCreateRoutine = false
                    },
                    enabled = newRoutineName.isNotBlank(),
                ) { Text("Crear") }
            },
            dismissButton = { TextButton(onClick = { showCreateRoutine = false }) { Text("Cancelar") } },
        )
    }

    manageRoutineTarget?.let { routine ->
        val fresh = state.routines.firstOrNull { it.routine.id == routine.routine.id } ?: routine
        RoutineManageDialog(
            routine = fresh,
            exercises = state.exercises,
            primaryWeight = state.primaryMuscleWeight,
            secondaryWeight = state.secondaryMuscleWeight,
            onDismiss = { manageRoutineTarget = null },
            onStart = { viewModel.startRoutine(fresh.routine.id); manageRoutineTarget = null; onOpenActive() },
            onAddExercise = { routinePickerFor = fresh.routine.id },
            onDuplicate = { viewModel.duplicateRoutine(fresh.routine.id) },
            onVolume = { volumeRoutineTarget = fresh },
            onMove = { moveRoutineTarget = fresh },
            onDelete = { viewModel.deleteRoutine(fresh.routine.id); manageRoutineTarget = null },
            onToggleSuperset = { templateId -> viewModel.toggleRoutineSuperset(fresh.routine.id, templateId) },
            onRemoveTemplate = { pendingRoutineRemoval = it },
        )
    }

    routinePickerFor?.let { routineId ->
        ExercisePickerDialog(
            title = "Añadir a la rutina",
            exercises = state.exercises,
            onSelect = { exercise -> routinePickerFor = null; routineTarget = routineId to exercise.id },
            onDismiss = { routinePickerFor = null },
            onCreate = { routinePickerFor = null; showCreateExercise = true },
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
                        viewModel.addExerciseToRoutine(target.first, target.second, routineSets.toIntOrNull() ?: 3, routineReps, routineWeight.replace(',', '.').toDoubleOrNull(), targetUnit, routineRest.toIntOrNull() ?: 90, targetType = routineMode, targetDurationSeconds = routineDuration.toIntOrNull())
                        routineTarget = null
                        routineSets = "3"; routineReps = "8-12"; routineWeight = ""; routineRest = "90"; routineMode = WorkoutSetEntity.TYPE_REPS; routineDuration = "45"
                    },
                    enabled = (routineSets.toIntOrNull() ?: 0) in 1..20 && (routineMode == WorkoutSetEntity.TYPE_TIME || routineReps.isNotBlank()) && durationValid && (routineRest.toIntOrNull() ?: -1) in 0..3600 && (routineWeight.isBlank() || (routineWeight.replace(',', '.').toDoubleOrNull()?.let { it >= 0.0 } == true)),
                ) { Text("Añadir") }
            },
            dismissButton = { TextButton(onClick = { routineTarget = null }) { Text("Cancelar") } },
        )
    }

    pendingRoutineRemoval?.let { template ->
        val name = state.exercises.firstOrNull { it.id == template.exerciseId }?.name ?: "este ejercicio"
        ConfirmDeleteDialog(title = "¿Eliminar este ejercicio?", message = "Se quitará «$name» de la rutina. Los entrenamientos ya registrados no cambian.", onConfirm = { viewModel.removeExerciseFromRoutine(template); pendingRoutineRemoval = null }, onDismiss = { pendingRoutineRemoval = null })
    }

    renameFolderTarget?.let { folder ->
        AlertDialog(
            onDismissRequest = { renameFolderTarget = null },
            title = { Text("Renombrar carpeta") },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { OutlinedTextField(value = renameFolderDraft, onValueChange = { renameFolderDraft = it }, label = { Text("Nombre de la carpeta *") }, singleLine = true); FormLegend() } },
            confirmButton = { TextButton(onClick = { viewModel.renameFolder(folder.id, renameFolderDraft); renameFolderTarget = null }, enabled = renameFolderDraft.isNotBlank()) { Text("Guardar") } },
            dismissButton = { TextButton(onClick = { renameFolderTarget = null }) { Text("Cancelar") } },
        )
    }

    pendingFolderRemoval?.let { folder ->
        ConfirmDeleteDialog(title = "¿Eliminar la carpeta «${folder.name}»?", message = "Las rutinas no se borran: volverán a «Sin carpeta».", onConfirm = { viewModel.deleteFolder(folder.id); if (selectedFolderId == folder.id) selectedFolderId = null; pendingFolderRemoval = null }, onDismiss = { pendingFolderRemoval = null })
    }

    moveRoutineTarget?.let { routine ->
        AlertDialog(
            onDismissRequest = { moveRoutineTarget = null },
            title = { Text("Mover «${routine.routine.name}»") },
            text = {
                Column {
                    TextButton(onClick = { viewModel.moveRoutineToFolder(routine.routine.id, null); moveRoutineTarget = null }, modifier = Modifier.fillMaxWidth()) { Text(if (routine.routine.folderId == null) "Sin carpeta ✓" else "Sin carpeta") }
                    state.folders.forEach { folder ->
                        TextButton(onClick = { viewModel.moveRoutineToFolder(routine.routine.id, folder.id); moveRoutineTarget = null }, modifier = Modifier.fillMaxWidth()) { Text(if (routine.routine.folderId == folder.id) "${folder.name} ✓" else folder.name) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { moveRoutineTarget = null }) { Text("Cerrar") } },
        )
    }

    volumeRoutineTarget?.let { routine ->
        MuscleVolumeDialog(
            title = "Volumen de «${routine.routine.name}»",
            entries = routineMuscleVolume(routine = routine, exercises = state.exercises, primaryWeight = state.primaryMuscleWeight, secondaryWeight = state.secondaryMuscleWeight),
            primaryWeight = state.primaryMuscleWeight,
            secondaryWeight = state.secondaryMuscleWeight,
            onDismiss = { volumeRoutineTarget = null },
        )
    }

    if (showCreateExercise) {
        ExerciseEditorDialog(onDismiss = { showCreateExercise = false }, onSave = { name, muscle, secondary, unit -> viewModel.createExercise(name, muscle, secondary, preferredUnit = unit.name); showCreateExercise = false })
    }

    state.error?.let { error ->
        AlertDialog(onDismissRequest = viewModel::clearError, title = { Text("No se pudo completar la acción") }, text = { Text(error) }, confirmButton = { TextButton(onClick = viewModel::clearError) { Text("Entendido") } })
    }
}

@Composable
private fun FolderBlock(
    name: String,
    count: Int,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth().height(120.dp).clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = TapeSurface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, TapeOutline),
    ) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(TapeBlue.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Folder, contentDescription = null, tint = TapeBlue, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onRename, modifier = Modifier.size(28.dp)) { Text("✎", color = TapeTextMuted, fontSize = 12.sp) }
                IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) { Icon(Icons.Default.Delete, contentDescription = "Eliminar carpeta", tint = TapeRed, modifier = Modifier.size(16.dp)) }
            }
            Spacer(Modifier.weight(1f))
            Text(name, color = TapeText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("$count rutina${if (count == 1) "" else "s"}", color = TapeTextMuted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun FolderBlockWide(name: String, count: Int, subtitle: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = TapeSurfaceVariant),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, TapeOutline),
    ) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(TapeYellow.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Folder, contentDescription = null, tint = TapeYellow, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text(name, color = TapeText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text("$subtitle · $count rutina${if (count == 1) "" else "s"}", color = TapeTextMuted, fontSize = 12.sp)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TapeTextMuted)
        }
    }
}

@Composable
private fun RoutineSquareBlock(routine: WorkoutRoutineWithExercises, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().aspectRatio(1f).clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = TapeSurface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, TapeGreen.copy(alpha = 0.35f)),
    ) {
        Column(Modifier.fillMaxSize().padding(14.dp)) {
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(TapeGreen.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = TapeGreen, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.weight(1f))
            Text(routine.routine.name, color = TapeText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            Text("${routine.exercises.size} ejercicios", color = TapeTextMuted, fontSize = 11.sp)
            Text(RoutineDurationEstimator.format(RoutineDurationEstimator.estimateSeconds(routine.exercises)), color = TapeTextMuted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun RoutineManageDialog(
    routine: WorkoutRoutineWithExercises,
    exercises: List<com.tapelog.app.data.local.ExerciseEntity>,
    primaryWeight: Double,
    secondaryWeight: Double,
    onDismiss: () -> Unit,
    onStart: () -> Unit,
    onAddExercise: () -> Unit,
    onDuplicate: () -> Unit,
    onVolume: () -> Unit,
    onMove: () -> Unit,
    onDelete: () -> Unit,
    onToggleSuperset: (Long) -> Unit,
    onRemoveTemplate: (WorkoutRoutineExerciseEntity) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(routine.routine.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${routine.exercises.size} ejercicios · ${routine.exercises.sumOf { it.targetSets }} series · ${RoutineDurationEstimator.format(RoutineDurationEstimator.estimateSeconds(routine.exercises))}", color = TapeTextMuted, fontSize = 12.sp)
                if (routine.exercises.isEmpty()) {
                    Text("Esta rutina no tiene ejercicios todavía.", color = TapeTextMuted, fontSize = 12.sp)
                } else {
                    routine.exercises.sortedBy { it.orderIndex }.forEachIndexed { index, template ->
                        val exName = exercises.firstOrNull { it.id == template.exerciseId }?.name ?: "Ejercicio"
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("• $exName", fontSize = 13.sp)
                                Text(if (template.isTimed) "${template.targetSets} × ${template.targetDurationSeconds ?: 0}s · ${template.restSeconds}s" else "${template.targetSets} × ${template.targetReps} · ${template.restSeconds}s", color = TapeTextMuted, fontSize = 11.sp)
                            }
                            Row {
                                if (index < routine.exercises.size - 1) {
                                    TextButton(onClick = { onToggleSuperset(template.id) }) { Text(if (template.supersetGroupId == null) "SS ↓" else "Quitar SS", fontSize = 10.sp) }
                                }
                                IconButton(onClick = { onRemoveTemplate(template) }, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.Delete, contentDescription = "Quitar", tint = TapeRed, modifier = Modifier.size(16.dp)) }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onStart, modifier = Modifier.weight(1f)) { Text("Iniciar") }
                    OutlinedButton(onClick = onAddExercise, modifier = Modifier.weight(1f)) { Text("Añadir ej.") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onVolume) { Text("Volumen") }
                    TextButton(onClick = onMove) { Text("Mover") }
                    TextButton(onClick = onDuplicate) { Text("Duplicar") }
                }
                TextButton(onClick = onDelete) { Text("Eliminar rutina", color = TapeRed) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } },
    )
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
