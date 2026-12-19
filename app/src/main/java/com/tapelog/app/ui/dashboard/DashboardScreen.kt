package com.tapelog.app.ui.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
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
import com.tapelog.app.core.TapeRed
import com.tapelog.app.core.TapeSurface
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextSecondary
import com.tapelog.app.core.TapeType
import com.tapelog.app.core.TapeYellow
import com.tapelog.app.data.local.MeasurementRecordEntity
import com.tapelog.app.data.local.RecordWithPhotos
import com.tapelog.app.domain.PrEntry
import com.tapelog.app.domain.ProgressMetric
import com.tapelog.app.domain.StrengthStats
import com.tapelog.app.domain.calc.BodyComposition
import com.tapelog.app.domain.calc.DeltaRow
import com.tapelog.app.domain.calc.Deltas
import com.tapelog.app.domain.calc.FfmiRank
import com.tapelog.app.domain.calc.RecompositionAnalyzer
import com.tapelog.app.domain.calc.RecompositionResult
import com.tapelog.app.domain.model.CompareBaseline
import com.tapelog.app.ui.common.DeltaText
import com.tapelog.app.ui.common.FfmiRankCard
import com.tapelog.app.ui.common.PhotoThumb
import com.tapelog.app.ui.common.PrimaryButton
import com.tapelog.app.ui.common.SecondaryButton
import com.tapelog.app.ui.common.SectionCard
import com.tapelog.app.ui.nav.Routes
import com.tapelog.app.ui.progress.ProgressViewModel
import com.tapelog.app.ui.progress.ProgressViewModelFactory

