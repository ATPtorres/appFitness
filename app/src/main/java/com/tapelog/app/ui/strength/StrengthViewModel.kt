package com.tapelog.app.ui.strength

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tapelog.app.data.StrengthRecordRepository
import com.tapelog.app.data.local.StrengthRecordEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class StrengthUiState(
    val records: List<StrengthRecordEntity> = emptyList(),
    val error: String? = null,
    val isLoaded: Boolean = false,
)

class StrengthViewModel(private val repository: StrengthRecordRepository) : ViewModel() {

    private val error = MutableStateFlow<String?>(null)

    val state: StateFlow<StrengthUiState> = combine(repository.records, error) { records, message ->
        StrengthUiState(records = records, error = message, isLoaded = true)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StrengthUiState(),
    )

    suspend fun get(id: Long): StrengthRecordEntity? = repository.get(id)

    fun save(record: StrengthRecordEntity, onSuccess: () -> Unit) {
        viewModelScope.launch {
            runCatching { repository.save(record) }
                .onSuccess {
                    error.value = null
                    onSuccess()
                }
                .onFailure { error.value = it.message ?: "No se pudo guardar el registro de fuerza." }
        }
    }

    fun delete(record: StrengthRecordEntity) {
        viewModelScope.launch {
            runCatching { repository.delete(record) }
                .onFailure { error.value = it.message ?: "No se pudo eliminar el registro." }
        }
    }

    fun clearError() {
        error.value = null
    }
}

class StrengthViewModelFactory(
    private val repository: StrengthRecordRepository,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(StrengthViewModel::class.java)) {
            return StrengthViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
