package com.tapelog.app.ui.workout

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.tapelog.app.core.TapeGreen
import com.tapelog.app.core.TapeOutline
import com.tapelog.app.core.TapeRed
import com.tapelog.app.core.TapeSurface
import com.tapelog.app.core.TapeSurfaceVariant
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.data.local.ExerciseEntity
import com.tapelog.app.domain.model.MuscleGroup
import com.tapelog.app.domain.model.WeightUnit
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

internal fun formatPreviousSet(weightKg: Double?, reps: Int?, unit: WeightUnit): String {
    if (weightKg == null && reps == null) return "—"
    val weight = weightKg?.let { formatWeight(it, unit) } ?: "PC"
    return "$weight×${reps ?: "—"}"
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
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = TapeRed),
            ) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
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
            .height(32.dp)
            .background(TapeSurfaceVariant, RoundedCornerShape(7.dp))
            .border(1.dp, TapeOutline, RoundedCornerShape(7.dp))
            .clickable { onToggle(next) }
            .padding(horizontal = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(Icons.Default.SwapHoriz, contentDescription = "Cambiar unidad", tint = TapeTextMuted, modifier = Modifier.width(14.dp))
        Text(unit.label, color = TapeText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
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
    val borderColor = if (completed) TapeGreen.copy(alpha = 0.7f) else TapeOutline
    val textColor = if (completed) TapeGreen else TapeText
    Box(
        modifier = modifier
            .height(44.dp)
            .background(if (completed) Color(0xFF0E2417) else TapeSurface, RoundedCornerShape(7.dp))
            .border(1.dp, borderColor, RoundedCornerShape(7.dp)),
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
            textStyle = TextStyle(
                color = textColor,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                fontFeatureSettings = "tnum",
            ),
            keyboardOptions = KeyboardOptions(
                keyboardType = if (allowDecimal) KeyboardType.Decimal else KeyboardType.Number,
            ),
            cursorBrush = SolidColor(TapeGreen),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.Center) {
                    if (value.isEmpty()) {
                        Text("—", color = TapeTextMuted.copy(alpha = 0.6f), fontSize = 16.sp)
                    }
                    inner()
                }
            },
        )
    }
}

@Composable
internal fun ExercisePickerDialog(
    title: String,
    exercises: List<ExerciseEntity>,
    onSelect: (ExerciseEntity) -> Unit,
    onDismiss: () -> Unit,
    onCreate: (() -> Unit)? = null,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(exercises, query) {
        val clean = query.trim().lowercase(Locale.ROOT)
        if (clean.isEmpty()) exercises else exercises.filter {
            it.name.lowercase(Locale.ROOT).contains(clean) ||
                it.muscleGroup.displayName.lowercase(Locale.ROOT).contains(clean)
        }
    }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = TapeSurface,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(title, color = TapeText, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Buscar ejercicio") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (filtered.isEmpty()) {
                    Text("No hay ejercicios que coincidan.", color = TapeTextMuted)
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        items(filtered, key = { it.id }) { exercise ->
                            Row(
                                Modifier.fillMaxWidth()
                                    .clickable { onSelect(exercise) }
                                    .padding(vertical = 11.dp, horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(exercise.name, color = TapeText, fontSize = 15.sp)
                                    Text(
                                        "${exercise.muscleGroup.displayName} · ${exercise.unit.label}",
                                        color = TapeTextMuted,
                                        fontSize = 12.sp,
                                    )
                                }
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (onCreate != null) {
                        OutlinedButton(onClick = onCreate, modifier = Modifier.weight(1f)) {
                            Text("Crear ejercicio")
                        }
                    }
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Cancelar")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CreateExerciseDialog(
    onDismiss: () -> Unit,
    onCreate: (String, MuscleGroup, WeightUnit) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var muscle by remember { mutableStateOf<MuscleGroup?>(null) }
    var muscleMenu by remember { mutableStateOf(false) }
    var unit by remember { mutableStateOf(WeightUnit.KG) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nuevo ejercicio") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre del ejercicio") },
                    singleLine = true,
                )
                ExposedDropdownMenuBox(expanded = muscleMenu, onExpandedChange = { muscleMenu = it }) {
                    OutlinedTextField(
                        value = muscle?.displayName.orEmpty(),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Músculo principal") },
                        placeholder = { Text("Selecciona un grupo") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = muscleMenu) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
                        singleLine = true,
                    )
                    ExposedDropdownMenu(expanded = muscleMenu, onDismissRequest = { muscleMenu = false }) {
                        MuscleGroup.entries.forEach { group ->
                            DropdownMenuItem(
                                text = { Text(group.displayName) },
                                onClick = { muscle = group; muscleMenu = false },
                            )
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Unidad de este ejercicio", color = TapeTextMuted, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WeightUnit.entries.forEach { option ->
                            FilterChip(
                                selected = unit == option,
                                onClick = { unit = option },
                                label = { Text(option.label) },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { muscle?.let { onCreate(name, it, unit) } },
                enabled = name.isNotBlank() && muscle != null,
            ) { Text("Crear") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
