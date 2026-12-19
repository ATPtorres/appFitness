package com.tapelog.app.ui.calc

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tapelog.app.TapelogApp
import com.tapelog.app.core.Format
import com.tapelog.app.core.TapeOutline
import com.tapelog.app.core.TapeSurface
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextSecondary
import com.tapelog.app.core.TapeType
import com.tapelog.app.core.TapeYellow
import com.tapelog.app.domain.calc.CalorieCalc
import com.tapelog.app.domain.model.ActivityLevel
import com.tapelog.app.domain.model.Profile
import com.tapelog.app.domain.model.Sex
import com.tapelog.app.ui.common.NumField
import com.tapelog.app.ui.common.ScreenScaffold
import com.tapelog.app.ui.common.SectionCard
import com.tapelog.app.ui.common.TapeChip
import com.tapelog.app.ui.common.parseDouble

@OptIn(ExperimentalLayoutApi::class)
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
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SectionCard(title = "Datos (Mifflin-St Jeor)") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TapeChip(label = "Hombre", selected = sex == Sex.MALE, onClick = { sex = Sex.MALE })
                        TapeChip(label = "Mujer", selected = sex == Sex.FEMALE, onClick = { sex = Sex.FEMALE })
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NumField("Edad", age, { age = it }, unit = "años", modifier = Modifier.weight(1f))
                        NumField("Peso", weight, { weight = it }, unit = "kg", modifier = Modifier.weight(1f))
                        NumField("Estatura", height, { height = it }, unit = "cm", modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Nivel de actividad", color = TapeTextSecondary, style = TapeType.Label)
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(TapeSurface)
                                .border(1.dp, TapeOutline, RoundedCornerShape(12.dp))
                                .clickable { activityMenuOpen = true }
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                activity.label,
                                color = TapeText,
                                style = TapeType.BodyStrong,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                Icons.Default.ArrowDropDown,
                                contentDescription = null,
                                tint = TapeTextSecondary,
                            )
                        }
                        DropdownMenu(expanded = activityMenuOpen, onDismissRequest = { activityMenuOpen = false }) {
                            ActivityLevel.entries.forEach { level ->
                                DropdownMenuItem(
                                    text = { Text(level.label, style = TapeType.Body) },
                                    onClick = { activity = level; activityMenuOpen = false },
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Objetivo", color = TapeTextSecondary, style = TapeType.Label)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TapeChip(label = "Mantener", selected = goal == "maintain", onClick = { goal = "maintain" })
                        TapeChip(label = "Definir", selected = goal == "cut", onClick = { goal = "cut" })
                        TapeChip(label = "Ganar músculo", selected = goal == "bulk", onClick = { goal = "bulk" })
                    }
                }
            }
            item {
                SectionCard(title = "Resultados") {
                    if (goals == null) {
                        Text("Completa edad, sexo, peso y estatura.", color = TapeTextSecondary, style = TapeType.Body)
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
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(label, color = TapeTextSecondary, style = TapeType.Body, modifier = Modifier.weight(1f))
        Text(
            value,
            color = if (accent) TapeYellow else TapeText,
            style = if (accent) TapeType.MetricSmall else TapeType.Numeric,
        )
    }
}
