package com.tapelog.app.ui.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tapelog.app.AppContainer
import com.tapelog.app.data.local.RecordWithPhotos
import com.tapelog.app.data.local.StrengthRecordEntity
import com.tapelog.app.domain.DashboardWatchlist
import com.tapelog.app.domain.ProgressMetric
import com.tapelog.app.domain.model.Profile
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * Shared read-only state for the main progress screens.
 * Keeps Room and DataStore subscriptions out of composable presentation code.
 */
data class ProgressUiState(
    val records: List<RecordWithPhotos> = emptyList(),
    val strengthRecords: List<StrengthRecordEntity> = emptyList(),
    val profile: Profile = Profile(),
    val dashboardMetrics: List<ProgressMetric> = DashboardWatchlist.DEFAULT,
    val isLoaded: Boolean = false,
)

class ProgressViewModel(container: AppContainer) : ViewModel() {
    val uiState: StateFlow<ProgressUiState> = combine(
        container.repository.records,
        container.strengthRepository.records,
        container.profileStore.profile,
        container.profileStore.dashboardMetrics,
    ) { records, strengthRecords, profile, dashboardMetrics ->
        ProgressUiState(
            records = records,
            strengthRecords = strengthRecords,
            profile = profile,
            dashboardMetrics = dashboardMetrics,
            isLoaded = true,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProgressUiState(),
    )
}

class ProgressViewModelFactory(
    private val container: AppContainer,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ProgressViewModel::class.java)) {
            return ProgressViewModel(container) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
