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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tapelog.app.TapelogApp
import com.tapelog.app.core.Format
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.core.TapeYellow
import com.tapelog.app.core.tabularBody
import com.tapelog.app.domain.calc.BodyComposition
import com.tapelog.app.domain.calc.NavyBodyFat
import com.tapelog.app.domain.model.Profile
import com.tapelog.app.ui.common.NumField
import com.tapelog.app.ui.common.RowButton
import com.tapelog.app.ui.common.ScreenScaffold
import com.tapelog.app.ui.common.SectionCard
import com.tapelog.app.ui.common.parseDouble

@Composable
fun FfmiCalcScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val container = remember { (context.applicationContext as TapelogApp).container }
    val profile by container.profileStore.profile.collectAsStateWithLifecycle(Profile())
    val records by container.repository.records.collectAsStateWithLifecycle(emptyList())
    val latest = records.maxByOrNull { it.record.timestamp }

    var mode by remember { mutableStateOf("marina") }
    var weight by remember { mutableStateOf("") }
    var height by remember { mutableStateOf(profile.heightCm?.let { Format.num(it, 0) } ?: "") }
    var manualPgc by remember { mutableStateOf("") }
    var waist by remember { mutableStateOf("") }
    var neck by remember { mutableStateOf("") }
    var hips by remember { mutableStateOf("") }

    androidx.compose.runtime.LaunchedEffect(profile.heightCm) {
        if (height.isBlank()) height = profile.heightCm?.let { Format.num(it, 0) } ?: ""
    }

    val marinaPgc = NavyBodyFat.calculate(
        profile.sex, waist.parseDouble(), neck.parseDouble(), hips.parseDouble(), height.parseDouble(),
    )
    val effectivePgc = if (mode == "manual") manualPgc.parseDouble() else marinaPgc
    val validWeight = weight.parseDouble()?.takeIf { it in 20.0..500.0 }
    val validHeight = height.parseDouble()?.takeIf { it in 100.0..250.0 }
    val validPgc = effectivePgc?.takeIf { it in 0.0..100.0 }
    val comp = if (validWeight != null && validPgc != null && validHeight != null)
        BodyComposition.compute(validWeight, validPgc, validHeight) else null

    ScreenScaffold(title = "Calculadora FFMI", onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SectionCard(title = "Entradas") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = mode == "marina", onClick = { mode = "marina" }, label = { Text("Método de la Marina") })
                        FilterChip(selected = mode == "manual", onClick = { mode = "manual" }, label = { Text("PGC manual") })
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NumField("Peso", weight, { weight = it }, unit = "kg", modifier = Modifier.weight(1f))
                        NumField("Estatura", height, { height = it }, unit = "cm", modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                    if (mode == "marina") {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            NumField("Cintura", waist, { waist = it }, unit = "cm", modifier = Modifier.weight(1f))
                            NumField("Cuello", neck, { neck = it }, unit = "cm", modifier = Modifier.weight(1f))
                        }
                        if (profile.sex == com.tapelog.app.domain.model.Sex.FEMALE) {
                            Spacer(Modifier.height(10.dp))
                            NumField("Cadera", hips, { hips = it }, unit = "cm")
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("PGC Marina: ${Format.percent(marinaPgc)}", color = TapeYellow, style = tabularBody)
                    } else {
                        NumField("% grasa corporal", manualPgc, { manualPgc = it }, unit = "%", modifier = Modifier.fillMaxWidth())
                    }
                    Spacer(Modifier.height(10.dp))
                    RowButton(text = "Rellenar desde el último registro", onClick = {
                        latest?.record?.let { r ->
                            weight = r.weightKg?.let { Format.num(it, 1) } ?: ""
                            height = (r.heightCm ?: profile.heightCm)?.let { Format.num(it, 0) } ?: ""
                            waist = r.waistCm?.let { Format.num(it) } ?: ""
                            neck = r.neckCm?.let { Format.num(it) } ?: ""
                            hips = r.hipsCm?.let { Format.num(it) } ?: ""
                            manualPgc = r.effectivePgc?.let { Format.num(it) } ?: ""
                        }
                    })
                }
            }
            item {
                SectionCard(title = "Resultados") {
                    if (comp == null) {
                        Text("Completa peso (20–500 kg), estatura (100–250 cm) y un PGC válido (0–100%).", color = TapeTextMuted, style = tabularBody)
                    } else {
                        ResultRow("Masa grasa", "${Format.num(comp.fatMassKg)} kg")
                        ResultRow("Masa libre de grasa (FFM)", "${Format.num(comp.ffmKg)} kg")
                        ResultRow("FFMI sin normalizar (bruto)", Format.num(comp.ffmiRaw))
                        ResultRow("FFMI normalizado a 1.80 m", Format.num(comp.ffmiNormalized), accent = true)
                        Spacer(Modifier.height(8.dp))
                        Text(BodyComposition.ffmiReference(comp.ffmiNormalized), color = TapeTextMuted, style = tabularBody)
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultRow(label: String, value: String, accent: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, color = TapeTextMuted, style = tabularBody, modifier = Modifier.weight(1f))
        Text(value, color = if (accent) TapeYellow else TapeText, style = tabularBody)
    }
}
