package com.afrtzsrg.chipvaultx.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.afrtzsrg.chipvaultx.data.repository.ChipVaultRepository
import com.afrtzsrg.chipvaultx.domain.model.PlayerBalance
import com.afrtzsrg.chipvaultx.domain.model.TransactionRecord
import com.afrtzsrg.chipvaultx.domain.model.TransactionType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

enum class TransactionSortOrder(val label: String) {
    NEWEST("Newest"),
    OLDEST("Oldest")
}

data class TransactionsUiState(
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val selectedPlayerId: Long? = null,
    val selectedType: TransactionType? = null,
    val sortOrder: TransactionSortOrder = TransactionSortOrder.NEWEST,
    val availablePlayers: List<PlayerBalance> = emptyList(),
    val transactions: List<TransactionRecord> = emptyList(),
    val totalTransactionCount: Int = 0
)

class TransactionsViewModel(
    repository: ChipVaultRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedPlayerId = MutableStateFlow<Long?>(null)
    private val selectedType = MutableStateFlow<TransactionType?>(null)
    private val sortOrder = MutableStateFlow(TransactionSortOrder.NEWEST)

    private data class FilterState(
        val query: String,
        val playerId: Long?,
        val type: TransactionType?,
        val sort: TransactionSortOrder
    )

    private val filters = combine(
        searchQuery,
        selectedPlayerId,
        selectedType,
        sortOrder
    ) { query, playerId, type, sort ->
        FilterState(query, playerId, type, sort)
    }

    val uiState: StateFlow<TransactionsUiState> = combine(
        repository.observeAllTransactions(),
        repository.observeAllPlayerBalances(),
        filters
    ) { allTx, allPlayers, filter ->
        val query = filter.query.trim().lowercase()
        val filtered = allTx.filter { tx ->
            val matchesPlayer = filter.playerId == null || tx.playerId == filter.playerId
            val matchesType = filter.type == null || tx.type == filter.type
            val matchesQuery = query.isEmpty() ||
                tx.playerDisplayName.lowercase().contains(query) ||
                tx.playerUsername.lowercase().contains(query) ||
                tx.description.lowercase().contains(query)
            matchesPlayer && matchesType && matchesQuery
        }

        val sorted = when (filter.sort) {
            TransactionSortOrder.NEWEST -> filtered.sortedWith(
                compareByDescending<TransactionRecord> { it.timestamp }
                    .thenByDescending { it.id }
            )
            TransactionSortOrder.OLDEST -> filtered.sortedWith(
                compareBy<TransactionRecord> { it.timestamp }
                    .thenBy { it.id }
            )
        }

        TransactionsUiState(
            isLoading = false,
            searchQuery = filter.query,
            selectedPlayerId = filter.playerId,
            selectedType = filter.type,
            sortOrder = filter.sort,
            availablePlayers = allPlayers,
            transactions = sorted,
            totalTransactionCount = allTx.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TransactionsUiState()
    )

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onSelectPlayer(playerId: Long?) {
        selectedPlayerId.value = playerId
    }

    fun onSelectType(type: TransactionType?) {
        selectedType.value = type
    }

    fun onToggleSortOrder() {
        sortOrder.value = if (sortOrder.value == TransactionSortOrder.NEWEST) {
            TransactionSortOrder.OLDEST
        } else {
            TransactionSortOrder.NEWEST
        }
    }

    fun clearFilters() {
        searchQuery.value = ""
        selectedPlayerId.value = null
        selectedType.value = null
        sortOrder.value = TransactionSortOrder.NEWEST
    }
}
