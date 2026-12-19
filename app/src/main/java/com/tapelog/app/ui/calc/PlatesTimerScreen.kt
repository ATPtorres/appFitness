package com.tapelog.app.ui.calc

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tapelog.app.TapelogApp
import com.tapelog.app.core.Format
import com.tapelog.app.core.TapeGreen
import com.tapelog.app.core.TapeOutline
import com.tapelog.app.core.TapeRed
import com.tapelog.app.core.TapeSurface
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextSecondary
import com.tapelog.app.core.TapeType
import com.tapelog.app.core.TapeYellow
import com.tapelog.app.core.fromKg
import com.tapelog.app.core.toKg
import com.tapelog.app.domain.calc.PlateCalculator
import com.tapelog.app.domain.model.Profile
import com.tapelog.app.domain.model.WeightUnit
import com.tapelog.app.ui.common.NumField
import com.tapelog.app.ui.common.PlateSelectorDialog
import com.tapelog.app.ui.common.PlateStack
import com.tapelog.app.ui.common.PrimaryButton
import com.tapelog.app.ui.common.RowButton
import com.tapelog.app.ui.common.ScreenScaffold
import com.tapelog.app.ui.common.SecondaryButton
import com.tapelog.app.ui.common.SectionCard
import com.tapelog.app.ui.common.TapeChip
import com.tapelog.app.ui.common.TapeProgressBar
import com.tapelog.app.ui.common.parseDouble
import kotlinx.coroutines.delay

@Composable
fun PlatesTimerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val container = remember { (context.applicationContext as TapelogApp).container }
    val profile by container.profileStore.profile.collectAsStateWithLifecycle(Profile())

    var unit by remember { mutableStateOf(profile.preferredUnit) }
    var target by remember { mutableStateOf("") }
    var bar by remember { mutableStateOf(if (unit == WeightUnit.KG) "20" else "45") }
    var platesText by remember { mutableStateOf(profile.platesKgCsv) }
    var showPlatePicker by remember { mutableStateOf(false) }

    LaunchedEffect(profile.preferredUnit, profile.platesKgCsv, profile.defaultBarWeightKg) {
        unit = profile.preferredUnit
        bar = Format.num(profile.defaultBarWeightKg.fromKg(profile.preferredUnit), 1)
        platesText = profile.platesKgCsv.split(",").mapNotNull { it.trim().toDoubleOrNull() }
            .joinToString(",") { Format.num(it.fromKg(profile.preferredUnit), 2) }
    }

    val available = platesText.split(",").mapNotNull { it.trim().parseDouble() }
    val targetD = target.parseDouble()
    val barD = bar.parseDouble() ?: 0.0
    val plan = if (targetD != null && targetD > barD) PlateCalculator.plan(targetD, barD, available) else null

    ScreenScaffold(title = "Discos en barra y descanso", onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SectionCard(title = "Calculadora de discos (por lado)") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TapeChip(
                            label = "kg",
                            selected = unit == WeightUnit.KG,
                            onClick = {
                                val convertedBar = (bar.parseDouble() ?: profile.defaultBarWeightKg.fromKg(unit)).toKg(unit)
                                val convertedPlates = platesText.split(",").mapNotNull { it.trim().parseDouble() }
                                    .map { it.toKg(unit) }.joinToString(",") { Format.num(it, 2) }
                                unit = WeightUnit.KG
                                bar = Format.num(convertedBar, 1)
                                platesText = convertedPlates
                            },
                        )
                        TapeChip(
                            label = "lb",
                            selected = unit == WeightUnit.LB,
                            onClick = {
                                val convertedBar = (bar.parseDouble() ?: profile.defaultBarWeightKg.fromKg(unit))
                                    .toKg(unit).fromKg(WeightUnit.LB)
                                val convertedPlates = platesText.split(",").mapNotNull { it.trim().parseDouble() }
                                    .map { it.toKg(unit).fromKg(WeightUnit.LB) }.joinToString(",") { Format.num(it, 2) }
                                unit = WeightUnit.LB
                                bar = Format.num(convertedBar, 1)
                                platesText = convertedPlates
                            },
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NumField("Peso total objetivo", target, { target = it }, unit = unit.label, modifier = Modifier.weight(1f))
                        NumField("Peso de la barra", bar, { bar = it }, unit = unit.label, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        RowButton(text = "Barra 20 kg", onClick = { bar = "20" }, modifier = Modifier.weight(1f))
                        RowButton(text = "Barra 45 lb", onClick = { bar = "45" }, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(12.dp))
                    NumField(
                        "Discos disponibles (separados por comas, en ${unit.label})",
                        platesText,
                        { platesText = it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton(
                        text = "Añadir discos con el selector rápido",
                        onClick = { showPlatePicker = true },
                        modifier = Modifier.fillMaxWidth(),
                        icon = Icons.Default.Add,
                    )
                    Spacer(Modifier.height(12.dp))
                    if (plan != null) {
                        Surface(
                            color = TapeSurface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, TapeOutline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "Peso real en barra: ${Format.num(plan.achievedTotal)} ${unit.label}",
                                    color = TapeYellow,
                                    style = TapeType.BodyStrong,
                                )
                                PlateStack(items = plan.items, unit = unit)
                                Text(
                                    "Diferencia vs objetivo: ${Format.signed(plan.deltaKg, 1, unit.label)}",
                                    color = if (plan.deltaKg > 0.0001) TapeGreen else TapeRed,
                                    style = TapeType.CaptionStrong,
                                )
                            }
                        }
                    } else {
                        Text(
                            "Ingresa un objetivo mayor que la barra y discos válidos.",
                            color = TapeTextSecondary,
                            style = TapeType.Body,
                        )
                    }
                }
            }
            item { RestTimerCard() }
        }
    }

    if (showPlatePicker) {
        PlateSelectorDialog(
            initialWeightDisplay = target,
            unit = unit,
            barWeightKg = profile.defaultBarWeightKg,
            availablePlatesKg = profile.platesKgCsv.split(",")
                .mapNotNull { it.trim().replace(',', '.').toDoubleOrNull() }
                .filter { it > 0.0 },
            onDismiss = { showPlatePicker = false },
            onConfirm = { displayWeight, selectedUnit ->
                if (selectedUnit != unit) {
                    val oldUnit = unit
                    val barKg = (bar.parseDouble() ?: profile.defaultBarWeightKg.fromKg(oldUnit)).toKg(oldUnit)
                    val platesKg = platesText.split(",")
                        .mapNotNull { it.trim().parseDouble() }
                        .map { it.toKg(oldUnit) }
                    unit = selectedUnit
                    bar = Format.num(barKg.fromKg(selectedUnit), 1)
                    platesText = platesKg.joinToString(",") { Format.num(it.fromKg(selectedUnit), 2) }
                }
                target = Format.num(displayWeight, 2).trimEnd('0').trimEnd('.')
                showPlatePicker = false
            },
        )
    }
}

