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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.tapelog.app.core.Format
import com.tapelog.app.core.TapeBg
import com.tapelog.app.core.TapeGreen
import com.tapelog.app.core.TapeSurfaceVariant
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.core.TapeYellow
import com.tapelog.app.core.tabularBody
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
            color = TapeTextMuted,
            style = tabularBody,
        )
        return
    }
    Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f)) {
            Text("FFMI normalizado", color = TapeTextMuted, style = tabularBody)
            Text(Format.num(ffmiNormalized), color = TapeText, style = tabularBody)
        }
        Text(level.label, color = TapeYellow, style = tabularBody)
    }
    Spacer(Modifier.height(8.dp))
    Canvas(Modifier.fillMaxWidth().height(14.dp)) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(color = TapeSurfaceVariant, size = size, cornerRadius = radius)
        val fraction = FfmiRank.fraction(ffmiNormalized)
        if (fraction > 0f) {
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(TapeYellow, TapeGreen)),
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
        Text("Novato", color = TapeTextMuted, style = tabularBody)
        Text("Elite", color = TapeTextMuted, style = tabularBody)
        Text("Raro", color = TapeTextMuted, style = tabularBody)
    }
    Spacer(Modifier.height(8.dp))
    Text(level.description, color = TapeTextMuted, style = tabularBody)
    val next = FfmiRank.nextLevel(ffmiNormalized)
    if (next != null && next.min.isFinite()) {
        Spacer(Modifier.height(4.dp))
        Text("Siguiente nivel: ${next.label} desde FFMI ${Format.num(next.min)}.", color = TapeTextMuted, style = tabularBody)
    }
}
