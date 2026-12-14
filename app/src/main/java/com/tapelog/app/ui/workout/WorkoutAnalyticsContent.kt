package com.tapelog.app.ui.workout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.tapelog.app.core.Format
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.data.local.WorkoutAnalyticsSetRow
import com.tapelog.app.data.local.WorkoutSessionEntity
import com.tapelog.app.domain.WorkoutAnalyticsCalculator
import com.tapelog.app.domain.WorkoutAnalyticsPeriod
import com.tapelog.app.domain.WeeklyMuscleSets
import com.tapelog.app.ui.common.SectionCard
import java.util.Locale
import kotlin.math.max

@Composable
fun WorkoutAnalyticsContent(
    rows: List<WorkoutAnalyticsSetRow>,
    sessions: List<WorkoutSessionEntity>,
    primaryMuscleWeight: Double = 1.0,
    secondaryMuscleWeight: Double = 0.5,
) {
    var period by remember { mutableStateOf(WorkoutAnalyticsPeriod.DAYS_30) }
    val summary = remember(rows, sessions, period, primaryMuscleWeight, secondaryMuscleWeight) {
        WorkoutAnalyticsCalculator.calculate(
            rows = rows,
            sessions = sessions,
            period = period,
            primaryMuscleWeight = primaryMuscleWeight,
            secondaryMuscleWeight = secondaryMuscleWeight,
        )
    }
    val calendar = remember(sessions) { com.tapelog.app.domain.TrainingCalendarCalculator.calculate(sessions) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionCard(title = "Consistencia") {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Metric("Racha actual", "${calendar.currentStreakDays} días", Modifier.weight(1f))
                Metric("Mejor racha", "${calendar.bestStreakDays} días", Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Metric("Esta semana", "${calendar.currentWeekSessions} sesiones", Modifier.weight(1f))
                Metric("Últimos 7 días", "${calendar.sessionsLast7Days} sesiones", Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Metric("Días entrenados (30d)", "${calendar.trainedDaysLast30} días", Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            TrainingCalendarGrid(calendar.recentDays)
            Text("Últimas 4 semanas. Verde = entrenaste ese día.", color = TapeTextMuted)
        }
        SectionCard(title = "Periodo de análisis") {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                WorkoutAnalyticsPeriod.entries.forEach { option ->
                    FilterChip(selected = period == option, onClick = { period = option }, label = { Text(option.label) })
                }
            }
        }
        if (!summary.hasData) {
            SectionCard(title = "Aún no hay estadísticas") {
                Text("Completa entrenamientos y registra series efectivas para empezar a ver tu volumen, frecuencia y evolución.", color = TapeTextMuted)
            }
            return@Column
        }
        SectionCard(title = "Resumen del periodo") {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Metric("Sesiones", summary.sessions.toString(), Modifier.weight(1f))
                Metric("Series efectivas", summary.effectiveSets.toString(), Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Metric("Volumen total", "${Format.num(summary.volumeKg)} kg", Modifier.weight(1f))
                Metric("Duración media", summary.averageDurationMinutes?.let { "${it.toInt()} min" } ?: "—", Modifier.weight(1f))
            }
            summary.averageRir?.let { rir ->
                Spacer(Modifier.height(10.dp))
                Metric("RIR medio", Format.num(rir), Modifier.fillMaxWidth())
            }
            Text("Volumen = peso × repeticiones. Solo se cuentan series efectivas completadas.", color = TapeTextMuted)
        }
        SectionCard(title = "Series semanales por grupo muscular") {
            Text("Semana actual, de lunes a hoy. Principal = 1 serie; secundario = 0.5 series.", color = TapeTextMuted)
            if (summary.weeklyMuscleSets.isEmpty()) {
                Text("Aún no hay series efectivas esta semana.", color = TapeTextMuted, modifier = Modifier.padding(top = 8.dp))
            } else {
                val maxWeeklySets = max(1.0, summary.weeklyMuscleSets.maxOf { it.weightedSets })
                summary.weeklyMuscleSets.forEach { muscle ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 10.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(muscle.muscle.displayName)
                            Text(formatWeightedSets(muscle.weightedSets))
                        }
                        Box(Modifier.fillMaxWidth().height(9.dp).background(androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))) {
                            Box(
                                Modifier.fillMaxWidth((muscle.weightedSets / maxWeeklySets).toFloat().coerceIn(0f, 1f)).height(9.dp)
                                    .background(Color(muscle.muscle.color), RoundedCornerShape(8.dp))
                            )
                        }
                    }
                }
            }
        }
        SectionCard(title = "Frecuencia de entrenamiento semanal por grupo muscular") {
            Text("Sesiones distintas de la semana actual (lunes a hoy) en las que se entrenó cada grupo muscular. No se muestra tonelaje.", color = TapeTextMuted)
            val weeklyFrequency = summary.weeklyMuscleSets.filter { it.sessions > 0 }
            if (weeklyFrequency.isEmpty()) {
                Text("Aún no hay sesiones esta semana.", color = TapeTextMuted, modifier = Modifier.padding(top = 8.dp))
            } else {
                val maxSessions = max(1, weeklyFrequency.maxOf { it.sessions })
                weeklyFrequency
                    .sortedWith(
                        compareByDescending<WeeklyMuscleSets> { it.sessions }
                            .thenBy { it.muscle.displayName.lowercase(Locale.ROOT) }
                    )
                    .forEach { muscle ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 10.dp)) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text(muscle.muscle.displayName)
                                Text(formatSessions(muscle.sessions))
                            }
                            Box(Modifier.fillMaxWidth().height(9.dp).background(androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))) {
                                Box(
                                    Modifier.fillMaxWidth((muscle.sessions.toFloat() / maxSessions.toFloat()).coerceIn(0f, 1f)).height(9.dp)
                                        .background(Color(muscle.muscle.color), RoundedCornerShape(8.dp))
                                )
                            }
                        }
                    }
            }
        }
        SectionCard(title = "Tendencia semanal") {
            if (summary.weeklyTrend.isEmpty()) {
                Text("No hay suficientes series registradas en este periodo.", color = TapeTextMuted)
            } else {
                val maxVolume = max(1.0, summary.weeklyTrend.maxOf { it.volumeKg })
                summary.weeklyTrend.forEach { week ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 8.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Semana del ${week.label}")
                            Text("${week.effectiveSets} series")
                        }
                        Box(Modifier.fillMaxWidth().height(9.dp).background(androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))) {
                            Box(
                                Modifier.fillMaxWidth((week.volumeKg / maxVolume).toFloat().coerceIn(0f, 1f)).height(9.dp)
                                    .background(androidx.compose.material3.MaterialTheme.colorScheme.secondary, RoundedCornerShape(8.dp))
                            )
                        }
                        Text("${Format.num(week.volumeKg)} kg", color = TapeTextMuted)
                    }
                }
            }
        }
        SectionCard(title = "Mejores marcas estimadas") {
            Text("Estimación Epley: peso × (1 + repeticiones / 30). No sustituye una prueba real de 1RM.", color = TapeTextMuted)
            if (summary.strengthBests.isEmpty()) {
                Text("Registra peso y repeticiones para calcular marcas estimadas.", color = TapeTextMuted)
            } else {
                summary.strengthBests.forEach { best ->
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth().padding(top = 9.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(best.exerciseName)
                            Text("${Format.num(best.weightKg)} kg × ${best.repetitions}", color = TapeTextMuted)
                        }
                        Text("${Format.num(best.estimatedOneRmKg)} kg")
                    }
                }
            }
        }
    }
}

