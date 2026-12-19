package com.tapelog.app.ui.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.tapelog.app.TapelogApp
import com.tapelog.app.core.Format
import com.tapelog.app.core.TapeBg
import com.tapelog.app.core.TapeCard
import com.tapelog.app.core.TapeDisabled
import com.tapelog.app.core.TapeElevated
import com.tapelog.app.core.TapeGreen
import com.tapelog.app.core.TapeOnYellow
import com.tapelog.app.core.TapeOrange
import com.tapelog.app.core.TapeOutline
import com.tapelog.app.core.TapeRed
import com.tapelog.app.core.TapeRedSoft
import com.tapelog.app.core.TapeSurface
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.core.TapeTextSecondary
import com.tapelog.app.core.TapeType
import com.tapelog.app.core.TapeYellow
import com.tapelog.app.core.TapeYellowSoft
import com.tapelog.app.core.tabularBody

// ---------------------------------------------------------------------------
// Superficies
// ---------------------------------------------------------------------------

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = TapeCard),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, TapeOutline),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            if (title != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 12.dp),
                ) {
                    Box(
                        Modifier
                            .width(3.dp)
                            .height(15.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(TapeYellow),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(title, style = TapeType.CardTitle, color = TapeText)
                }
            }
            content()
        }
    }
}

@Composable
fun TapeIconBadge(
    icon: ImageVector,
    tint: Color = TapeYellow,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
) {
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.5f))
    }
}

@Composable
fun StatusChip(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .clip(RoundedCornerShape(100.dp))
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(100.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp),
    ) {
        Text(
            text,
            color = color,
            style = TapeType.CaptionStrong,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun TapeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
) {
    val container by animateColorAsState(
        targetValue = when {
            !enabled -> TapeSurface
            selected -> TapeYellow
            else -> TapeCard
        },
        animationSpec = tween(160),
        label = "chipContainer",
    )
    val content by animateColorAsState(
        targetValue = when {
            !enabled -> TapeDisabled
            selected -> TapeOnYellow
            else -> TapeTextSecondary
        },
        animationSpec = tween(160),
        label = "chipContent",
    )
    val borderColor = when {
        !enabled -> TapeOutline
        selected -> TapeYellow
        else -> TapeOutline
    }
    Row(
        modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(100.dp))
            .background(container)
            .border(1.dp, borderColor, RoundedCornerShape(100.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, tint = content, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(5.dp))
        }
        Text(label, style = TapeType.Chip, color = content, maxLines = 1)
    }
}

@Composable
fun TapeProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = TapeYellow,
    trackColor: Color = TapeElevated,
    height: Dp = 8.dp,
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(420),
        label = "progress",
    )
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(100.dp))
            .background(trackColor),
    ) {
        Box(
            Modifier
                .fillMaxWidth(animated)
                .height(height)
                .clip(RoundedCornerShape(100.dp))
                .background(color),
        )
    }
}

// ---------------------------------------------------------------------------
// Campos de texto
// ---------------------------------------------------------------------------

@Composable
fun TapeTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    unit: String? = null,
    placeholder: String? = null,
    enabled: Boolean = true,
    isError: Boolean = false,
    supportingText: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardType: KeyboardType = KeyboardType.Text,
    leadingIcon: ImageVector? = null,
    textStyle: androidx.compose.ui.text.TextStyle = TapeType.Input,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, style = TapeType.Label) },
        placeholder = placeholder?.let { { Text(it, color = TapeDisabled, style = TapeType.Body) } },
        suffix = unit?.let { { Text(it, color = TapeTextSecondary, style = TapeType.Numeric) } },
        leadingIcon = leadingIcon?.let {
            { Icon(it, contentDescription = null, tint = TapeTextSecondary, modifier = Modifier.size(20.dp)) }
        },
        supportingText = supportingText?.let { { Text(it, style = TapeType.Caption, color = if (isError) TapeRed else TapeTextSecondary) } },
        isError = isError,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        singleLine = singleLine,
        minLines = minLines,
        enabled = enabled,
        textStyle = textStyle,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier,
    )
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
    isError: Boolean = false,
    supportingText: String? = null,
) {
    TapeTextField(
        label = if (required) "$label *" else label,
        value = value,
        onValueChange = { t ->
            if (t.all { it.isDigit() || it == '.' || it == '-' || it == ',' }) onValueChange(t.replace(',', '.'))
        },
        modifier = modifier,
        unit = unit,
        enabled = enabled,
        isError = isError,
        supportingText = supportingText,
        keyboardType = KeyboardType.Decimal,
    )
}

