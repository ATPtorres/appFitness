package com.tapelog.app.ui.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tapelog.app.core.TapeText
import com.tapelog.app.core.TapeTextMuted
import com.tapelog.app.core.TapeType
import com.tapelog.app.ui.common.EmptyState
import com.tapelog.app.ui.common.ScreenScaffold
import com.tapelog.app.ui.common.SecondaryButton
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
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SectionCard(title = "Sesiones completadas") {
                    Text(
                        "Repite una sesión para precargar sus ejercicios y series.",
                        color = TapeTextMuted,
                        style = TapeType.Body,
                    )
                }
            }
            if (sessions.isEmpty()) {
                item {
                    EmptyState(
                        text = "Tus entrenamientos completados aparecerán aquí.",
                        icon = Icons.Default.FitnessCenter,
                    )
                }
            } else {
                items(sessions, key = { it.id }) { session ->
                    SectionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.getDefault()).format(Date(session.startedAt)),
                                    color = TapeText,
                                    style = TapeType.ItemTitle,
                                )
                                val ended = session.endedAt
                                if (ended != null) {
                                    val mins = ((ended - session.startedAt - session.totalPausedMillis).coerceAtLeast(0L) / 60000L).toInt()
                                    Spacer(Modifier.height(2.dp))
                                    Text("Duración: ${mins} min", color = TapeTextMuted, style = TapeType.Caption)
                                }
                            }
                            SecondaryButton(
                                text = "Repetir",
                                onClick = { viewModel.duplicateSession(session.id) },
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
