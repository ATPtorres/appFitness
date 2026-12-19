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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tapelog.app.core.Format
import com.tapelog.app.core.TapeCard
import com.tapelog.app.core.TapeElevated
import com.tapelog.app.core.TapeGreen
import com.tapelog.app.core.TapeOutline
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextSecondary
import com.tapelog.app.core.TapeType
import com.tapelog.app.core.TapeYellow
import com.tapelog.app.ui.common.PrimaryButton
import com.tapelog.app.ui.common.ScreenScaffold

private data class WorkoutModule(
    val label: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val onClick: () -> Unit,
)

/**
 * Hub de Entrenos: cuadrícula de bloques. Cada bloque abre una pantalla independiente.
 */
@Composable
fun WorkoutsScreen(
    viewModel: WorkoutViewModel,
    onOpenActive: () -> Unit = {},
    onOpenRoutines: () -> Unit = {},
    onOpenExercises: () -> Unit = {},
    onOpenHistory: () -> Unit = {},
    onOpenStats: () -> Unit = {},
) {
    val state by viewModel.state.collectAsState()
    val hasActive = state.activeSession != null

    val modules = listOf(
        WorkoutModule(
            label = if (hasActive) "Sesión en curso" else "Entrenar ahora",
            subtitle = if (hasActive) "Continuar entrenamiento" else "Empezar sesión nueva",
            icon = if (hasActive) Icons.Default.Timer else Icons.Default.PlayArrow,
            tint = if (hasActive) TapeGreen else TapeYellow,
            onClick = onOpenActive,
        ),
        WorkoutModule("Rutinas", "Plantillas y carpetas", Icons.AutoMirrored.Filled.List, TapeYellow, onOpenRoutines),
        WorkoutModule("Ejercicios", "Catálogo y músculos", Icons.Default.FitnessCenter, TapeYellow, onOpenExercises),
        WorkoutModule("Historial", "Sesiones recientes", Icons.Default.History, TapeTextSecondary, onOpenHistory),
        WorkoutModule("Estadísticas", "Volumen y marcas", Icons.Default.BarChart, TapeYellow, onOpenStats),
    )

    ScreenScaffold(title = "Entrenos") { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.padding(bottom = 4.dp)) {
                    Text("Todo tu entrenamiento", style = TapeType.BodyStrong, color = TapeText)
                    Spacer(Modifier.height(2.dp))
                    Text("Elige un bloque para abrir su pantalla.", style = TapeType.Caption, color = TapeTextSecondary)
                }
            }

            state.activeSession?.let { session ->
                item(span = { GridItemSpan(maxLineSpan) }) {
                    ActiveWorkoutBanner(
                        startedAt = session.startedAt,
                        onContinue = onOpenActive,
                    )
                }
            }

            if (!hasActive) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    PrimaryButton(
                        text = "Empezar sesión",
                        onClick = onOpenActive,
                        icon = Icons.Default.PlayArrow,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            items(modules, key = { it.label }) { module ->
                WorkoutSquareCard(module = module, highlighted = hasActive && module.onClick == onOpenActive)
            }
        }
    }
}

@Composable
private fun ActiveWorkoutBanner(startedAt: Long, onContinue: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onContinue),
        colors = CardDefaults.cardColors(containerColor = TapeCard),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, TapeGreen.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(TapeGreen.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.Timer, contentDescription = null, tint = TapeGreen, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text("ENTRENAMIENTO EN CURSO", style = TapeType.Overline, color = TapeGreen)
                Spacer(Modifier.height(3.dp))
                Text("Inicio ${Format.dateTime(startedAt)} · Toca para continuar", color = TapeText, style = TapeType.Caption)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = "Continuar", tint = TapeGreen)
        }
    }
}

@Composable
private fun WorkoutSquareCard(module: WorkoutModule, highlighted: Boolean) {
    val border = if (highlighted) BorderStroke(1.dp, TapeYellow.copy(alpha = 0.65f)) else BorderStroke(1.dp, TapeOutline)
    val container = if (highlighted) TapeElevated else TapeCard
    Card(
        modifier = Modifier.fillMaxWidth().aspectRatio(1f).clickable(onClick = module.onClick),
        colors = CardDefaults.cardColors(containerColor = container),
        shape = RoundedCornerShape(18.dp),
        border = border,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(Modifier.fillMaxSize().padding(15.dp)) {
            Box(
                Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(module.tint.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(module.icon, contentDescription = null, tint = module.tint, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.weight(1f))
            Text(
                module.label,
                color = TapeText,
                style = TapeType.CardTitle,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                module.subtitle,
                color = TapeTextSecondary,
                style = TapeType.Caption,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
