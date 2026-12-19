package com.tapelog.app.ui.home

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tapelog.app.TapelogApp
import com.tapelog.app.core.Format
import com.tapelog.app.core.TapeCard
import com.tapelog.app.core.TapeElevated
import com.tapelog.app.core.TapeGreen
import com.tapelog.app.core.TapeOnYellow
import com.tapelog.app.core.TapeOutline
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextSecondary
import com.tapelog.app.core.TapeType
import com.tapelog.app.core.TapeYellow
import com.tapelog.app.ui.common.StatusChip

private data class HomeModule(
    val label: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val onClick: () -> Unit,
)

/**
 * Pantalla principal: cuadrícula de dos columnas con bloques cuadrados.
 * Cada bloque abre un módulo independiente y las rutinas guardadas aparecen
 * como bloques sin límite de cantidad.
 */
@Composable
fun HomeScreen(
    onOpenDashboard: () -> Unit,
    onOpenWorkouts: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenStrength: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenPhotos: () -> Unit,
    onOpenTools: () -> Unit,
    onOpenSettings: () -> Unit,
    onNewRecord: () -> Unit,
    onOpenRoutine: (Long) -> Unit,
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

    val modules = listOf(
        HomeModule("Entrenar", "Sesión y series", Icons.Default.FitnessCenter, TapeYellow, onOpenWorkouts),
        HomeModule("Rutinas", "Tus plantillas", Icons.Default.PlayArrow, TapeYellow, onOpenWorkouts),
        HomeModule("Body", "Medidas y fotos", Icons.Default.Scale, TapeGreen, onOpenHistory),
        HomeModule("Progreso", "Resumen general", Icons.AutoMirrored.Filled.ShowChart, TapeYellow, onOpenDashboard),
        HomeModule("Fuerza", "Sentadilla, banca, muerto", Icons.Default.EmojiEvents, TapeYellow, onOpenStrength),
        HomeModule("Analítica", "Tendencias y gráficos", Icons.Default.BarChart, TapeTextSecondary, onOpenAnalytics),
        HomeModule("Fotos", "Comparar evolución", Icons.Default.PhotoLibrary, TapeGreen, onOpenPhotos),
        HomeModule("Nuevo", "Registrar cuerpo", Icons.Default.Add, TapeYellow, onNewRecord),
        HomeModule("Herramientas", "Calculadoras", Icons.Default.Build, TapeTextSecondary, onOpenTools),
        HomeModule("Ajustes", "Perfil y respaldo", Icons.Default.Settings, TapeTextSecondary, onOpenSettings),
    )

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            HomeHeader()
        }

        state.activeSession?.let { session ->
            item(span = { GridItemSpan(maxLineSpan) }) {
                ActiveSessionCard(
                    startedAt = session.startedAt,
                    onContinue = onOpenWorkouts,
                )
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(Modifier.padding(top = 6.dp)) {
                Text("Módulos", style = TapeType.SectionTitle, color = TapeText)
                Spacer(Modifier.height(2.dp))
                Text("Toca un bloque para abrirlo", style = TapeType.Caption, color = TapeTextSecondary)
            }
        }

        items(modules, key = { it.label }) { module ->
            SquareModuleCard(module)
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Mis rutinas", style = TapeType.SectionTitle, color = TapeText)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        if (state.routines.isEmpty()) "Crea tu primera rutina en Entrenar" else "${state.routines.size} guardadas",
                        style = TapeType.Caption,
                        color = TapeTextSecondary,
                    )
                }
                Text(
                    "Gestionar",
                    color = TapeYellow,
                    style = TapeType.Label,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenWorkouts)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                )
            }
        }

        if (state.routines.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Card(
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenWorkouts),
                    colors = CardDefaults.cardColors(containerColor = TapeCard),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, TapeOutline),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(TapeElevated),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Default.FitnessCenter, contentDescription = null, tint = TapeYellow, modifier = Modifier.size(21.dp))
                        }
                        Spacer(Modifier.size(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Aún no hay rutinas", style = TapeType.CardTitle, color = TapeText)
                            Spacer(Modifier.height(2.dp))
                            Text("Guarda una plantilla y aparecerá aquí como un bloque.", style = TapeType.Caption, color = TapeTextSecondary)
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TapeTextSecondary)
                    }
                }
            }
        } else {
            val folderIds = state.folders.map { it.id }.toSet()
            val groups = buildList {
                state.folders.forEach { folder ->
                    val routines = state.routines.filter { it.routine.folderId == folder.id }
                    if (routines.isNotEmpty()) add(folder.name to routines)
                }
                val loose = state.routines.filter { it.routine.folderId == null || it.routine.folderId !in folderIds }
                if (loose.isNotEmpty()) add("Sin carpeta" to loose)
            }
            val showHeaders = state.folders.isNotEmpty() || groups.size > 1
            groups.forEach { (groupName, routines) ->
                if (showHeaders) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "folder_$groupName") {
                        Text(
                            groupName.uppercase(),
                            style = TapeType.Overline,
                            color = TapeTextSecondary,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
                items(routines, key = { it.routine.id }) { routine ->
                    RoutineSquareCard(
                        routine = routine,
                        onClick = { onOpenRoutine(routine.routine.id) },
                    )
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Text(
                "Los bloques se adaptan al ancho de tu pantalla. Desliza para ver todas tus rutinas.",
                color = TapeTextSecondary,
                style = TapeType.Caption,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun HomeHeader() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(46.dp).clip(RoundedCornerShape(15.dp)).background(TapeYellow),
            contentAlignment = Alignment.Center,
        ) {
            Text("TL", color = TapeOnYellow, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
        Spacer(Modifier.size(12.dp))
        Column(Modifier.weight(1f)) {
            Text("TapeLog", style = TapeType.ScreenTitle, color = TapeText)
            Text("Tu centro de entrenamiento", style = TapeType.Caption, color = TapeTextSecondary)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(Format.date(System.currentTimeMillis()), style = TapeType.Caption, color = TapeTextSecondary)
            Spacer(Modifier.height(4.dp))
            StatusChip("100% local", TapeYellow)
        }
    }
}

@Composable
private fun ActiveSessionCard(startedAt: Long, onContinue: () -> Unit) {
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
                Text("Inicio ${Format.dateTime(startedAt)}", style = TapeType.BodyStrong, color = TapeText)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = "Continuar", tint = TapeGreen)
        }
    }
}

@Composable
private fun SquareModuleCard(module: HomeModule) {
    Card(
        modifier = Modifier.fillMaxWidth().aspectRatio(1f).clickable(onClick = module.onClick),
        colors = CardDefaults.cardColors(containerColor = TapeCard),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, TapeOutline),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(Modifier.fillMaxSize().padding(15.dp)) {
            Box(
                Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(module.tint.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(module.icon, contentDescription = null, tint = module.tint, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.weight(1f))
            Text(
                module.label,
                style = TapeType.CardTitle,
                color = TapeText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                module.subtitle,
                style = TapeType.Caption,
                color = TapeTextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun RoutineSquareCard(routine: RoutineUi, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().aspectRatio(1f).clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = TapeElevated),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, TapeOutline),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(Modifier.fillMaxSize().padding(15.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(34.dp).clip(CircleShape).background(TapeYellow.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = TapeYellow, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.weight(1f))
                Text(
                    "${routine.exercises.size} ej.",
                    color = TapeTextSecondary,
                    style = TapeType.CaptionStrong,
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                routine.routine.name,
                color = TapeText,
                style = TapeType.CardTitle,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "${routine.totalSets} series · ${com.tapelog.app.domain.RoutineDurationEstimator.format(routine.estimatedDurationSeconds)}",
                color = TapeTextSecondary,
                style = TapeType.Caption,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
