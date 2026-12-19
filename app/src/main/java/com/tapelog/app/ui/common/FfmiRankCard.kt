package com.tapelog.app.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import com.tapelog.app.core.Format
import com.tapelog.app.core.TapeBg
import com.tapelog.app.core.TapeElevated
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextSecondary
import com.tapelog.app.core.TapeType
import com.tapelog.app.core.TapeYellow
import com.tapelog.app.domain.calc.FfmiRank

/** Tarjeta con la categoría FFMI, barra de posición y explicación educativa. */
@Composable
fun FfmiRankCard(ffmiNormalized: Double?, modifier: Modifier = Modifier) {
    SectionCard(modifier = modifier, title = "Nivel FFMI natural") {
        FfmiRankContent(ffmiNormalized)
    }
}

@Composable
fun FfmiRankContent(ffmiNormalized: Double?) {
    val level = FfmiRank.levelOf(ffmiNormalized)
    if (level == null) {
        Text(
            "Completa peso, % de grasa y estatura para calcular tu nivel FFMI.",
            color = TapeTextSecondary,
            style = TapeType.Body,
        )
        return
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f)) {
            Text("FFMI normalizado", color = TapeTextSecondary, style = TapeType.Overline)
            Spacer(Modifier.height(4.dp))
            Text(Format.num(ffmiNormalized), color = TapeText, style = TapeType.Metric)
        }
        StatusChip(text = level.label, color = TapeYellow)
    }
    Spacer(Modifier.height(12.dp))
    Canvas(Modifier.fillMaxWidth().height(12.dp)) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(color = TapeElevated, size = size, cornerRadius = radius)
        val fraction = FfmiRank.fraction(ffmiNormalized)
        if (fraction > 0f) {
            drawRoundRect(
                color = TapeYellow,
                size = Size(size.width * fraction, size.height),
                cornerRadius = radius,
            )
        }
        FfmiRank.levels.drop(1).forEach { threshold ->
            val x = size.width * ((threshold.min - FfmiRank.SCALE_MIN) / (FfmiRank.SCALE_MAX - FfmiRank.SCALE_MIN)).toFloat()
            drawLine(
                color = TapeBg,
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = 2f,
            )
        }
    }
    Spacer(Modifier.height(6.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Novato", color = TapeTextSecondary, style = TapeType.Caption)
        Text("Elite", color = TapeTextSecondary, style = TapeType.Caption)
        Text("Raro", color = TapeTextSecondary, style = TapeType.Caption)
    }
    Spacer(Modifier.height(10.dp))
    Text(level.description, color = TapeTextSecondary, style = TapeType.Body)
    val next = FfmiRank.nextLevel(ffmiNormalized)
    if (next != null && next.min.isFinite()) {
        Spacer(Modifier.height(6.dp))
        Text(
            "Siguiente nivel: ${next.label} desde FFMI ${Format.num(next.min)}.",
            color = TapeTextSecondary,
            style = TapeType.Caption,
        )
    }
}
