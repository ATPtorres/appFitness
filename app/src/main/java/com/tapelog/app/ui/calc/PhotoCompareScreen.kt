package com.tapelog.app.ui.calc

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tapelog.app.TapelogApp
import com.tapelog.app.core.Format
import com.tapelog.app.core.TapeElevated
import com.tapelog.app.core.TapeOutline
import com.tapelog.app.core.TapeSurface
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextSecondary
import com.tapelog.app.core.TapeType
import com.tapelog.app.data.local.RecordWithPhotos
import com.tapelog.app.ui.common.PhotoThumb
import com.tapelog.app.ui.common.ScreenScaffold
import com.tapelog.app.ui.common.SectionCard

@Composable
fun PhotoCompareScreen(onBack: () -> Unit, onOpenPhoto: (Long) -> Unit) {
    val context = LocalContext.current
    val container = remember { (context.applicationContext as TapelogApp).container }
    val records by container.repository.records.collectAsStateWithLifecycle(emptyList())
    val sorted = records.sortedBy { it.record.timestamp }

    var idA by remember { mutableLongStateOf(sorted.firstOrNull()?.record?.id ?: -1L) }
    var idB by remember { mutableLongStateOf(sorted.lastOrNull()?.record?.id ?: -1L) }
    var idxA by remember { mutableIntStateOf(0) }
    var idxB by remember { mutableIntStateOf(0) }

    LaunchedEffect(records) {
        val ids = records.map { it.record.id }.toSet()
        if (idA !in ids) idA = sorted.firstOrNull()?.record?.id ?: -1L
        if (idB !in ids) idB = sorted.lastOrNull()?.record?.id ?: -1L
        if (idA != -1L && records.firstOrNull { it.record.id == idA }?.photos?.size?.let { idxA >= it } == true) idxA = 0
        if (idB != -1L && records.firstOrNull { it.record.id == idB }?.photos?.size?.let { idxB >= it } == true) idxB = 0
    }

    val a = records.firstOrNull { it.record.id == idA }
    val b = records.firstOrNull { it.record.id == idB }
    val photoA = a?.photos?.getOrNull(idxA)
    val photoB = b?.photos?.getOrNull(idxB)

    ScreenScaffold(title = "Comparador de fotos", onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SectionCard(title = "Selección") {
                    RecordPhotoPicker(
                        label = "Fecha A",
                        records = sorted,
                        selectedId = idA,
                        onPickRecord = { idA = it; idxA = 0 },
                        photoCount = a?.photos?.size ?: 0,
                        selectedPhotoIdx = idxA,
                        onPickPhoto = { idxA = it },
                    )
                    Spacer(Modifier.height(12.dp))
                    RecordPhotoPicker(
                        label = "Fecha B",
                        records = sorted,
                        selectedId = idB,
                        onPickRecord = { idB = it; idxB = 0 },
                        photoCount = b?.photos?.size ?: 0,
                        selectedPhotoIdx = idxB,
                        onPickPhoto = { idxB = it },
                    )
                }
            }
            item {
                SectionCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                a?.let { Format.date(it.record.timestamp) } ?: "—",
                                color = TapeTextSecondary,
                                style = TapeType.Label,
                            )
                            Spacer(Modifier.height(8.dp))
                            if (photoA != null) {
                                PhotoThumb(
                                    filePath = photoA.relativePath,
                                    onClick = { onOpenPhoto(photoA.id) },
                                    modifier = Modifier.fillMaxWidth().height(180.dp),
                                )
                            } else {
                                EmptyPhotoBox()
                            }
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                b?.let { Format.date(it.record.timestamp) } ?: "—",
                                color = TapeTextSecondary,
                                style = TapeType.Label,
                            )
                            Spacer(Modifier.height(8.dp))
                            if (photoB != null) {
                                PhotoThumb(
                                    filePath = photoB.relativePath,
                                    onClick = { onOpenPhoto(photoB.id) },
                                    modifier = Modifier.fillMaxWidth().height(180.dp),
                                )
                            } else {
                                EmptyPhotoBox()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyPhotoBox() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(TapeElevated)
            .border(1.dp, TapeOutline, RoundedCornerShape(12.dp))
            .padding(12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "Sin foto disponible",
            color = TapeTextSecondary,
            style = TapeType.Caption,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SelectFieldRow(text: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(TapeSurface)
            .border(1.dp, TapeOutline, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, color = TapeText, style = TapeType.BodyStrong, modifier = Modifier.weight(1f))
        Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = TapeTextSecondary)
    }
}

@Composable
private fun RecordPhotoPicker(
    label: String,
    records: List<RecordWithPhotos>,
    selectedId: Long,
    onPickRecord: (Long) -> Unit,
    photoCount: Int,
    selectedPhotoIdx: Int,
    onPickPhoto: (Int) -> Unit,
) {
    var recordMenu by remember { mutableStateOf(false) }
    var photoMenu by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, color = TapeTextSecondary, style = TapeType.Label)
        Box(Modifier.fillMaxWidth()) {
            SelectFieldRow(
                text = records.firstOrNull { it.record.id == selectedId }
                    ?.let { Format.dateTime(it.record.timestamp) } ?: "Sin registros",
                onClick = { recordMenu = true },
            )
            DropdownMenu(expanded = recordMenu, onDismissRequest = { recordMenu = false }) {
                records.sortedByDescending { it.record.timestamp }.forEach { rwp ->
                    DropdownMenuItem(
                        text = { Text(Format.dateTime(rwp.record.timestamp), style = TapeType.Body) },
                        onClick = {
                            onPickRecord(rwp.record.id); recordMenu = false
                        },
                    )
                }
            }
        }
        if (photoCount > 0) {
            Box(Modifier.fillMaxWidth()) {
                SelectFieldRow(
                    text = "Foto ${selectedPhotoIdx + 1} de $photoCount",
                    onClick = { photoMenu = true },
                )
                DropdownMenu(expanded = photoMenu, onDismissRequest = { photoMenu = false }) {
                    (0 until photoCount).forEach { i ->
                        DropdownMenuItem(
                            text = { Text("Foto ${i + 1}", style = TapeType.Body) },
                            onClick = { onPickPhoto(i); photoMenu = false },
                        )
                    }
                }
            }
        }
    }
}
