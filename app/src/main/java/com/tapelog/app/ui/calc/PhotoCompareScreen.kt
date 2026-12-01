package com.tapelog.app.ui.calc

import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.tapelog.app.TapelogApp
import com.tapelog.app.core.Format
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.core.tabularBody
import com.tapelog.app.data.local.RecordWithPhotos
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
            modifier = Modifier.fillMaxSize().padding(padding).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SectionCard(title = "Selección") {
                    RecordPhotoPicker("Fecha A", sorted, idA, { idA = it; idxA = 0 },
                        a?.photos?.size ?: 0, idxA, { idxA = it })
                    Spacer(Modifier.height(8.dp))
                    RecordPhotoPicker("Fecha B", sorted, idB, { idB = it; idxB = 0 },
                        b?.photos?.size ?: 0, idxB, { idxB = it })
                }
            }
            item {
                SectionCard {
                    Row {
                        Column(Modifier.weight(1f)) {
                            Text(a?.let { Format.date(it.record.timestamp) } ?: "—", color = TapeTextMuted, style = tabularBody)
                            if (photoA != null) {
                                AsyncImage(
                                    model = container.photoManager.resolve(photoA.relativePath),
                                    contentDescription = "Foto A",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxWidth().height(220.dp).clickable { onOpenPhoto(photoA.id) },
                                )
                            } else Text("Sin foto disponible", color = TapeTextMuted, style = tabularBody)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(b?.let { Format.date(it.record.timestamp) } ?: "—", color = TapeTextMuted, style = tabularBody)
                            if (photoB != null) {
                                AsyncImage(
                                    model = container.photoManager.resolve(photoB.relativePath),
                                    contentDescription = "Foto B",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxWidth().height(220.dp).clickable { onOpenPhoto(photoB.id) },
                                )
                            } else Text("Sin foto disponible", color = TapeTextMuted, style = tabularBody)
                        }
                    }
                }
            }
        }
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
    Column {
        Text(label, color = TapeTextMuted, style = tabularBody)
        TextButton(onClick = { recordMenu = true }) { Text(records.firstOrNull { it.record.id == selectedId }
            ?.let { Format.dateTime(it.record.timestamp) } ?: "Sin registros") }
        DropdownMenu(expanded = recordMenu, onDismissRequest = { recordMenu = false }) {
            records.sortedByDescending { it.record.timestamp }.forEach { rwp ->
                DropdownMenuItem(text = { Text(Format.dateTime(rwp.record.timestamp)) }, onClick = {
                    onPickRecord(rwp.record.id); recordMenu = false
                })
            }
        }
        if (photoCount > 0) {
            TextButton(onClick = { photoMenu = true }) { Text("Foto ${selectedPhotoIdx + 1} de $photoCount") }
            DropdownMenu(expanded = photoMenu, onDismissRequest = { photoMenu = false }) {
                (0 until photoCount).forEach { i ->
                    DropdownMenuItem(text = { Text("Foto ${i + 1}") }, onClick = { onPickPhoto(i); photoMenu = false })
                }
            }
        }
    }
}
