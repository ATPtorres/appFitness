package com.tapelog.app.ui.workout

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.tapelog.app.core.Format
import com.tapelog.app.core.TapeCard
import com.tapelog.app.core.TapeDisabled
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
import com.tapelog.app.data.local.ExerciseEntity
import com.tapelog.app.data.local.WorkoutSetEntity
import com.tapelog.app.domain.MAX_EXERCISE_DESCRIPTION_LENGTH
import com.tapelog.app.domain.MuscleVolumeEntry
import com.tapelog.app.domain.model.ExerciseCategory
import com.tapelog.app.domain.model.MuscleGroup
import com.tapelog.app.domain.model.WeightUnit
import com.tapelog.app.ui.common.PrimaryButton
import com.tapelog.app.ui.common.SecondaryButton
import com.tapelog.app.ui.common.StatusChip
import com.tapelog.app.ui.common.TapeChip
import com.tapelog.app.ui.common.TapeProgressBar
import com.tapelog.app.ui.common.TapeTextField
import java.util.Locale

internal fun formatTimer(milliseconds: Long): String {
    val totalSeconds = (milliseconds / 1000L).coerceAtLeast(0L)
    return "%02d:%02d".format(Locale.US, totalSeconds / 60L, totalSeconds % 60L)
}

internal fun formatNumber(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString() else "%.1f".format(Locale.US, value)

internal fun formatWeight(weightKg: Double?, unit: WeightUnit): String {
    val value = weightKg?.let { if (unit == WeightUnit.LB) it * 2.2046226218 else it } ?: return "—"
    return formatNumber(value)
}

internal fun formatPreviousSet(previous: com.tapelog.app.data.local.WorkoutSetEntity?, unit: WeightUnit): String {
    if (previous == null) return "—"
    if (previous.trackingType == com.tapelog.app.data.local.WorkoutSetEntity.TYPE_TIME) {
        val seconds = previous.durationSeconds ?: return "—"
        return if (previous.weightKg != null) "${formatWeight(previous.weightKg, unit)}·${seconds}s" else "${seconds}s"
    }
    val reps = previous.repetitions ?: return "—"
    val weight = previous.weightKg?.let { formatWeight(it, unit) } ?: "PC"
    return "$weight×$reps"
}

/** Duración compacta de una serie por tiempo: 45 s o 1:05. */
internal fun formatSetDuration(seconds: Int?): String {
    if (seconds == null) return "—"
    return if (seconds >= 60) "%d:%02d".format(Locale.US, seconds / 60, seconds % 60) else "${seconds}s"
}

/** Confirmación destructiva reutilizable en el módulo de entrenamientos. */
@Composable
internal fun ConfirmDeleteDialog(
    title: String,
    message: String,
    confirmLabel: String = "Eliminar",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TapeCard,
        shape = RoundedCornerShape(20.dp),
        title = { Text(title, style = TapeType.SectionTitle, color = TapeText) },
        text = { Text(message, style = TapeType.Body, color = TapeTextSecondary) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = TapeRed),
            ) { Text(confirmLabel, style = TapeType.Label) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", style = TapeType.Label, color = TapeTextSecondary)
            }
        },
    )
}

