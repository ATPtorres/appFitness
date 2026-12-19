package com.tapelog.app.ui.nav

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalDining
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tapelog.app.core.TapeCard
import com.tapelog.app.core.TapeOutline
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextSecondary
import com.tapelog.app.core.TapeType
import com.tapelog.app.core.TapeYellow
import com.tapelog.app.ui.common.ScreenScaffold
import com.tapelog.app.ui.common.TapeIconBadge

private data class ToolModule(
    val label: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val route: String,
)

private data class ToolSection(
    val title: String,
    val items: List<ToolModule>,
)

@Composable
fun CalcMenuScreen(onOpen: (String) -> Unit) {
    val sections = listOf(
        ToolSection(
            title = "Analítica de progreso",
            items = listOf(
                ToolModule("Análisis avanzado", "Curvas y tendencias", Icons.AutoMirrored.Filled.ShowChart, TapeYellow, Routes.analytics()),
                ToolModule("Fotos de progreso", "Frente, perfil y espalda", Icons.Default.PhotoLibrary, TapeTextSecondary, Routes.PHOTO_PROGRESS),
                ToolModule("Recomposición", "Grasa vs músculo", Icons.Default.Compare, TapeYellow, Routes.CALC_RECOMP),
            ),
        ),
        ToolSection(
            title = "Calculadoras de cuerpo",
            items = listOf(
                ToolModule("FFMI", "Índice y ranking natural", Icons.Default.Scale, TapeYellow, Routes.CALC_FFMI),
                ToolModule("Calorías", "TMB / TDEE y macros", Icons.Default.LocalDining, TapeYellow, Routes.CALC_CALORIES),
            ),
        ),
        ToolSection(
            title = "Fuerza y gimnasio",
            items = listOf(
                ToolModule("1RM", "Estimación y tabla de reps", Icons.Default.FitnessCenter, TapeYellow, Routes.CALC_ONERM),
                ToolModule("Discos y descanso", "Barra + temporizador", Icons.Default.Timer, TapeYellow, Routes.CALC_PLATES),
            ),
        ),
        ToolSection(
            title = "Comparación y ritmo",
            items = listOf(
                ToolModule("Comparar fotos", "Dos fechas lado a lado", Icons.Default.PhotoLibrary, TapeTextSecondary, Routes.CALC_PHOTOS),
                ToolModule("Ritmo e índices", "Semanal, WHR y WHtR", Icons.Default.Speed, TapeYellow, Routes.CALC_MISC),
            ),
        ),
    )

    ScreenScaffold(title = "Herramientas") { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.padding(bottom = 2.dp)) {
                    Text("Calculadoras y análisis", color = TapeText, style = TapeType.SectionTitle)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Toca un bloque para abrir la herramienta.",
                        color = TapeTextSecondary,
                        style = TapeType.Caption,
                    )
                }
            }

            sections.forEach { section ->
                item(span = { GridItemSpan(maxLineSpan) }, key = "header_${section.title}") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 6.dp),
                    ) {
                        Box(
                            Modifier
                                .width(3.dp)
                                .height(14.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(TapeYellow),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(section.title, color = TapeText, style = TapeType.CardTitle)
                    }
                }
                items(section.items, key = { it.route }) { tool ->
                    ToolCard(tool = tool, onClick = { onOpen(tool.route) })
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) { Spacer(Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun ToolCard(tool: ToolModule, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = TapeCard),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, TapeOutline),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            TapeIconBadge(icon = tool.icon, tint = tool.tint, size = 36.dp)
            Spacer(Modifier.weight(1f))
            Text(
                tool.label,
                color = TapeText,
                style = TapeType.ItemTitle,
                lineHeight = 18.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                tool.subtitle,
                color = TapeTextSecondary,
                style = TapeType.Caption,
                lineHeight = 16.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
