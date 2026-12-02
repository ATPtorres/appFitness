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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tapelog.app.TapelogApp
import com.tapelog.app.core.Format
import com.tapelog.app.core.TapeBlue
import com.tapelog.app.core.TapeGreen
import com.tapelog.app.core.TapeOutline
import com.tapelog.app.core.TapeSurface
import com.tapelog.app.core.TapeSurfaceVariant
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.core.TapeYellow
import com.tapelog.app.core.fromKg
import com.tapelog.app.core.tabularBody
import com.tapelog.app.data.local.RecordWithPhotos
import com.tapelog.app.domain.calc.BodyComposition
import com.tapelog.app.domain.calc.Deltas
import com.tapelog.app.domain.calc.DeltaRow
import com.tapelog.app.domain.model.CompareBaseline
import com.tapelog.app.domain.model.Lift
import com.tapelog.app.ui.common.DeltaText
import com.tapelog.app.ui.common.SectionCard
import com.tapelog.app.ui.common.PhotoThumb
import com.tapelog.app.ui.nav.Routes
import com.tapelog.app.ui.progress.ProgressViewModel
import com.tapelog.app.ui.progress.ProgressViewModelFactory

@Composable
fun DashboardScreen(
    onNewRecord: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenCompare: () -> Unit,
    onOpenCalc: (String) -> Unit,
    onOpenDetail: (Long) -> Unit,
    onOpenPhoto: (Long) -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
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

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 18.dp, bottom = 28.dp),
    ) {
        item { DashboardHeader(records.size, onOpenHistory) }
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
            item { LatestSnapshot(latest, composition, weightChange) { onOpenDetail(record.id) } }
            item { QuickActions(onNewRecord, onOpenHistory, onOpenCompare) { onOpenCalc(Routes.CALC_PHOTOS) } }
            item {
                SectionCard(title = "Tu progreso") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        DashboardStat("Registros", records.size.toString(), Modifier.weight(1f))
                        DashboardStat("Seguimiento", days?.let { "${it}d" } ?: "--", Modifier.weight(1f))
                        DashboardStat("Cambio", Format.signed(weightChange, 1, "kg"), Modifier.weight(1f), true)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Desde ${oldest?.let { Format.date(it.timestamp) } ?: "hoy"}", color = TapeTextMuted, style = tabularBody)
                }
            }
            item {
                SectionCard(modifier = Modifier.animateContentSize(), title = "Comparativa") {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.weight(1f)) {
                            Text(baseline?.let { "Comparando con ${Format.date(it.record.timestamp)}" } ?: "Elige una referencia", color = TapeTextMuted, style = tabularBody)
                            Text("Cambios de medidas y fuerza", color = TapeText)
                        }
                        IconButton(onClick = { compareOpen = !compareOpen }) { Icon(if (compareOpen) Icons.Default.ExpandLess else Icons.Default.ExpandMore, null, tint = TapeText) }
                    }
                    AnimatedVisibility(compareOpen, enter = fadeIn() + slideInVertically { it / 3 }) {
                        Column {
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(onClick = { baselineMenuOpen = true }, modifier = Modifier.fillMaxWidth()) { Text("Cambiar referencia") }
                            DropdownMenu(baselineMenuOpen, { baselineMenuOpen = false }) {
                                records.sortedByDescending { it.record.timestamp }.forEach { option ->
                                    DropdownMenuItem(text = { Text(Format.date(option.record.timestamp)) }, onClick = { customBaselineId = option.record.id; baselineMenuOpen = false })
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Deltas.measures(baseline?.record, record).filter { it.current != null || it.previous != null }.forEach { DeltaLine(it) }
                            val lifts = Lift.entries.mapNotNull { lift ->
                                val previous = liftValue(baseline?.record, lift)?.fromKg(profile.preferredUnit)
                                val current = liftValue(record, lift)?.fromKg(profile.preferredUnit)
                                if (previous == null && current == null) null else DeltaRow(lift.label, previous, current, profile.preferredUnit.label)
                            }
                            if (lifts.isNotEmpty()) { Spacer(Modifier.height(8.dp)); Text("Básicos (1RM)", color = TapeYellow, style = tabularBody); lifts.forEach { DeltaLine(it) } }
                        }
                    }
                }
            }
            if (latest.photos.isNotEmpty()) {
                item {
                    SectionCard(title = "Fotos recientes") {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            latest.photos.take(5).forEach { photo -> PhotoThumb(photo.relativePath, { onOpenPhoto(photo.id) }, Modifier.size(62.dp).clip(RoundedCornerShape(8.dp))) }
                        }
                    }
                }
            }
        }
        item {
            SectionCard(modifier = Modifier.animateContentSize()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.BarChart, null, tint = TapeBlue)
                    Spacer(Modifier.size(10.dp))
                    Column(Modifier.weight(1f)) { Text("Herramientas", color = TapeText, fontWeight = FontWeight.Medium); Text("Calculadoras y utilidades", color = TapeTextMuted, style = tabularBody) }
                    IconButton(onClick = { toolsOpen = !toolsOpen }) { Icon(if (toolsOpen) Icons.Default.ExpandLess else Icons.Default.ExpandMore, null, tint = TapeText) }
                }
                AnimatedVisibility(toolsOpen, enter = fadeIn() + slideInVertically { it / 3 }) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 12.dp)) {
                        ToolRow("FFMI", "Composición corporal", Routes.CALC_FFMI, onOpenCalc)
                        ToolRow("Calorías", "Gasto y objetivos", Routes.CALC_CALORIES, onOpenCalc)
                        ToolRow("1RM", "Fuerza estimada", Routes.CALC_ONERM, onOpenCalc)
                        ToolRow("Discos / descanso", "Preparación del entrenamiento", Routes.CALC_PLATES, onOpenCalc)
                    }
                }
            }
        }
    }
}