/** Selector compacto de unidad: un toque alterna kg/lb sin abrir menús. */
@Composable
internal fun UnitToggle(
    unit: WeightUnit,
    onToggle: (WeightUnit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val next = if (unit == WeightUnit.KG) WeightUnit.LB else WeightUnit.KG
    Row(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(TapeElevated)
            .border(1.dp, TapeOutline, RoundedCornerShape(10.dp))
            .clickable { onToggle(next) }
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(Icons.Default.SwapHoriz, contentDescription = "Cambiar unidad", tint = TapeYellow, modifier = Modifier.size(15.dp))
        Text(unit.label, color = TapeText, style = TapeType.Label)
    }
}

/** Entrada numérica grande y compacta para registrar series con rapidez. */
@Composable
internal fun CompactNumberField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    allowDecimal: Boolean = true,
    enabled: Boolean = true,
    completed: Boolean = false,
    contentDescription: String? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val borderColor = when {
        focused && enabled -> TapeYellow
        completed -> TapeGreen.copy(alpha = 0.8f)
        else -> TapeOutline
    }
    val container = when {
        completed -> TapeGreen.copy(alpha = 0.12f)
        focused && enabled -> TapeElevated
        else -> TapeSurface
    }
    val shape = RoundedCornerShape(11.dp)
    Box(
        modifier = modifier
            .height(46.dp)
            .clip(shape)
            .background(if (enabled) container else TapeSurface.copy(alpha = 0.5f))
            .border(1.dp, borderColor, shape),
        contentAlignment = Alignment.Center,
    ) {
        BasicTextField(
            value = value,
            onValueChange = { raw ->
                if (!enabled) return@BasicTextField
                val filtered = raw.filter { it.isDigit() || (allowDecimal && (it == '.' || it == ',')) }
                    .replace(',', '.')
                if (filtered.count { it == '.' } <= 1) onValueChange(filtered)
            },
            enabled = enabled,
            singleLine = true,
            interactionSource = interactionSource,
            textStyle = TextStyle(
                color = if (enabled) TapeText else TapeDisabled,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                fontFeatureSettings = "tnum",
            ),
            keyboardOptions = KeyboardOptions(
                keyboardType = if (allowDecimal) KeyboardType.Decimal else KeyboardType.Number,
            ),
            cursorBrush = SolidColor(TapeYellow),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.Center) {
                    if (value.isEmpty()) {
                        Text(
                            "—",
                            color = if (enabled) TapeTextSecondary.copy(alpha = 0.6f) else TapeDisabled,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    inner()
                }
            },
        )
    }
}

/** Descripción plegable de un ejercicio: cerrada por defecto para no recargar las tarjetas. */
@Composable
internal fun ExerciseDescriptionBlock(
    description: String,
    modifier: Modifier = Modifier,
) {
    if (description.isBlank()) return
    var expanded by remember(description) { mutableStateOf(false) }
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { expanded = !expanded }
                .padding(vertical = 5.dp, horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (expanded) "Ocultar descripción" else "Ver descripción",
                color = TapeYellow,
                style = TapeType.CaptionStrong,
            )
            Spacer(Modifier.width(3.dp))
            Icon(
                if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = TapeYellow,
                modifier = Modifier.size(16.dp),
            )
        }
        if (expanded) {
            Surface(
                color = TapeSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, TapeOutline),
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 4.dp),
            ) {
                Text(
                    description,
                    color = TapeTextSecondary,
                    style = TapeType.Body,
                    modifier = Modifier.padding(10.dp),
                )
            }
        }
    }
}

/** Línea compacta con categoría, músculo principal y secundarios de un ejercicio. */
internal fun exerciseClassificationLine(exercise: ExerciseEntity): String = buildString {
    append(exercise.exerciseCategory.displayName)
    append(" · ")
    append(exercise.muscleGroup.displayName)
    val secondary = exercise.secondaryMuscleGroups.joinToString { it.displayName }
    if (secondary.isNotBlank()) append(" · Sec: $secondary")
}

@Composable
private fun Spacer(modifier: Modifier) = Box(modifier)

