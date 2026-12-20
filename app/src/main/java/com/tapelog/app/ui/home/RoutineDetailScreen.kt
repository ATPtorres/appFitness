package com.tapelog.app.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tapelog.app.TapelogApp
import com.tapelog.app.core.Format
import com.tapelog.app.core.TapeCard
import com.tapelog.app.core.TapeGreen
import com.tapelog.app.core.TapeGreenSoft
import com.tapelog.app.core.TapeOutline
import com.tapelog.app.core.TapeRed
import com.tapelog.app.core.TapeRedSoft
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.core.TapeTextSecondary
import com.tapelog.app.core.TapeType
import com.tapelog.app.core.TapeYellow
import com.tapelog.app.core.TapeYellowSoft
import com.tapelog.app.core.fromKg
import com.tapelog.app.domain.RoutineDurationEstimator
import com.tapelog.app.ui.common.PrimaryButton
import com.tapelog.app.ui.common.ScreenScaffold
import com.tapelog.app.ui.common.SecondaryButton
import com.tapelog.app.ui.common.SectionCard
import com.tapelog.app.ui.common.StickyActionBar
import com.tapelog.app.ui.common.TapeIconBadge
import com.tapelog.app.ui.workout.MuscleVolumeDialog

@Composable
fun RoutineDetailScreen(
    routineId: Long,
    onBack: () -> Unit,
    onStarted: () -> Unit,
) {
    val context = LocalContext.current
    val container = remember { (context.applicationContext as TapelogApp).container }
    val vm: RoutinesViewModel = viewModel(
        factory = RoutinesViewModelFactory(
            container.workoutRepository,
            container.workoutRoutineRepository,
            container.profileStore,
        ),
    )
    val state by vm.state.collectAsStateWithLifecycle()
    val routine = state.routines.firstOrNull { it.routine.id == routineId }
    val hasActiveSession = state.activeSession != null
    var showVolume by remember { mutableStateOf(false) }

    ScreenScaffold(
        title = routine?.routine?.name ?: "Rutina",
        onBack = onBack,
        actions = {
            if (routine != null) {
                TextButton(onClick = onStarted) { Text("Entrenos", color = TapeYellow) }
            }
        },
        bottomBar = {
            if (routine != null) {
                StickyActionBar {
                    if (hasActiveSession) {
                        PrimaryButton(
                            text = "Ir al entrenamiento en curso",
                            onClick = onStarted,
                            icon = Icons.Default.FitnessCenter,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        PrimaryButton(
                            text = if (state.startingRoutineId == routine.routine.id) "Iniciando…" else "Iniciar rutina",
                            onClick = { vm.startRoutine(routine.routine.id, onStarted) },
                            enabled = state.startingRoutineId == null,
                            icon = Icons.Default.PlayArrow,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        },
    ) { padding ->
        when {
            routine == null && !state.loaded -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    Text("Cargando rutina…", color = TapeTextMuted, style = TapeType.Body)
                }
            }
            routine == null -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    Text("Esta rutina ya no existe.", color = TapeTextMuted, style = TapeType.Body)
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 14.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        SectionCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TapeIconBadge(Icons.Default.FitnessCenter, tint = TapeYellow, size = 46.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        routine.routine.name,
                                        color = TapeText,
                                        style = TapeType.SectionTitle,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        "${routine.exercises.size} ejercicios · ${routine.totalSets} series · ${RoutineDurationEstimator.format(routine.estimatedDurationSeconds)}",
                                        color = TapeTextMuted,
                                        style = TapeType.Caption,
                                    )
                                }
                            }
                            if (routine.routine.notes.isNotBlank()) {
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    routine.routine.notes,
                                    color = TapeTextSecondary,
                                    style = TapeType.Body,
                                )
                            }
                            SecondaryButton(
                                text = "Ver volumen muscular",
                                onClick = { showVolume = true },
                                icon = Icons.Default.BarChart,
                                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                            )
                            if (hasActiveSession) {
                                Spacer(Modifier.height(10.dp))
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(TapeGreenSoft)
                                        .padding(12.dp),
                                ) {
                                    Text(
                                        "Ya tienes un entrenamiento activo. Termínalo o descártalo antes de iniciar otro.",
                                        color = TapeGreen,
                                        style = TapeType.Caption,
                                    )
                                }
                            }
                        }
                    }

                    items(routine.exercises, key = { it.template.id }) { entry ->
                        RoutineExerciseCard(entry, index = routine.exercises.indexOf(entry) + 1)
                    }

                    state.error?.let { message ->
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = TapeRedSoft),
                                border = BorderStroke(1.dp, TapeRed.copy(alpha = 0.55f)),
                                shape = RoundedCornerShape(14.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            ) {
                                Row(
                                    Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        message,
                                        color = TapeRed,
                                        style = TapeType.Body,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(
                                        onClick = vm::clearError,
                                        colors = ButtonDefaults.textButtonColors(contentColor = TapeRed),
                                    ) { Text("Cerrar") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showVolume && routine != null) {
        MuscleVolumeDialog(
            title = "Volumen de «${routine.routine.name}»",
            entries = routine.muscleVolume,
            primaryWeight = state.primaryMuscleWeight,
            secondaryWeight = state.secondaryMuscleWeight,
            includeIndirect = state.includeIndirectMuscleVolume,
            onIncludeIndirectChange = vm::setIncludeIndirectMuscleVolume,
            onDismiss = { showVolume = false },
        )
    }
}

@Composable
private fun RoutineExerciseCard(entry: RoutineExerciseUi, index: Int) {
    val template = entry.template
    val exercise = entry.exercise
    val unit = exercise?.unit ?: com.tapelog.app.domain.model.WeightUnit.KG
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = TapeCard),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, TapeOutline),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(TapeYellowSoft),
                contentAlignment = Alignment.Center,
            ) {
                Text(index.toString(), color = TapeYellow, style = TapeType.CaptionStrong)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        exercise?.name ?: "Ejercicio",
                        color = TapeText,
                        style = TapeType.ItemTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (template.supersetGroupId != null) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(100.dp))
                                .background(TapeYellowSoft)
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text("SS", color = TapeYellow, style = TapeType.CaptionStrong)
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    exercise?.muscleGroup?.displayName ?: "Sin músculo",
                    color = TapeTextMuted,
                    style = TapeType.Caption,
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (template.isTimed) {
                        Icon(
                            Icons.Default.Timer,
                            contentDescription = null,
                            tint = TapeYellow,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        if (template.isTimed) {
                            "${template.targetSets} × ${template.targetDurationSeconds ?: 0} s"
                        } else {
                            "${template.targetSets} × ${template.targetReps}"
                        },
                        color = TapeText,
                        style = TapeType.Numeric,
                    )
                    template.suggestedWeightKg?.let { kg ->
                        Text(
                            " · ${Format.num(kg.fromKg(unit), 1)} ${unit.label}",
                            color = TapeTextSecondary,
                            style = TapeType.NumericSmall,
                        )
                    }
                    Text(
                        " · ${template.restSeconds}s descanso",
                        color = TapeTextMuted,
                        style = TapeType.Caption,
                    )
                }
            }
        }
    }
}
