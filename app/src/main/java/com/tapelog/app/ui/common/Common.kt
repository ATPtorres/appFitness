package com.tapelog.app.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.tapelog.app.TapelogApp
import com.tapelog.app.core.Format
import com.tapelog.app.core.TapeGreen
import com.tapelog.app.core.TapeOutline
import com.tapelog.app.core.TapeRed
import com.tapelog.app.core.TapeSurface
import com.tapelog.app.core.TapeSurfaceVariant
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.core.TapeYellow
import com.tapelog.app.core.tabularBody

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = TapeSurface),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, TapeOutline),
    ) {
        Column(Modifier.padding(14.dp)) {
            if (title != null) {
                Text(title, style = tabularBody, color = TapeYellow, modifier = Modifier.padding(bottom = 10.dp))
            }
            content()
        }
    }
}

@Composable
fun NumField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    unit: String? = null,
    enabled: Boolean = true,
    required: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { t ->
            if (t.all { it.isDigit() || it == '.' || it == '-' || it == ',' }) onValueChange(t.replace(',', '.'))
        },
        label = { Text(if (required) "$label *" else label) },
        suffix = { if (unit != null) Text(unit, color = TapeTextMuted) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        enabled = enabled,
        textStyle = tabularBody,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier,
    )
}

@Composable
fun DeltaText(abs: Double?, pct: Double?, unit: String, modifier: Modifier = Modifier) {
    if (abs == null) {
        Text("--", style = tabularBody, color = TapeTextMuted, modifier = modifier)
        return
    }
    val color = when {
        abs > 0.0001 -> TapeGreen
        abs < -0.0001 -> TapeRed
        else -> TapeTextMuted
    }
    Column(modifier, horizontalAlignment = Alignment.End) {
        Text(Format.signed(abs, 1, unit), color = color, style = tabularBody)
        if (pct != null) Text(Format.signed(pct, 1, "%"), color = TapeTextMuted, style = tabularBody)
    }
}

@Composable
fun StatBlock(label: String, value: String, unit: String, modifier: Modifier = Modifier, accent: Boolean = false) {
    Column(modifier) {
        Text(label, color = TapeTextMuted, style = tabularBody)
        Spacer(Modifier.height(2.dp))
        Text(
            "$value $unit",
            color = if (accent) TapeYellow else TapeText,
            style = tabularBody,
        )
    }
}

/** Leyenda breve para formularios: los asteriscos indican campos obligatorios. */
@Composable
fun FormLegend(modifier: Modifier = Modifier, text: String = "Los campos con * son obligatorios.") {
    Text(text, color = TapeTextMuted, style = tabularBody, modifier = modifier)
}

/**
 * Barra inferior fija para la acción principal de un formulario.
 * Mantiene el botón al alcance del pulgar y separa la acción del contenido desplazable.
 */
@Composable
fun StickyActionBar(
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    androidx.compose.material3.Surface(
        color = TapeSurface,
        shadowElevation = 12.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val interactionSource = androidx.compose.runtime.remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier.fillMaxWidth().graphicsLayer {
            val scale = if (pressed) 0.98f else 1f
            scaleX = scale
            scaleY = scale
        },
        colors = ButtonDefaults.buttonColors(containerColor = TapeYellow, contentColor = androidx.compose.ui.graphics.Color(0xFF1A1A1A)),
        shape = RoundedCornerShape(8.dp),
    ) { Text(text) }
}

@Composable
fun RowButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val interactionSource = androidx.compose.runtime.remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier.graphicsLayer {
            val scale = if (pressed) 0.98f else 1f
            scaleX = scale
            scaleY = scale
        },
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = TapeText),
    ) { Text(text) }
}

@Composable
fun EmptyState(text: String, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text, color = TapeTextMuted, style = tabularBody)
    }
}

/** Convierte texto numérico de UI a Double nulo si está vacío/inválido. */
fun String.parseDouble(): Double? = replace(',', '.').toDoubleOrNull()

@Composable
fun PhotoThumb(
    filePath: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onDelete: (() -> Unit)? = null,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val file = (context.applicationContext as TapelogApp).container.photoManager.resolve(filePath)
    androidx.compose.foundation.layout.Box(modifier.clickable { onClick() }) {
        AsyncImage(
            model = file,
            contentDescription = "Foto de progreso",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        if (onDelete != null) {
            IconButton(onClick = onDelete, modifier = Modifier.align(Alignment.TopEnd).size(28.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Eliminar foto", tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }
    }
}