@Composable
internal fun ExercisePickerDialog(
    title: String,
    exercises: List<ExerciseEntity>,
    onSelect: (ExerciseEntity) -> Unit,
    onDismiss: () -> Unit,
    onCreate: (() -> Unit)? = null,
) {
    var query by remember { mutableStateOf("") }
    var muscleFilter by remember { mutableStateOf<MuscleGroup?>(null) }
    // Solo los grupos que existen en el catálogo, en el orden del catálogo.
    val availableGroups = remember(exercises) {
        MuscleGroup.entries.filter { group -> exercises.any { it.muscleGroup == group } }
    }
    val filtered = remember(exercises, query, muscleFilter) {
        val clean = query.trim().lowercase(Locale.ROOT)
        exercises.filter { exercise ->
            (muscleFilter == null || exercise.muscleGroup == muscleFilter) &&
                (
                    clean.isEmpty() ||
                        exercise.name.lowercase(Locale.ROOT).contains(clean) ||
                        exercise.muscleGroup.displayName.lowercase(Locale.ROOT).contains(clean)
                    )
        }
    }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = TapeCard,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, TapeOutline),
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(title, style = TapeType.SectionTitle, color = TapeText)
                TapeTextField(
                    label = "Buscar",
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "Buscar ejercicio",
                    leadingIcon = Icons.Default.Search,
                    modifier = Modifier.fillMaxWidth(),
                )
                // Filtro por grupo muscular (solo el principal del ejercicio).
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TapeChip(
                        label = "Todos",
                        selected = muscleFilter == null,
                        onClick = { muscleFilter = null },
                    )
                    availableGroups.forEach { group ->
                        TapeChip(
                            label = group.displayName,
                            selected = muscleFilter == group,
                            onClick = { muscleFilter = if (muscleFilter == group) null else group },
                        )
                    }
                }
                val activeGroup = muscleFilter
                Text(
                    "${filtered.size} ejercicio${if (filtered.size == 1) "" else "s"}" +
                        if (activeGroup != null) " · ${activeGroup.displayName}" else "",
                    color = TapeTextSecondary,
                    style = TapeType.Caption,
                )
                if (filtered.isEmpty()) {
                    Text("No hay ejercicios que coincidan.", color = TapeTextSecondary, style = TapeType.Body)
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 330.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(filtered, key = { it.id }) { exercise ->
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(TapeSurface)
                                    .border(1.dp, TapeOutline, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelect(exercise) }
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(exercise.name, color = TapeText, style = TapeType.CardTitle)
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            "${exerciseClassificationLine(exercise)} · ${exercise.unit.label}",
                                            color = TapeTextSecondary,
                                            style = TapeType.Caption,
                                        )
                                    }
                                }
                                if (exercise.description.isNotBlank()) {
                                    ExerciseDescriptionBlock(
                                        description = exercise.description,
                                        modifier = Modifier.padding(top = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (onCreate != null) {
                        PrimaryButton(
                            text = "Crear ejercicio",
                            onClick = onCreate,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    SecondaryButton(
                        text = "Cancelar",
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun ExerciseEditorDialog(
    existing: ExerciseEntity? = null,
    onDismiss: () -> Unit,
    onSave: (String, MuscleGroup, List<MuscleGroup>, WeightUnit, ExerciseCategory, String) -> Unit,
) {
    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var muscle by remember(existing?.id) { mutableStateOf(existing?.muscleGroup) }
    var secondary by remember(existing?.id) {
        mutableStateOf(existing?.secondaryMuscleGroups?.toSet().orEmpty())
    }
    var muscleMenu by remember { mutableStateOf(false) }
    var unit by remember(existing?.id) { mutableStateOf(existing?.unit ?: WeightUnit.KG) }
    var category by remember(existing?.id) {
        mutableStateOf(existing?.exerciseCategory ?: ExerciseCategory.DEFAULT)
    }
    var description by remember(existing?.id) { mutableStateOf(existing?.description.orEmpty()) }
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = TapeText,
        unfocusedTextColor = TapeText,
        disabledTextColor = TapeDisabled,
        focusedContainerColor = TapeSurface,
        unfocusedContainerColor = TapeSurface,
        focusedBorderColor = TapeYellow,
        unfocusedBorderColor = TapeOutline,
        disabledBorderColor = TapeOutline,
        cursorColor = TapeYellow,
        focusedLabelColor = TapeYellow,
        unfocusedLabelColor = TapeTextSecondary,
        focusedTrailingIconColor = TapeYellow,
        unfocusedTrailingIconColor = TapeTextSecondary,
        focusedPlaceholderColor = TapeDisabled,
        unfocusedPlaceholderColor = TapeDisabled,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TapeCard,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                if (existing == null) "Nuevo ejercicio" else "Editar ejercicio",
                style = TapeType.SectionTitle,
                color = TapeText,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TapeTextField(
                    label = "Nombre del ejercicio *",
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                )
                ExposedDropdownMenuBox(expanded = muscleMenu, onExpandedChange = { muscleMenu = it }) {
                    OutlinedTextField(
                        value = muscle?.displayName.orEmpty(),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Músculo principal *", style = TapeType.Label) },
                        placeholder = { Text("Selecciona un grupo", color = TapeDisabled, style = TapeType.Body) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = muscleMenu) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
                        singleLine = true,
                        textStyle = TapeType.Input,
                        shape = RoundedCornerShape(12.dp),
                        colors = fieldColors,
                    )
                    ExposedDropdownMenu(expanded = muscleMenu, onDismissRequest = { muscleMenu = false }) {
                        MuscleGroup.entries.forEach { group ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        group.displayName,
                                        color = if (group == muscle) TapeYellow else TapeText,
                                        style = TapeType.BodyStrong,
                                    )
                                },
                                onClick = {
                                    muscle = group
                                    secondary = secondary - group
                                    muscleMenu = false
                                },
                            )
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Músculos secundarios (opcional, 0.5 series cada uno)", color = TapeTextSecondary, style = TapeType.Caption)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        MuscleGroup.entries.filter { it != muscle }.forEach { group ->
                            TapeChip(
                                label = group.displayName,
                                selected = group in secondary,
                                onClick = {
                                    secondary = if (group in secondary) secondary - group else secondary + group
                                },
                            )
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Unidad de este ejercicio", color = TapeTextSecondary, style = TapeType.Caption)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        WeightUnit.entries.forEach { option ->
                            TapeChip(
                                label = option.label,
                                selected = unit == option,
                                onClick = { unit = option },
                            )
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Categoría", color = TapeTextSecondary, style = TapeType.Caption)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ExerciseCategory.entries.forEach { option ->
                            TapeChip(
                                label = option.displayName,
                                selected = category == option,
                                onClick = { category = option },
                            )
                        }
                    }
                }
                TapeTextField(
                    label = "Descripción (opcional)",
                    value = description,
                    onValueChange = { value ->
                        if (value.length <= MAX_EXERCISE_DESCRIPTION_LENGTH) description = value
                    },
                    placeholder = "Materiales, ejecución y cómo registrar el peso",
                    singleLine = false,
                    minLines = 4,
                    textStyle = TapeType.Body,
                    supportingText = "${description.length}/$MAX_EXERCISE_DESCRIPTION_LENGTH",
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { muscle?.let { onSave(name, it, secondary.toList(), unit, category, description) } },
                enabled = name.isNotBlank() && muscle != null,
            ) { Text(if (existing == null) "Crear" else "Guardar", style = TapeType.Label) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", style = TapeType.Label, color = TapeTextSecondary)
            }
        },
    )
}

/**
 * Editor rápido de dropsets: muestra la serie base, las bajadas ya registradas
 * y permite añadir o eliminar segmentos sin salir del entrenamiento.
 */
@Composable
internal fun DropSetDialog(
    set: WorkoutSetEntity,
    unit: WeightUnit,
    onAdd: (Double, Int) -> Unit,
    onRemove: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var weight by remember(set.id) { mutableStateOf("") }
    var reps by remember(set.id) { mutableStateOf("") }
    val parsedWeight = weight.replace(',', '.').toDoubleOrNull()
    val parsedReps = reps.toIntOrNull()
    val canAdd = parsedWeight != null && parsedWeight >= 0.0 && parsedReps != null && parsedReps > 0 && set.drops.size < 10
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TapeCard,
        shape = RoundedCornerShape(22.dp),
        title = { Text("Dropset de la serie ${set.setNumber}", style = TapeType.SectionTitle, color = TapeText) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    color = TapeSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, TapeOutline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        "Serie base: ${formatWeight(set.weightKg, unit)} ${unit.label} × ${set.repetitions ?: 0}",
                        color = TapeText,
                        style = TapeType.BodyStrong,
                        modifier = Modifier.padding(12.dp),
                    )
                }
                Text(
                    "Registra cada bajada de peso y repeticiones. El volumen del drop se suma al total.",
                    color = TapeTextSecondary,
                    style = TapeType.Caption,
                )
                if (set.drops.isEmpty()) {
                    Text("Todavía no hay bajadas.", color = TapeTextSecondary, style = TapeType.Caption)
                } else {
                    set.drops.forEachIndexed { index, drop ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(TapeSurface)
                                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "Drop ${index + 1}: ${formatWeight(drop.weightKg, unit)} ${unit.label} × ${drop.repetitions}",
                                color = TapeText,
                                style = TapeType.Body,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { onRemove(index) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Eliminar drop", tint = TapeRed, modifier = Modifier.size(19.dp))
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TapeTextField(
                        label = "Peso (${unit.label})",
                        value = weight,
                        onValueChange = { raw ->
                            if (raw.all { it.isDigit() || it == '.' || it == ',' }) {
                                weight = raw.replace(',', '.')
                            }
                        },
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f),
                    )
                    TapeTextField(
                        label = "Reps",
                        value = reps,
                        onValueChange = { reps = it.filter { ch -> ch.isDigit() }.take(4) },
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(0.8f),
                    )
                }
                SecondaryButton(
                    text = "Añadir drop",
                    icon = Icons.Default.Add,
                    onClick = {
                        if (canAdd) {
                            onAdd(parsedWeight!!, parsedReps!!)
                            weight = ""
                            reps = ""
                        }
                    },
                    enabled = canAdd,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Listo", style = TapeType.Label) }
        },
    )
}

