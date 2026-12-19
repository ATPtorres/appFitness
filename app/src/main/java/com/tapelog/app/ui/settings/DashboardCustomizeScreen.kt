package com.tapelog.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tapelog.app.TapelogApp
import com.tapelog.app.core.TapeDisabled
import com.tapelog.app.core.TapeOnYellow
import com.tapelog.app.core.TapeSurface
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.core.TapeType
import com.tapelog.app.core.TapeYellow
import com.tapelog.app.domain.DashboardWatchlist
import com.tapelog.app.domain.ProgressMetric
import com.tapelog.app.ui.common.RowButton
import com.tapelog.app.ui.common.ScreenScaffold
import com.tapelog.app.ui.common.SecondaryButton
import com.tapelog.app.ui.common.SectionCard
import com.tapelog.app.ui.progress.ProgressViewModel
import com.tapelog.app.ui.progress.ProgressViewModelFactory
import kotlinx.coroutines.launch

@Composable
fun DashboardCustomizeScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val container = remember { (context.applicationContext as TapelogApp).container }
    val vm: ProgressViewModel = viewModel(factory = ProgressViewModelFactory(container))
    val state by vm.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val selected = state.dashboardMetrics
    val available = ProgressMetric.entries.filter { it !in selected }

    fun save(metrics: List<ProgressMetric>) {
        scope.launch { container.profileStore.setDashboardMetrics(metrics) }
    }

    fun move(metric: ProgressMetric, delta: Int) {
        val index = selected.indexOf(metric)
        val target = index + delta
        if (index < 0 || target !in selected.indices) return
        val next = selected.toMutableList()
        next.removeAt(index)
        next.add(target, metric)
        save(next)
    }

    val checkboxColors = CheckboxDefaults.colors(
        checkedColor = TapeYellow,
        uncheckedColor = TapeTextMuted,
        checkmarkColor = TapeOnYellow,
        disabledCheckedColor = TapeDisabled,
        disabledUncheckedColor = TapeDisabled,
    )

    ScreenScaffold(title = "Personalizar Dashboard", onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SectionCard(title = "Métricas visibles") {
                    Text(
                        "Se muestran primero en el Dashboard, en este orden. Desmarca para ocultar.",
                        color = TapeTextMuted,
                        style = TapeType.Body,
                    )
                    if (selected.isEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "No hay métricas activas. Añade alguna desde la lista inferior.",
                            color = TapeTextMuted,
                            style = TapeType.Caption,
                        )
                    } else {
                        Spacer(Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            selected.forEachIndexed { index, metric ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(TapeSurface)
                                        .heightIn(min = 56.dp)
                                        .padding(start = 4.dp, end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        checked = true,
                                        onCheckedChange = { checked ->
                                            if (!checked) save(selected - metric)
                                        },
                                        colors = checkboxColors,
                                    )
                                    Column(
                                        Modifier
                                            .weight(1f)
                                            .clickable { save(selected - metric) }
                                            .padding(vertical = 6.dp),
                                    ) {
                                        Text(metric.label, color = TapeText, style = TapeType.ItemTitle)
                                        metric.unit.takeIf { it.isNotBlank() }?.let {
                                            Text("Unidad: $it", color = TapeTextMuted, style = TapeType.Caption)
                                        }
                                    }
                                    IconButton(onClick = { move(metric, -1) }, enabled = index > 0) {
                                        Icon(
                                            Icons.Default.ArrowUpward,
                                            contentDescription = "Subir",
                                            tint = if (index > 0) TapeYellow else TapeDisabled,
                                        )
                                    }
                                    IconButton(onClick = { move(metric, 1) }, enabled = index < selected.lastIndex) {
                                        Icon(
                                            Icons.Default.ArrowDownward,
                                            contentDescription = "Bajar",
                                            tint = if (index < selected.lastIndex) TapeYellow else TapeDisabled,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item {
                SectionCard(title = "Añadir métricas") {
                    if (available.isEmpty()) {
                        Text("Todas las métricas están activas.", color = TapeTextMuted, style = TapeType.Body)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            available.forEach { metric ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(TapeSurface)
                                        .heightIn(min = 52.dp)
                                        .clickable { save(selected + metric) }
                                        .padding(horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        checked = false,
                                        onCheckedChange = { checked ->
                                            if (checked) save(selected + metric)
                                        },
                                        colors = checkboxColors,
                                    )
                                    Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
                                        Text(metric.label, color = TapeText, style = TapeType.ItemTitle)
                                        metric.unit.takeIf { it.isNotBlank() }?.let {
                                            Text("Unidad: $it", color = TapeTextMuted, style = TapeType.Caption)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item {
                SectionCard {
                    SecondaryButton(
                        text = "Restaurar configuración inicial",
                        onClick = { save(DashboardWatchlist.DEFAULT) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Inicial: peso, % grasa, FFMI, masa magra, banca, sentadilla y peso muerto.",
                        color = TapeTextMuted,
                        style = TapeType.Caption,
                    )
                    Spacer(Modifier.height(10.dp))
                    RowButton(
                        text = "Ocultar todas",
                        onClick = { save(emptyList()) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
