package com.afrtzsrg.chipvaultx.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.afrtzsrg.chipvaultx.data.repository.ChipVaultRepository
import com.afrtzsrg.chipvaultx.domain.model.LeaderboardEntry
import com.afrtzsrg.chipvaultx.domain.usecase.LeaderboardCalculator
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class LeaderboardUiState(
    val isLoading: Boolean = true,
    val entries: List<LeaderboardEntry> = emptyList(),
    val totalChipsInPlay: Long = 0L
)

class LeaderboardViewModel(
    repository: ChipVaultRepository
) : ViewModel() {

    val uiState: StateFlow<LeaderboardUiState> = repository.observeActivePlayerBalances()
        .map { activePlayers ->
            val ranked = LeaderboardCalculator.calculate(activePlayers)
            LeaderboardUiState(
                isLoading = false,
                entries = ranked,
                totalChipsInPlay = activePlayers.sumOf { it.currentBalance }
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LeaderboardUiState()
        )
}
