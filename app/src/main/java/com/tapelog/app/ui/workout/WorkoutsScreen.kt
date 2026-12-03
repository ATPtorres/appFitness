package com.tapelog.app.ui.workout

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.tapelog.app.core.TapeRed
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.data.local.WorkoutRoutineExerciseEntity
import com.tapelog.app.ui.common.ScreenScaffold
import com.tapelog.app.ui.common.SectionCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

@SuppressLint("InlinedApi") // Solo se solicita en Android 13+; antes el permiso está concedido.
@Composable
fun WorkoutsScreen(viewModel: WorkoutViewModel) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var notificationsGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED,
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
    var routinePickerFor by remember { mutableStateOf<Long?>(null) }
    var showCreateRoutine by remember { mutableStateOf(false) }
    var newRoutineName by remember { mutableStateOf("") }
    var routineTarget by remember { mutableStateOf<Pair<Long, Long>?>(null) }
    var routineSets by remember { mutableStateOf("3") }
    var routineReps by remember { mutableStateOf("8-12") }
    var routineWeight by remember { mutableStateOf("") }
    var routineRest by remember { mutableStateOf("90") }
    var pendingRoutineRemoval by remember { mutableStateOf<WorkoutRoutineExerciseEntity?>(null) }

    ScreenScaffold(title = "Entrenamientos") { padding ->
        val active = state.activeSession
        if (active != null && !showAnalytics) {
            ActiveWorkoutContent(
                state = state,
                nowMillis = nowMillis,
                notificationsGranted = notificationsGranted,
                onRequestNotifications = { notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS) },
                onRequestAddExercise = { showAddExercise = true },
                viewModel = viewModel,
                modifier = Modifier.fillMaxSize().padding(padding),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        TextButton(onClick = { showAnalytics = false }) {
                            Text(if (showAnalytics) "← Entrenamientos" else "Entrenamientos", fontWeight = FontWeight.SemiBold)
                        }
                        TextButton(onClick = { showAnalytics = true }) {
                            Text("Estadísticas", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                if (showAnalytics) {
                    item { WorkoutAnalyticsContent(rows = state.analyticsRows, sessions = state.sessions) }
                } else {
                    item {
                        SectionCard(title = "Entrenamiento") {
                            Text("Registra series con un toque, ajusta el peso y controla el descanso sin salir de la pantalla.")
                            Spacer(Modifier.height(8.dp))
                            Button(onClick = viewModel::startSession, modifier = Modifier.fillMaxWidth()) {
                                Text("Empezar nuevo entrenamiento")
                            }
                        }
                    }
                    item {
                        SectionCard(title = "Rutinas") {
                            OutlinedButton(onClick = { showCreateRoutine = true }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(Modifier.padding(horizontal = 2.dp))
                                Text("Crear rutina")
                            }
                            if (state.routines.isEmpty()) {
                                Text("Guarda plantillas para iniciar entrenamientos más rápido.", color = TapeTextMuted)
                            }
                            state.routines.forEach { routine ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(routine.routine.name, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                        Text(
                                            "${routine.exercises.size} ejercicios",
                                            color = TapeTextMuted,
                                            fontSize = 12.sp,
                                        )
                                    }
                                    if (routine.routine.notes.isNotBlank()) {
                                        Text(routine.routine.notes, color = TapeTextMuted, fontSize = 12.sp)
                                    }
                                    routine.exercises.sortedBy { it.orderIndex }.forEachIndexed { index, template ->
                                        val exerciseName = state.exercises.firstOrNull { it.id == template.exerciseId }?.name
                                            ?: "Ejercicio"
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Column(Modifier.weight(1f)) {
                                                Text("• $exerciseName", fontSize = 13.sp)
                                                Text(
                                                    "${template.targetSets} × ${template.targetReps} · ${template.restSeconds}s",
                                                    color = TapeTextMuted,
                                                    fontSize = 11.sp,
                                                )
                                            }
                                            if (index < routine.exercises.size - 1) {
                                                TextButton(onClick = {
                                                    viewModel.toggleRoutineSuperset(routine.routine.id, template.id)
                                                }) {
                                                    Text(if (template.supersetGroupId == null) "Superserie ↓" else "Quitar grupo", fontSize = 11.sp)
                                                }
                                            }
                                            IconButton(onClick = { pendingRoutineRemoval = template }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Quitar ejercicio", tint = TapeRed)
                                            }
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        TextButton(onClick = { viewModel.startRoutine(routine.routine.id) }) { Text("Iniciar") }
                                        TextButton(onClick = { routinePickerFor = routine.routine.id }) { Text("Añadir ejercicio") }
                                        TextButton(onClick = { viewModel.duplicateRoutine(routine.routine.id) }) { Text("Duplicar") }
                                        TextButton(onClick = { viewModel.deleteRoutine(routine.routine.id) }) {
                                            Text("Eliminar", color = TapeRed)
                                        }
                                    }
                                    HorizontalDivider()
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
                                            Text(exercise.name, fontSize = 14.sp)
                                            Text(
                                                "${exercise.muscleGroup.displayName} · ${exercise.unit.label}",
                                                color = TapeTextMuted,
                                                fontSize = 12.sp,
                                            )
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
                            if (recent.isEmpty()) {
                                Text("Tus entrenamientos completados aparecerán aquí.", color = TapeTextMuted)
                            }
                            recent.forEach { session ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.getDefault()).format(Date(session.startedAt)),
                                        fontSize = 13.sp,
                                    )
                                    TextButton(onClick = { viewModel.duplicateSession(session.id) }) { Text("Repetir") }
                                }
                            }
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
            text = {
                OutlinedTextField(
                    value = newRoutineName,
                    onValueChange = { newRoutineName = it },
                    label = { Text("Nombre") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.createRoutine(newRoutineName)
                        newRoutineName = ""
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
        val targetUnit = state.exercises.firstOrNull { it.id == target.second }?.unit?.name
            ?: state.preferredUnit.name
        AlertDialog(
            onDismissRequest = { routineTarget = null },
            title = { Text("Configurar ejercicio de rutina") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = routineSets,
                        onValueChange = { routineSets = it },
                        label = { Text("Series") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = routineReps,
                        onValueChange = { routineReps = it },
                        label = { Text("Repeticiones objetivo") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = routineWeight,
                        onValueChange = { routineWeight = it },
                        label = { Text("Peso sugerido ($targetUnit) · opcional") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = routineRest,
                        onValueChange = { routineRest = it },
                        label = { Text("Descanso (segundos)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.addExerciseToRoutine(
                            target.first,
                            target.second,
                            routineSets.toIntOrNull() ?: 3,
                            routineReps,
                            routineWeight.replace(',', '.').toDoubleOrNull(),
                            targetUnit,
                            routineRest.toIntOrNull() ?: 90,
                        )
                        routineTarget = null
                        routineSets = "3"
                        routineReps = "8-12"
                        routineWeight = ""
                        routineRest = "90"
                    },
                    enabled = (routineSets.toIntOrNull() ?: 0) in 1..20 && routineReps.isNotBlank() &&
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
            onConfirm = {
                viewModel.removeExerciseFromRoutine(template)
                pendingRoutineRemoval = null
            },
            onDismiss = { pendingRoutineRemoval = null },
        )
    }

    if (showCreateExercise) {
        CreateExerciseDialog(
            onDismiss = { showCreateExercise = false },
            onCreate = { name, muscle, unit ->
                viewModel.createExercise(name, muscle, preferredUnit = unit.name)
                showCreateExercise = false
            },
        )
    }

    if (showAddExercise) {
        ExercisePickerDialog(
            title = "Agregar ejercicio",
            exercises = state.exercises,
            onSelect = {
                viewModel.addExercise(it.id)
                showAddExercise = false
            },
            onDismiss = { showAddExercise = false },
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
                    summary.averageRir?.let { Text("RIR medio: ${formatNumber(it)}") }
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

    state.error?.let { error ->
        AlertDialog(
            onDismissRequest = viewModel::clearError,
            title = { Text("No se pudo completar la acción") },
            text = { Text(error) },
            confirmButton = { TextButton(onClick = viewModel::clearError) { Text("Entendido") } },
        )
    }
}
