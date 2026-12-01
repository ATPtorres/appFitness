package com.tapelog.app.ui.edit

import android.Manifest
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tapelog.app.TapelogApp
import com.tapelog.app.core.Format
import com.tapelog.app.core.TapeRed
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.core.fromKg
import com.tapelog.app.core.tabularBody
import com.tapelog.app.core.toKg
import com.tapelog.app.data.local.MeasurementRecordEntity
import com.tapelog.app.data.local.RecordPhotoEntity
import com.tapelog.app.domain.calc.BodyComposition
import com.tapelog.app.domain.calc.NavyBodyFat
import com.tapelog.app.domain.calc.OneRm
import com.tapelog.app.domain.model.Lift
import com.tapelog.app.domain.model.Profile
import com.tapelog.app.domain.model.WeightUnit
import com.tapelog.app.ui.common.NumField
import com.tapelog.app.ui.common.PhotoThumb
import com.tapelog.app.ui.common.PrimaryButton
import com.tapelog.app.ui.common.RowButton
import com.tapelog.app.ui.common.ScreenScaffold
import com.tapelog.app.ui.common.SectionCard
import com.tapelog.app.ui.common.parseDouble
import kotlinx.coroutines.launch
import java.io.File

private enum class LiftMode { MANUAL, BY_REPS }

