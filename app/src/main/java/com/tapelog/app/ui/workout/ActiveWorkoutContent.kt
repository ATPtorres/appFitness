package com.tapelog.app.ui.workout

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.tapelog.app.core.TapeBlue
import com.tapelog.app.core.TapeBg
import com.tapelog.app.core.TapeGreen
import com.tapelog.app.core.fromKg
import com.tapelog.app.core.toKg
import com.tapelog.app.core.TapeOutline
import com.tapelog.app.core.TapeRed
import com.tapelog.app.core.TapeSurface
import com.tapelog.app.core.TapeSurfaceVariant
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.core.TapeYellow
import com.tapelog.app.data.local.WorkoutSetEntity
import com.tapelog.app.domain.WorkoutReordering
import com.tapelog.app.ui.common.PlateSelectorDialog
import com.tapelog.app.domain.WorkoutTimerMath
import com.tapelog.app.domain.model.WeightUnit
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ActiveWorkoutContent(
    state: WorkoutUiState,
    nowMillis: Long,
    notificationsGranted: Boolean,
    onRequestNotifications: () -> Unit,
    onRequestAddExercise: () -> Unit,
    viewModel: WorkoutViewModel,
    modifier: Modifier = Modifier,
) {
    val session = state.activeSession ?: return
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var draggingId by remember { mutableStateOf<Long?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var lastAutoScroll by remember { mutableLongStateOf(0L) }

    var pendingExerciseDelete by remember { mutableStateOf<WorkoutExerciseUiItem?>(null) }
    var pendingSetDelete by remember { mutableStateOf<Pair<WorkoutExerciseUiItem, WorkoutSetEntity>?>(null) }
    var pendingLastSetDelete by remember { mutableStateOf<Pair<WorkoutExerciseUiItem, WorkoutSetEntity>?>(null) }
    var pendingDiscard by remember { mutableStateOf(false) }
    var replaceTarget by remember { mutableStateOf<WorkoutExerciseUiItem?>(null) }

    val exerciseIds = state.sessionItems.map { it.item.id }
    val exerciseIdsState = rememberUpdatedState(exerciseIds)
    val dragOffsetState = rememberUpdatedState(dragOffset)

    fun handleDrag(delta: Float, id: Long) {
        dragOffset += delta
        val layout = listState.layoutInfo
        val draggedInfo = layout.visibleItemsInfo.firstOrNull { it.key == id } ?: return
        val centers = exerciseIdsState.value.mapNotNull { exerciseId ->
            layout.visibleItemsInfo.firstOrNull { it.key == exerciseId }?.let { info ->
                exerciseId to (info.offset + info.size / 2f)
            }
        }
        val targetIndex = WorkoutReordering.targetIndex(centers, id, draggedInfo.offset + draggedInfo.size / 2f + dragOffset)
        val from = exerciseIdsState.value.indexOf(id)
        if (from >= 0 && targetIndex in exerciseIdsState.value.indices && targetIndex != from) {
            viewModel.moveExerciseTo(id, targetIndex)
            dragOffset = 0f
        }
        val now = System.currentTimeMillis()
        if (now - lastAutoScroll > 80L) {
            val center = draggedInfo.offset + draggedInfo.size / 2f + dragOffset
            when {
                center < layout.viewportStartOffset + 140 -> {
                    lastAutoScroll = now
                    scope.launch { listState.scrollBy(-28f) }
                }
                center > layout.viewportEndOffset - 220 -> {
                    lastAutoScroll = now
                    scope.launch { listState.scrollBy(28f) }
                }
            }
        }
    }

    Box(modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "session_header") {
                SessionHeader(
                    startedAt = session.startedAt,
                    elapsedMillis = WorkoutTimerMath.sessionElapsedMillis(session, nowMillis),
                    paused = session.pausedAt != null,
                    completedSets = state.sessionItems.sumOf { it.completedSets },
                    onPauseResume = if (session.pausedAt == null) viewModel::pauseSession else viewModel::resumeSession,
                )
            }

            if (session.pausedAt == null && (session.restEndAt != null || session.restRemainingMillis != null)) {
                stickyHeader(key = "rest_timer") {
                    RestTimerCard(
                        remainingMillis = WorkoutTimerMath.restRemainingMillis(session, nowMillis),
                        onAdjust = viewModel::adjustRest,
                        paused = false,
                        onPauseResume = if (session.restEndAt != null) viewModel::pauseRest else viewModel::resumeRest,
                        onSkip = viewModel::skipRest,
                    )
                }
            }

            if (!notificationsGranted) {
                item(key = "notifications") {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = TapeSurface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, TapeOutline),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Aviso de descanso", color = TapeText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Activa las notificaciones para oír y sentir el final del descanso con la pantalla bloqueada.",
                                color = TapeTextMuted,
                                fontSize = 12.sp,
                            )
                            OutlinedButton(onClick = onRequestNotifications, modifier = Modifier.fillMaxWidth()) {
                                Text("Activar alertas")
                            }
                        }
                    }
                }
            }

            if (state.sessionItems.isEmpty()) {
                item(key = "empty_session") {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = TapeSurface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, TapeOutline),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Empieza añadiendo un ejercicio.", color = TapeText, fontSize = 15.sp)
                            Text("Después podrás registrar series con un toque.", color = TapeTextMuted, fontSize = 12.sp)
                            Button(onClick = onRequestAddExercise, modifier = Modifier.fillMaxWidth()) {
                                Text("Agregar ejercicio")
                            }
                        }
                    }
                }
            }

            itemsIndexed(state.sessionItems, key = { _, item -> item.item.id }) { _, item ->
                WorkoutExerciseCard(
                    modifier = Modifier.animateItem(),
                    item = item,
                    collapsed = item.item.id in state.collapsedExerciseIds,
                    dragging = draggingId == item.item.id,
                    dragOffset = dragOffsetState.value,
                    onToggleCollapse = { viewModel.toggleExerciseCollapsed(item.item.id) },
                    onSaveSet = viewModel::saveSet,
                    onCompleteSet = viewModel::completeSet,
                    onUncompleteSet = viewModel::uncompleteSet,
                    onToggleSetType = viewModel::toggleSetType,
                    onToggleFailure = viewModel::toggleFailure,
                    onAddDrop = { set, displayWeight, reps ->
                        viewModel.addDrop(set, displayWeight, item.unit.name, reps)
                    },
                    onUpdateDrop = { set, index, displayWeight, reps ->
                        viewModel.updateDrop(set, index, displayWeight, item.unit.name, reps)
                    },
                    onToggleDropCompleted = { set, index, completed, displayWeight, reps ->
                        viewModel.setDropCompleted(set, index, completed, displayWeight, item.unit.name, reps)
                    },
                    onRemoveDrop = viewModel::removeDrop,
                    onAddSet = { viewModel.addSet(item.item.id) },
                    onDeleteSet = { set ->
                        if (set.hasData) pendingSetDelete = item to set else viewModel.deleteSet(set)
                    },
                    onDeleteLastSet = { set ->
                        if (set.hasData) pendingLastSetDelete = item to set else viewModel.deleteLastSet(item.item.id)
                    },
                    onSetUnit = { unit -> viewModel.setExerciseUnit(item.item, unit.name) },
                    barWeightKg = state.defaultBarWeightKg,
                    platesKg = state.availablePlatesKg,
                    onSaveNote = { note -> viewModel.saveExerciseNote(item.item, note) },
                    onSetRest = { seconds -> viewModel.setExerciseRest(item.item, seconds) },
                    onToggleSuperset = { viewModel.toggleSuperset(item.item) },
                    onReplace = { replaceTarget = item },
                    onDelete = { pendingExerciseDelete = item },
                    onDragStart = {
                        draggingId = item.item.id
                        dragOffset = 0f
                    },
                    onDrag = { delta -> handleDrag(delta, item.item.id) },
                    onDragEnd = {
                        draggingId = null
                        dragOffset = 0f
                    },
                )
            }

            item(key = "add_exercise_footer") {
                OutlinedButton(onClick = onRequestAddExercise, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Agregar ejercicio")
                }
            }
        }

        // Acciones de sesión siempre accesibles con el pulgar.
        Surface(
            color = TapeSurface,
            shadowElevation = 10.dp,
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
        ) {
            Row(
                Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = { pendingDiscard = true },
                    colors = ButtonDefaults.textButtonColors(contentColor = TapeRed),
                ) { Text("Descartar") }
                Button(
                    onClick = viewModel::finishSession,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = TapeYellow, contentColor = Color(0xFF1A1A1A)),
                ) { Text("Finalizar entrenamiento") }
            }
        }
    }

    pendingExerciseDelete?.let { target ->
        ConfirmDeleteDialog(
            title = "¿Eliminar este ejercicio?",
            message = "Se eliminarán «${target.exercise.name}» y todas sus series de esta sesión.",
            onConfirm = {
                viewModel.deleteExercise(target.item)
                pendingExerciseDelete = null
            },
            onDismiss = { pendingExerciseDelete = null },
        )
    }

    pendingSetDelete?.let { (target, set) ->
        ConfirmDeleteDialog(
            title = "¿Eliminar la serie ${set.setNumber}?",
            message = "La serie contiene datos registrados en «${target.exercise.name}». Esta acción no se puede deshacer.",
            onConfirm = {
                viewModel.deleteSet(set)
                pendingSetDelete = null
            },
            onDismiss = { pendingSetDelete = null },
        )
    }

    pendingLastSetDelete?.let { (target, set) ->
        ConfirmDeleteDialog(
            title = "¿Eliminar la última serie?",
            message = "La serie ${set.setNumber} de «${target.exercise.name}» contiene datos registrados. Esta acción no se puede deshacer.",
            onConfirm = {
                viewModel.deleteLastSet(target.item.id)
                pendingLastSetDelete = null
            },
            onDismiss = { pendingLastSetDelete = null },
        )
    }

    if (pendingDiscard) {
        ConfirmDeleteDialog(
            title = "¿Seguro que deseas descartar este entrenamiento?",
            message = "Esta acción no se puede deshacer. No se guardará en el historial, no afectará a las estadísticas y no generará PR.",
            confirmLabel = "Descartar",
            onConfirm = {
                pendingDiscard = false
                viewModel.discardSession()
            },
            onDismiss = { pendingDiscard = false },
        )
    }

    replaceTarget?.let { target ->
        ExercisePickerDialog(
            title = "Reemplazar «${target.exercise.name}»",
            exercises = state.exercises.filter { it.id != target.exercise.id },
            onSelect = { replacement ->
                viewModel.replaceExercise(target.item, replacement.id)
                replaceTarget = null
            },
            onDismiss = { replaceTarget = null },
        )
    }
}

