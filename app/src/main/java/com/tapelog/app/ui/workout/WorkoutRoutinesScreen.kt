package com.tapelog.app.ui.workout

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.tapelog.app.core.TapeCard
import com.tapelog.app.core.TapeElevated
import com.tapelog.app.core.TapeOutline
import com.tapelog.app.core.TapeRed
import com.tapelog.app.core.TapeSurface
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.core.TapeTextSecondary
import com.tapelog.app.core.TapeType
import com.tapelog.app.core.TapeYellow
import com.tapelog.app.core.TapeGreen
import com.tapelog.app.core.TapeYellowSoft
import com.tapelog.app.data.local.ExerciseEntity
import com.tapelog.app.data.local.RoutineFolderEntity
import com.tapelog.app.data.local.WorkoutRoutineExerciseEntity
import com.tapelog.app.data.local.WorkoutRoutineWithExercises
import com.tapelog.app.data.local.WorkoutSetEntity
import com.tapelog.app.domain.MuscleVolumeEntry
import com.tapelog.app.domain.MuscleVolumeWeighting
import com.tapelog.app.domain.RoutineDurationEstimator
import com.tapelog.app.domain.RoutinePlainTextExporter
import com.tapelog.app.domain.WorkoutReordering
import com.tapelog.app.domain.model.MuscleGroup
import com.tapelog.app.domain.model.WeightUnit
import com.tapelog.app.ui.common.FormLegend
import com.tapelog.app.ui.common.PrimaryButton
import com.tapelog.app.ui.common.ScreenScaffold
import com.tapelog.app.ui.common.SecondaryButton
import com.tapelog.app.ui.common.TapeChip
import com.tapelog.app.ui.common.TapeIconBadge
import com.tapelog.app.ui.common.TapeTextField
import java.util.Locale
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkoutRoutinesScreen(
    viewModel: WorkoutViewModel,
    onBack: () -> Unit,
    onOpenActive: () -> Unit,
) {
    val state by viewModel.state.collectAsState()

    var selectedFolderId by remember { mutableStateOf<Long?>(null) } // null = root
    var showCreateExercise by remember { mutableStateOf(false) }
    var routinePickerFor by remember { mutableStateOf<Long?>(null) }
    var showCreateRoutine by remember { mutableStateOf(false) }
    var newRoutineName by remember { mutableStateOf("") }
    var newRoutineFolderId by remember { mutableStateOf<Long?>(null) }
    var routineTarget by remember { mutableStateOf<RoutineExerciseTarget?>(null) }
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
    var folderSeriesTarget by remember { mutableStateOf<RoutineFolderEntity?>(null) }
    var folderSummaryTarget by remember { mutableStateOf<RoutineFolderEntity?>(null) }
    var folderVolumeTarget by remember { mutableStateOf<RoutineFolderEntity?>(null) }
    var editRoutineTarget by remember { mutableStateOf<WorkoutRoutineWithExercises?>(null) }
    var exportRoutineTarget by remember { mutableStateOf<WorkoutRoutineWithExercises?>(null) }
    var folderExportTarget by remember { mutableStateOf<RoutineFolderEntity?>(null) }

    /** Abre el formulario de configuración de un ejercicio de rutina, precargado si es una edición. */
    val openRoutineExerciseConfig = { target: RoutineExerciseTarget, template: WorkoutRoutineExerciseEntity? ->
        val exerciseId = when (target) {
            is RoutineExerciseTarget.Add -> target.exerciseId
            is RoutineExerciseTarget.Edit -> target.template.exerciseId
        }
        val unit = state.exercises.firstOrNull { it.id == exerciseId }?.unit?.name ?: state.preferredUnit.name
        routineTarget = target
        routineSets = (template?.targetSets ?: 3).toString()
        routineReps = template?.targetReps?.takeIf { it.isNotBlank() } ?: "8-12"
        routineRest = (template?.restSeconds ?: 90).toString()
        routineMode = template?.targetType ?: WorkoutSetEntity.TYPE_REPS
        routineDuration = (template?.targetDurationSeconds ?: 45).toString()
        routineWeight = template?.suggestedWeightKg
            ?.let { kg -> formatWeight(kg, if (unit == "LB") WeightUnit.LB else WeightUnit.KG) }
            ?.takeIf { it != "—" }
            .orEmpty()
    }

    /** Cierra el formulario y deja los valores por defecto para la próxima alta. */
    val closeRoutineExerciseConfig = {
        routineTarget = null
        routineSets = "3"
        routineReps = "8-12"
        routineWeight = ""
        routineRest = "90"
        routineMode = WorkoutSetEntity.TYPE_REPS
        routineDuration = "45"
    }

    val folderIds = state.folders.map { it.id }.toSet()
    val routinesByFolder = state.folders.associate { folder -> folder.id to state.routines.filter { it.routine.folderId == folder.id } }
    val looseRoutines = state.routines.filter { it.routine.folderId == null || it.routine.folderId !in folderIds }
    val selectedFolderName = selectedFolderId?.let { id -> state.folders.firstOrNull { it.id == id }?.name } ?: "Rutinas"
    val selectedRoutines: List<WorkoutRoutineWithExercises> = selectedFolderId?.let { routinesByFolder[it] ?: emptyList() } ?: emptyList()
    val folderSummaries: Map<Long, FolderSummary> = remember(
        state.routines,
        state.exercises,
        state.primaryMuscleWeight,
        state.secondaryMuscleWeight,
        state.includeIndirectMuscleVolume,
    ) {
        state.folders.associate { folder ->
            folder.id to buildFolderSummary(
                routines = routinesByFolder[folder.id].orEmpty(),
                exercises = state.exercises,
                primaryWeight = state.primaryMuscleWeight,
                secondaryWeight = state.secondaryMuscleWeight,
                includeIndirect = state.includeIndirectMuscleVolume,
            )
        }
    }

    ScreenScaffold(
        title = selectedFolderName,
        onBack = { if (selectedFolderId != null) selectedFolderId = null else onBack() },
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (selectedFolderId == null) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        PrimaryButton(
                            text = "Rutina",
                            onClick = { newRoutineFolderId = null; showCreateRoutine = true },
                            icon = Icons.Default.Add,
                            modifier = Modifier.weight(1f),
                        )
                        SecondaryButton(
                            text = "Carpeta",
                            onClick = { showCreateFolder = true },
                            icon = Icons.Default.Folder,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                if (state.folders.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            "Carpetas",
                            color = TapeTextSecondary,
                            style = TapeType.Overline,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    items(state.folders, key = { "folder_${it.id}" }, span = { GridItemSpan(maxLineSpan) }) { folder ->
                        FolderBlock(
                            folder = folder,
                            summary = folderSummaries[folder.id] ?: FolderSummary.EMPTY,
                            onOpen = { selectedFolderId = folder.id },
                            onSeries = { folderSeriesTarget = folder },
                            onSummary = { folderSummaryTarget = folder },
                            onVolume = { folderVolumeTarget = folder },
                            onExport = { folderExportTarget = folder },
                            onCreateRoutine = { newRoutineFolderId = folder.id; showCreateRoutine = true },
                            onRename = { renameFolderTarget = folder; renameFolderDraft = folder.name },
                            onDelete = { pendingFolderRemoval = folder },
                        )
                    }
                }

                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        if (state.folders.isEmpty()) "Rutinas" else "Sin carpeta",
                        color = TapeTextSecondary,
                        style = TapeType.Overline,
                        modifier = Modifier.padding(top = if (state.folders.isNotEmpty()) 4.dp else 0.dp),
                    )
                }

                if (looseRoutines.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text("No hay rutinas aquí todavía.", color = TapeTextMuted, style = TapeType.Body)
                    }
                } else {
                    items(looseRoutines, key = { it.routine.id }) { routine ->
                        RoutineSquareBlock(
                            routine = routine,
                            onClick = { manageRoutineTarget = routine },
                            onExport = { exportRoutineTarget = routine },
                            onVolume = { volumeRoutineTarget = routine },
                            onMove = { moveRoutineTarget = routine },
                            onDuplicate = { viewModel.duplicateRoutine(routine.routine.id) },
                        )
                    }
                }
            } else {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    PrimaryButton(
                        text = "Crear rutina en esta carpeta",
                        onClick = { newRoutineFolderId = selectedFolderId; showCreateRoutine = true },
                        icon = Icons.Default.Add,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (selectedRoutines.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text("No hay rutinas en esta carpeta.", color = TapeTextMuted, style = TapeType.Body)
                    }
                } else {
                    items(selectedRoutines, key = { it.routine.id }) { routine ->
                        RoutineSquareBlock(
                            routine = routine,
                            onClick = { manageRoutineTarget = routine },
                            onExport = { exportRoutineTarget = routine },
                            onVolume = { volumeRoutineTarget = routine },
                            onMove = { moveRoutineTarget = routine },
                            onDuplicate = { viewModel.duplicateRoutine(routine.routine.id) },
                        )
                    }
                }
            }
        }
    }

    if (showCreateFolder) {
        AlertDialog(
            onDismissRequest = { showCreateFolder = false },
            title = { Text("Nueva carpeta") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TapeTextField(
                        label = "Nombre de la carpeta *",
                        value = newFolderName,
                        onValueChange = { newFolderName = it },
                        singleLine = true,
                    )
                    FormLegend()
                }
            },
            confirmButton = { TextButton(onClick = { viewModel.createFolder(newFolderName); newFolderName = ""; showCreateFolder = false }, enabled = newFolderName.isNotBlank()) { Text("Crear") } },
            dismissButton = { TextButton(onClick = { showCreateFolder = false }, colors = ButtonDefaults.textButtonColors(contentColor = TapeTextSecondary)) { Text("Cancelar") } },
        )
    }

    if (showCreateRoutine) {
        AlertDialog(
            onDismissRequest = { showCreateRoutine = false },
            title = { Text("Nueva rutina") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TapeTextField(
                        label = "Nombre de la rutina *",
                        value = newRoutineName,
                        onValueChange = { newRoutineName = it },
                        singleLine = true,
                    )
                    if (state.folders.isNotEmpty()) {
                        Text("Carpeta (opcional)", color = TapeTextMuted, style = TapeType.Label)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TapeChip(
                                label = "Sin carpeta",
                                selected = newRoutineFolderId == null,
                                onClick = { newRoutineFolderId = null },
                            )
                            state.folders.forEach { folder ->
                                TapeChip(
                                    label = folder.name,
                                    selected = newRoutineFolderId == folder.id,
                                    onClick = { newRoutineFolderId = folder.id },
                                )
                            }
                        }
                    }
                    FormLegend()
                }
            },
            confirmButton = { TextButton(onClick = { viewModel.createRoutine(newRoutineName, folderId = newRoutineFolderId); newRoutineName = ""; newRoutineFolderId = null; showCreateRoutine = false }, enabled = newRoutineName.isNotBlank()) { Text("Crear") } },
            dismissButton = { TextButton(onClick = { showCreateRoutine = false }, colors = ButtonDefaults.textButtonColors(contentColor = TapeTextSecondary)) { Text("Cancelar") } },
        )
    }

    manageRoutineTarget?.let { routine ->
        val fresh = state.routines.firstOrNull { it.routine.id == routine.routine.id } ?: routine
        RoutineManageDialog(
            routine = fresh,
            exercises = state.exercises,
            onDismiss = { manageRoutineTarget = null },
            onStart = { viewModel.startRoutine(fresh.routine.id); manageRoutineTarget = null; onOpenActive() },
            onAddExercise = { routinePickerFor = fresh.routine.id },
            onDelete = { viewModel.deleteRoutine(fresh.routine.id); manageRoutineTarget = null },
            onRename = { manageRoutineTarget = null; editRoutineTarget = fresh },
            onToggleSuperset = { templateId -> viewModel.toggleRoutineSuperset(fresh.routine.id, templateId) },
            onRemoveTemplate = { pendingRoutineRemoval = it },
            onEditTemplate = { template -> openRoutineExerciseConfig(RoutineExerciseTarget.Edit(template), template) },
            onReorder = { ids -> viewModel.reorderRoutineExercises(fresh.routine.id, ids) },
        )
    }

    editRoutineTarget?.let { routine ->
        val fresh = state.routines.firstOrNull { it.routine.id == routine.routine.id } ?: routine
        RoutineEditDialog(
            routine = fresh,
            onDismiss = { editRoutineTarget = null },
            onSave = { name, notes ->
                viewModel.renameRoutine(fresh.routine.id, name, notes)
                editRoutineTarget = null
            },
        )
    }

    routinePickerFor?.let { routineId ->
        ExercisePickerDialog(title = "Añadir a la rutina", exercises = state.exercises, onSelect = { exercise -> routinePickerFor = null; openRoutineExerciseConfig(RoutineExerciseTarget.Add(routineId, exercise.id), null) }, onDismiss = { routinePickerFor = null }, onCreate = { routinePickerFor = null; showCreateExercise = true })
    }

    routineTarget?.let { target ->
        val editing = (target as? RoutineExerciseTarget.Edit)?.template
        val exerciseId = when (target) {
            is RoutineExerciseTarget.Add -> target.exerciseId
            is RoutineExerciseTarget.Edit -> target.template.exerciseId
        }
        val exerciseName = state.exercises.firstOrNull { it.id == exerciseId }?.name ?: "Ejercicio"
        val targetUnit = state.exercises.firstOrNull { it.id == exerciseId }?.unit?.name ?: state.preferredUnit.name
        AlertDialog(
            onDismissRequest = { closeRoutineExerciseConfig() },
            title = { Text(if (editing == null) "Configurar ejercicio de rutina" else "Editar ejercicio de la rutina") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(exerciseName, color = TapeText, style = TapeType.ItemTitle, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text("Modo de las series *", color = TapeTextMuted, style = TapeType.Label)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TapeChip(
                            label = "Repeticiones",
                            selected = routineMode == WorkoutSetEntity.TYPE_REPS,
                            onClick = { routineMode = WorkoutSetEntity.TYPE_REPS },
                        )
                        TapeChip(
                            label = "Tiempo",
                            selected = routineMode == WorkoutSetEntity.TYPE_TIME,
                            onClick = { routineMode = WorkoutSetEntity.TYPE_TIME },
                        )
                    }
                    TapeTextField(
                        label = "Series *",
                        value = routineSets,
                        onValueChange = { routineSets = it.filter { ch -> ch.isDigit() } },
                        singleLine = true,
                        keyboardType = KeyboardType.Number,
                    )
                    if (routineMode == WorkoutSetEntity.TYPE_TIME) {
                        TapeTextField(
                            label = "Duración objetivo (segundos) *",
                            value = routineDuration,
                            onValueChange = { routineDuration = it.filter { ch -> ch.isDigit() } },
                            singleLine = true,
                            keyboardType = KeyboardType.Number,
                        )
                    } else {
                        TapeTextField(
                            label = "Repeticiones objetivo *",
                            value = routineReps,
                            onValueChange = { routineReps = it },
                            singleLine = true,
                        )
                    }
                    TapeTextField(
                        label = "Peso sugerido ($targetUnit) · opcional",
                        value = routineWeight,
                        onValueChange = { routineWeight = it },
                        singleLine = true,
                        keyboardType = KeyboardType.Decimal,
                    )
                    TapeTextField(
                        label = "Descanso (segundos)",
                        value = routineRest,
                        onValueChange = { routineRest = it.filter { ch -> ch.isDigit() } },
                        singleLine = true,
                        keyboardType = KeyboardType.Number,
                    )
                    val previewSets = routineSets.toIntOrNull() ?: 0
                    val previewRest = routineRest.toIntOrNull() ?: 0
                    val previewExec = if (routineMode == WorkoutSetEntity.TYPE_TIME) (routineDuration.toIntOrNull() ?: 0) else RoutineDurationEstimator.EXECUTION_SECONDS_PER_SET
                    val previewSeconds = previewExec * previewSets + previewRest * (previewSets - 1).coerceAtLeast(0)
                    Text(
                        "Duración estimada de este bloque: ${RoutineDurationEstimator.format(previewSeconds)} (incluye descansos y 1 min base por serie de repeticiones).",
                        color = TapeTextMuted,
                        style = TapeType.Caption,
                    )
                    FormLegend(text = "Series y modo son obligatorios. El resto es opcional.")
                }
            },
            confirmButton = {
                val durationValid = routineMode == WorkoutSetEntity.TYPE_REPS || (routineDuration.toIntOrNull() ?: 0) in 1..86_400
                TextButton(onClick = {
                    val sets = routineSets.toIntOrNull() ?: 3
                    val rest = routineRest.toIntOrNull() ?: 90
                    val weight = routineWeight.replace(',', '.').toDoubleOrNull()
                    if (editing == null) {
                        viewModel.addExerciseToRoutine((target as RoutineExerciseTarget.Add).routineId, exerciseId, sets, routineReps, weight, targetUnit, rest, targetType = routineMode, targetDurationSeconds = routineDuration.toIntOrNull())
                    } else {
                        viewModel.updateRoutineExercise(editing, sets, routineReps, weight, targetUnit, rest, targetType = routineMode, targetDurationSeconds = routineDuration.toIntOrNull())
                    }
                    closeRoutineExerciseConfig()
                }, enabled = (routineSets.toIntOrNull() ?: 0) in 1..20 && (routineMode == WorkoutSetEntity.TYPE_TIME || routineReps.isNotBlank()) && durationValid && (routineRest.toIntOrNull() ?: -1) in 0..3600 && (routineWeight.isBlank() || (routineWeight.replace(',', '.').toDoubleOrNull()?.let { it >= 0.0 } == true))) { Text(if (editing == null) "Añadir" else "Guardar") }
            },
            dismissButton = { TextButton(onClick = { closeRoutineExerciseConfig() }, colors = ButtonDefaults.textButtonColors(contentColor = TapeTextSecondary)) { Text("Cancelar") } },
        )
    }

    pendingRoutineRemoval?.let { template ->
        val name = state.exercises.firstOrNull { it.id == template.exerciseId }?.name ?: "este ejercicio"
        ConfirmDeleteDialog(title = "¿Eliminar este ejercicio?", message = "Se quitará «$name» de la rutina. Los entrenamientos ya registrados no cambian.", onConfirm = { viewModel.removeExerciseFromRoutine(template); pendingRoutineRemoval = null }, onDismiss = { pendingRoutineRemoval = null })
    }

    renameFolderTarget?.let { folder ->
        AlertDialog(onDismissRequest = { renameFolderTarget = null }, title = { Text("Renombrar carpeta") }, text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { OutlinedTextField(value = renameFolderDraft, onValueChange = { renameFolderDraft = it }, label = { Text("Nombre de la carpeta *") }, singleLine = true); FormLegend() } }, confirmButton = { TextButton(onClick = { viewModel.renameFolder(folder.id, renameFolderDraft); renameFolderTarget = null }, enabled = renameFolderDraft.isNotBlank()) { Text("Guardar") } }, dismissButton = { TextButton(onClick = { renameFolderTarget = null }) { Text("Cancelar") } })
    }

    pendingFolderRemoval?.let { folder ->
        ConfirmDeleteDialog(title = "¿Eliminar la carpeta «${folder.name}»?", message = "Las rutinas no se borran: volverán a «Sin carpeta».", onConfirm = { viewModel.deleteFolder(folder.id); if (selectedFolderId == folder.id) selectedFolderId = null; pendingFolderRemoval = null }, onDismiss = { pendingFolderRemoval = null })
    }

    moveRoutineTarget?.let { routine ->
        AlertDialog(onDismissRequest = { moveRoutineTarget = null }, title = { Text("Mover «${routine.routine.name}»") }, text = { Column { TextButton(onClick = { viewModel.moveRoutineToFolder(routine.routine.id, null); moveRoutineTarget = null }, modifier = Modifier.fillMaxWidth()) { Text(if (routine.routine.folderId == null) "Sin carpeta ✓" else "Sin carpeta") }; state.folders.forEach { folder -> TextButton(onClick = { viewModel.moveRoutineToFolder(routine.routine.id, folder.id); moveRoutineTarget = null }, modifier = Modifier.fillMaxWidth()) { Text(if (routine.routine.folderId == folder.id) "${folder.name} ✓" else folder.name) } } } }, confirmButton = { TextButton(onClick = { moveRoutineTarget = null }) { Text("Cerrar") } })
    }

    volumeRoutineTarget?.let { routine ->
        MuscleVolumeDialog(
            title = "Volumen de «${routine.routine.name}»",
            entries = routineMuscleVolume(
                routine = routine,
                exercises = state.exercises,
                primaryWeight = state.primaryMuscleWeight,
                secondaryWeight = state.secondaryMuscleWeight,
                includeIndirect = state.includeIndirectMuscleVolume,
            ),
            primaryWeight = state.primaryMuscleWeight,
            secondaryWeight = state.secondaryMuscleWeight,
            includeIndirect = state.includeIndirectMuscleVolume,
            onIncludeIndirectChange = viewModel::setIncludeIndirectMuscleVolume,
            onDismiss = { volumeRoutineTarget = null },
        )
    }

    folderSeriesTarget?.let { folder ->
        FolderSeriesDialog(
            name = folder.name,
            summary = folderSummaries[folder.id] ?: FolderSummary.EMPTY,
            onDismiss = { folderSeriesTarget = null },
        )
    }

    folderSummaryTarget?.let { folder ->
        FolderSummaryDialog(
            name = folder.name,
            summary = folderSummaries[folder.id] ?: FolderSummary.EMPTY,
            onDismiss = { folderSummaryTarget = null },
        )
    }

    folderVolumeTarget?.let { folder ->
        MuscleVolumeDialog(
            title = "Volumen de «${folder.name}»",
            entries = folderSummaries[folder.id]?.volume ?: emptyList(),
            primaryWeight = state.primaryMuscleWeight,
            secondaryWeight = state.secondaryMuscleWeight,
            includeIndirect = state.includeIndirectMuscleVolume,
            onIncludeIndirectChange = viewModel::setIncludeIndirectMuscleVolume,
            onDismiss = { folderVolumeTarget = null },
        )
    }

    exportRoutineTarget?.let { routine ->
        val fresh = state.routines.firstOrNull { it.routine.id == routine.routine.id } ?: routine
        val exportText = RoutinePlainTextExporter.routineText(
            routine = fresh,
            exercises = state.exercises,
            primaryWeight = state.primaryMuscleWeight,
            secondaryWeight = state.secondaryMuscleWeight,
            includeIndirect = state.includeIndirectMuscleVolume,
        )
        ExportTextDialog(
            title = "Exportar rutina",
            text = exportText,
            onDismiss = { exportRoutineTarget = null },
        )
    }

    folderExportTarget?.let { folder ->
        val fresh = state.folders.firstOrNull { it.id == folder.id } ?: folder
        val exportText = RoutinePlainTextExporter.folderText(
            folderName = fresh.name,
            routines = routinesByFolder[fresh.id].orEmpty(),
            exercises = state.exercises,
            primaryWeight = state.primaryMuscleWeight,
            secondaryWeight = state.secondaryMuscleWeight,
            includeIndirect = state.includeIndirectMuscleVolume,
        )
        ExportTextDialog(
            title = "Exportar carpeta",
            text = exportText,
            onDismiss = { folderExportTarget = null },
        )
    }

    if (showCreateExercise) {
        ExerciseEditorDialog(onDismiss = { showCreateExercise = false }, onSave = { name, muscle, secondary, unit, category, description -> viewModel.createExercise(name, muscle, secondary, preferredUnit = unit.name, category = category, description = description); showCreateExercise = false })
    }

    state.error?.let { error ->
        AlertDialog(onDismissRequest = viewModel::clearError, title = { Text("No se pudo completar la acción") }, text = { Text(error) }, confirmButton = { TextButton(onClick = viewModel::clearError) { Text("Entendido") } })
    }
}

