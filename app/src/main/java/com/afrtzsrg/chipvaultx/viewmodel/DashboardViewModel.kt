package com.afrtzsrg.chipvaultx.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.afrtzsrg.chipvaultx.data.repository.ChipVaultRepository
import com.afrtzsrg.chipvaultx.domain.model.DashboardSnapshot
import com.afrtzsrg.chipvaultx.domain.usecase.LeaderboardCalculator
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class DashboardUiState(
    val isLoading: Boolean = true,
    val snapshot: DashboardSnapshot = DashboardSnapshot(
        totalChipsInPlay = 0L,
        activePlayerCount = 0,
        topPlayer = null,
        recentTransactions = emptyList()
    )
)

class DashboardViewModel(
    repository: ChipVaultRepository
) : ViewModel() {

    val uiState: StateFlow<DashboardUiState> = combine(
        repository.observeActivePlayerBalances(),
        repository.observeRecentTransactions(limit = 5)
    ) { activePlayers, recentTransactions ->
        val leaderboard = LeaderboardCalculator.calculate(activePlayers)
        val totalChips = activePlayers.sumOf { it.currentBalance }
        DashboardUiState(
            isLoading = false,
            snapshot = DashboardSnapshot(
                totalChipsInPlay = totalChips,
                activePlayerCount = activePlayers.size,
                topPlayer = leaderboard.firstOrNull(),
                recentTransactions = recentTransactions
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState()
    )
}
