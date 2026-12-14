package com.tapelog.app.ui.workout

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.ui.common.PrimaryButton
import com.tapelog.app.ui.common.ScreenScaffold
import com.tapelog.app.ui.common.SectionCard
import com.tapelog.app.ui.common.StickyActionBar
import kotlinx.coroutines.delay

@SuppressLint("InlinedApi")
@Composable
fun ActiveWorkoutScreen(
    viewModel: WorkoutViewModel,
    onBack: () -> Unit,
) {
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

    var showCreateExercise by remember { mutableStateOf(false) }
    var showAddExercise by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.refreshActiveSession() }

    val active = state.activeSession

    // Mantener pantalla encendida durante el entrenamiento activo.
    val activity = context as? android.app.Activity
    DisposableEffect(active != null, activity) {
        if (active != null) activity?.window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { activity?.window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    ScreenScaffold(
        title = if (active != null) "Entrenamiento" else "Entrenar",
        onBack = onBack,
        bottomBar = {
            if (active == null) {
                StickyActionBar {
                    PrimaryButton(text = "Empezar nuevo entrenamiento", onClick = viewModel::startSession)
                }
            }
        },
    ) { padding ->
        if (active != null) {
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
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SectionCard(title = "Sesión libre") {
                    Text("Registra series con un toque, ajusta el peso y controla el descanso sin salir de la pantalla.")
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "También puedes iniciar una rutina desde la pantalla de Rutinas.",
                        color = TapeTextMuted,
                    )
                }
            }
        }
    }

    if (showCreateExercise) {
        ExerciseEditorDialog(
            onDismiss = { showCreateExercise = false },
            onSave = { name, muscle, secondary, unit, category ->
                viewModel.createExercise(name, muscle, secondary, preferredUnit = unit.name, category = category)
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
        androidx.compose.material3.AlertDialog(
            onDismissRequest = viewModel::dismissSummary,
            title = { Text("Resumen del entrenamiento") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Duración: ${formatTimer(summary.durationMillis)}")
                    Text("Volumen: ${formatNumber(summary.volumeKg)} kg")
                    Text("Series efectivas: ${summary.completedSets}")
                    if (summary.totalTimedSeconds > 0) {
                        Text("Tiempo en series: ${formatTimer(summary.totalTimedSeconds * 1000L)}")
                    }
                    Text("Récords: ${summary.records}")
                    summary.averageRir?.let { Text("RIR medio: ${formatNumber(it)}") }
                    summary.previousVolumeKg?.let { previous ->
                        val delta = summary.volumeDeltaPercent
                        Text("Anterior: ${formatNumber(previous)} kg · ${delta?.let { formatNumber(it) + "%" } ?: "—"}")
                    }
                    summary.previousCompletedSets?.let { Text("Series anteriores: $it") }
                }
            },
            confirmButton = { androidx.compose.material3.TextButton(onClick = viewModel::dismissSummary) { Text("Listo") } },
        )
    }

    state.error?.let { error ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = viewModel::clearError,
            title = { Text("No se pudo completar la acción") },
            text = { Text(error) },
            confirmButton = { androidx.compose.material3.TextButton(onClick = viewModel::clearError) { Text("Entendido") } },
        )
    }
}
