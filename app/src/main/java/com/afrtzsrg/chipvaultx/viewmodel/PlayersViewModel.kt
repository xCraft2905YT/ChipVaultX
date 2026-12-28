package com.afrtzsrg.chipvaultx.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.afrtzsrg.chipvaultx.data.repository.ChipVaultRepository
import com.afrtzsrg.chipvaultx.domain.model.AppResult
import com.afrtzsrg.chipvaultx.domain.model.PlayerBalance
import com.afrtzsrg.chipvaultx.domain.usecase.ChipLedgerUseCases
import com.afrtzsrg.chipvaultx.domain.usecase.LeaderboardCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RankedPlayerItem(
    val player: PlayerBalance,
    val rank: Int? // null when archived
)

data class PlayersUiState(
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val showArchived: Boolean = false,
    val players: List<RankedPlayerItem> = emptyList(),
    val activeCount: Int = 0,
    val archivedCount: Int = 0,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
)

class PlayersViewModel(
    private val repository: ChipVaultRepository,
    private val useCases: ChipLedgerUseCases
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val showArchived = MutableStateFlow(false)
    private val feedbackMessage = MutableStateFlow<String?>(null)
    private val errorMessage = MutableStateFlow<String?>(null)

    private data class FilterState(
        val query: String,
        val includeArchived: Boolean,
        val feedback: String?,
        val error: String?
    )

    private val filterState = combine(
        searchQuery,
        showArchived,
        feedbackMessage,
        errorMessage
    ) { query, includeArchived, feedback, error ->
        FilterState(query, includeArchived, feedback, error)
    }

    val uiState: StateFlow<PlayersUiState> = combine(
        repository.observeAllPlayerBalances(),
        filterState
    ) { allPlayers, filter ->
        val activePlayers = allPlayers.filter { !it.isArchived }
        val rankMap = LeaderboardCalculator.rankMap(activePlayers)

        val scoped = if (filter.includeArchived) {
            allPlayers
        } else {
            activePlayers
        }

        val query = filter.query.trim().lowercase()
        val filtered = if (query.isEmpty()) {
            scoped
        } else {
            scoped.filter {
                it.displayName.lowercase().contains(query) ||
                    it.username.lowercase().contains(query)
            }
        }

        val items = filtered
            .sortedWith(
                compareBy<PlayerBalance> { it.isArchived }
                    .thenByDescending { it.currentBalance }
                    .thenBy { it.displayName.lowercase() }
            )
            .map { player ->
                RankedPlayerItem(
                    player = player,
                    rank = if (player.isArchived) null else rankMap[player.id]
                )
            }

        PlayersUiState(
            isLoading = false,
            searchQuery = filter.query,
            showArchived = filter.includeArchived,
            players = items,
            activeCount = activePlayers.size,
            archivedCount = allPlayers.size - activePlayers.size,
            feedbackMessage = filter.feedback,
            errorMessage = filter.error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PlayersUiState()
    )

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onToggleShowArchived(show: Boolean) {
        showArchived.value = show
    }

    fun clearMessages() {
        feedbackMessage.value = null
        errorMessage.value = null
    }

    fun addPlayer(
        username: String,
        displayName: String,
        initialBalanceRaw: String,
        onResult: (AppResult<Long>) -> Unit
    ) {
        viewModelScope.launch {
            val result = useCases.addPlayer(username, displayName, initialBalanceRaw)
            if (result is AppResult.Success) {
                feedbackMessage.value = "Player '${displayName.trim()}' added."
            }
            onResult(result)
        }
    }

    fun editPlayer(
        playerId: Long,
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

    fun setArchived(player: PlayerBalance, archived: Boolean) {
        viewModelScope.launch {
            when (val result = repository.setPlayerArchived(player.id, archived)) {
                is AppResult.Success -> {
                    feedbackMessage.value = if (archived) {
                        "${player.displayName} archived. History preserved."
                    } else {
                        "${player.displayName} restored to active players."
                    }
                }
                is AppResult.Error -> {
                    errorMessage.update { result.message }
                }
            }
        }
    }
}
