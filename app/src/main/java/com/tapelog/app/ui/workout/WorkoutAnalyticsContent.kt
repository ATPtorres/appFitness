package com.tapelog.app.ui.workout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tapelog.app.core.Format
import com.tapelog.app.core.TapeElevated
import com.tapelog.app.core.TapeOnYellow
import com.tapelog.app.core.TapeSurface
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.core.TapeTextSecondary
import com.tapelog.app.core.TapeType
import com.tapelog.app.core.TapeYellow
import com.tapelog.app.data.local.WorkoutAnalyticsSetRow
import com.tapelog.app.data.local.WorkoutSessionEntity
import com.tapelog.app.domain.WorkoutAnalyticsCalculator
import com.tapelog.app.domain.WorkoutAnalyticsPeriod
import com.tapelog.app.domain.WeeklyMuscleSets
import com.tapelog.app.ui.common.SectionCard
import com.tapelog.app.ui.common.TapeChip
import com.tapelog.app.ui.common.TapeProgressBar
import java.time.LocalDate
import java.util.Locale
import kotlin.math.max

@OptIn(ExperimentalLayoutApi::class)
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
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Metric("Racha actual", "${calendar.currentStreakDays} días", Modifier.weight(1f))
                Metric("Mejor racha", "${calendar.bestStreakDays} días", Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Metric("Esta semana", "${calendar.currentWeekSessions} sesiones", Modifier.weight(1f))
                Metric("Últimos 7 días", "${calendar.sessionsLast7Days} sesiones", Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Metric("Días entrenados (30d)", "${calendar.trainedDaysLast30} días", Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            TrainingCalendarGrid(calendar.recentDays)
            Spacer(Modifier.height(8.dp))
            Text("Últimas 4 semanas. Verde = entrenaste ese día.", color = TapeTextMuted, style = TapeType.Caption)
        }
        SectionCard(title = "Periodo de análisis") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                WorkoutAnalyticsPeriod.entries.forEach { option ->
                    TapeChip(
                        label = option.label,
                        selected = period == option,
                        onClick = { period = option },
                    )
                }
            }
        }
        if (!summary.hasData) {
            SectionCard(title = "Aún no hay estadísticas") {
                Text(
                    "Completa entrenamientos y registra series efectivas para empezar a ver tu volumen, frecuencia y evolución.",
                    color = TapeTextMuted,
                    style = TapeType.Body,
                )
            }
            return@Column
        }
        SectionCard(title = "Resumen del periodo") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Metric("Sesiones", summary.sessions.toString(), Modifier.weight(1f))
                Metric("Series efectivas", summary.effectiveSets.toString(), Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Metric("Volumen total", "${Format.num(summary.volumeKg)} kg", Modifier.weight(1f))
                Metric("Duración media", summary.averageDurationMinutes?.let { "${it.toInt()} min" } ?: "—", Modifier.weight(1f))
            }
            summary.averageRir?.let { rir ->
                Spacer(Modifier.height(8.dp))
                Metric("RIR medio", Format.num(rir), Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(10.dp))
            Text("Volumen = peso × repeticiones. Solo se cuentan series efectivas completadas.", color = TapeTextMuted, style = TapeType.Caption)
        }
        SectionCard(title = "Series semanales por grupo muscular") {
            Text("Semana actual, de lunes a hoy. Principal = 1 serie; secundario = 0.5 series.", color = TapeTextMuted, style = TapeType.Caption)
            if (summary.weeklyMuscleSets.isEmpty()) {
                Text("Aún no hay series efectivas esta semana.", color = TapeTextMuted, style = TapeType.Body, modifier = Modifier.padding(top = 8.dp))
            } else {
                val maxWeeklySets = max(1.0, summary.weeklyMuscleSets.maxOf { it.weightedSets })
                summary.weeklyMuscleSets.forEach { muscle ->
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.padding(top = 10.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(muscle.muscle.displayName, color = TapeText, style = TapeType.Body)
                            Text(formatWeightedSets(muscle.weightedSets), color = TapeTextSecondary, style = TapeType.Numeric)
                        }
                        TapeProgressBar(
                            progress = (muscle.weightedSets / maxWeeklySets).toFloat(),
                            color = TapeYellow,
                            trackColor = TapeElevated,
                            height = 8.dp,
                        )
                    }
                }
            }
        }
        SectionCard(title = "Frecuencia de entrenamiento semanal por grupo muscular") {
            Text(
                "Sesiones distintas de la semana actual (lunes a hoy) en las que se entrenó cada grupo muscular. No se muestra tonelaje.",
                color = TapeTextMuted,
                style = TapeType.Caption,
            )
            val weeklyFrequency = summary.weeklyMuscleSets.filter { it.sessions > 0 }
            if (weeklyFrequency.isEmpty()) {
                Text("Aún no hay sesiones esta semana.", color = TapeTextMuted, style = TapeType.Body, modifier = Modifier.padding(top = 8.dp))
            } else {
                val maxSessions = max(1, weeklyFrequency.maxOf { it.sessions })
                weeklyFrequency
                    .sortedWith(
                        compareByDescending<WeeklyMuscleSets> { it.sessions }
                            .thenBy { it.muscle.displayName.lowercase(Locale.ROOT) }
                    )
                    .forEach { muscle ->
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.padding(top = 10.dp)) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text(muscle.muscle.displayName, color = TapeText, style = TapeType.Body)
                                Text(formatSessions(muscle.sessions), color = TapeTextSecondary, style = TapeType.Numeric)
                            }
                            TapeProgressBar(
                                progress = muscle.sessions.toFloat() / maxSessions.toFloat(),
                                color = TapeYellow,
                                trackColor = TapeElevated,
                                height = 8.dp,
                            )
                        }
                    }
            }
        }
        SectionCard(title = "Tendencia semanal") {
            if (summary.weeklyTrend.isEmpty()) {
                Text("No hay suficientes series registradas en este periodo.", color = TapeTextMuted, style = TapeType.Body)
            } else {
                val maxVolume = max(1.0, summary.weeklyTrend.maxOf { it.volumeKg })
                summary.weeklyTrend.forEach { week ->
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.padding(top = 10.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Semana del ${week.label}", color = TapeText, style = TapeType.Body)
                            Text("${week.effectiveSets} series", color = TapeTextSecondary, style = TapeType.Numeric)
                        }
                        TapeProgressBar(
                            progress = (week.volumeKg / maxVolume).toFloat(),
                            color = TapeYellow,
                            trackColor = TapeElevated,
                            height = 8.dp,
                        )
                        Text("${Format.num(week.volumeKg)} kg", color = TapeTextMuted, style = TapeType.Caption)
                    }
                }
            }
        }
        SectionCard(title = "Mejores marcas estimadas") {
            Text(
                "Estimación Epley: peso × (1 + repeticiones / 30). No sustituye una prueba real de 1RM.",
                color = TapeTextMuted,
                style = TapeType.Caption,
            )
            if (summary.strengthBests.isEmpty()) {
                Text(
                    "Registra peso y repeticiones para calcular marcas estimadas.",
                    color = TapeTextMuted,
                    style = TapeType.Body,
                    modifier = Modifier.padding(top = 8.dp),
                )
            } else {
                summary.strengthBests.forEach { best ->
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    ) {
                        Column(Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(best.exerciseName, color = TapeText, style = TapeType.ItemTitle)
                            Text("${Format.num(best.weightKg)} kg × ${best.repetitions}", color = TapeTextMuted, style = TapeType.Caption)
                        }
                        Text("${Format.num(best.estimatedOneRmKg)} kg", color = TapeYellow, style = TapeType.MetricSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun Metric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(TapeSurface)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(value, style = TapeType.Metric, color = TapeText)
        Spacer(Modifier.height(2.dp))
        Text(label, color = TapeTextMuted, style = TapeType.Caption)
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
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("L", "M", "X", "J", "V", "S", "D").forEach {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(it, color = TapeTextMuted, style = TapeType.CaptionStrong)
                }
            }
        }
        rows.forEach { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                week.forEach { day ->
                    val trained = day.sessions > 0
                    val cellColor = if (trained) TapeYellow else TapeElevated
                    val contentColor = if (trained) TapeOnYellow else TapeTextSecondary
                    val dayNumber = LocalDate.ofEpochDay(day.dateEpochDay).dayOfMonth.toString()
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(cellColor),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                dayNumber,
                                color = contentColor,
                                style = TextStyle(
                                    fontSize = 11.sp,
                                    lineHeight = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                            )
                            if (day.sessions > 1) {
                                Text(
                                    day.sessions.toString(),
                                    color = contentColor,
                                    style = TextStyle(
                                        fontSize = 9.sp,
                                        lineHeight = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                )
                            }
                        }
                    }
                }
                repeat((7 - week.size).coerceAtLeast(0)) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
