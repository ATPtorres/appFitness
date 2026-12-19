package com.tapelog.app.ui.workout

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tapelog.app.ui.common.ScreenScaffold

@Composable
fun WorkoutStatsScreen(
    viewModel: WorkoutViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsState()

    ScreenScaffold(title = "Estadísticas", onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 14.dp, bottom = 28.dp),
        ) {
            item {
                WorkoutAnalyticsContent(
                    rows = state.analyticsRows,
                    sessions = state.sessions,
                    primaryMuscleWeight = state.primaryMuscleWeight,
                    secondaryMuscleWeight = state.secondaryMuscleWeight,
                )
            }
        }
    }
}
