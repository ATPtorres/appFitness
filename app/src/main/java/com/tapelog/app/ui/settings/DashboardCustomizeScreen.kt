package com.tapelog.app.ui.settings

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tapelog.app.TapelogApp
import com.tapelog.app.core.TapeBlue
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.core.tabularBody
import com.tapelog.app.domain.DashboardWatchlist
import com.tapelog.app.domain.ProgressMetric
import com.tapelog.app.ui.common.ScreenScaffold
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

    ScreenScaffold(title = "Personalizar Dashboard", onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SectionCard(title = "Métricas visibles") {
                    Text(
                        "Se muestran primero en el Dashboard, en este orden. Desmarca para ocultar.",
                        color = TapeTextMuted,
                        style = tabularBody,
                    )
                    if (selected.isEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text("No hay métricas activas. Añade alguna desde la lista inferior.", color = TapeTextMuted, style = tabularBody)
                    }
                    selected.forEachIndexed { index, metric ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = true, onCheckedChange = { checked ->
                                if (!checked) save(selected - metric)
                            })
                            Column(
                                Modifier.weight(1f).clickable { save(selected - metric) },
                            ) {
                                Text(metric.label, color = TapeText, style = tabularBody)
                                metric.unit.takeIf { it.isNotBlank() }?.let {
                                    Text("Unidad: $it", color = TapeTextMuted, style = tabularBody)
                                }
                            }
                            IconButton(onClick = { move(metric, -1) }, enabled = index > 0) {
                                Icon(Icons.Default.ArrowUpward, "Subir", tint = if (index > 0) TapeBlue else TapeTextMuted)
                            }
                            IconButton(onClick = { move(metric, 1) }, enabled = index < selected.lastIndex) {
                                Icon(Icons.Default.ArrowDownward, "Bajar", tint = if (index < selected.lastIndex) TapeBlue else TapeTextMuted)
                            }
                        }
                    }
                }
            }
            item {
                SectionCard(title = "Añadir métricas") {
                    if (available.isEmpty()) {
                        Text("Todas las métricas están activas.", color = TapeTextMuted, style = tabularBody)
                    }
                    available.forEach { metric ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { save(selected + metric) },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = false, onCheckedChange = { checked ->
                                if (checked) save(selected + metric)
                            })
                            Column(Modifier.weight(1f)) {
                                Text(metric.label, color = TapeText, style = tabularBody)
                                metric.unit.takeIf { it.isNotBlank() }?.let {
                                    Text("Unidad: $it", color = TapeTextMuted, style = tabularBody)
                                }
                            }
                        }
                    }
                }
            }
            item {
                SectionCard {
                    TextButton(onClick = { save(DashboardWatchlist.DEFAULT) }) {
                        Text("Restaurar configuración inicial")
                    }
                    Text(
                        "Inicial: peso, % grasa, FFMI, masa magra, banca, sentadilla y peso muerto.",
                        color = TapeTextMuted,
                        style = tabularBody,
                    )
                    Spacer(Modifier.height(4.dp))
                    TextButton(onClick = { save(emptyList()) }) { Text("Ocultar todas") }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
