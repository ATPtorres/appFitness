package com.tapelog.app.ui.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.ui.common.ScreenScaffold
import com.tapelog.app.ui.common.SectionCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WorkoutHistoryScreen(
    viewModel: WorkoutViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsState()
    val sessions = state.sessions.filter { it.status == "COMPLETED" }

    ScreenScaffold(title = "Historial", onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SectionCard(title = "Sesiones completadas") {
                    Text("Repite una sesión para precargar sus ejercicios y series.", color = TapeTextMuted, fontSize = 12.sp)
                }
            }
            if (sessions.isEmpty()) {
                item { Text("Tus entrenamientos completados aparecerán aquí.", color = TapeTextMuted, modifier = Modifier.padding(horizontal = 4.dp)) }
            } else {
                items(sessions, key = { it.id }) { session ->
                    SectionCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.getDefault()).format(Date(session.startedAt)),
                                    fontSize = 14.sp,
                                )
                                val ended = session.endedAt
                                if (ended != null) {
                                    val mins = ((ended - session.startedAt - session.totalPausedMillis).coerceAtLeast(0L) / 60000L).toInt()
                                    Text("Duración: ${mins} min", color = TapeTextMuted, fontSize = 12.sp)
                                }
                            }
                            TextButton(onClick = { viewModel.duplicateSession(session.id) }) { Text("Repetir") }
                        }
                    }
                }
            }
        }
    }
}