/**
 * Carpeta de rutinas a todo el ancho (rectángulo horizontal) con su panel de
 * tres puntos para desplegar las acciones disponibles.
 */
@Composable
private fun FolderBlock(
    folder: RoutineFolderEntity,
    summary: FolderSummary,
    onOpen: () -> Unit,
    onSeries: () -> Unit,
    onSummary: () -> Unit,
    onVolume: () -> Unit,
    onExport: () -> Unit,
    onCreateRoutine: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth().height(94.dp).clickable(onClick = onOpen),
        colors = CardDefaults.cardColors(containerColor = TapeSurface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, TapeOutline),
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(TapeSurface.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Folder, contentDescription = null, tint = TapeTextSecondary, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text(folder.name, color = TapeText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(3.dp))
                Text(
                    "${summary.routines} rutina${if (summary.routines == 1) "" else "s"} · ${summary.sets} series · ${summary.musclesWorked} músculo${if (summary.musclesWorked == 1) "" else "s"}",
                    color = TapeTextMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box {
                IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Default.MoreVert, contentDescription = "Opciones de la carpeta", tint = TapeTextMuted)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Abrir carpeta") },
                        leadingIcon = { Icon(Icons.Default.FolderOpen, contentDescription = null) },
                        onClick = { menuOpen = false; onOpen() },
                    )
                    DropdownMenuItem(
                        text = { Text("Volumen ponderado") },
                        leadingIcon = { Icon(Icons.Default.BarChart, contentDescription = null) },
                        onClick = { menuOpen = false; onVolume() },
                    )
                    DropdownMenuItem(
                        text = { Text("Resumen de la carpeta") },
                        leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                        onClick = { menuOpen = false; onSummary() },
                    )
                    DropdownMenuItem(
                        text = { Text("Exportar rutinas completas (texto plano)") },
                        leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                        onClick = { menuOpen = false; onExport() },
                    )
                    DropdownMenuItem(
                        text = { Text("Nueva rutina aquí") },
                        leadingIcon = { Icon(Icons.Default.Add, contentDescription = null) },
                        onClick = { menuOpen = false; onCreateRoutine() },
                    )
                    DropdownMenuItem(
                        text = { Text("Renombrar") },
                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                        onClick = { menuOpen = false; onRename() },
                    )
                    DropdownMenuItem(
                        text = { Text("Eliminar carpeta", color = TapeRed) },
                        leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = TapeRed) },
                        onClick = { menuOpen = false; onDelete() },
                    )
                }
            }
        }
    }
}

