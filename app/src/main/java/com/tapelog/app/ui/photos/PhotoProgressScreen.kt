package com.tapelog.app.ui.photos

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.tapelog.app.TapelogApp
import com.tapelog.app.core.Format
import com.tapelog.app.core.TapeBg
import com.tapelog.app.core.TapeSurfaceVariant
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.core.TapeYellow
import com.tapelog.app.core.tabularBody
import com.tapelog.app.data.local.RecordPhotoEntity
import com.tapelog.app.data.local.RecordWithPhotos
import com.tapelog.app.domain.model.PhotoType
import com.tapelog.app.ui.common.RowButton
import com.tapelog.app.ui.common.ScreenScaffold
import com.tapelog.app.ui.common.SectionCard
import kotlin.math.abs

private const val DAY_MS = 86_400_000L
private const val MONTH_MS = 30.44 * DAY_MS

private data class ComparedPhoto(val record: RecordWithPhotos, val photo: RecordPhotoEntity)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhotoProgressScreen(onBack: () -> Unit, onOpenPhoto: (Long) -> Unit) {
    val context = LocalContext.current
    val container = remember { (context.applicationContext as TapelogApp).container }
    val records by container.repository.records.collectAsStateWithLifecycle(emptyList())

    var typeFilter by remember { mutableStateOf<PhotoType?>(null) }
    var months by remember { mutableIntStateOf(3) }

    val current: ComparedPhoto? = remember(records, typeFilter) {
        records.asSequence()
            .sortedByDescending { it.record.timestamp }
            .mapNotNull { rwp ->
                val photo = rwp.photos.firstOrNull { typeFilter == null || it.type == typeFilter }
                photo?.let { ComparedPhoto(rwp, it) }
            }
            .firstOrNull()
    }
    val past: ComparedPhoto? = remember(records, current, typeFilter, months) {
        val now = current ?: return@remember null
        val nowTs = now.record.record.timestamp
        // Ventana del período seleccionado: desde hace N meses hasta la foto actual.
        val windowStart = nowTs - (months * MONTH_MS).toLong()
        records.asSequence()
            .filter { it.record.id != now.record.record.id && it.record.timestamp in windowStart until nowTs }
            .mapNotNull { rwp ->
                val photo = if (typeFilter != null) {
                    rwp.photos.firstOrNull { it.type == typeFilter }
                } else {
                    rwp.photos.firstOrNull { it.type == now.photo.type } ?: rwp.photos.firstOrNull()
                } ?: return@mapNotNull null
                ComparedPhoto(rwp, photo) to abs(rwp.record.timestamp - windowStart)
            }
            .minByOrNull { it.second }
            ?.first
    }

    ScreenScaffold(title = "Comparar progreso", onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SectionCard(title = "Tipo de foto") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FilterChip(
                            selected = typeFilter == null,
                            onClick = { typeFilter = null },
                            label = { Text("Todas") },
                        )
                        PhotoType.selectable.forEach { type ->
                            FilterChip(
                                selected = typeFilter == type,
                                onClick = { typeFilter = type },
                                label = { Text(type.label) },
                            )
                        }
                    }
                }
            }
            item {
                SectionCard(title = "Período") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(1 to "1 mes", 3 to "3 meses", 6 to "6 meses", 12 to "1 año").forEach { (value, label) ->
                            FilterChip(
                                selected = months == value,
                                onClick = { months = value },
                                label = { Text(label) },
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    RowButton(
                        text = "Comparar hoy vs hace 3 meses",
                        onClick = { months = 3 },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Se elige automáticamente tu foto más reciente y la más cercana a la fecha seleccionada.",
                        color = TapeTextMuted,
                        style = tabularBody,
                    )
                }
            }
            item {
                val now = current
                val before = past
                if (now == null) {
                    SectionCard(title = "Sin fotos") {
                        Text(
                            "Añade fotos a tus registros (Frente, Perfil o Espalda) para comparar tu progreso.",
                            color = TapeTextMuted,
                            style = tabularBody,
                        )
                    }
                } else if (before == null) {
                    SectionCard(title = "Sin fotos en el período") {
                        Text(
                            "No hay otra foto ${typeFilter?.label?.lowercase() ?: ""} en los últimos " +
                                "$months ${if (months == 1) "mes" else "meses"}. " +
                                "Prueba un período más amplio o registra nuevas fotos.",
                            color = TapeTextMuted,
                            style = tabularBody,
                        )
                    }
                } else {
                    SynchronizedPhotoComparison(
                        currentPath = now.photo.relativePath,
                        pastPath = before.photo.relativePath,
                        currentDate = now.record.record.timestamp,
                        pastDate = before.record.record.timestamp,
                        currentType = now.photo.type,
                        pastType = before.photo.type,
                        onOpenCurrent = { onOpenPhoto(now.photo.id) },
                        onOpenPast = { onOpenPhoto(before.photo.id) },
                    )
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun SynchronizedPhotoComparison(
    currentPath: String,
    pastPath: String,
    currentDate: Long,
    pastDate: Long,
    currentType: PhotoType,
    pastType: PhotoType,
    onOpenCurrent: () -> Unit,
    onOpenPast: () -> Unit,
) {
    val context = LocalContext.current
    val photoManager = remember { (context.applicationContext as TapelogApp).container.photoManager }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    SectionCard(title = "Comparación automática") {
        val elapsedMonths = ((currentDate - pastDate) / MONTH_MS).toInt().coerceAtLeast(1)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("AHORA · ${Format.date(currentDate)}", color = TapeYellow, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Text(
                "HACE $elapsedMonths ${if (elapsedMonths == 1) "MES" else "MESES"} · ${Format.date(pastDate)}",
                color = TapeYellow,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(360.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(TapeSurfaceVariant)
                .onSizeChanged { containerSize = it }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 5f)
                        val maxX = (containerSize.width * (scale - 1f)) / 2f
                        val maxY = (containerSize.height * (scale - 1f)) / 2f
                        offset = Offset(
                            (offset.x + pan.x).coerceIn(-maxX, maxX),
                            (offset.y + pan.y).coerceIn(-maxY, maxY),
                        )
                    }
                },
        ) {
            Row(Modifier.fillMaxSize()) {
                PhotoPane(
                    path = photoManager.resolve(currentPath),
                    scale = scale,
                    offset = offset,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                Box(Modifier.width(2.dp).fillMaxHeight().background(TapeBg))
                PhotoPane(
                    path = photoManager.resolve(pastPath),
                    scale = scale,
                    offset = offset,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(currentType.label, color = TapeTextMuted, style = tabularBody)
            Text(pastType.label, color = TapeTextMuted, style = tabularBody)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "Pellizca para zoom y arrastra para mover. Ambas fotos se mueven sincronizadas.",
            color = TapeTextMuted,
            style = tabularBody,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            RowButton(
                text = "Restablecer",
                onClick = {
                    scale = 1f
                    offset = Offset.Zero
                },
                modifier = Modifier.weight(1f),
            )
            RowButton(text = "Abrir actual", onClick = onOpenCurrent, modifier = Modifier.weight(1f))
            RowButton(text = "Abrir anterior", onClick = onOpenPast, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun PhotoPane(path: java.io.File, scale: Float, offset: Offset, modifier: Modifier = Modifier) {
    Box(modifier.clipToBounds(), contentAlignment = Alignment.Center) {
        AsyncImage(
            model = path,
            contentDescription = "Foto de progreso",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offset.x,
                    translationY = offset.y,
                ),
        )
    }
}
