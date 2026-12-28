package com.afrtzsrg.chipvaultx.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.afrtzsrg.chipvaultx.data.repository.ChipVaultRepository
import com.afrtzsrg.chipvaultx.domain.model.AppResult
import com.afrtzsrg.chipvaultx.domain.model.PlayerBalance
import com.afrtzsrg.chipvaultx.domain.model.TransactionRecord
import com.afrtzsrg.chipvaultx.domain.usecase.ChipLedgerUseCases
import com.afrtzsrg.chipvaultx.domain.usecase.FormatUtils
import com.afrtzsrg.chipvaultx.domain.usecase.LeaderboardCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PlayerDetailUiState(
    val isLoading: Boolean = true,
    val player: PlayerBalance? = null,
    val rank: Int? = null,
    val transactions: List<TransactionRecord> = emptyList(),
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
)

class PlayerDetailViewModel(
    private val playerId: Long,
    private val repository: ChipVaultRepository,
    private val useCases: ChipLedgerUseCases
) : ViewModel() {

    private val feedbackMessage = MutableStateFlow<String?>(null)
    private val errorMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<PlayerDetailUiState> = combine(
        repository.observePlayerBalance(playerId),
        repository.observeActivePlayerBalances(),
        repository.observeTransactionsForPlayer(playerId),
        feedbackMessage,
        errorMessage
    ) { player, activePlayers, transactions, feedback, error ->
        val rank = if (player != null && !player.isArchived) {
            LeaderboardCalculator.rankMap(activePlayers)[player.id]
        } else {
            null
        }
        PlayerDetailUiState(
            isLoading = false,
            player = player,
            rank = rank,
            transactions = transactions,
            feedbackMessage = feedback,
            errorMessage = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PlayerDetailUiState()
    )

    fun clearMessages() {
        feedbackMessage.value = null
        errorMessage.value = null
    }

    fun addChips(
        amountRaw: String,
        descriptionRaw: String,
        onResult: (AppResult<Long>) -> Unit
    ) {
        viewModelScope.launch {
            val result = useCases.addChips(playerId, amountRaw, descriptionRaw)
            if (result is AppResult.Success) {
                val parsed = FormatUtils.parseChipAmount(amountRaw) ?: 0L
                feedbackMessage.value = "Added ${FormatUtils.formatChips(parsed)} chips."
            }
            onResult(result)
        }
    }

    fun deductChips(
        amountRaw: String,
        descriptionRaw: String,
        onResult: (AppResult<Long>) -> Unit
    ) {
        val currentBalance = uiState.value.player?.currentBalance
        if (currentBalance == null) {
            onResult(AppResult.Error("Player record not found."))
            return
        }
        viewModelScope.launch {
            val result = useCases.deductChips(
                playerId = playerId,
                amountRaw = amountRaw,
                descriptionRaw = descriptionRaw,
                availableBalance = currentBalance
            )
            if (result is AppResult.Success) {
                val parsed = FormatUtils.parseChipAmount(amountRaw) ?: 0L
                feedbackMessage.value = "Deducted ${FormatUtils.formatChips(parsed)} chips."
            }
            onResult(result)
        }
    }

    fun editPlayer(
        username: String,
        displayName: String,
        onResult: (AppResult<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            val result = useCases.editPlayer(playerId, username, displayName)
            if (result is AppResult.Success) {
                feedbackMessage.value = "Player profile updated."
            }
            onResult(result)
        }
    }

    fun setArchived(archived: Boolean) {
        viewModelScope.launch {
            when (val result = repository.setPlayerArchived(playerId, archived)) {
                is AppResult.Success -> {
                    feedbackMessage.value = if (archived) {
                        "Player archived. Transaction history remains available."
                    } else {
                        "Player restored to active status."
                    }
                }
                is AppResult.Error -> {
                    errorMessage.value = result.message
                }
            }
        }
    }
}