// ---------------------------------------------------------------------------
// Botones
// ---------------------------------------------------------------------------

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .heightIn(min = 50.dp)
            .graphicsLayer {
                val scale = if (pressed && enabled) 0.985f else 1f
                scaleX = scale
                scaleY = scale
            },
        colors = ButtonDefaults.buttonColors(
            containerColor = TapeYellow,
            contentColor = TapeOnYellow,
            disabledContainerColor = TapeElevated,
            disabledContentColor = TapeDisabled,
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp,
            disabledElevation = 0.dp,
        ),
        shape = RoundedCornerShape(14.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 14.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = TapeType.Button)
    }
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    contentColor: Color = TapeText,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .heightIn(min = 46.dp)
            .graphicsLayer {
                val scale = if (pressed && enabled) 0.985f else 1f
                scaleX = scale
                scaleY = scale
            },
        colors = ButtonDefaults.buttonColors(
            containerColor = TapeElevated,
            contentColor = contentColor,
            disabledContainerColor = TapeSurface,
            disabledContentColor = TapeDisabled,
        ),
        border = BorderStroke(1.dp, if (enabled) TapeOutline else TapeOutline.copy(alpha = 0.5f)),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
        shape = RoundedCornerShape(14.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(7.dp))
        }
        Text(text, style = TapeType.Button)
    }
}

@Composable
fun RowButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    SecondaryButton(text = text, onClick = onClick, modifier = modifier, enabled = enabled)
}

// ---------------------------------------------------------------------------
// Indicadores y estados
// ---------------------------------------------------------------------------

@Composable
fun DeltaText(abs: Double?, pct: Double?, unit: String, modifier: Modifier = Modifier) {
    if (abs == null) {
        Text("--", style = TapeType.Numeric, color = TapeTextMuted, modifier = modifier)
        return
    }
    val color = when {
        abs > 0.0001 -> TapeGreen
        abs < -0.0001 -> TapeRed
        else -> TapeTextMuted
    }
    Column(modifier, horizontalAlignment = Alignment.End) {
        Text(Format.signed(abs, 1, unit), color = color, style = TapeType.Numeric)
        if (pct != null) Text(Format.signed(pct, 1, "%"), color = TapeTextMuted, style = TapeType.NumericSmall)
    }
}

@Composable
fun StatBlock(label: String, value: String, unit: String, modifier: Modifier = Modifier, accent: Boolean = false) {
    Column(modifier) {
        Text(label.uppercase(), color = TapeTextSecondary, style = TapeType.Overline)
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                value,
                color = if (accent) TapeYellow else TapeText,
                style = TapeType.Metric,
            )
            if (unit.isNotBlank()) {
                Spacer(Modifier.width(3.dp))
                Text(unit, color = TapeTextSecondary, style = TapeType.Caption, modifier = Modifier.padding(bottom = 3.dp))
            }
        }
    }
}

/** Leyenda breve para formularios: los asteriscos indican campos obligatorios. */
@Composable
fun FormLegend(modifier: Modifier = Modifier, text: String = "Los campos con * son obligatorios.") {
    Text(text, color = TapeTextMuted, style = TapeType.Caption, modifier = modifier)
}

@Composable
fun EmptyState(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    Column(
        modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (icon != null) {
            Box(
                Modifier.size(56.dp).clip(CircleShape).background(TapeElevated),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = TapeTextSecondary, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.height(14.dp))
        }
        Text(
            text,
            color = TapeTextSecondary,
            style = TapeType.Body,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

// ---------------------------------------------------------------------------
// Barras de acción y fotos
// ---------------------------------------------------------------------------

/**
 * Barra inferior fija para la acción principal de un formulario.
 * Mantiene el botón al alcance del pulgar y separa la acción del contenido desplazable.
 */
@Composable
fun StickyActionBar(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Surface(
        color = TapeCard,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, TapeOutline),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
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
    val context = LocalContext.current
    val file = (context.applicationContext as TapelogApp).container.photoManager.resolve(filePath)
    Box(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(TapeElevated)
            .clickable { onClick() },
    ) {
        AsyncImage(
            model = file,
            contentDescription = "Foto de progreso",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        if (onDelete != null) {
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(TapeBg.copy(alpha = 0.72f)),
            ) {
                Icon(Icons.Default.Close, contentDescription = "Eliminar foto", tint = TapeText, modifier = Modifier.size(16.dp))
            }
        }
    }
}
