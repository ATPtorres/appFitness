package com.tapelog.app.ui.edit

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tapelog.app.TapelogApp
import com.tapelog.app.core.Format
import com.tapelog.app.core.TapeRed
import com.tapelog.app.core.TapeSurfaceVariant
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.core.tabularBody
import com.tapelog.app.data.PendingPhoto
import com.tapelog.app.data.local.MeasurementRecordEntity
import com.tapelog.app.data.local.RecordPhotoEntity
import com.tapelog.app.domain.calc.BodyComposition
import com.tapelog.app.domain.calc.NavyBodyFat
import com.tapelog.app.domain.model.PhotoType
import com.tapelog.app.domain.model.Profile
import com.tapelog.app.ui.common.NumField
import com.tapelog.app.ui.common.PhotoThumb
import com.tapelog.app.ui.common.PrimaryButton
import com.tapelog.app.ui.common.RowButton
import com.tapelog.app.ui.common.ScreenScaffold
import com.tapelog.app.ui.common.SectionCard
import com.tapelog.app.ui.common.parseDouble
import kotlinx.coroutines.launch
import java.io.File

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
    var existingPhotoTypes by remember { mutableStateOf<Map<Long, PhotoType>>(emptyMap()) }
    var pendingPhotoTypes by remember { mutableStateOf<Map<String, PhotoType>>(emptyMap()) }
    var removedPhotoIds by remember { mutableStateOf<List<Long>>(emptyList()) }
    var error by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var classifyExistingId by remember { mutableStateOf<Long?>(null) }
    var classifyPendingPath by remember { mutableStateOf<String?>(null) }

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
            existingPhotoTypes = rwp.photos.associate { it.id to it.type }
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

    ScreenScaffold(title = if (recordId > 0) "Editar Body Record" else "Nuevo Body Record", onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SectionCard(title = "Fecha y nota") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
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
                        "Cuello" to { v: String -> neck = v }, "Cintura" to { v: String -> waist = v },
                        "Cadera" to { v: String -> hips = v }, "Pecho" to { v: String -> chest = v },
                        "Bajo pecho" to { v: String -> underbust = v }, "Brazo" to { v: String -> arm = v },
                        "Antebrazo" to { v: String -> forearm = v }, "Muslo" to { v: String -> thigh = v },
                        "Pantorrilla" to { v: String -> calf = v },
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        fields.forEach { (label, value) ->
                            NumField(label, value, setters.getValue(label), unit = "cm", modifier = Modifier.width(150.dp))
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
                SectionCard(title = "Strength Records") {
                    Text(
                        "Los récords de banca, sentadilla y peso muerto se registran por separado para mantener este registro enfocado en tu cuerpo.",
                        color = TapeTextMuted,
                        style = tabularBody,
                    )
                }
            }

            item {
                SectionCard(title = "Fotos del registro") {
                    if (existingPhotos.isEmpty() && pendingPhotos.isEmpty()) {
                        Text("Aún no hay fotos en este registro.", style = tabularBody, color = TapeTextMuted)
                        Spacer(Modifier.height(10.dp))
                    } else {
                        Text("Toca una foto para clasificarla como frente, perfil o espalda.", style = tabularBody, color = TapeTextMuted)
                        Spacer(Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            existingPhotos.forEach { photo ->
                                val type = existingPhotoTypes[photo.id] ?: PhotoType.UNKNOWN
                                PhotoWithType(
                                    filePath = photo.relativePath,
                                    type = type,
                                    onClick = { classifyExistingId = photo.id },
                                    onDelete = {
                                        existingPhotos = existingPhotos.filterNot { it.id == photo.id }
                                        existingPhotoTypes = existingPhotoTypes - photo.id
                                        removedPhotoIds = removedPhotoIds + photo.id
                                    },
                                )
                            }
                            pendingPhotos.forEach { rel ->
                                val type = pendingPhotoTypes[rel] ?: PhotoType.UNKNOWN
                                PhotoWithType(
                                    filePath = rel,
                                    type = type,
                                    onClick = { classifyPendingPath = rel },
                                    onDelete = {
                                        container.photoManager.delete(rel)
                                        pendingPhotos = pendingPhotos - rel
                                        pendingPhotoTypes = pendingPhotoTypes - rel
                                    },
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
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
                            weight.parseDouble(), height.parseDouble(), neck.parseDouble(), waist.parseDouble(),
                            hips.parseDouble(), chest.parseDouble(), underbust.parseDouble(), arm.parseDouble(),
                            forearm.parseDouble(), thigh.parseDouble(), calf.parseDouble(), manualPgc.parseDouble(),
                        ).any { it != null }
                        if (!anyData && existingPhotos.isEmpty() && pendingPhotos.isEmpty()) {
                            error = "Registra al menos un dato o una foto antes de guardar."
                            return@PrimaryButton
                        }
                        val numericTexts = listOf(
                            weight, height, neck, waist, hips, chest, underbust, arm, forearm, thigh, calf, manualPgc,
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
                            // Los básicos viven en Strength Records, no en Body Records.
                            squat1rmKg = null,
                            bench1rmKg = null,
                            deadlift1rmKg = null,
                        )
                        val pending = pendingPhotos.map { rel ->
                            PendingPhoto(rel, pendingPhotoTypes[rel] ?: PhotoType.UNKNOWN)
                        }
                        val changedTypes = existingPhotoTypes.filter { (id, type) ->
                            existingPhotos.firstOrNull { it.id == id }?.type != type
                        }
                        scope.launch {
                            container.repository.save(rec, pending, removedPhotoIds, changedTypes)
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

        classifyExistingId?.let { photoId ->
            PhotoTypeDialog(
                current = existingPhotoTypes[photoId] ?: PhotoType.UNKNOWN,
                onSelect = { type ->
                    existingPhotoTypes = existingPhotoTypes + (photoId to type)
                    classifyExistingId = null
                },
                onDismiss = { classifyExistingId = null },
            )
        }
        classifyPendingPath?.let { path ->
            PhotoTypeDialog(
                current = pendingPhotoTypes[path] ?: PhotoType.UNKNOWN,
                onSelect = { type ->
                    pendingPhotoTypes = pendingPhotoTypes + (path to type)
                    classifyPendingPath = null
                },
                onDismiss = { classifyPendingPath = null },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhotoWithType(
    filePath: String,
    type: PhotoType,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    Box(modifier = Modifier.size(96.dp)) {
        PhotoThumb(
            filePath = filePath,
            onClick = onClick,
            onDelete = onDelete,
            modifier = Modifier.fillMaxSize(),
        )
        Text(
            text = type.label,
            style = MaterialTheme.typography.labelSmall,
            color = TapeText,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(TapeSurfaceVariant.copy(alpha = 0.85f))
                .padding(vertical = 3.dp)
                .clickable { onClick() },
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

@Composable
private fun PhotoTypeDialog(
    current: PhotoType,
    onSelect: (PhotoType) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Clasificar foto") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PhotoType.entries.forEach { option ->
                    val selected = option == current
                    TextButton(
                        onClick = { onSelect(option) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            if (selected) "✓ ${option.label}" else option.label,
                            color = if (selected) TapeText else TapeTextMuted,
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } },
    )
}