@Composable
fun DashboardScreen(
    onStartWorkout: () -> Unit,
    onNewRecord: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenCompare: () -> Unit,
    onOpenStrength: () -> Unit,
    onOpenAnalytics: (ProgressMetric) -> Unit,
    onOpenPhotoProgress: () -> Unit,
    onOpenCalc: (String) -> Unit,
    onOpenDetail: (Long) -> Unit,
    onOpenPhoto: (Long) -> Unit,
) {
    val context = LocalContext.current
    val container = remember { (context.applicationContext as TapelogApp).container }
    val vm: ProgressViewModel = viewModel(factory = ProgressViewModelFactory(container))
    val state by vm.uiState.collectAsStateWithLifecycle()
    val records = state.records
    val profile = state.profile
    val sorted = records.sortedByDescending { it.record.timestamp }
    val latest = sorted.firstOrNull()
    var customBaselineId by remember { mutableLongStateOf(-1L) }
    var compareOpen by remember { mutableStateOf(false) }
    var toolsOpen by remember { mutableStateOf(false) }
    var baselineMenuOpen by remember { mutableStateOf(false) }
    val baseline = when {
        customBaselineId >= 0 -> records.firstOrNull { it.record.id == customBaselineId }
        profile.compareBaseline == CompareBaseline.FIRST -> records.minByOrNull { it.record.timestamp }
        else -> sorted.getOrNull(1)
    }
    val prs = remember(state.strengthRecords) { StrengthStats.personalRecords(state.strengthRecords) }
    val bodyAscending = remember(records) { records.sortedBy { it.record.timestamp }.map { it.record } }
    val recompStart = remember(bodyAscending) {
        bodyAscending.firstNotNullOfOrNull { record ->
            RecompositionAnalyzer.snapshot(record.weightKg, record.effectivePgc)?.let { it to record.timestamp }
        }
    }
    val recompEnd = remember(bodyAscending) {
        bodyAscending.asReversed().firstNotNullOfOrNull { record ->
            RecompositionAnalyzer.snapshot(record.weightKg, record.effectivePgc)?.let { it to record.timestamp }
        }
    }
    val recomp = remember(recompStart, recompEnd) {
        RecompositionAnalyzer.analyze(recompStart?.first, recompEnd?.first)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 18.dp, bottom = 28.dp),
    ) {
        item { DashboardHeader(records.size, onOpenHistory) }
        item { StartWorkoutHero(onStartWorkout) }
        if (latest == null) {
            item { EmptyDashboard(onNewRecord) }
        } else {
            val record = latest.record
            val height = record.heightCm ?: profile.heightCm
            val weight = record.weightKg
            val pgc = record.effectivePgc
            val composition = if (weight != null && pgc != null && height != null) BodyComposition.compute(weight, pgc, height) else null
            val oldest = records.minByOrNull { it.record.timestamp }?.record
            val days = oldest?.let { (record.timestamp - it.timestamp).coerceAtLeast(0L) / 86_400_000L }
            val weightChange = baseline?.record?.weightKg?.let { record.weightKg?.minus(it) }
            item {
                DashboardWatchlistCard(
                    metrics = state.dashboardMetrics,
                    record = record,
                    composition = composition,
                    prs = prs,
                    onOpenMetric = onOpenAnalytics,
                )
            }
            item { LatestSnapshot(latest, composition, weightChange) { onOpenDetail(record.id) } }
            item { FfmiRankCard(composition?.ffmiNormalized) }
            item { QuickActions(onNewRecord, { onOpenAnalytics(ProgressMetric.WEIGHT) }, onOpenPhotoProgress, onOpenStrength) }
            item { RecompositionCard(recomp, recompStart?.second) }
            item { PersonalRecordsCard(prs, onOpenStrength) }
            item {
                SectionCard(title = "Tu progreso") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        DashboardStat("Registros", records.size.toString(), Modifier.weight(1f), tile = true)
                        DashboardStat("Seguimiento", days?.let { "${it}d" } ?: "--", Modifier.weight(1f), tile = true)
                        DashboardStat("Cambio", Format.signed(weightChange, 1, "kg"), Modifier.weight(1f), accent = true, tile = true)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Desde ${oldest?.let { Format.date(it.timestamp) } ?: "hoy"}", color = TapeTextSecondary, style = TapeType.Caption)
                }
            }
            item {
                SectionCard(modifier = Modifier.animateContentSize(), title = "Comparativa corporal") {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.weight(1f)) {
                            Text("Cambios de medidas", style = TapeType.CardTitle, color = TapeText)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                baseline?.let { "Comparando con ${Format.date(it.record.timestamp)}" } ?: "Elige una referencia",
                                color = TapeTextSecondary,
                                style = TapeType.Caption,
                            )
                        }
                        IconButton(onClick = { compareOpen = !compareOpen }) {
                            Icon(
                                if (compareOpen) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (compareOpen) "Contraer" else "Expandir",
                                tint = TapeText,
                            )
                        }
                    }
                    AnimatedVisibility(compareOpen, enter = fadeIn() + slideInVertically { it / 3 }) {
                        Column {
                            Spacer(Modifier.height(10.dp))
                            SecondaryButton(
                                text = "Cambiar referencia",
                                onClick = { baselineMenuOpen = true },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            DropdownMenu(baselineMenuOpen, { baselineMenuOpen = false }) {
                                records.sortedByDescending { it.record.timestamp }.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(Format.date(option.record.timestamp)) },
                                        onClick = { customBaselineId = option.record.id; baselineMenuOpen = false },
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Deltas.measures(baseline?.record, record).filter { it.current != null || it.previous != null }.forEach { DeltaLine(it) }
                        }
                    }
                }
            }
            if (latest.photos.isNotEmpty()) {
                item {
                    SectionCard(title = "Fotos recientes") {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            latest.photos.take(5).forEach { photo ->
                                PhotoThumb(
                                    photo.relativePath,
                                    { onOpenPhoto(photo.id) },
                                    Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)),
                                )
                            }
                        }
                    }
                }
            }
        }
        item {
            SectionCard(modifier = Modifier.animateContentSize()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Box(
                        Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(TapeElevated),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.BarChart, null, tint = TapeYellow, modifier = Modifier.size(21.dp))
                    }
                    Spacer(Modifier.size(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Herramientas", style = TapeType.CardTitle, color = TapeText)
                        Spacer(Modifier.height(2.dp))
                        Text("Análisis, comparativas y calculadoras", color = TapeTextSecondary, style = TapeType.Caption)
                    }
                    IconButton(onClick = { toolsOpen = !toolsOpen }) {
                        Icon(
                            if (toolsOpen) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (toolsOpen) "Contraer" else "Expandir",
                            tint = TapeText,
                        )
                    }
                }
                AnimatedVisibility(toolsOpen, enter = fadeIn() + slideInVertically { it / 3 }) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 12.dp)) {
                        ToolRow("Análisis de progreso", "Gráficos y tendencias por período", Routes.analytics(), onOpenCalc)
                        ToolRow("Comparar progreso", "Fotos actuales vs período anterior", Routes.PHOTO_PROGRESS, onOpenCalc)
                        ToolRow("Recomposición corporal", "Grasa y masa magra, inicio vs actual", Routes.CALC_RECOMP, onOpenCalc)
                        ToolRow("FFMI", "Composición corporal y nivel", Routes.CALC_FFMI, onOpenCalc)
                        ToolRow("Calorías", "Gasto y objetivos", Routes.CALC_CALORIES, onOpenCalc)
                        ToolRow("1RM", "Fuerza estimada", Routes.CALC_ONERM, onOpenCalc)
                        ToolRow("Discos / descanso", "Preparación del entrenamiento", Routes.CALC_PLATES, onOpenCalc)
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardHeader(count: Int, onHistory: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(TapeYellow),
            contentAlignment = Alignment.Center,
        ) {
            Text("TL", color = TapeOnYellow, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
        Spacer(Modifier.size(12.dp))
        Column(Modifier.weight(1f)) {
            Text("TapeLog", style = TapeType.ScreenTitle, color = TapeText)
            Text(
                if (count == 0) "Empieza tu registro personal" else "Físico, fuerza y progreso",
                color = TapeTextSecondary,
                style = TapeType.Caption,
            )
        }
        IconButton(
            onClick = onHistory,
            modifier = Modifier.size(44.dp).clip(CircleShape).background(TapeCard),
        ) {
            Icon(Icons.Default.CalendarMonth, "Abrir historial", tint = TapeText)
        }
    }
}

@Composable
private fun StartWorkoutHero(onStartWorkout: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = TapeCard),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, TapeOutline),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("ENTRENAMIENTO", style = TapeType.Overline, color = TapeYellow)
                    Spacer(Modifier.height(4.dp))
                    Text("¿Listo para entrenar?", style = TapeType.SectionTitle, color = TapeText)
                    Spacer(Modifier.height(2.dp))
                    Text("Registra series, pesos y descansos en tiempo real.", style = TapeType.Caption, color = TapeTextSecondary)
                }
                Box(
                    Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(TapeYellow.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.FitnessCenter, null, tint = TapeYellow, modifier = Modifier.size(24.dp))
                }
            }
            Spacer(Modifier.height(16.dp))
            PrimaryButton(
                text = "Empezar entrenamiento",
                onClick = onStartWorkout,
                icon = Icons.Default.PlayArrow,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun EmptyDashboard(onNewRecord: () -> Unit) {
    SectionCard {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
            Box(
                Modifier.size(58.dp).clip(RoundedCornerShape(18.dp)).background(TapeYellow.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.Scale, null, tint = TapeYellow, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text("Tu progreso empieza aquí", style = TapeType.SectionTitle, color = TapeText)
            Spacer(Modifier.height(6.dp))
            Text(
                "Registra peso, medidas, composición y fotos para construir tu historial.",
                color = TapeTextSecondary,
                style = TapeType.Body,
            )
            Spacer(Modifier.height(16.dp))
            PrimaryButton(
                text = "Crear primer registro",
                onClick = onNewRecord,
                icon = Icons.Default.Add,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun DashboardWatchlistCard(
    metrics: List<ProgressMetric>,
    record: MeasurementRecordEntity,
    composition: BodyComposition.Composition?,
    prs: com.tapelog.app.domain.StrengthPrs,
    onOpenMetric: (ProgressMetric) -> Unit,
) {
    if (metrics.isEmpty()) return
    SectionCard(title = "Tus métricas") {
        Text("Toca una métrica para abrir su gráfico histórico.", color = TapeTextSecondary, style = TapeType.Caption)
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            metrics.forEach { metric ->
                val value = watchlistValue(metric, record, composition, prs)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(TapeSurface)
                        .clickable { onOpenMetric(metric) }
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(metric.label, color = TapeTextSecondary, style = TapeType.Body, modifier = Modifier.weight(1f))
                    Text(
                        when {
                            value == null -> "--"
                            metric.unit.isBlank() -> Format.num(value)
                            else -> "${Format.num(value)} ${metric.unit}"
                        },
                        color = if (value == null) TapeTextSecondary else TapeText,
                        style = TapeType.Numeric,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.size(4.dp))
                    Icon(Icons.Default.ChevronRight, null, tint = TapeTextSecondary, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

private fun watchlistValue(
    metric: ProgressMetric,
    record: MeasurementRecordEntity,
    composition: BodyComposition.Composition?,
    prs: com.tapelog.app.domain.StrengthPrs,
): Double? = when (metric) {
    ProgressMetric.WEIGHT -> record.weightKg
    ProgressMetric.BODY_FAT -> record.effectivePgc
    ProgressMetric.FFMI -> composition?.ffmiNormalized
    ProgressMetric.FFM -> composition?.ffmKg
    ProgressMetric.CHEST -> record.chestCm
    ProgressMetric.WAIST -> record.waistCm
    ProgressMetric.ARM -> record.armCm
    ProgressMetric.FOREARM -> record.forearmCm
    ProgressMetric.THIGH -> record.thighCm
    ProgressMetric.CALF -> record.calfCm
    ProgressMetric.BENCH -> prs.bench.valueKg
    ProgressMetric.SQUAT -> prs.squat.valueKg
    ProgressMetric.DEADLIFT -> prs.deadlift.valueKg
    ProgressMetric.SBD_TOTAL -> prs.total.valueKg
}

@Composable
private fun LatestSnapshot(latest: RecordWithPhotos, composition: BodyComposition.Composition?, change: Double?, onOpen: () -> Unit) {
    val record = latest.record
    Card(
        Modifier.fillMaxWidth().clickable(onClick = onOpen),
        colors = CardDefaults.cardColors(containerColor = TapeCard),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, TapeOutline),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text("ÚLTIMO REGISTRO", style = TapeType.Overline, color = TapeYellow)
                    Spacer(Modifier.height(4.dp))
                    Text(Format.date(record.timestamp), color = TapeTextSecondary, style = TapeType.Caption)
                }
                Icon(Icons.Default.ChevronRight, "Ver detalle", tint = TapeTextSecondary)
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(Format.num(record.weightKg), color = TapeText, style = TapeType.MetricLarge)
                Spacer(Modifier.size(6.dp))
                Text("kg", color = TapeTextSecondary, style = TapeType.Body, modifier = Modifier.padding(bottom = 6.dp))
                Spacer(Modifier.weight(1f))
                change?.let {
                    Text(
                        Format.signed(it, 1, "kg"),
                        color = if (it <= 0) TapeGreen else TapeYellow,
                        style = TapeType.Numeric,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                DashboardStat("% grasa", Format.percent(record.effectivePgc), Modifier.weight(1f), tile = true)
                DashboardStat("Masa magra", composition?.let { "${Format.num(it.ffmKg)} kg" } ?: "--", Modifier.weight(1f), tile = true)
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                DashboardStat("FFMI", composition?.let { Format.num(it.ffmiNormalized) } ?: "--", Modifier.weight(1f), tile = true)
                DashboardStat("Nivel", FfmiRank.levelOf(composition?.ffmiNormalized)?.label ?: "--", Modifier.weight(1f), tile = true)
            }
        }
    }
}

@Composable
private fun QuickActions(onNew: () -> Unit, onAnalytics: () -> Unit, onPhotos: () -> Unit, onStrength: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        ActionTile("Nuevo", Icons.Default.Add, TapeYellow, onNew, Modifier.weight(1f))
        ActionTile("Análisis", Icons.AutoMirrored.Filled.ShowChart, TapeYellow, onAnalytics, Modifier.weight(1f))
        ActionTile("Fotos", Icons.Default.PhotoLibrary, TapeGreen, onPhotos, Modifier.weight(1f))
        ActionTile("Fuerza", Icons.Default.FitnessCenter, TapeYellow, onStrength, Modifier.weight(1f))
    }
}

@Composable
private fun ActionTile(label: String, icon: ImageVector, tint: Color, onClick: () -> Unit, modifier: Modifier) {
    Card(
        modifier.clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = TapeCard),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, TapeOutline),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 4.dp)) {
            Box(
                Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(tint.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = tint, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.height(7.dp))
            Text(label, color = TapeText, style = TapeType.CaptionStrong, maxLines = 1)
        }
    }
}

@Composable
private fun RecompositionCard(result: RecompositionResult?, since: Long?) {
    SectionCard(title = "Recomposición corporal") {
        if (result == null) {
            Text("Registra peso y % de grasa en al menos dos fechas para ver tu recomposición.", color = TapeTextSecondary, style = TapeType.Body)
            return@SectionCard
        }
        Text(
            if (result.isRecomposition) "Has perdido grasa y ganado masa magra." else "Cambios desde tu primer registro.",
            color = TapeText,
            style = TapeType.BodyStrong,
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            RecompStat("Grasa perdida", result.fatLostKg, TapeGreen, Modifier.weight(1f))
            RecompStat("Grasa ganada", result.fatGainedKg, TapeRed, Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            RecompStat("Músculo ganado", result.leanGainedKg, TapeGreen, Modifier.weight(1f))
            RecompStat("Músculo perdido", result.leanLostKg, TapeRed, Modifier.weight(1f))
        }
        since?.let {
            Spacer(Modifier.height(10.dp))
            Text("Desde ${Format.date(it)}", color = TapeTextSecondary, style = TapeType.Caption)
        }
    }
}

@Composable
private fun RecompStat(label: String, valueKg: Double, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(TapeSurface)
            .padding(12.dp),
    ) {
        Text(label, color = TapeTextSecondary, style = TapeType.Caption)
        Spacer(Modifier.height(4.dp))
        Text(
            if (valueKg > 0.0001) "${Format.num(valueKg)} kg" else "--",
            color = if (valueKg > 0.0001) color else TapeTextSecondary,
            style = TapeType.MetricSmall,
        )
    }
}

@Composable
private fun PersonalRecordsCard(prs: com.tapelog.app.domain.StrengthPrs, onOpen: () -> Unit) {
    SectionCard(modifier = Modifier.clickable(onClick = onOpen), title = "Últimos PR") {
        PrRow("Press banca", prs.bench)
        PrRow("Sentadilla", prs.squat)
        PrRow("Peso muerto", prs.deadlift)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Ver Strength Records", color = TapeYellow, style = TapeType.Label)
            Spacer(Modifier.size(4.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = TapeYellow, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun PrRow(label: String, entry: PrEntry) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Default.EmojiEvents,
            null,
            tint = if (entry.valueKg != null) TapeYellow else TapeTextSecondary.copy(alpha = 0.5f),
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.size(8.dp))
        Text(label, color = TapeTextSecondary, style = TapeType.Body, modifier = Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                entry.valueKg?.let { "${Format.num(it)} kg" } ?: "--",
                color = TapeText,
                style = TapeType.Numeric,
            )
            Text(entry.achievedAt?.let { Format.date(it) } ?: "Sin registro", color = TapeTextSecondary, style = TapeType.Caption)
        }
    }
}

@Composable
private fun DashboardStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    tile: Boolean = false,
) {
    val base = if (tile) {
        modifier.clip(RoundedCornerShape(12.dp)).background(TapeSurface).padding(horizontal = 10.dp, vertical = 9.dp)
    } else {
        modifier
    }
    Column(base) {
        Text(label, color = TapeTextSecondary, style = TapeType.Caption, maxLines = 1)
        Spacer(Modifier.height(3.dp))
        Text(
            value,
            color = if (accent) TapeYellow else TapeText,
            style = TapeType.MetricSmall,
            maxLines = 1,
        )
    }
}

@Composable
private fun ToolRow(label: String, description: String, route: String, onOpen: (String) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(TapeSurface)
            .clickable { onOpen(route) }
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(TapeYellow.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Default.FitnessCenter, null, tint = TapeYellow, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.size(10.dp))
        Column(Modifier.weight(1f)) {
            Text(label, color = TapeText, style = TapeType.BodyStrong)
            Text(description, color = TapeTextSecondary, style = TapeType.Caption)
        }
        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = TapeTextSecondary, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun DeltaLine(row: DeltaRow) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(row.label, color = TapeTextSecondary, style = TapeType.Body, modifier = Modifier.weight(1f))
        Text(
            "${Format.num(row.previous)} → ${Format.num(row.current)}",
            color = TapeText,
            style = TapeType.Numeric,
            modifier = Modifier.padding(end = 10.dp),
        )
        DeltaText(abs = row.absDiff, pct = row.pctDiff, unit = row.unit)
    }
}
