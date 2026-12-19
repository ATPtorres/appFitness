package com.tapelog.app.ui.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tapelog.app.TapelogApp
import com.tapelog.app.core.Format
import com.tapelog.app.core.fromKg
import com.tapelog.app.core.toKg
import com.tapelog.app.core.TapeRed
import com.tapelog.app.core.TapeRedSoft
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.core.TapeTextSecondary
import com.tapelog.app.core.TapeType
import com.tapelog.app.core.TapeYellow
import com.tapelog.app.domain.model.ActivityLevel
import com.tapelog.app.domain.model.CompareBaseline
import com.tapelog.app.domain.model.Profile
import com.tapelog.app.domain.model.Sex
import com.tapelog.app.domain.model.WeightUnit
import com.tapelog.app.ui.common.NumField
import com.tapelog.app.ui.common.PrimaryButton
import com.tapelog.app.ui.common.RowButton
import com.tapelog.app.ui.common.ScreenScaffold
import com.tapelog.app.ui.common.SecondaryButton
import com.tapelog.app.ui.common.SectionCard
import com.tapelog.app.ui.common.TapeChip
import com.tapelog.app.ui.common.TapeIconBadge
import com.tapelog.app.ui.common.TapeTextField
import com.tapelog.app.ui.common.parseDouble
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(onOpenDashboardCustomize: () -> Unit) {
    val context = LocalContext.current
    val container = remember { (context.applicationContext as TapelogApp).container }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val profile by container.profileStore.profile.collectAsStateWithLifecycle(Profile())

    var age by remember { mutableStateOf("") }
    var sex by remember { mutableStateOf<Sex?>(null) }
    var height by remember { mutableStateOf("") }
    var activity by remember { mutableStateOf(ActivityLevel.MODERATE) }
    var unit by remember { mutableStateOf(WeightUnit.KG) }
    var bar by remember { mutableStateOf("20") }
    var plates by remember { mutableStateOf("") }
    var baseline by remember { mutableStateOf(CompareBaseline.LAST) }
    var activityMenu by remember { mutableStateOf(false) }
    var baselineMenu by remember { mutableStateOf(false) }
    var stats by remember { mutableStateOf(0 to 0L) }
    var confirmWipe by remember { mutableStateOf(false) }
    var trainingReminderEnabled by remember { mutableStateOf(false) }
    var trainingReminderTime by remember { mutableStateOf("18:00") }
    var weighInReminderEnabled by remember { mutableStateOf(false) }
    var weighInReminderTime by remember { mutableStateOf("08:00") }

    LaunchedEffect(profile) {
        age = profile.age?.toString() ?: ""
        sex = profile.sex
        height = profile.heightCm?.let { Format.num(it, 0) } ?: ""
        activity = profile.activityLevel
        unit = profile.preferredUnit
        bar = Format.num(profile.defaultBarWeightKg.fromKg(profile.preferredUnit), 1)
        plates = profile.platesKgCsv
        baseline = profile.compareBaseline
        trainingReminderEnabled = profile.trainingReminderEnabled
        trainingReminderTime = "%02d:%02d".format(profile.trainingReminderHour, profile.trainingReminderMinute)
        weighInReminderEnabled = profile.weighInReminderEnabled
        weighInReminderTime = "%02d:%02d".format(profile.weighInReminderHour, profile.weighInReminderMinute)
        stats = container.photoManager.photosStats()
    }

    val exportZip = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) scope.launch {
            runCatching { container.backupManager.exportZip(uri) }
                .onSuccess { Toast.makeText(context, "Respaldo ZIP exportado", Toast.LENGTH_LONG).show() }
                .onFailure { Toast.makeText(context, "No se pudo exportar: ${it.message}", Toast.LENGTH_LONG).show() }
        }
    }
    val importZip = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            runCatching { container.backupManager.importZip(uri) }
                .onSuccess {
                    stats = container.photoManager.photosStats()
                    Toast.makeText(context, "Respaldo restaurado", Toast.LENGTH_LONG).show()
                }
                .onFailure { Toast.makeText(context, "Error al restaurar: ${it.message}", Toast.LENGTH_LONG).show() }
        }
    }
    val exportCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) scope.launch {
            runCatching { container.backupManager.exportCsv(uri) }
                .onSuccess { Toast.makeText(context, "CSV exportado", Toast.LENGTH_LONG).show() }
                .onFailure { Toast.makeText(context, "No se pudo exportar CSV: ${it.message}", Toast.LENGTH_LONG).show() }
        }
    }
    val exportStrengthCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) scope.launch {
            runCatching { container.backupManager.exportStrengthCsv(uri) }
                .onSuccess { Toast.makeText(context, "CSV de fuerza exportado", Toast.LENGTH_LONG).show() }
                .onFailure { Toast.makeText(context, "No se pudo exportar CSV de fuerza: ${it.message}", Toast.LENGTH_LONG).show() }
        }
    }
    val exportTrainingCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) scope.launch {
            runCatching { container.backupManager.exportTrainingCsvZip(uri) }
                .onSuccess { Toast.makeText(context, "CSV de entrenos exportado", Toast.LENGTH_LONG).show() }
                .onFailure { Toast.makeText(context, "No se pudo exportar CSV de entrenos: ${it.message}", Toast.LENGTH_LONG).show() }
        }
    }

    ScreenScaffold(title = "Ajustes y respaldo") { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SectionCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TapeIconBadge(Icons.Default.Person, tint = TapeYellow, size = 46.dp)
                        Spacer(Modifier.width(12.dp))
                        Text("Perfil base", color = TapeText, style = TapeType.SectionTitle)
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NumField("Edad", age, { age = it }, unit = "años", modifier = Modifier.weight(1f))
                        NumField("Estatura", height, { height = it }, unit = "cm", modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TapeChip(label = "Hombre", selected = sex == Sex.MALE, onClick = { sex = Sex.MALE })
                        TapeChip(label = "Mujer", selected = sex == Sex.FEMALE, onClick = { sex = Sex.FEMALE })
                    }
                    Spacer(Modifier.height(14.dp))
                    Text("Actividad por defecto", color = TapeTextMuted, style = TapeType.Label)
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.fillMaxWidth()) {
                        SecondaryButton(
                            text = activity.label,
                            onClick = { activityMenu = true },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        DropdownMenu(expanded = activityMenu, onDismissRequest = { activityMenu = false }) {
                            ActivityLevel.entries.forEach { l ->
                                DropdownMenuItem(text = { Text(l.label) }, onClick = { activity = l; activityMenu = false })
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text("Unidad preferida de carga", color = TapeTextMuted, style = TapeType.Label)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TapeChip(
                            label = "kg",
                            selected = unit == WeightUnit.KG,
                            onClick = { bar = Format.num((bar.parseDouble() ?: 20.0).toKg(unit), 1); unit = WeightUnit.KG },
                        )
                        TapeChip(
                            label = "lb",
                            selected = unit == WeightUnit.LB,
                            onClick = { bar = Format.num((bar.parseDouble() ?: 20.0).toKg(unit).fromKg(WeightUnit.LB), 1); unit = WeightUnit.LB },
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    NumField("Peso de barra por defecto", bar, { bar = it }, unit = unit.label)
                    Spacer(Modifier.height(12.dp))
                    NumField("Discos disponibles (CSV, siempre en kg)", plates, { plates = it }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(14.dp))
                    Text("Referencia de comparación por defecto", color = TapeTextMuted, style = TapeType.Label)
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.fillMaxWidth()) {
                        SecondaryButton(
                            text = baseline.label,
                            onClick = { baselineMenu = true },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        DropdownMenu(expanded = baselineMenu, onDismissRequest = { baselineMenu = false }) {
                            CompareBaseline.entries.forEach { b ->
                                DropdownMenuItem(text = { Text(b.label) }, onClick = { baseline = b; baselineMenu = false })
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    PrimaryButton(text = "Guardar perfil", onClick = {
                        scope.launch {
                            container.profileStore.update { current ->
                                current.copy(
                                    age = age.toIntOrNull(),
                                    sex = sex,
                                    heightCm = height.parseDouble(),
                                    activityLevel = activity,
                                    preferredUnit = unit,
                                    defaultBarWeightKg = (bar.parseDouble() ?: 20.0).toKg(unit),
                                    platesKgCsv = plates,
                                    compareBaseline = baseline,
                                )
                            }
                            Toast.makeText(context, "Perfil guardado", Toast.LENGTH_SHORT).show()
                        }
                    }, modifier = Modifier.fillMaxWidth())
                }
            }
            item {
                SectionCard(title = "Dashboard") {
                    Text("Elige qué métricas quieres ver primero y en qué orden.", color = TapeTextMuted, style = TapeType.Body)
                    Spacer(Modifier.height(10.dp))
                    RowButton(text = "Personalizar Dashboard", onClick = onOpenDashboardCustomize, modifier = Modifier.fillMaxWidth())
                }
            }
            item {
                SectionCard(title = "Almacenamiento local") {
                    Text("Fotos guardadas: ${stats.first}", color = TapeText, style = TapeType.BodyStrong)
                    Spacer(Modifier.height(4.dp))
                    Text("Peso de fotos: ${formatBytes(stats.second)}", color = TapeTextSecondary, style = TapeType.Body)
                    Spacer(Modifier.height(4.dp))
                    Text("Todo se guarda offline en el almacenamiento privado de la app.", color = TapeTextMuted, style = TapeType.Caption)
                }
            }
            item {
                SectionCard(title = "Respaldo y restauración") {
                    RowButton(text = "Exportar ZIP (datos + fotos)", onClick = {
                        exportZip.launch("tapelog_backup_${System.currentTimeMillis()}.zip")
                    }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        RowButton(text = "Importar ZIP", onClick = {
                            importZip.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                        }, modifier = Modifier.weight(1f))
                        RowButton(text = "Exportar CSV", onClick = {
                            exportCsv.launch("tapelog_records.csv")
                        }, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                    SecondaryButton(text = "Exportar CSV de fuerza (SBD)", onClick = {
                        exportStrengthCsv.launch("tapelog_strength.csv")
                    }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(10.dp))
                    SecondaryButton(text = "Exportar CSV de entrenos (ZIP)", onClick = {
                        exportTrainingCsv.launch("tapelog_training_csv.zip")
                    }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(12.dp))
                    Text("Importar reemplaza todos los datos actuales; conviene exportar un ZIP antes.", color = TapeTextMuted, style = TapeType.Caption)
                }
            }
            item {
                SectionCard(title = "Recordatorios") {
                    Text("Notificaciones locales para entrenar o pesarte. Sin internet.", color = TapeTextMuted, style = TapeType.Body)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TapeChip(
                            label = "Entrenamiento",
                            selected = trainingReminderEnabled,
                            onClick = { trainingReminderEnabled = !trainingReminderEnabled },
                        )
                        TapeChip(
                            label = "Pesaje",
                            selected = weighInReminderEnabled,
                            onClick = { weighInReminderEnabled = !weighInReminderEnabled },
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    TapeTextField(
                        label = "Hora entreno (HH:MM)",
                        value = trainingReminderTime,
                        onValueChange = { trainingReminderTime = it.filter { c -> c.isDigit() || c == ':' }.take(5) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    TapeTextField(
                        label = "Hora pesaje (HH:MM)",
                        value = weighInReminderTime,
                        onValueChange = { weighInReminderTime = it.filter { c -> c.isDigit() || c == ':' }.take(5) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(12.dp))
                    RowButton(text = "Guardar recordatorios", onClick = {
                        val (th, tm) = parseTime(trainingReminderTime, 18, 0)
                        val (wh, wm) = parseTime(weighInReminderTime, 8, 0)
                        scope.launch {
                            container.profileStore.update {
                                it.copy(
                                    trainingReminderEnabled = trainingReminderEnabled,
                                    trainingReminderHour = th,
                                    trainingReminderMinute = tm,
                                    weighInReminderEnabled = weighInReminderEnabled,
                                    weighInReminderHour = wh,
                                    weighInReminderMinute = wm,
                                )
                            }
                            com.tapelog.app.data.ReminderScheduler.scheduleAll(context)
                            Toast.makeText(context, "Recordatorios guardados", Toast.LENGTH_SHORT).show()
                        }
                    }, modifier = Modifier.fillMaxWidth())
                }
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = TapeRedSoft),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, TapeRed.copy(alpha = 0.55f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TapeIconBadge(Icons.Default.Warning, tint = TapeRed, size = 40.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("Zona de peligro", color = TapeRed, style = TapeType.CardTitle)
                        }
                        Spacer(Modifier.height(12.dp))
                        SecondaryButton(
                            text = "Borrar todos los datos y fotos",
                            onClick = { confirmWipe = true },
                            icon = Icons.Default.Delete,
                            contentColor = TapeRed,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (confirmWipe) {
        AlertDialog(
            onDismissRequest = { confirmWipe = false },
            title = { Text("¿Borrar TODO?") },
            text = { Text("Se eliminarán registros, cálculos y fotos. No se puede deshacer salvo que tengas un ZIP exportado.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            container.repository.wipeAll()
                            container.strengthRepository.wipeAll()
                            stats = 0 to 0L
                            Toast.makeText(context, "Datos borrados", Toast.LENGTH_SHORT).show()
                        }
                        confirmWipe = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = TapeRed),
                ) { Text("Borrar todo") }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmWipe = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = TapeTextSecondary),
                ) { Text("Cancelar") }
            },
        )
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1_048_576 -> "%.1f MB".format(bytes / 1_048_576.0)
    bytes >= 1024 -> "%.0f KB".format(bytes / 1024.0)
    else -> "$bytes B"
}

private fun parseTime(raw: String, defaultHour: Int, defaultMinute: Int): Pair<Int, Int> {
    val parts = raw.trim().split(":")
    val h = parts.getOrNull(0)?.toIntOrNull() ?: defaultHour
    val m = parts.getOrNull(1)?.toIntOrNull() ?: defaultMinute
    return h.coerceIn(0, 23) to m.coerceIn(0, 59)
}
