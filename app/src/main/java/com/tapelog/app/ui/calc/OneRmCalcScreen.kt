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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tapelog.app.core.Format
import com.tapelog.app.core.TapeOutline
import com.tapelog.app.core.TapeSurface
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextSecondary
import com.tapelog.app.core.TapeType
import com.tapelog.app.core.TapeYellow
import com.tapelog.app.domain.calc.OneRm
import com.tapelog.app.domain.model.WeightUnit
import com.tapelog.app.ui.common.NumField
import com.tapelog.app.ui.common.ScreenScaffold
import com.tapelog.app.ui.common.SectionCard
import com.tapelog.app.ui.common.TapeChip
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
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SectionCard(title = "Entrenamiento realizado") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TapeChip(label = "kg", selected = unit == WeightUnit.KG, onClick = { unit = WeightUnit.KG })
                        TapeChip(label = "lb", selected = unit == WeightUnit.LB, onClick = { unit = WeightUnit.LB })
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NumField("Peso levantado", weight, { weight = it }, unit = unit.label, modifier = Modifier.weight(1f))
                        NumField("Repeticiones (1-15)", reps, { reps = it }, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        color = TapeSurface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, TapeOutline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                "1RM Epley: ${Format.num(epley)} ${unit.label}",
                                color = TapeText,
                                style = TapeType.BodyStrong,
                            )
                            Text(
                                "1RM Brzycki: ${brzycki?.let { Format.num(it) + " " + unit.label } ?: "no aplica (r > 12)"}",
                                color = TapeTextSecondary,
                                style = TapeType.Caption,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "1RM promedio usado: ${Format.num(avg)} ${unit.label}",
                                color = TapeYellow,
                                style = TapeType.MetricSmall,
                            )
                        }
                    }
                }
            }
            item {
                SectionCard(title = "Tabla 1 – 15 repeticiones") {
                    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Reps", color = TapeTextSecondary, style = TapeType.Overline, modifier = Modifier.weight(0.7f))
                        Text("%1RM", color = TapeTextSecondary, style = TapeType.Overline, modifier = Modifier.weight(1f))
                        Text("Peso sugerido", color = TapeTextSecondary, style = TapeType.Overline, modifier = Modifier.weight(1.2f))
                        Text("Zona", color = TapeTextSecondary, style = TapeType.Overline, modifier = Modifier.weight(1.6f))
                    }
                    HorizontalDivider(color = TapeOutline, thickness = 1.dp)
                    table.forEachIndexed { index, row ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("${row.reps}", color = TapeText, style = TapeType.Numeric, modifier = Modifier.weight(0.7f))
                            Text(Format.num(row.pctOfOneRm, 0) + "%", color = TapeText, style = TapeType.Numeric, modifier = Modifier.weight(1f))
                            Text(
                                "${Format.num(row.suggestedWeight, 1)} ${unit.label}",
                                color = TapeYellow,
                                style = TapeType.Numeric,
                                modifier = Modifier.weight(1.2f),
                            )
                            Text(row.zone, color = TapeTextSecondary, style = TapeType.Body, modifier = Modifier.weight(1.6f))
                        }
                        if (index < table.lastIndex) {
                            HorizontalDivider(color = TapeOutline.copy(alpha = 0.5f), thickness = 1.dp)
                        }
                    }
                    if (avg == null) {
                        Text("Ingresa peso y repeticiones válidas.", color = TapeTextSecondary, style = TapeType.Body)
                    }
                }
            }
        }
    }
}