@Composable
private fun Metric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(value, style = androidx.compose.material3.MaterialTheme.typography.titleLarge)
        Text(label, color = TapeTextMuted, style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
    }
}

/**
 * Formatea un recuento de series ponderadas: `3 series`, `1.5 series`, `1 serie`.
 * Se redondea a un decimal porque los pesos fraccionarios (0.5) pueden producir medios puntos.
 */
private fun formatWeightedSets(value: Double): String {
    val rounded = if (value % 1.0 == 0.0) value.toInt().toString() else String.format(Locale.US, "%.1f", value)
    val label = if (rounded == "1") "serie" else "series"
    return "$rounded $label"
}

/** Formatea un conteo de sesiones: `1 sesión`, `2 sesiones`, `0 sesiones`. */
private fun formatSessions(value: Int): String {
    val label = if (value == 1) "sesión" else "sesiones"
    return "$value $label"
}

@Composable
private fun TrainingCalendarGrid(days: List<com.tapelog.app.domain.TrainingCalendarDay>) {
    val rows = days.chunked(7)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("L", "M", "X", "J", "V", "S", "D").forEach {
                Box(modifier = Modifier.weight(1f), contentAlignment = androidx.compose.ui.Alignment.Center) {
                    Text(it, color = TapeTextMuted)
                }
            }
        }
        rows.forEach { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                week.forEach { day ->
                    val trained = day.sessions > 0
                    val color = if (trained) Color(0xFF4CAF50) else androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(22.dp)
                            .background(color, RoundedCornerShape(5.dp)),
                        contentAlignment = androidx.compose.ui.Alignment.Center,
                    ) {
                        if (day.sessions > 1) Text(day.sessions.toString(), color = Color.White)
                    }
                }
                repeat((7 - week.size).coerceAtLeast(0)) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