private data class LiftState(
    val mode: LiftMode,
    val manual: String,
    val weight: String,
    val reps: String,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RecordEditScreen(
    recordId: Long,
    onSaved: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val container = remember { (context.applicationContext as TapelogApp).container }
    val scope = rememberCoroutineScope()
    val profile by container.profileStore.profile.collectAsStateWithLifecycle(Profile())

    var timestamp by remember { mutableStateOf(System.currentTimeMillis()) }
    var weight by remember { mutableStateOf("") }
    var height by remember { mutableStateOf(profile.heightCm?.let { Format.num(it, 0) } ?: "") }
    var neck by remember { mutableStateOf("") }
    var waist by remember { mutableStateOf("") }
    var hips by remember { mutableStateOf("") }
    var chest by remember { mutableStateOf("") }
    var underbust by remember { mutableStateOf("") }
    var arm by remember { mutableStateOf("") }
    var forearm by remember { mutableStateOf("") }
    var thigh by remember { mutableStateOf("") }
    var calf by remember { mutableStateOf("") }
    var manualPgc by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    var existingPhotos by remember { mutableStateOf<List<RecordPhotoEntity>>(emptyList()) }
    var pendingPhotos by remember { mutableStateOf<List<String>>(emptyList()) }
    var removedPhotoIds by remember { mutableStateOf<List<Long>>(emptyList()) }
    var error by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var basicsExpanded by remember { mutableStateOf(false) }

    // Estado por básico: modo + entradas
    var squat by remember { mutableStateOf(LiftState(LiftMode.MANUAL, "", "", "")) }
    var bench by remember { mutableStateOf(LiftState(LiftMode.MANUAL, "", "", "")) }
    var deadlift by remember { mutableStateOf(LiftState(LiftMode.MANUAL, "", "", "")) }

    LaunchedEffect(profile.heightCm) {
        if (recordId == 0L && height.isBlank()) {
            height = profile.heightCm?.let { Format.num(it, 0) } ?: ""
        }
    }

    LaunchedEffect(recordId, profile.preferredUnit) {
        if (recordId > 0) {
            val rwp = container.repository.getWithPhotos(recordId) ?: return@LaunchedEffect
            val r = rwp.record
            timestamp = r.timestamp
            weight = r.weightKg?.let { Format.num(it, 1) } ?: ""
            height = r.heightCm?.let { Format.num(it, 0) } ?: ""
            neck = r.neckCm?.let { Format.num(it) } ?: ""
            waist = r.waistCm?.let { Format.num(it) } ?: ""
            hips = r.hipsCm?.let { Format.num(it) } ?: ""
            chest = r.chestCm?.let { Format.num(it) } ?: ""
            underbust = r.underbustCm?.let { Format.num(it) } ?: ""
            arm = r.armCm?.let { Format.num(it) } ?: ""
            forearm = r.forearmCm?.let { Format.num(it) } ?: ""
            thigh = r.thighCm?.let { Format.num(it) } ?: ""
            calf = r.calfCm?.let { Format.num(it) } ?: ""
            manualPgc = r.bodyFatPctManual?.let { Format.num(it) } ?: ""
            note = r.note
            existingPhotos = rwp.photos
            fun liftState(valueKg: Double?): LiftState {
                if (valueKg == null) return LiftState(LiftMode.MANUAL, "", "", "")
                return LiftState(LiftMode.MANUAL, Format.num(valueKg.fromKg(profile.preferredUnit)), "", "")
            }
            squat = liftState(r.squat1rmKg)
            bench = liftState(r.bench1rmKg)
            deadlift = liftState(r.deadlift1rmKg)
        }
    }

    // Cámara y galería
    var captureFile by remember { mutableStateOf<File?>(null) }
    val takePictureLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val f = captureFile
        if (success && f != null) {
            container.photoManager.importCameraFile(f, null)?.let { pendingPhotos = pendingPhotos + it }
        } else f?.delete()
        captureFile = null
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val file = container.photoManager.captureTempFile()
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            captureFile = file
            takePictureLauncher.launch(uri)
        }
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        uris.forEach { uri ->
            container.photoManager.importGallery(uri, null)?.let { pendingPhotos = pendingPhotos + it }
        }
    }

    fun launchCamera() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!granted) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
            return
        }
        val file = container.photoManager.captureTempFile()
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        captureFile = file
        takePictureLauncher.launch(uri)
    }

    val computedPgc = NavyBodyFat.calculate(
        sex = profile.sex,
        waistCm = waist.parseDouble(),
        neckCm = neck.parseDouble(),
        hipsCm = hips.parseDouble(),
        heightCm = height.parseDouble() ?: profile.heightCm,
    )
    val effectivePgc = manualPgc.parseDouble() ?: computedPgc
    val previewComp = if (weight.parseDouble() != null && effectivePgc != null) {
        val h = height.parseDouble() ?: profile.heightCm
        if (h != null) BodyComposition.compute(weight.parseDouble()!!, effectivePgc, h) else null
    } else null

    ScreenScaffold(title = if (recordId > 0) "Editar registro" else "Nuevo registro", onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SectionCard(title = "Fecha y nota") {
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text(Format.dateTime(timestamp), style = tabularBody, color = TapeText, modifier = Modifier.weight(1f))
                        TextButton(onClick = { showDatePicker = true }) { Text("Cambiar fecha") }
                    }
                    Spacer(Modifier.height(6.dp))
                    NumField("Nota breve (ej. en ayunas, semana 8)", note, { note = it }, modifier = Modifier.fillMaxWidth())
                }
            }

            item {
                SectionCard(title = "Peso y talla") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NumField("Peso corporal", weight, { weight = it }, unit = "kg", modifier = Modifier.weight(1f))
                        NumField("Estatura", height, { height = it }, unit = "cm", modifier = Modifier.weight(1f))
                    }
                }
            }

            item {
                SectionCard(title = "Medidas (cm)") {
                    val fields = listOf(
                        "Cuello" to neck, "Cintura" to waist, "Cadera" to hips, "Pecho" to chest,
                        "Bajo pecho" to underbust, "Brazo" to arm, "Antebrazo" to forearm,
                        "Muslo" to thigh, "Pantorrilla" to calf,
                    )
                    val setters = mapOf(
                        "Cuello" to { v: String -> neck = v }, "Cintura" to { v -> waist = v },
                        "Cadera" to { v -> hips = v }, "Pecho" to { v -> chest = v },
                        "Bajo pecho" to { v -> underbust = v }, "Brazo" to { v -> arm = v },
                        "Antebrazo" to { v -> forearm = v }, "Muslo" to { v -> thigh = v },
                        "Pantorrilla" to { v -> calf = v },
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        fields.forEach { (label, value) ->
                            NumField(label, value, setters[label]!!, unit = "cm", modifier = Modifier.width(150.dp))
                        }
                    }
                }
            }

            item {
                SectionCard(title = "Composición corporal") {
                    Text("PGC método de la Marina: ${Format.percent(computedPgc)}", style = tabularBody, color = TapeText)
                    Spacer(Modifier.height(6.dp))
                    NumField(
                        "PGC manual (sobrescribe la Marina)", manualPgc, { manualPgc = it },
                        unit = "%", modifier = Modifier.fillMaxWidth(),
                    )
                    if (previewComp != null) {
                        Spacer(Modifier.height(8.dp))
                        Text("Masa grasa: ${Format.num(previewComp.fatMassKg)} kg", style = tabularBody, color = TapeText)
                        Text("FFM: ${Format.num(previewComp.ffmKg)} kg", style = tabularBody, color = TapeText)
                        Text("FFMI bruto: ${Format.num(previewComp.ffmiRaw)}", style = tabularBody, color = TapeText)
                        Text("FFMI normalizado: ${Format.num(previewComp.ffmiNormalized)}", style = tabularBody, color = TapeText)
                    }
                }
            }

            item {
                SectionCard {
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text("Fuerza en básicos (1RM)", style = tabularBody, color = TapeText, modifier = Modifier.weight(1f))
                        TextButton(onClick = { basicsExpanded = !basicsExpanded }) {
                            Text(if (basicsExpanded) "Ocultar" else "Mostrar")
                        }
                    }
                    if (basicsExpanded) {
                        Spacer(Modifier.height(8.dp))
                        LiftEditor(Lift.SQUAT, squat, { squat = it }, profile.preferredUnit)
                        LiftEditor(Lift.BENCH, bench, { bench = it }, profile.preferredUnit)
                        LiftEditor(Lift.DEADLIFT, deadlift, { deadlift = it }, profile.preferredUnit)
                    }
                }
            }

            item {
                SectionCard(title = "Fotos del registro") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        existingPhotos.forEach { photo ->
                            PhotoThumb(
                                filePath = photo.relativePath,
                                onClick = { },
                                onDelete = {
                                    existingPhotos = existingPhotos.filterNot { it.id == photo.id }
                                    removedPhotoIds = removedPhotoIds + photo.id
                                },
                                modifier = Modifier.size(84.dp),
                            )
                        }
                        pendingPhotos.forEach { rel ->
                            PhotoThumb(
                                filePath = rel,
                                onClick = { },
                                onDelete = {
                                    container.photoManager.delete(rel)
                                    pendingPhotos = pendingPhotos - rel
                                },
                                modifier = Modifier.size(84.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        RowButton(text = "Cámara", onClick = { launchCamera() }, modifier = Modifier.weight(1f))
                        RowButton(text = "Galería", onClick = { galleryLauncher.launch("image/*") }, modifier = Modifier.weight(1f))
                    }
                }
            }

            item {
                if (error.isNotBlank()) Text(error, color = TapeRed, style = tabularBody)
                PrimaryButton(
                    text = "Guardar registro",
                    onClick = {
                        val anyData = listOf(
                            weight.parseDouble(), height.parseDouble(), neck.parseDouble(), waist.parseDouble(), hips.parseDouble(),
                            chest.parseDouble(), underbust.parseDouble(), arm.parseDouble(), forearm.parseDouble(),
                            thigh.parseDouble(), calf.parseDouble(), manualPgc.parseDouble(),
                            squat.manual.parseDouble(), squat.weight.parseDouble(), bench.manual.parseDouble(),
                            bench.weight.parseDouble(), deadlift.manual.parseDouble(), deadlift.weight.parseDouble(),
                        ).any { it != null }
                        if (!anyData && existingPhotos.isEmpty() && pendingPhotos.isEmpty()) {
                            error = "Registra al menos un dato o una foto antes de guardar."
                            return@PrimaryButton
                        }
                        val liftStates = listOf(squat, bench, deadlift)
                        val invalidLiftInput = liftStates.any { state ->
                            when (state.mode) {
                                LiftMode.MANUAL -> state.manual.isNotBlank() &&
                                    (state.manual.parseDouble()?.let { it.isFinite() && it > 0.0 } != true)
                                LiftMode.BY_REPS -> (state.weight.isNotBlank() || state.reps.isNotBlank()) &&
                                    (state.weight.parseDouble()?.let { it.isFinite() && it > 0.0 } != true ||
                                        state.reps.toIntOrNull()?.let { it in 1..15 } != true)
                            }
                        }
                        if (invalidLiftInput) {
                            error = "Revisa los pesos y repeticiones de los ejercicios básicos."
                            return@PrimaryButton
                        }
                        val numericTexts = listOf(
                            weight, height, neck, waist, hips, chest, underbust, arm, forearm, thigh, calf,
                            manualPgc, squat.manual, squat.weight, bench.manual, bench.weight, deadlift.manual, deadlift.weight,
                        )
                        if (numericTexts.any { it.isNotBlank() && it.parseDouble() == null }) {
                            error = "Corrige los campos numéricos antes de guardar."
                            return@PrimaryButton
                        }
                        val enteredNumbers = listOf(
                            weight.parseDouble(), height.parseDouble(), neck.parseDouble(), waist.parseDouble(),
                            hips.parseDouble(), chest.parseDouble(), underbust.parseDouble(), arm.parseDouble(),
                            forearm.parseDouble(), thigh.parseDouble(), calf.parseDouble(), manualPgc.parseDouble(),
                        ).filterNotNull()
                        if (enteredNumbers.any { !it.isFinite() || it < 0.0 }) {
                            error = "Usa valores numéricos positivos."
                            return@PrimaryButton
                        }
                        if (weight.parseDouble()?.let { it !in 20.0..500.0 } == true ||
                            height.parseDouble()?.let { it !in 100.0..250.0 } == true ||
                            manualPgc.parseDouble()?.let { it !in 0.0..100.0 } == true ||
                            listOf(neck, waist, hips, chest, underbust, arm, forearm, thigh, calf)
                                .mapNotNull { it.parseDouble() }.any { it !in 1.0..300.0 }) {
                            error = "Revisa el peso, estatura, medidas y porcentaje de grasa."
                            return@PrimaryButton
                        }
                        val unit = profile.preferredUnit
                        val rec = MeasurementRecordEntity(
                            id = recordId,
                            timestamp = timestamp,
                            weightKg = weight.parseDouble(),
                            heightCm = height.parseDouble(),
                            neckCm = neck.parseDouble(),
                            waistCm = waist.parseDouble(),
                            hipsCm = hips.parseDouble(),
                            chestCm = chest.parseDouble(),
                            underbustCm = underbust.parseDouble(),
                            armCm = arm.parseDouble(),
                            forearmCm = forearm.parseDouble(),
                            thighCm = thigh.parseDouble(),
                            calfCm = calf.parseDouble(),
                            note = note.trim(),
                            bodyFatPctManual = manualPgc.parseDouble(),
                            bodyFatPctComputed = computedPgc,
                            squat1rmKg = resolveLift(squat, unit),
                            bench1rmKg = resolveLift(bench, unit),
                            deadlift1rmKg = resolveLift(deadlift, unit),
                        )
                        scope.launch {
                            container.repository.save(rec, pendingPhotos, removedPhotoIds)
                            onSaved()
                        }
                    },
                )
                Spacer(Modifier.height(16.dp))
            }
        }

        if (showDatePicker) {
            val dateState = rememberDatePickerState(initialSelectedDateMillis = timestamp)
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        dateState.selectedDateMillis?.let { timestamp = it }
                        showDatePicker = false
                    }) { Text("Aceptar") }
                },
                dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancelar") } },
            ) {
                androidx.compose.material3.DatePicker(state = dateState)
            }
        }
    }
}