@Composable
private fun RestTimerCard() {
    var totalSec by remember { mutableIntStateOf(90) }
    var remaining by remember { mutableIntStateOf(90) }
    var running by remember { mutableStateOf(false) }
    var custom by remember { mutableStateOf("") }

    LaunchedEffect(running) {
        while (running && remaining > 0) {
            delay(1000)
            remaining -= 1
        }
        if (remaining == 0) running = false
    }

    SectionCard(title = "Cronómetro de descanso") {
        val timerColor = if (remaining == 0) TapeGreen else TapeYellow
        Text(
            "%02d:%02d".format(remaining / 60, remaining % 60),
            color = timerColor,
            style = TapeType.Timer,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        TapeProgressBar(
            progress = if (totalSec > 0) remaining.toFloat() / totalSec.toFloat() else 0f,
            color = timerColor,
            height = 6.dp,
        )
        if (remaining == 0) {
            Spacer(Modifier.height(10.dp))
            Text(
                "¡Descanso terminado!",
                color = TapeGreen,
                style = TapeType.BodyStrong,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(60, 90, 120, 180).forEach { s ->
                SecondaryButton(
                    text = "${s}s",
                    onClick = { running = false; totalSec = s; remaining = s },
                    modifier = Modifier.weight(1f),
                    contentColor = if (totalSec == s) TapeYellow else TapeText,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            NumField("Segundos personalizados", custom, { custom = it }, modifier = Modifier.weight(1f))
            RowButton(
                text = "Fijar",
                onClick = { custom.toIntOrNull()?.takeIf { it in 1..7200 }?.let { s -> totalSec = s; remaining = s; running = false } },
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            PrimaryButton(
                text = if (running) "Pausar" else "Iniciar",
                onClick = { running = !running },
                modifier = Modifier.weight(1f),
            )
            SecondaryButton(
                text = "Reiniciar",
                onClick = { running = false; remaining = totalSec },
                modifier = Modifier.weight(1f),
            )
        }
    }
}