@Composable private fun DashboardHeader(count: Int, onHistory: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Box(Modifier.size(42.dp).clip(CircleShape).background(TapeYellow), contentAlignment = Alignment.Center) { Text("TL", color = Color(0xFF151515), fontWeight = FontWeight.Bold, fontSize = 14.sp) }
        Spacer(Modifier.size(12.dp))
        Column(Modifier.weight(1f)) { Text("Tu progreso", color = TapeText, fontSize = 24.sp, fontWeight = FontWeight.SemiBold); Text(if (count == 0) "Empieza tu registro personal" else "Una vista clara de tu evolución", color = TapeTextMuted, style = tabularBody) }
        IconButton(onClick = onHistory) { Icon(Icons.Default.CalendarMonth, "Abrir historial", tint = TapeText) }
    }
}

@Composable private fun EmptyDashboard(onNewRecord: () -> Unit) {
    SectionCard {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp)) {
            Box(Modifier.size(58.dp).clip(CircleShape).background(TapeSurfaceVariant), contentAlignment = Alignment.Center) { Icon(Icons.Default.Scale, null, tint = TapeYellow, modifier = Modifier.size(28.dp)) }
            Spacer(Modifier.height(14.dp)); Text("Tu progreso empieza aquí", color = TapeText, fontSize = 18.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(6.dp)); Text("Registra peso, medidas, fuerza y fotos para construir tu historial.", color = TapeTextMuted, style = tabularBody)
            Spacer(Modifier.height(16.dp)); Button(onClick = onNewRecord, colors = ButtonDefaults.buttonColors(containerColor = TapeYellow, contentColor = Color(0xFF151515))) { Icon(Icons.Default.Add, null); Spacer(Modifier.size(6.dp)); Text("Crear primer registro") }
        }
    }
}

