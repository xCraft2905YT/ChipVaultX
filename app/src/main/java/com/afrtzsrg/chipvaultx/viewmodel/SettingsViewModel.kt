package com.afrtzsrg.chipvaultx.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.afrtzsrg.chipvaultx.data.local.ChipVaultDatabase
import com.afrtzsrg.chipvaultx.data.repository.ChipVaultRepository
import com.afrtzsrg.chipvaultx.domain.model.AppResult
import com.afrtzsrg.chipvaultx.domain.model.DatabaseStats
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val stats: DatabaseStats = DatabaseStats(
        activePlayerCount = 0,
        archivedPlayerCount = 0,
        transactionCount = 0,
        databaseName = ChipVaultDatabase.DATABASE_NAME
    ),
    val showArchivedOnPlayersByDefault: Boolean = false,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null,
    val isBusy: Boolean = false
)

class SettingsViewModel(
    private val repository: ChipVaultRepository
) : ViewModel() {

    private val showArchivedDefault = MutableStateFlow(false)
    private val feedbackMessage = MutableStateFlow<String?>(null)
    private val errorMessage = MutableStateFlow<String?>(null)
    private val isBusy = MutableStateFlow(false)

    val uiState: StateFlow<SettingsUiState> = combine(
        repository.observeDatabaseStats(),
        showArchivedDefault,
        feedbackMessage,
        errorMessage,
        isBusy
    ) { stats, showArchived, feedback, error, busy ->
        SettingsUiState(
            stats = stats,
            showArchivedOnPlayersByDefault = showArchived,
            feedbackMessage = feedback,
            errorMessage = error,
            isBusy = busy
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    fun clearMessages() {
        feedbackMessage.value = null
        errorMessage.value = null
    }

    fun onToggleShowArchivedDefault(enabled: Boolean) {
        showArchivedDefault.value = enabled
    }

    fun loadDemoData() {
        viewModelScope.launch {
            isBusy.value = true
            when (val result = repository.seedDemoData()) {
                is AppResult.Success -> {
                    feedbackMessage.value = "Optional demo players and transactions loaded."
                }
                is AppResult.Error -> {
                    errorMessage.value = result.message
                }
            }
            isBusy.value = false
        }
    }

    fun resetDatabase() {
        viewModelScope.launch {
            isBusy.value = true
            when (val result = repository.clearAllData()) {
                is AppResult.Success -> {
                    feedbackMessage.value = "Local database has been reset."
                }
                is AppResult.Error -> {
                    errorMessage.value = result.message
                }
            }
            isBusy.value = false
        }
    }
}
