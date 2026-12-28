package com.afrtzsrg.chipvaultx.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.afrtzsrg.chipvaultx.AppContainer

class ChipVaultViewModelFactory(
    private val container: AppContainer,
    private val playerId: Long? = null
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(DashboardViewModel::class.java) -> {
                DashboardViewModel(container.repository) as T
            }
            modelClass.isAssignableFrom(PlayersViewModel::class.java) -> {
                PlayersViewModel(container.repository, container.ledgerUseCases) as T
            }
            modelClass.isAssignableFrom(PlayerDetailViewModel::class.java) -> {
                val id = requireNotNull(playerId) { "playerId is required for PlayerDetailViewModel" }
                PlayerDetailViewModel(id, container.repository, container.ledgerUseCases) as T
            }
            modelClass.isAssignableFrom(TransactionsViewModel::class.java) -> {
                TransactionsViewModel(container.repository) as T
            }
            modelClass.isAssignableFrom(LeaderboardViewModel::class.java) -> {
                LeaderboardViewModel(container.repository) as T
            }
            modelClass.isAssignableFrom(SettingsViewModel::class.java) -> {
                SettingsViewModel(container.repository) as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