/** Desglose ponderado del volumen de series por músculo en una rutina. */
@Composable
internal fun MuscleVolumeDialog(
    title: String,
    entries: List<MuscleVolumeEntry>,
    primaryWeight: Double,
    secondaryWeight: Double,
    includeIndirect: Boolean = true,
    onIncludeIndirectChange: ((Boolean) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TapeCard,
        shape = RoundedCornerShape(22.dp),
        title = { Text(title, style = TapeType.SectionTitle, color = TapeText) },
        text = {
            val contentMaxHeight = LocalConfiguration.current.screenHeightDp.dp * 0.55f
            // Todo el cuerpo del diálogo se desplaza dentro de una altura máxima para
            // que, con muchos músculos, ninguna serie quede oculta fuera de la pantalla.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = contentMaxHeight)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    "Series ponderadas: principal ×${Format.num(primaryWeight, 2)} · secundario ×${Format.num(secondaryWeight, 2)}.",
                    color = TapeTextSecondary,
                    style = TapeType.Caption,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Volumen indirecto", color = TapeText, style = TapeType.BodyStrong)
                        Text(
                            if (includeIndirect) {
                                "Activado: suma series directas e indirectas ponderadas."
                            } else {
                                "Desactivado: solo series directas (indirectas = 0)."
                            },
                            color = TapeTextSecondary,
                            style = TapeType.Caption,
                        )
                    }
                    Switch(
                        checked = includeIndirect,
                        onCheckedChange = { onIncludeIndirectChange?.invoke(it) },
                        enabled = onIncludeIndirectChange != null,
                    )
                }
                if (entries.isEmpty()) {
                    Text("Añade ejercicios con músculos para ver el desglose.", color = TapeTextSecondary, style = TapeType.Body)
                } else {
                    val maxSets = maxOf(1.0, entries.maxOf { it.weightedSets })
                    entries.forEach { entry ->
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(entry.muscle.displayName, color = TapeText, style = TapeType.BodyStrong)
                                Text("${Format.num(entry.weightedSets, 1)} series", color = TapeYellow, style = TapeType.Numeric)
                            }
                            TapeProgressBar(
                                progress = (entry.weightedSets / maxSets).toFloat().coerceIn(0f, 1f),
                                color = TapeYellow,
                                trackColor = TapeElevated,
                                height = 8.dp,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar", style = TapeType.Label) }
        },
    )
}
