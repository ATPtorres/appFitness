package com.tapelog.app.ui.calc

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tapelog.app.core.Format
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.core.TapeYellow
import com.tapelog.app.core.tabularBody
import com.tapelog.app.domain.calc.OneRm
import com.tapelog.app.domain.model.WeightUnit
import com.tapelog.app.ui.common.NumField
import com.tapelog.app.ui.common.ScreenScaffold
import com.tapelog.app.ui.common.SectionCard
import com.tapelog.app.ui.common.parseDouble

@Composable
fun OneRmCalcScreen(onBack: () -> Unit) {
    var unit by remember { mutableStateOf(WeightUnit.KG) }
    var weight by remember { mutableStateOf("") }
    var reps by remember { mutableStateOf("") }

    val w = weight.parseDouble()
    val r = reps.toIntOrNull()?.takeIf { it in 1..15 }
    val epley = if (w != null && r != null) OneRm.epley(w, r) else null
    val brzycki = if (w != null && r != null) OneRm.brzycki(w, r) else null
    val avg = if (w != null && r != null) OneRm.estimate(w, r) else null
    val table = if (avg != null) OneRm.table(avg, unit) else emptyList()

    ScreenScaffold(title = "1RM y tabla de cargas", onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SectionCard(title = "Entrenamiento realizado") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = unit == WeightUnit.KG, onClick = { unit = WeightUnit.KG }, label = { Text("kg") })
                        FilterChip(selected = unit == WeightUnit.LB, onClick = { unit = WeightUnit.LB }, label = { Text("lb") })
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NumField("Peso levantado", weight, { weight = it }, unit = unit.label, modifier = Modifier.weight(1f))
                        NumField("Repeticiones (1-15)", reps, { reps = it }, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("1RM Epley: ${Format.num(epley)} ${unit.label}", color = TapeText, style = tabularBody)
                    Text("1RM Brzycki: ${brzycki?.let { Format.num(it) + " " + unit.label } ?: "no aplica (r > 12)"}", color = TapeTextMuted, style = tabularBody)
                    Text("1RM promedio usado: ${Format.num(avg)} ${unit.label}", color = TapeYellow, style = tabularBody)
                }
            }
            item {
                SectionCard(title = "Tabla 1 – 15 repeticiones") {
                    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                        Text("Reps", color = TapeTextMuted, style = tabularBody, modifier = Modifier.weight(0.7f))
                        Text("%1RM", color = TapeTextMuted, style = tabularBody, modifier = Modifier.weight(1f))
                        Text("Peso sugerido", color = TapeTextMuted, style = tabularBody, modifier = Modifier.weight(1.2f))
                        Text("Zona", color = TapeTextMuted, style = tabularBody, modifier = Modifier.weight(1.6f))
                    }
                    table.forEach { row ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                            Text("${row.reps}", color = TapeText, style = tabularBody, modifier = Modifier.weight(0.7f))
                            Text(Format.num(row.pctOfOneRm, 0) + "%", color = TapeText, style = tabularBody, modifier = Modifier.weight(1f))
                            Text("${Format.num(row.suggestedWeight, 1)} ${unit.label}", color = TapeYellow, style = tabularBody, modifier = Modifier.weight(1.2f))
                            Text(row.zone, color = TapeTextMuted, style = tabularBody, modifier = Modifier.weight(1.6f))
                        }
                    }
                    if (avg == null) Text("Ingresa peso y repeticiones válidas.", color = TapeTextMuted, style = tabularBody)
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
