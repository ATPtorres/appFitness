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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tapelog.app.TapelogApp
import com.tapelog.app.core.Format
import com.tapelog.app.core.TapeGreen
import com.tapelog.app.core.TapeOutline
import com.tapelog.app.core.TapeRed
import com.tapelog.app.core.TapeSurface
import com.tapelog.app.core.TapeSurfaceVariant
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.core.TapeYellow
import com.tapelog.app.core.fromKg
import com.tapelog.app.core.tabularBody
import com.tapelog.app.domain.RoutineDurationEstimator
import com.tapelog.app.ui.common.ScreenScaffold
import com.tapelog.app.ui.common.SectionCard
import com.tapelog.app.ui.common.StickyActionBar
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
                TextButton(onClick = onStarted) { Text("Entrenos") }
            }
        },
        bottomBar = {
            if (routine != null) {
                StickyActionBar {
                    if (hasActiveSession) {
                        Button(
                            onClick = onStarted,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = TapeGreen, contentColor = Color(0xFF06210F)),
                        ) { Text("Ir al entrenamiento en curso") }
                    } else {
                        Button(
                            onClick = { vm.startRoutine(routine.routine.id, onStarted) },
                            enabled = state.startingRoutineId == null,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = TapeYellow, contentColor = Color(0xFF1A1A1A)),
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(Modifier.size(6.dp))
                            Text(if (state.startingRoutineId == routine.routine.id) "Iniciando…" else "Iniciar rutina")
                        }
                    }
                }
            }
        },
    ) { padding ->
        when {
            routine == null && !state.loaded -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    Text("Cargando rutina…", color = TapeTextMuted)
                }
            }
            routine == null -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    Text("Esta rutina ya no existe.", color = TapeTextMuted)
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 14.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 14.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        SectionCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier.size(46.dp).clip(CircleShape).background(TapeYellow.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Default.FitnessCenter, contentDescription = null, tint = TapeYellow, modifier = Modifier.size(24.dp))
                                }
                                Spacer(Modifier.size(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        routine.routine.name,
                                        color = TapeText,
                                        fontSize = 21.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        "${routine.exercises.size} ejercicios · ${routine.totalSets} series · ${RoutineDurationEstimator.format(routine.estimatedDurationSeconds)}",
                                        color = TapeTextMuted,
                                        style = tabularBody,
                                    )
                                }
                            }
                            if (routine.routine.notes.isNotBlank()) {
                                Text(
                                    routine.routine.notes,
                                    color = TapeTextMuted,
                                    style = tabularBody,
                                    modifier = Modifier.padding(top = 10.dp),
                                )
                            }
                            TextButton(onClick = { showVolume = true }, modifier = Modifier.padding(top = 4.dp)) {
                                Text("Ver volumen muscular")
                            }
                            if (hasActiveSession) {
                                Text(
                                    "Ya tienes un entrenamiento activo. Termínalo o descártalo antes de iniciar otro.",
                                    color = TapeGreen,
                                    style = tabularBody,
                                    modifier = Modifier.padding(top = 10.dp),
                                )
                            }
                        }
                    }

                    items(routine.exercises, key = { it.template.id }) { entry ->
                        RoutineExerciseCard(entry, index = routine.exercises.indexOf(entry) + 1)
                    }

                    state.error?.let { message ->
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = TapeSurface),
                                border = BorderStroke(1.dp, TapeRed.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(message, color = TapeRed, style = tabularBody, modifier = Modifier.weight(1f))
                                    TextButton(onClick = vm::clearError) { Text("Cerrar") }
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
        colors = CardDefaults.cardColors(containerColor = TapeSurface),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, TapeOutline),
    ) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(TapeSurfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Text(index.toString(), color = TapeTextMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.size(10.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        exercise?.name ?: "Ejercicio",
                        color = TapeText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (template.supersetGroupId != null) {
                        Spacer(Modifier.size(6.dp))
                        Text(
                            "SS",
                            color = TapeYellow,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .background(TapeYellow.copy(alpha = 0.16f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                    }
                }
                Text(
                    exercise?.muscleGroup?.displayName ?: "Sin músculo",
                    color = TapeTextMuted,
                    fontSize = 11.sp,
                )
                Spacer(Modifier.size(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (template.isTimed) {
                        Icon(Icons.Default.Timer, contentDescription = null, tint = TapeYellow, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.size(3.dp))
                    }
                    Text(
                        if (template.isTimed) {
                            "${template.targetSets} × ${template.targetDurationSeconds ?: 0} s"
                        } else {
                            "${template.targetSets} × ${template.targetReps}"
                        },
                        color = TapeText,
                        fontSize = 12.sp,
                        style = tabularBody,
                    )
                    template.suggestedWeightKg?.let { kg ->
                        Text(
                            " · ${Format.num(kg.fromKg(unit), 1)} ${unit.label}",
                            color = TapeTextMuted,
                            fontSize = 12.sp,
                            style = tabularBody,
                        )
                    }
                    Text(" · ${template.restSeconds}s descanso", color = TapeTextMuted, fontSize = 11.sp)
                }
            }
        }
    }
}
