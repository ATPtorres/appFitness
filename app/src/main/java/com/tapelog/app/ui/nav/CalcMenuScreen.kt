package com.tapelog.app.ui.nav

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.core.tabularBody
import com.tapelog.app.ui.common.RowButton
import com.tapelog.app.ui.common.ScreenScaffold
import com.tapelog.app.ui.common.SectionCard

@Composable
fun CalcMenuScreen(onOpen: (String) -> Unit) {
    ScreenScaffold(title = "Herramientas") { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SectionCard(title = "Analítica de progreso") {
                    MenuButton("Análisis avanzado", "Curvas de peso, grasa, FFMI, medidas y fuerza") { onOpen(Routes.analytics()) }
                    MenuButton("Comparar progreso de fotos", "Frente, perfil y espalda con zoom sincronizado") { onOpen(Routes.PHOTO_PROGRESS) }
                    MenuButton("Recomposición corporal", "Grasa perdida vs. masa muscular ganada") { onOpen(Routes.CALC_RECOMP) }
                }
            }
            item {
                SectionCard(title = "Calculadoras de cuerpo") {
                    MenuButton("FFMI (normalizado y bruto)", "Masa grasa, FFM, índice y ranking natural") { onOpen(Routes.CALC_FFMI) }
                    MenuButton("Calorías (TMB / TDEE)", "Mifflin-St Jeor, metas y proteína") { onOpen(Routes.CALC_CALORIES) }
                }
            }
            item {
                SectionCard(title = "Fuerza y gimnasio") {
                    MenuButton("1RM + tabla 1–15 reps", "Epley / Brzycki, kg o lb") { onOpen(Routes.CALC_ONERM) }
                    MenuButton("Discos en barra + descanso", "Qué cargar por lado y cronómetro") { onOpen(Routes.CALC_PLATES) }
                }
            }
            item {
                SectionCard(title = "Comparación y ritmo") {
                    MenuButton("Comparador de fotos", "Dos fechas lado a lado") { onOpen(Routes.CALC_PHOTOS) }
                    MenuButton("Ritmo e índices", "Cambio semanal, WHR y WHtR") { onOpen(Routes.CALC_MISC) }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun MenuButton(title: String, subtitle: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        RowButton(text = title, onClick = onClick, modifier = Modifier.fillMaxWidth())
        Text(subtitle, color = TapeTextMuted, style = tabularBody, modifier = Modifier.padding(start = 4.dp, top = 2.dp))
    }
}