@Composable
private fun RoutineSquareBlock(
    routine: WorkoutRoutineWithExercises,
    onClick: () -> Unit,
    onExport: () -> Unit,
    onVolume: () -> Unit,
    onMove: () -> Unit,
    onDuplicate: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth().aspectRatio(1f).clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = TapeSurface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, TapeGreen.copy(alpha = 0.35f)),
    ) {
        Column(Modifier.fillMaxSize().padding(14.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Box(Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(TapeGreen.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = TapeGreen, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.weight(1f))
                Box {
                    IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Opciones de la rutina", tint = TapeTextMuted, modifier = Modifier.size(20.dp))
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Exportar rutina (texto plano)") },
                            leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                            onClick = { menuOpen = false; onExport() },
                        )
                        DropdownMenuItem(
                            text = { Text("Volumen") },
                            leadingIcon = { Icon(Icons.Default.BarChart, contentDescription = null) },
                            onClick = { menuOpen = false; onVolume() },
                        )
                        DropdownMenuItem(
                            text = { Text("Mover") },
                            leadingIcon = { Icon(Icons.Default.FolderOpen, contentDescription = null) },
                            onClick = { menuOpen = false; onMove() },
                        )
                        DropdownMenuItem(
                            text = { Text("Duplicar") },
                            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                            onClick = { menuOpen = false; onDuplicate() },
                        )
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Text(routine.routine.name, color = TapeText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            Text("${routine.exercises.size} ejercicios", color = TapeTextMuted, fontSize = 11.sp)
            Text(RoutineDurationEstimator.format(RoutineDurationEstimator.estimateSeconds(routine.exercises)), color = TapeTextMuted, fontSize = 11.sp)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RoutineManageDialog(
    routine: WorkoutRoutineWithExercises,
    exercises: List<com.tapelog.app.data.local.ExerciseEntity>,
    onDismiss: () -> Unit,
    onStart: () -> Unit,
    onAddExercise: () -> Unit,
    onDelete: () -> Unit,
    onRename: () -> Unit,
    onToggleSuperset: (Long) -> Unit,
    onRemoveTemplate: (WorkoutRoutineExerciseEntity) -> Unit,
    onEditTemplate: (WorkoutRoutineExerciseEntity) -> Unit,
    onReorder: (List<Long>) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(routine.routine.name) },
        text = {
            // Reserva para la lista solo una parte de la pantalla. El resto (resumen y
            // botones de acción) queda fuera del scroll para que nunca se salgan de la
            // ventana del diálogo aunque la rutina tenga muchos ejercicios.
            val listMaxHeight = LocalConfiguration.current.screenHeightDp.dp * 0.40f
            val listState = rememberLazyListState()
            val scope = rememberCoroutineScope()
            var draggingId by remember { mutableStateOf<Long?>(null) }
            var dragOffset by remember { mutableFloatStateOf(0f) }
            var lastAutoScroll by remember { mutableLongStateOf(0L) }
            val orderedTemplates = routine.exercises.sortedBy { it.orderIndex }
            val orderedIds = orderedTemplates.map { it.id }
            // Se leen mediante estado actualizado: el gesto conserva la captura de la
            // composición en la que arrancó y debe ver siempre los ids y la acción más recientes.
            val orderedIdsState = rememberUpdatedState(orderedIds)
            val onReorderState = rememberUpdatedState(onReorder)

            // Reordenar manteniendo pulsado y arrastrando: mismo criterio que en la sesión activa.
            fun handleDrag(delta: Float, id: Long) {
                dragOffset += delta
                val layout = listState.layoutInfo
                val draggedInfo = layout.visibleItemsInfo.firstOrNull { it.key == id } ?: return
                val centers = orderedIdsState.value.mapNotNull { templateId ->
                    layout.visibleItemsInfo.firstOrNull { it.key == templateId }?.let { info ->
                        templateId to (info.offset + info.size / 2f)
                    }
                }
                val targetIndex = WorkoutReordering.targetIndex(centers, id, draggedInfo.offset + draggedInfo.size / 2f + dragOffset)
                val from = orderedIdsState.value.indexOf(id)
                if (from >= 0 && targetIndex in orderedIdsState.value.indices && targetIndex != from) {
                    onReorderState.value(WorkoutReordering.move(orderedIdsState.value, from, targetIndex))
                    dragOffset = 0f
                }
                val now = System.currentTimeMillis()
                if (now - lastAutoScroll > 80L) {
                    val center = draggedInfo.offset + draggedInfo.size / 2f + dragOffset
                    when {
                        center < layout.viewportStartOffset + 60 -> {
                            lastAutoScroll = now
                            scope.launch { listState.scrollBy(-24f) }
                        }
                        center > layout.viewportEndOffset - 100 -> {
                            lastAutoScroll = now
                            scope.launch { listState.scrollBy(24f) }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${routine.exercises.size} ejercicios · ${routine.exercises.sumOf { it.targetSets }} series · ${RoutineDurationEstimator.format(RoutineDurationEstimator.estimateSeconds(routine.exercises))}", color = TapeTextMuted, fontSize = 12.sp)
                if (routine.routine.notes.isNotBlank()) {
                    Text(routine.routine.notes, color = TapeTextMuted, fontSize = 12.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
                if (routine.exercises.isEmpty()) {
                    Text("Esta rutina no tiene ejercicios todavía.", color = TapeTextMuted, fontSize = 12.sp)
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxWidth().heightIn(max = listMaxHeight),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        itemsIndexed(orderedTemplates, key = { _, template -> template.id }) { index, template ->
                            val exName = exercises.firstOrNull { it.id == template.exerciseId }?.name ?: "Ejercicio"
                            val dragging = draggingId == template.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem()
                                    .zIndex(if (dragging) 2f else 0f)
                                    .graphicsLayer {
                                        translationY = if (dragging) dragOffset else 0f
                                        scaleX = if (dragging) 1.012f else 1f
                                        scaleY = if (dragging) 1.012f else 1f
                                        shadowElevation = if (dragging) 14.dp.toPx() else 0f
                                    },
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 28.dp, height = 46.dp)
                                        .pointerInput(template.id) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = { draggingId = template.id; dragOffset = 0f },
                                                onDragEnd = { draggingId = null; dragOffset = 0f },
                                                onDragCancel = { draggingId = null; dragOffset = 0f },
                                                onDrag = { change, amount ->
                                                    change.consume()
                                                    handleDrag(amount.y, template.id)
                                                },
                                            )
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Default.DragHandle,
                                        contentDescription = "Mantén pulsado para reordenar",
                                        tint = if (dragging) TapeYellow else TapeTextMuted.copy(alpha = 0.7f),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Column(Modifier.weight(1f)) {
                                    Text("• $exName", fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(if (template.isTimed) "${template.targetSets} × ${template.targetDurationSeconds ?: 0}s · ${template.restSeconds}s" else "${template.targetSets} × ${template.targetReps} · ${template.restSeconds}s", color = TapeTextMuted, fontSize = 11.sp)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (index < orderedTemplates.size - 1) {
                                        TextButton(onClick = { onToggleSuperset(template.id) }) { Text(if (template.supersetGroupId == null) "SS ↓" else "Quitar SS", fontSize = 10.sp) }
                                    }
                                    IconButton(onClick = { onEditTemplate(template) }, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.Edit, contentDescription = "Editar ejercicio", tint = TapeYellow, modifier = Modifier.size(16.dp)) }
                                    IconButton(onClick = { onRemoveTemplate(template) }, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.Delete, contentDescription = "Quitar", tint = TapeRed, modifier = Modifier.size(16.dp)) }
                                }
                            }
                        }
                    }
                    Text("Mantén pulsado el asa ↕ y arrástralo para cambiar el orden.", color = TapeTextMuted, fontSize = 11.sp)
                }
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onStart, modifier = Modifier.weight(1f)) { Text("Iniciar") }
                    OutlinedButton(onClick = onAddExercise, modifier = Modifier.weight(1f)) { Text("Añadir ej.") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = onRename, modifier = Modifier.weight(1f)) { Text("Editar rutina") }
                    TextButton(onClick = onDelete, modifier = Modifier.weight(1f)) { Text("Eliminar rutina", color = TapeRed) }
                }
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
    includeIndirect: Boolean,
): List<com.tapelog.app.domain.MuscleVolumeEntry> {
    val byId = exercises.associateBy { it.id }
    return MuscleVolumeWeighting.routineVolume(
        templates = routine.exercises,
        musclesByExercise = routine.exercises.mapNotNull { template ->
            byId[template.exerciseId]?.let { ex -> template.exerciseId to (ex.muscleGroup to ex.secondaryMuscleGroups) }
        }.toMap(),
        primaryWeight = primaryWeight,
        secondaryWeight = secondaryWeight,
        includeIndirect = includeIndirect,
    )
}

/** Series de una carpeta contabilizadas por grupo muscular individual. */
private data class MuscleSetCount(
    val muscle: MuscleGroup,
    val primarySets: Int,
    val secondarySets: Int,
) {
    val totalSets: Int get() = primarySets + secondarySets
}

/** Resumen agregado de todas las rutinas de una carpeta. */
private data class FolderSummary(
    val routines: Int,
    val exerciseBlocks: Int,
    val sets: Int,
    val seconds: Int,
    val muscleSets: List<MuscleSetCount>,
    val volume: List<MuscleVolumeEntry>,
) {
    val musclesWorked: Int get() = muscleSets.size

    companion object {
        val EMPTY = FolderSummary(routines = 0, exerciseBlocks = 0, sets = 0, seconds = 0, muscleSets = emptyList(), volume = emptyList())
    }
}

/**
 * Agrega todas las rutinas de una carpeta: series por músculo (principal y
 * secundarias por separado), volumen ponderado, total de series y duración.
 */
private fun buildFolderSummary(
    routines: List<WorkoutRoutineWithExercises>,
    exercises: List<ExerciseEntity>,
    primaryWeight: Double,
    secondaryWeight: Double,
    includeIndirect: Boolean,
): FolderSummary {
    if (routines.isEmpty()) return FolderSummary.EMPTY

    val byId = exercises.associateBy { it.id }
    val primarySets = mutableMapOf<MuscleGroup, Int>()
    val secondarySets = mutableMapOf<MuscleGroup, Int>()
    var exerciseBlocks = 0
    var sets = 0
    var seconds = 0

    routines.forEach { routine ->
        seconds += RoutineDurationEstimator.estimateSeconds(routine.exercises)
        routine.exercises.forEach { template ->
            exerciseBlocks += 1
            sets += template.targetSets
            val exercise = byId[template.exerciseId]
            if (exercise != null) {
                val primary = exercise.muscleGroup
                primarySets[primary] = (primarySets[primary] ?: 0) + template.targetSets
                exercise.secondaryMuscleGroups
                    .distinct()
                    .filter { it != primary }
                    .forEach { muscle -> secondarySets[muscle] = (secondarySets[muscle] ?: 0) + template.targetSets }
            }
        }
    }

    val muscleSets = (primarySets.keys + secondarySets.keys)
        .map { muscle -> MuscleSetCount(muscle, primarySets[muscle] ?: 0, secondarySets[muscle] ?: 0) }
        .sortedWith(
            compareByDescending<MuscleSetCount> { it.totalSets }
                .thenBy { it.muscle.displayName.lowercase(Locale.ROOT) },
        )

    val musclesByExercise = exercises.associate { exercise ->
        exercise.id to (exercise.muscleGroup to exercise.secondaryMuscleGroups)
    }
    val volume = MuscleVolumeWeighting.folderVolume(
        routines = routines,
        musclesByExercise = musclesByExercise,
        primaryWeight = primaryWeight,
        secondaryWeight = secondaryWeight,
        includeIndirect = includeIndirect,
    )

    return FolderSummary(
        routines = routines.size,
        exerciseBlocks = exerciseBlocks,
        sets = sets,
        seconds = seconds,
        muscleSets = muscleSets,
        volume = volume,
    )
}

/** Contabiliza las series de todas las rutinas de la carpeta por músculo. */
@Composable
private fun FolderSeriesDialog(name: String, summary: FolderSummary, onDismiss: () -> Unit) {
    val listMaxHeight = LocalConfiguration.current.screenHeightDp.dp * 0.45f
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Series por músculo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "«$name» · ${summary.routines} rutina${if (summary.routines == 1) "" else "s"} · ${summary.sets} serie${if (summary.sets == 1) "" else "s"} en total.",
                    color = TapeTextMuted,
                    fontSize = 12.sp,
                )
                if (summary.muscleSets.isEmpty()) {
                    Text("Añade ejercicios con grupos musculares para contabilizar series.", color = TapeTextMuted, fontSize = 12.sp)
                } else {
                    Column(
                        modifier = Modifier
                            .heightIn(max = listMaxHeight)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        summary.muscleSets.forEach { entry ->
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(entry.muscle.displayName, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                    Text(
                                        "Como principal: ${entry.primarySets}" +
                                            if (entry.secondarySets > 0) " · Como secundaria: ${entry.secondarySets}" else "",
                                        color = TapeTextMuted,
                                        fontSize = 11.sp,
                                    )
                                }
                                Text("${entry.totalSets} series", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
                Text(
                    "Cada serie se suma una vez por cada músculo que trabaja (principal y secundarios).",
                    color = TapeTextMuted,
                    fontSize = 11.sp,
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } },
    )
}

/** Datos agregados de la carpeta: rutinas, ejercicios, series, duración y músculos. */
@Composable
private fun FolderSummaryDialog(name: String, summary: FolderSummary, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Resumen de «$name»") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FolderSummaryRow("Rutinas", "${summary.routines}")
                FolderSummaryRow("Ejercicios en plantilla", "${summary.exerciseBlocks}")
                FolderSummaryRow("Series totales", "${summary.sets}")
                FolderSummaryRow("Duración estimada", folderDurationText(summary.seconds))
                FolderSummaryRow("Músculos trabajados", "${summary.musclesWorked}")
                Text(
                    "La duración suma todas las rutinas de la carpeta (ejecución y descansos).",
                    color = TapeTextMuted,
                    fontSize = 11.sp,
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } },
    )
}

@Composable
private fun FolderSummaryRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = TapeTextMuted, fontSize = 13.sp)
        Text(value, color = TapeText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

private fun folderDurationText(seconds: Int): String {
    if (seconds <= 0) return "—"
    val totalMinutes = seconds / 60
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (hours > 0) "$hours h $minutes min" else "$minutes min"
}

/** Alta o edición de la configuración de un ejercicio dentro de una rutina. */
private sealed interface RoutineExerciseTarget {
    data class Add(val routineId: Long, val exerciseId: Long) : RoutineExerciseTarget
    data class Edit(val template: WorkoutRoutineExerciseEntity) : RoutineExerciseTarget
}

/** Nombre y notas de la rutina. */
@Composable
private fun RoutineEditDialog(
    routine: WorkoutRoutineWithExercises,
    onDismiss: () -> Unit,
    onSave: (name: String, notes: String) -> Unit,
) {
    var name by remember(routine.routine.id) { mutableStateOf(routine.routine.name) }
    var notes by remember(routine.routine.id) { mutableStateOf(routine.routine.notes) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar rutina") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 80) name = it },
                    label = { Text("Nombre de la rutina *") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 1000) notes = it },
                    label = { Text("Notas · opcional") },
                    minLines = 3,
                )
                FormLegend(text = "El nombre es obligatorio (máx. 80 caracteres).")
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name.trim(), notes.trim()) }, enabled = name.isNotBlank()) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

/** Diálogo de exportación en formato de texto plano (rutina individual o carpeta completa). */
@Composable
private fun ExportTextDialog(
    title: String,
    text: String,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val maxHeight = LocalConfiguration.current.screenHeightDp.dp * 0.55f
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TapeCard,
        shape = RoundedCornerShape(16.dp),
        title = { Text(title, style = TapeType.SectionTitle, color = TapeText) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxHeight)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(text, style = TapeType.Body, color = TapeText)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText(title, text))
                onDismiss()
            }) { Text("Copiar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