@Composable
private fun SessionHeader(
    startedAt: Long,
    elapsedMillis: Long,
    paused: Boolean,
    completedSets: Int,
    onPauseResume: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = TapeSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, TapeOutline),
        shape = RoundedCornerShape(10.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    if (paused) "ENTRENAMIENTO EN PAUSA" else "SESIÓN EN CURSO",
                    color = if (paused) TapeRed else TapeTextMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp,
                )
                Text(
                    formatTimer(elapsedMillis),
                    color = TapeText,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "Inicio ${SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(startedAt))} · $completedSets series efectivas",
                    color = TapeTextMuted,
                    fontSize = 11.sp,
                )
            }
            IconButton(onClick = onPauseResume) {
                Icon(
                    if (paused) Icons.Default.PlayArrow else Icons.Default.Pause,
                    contentDescription = if (paused) "Reanudar" else "Pausar",
                    tint = if (paused) TapeGreen else TapeText,
                )
            }
        }
    }
}

@Composable
private fun RestTimerCard(
    remainingMillis: Long,
    paused: Boolean,
    onAdjust: (Int) -> Unit,
    onPauseResume: () -> Unit,
    onSkip: () -> Unit,
) {
    val finished = remainingMillis <= 0L
    Surface(color = TapeBg, modifier = Modifier.fillMaxWidth()) {
        Card(
            colors = CardDefaults.cardColors(containerColor = if (finished) Color(0xFF10281A) else TapeSurfaceVariant),
            border = androidx.compose.foundation.BorderStroke(1.dp, if (finished) TapeGreen else TapeYellow.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        ) {
            Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (finished) "DESCANSO TERMINADO" else "DESCANSO",
                            color = if (finished) TapeGreen else TapeTextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.6.sp,
                        )
                        Text(
                            if (finished) "A por la siguiente serie" else formatTimer(remainingMillis),
                            color = if (finished) TapeGreen else TapeText,
                            fontSize = if (finished) 18.sp else 32.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    OutlinedButton(onClick = { onAdjust(-15) }, modifier = Modifier.height(36.dp)) { Text("-15") }
                    Spacer(Modifier.width(4.dp))
                    OutlinedButton(onClick = { onAdjust(15) }, modifier = Modifier.height(36.dp)) { Text("+15") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onPauseResume) { Text(if (paused) "Reanudar" else "Pausar") }
                    TextButton(onClick = onSkip) { Text(if (finished) "Cerrar aviso" else "Saltar") }
                    Spacer(Modifier.weight(1f))
                    Text("El aviso se repite 3 veces", color = TapeTextMuted, fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
private fun WorkoutExerciseCard(
    modifier: Modifier,
    item: WorkoutExerciseUiItem,
    collapsed: Boolean,
    dragging: Boolean,
    dragOffset: Float,
    onToggleCollapse: () -> Unit,
    onSaveSet: (WorkoutSetEntity, Double?, String) -> Unit,
    onCompleteSet: (WorkoutSetEntity, Double?, String) -> Unit,
    onUncompleteSet: (WorkoutSetEntity, Double?, String) -> Unit,
    onToggleSetType: (WorkoutSetEntity) -> Unit,
    onToggleFailure: (WorkoutSetEntity) -> Unit,
    onAddDrop: (WorkoutSetEntity, Double, Int) -> Unit,
    onUpdateDrop: (WorkoutSetEntity, Int, Double?, Int?) -> Unit,
    onToggleDropCompleted: (WorkoutSetEntity, Int, Boolean, Double?, Int?) -> Unit,
    onRemoveDrop: (WorkoutSetEntity, Int) -> Unit,
    onAddSet: () -> Unit,
    onDeleteSet: (WorkoutSetEntity) -> Unit,
    onDeleteLastSet: (WorkoutSetEntity) -> Unit,
    onSetUnit: (WeightUnit) -> Unit,
    barWeightKg: Double,
    platesKg: List<Double>,
    onSaveNote: (String) -> Unit,
    onSetRest: (Int) -> Unit,
    onToggleSuperset: () -> Unit,
    onReplace: () -> Unit,
    onDelete: () -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
) {
    var menuOpen by remember(item.item.id) { mutableStateOf(false) }
    var showSettings by remember(item.item.id) { mutableStateOf(false) }
    var showRestDialog by remember(item.item.id) { mutableStateOf(false) }
    var note by remember(item.item.id, item.item.notes) { mutableStateOf(item.item.notes) }
    val unit = item.unit
    val previous = item.previousSets.filter { it.isCompleted }.sortedBy { it.setNumber }
    val cardColor by animateColorAsState(
        if (dragging) TapeSurfaceVariant else TapeSurface,
        animationSpec = tween(180),
        label = "cardColor",
    )
    val borderColor = when {
        dragging -> TapeYellow.copy(alpha = 0.7f)
        item.isPersonalRecord -> TapeGreen.copy(alpha = 0.65f)
        else -> TapeOutline
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .zIndex(if (dragging) 2f else 0f)
            .graphicsLayer {
                translationY = if (dragging) dragOffset else 0f
                scaleX = if (dragging) 1.012f else 1f
                scaleY = if (dragging) 1.012f else 1f
                shadowElevation = if (dragging) 14.dp.toPx() else 0f
            },
        colors = CardDefaults.cardColors(containerColor = cardColor),
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor),
        shape = RoundedCornerShape(10.dp),
    ) {
        Column(Modifier.fillMaxWidth().animateContentSize().padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .pointerInput(item.item.id) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { onDragStart() },
                                onDragEnd = { onDragEnd() },
                                onDragCancel = { onDragEnd() },
                                onDrag = { change, amount ->
                                    change.consume()
                                    onDrag(amount.y)
                                },
                            )
                        },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Default.DragHandle,
                        contentDescription = "Mantén pulsado para reordenar",
                        tint = if (dragging) TapeYellow else TapeTextMuted.copy(alpha = 0.7f),
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                item.exercise.name,
                                color = TapeText,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (item.isPersonalRecord) {
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    "PR",
                                    color = Color(0xFF06210F),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .background(TapeGreen, RoundedCornerShape(4.dp))
                                        .padding(horizontal = 4.dp, vertical = 1.dp),
                                )
                            }
                        }
                        Text(
                            buildString {
                                append("${item.exercise.muscleGroup.displayName} · ")
                                append("${item.completedSets}/${item.sets.size} series")
                                if (item.completedVolumeKg > 0.0) {
                                    append(" · ${formatNumber(item.completedVolumeKg)} kg")
                                }
                                if (item.completedTimedSeconds > 0) {
                                    append(" · ${formatSetDuration(item.completedTimedSeconds)}")
                                }
                                if (item.failureSets > 0) append(" · ${item.failureSets} al fallo")
                                if (item.dropSets > 0) append(" · ${item.dropSets} drops")
                            },
                            color = TapeTextMuted,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                UnitToggle(unit = unit, onToggle = onSetUnit)
                IconButton(onClick = onToggleCollapse, modifier = Modifier.size(34.dp)) {
                    Icon(
                        if (collapsed) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                        contentDescription = if (collapsed) "Expandir" else "Contraer",
                        tint = TapeTextMuted,
                    )
                }
                Box {
                    IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Opciones", tint = TapeTextMuted)
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Tiempo de descanso") },
                            leadingIcon = { Icon(Icons.Default.Timer, contentDescription = null) },
                            onClick = { menuOpen = false; showRestDialog = true },
                        )
                        DropdownMenuItem(
                            text = { Text("Reemplazar ejercicio") },
                            leadingIcon = { Icon(Icons.Default.SwapHoriz, contentDescription = null) },
                            onClick = { menuOpen = false; onReplace() },
                        )
                        DropdownMenuItem(
                            text = { Text(if (item.item.supersetGroupId == null) "Vincular superserie" else "Quitar superserie") },
                            onClick = { menuOpen = false; onToggleSuperset() },
                        )
                        DropdownMenuItem(
                            text = { Text("Eliminar ejercicio", color = TapeRed) },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = TapeRed) },
                            onClick = { menuOpen = false; onDelete() },
                        )
                    }
                }
            }

            if (collapsed) {
                if (item.sets.isEmpty()) {
                    Text("Sin series · toca para expandir", color = TapeTextMuted, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                }
            } else {
                Spacer(Modifier.height(8.dp))
                SetColumnHeader()
                item.sets.forEach { set ->
                    WorkoutSetRow(
                        set = set,
                        previous = previous.getOrNull(set.setNumber - 1),
                        unit = unit,
                        barWeightKg = barWeightKg,
                        platesKg = platesKg,
                        onAutoSave = onSaveSet,
                        onComplete = { edited, weight -> onCompleteSet(edited, weight, unit.name) },
                        onUncomplete = { edited, weight -> onUncompleteSet(edited, weight, unit.name) },
                        onToggleType = { onToggleSetType(set) },
                        onToggleFailure = { onToggleFailure(set) },
                        onAddDrop = { displayWeight, reps -> onAddDrop(set, displayWeight, reps) },
                        onUpdateDrop = { index, weight, reps -> onUpdateDrop(set, index, weight, reps) },
                        onToggleDropCompleted = { index, completed, weight, reps -> onToggleDropCompleted(set, index, completed, weight, reps) },
                        onRemoveDrop = { index -> onRemoveDrop(set, index) },
                        onDelete = { onDeleteSet(set) },
                    )
                }
                if (item.sets.isEmpty()) {
                    Text("Sin series. Añade la primera.", color = TapeTextMuted, fontSize = 12.sp, modifier = Modifier.padding(vertical = 6.dp))
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { item.sets.maxByOrNull { it.setNumber }?.let(onDeleteLastSet) },
                        enabled = item.sets.isNotEmpty(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("Última")
                    }
                    Button(
                        onClick = onAddSet,
                        modifier = Modifier.weight(1.2f),
                        colors = ButtonDefaults.buttonColors(containerColor = TapeBlue, contentColor = Color.White),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("Serie")
                    }
                }
                TextButton(onClick = { showSettings = !showSettings }, modifier = Modifier.align(Alignment.Start)) {
                    Text(
                        if (showSettings) "Ocultar ajustes" else "Ajustes del ejercicio",
                        color = TapeTextMuted,
                        fontSize = 12.sp,
                    )
                }
                if (showSettings) {
                    ExerciseSettings(
                        item = item,
                        note = note,
                        onNoteChange = { note = it },
                        onSaveNote = { onSaveNote(note) },
                        onSetRest = onSetRest,
                    )
                }
            }
        }
    }

    if (showRestDialog) {
        RestTimeDialog(
            currentSeconds = item.item.restSeconds,
            onDismiss = { showRestDialog = false },
            onConfirm = { seconds ->
                onSetRest(seconds)
                showRestDialog = false
            },
        )
    }
}