private fun resolveLift(state: LiftState, unit: WeightUnit): Double? = when (state.mode) {
    LiftMode.MANUAL -> state.manual.parseDouble()?.toKg(unit)
    LiftMode.BY_REPS -> {
        val w = state.weight.parseDouble()
        val r = state.reps.toIntOrNull()
        if (w != null && r != null && r in 1..15) OneRm.enteredToKg(w, r, unit) else null
    }
}

@Composable
private fun LiftEditor(lift: Lift, state: LiftState, onChange: (LiftState) -> Unit, unit: WeightUnit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(lift.label, style = tabularBody, color = TapeText)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = state.mode == LiftMode.MANUAL, onClick = { onChange(state.copy(mode = LiftMode.MANUAL)) },
                label = { Text("1RM manual") })
            FilterChip(selected = state.mode == LiftMode.BY_REPS, onClick = { onChange(state.copy(mode = LiftMode.BY_REPS)) },
                label = { Text("Por peso + reps") })
        }
        Spacer(Modifier.height(6.dp))
        if (state.mode == LiftMode.MANUAL) {
            NumField("1RM (${unit.label})", state.manual, { onChange(state.copy(manual = it)) }, unit = unit.label)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumField("Peso", state.weight, { onChange(state.copy(weight = it)) }, unit = unit.label, modifier = Modifier.weight(1f))
                NumField("Reps (1-15)", state.reps, { onChange(state.copy(reps = it)) }, modifier = Modifier.weight(1f))
            }
            val est = state.weight.parseDouble()?.let { w ->
                state.reps.toIntOrNull()?.takeIf { r -> r in 1..15 }?.let { r -> OneRm.estimate(w, r) }
            }
            if (est != null) {
                Text("1RM estimado: ${Format.num(est)} ${unit.label}", style = tabularBody, color = com.tapelog.app.core.TapeYellow)
            }
        }
    }
}