@Composable private fun LatestSnapshot(latest: RecordWithPhotos, composition: BodyComposition.Composition?, change: Double?, onOpen: () -> Unit) {
    val record = latest.record
    Card(Modifier.fillMaxWidth().clickable(onClick = onOpen), colors = CardDefaults.cardColors(containerColor = TapeSurfaceVariant), shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, TapeOutline)) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) { Column(Modifier.weight(1f)) { Text("ÚLTIMO REGISTRO", color = TapeYellow, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp); Spacer(Modifier.height(4.dp)); Text(Format.date(record.timestamp), color = TapeTextMuted, style = tabularBody) }; Icon(Icons.Default.ChevronRight, "Ver detalle", tint = TapeTextMuted) }
            Spacer(Modifier.height(18.dp)); Row(verticalAlignment = Alignment.Bottom) { Text(Format.num(record.weightKg), color = TapeText, fontSize = 38.sp, fontWeight = FontWeight.SemiBold); Spacer(Modifier.size(6.dp)); Text("kg", color = TapeTextMuted, style = tabularBody, modifier = Modifier.padding(bottom = 6.dp)); Spacer(Modifier.weight(1f)); change?.let { Text(Format.signed(it, 1, "kg"), color = if (it <= 0) TapeGreen else TapeYellow, style = tabularBody, modifier = Modifier.padding(bottom = 6.dp)) } }
            Spacer(Modifier.height(16.dp)); Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) { DashboardStat("% grasa", Format.percent(record.effectivePgc), Modifier.weight(1f)); DashboardStat("Masa magra", composition?.let { "${Format.num(it.ffmKg)} kg" } ?: "--", Modifier.weight(1f)); DashboardStat("FFMI", composition?.let { Format.num(it.ffmiNormalized) } ?: "--", Modifier.weight(1f)) }
        }
    }
}

@Composable private fun QuickActions(onNew: () -> Unit, onHistory: () -> Unit, onCompare: () -> Unit, onPhotos: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) { ActionTile("Nuevo", Icons.Default.Add, TapeYellow, onNew, Modifier.weight(1f)); ActionTile("Historial", Icons.Default.CalendarMonth, TapeBlue, onHistory, Modifier.weight(1f)); ActionTile("Comparar", Icons.Default.BarChart, TapeGreen, onCompare, Modifier.weight(1f)); ActionTile("Fotos", Icons.Default.PhotoLibrary, TapeYellow, onPhotos, Modifier.weight(1f)) }
}

@Composable private fun ActionTile(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, onClick: () -> Unit, modifier: Modifier) {
    Card(modifier.clickable(onClick = onClick), colors = CardDefaults.cardColors(containerColor = TapeSurface), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, TapeOutline)) { Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) { Icon(icon, null, tint = tint, modifier = Modifier.size(21.dp)); Spacer(Modifier.height(6.dp)); Text(label, color = TapeText, fontSize = 11.sp) } }
}

@Composable private fun DashboardStat(label: String, value: String, modifier: Modifier = Modifier, accent: Boolean = false) { Column(modifier) { Text(label, color = TapeTextMuted, fontSize = 11.sp); Spacer(Modifier.height(3.dp)); Text(value, color = if (accent) TapeYellow else TapeText, style = tabularBody, fontWeight = FontWeight.Medium) } }

@Composable private fun ToolRow(label: String, description: String, route: String, onOpen: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { onOpen(route) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.FitnessCenter, null, tint = TapeBlue, modifier = Modifier.size(18.dp)); Spacer(Modifier.size(10.dp)); Column(Modifier.weight(1f)) { Text(label, color = TapeText); Text(description, color = TapeTextMuted, style = tabularBody) }; Icon(Icons.Default.ArrowForward, null, tint = TapeTextMuted, modifier = Modifier.size(18.dp)) }
}

private fun liftValue(record: com.tapelog.app.data.local.MeasurementRecordEntity?, lift: Lift): Double? = when (lift) { Lift.SQUAT -> record?.squat1rmKg; Lift.BENCH -> record?.bench1rmKg; Lift.DEADLIFT -> record?.deadlift1rmKg }

@Composable private fun DeltaLine(row: DeltaRow) { Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) { Text(row.label, color = TapeTextMuted, style = tabularBody, modifier = Modifier.weight(1f)); Text("${Format.num(row.previous)} → ${Format.num(row.current)}", color = TapeText, style = tabularBody, modifier = Modifier.padding(end = 10.dp)); DeltaText(abs = row.absDiff, pct = row.pctDiff, unit = row.unit) } }

