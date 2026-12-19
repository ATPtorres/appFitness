package com.tapelog.app.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tapelog.app.core.Format
import com.tapelog.app.core.TapeBg
import com.tapelog.app.core.TapeOutline
import com.tapelog.app.core.TapeTextSecondary
import com.tapelog.app.core.TapeType
import com.tapelog.app.core.TapeYellow
import com.tapelog.app.domain.SeriesPoint

/**
 * Gráfico de línea con curvas suaves y relleno degradado.
 * Se dibuja con Canvas para no añadir dependencias y respetar el tema oscuro.
 */
@Composable
fun LineChart(
    points: List<SeriesPoint>,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 180.dp,
    unit: String = "",
    showDots: Boolean = true,
) {
    if (points.isEmpty()) {
        Text(
            "No hay datos en este período.",
            color = TapeTextSecondary,
            style = TapeType.Body,
            modifier = modifier.padding(vertical = 12.dp),
        )
        return
    }
    val sorted = points.sortedBy { it.timestamp }
    val values = sorted.map { it.value }
    val minValue = values.minOrNull() ?: 0.0
    val maxValue = values.maxOrNull() ?: 0.0
    val span = (maxValue - minValue).takeIf { it > 0.000001 } ?: 1.0
    val paddedMin = minValue - span * 0.12
    val paddedMax = maxValue + span * 0.12
    val unitLabel: (Double) -> String = { value ->
        if (unit.isBlank()) Format.num(value) else "${Format.num(value)} $unit"
    }

    Column(modifier) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Máx ${unitLabel(maxValue)}", color = TapeTextSecondary, style = TapeType.NumericSmall)
            Text("Mín ${unitLabel(minValue)}", color = TapeTextSecondary, style = TapeType.NumericSmall)
        }
        Spacer(Modifier.height(8.dp))
        Canvas(Modifier.fillMaxWidth().height(height)) {
            val padLeft = 6f
            val padRight = 6f
            val padTop = 10f
            val padBottom = 10f
            val chartWidth = (size.width - padLeft - padRight).coerceAtLeast(1f)
            val chartHeight = (size.height - padTop - padBottom).coerceAtLeast(1f)

            repeat(4) { index ->
                val y = padTop + chartHeight * index / 3f
                drawLine(
                    color = TapeOutline.copy(alpha = 0.7f),
                    start = Offset(padLeft, y),
                    end = Offset(size.width - padRight, y),
                    strokeWidth = 1f,
                )
            }

            val minTs = sorted.first().timestamp
            val maxTs = sorted.last().timestamp
            fun xOf(timestamp: Long): Float =
                if (maxTs == minTs) size.width / 2f
                else padLeft + ((timestamp - minTs).toFloat() / (maxTs - minTs).toFloat()) * chartWidth

            fun yOf(value: Double): Float {
                val normalized = ((value - paddedMin) / (paddedMax - paddedMin)).toFloat()
                return padTop + chartHeight - normalized.coerceIn(0f, 1f) * chartHeight
            }

            val offsets = sorted.map { Offset(xOf(it.timestamp), yOf(it.value)) }
            if (offsets.size == 1) {
                drawCircle(color = TapeYellow.copy(alpha = 0.22f), radius = 11.dp.toPx(), center = offsets.first())
                drawCircle(color = TapeYellow, radius = 5.5.dp.toPx(), center = offsets.first())
            } else {
                val linePath = smoothPath(offsets)
                val fillPath = smoothPath(offsets).apply {
                    lineTo(offsets.last().x, size.height - padBottom)
                    lineTo(offsets.first().x, size.height - padBottom)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(color.copy(alpha = 0.24f), color.copy(alpha = 0.0f)),
                        startY = padTop,
                        endY = size.height - padBottom,
                    ),
                )
                drawPath(
                    path = linePath,
                    color = color,
                    style = Stroke(
                        width = 2.5.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
                if (showDots && offsets.size <= 40) {
                    offsets.forEachIndexed { index, offset ->
                        val last = index == offsets.lastIndex
                        if (last) {
                            drawCircle(color = TapeBg, radius = 6.5.dp.toPx(), center = offset)
                            drawCircle(color = TapeYellow, radius = 4.5.dp.toPx(), center = offset)
                        } else {
                            drawCircle(color = TapeBg, radius = 4.dp.toPx(), center = offset)
                            drawCircle(color = color, radius = 2.6.dp.toPx(), center = offset)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(Format.date(sorted.first().timestamp), color = TapeTextSecondary, style = TapeType.Caption)
            Text(Format.date(sorted.last().timestamp), color = TapeTextSecondary, style = TapeType.Caption)
        }
    }
}

/** Catmull-Rom convertido a curvas cúbicas para una línea suave sin sobresaltos. */
private fun smoothPath(points: List<Offset>): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points.first().x, points.first().y)
    for (index in 0 until points.size - 1) {
        val p0 = points[(index - 1).coerceAtLeast(0)]
        val p1 = points[index]
        val p2 = points[index + 1]
        val p3 = points[(index + 2).coerceAtMost(points.lastIndex)]
        val c1 = Offset(p1.x + (p2.x - p0.x) / 6f, p1.y + (p2.y - p0.y) / 6f)
        val c2 = Offset(p2.x - (p3.x - p1.x) / 6f, p2.y - (p3.y - p1.y) / 6f)
        path.cubicTo(c1.x, c1.y, c2.x, c2.y, p2.x, p2.y)
    }
    return path
}
