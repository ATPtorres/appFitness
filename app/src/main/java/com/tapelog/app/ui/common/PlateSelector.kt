package com.tapelog.app.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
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
import com.tapelog.app.core.toKg
import com.tapelog.app.domain.calc.PlateCalculator
import com.tapelog.app.domain.model.WeightUnit
import com.tapelog.app.ui.common.parseDouble

/**
 * Icono visual de disco de gimnasio. El color imita los discos habituales
 * (rojo 25 kg, azul 20 kg, amarillo 15 kg, verde 10 kg…).
 */
@Composable
fun GymPlateIcon(
    plateWeight: Double,
    unit: WeightUnit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
) {
    val weightKg = plateWeight.toKg(unit)
    val color = when {
        weightKg >= 24.0 -> Color(0xFFE04848)
        weightKg >= 19.0 -> Color(0xFF3D7BE8)
        weightKg >= 14.0 -> Color(0xFFE9C93A)
        weightKg >= 9.0 -> Color(0xFF35B86A)
        weightKg >= 4.0 -> Color(0xFFE8E8E8)
        weightKg >= 2.0 -> Color(0xFF9AA0A6)
        else -> Color(0xFFB8BEC6)
    }
    val labelColor = if (weightKg >= 4.0 && weightKg < 9.0) Color(0xFF1A1A1A) else Color.White
    Box(
        modifier = modifier
            .size(size)
            .background(color.copy(alpha = 0.18f), CircleShape)
            .border(2.dp, color, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(size)) {
            val radius = this.size.minDimension / 2f
            drawCircle(color = color, radius = radius * 0.86f, style = Stroke(width = radius * 0.12f))
            drawCircle(color = color.copy(alpha = 0.35f), radius = radius * 0.62f, style = Stroke(width = radius * 0.08f))
            drawCircle(color = TapeSurface, radius = radius * 0.22f)
        }
        Text(
            text = trimPlate(plateWeight),
            color = labelColor,
            fontSize = if (size >= 40.dp) 11.sp else 9.sp,
            fontWeight = FontWeight.Bold,
            style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
        )
    }
}

private fun trimPlate(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString() else Format.num(value, 2).trimEnd('0').trimEnd('.')

/** Pila visual de discos por lado a partir de un plan de la calculadora. */
@Composable
fun PlateStack(
    items: List<PlateCalculator.PlateItem>,
    unit: WeightUnit,
    modifier: Modifier = Modifier,
) {
    val expanded = remember(items) {
        items.filter { it.perSide > 0 }.flatMap { item -> List(item.perSide) { item.plateWeight } }
    }
    if (expanded.isEmpty()) {
        Text("Sin discos: solo la barra.", color = TapeTextMuted, style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"))
        return
    }
    Row(
        modifier = modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        expanded.forEach { weight ->
            GymPlateIcon(plateWeight = weight, unit = unit)
        }
        Spacer(Modifier.size(2.dp))
        Text("por lado", color = TapeTextMuted, fontSize = 11.sp)
    }
}

/**
 * Selector rápido de discos: se escribe el peso total y la unidad, y la app
 * muestra la combinación de discos como iconos visuales.
 */
@Composable
fun PlateSelectorDialog(
    initialWeightDisplay: String,
    unit: WeightUnit,
    barWeightKg: Double,
    availablePlatesKg: List<Double>,
    onDismiss: () -> Unit,
    onConfirm: (displayWeight: Double, unit: WeightUnit) -> Unit,
) {
    var selectedUnit by remember { mutableStateOf(unit) }
    var targetText by remember(initialWeightDisplay, unit) { mutableStateOf(initialWeightDisplay) }
    var lastUnit by remember { mutableStateOf(unit) }

    fun convertTarget(newUnit: WeightUnit) {
        if (newUnit == lastUnit) return
        targetText = targetText.parseDouble()
            ?.toKg(lastUnit)
            ?.fromKg(newUnit)
            ?.let { Format.num(it, 2).trimEnd('0').trimEnd('.') }
            .orEmpty()
        lastUnit = newUnit
        selectedUnit = newUnit
    }

    val platesInUnit = availablePlatesKg.map { it.fromKg(selectedUnit) }
    val barInUnit = barWeightKg.fromKg(selectedUnit)
    val target = targetText.parseDouble()
    val plan = if (target != null && target > barInUnit && platesInUnit.isNotEmpty()) {
        PlateCalculator.plan(target, barInUnit, platesInUnit)
    } else {
        null
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = TapeSurface,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp),
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Seleccionar discos", color = TapeText, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    "Escribe el peso total. Verás cada disco por lado como un icono.",
                    color = TapeTextMuted,
                    fontSize = 13.sp,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = targetText,
                        onValueChange = { raw ->
                            if (raw.all { it.isDigit() || it == '.' || it == ',' }) {
                                targetText = raw.replace(',', '.')
                            }
                        },
                        label = { Text("Peso total *") },
                        suffix = { Text(selectedUnit.label, color = TapeTextMuted) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        FilterChip(selected = selectedUnit == WeightUnit.KG, onClick = { convertTarget(WeightUnit.KG) }, label = { Text("kg") })
                        FilterChip(selected = selectedUnit == WeightUnit.LB, onClick = { convertTarget(WeightUnit.LB) }, label = { Text("lb") })
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(-5.0, -2.5, 2.5, 5.0).forEach { delta ->
                        OutlinedButton(
                            onClick = {
                                val base = targetText.parseDouble() ?: barInUnit
                                val next = (base + delta).coerceAtLeast(0.0)
                                targetText = Format.num(next, 2).trimEnd('0').trimEnd('.')
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 2.dp, vertical = 8.dp),
                        ) {
                            Text(if (delta > 0) "+${trimPlate(delta)}" else trimPlate(delta), fontSize = 12.sp)
                        }
                    }
                }

                Surface(
                    color = TapeSurfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Barra", color = TapeTextMuted, fontSize = 12.sp)
                            Text("${trimPlate(barInUnit)} ${selectedUnit.label}", color = TapeText, fontSize = 12.sp)
                        }
                        if (plan != null) {
                            Text(
                                "Peso real: ${trimPlate(plan.achievedTotal)} ${selectedUnit.label}",
                                color = TapeGreen,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                            )
                            PlateStack(items = plan.items, unit = selectedUnit)
                        } else {
                            Text(
                                if (target == null) "Introduce un peso total."
                                else "El peso total debe superar la barra.",
                                color = TapeTextMuted,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(0.8f)) { Text("Cancelar") }
                    Button(
                        onClick = { target?.let { onConfirm(it, selectedUnit) } },
                        enabled = target != null && target > 0.0,
                        modifier = Modifier.weight(1.4f),
                        colors = ButtonDefaults.buttonColors(containerColor = TapeYellow, contentColor = Color(0xFF1A1A1A)),
                    ) {
                        Text(if (target != null) "Usar ${trimPlate(target)} ${selectedUnit.label}" else "Usar peso")
                    }
                }
            }
        }
    }
}
