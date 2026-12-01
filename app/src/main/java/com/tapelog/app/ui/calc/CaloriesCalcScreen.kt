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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.tapelog.app.domain.calc.CalorieCalc
import com.tapelog.app.domain.model.ActivityLevel
import com.tapelog.app.domain.model.Profile
import com.tapelog.app.domain.model.Sex
import com.tapelog.app.ui.common.NumField
import com.tapelog.app.ui.common.ScreenScaffold
import com.tapelog.app.ui.common.SectionCard
import com.tapelog.app.ui.common.parseDouble

@Composable
fun CaloriesCalcScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val container = remember { (context.applicationContext as TapelogApp).container }
    val profile by container.profileStore.profile.collectAsStateWithLifecycle(Profile())

    var age by remember { mutableStateOf(profile.age?.toString() ?: "") }
    var sex by remember { mutableStateOf(profile.sex ?: Sex.MALE) }
    var weight by remember { mutableStateOf("") }
    var height by remember { mutableStateOf(profile.heightCm?.let { Format.num(it, 0) } ?: "") }
    var activity by remember { mutableStateOf(profile.activityLevel) }
    var goal by remember { mutableStateOf("maintain") }
    var activityMenuOpen by remember { mutableStateOf(false) }

    androidx.compose.runtime.LaunchedEffect(profile.age, profile.sex, profile.heightCm, profile.activityLevel) {
        if (age.isBlank()) age = profile.age?.toString() ?: ""
        if (height.isBlank()) height = profile.heightCm?.let { Format.num(it, 0) } ?: ""
        profile.sex?.let { sex = it }
        activity = profile.activityLevel
    }

    val bmr = CalorieCalc.bmrMifflin(sex, weight.parseDouble() ?: 0.0, height.parseDouble() ?: 0.0, age.toIntOrNull())
    val goals = if (bmr != null && weight.parseDouble() != null)
        CalorieCalc.goals(CalorieCalc.tdee(bmr, activity), weight.parseDouble()!!, goal) else null

    ScreenScaffold(title = "Calculadora de calorías", onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SectionCard(title = "Datos (Mifflin-St Jeor)") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = sex == Sex.MALE, onClick = { sex = Sex.MALE }, label = { Text("Hombre") })
                        FilterChip(selected = sex == Sex.FEMALE, onClick = { sex = Sex.FEMALE }, label = { Text("Mujer") })
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NumField("Edad", age, { age = it }, unit = "años", modifier = Modifier.weight(1f))
                        NumField("Peso", weight, { weight = it }, unit = "kg", modifier = Modifier.weight(1f))
                        NumField("Estatura", height, { height = it }, unit = "cm", modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Nivel de actividad", color = TapeTextMuted, style = tabularBody)
                    TextButton(onClick = { activityMenuOpen = true }) { Text(activity.label, color = TapeText) }
                    DropdownMenu(expanded = activityMenuOpen, onDismissRequest = { activityMenuOpen = false }) {
                        ActivityLevel.entries.forEach { level ->
                            DropdownMenuItem(text = { Text(level.label) }, onClick = { activity = level; activityMenuOpen = false })
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Objetivo", color = TapeTextMuted, style = tabularBody)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = goal == "maintain", onClick = { goal = "maintain" }, label = { Text("Mantener") })
                        FilterChip(selected = goal == "cut", onClick = { goal = "cut" }, label = { Text("Definir") })
                        FilterChip(selected = goal == "bulk", onClick = { goal = "bulk" }, label = { Text("Ganar músculo") })
                    }
                }
            }
            item {
                SectionCard(title = "Resultados") {
                    if (goals == null) {
                        Text("Completa edad, sexo, peso y estatura.", color = TapeTextMuted, style = tabularBody)
                    } else {
                        ResultRow("TMB (BMR)", "${Format.num(bmr, 0)} kcal")
                        ResultRow("Mantenimiento (TDEE)", "${Format.num(goals.maintenance, 0)} kcal", accent = true)
                        Spacer(Modifier.height(6.dp))
                        ResultRow("Déficit moderado -15%", "${Format.num(goals.deficit15, 0)} kcal")
                        ResultRow("Déficit -20%", "${Format.num(goals.deficit20, 0)} kcal")
                        ResultRow("Superávit +10%", "${Format.num(goals.surplus10, 0)} kcal")
                        ResultRow("Superávit +15%", "${Format.num(goals.surplus15, 0)} kcal")
                        Spacer(Modifier.height(8.dp))
                        ResultRow(
                            "Proteína diaria aprox.",
                            "${Format.num(goals.proteinGramsPerKgMin, 0)} – ${Format.num(goals.proteinGramsPerKgMax, 0)} g",
                            accent = true,
                        )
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
