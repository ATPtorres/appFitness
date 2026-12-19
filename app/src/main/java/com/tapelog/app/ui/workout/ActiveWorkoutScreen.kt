package com.tapelog.app.ui.workout

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.tapelog.app.core.TapeCard
import com.tapelog.app.core.TapeElevated
import com.tapelog.app.core.TapeOutline
import com.tapelog.app.core.TapeSurface
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextSecondary
import com.tapelog.app.core.TapeType
import com.tapelog.app.core.TapeYellow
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
                    PrimaryButton(
                        text = "Empezar nuevo entrenamiento",
                        onClick = viewModel::startSession,
                        icon = Icons.Default.PlayArrow,
                        modifier = Modifier.fillMaxWidth(),
                    )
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
            IdleWorkoutContent(modifier = Modifier.fillMaxSize().padding(padding))
        }
    }

    if (showCreateExercise) {
        ExerciseEditorDialog(
            onDismiss = { showCreateExercise = false },
            onSave = { name, muscle, secondary, unit, category, description ->
                viewModel.createExercise(name, muscle, secondary, preferredUnit = unit.name, category = category, description = description)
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
            containerColor = TapeCard,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Resumen del entrenamiento", style = TapeType.SectionTitle, color = TapeText) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Duración: ${formatTimer(summary.durationMillis)}", style = TapeType.Body, color = TapeText)
                    Text("Volumen: ${formatNumber(summary.volumeKg)} kg", style = TapeType.Body, color = TapeText)
                    Text("Series efectivas: ${summary.completedSets}", style = TapeType.Body, color = TapeText)
                    if (summary.totalTimedSeconds > 0) {
                        Text("Tiempo en series: ${formatTimer(summary.totalTimedSeconds * 1000L)}", style = TapeType.Body, color = TapeText)
                    }
                    Text("Récords: ${summary.records}", style = TapeType.Body, color = TapeText)
                    summary.averageRir?.let { Text("RIR medio: ${formatNumber(it)}", style = TapeType.Body, color = TapeText) }
                    summary.previousVolumeKg?.let { previous ->
                        val delta = summary.volumeDeltaPercent
                        Text(
                            "Anterior: ${formatNumber(previous)} kg · ${delta?.let { formatNumber(it) + "%" } ?: "—"}",
                            style = TapeType.Body,
                            color = TapeTextSecondary,
                        )
                    }
                    summary.previousCompletedSets?.let { Text("Series anteriores: $it", style = TapeType.Body, color = TapeTextSecondary) }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::dismissSummary) { Text("Listo", style = TapeType.Label) }
            },
        )
    }

    state.error?.let { error ->
        AlertDialog(
            onDismissRequest = viewModel::clearError,
            containerColor = TapeCard,
            shape = RoundedCornerShape(22.dp),
            title = { Text("No se pudo completar la acción", style = TapeType.SectionTitle, color = TapeText) },
            text = { Text(error, style = TapeType.Body, color = TapeTextSecondary) },
            confirmButton = {
                TextButton(onClick = viewModel::clearError) { Text("Entendido", style = TapeType.Label) }
            },
        )
    }
}

@Composable
private fun IdleWorkoutContent(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Spacer(Modifier.height(4.dp))
        SectionCard(title = "Sesión libre") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(TapeYellow.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.FitnessCenter, contentDescription = null, tint = TapeYellow, modifier = Modifier.size(23.dp))
                }
                Spacer(Modifier.size(12.dp))
                Text(
                    "Registra series con un toque, ajusta el peso y controla el descanso sin salir de la pantalla.",
                    style = TapeType.Body,
                    color = TapeText,
                )
            }
            Spacer(Modifier.height(14.dp))
            IdleFeatureRow(
                icon = Icons.Default.Timer,
                title = "Descanso automático",
                detail = "Temporizador por ejercicio con avisos al terminar.",
            )
            Spacer(Modifier.height(8.dp))
            IdleFeatureRow(
                icon = Icons.Default.FitnessCenter,
                title = "Series y cargas",
                detail = "Peso, repeticiones, RIR y dropsets siempre a mano.",
            )
            Spacer(Modifier.height(14.dp))
            Text(
                "También puedes iniciar una rutina desde la pantalla de Rutinas.",
                color = TapeTextSecondary,
                style = TapeType.Caption,
            )
        }
    }
}

@Composable
private fun IdleFeatureRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    detail: String,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(TapeSurface)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(TapeElevated),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = TapeYellow, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.size(10.dp))
        Column {
            Text(title, style = TapeType.BodyStrong, color = TapeText)
            Text(detail, style = TapeType.Caption, color = TapeTextSecondary)
        }
    }
}