@Composable
private fun SetColumnHeader() {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("S", color = TapeTextMuted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(26.dp))
        Text("Anterior", color = TapeTextMuted, fontSize = 10.sp, modifier = Modifier.width(48.dp))
        Text("Peso", color = TapeTextMuted, fontSize = 10.sp, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Text("Reps/s", color = TapeTextMuted, fontSize = 10.sp, modifier = Modifier.weight(0.72f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Text("RIR", color = TapeTextMuted, fontSize = 10.sp, modifier = Modifier.weight(0.55f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Spacer(Modifier.width(70.dp))
    }
}

@Composable
private fun WorkoutSetRow(
    set: WorkoutSetEntity,
    previous: WorkoutSetEntity?,
    unit: WeightUnit,
    barWeightKg: Double,
    platesKg: List<Double>,
    onAutoSave: (WorkoutSetEntity, Double?, String) -> Unit,
    onComplete: (WorkoutSetEntity, Double?) -> Unit,
    onUncomplete: (WorkoutSetEntity, Double?) -> Unit,
    onToggleType: () -> Unit,
    onToggleFailure: () -> Unit,
    onAddDrop: (Double, Int) -> Unit,
    onUpdateDrop: (Int, Double?, Int?) -> Unit,
    onToggleDropCompleted: (Int, Boolean, Double?, Int?) -> Unit,
    onRemoveDrop: (Int) -> Unit,
    onDelete: () -> Unit,
) {
    val initialWeight = set.weightKg?.let { formatWeight(it, unit) }.orEmpty()
    var weight by remember(set.id, set.weightKg, unit) { mutableStateOf(initialWeight) }
    var reps by remember(set.id, set.repetitions) { mutableStateOf(set.repetitions?.toString().orEmpty()) }
    var duration by remember(set.id, set.durationSeconds) { mutableStateOf(set.durationSeconds?.toString().orEmpty()) }
    var rir by remember(set.id, set.rir) { mutableStateOf(set.rir?.let(::formatNumber).orEmpty()) }
    var trackingType by remember(set.id, set.trackingType) { mutableStateOf(set.trackingType) }
    var menuOpen by remember(set.id) { mutableStateOf(false) }
    var plateDialogOpen by remember(set.id) { mutableStateOf(false) }
    var dropDialogOpen by remember(set.id) { mutableStateOf(false) }

    val weightValue = weight.replace(',', '.').toDoubleOrNull()
    val repsValue = reps.toIntOrNull()
    val durationValue = duration.toIntOrNull()
    val rirValue = rir.replace(',', '.').toDoubleOrNull()
    val timed = trackingType == WorkoutSetEntity.TYPE_TIME
    val edited = set.copy(
        repetitions = if (timed) null else repsValue,
        durationSeconds = if (timed) durationValue else null,
        rir = rirValue,
        trackingType = trackingType,
    )

    LaunchedEffect(weight, reps, duration, rir, trackingType, set.isCompleted) {
        if (!set.isCompleted) {
            delay(280L)
            onAutoSave(edited, weightValue, unit.name)
        }
    }

    val completed = set.isCompleted
    val container by animateColorAsState(
        if (completed) Color(0xFF10281A) else TapeSurfaceVariant,
        animationSpec = tween(220),
        label = "setContainer",
    )
    val border by animateColorAsState(
        when {
            set.isFailure -> TapeRed
            completed -> TapeGreen
            else -> TapeOutline
        },
        animationSpec = tween(220),
        label = "setBorder",
    )
    val checkScale by animateFloatAsState(if (completed) 1f else 0.86f, animationSpec = tween(180), label = "checkScale")
    val canComplete = if (timed) (durationValue ?: 0) > 0 else (repsValue != null && repsValue >= 0)

    Column(Modifier.fillMaxWidth()) {
    Row(
        Modifier.fillMaxWidth()
            .padding(vertical = 2.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(container)
            .border(1.dp, border, RoundedCornerShape(8.dp))
            .padding(horizontal = 3.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            Box(
                Modifier
                    .width(28.dp)
                    .height(40.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        when {
                            set.isFailure -> TapeRed.copy(alpha = 0.2f)
                            set.isWarmup -> TapeBlue.copy(alpha = 0.22f)
                            else -> TapeSurface
                        }
                    )
                    .clickable { menuOpen = true },
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        set.setNumber.toString(),
                        color = when {
                            set.isFailure -> TapeRed
                            set.isWarmup -> TapeBlue
                            completed -> TapeGreen
                            timed -> TapeYellow
                            else -> TapeTextMuted
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    val marker = when {
                        set.isWarmup -> "W"
                        set.isFailure -> "F"
                        else -> null
                    }
                    val markerColor = when {
                        set.isWarmup -> TapeBlue
                        set.isFailure -> TapeRed
                        else -> TapeTextMuted
                    }
                    if (marker != null || set.isDropSet) {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            if (marker != null) {
                                Text(marker, color = markerColor, fontSize = 7.sp, fontWeight = FontWeight.Bold, lineHeight = 7.sp)
                            }
                            if (set.isDropSet) {
                                Text("D", color = TapeYellow, fontSize = 7.sp, fontWeight = FontWeight.Bold, lineHeight = 7.sp)
                            }
                        }
                    }
                }
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(if (timed) "Registrar por repeticiones" else "Registrar por tiempo") },
                    leadingIcon = { if (!timed) Icon(Icons.Default.Timer, contentDescription = null) },
                    enabled = !completed,
                    onClick = {
                        menuOpen = false
                        trackingType = if (timed) WorkoutSetEntity.TYPE_REPS else WorkoutSetEntity.TYPE_TIME
                    },
                )
                DropdownMenuItem(
                    text = { Text(if (set.isWarmup) "Marcar efectiva" else "Marcar calentamiento") },
                    leadingIcon = { Text(if (set.isWarmup) "🎯" else "🫀", fontSize = 16.sp) },
                    onClick = { menuOpen = false; onToggleType() },
                )
                DropdownMenuItem(
                    text = { Text(if (set.isFailure) "Quitar marca de fallo" else "Marcar al fallo") },
                    enabled = !set.isWarmup && !timed,
                    leadingIcon = { if (!timed) Icon(Icons.Default.Whatshot, contentDescription = null, tint = TapeRed) },
                    onClick = { menuOpen = false; onToggleFailure() },
                )
                DropdownMenuItem(
                    text = { Text(if (set.isDropSet) "Editar dropset (${set.drops.size})" else "Añadir dropset") },
                    enabled = !timed,
                    leadingIcon = { if (!timed) Icon(Icons.Default.TrendingDown, contentDescription = null, tint = TapeYellow) },
                    onClick = { menuOpen = false; dropDialogOpen = true },
                )
                DropdownMenuItem(
                    text = { Text("Eliminar serie", color = TapeRed) },
                    onClick = { menuOpen = false; onDelete() },
                )
            }
        }
        Text(
            formatPreviousSet(previous, unit),
            color = if (completed) TapeGreen.copy(alpha = 0.85f) else TapeTextMuted,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(48.dp),
        )
        CompactNumberField(
            value = weight,
            onValueChange = { weight = it },
            modifier = Modifier.weight(1f),
            enabled = !completed,
            completed = completed,
            contentDescription = "Peso",
        )
        IconButton(
            onClick = { plateDialogOpen = true },
            enabled = !completed,
            modifier = Modifier.size(30.dp),
        ) {
            Icon(
                Icons.Default.AddCircle,
                contentDescription = "Añadir discos",
                tint = if (completed) TapeTextMuted.copy(alpha = 0.4f) else TapeBlue,
                modifier = Modifier.size(22.dp),
            )
        }
        CompactNumberField(
            value = if (timed) duration else reps,
            onValueChange = { raw ->
                if (timed) duration = raw.filter { it.isDigit() }.take(5)
                else reps = raw.filter { ch -> ch.isDigit() }.take(4)
            },
            allowDecimal = false,
            modifier = Modifier.weight(0.72f),
            enabled = !completed,
            completed = completed,
            contentDescription = if (timed) "Duración en segundos" else "Repeticiones",
        )
        CompactNumberField(
            value = rir,
            onValueChange = { raw ->
                val parsed = raw.toDoubleOrNull()
                if (raw.isEmpty() || parsed == null || parsed in 0.0..10.0) rir = raw
            },
            modifier = Modifier.weight(0.55f),
            enabled = !completed,
            completed = completed,
            contentDescription = "RIR",
        )
        Box(
            modifier = Modifier
                .size(40.dp)
                .graphicsLayer { scaleX = checkScale; scaleY = checkScale }
                .clip(CircleShape)
                .background(if (completed) TapeGreen else TapeSurface)
                .border(1.dp, if (completed) TapeGreen else TapeOutline, CircleShape)
                .clickable(enabled = completed || canComplete) {
                    if (completed) onUncomplete(edited, weightValue) else onComplete(edited, weightValue)
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Default.Check,
                contentDescription = if (completed) "Desmarcar serie" else "Completar serie",
                tint = if (completed) Color(0xFF06210F) else TapeTextMuted.copy(alpha = 0.55f),
                modifier = Modifier.size(24.dp),
            )
        }
    }

    var dropsExpanded by remember(set.id) { mutableStateOf(true) }
    if (set.isDropSet) {
        Row(
            Modifier.fillMaxWidth()
                .padding(start = 30.dp, top = 2.dp, bottom = 2.dp)
                .clip(RoundedCornerShape(6.dp))
                .clickable { dropsExpanded = !dropsExpanded }
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Default.TrendingDown, contentDescription = "Dropset", tint = TapeYellow, modifier = Modifier.size(13.dp))
            Text(
                "Dropset · ${set.drops.size} bajada${if (set.drops.size == 1) "" else "s"}",
                color = TapeYellow.copy(alpha = 0.9f),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Icon(
                if (dropsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (dropsExpanded) "Ocultar drops" else "Mostrar drops",
                tint = TapeYellow,
                modifier = Modifier.size(14.dp),
            )
        }
        if (dropsExpanded) {
            Column(Modifier.fillMaxWidth().padding(start = 30.dp, bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                set.drops.forEachIndexed { index, drop ->
                    DropSetRow(
                        index = index,
                        drop = drop,
                        parentFailure = set.isFailure,
                        unit = unit,
                        barWeightKg = barWeightKg,
                        platesKg = platesKg,
                        onSave = { weightKgDisplay, repsValue -> onUpdateDrop(index, weightKgDisplay, repsValue) },
                        onToggleCompleted = { completed, weightKgDisplay, repsValue -> onToggleDropCompleted(index, completed, weightKgDisplay, repsValue) },
                        onDelete = { onRemoveDrop(index) },
                    )
                }
            }
        }
    }
    }

    if (dropDialogOpen) {
        DropSetDialog(
            set = set,
            unit = unit,
            onAdd = onAddDrop,
            onRemove = onRemoveDrop,
            onDismiss = { dropDialogOpen = false },
        )
    }

    if (plateDialogOpen) {
        PlateSelectorDialog(
            initialWeightDisplay = weight,
            unit = unit,
            barWeightKg = barWeightKg,
            availablePlatesKg = platesKg,
            onDismiss = { plateDialogOpen = false },
            onConfirm = { displayWeight, selectedUnit ->
                val converted = displayWeight.toKg(selectedUnit).fromKg(unit)
                weight = formatNumber(converted)
                plateDialogOpen = false
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExerciseSettings(
    item: WorkoutExerciseUiItem,
    note: String,
    onNoteChange: (String) -> Unit,
    onSaveNote: () -> Unit,
    onSetRest: (Int) -> Unit,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Descanso automático", color = TapeTextMuted, fontSize = 11.sp)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(30, 60, 90, 120, 180).forEach { seconds ->
                FilterChip(
                    selected = item.item.restSeconds == seconds,
                    onClick = { onSetRest(seconds) },
                    label = { Text("${seconds}s", fontSize = 11.sp) },
                )
            }
        }
        OutlinedTextField(
            value = note,
            onValueChange = onNoteChange,
            label = { Text("Nota del ejercicio") },
            minLines = 1,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TextButton(onClick = onSaveNote) { Text("Guardar nota") }
            if (item.item.supersetGroupId != null) {
                Text("Superserie: ${item.item.supersetGroupId}", color = TapeTextMuted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun DropSetRow(
    index: Int,
    drop: com.tapelog.app.domain.model.SetDrop,
    parentFailure: Boolean,
    unit: WeightUnit,
    barWeightKg: Double,
    platesKg: List<Double>,
    onSave: (Double?, Int?) -> Unit,
    onToggleCompleted: (Boolean, Double?, Int?) -> Unit,
    onDelete: () -> Unit,
) {
    val initialWeight = if (drop.weightKg > 0.0) formatWeight(drop.weightKg, unit) else ""
    var weight by remember(index, drop.weightKg, unit) { mutableStateOf(initialWeight) }
    var reps by remember(index, drop.repetitions) { mutableStateOf(if (drop.repetitions > 0) drop.repetitions.toString() else "") }
    var plateDialogOpen by remember(index) { mutableStateOf(false) }
    val weightValue = weight.replace(',', '.').toDoubleOrNull()
    val repsValue = reps.toIntOrNull()

    LaunchedEffect(weight, reps, drop.isCompleted) {
        if (!drop.isCompleted) {
            delay(280L)
            onSave(weightValue, repsValue)
        }
    }

    val completed = drop.isCompleted
    val container by animateColorAsState(
        if (completed) Color(0xFF10281A) else TapeSurfaceVariant.copy(alpha = 0.7f),
        animationSpec = tween(180), label = "dropContainer$index"
    )
    val border by animateColorAsState(
        if (completed) TapeGreen else TapeOutline, animationSpec = tween(180), label = "dropBorder$index"
    )
    val checkScale by animateFloatAsState(if (completed) 1f else 0.86f, animationSpec = tween(150), label = "dropCheck$index")
    val canComplete = (repsValue ?: 0) > 0

    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(container)
            .border(1.dp, border, RoundedCornerShape(8.dp))
            .padding(horizontal = 4.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(24.dp)) {
            Text("D${index + 1}", color = TapeYellow, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            if (parentFailure) {
                Text("F", color = TapeRed, fontSize = 7.sp, fontWeight = FontWeight.Bold, lineHeight = 7.sp)
            }
        }
        CompactNumberField(
            value = weight,
            onValueChange = { weight = it },
            modifier = Modifier.weight(1f),
            enabled = !completed,
            completed = completed,
            contentDescription = "Peso drop",
        )
        IconButton(onClick = { plateDialogOpen = true }, enabled = !completed, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Default.AddCircle, contentDescription = "Discos", tint = if (completed) TapeTextMuted.copy(alpha = 0.4f) else TapeBlue, modifier = Modifier.size(18.dp))
        }
        CompactNumberField(
            value = reps,
            onValueChange = { reps = it.filter { ch -> ch.isDigit() }.take(4) },
            allowDecimal = false,
            modifier = Modifier.weight(0.7f),
            enabled = !completed,
            completed = completed,
            contentDescription = "Reps drop",
        )
        Box(
            modifier = Modifier
                .size(34.dp)
                .graphicsLayer { scaleX = checkScale; scaleY = checkScale }
                .clip(CircleShape)
                .background(if (completed) TapeGreen else TapeSurface)
                .border(1.dp, if (completed) TapeGreen else TapeOutline, CircleShape)
                .clickable(enabled = completed || canComplete) { onToggleCompleted(!completed, weightValue, repsValue) },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Default.Check,
                contentDescription = if (completed) "Desmarcar drop" else "Completar drop",
                tint = if (completed) Color(0xFF06210F) else TapeTextMuted.copy(alpha = 0.55f),
                modifier = Modifier.size(20.dp),
            )
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Default.Delete, contentDescription = "Eliminar drop", tint = TapeRed, modifier = Modifier.size(16.dp))
        }
    }

    if (plateDialogOpen) {
        PlateSelectorDialog(
            initialWeightDisplay = weight,
            unit = unit,
            barWeightKg = barWeightKg,
            availablePlatesKg = platesKg,
            onDismiss = { plateDialogOpen = false },
            onConfirm = { displayWeight, selectedUnit ->
                val converted = displayWeight.toKg(selectedUnit).fromKg(unit)
                weight = formatNumber(converted)
                plateDialogOpen = false
            },
        )
    }
}

@Composable
private fun RestTimeDialog(
    currentSeconds: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var minutes by remember(currentSeconds) { mutableStateOf((currentSeconds / 60).toString()) }
    var seconds by remember(currentSeconds) { mutableStateOf((currentSeconds % 60).toString()) }
    val total = ((minutes.toIntOrNull() ?: 0).coerceAtLeast(0) * 60) + ((seconds.toIntOrNull() ?: 0).coerceAtLeast(0))
    val valid = total in 0..3600

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tiempo de descanso") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Ajusta cuánto descansarás al terminar una serie de este ejercicio.", color = TapeTextMuted, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = minutes,
                        onValueChange = { minutes = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text("Minutos") },
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = seconds,
                        onValueChange = { seconds = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text("Segundos") },
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(60, 90, 120, 180).forEach { preset ->
                        FilterChip(
                            selected = total == preset,
                            onClick = {
                                minutes = (preset / 60).toString()
                                seconds = (preset % 60).toString()
                            },
                            label = { Text("${preset / 60}m${if (preset % 60 == 0) "" else " ${preset % 60}s"}") },
                        )
                    }
                }
                Text("Total: ${total}s", color = TapeTextMuted, fontSize = 12.sp)
            }
        },
        confirmButton = { TextButton(onClick = { if (valid) onConfirm(total) }, enabled = valid) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
