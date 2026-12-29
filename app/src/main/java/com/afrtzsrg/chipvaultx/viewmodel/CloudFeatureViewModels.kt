package com.afrtzsrg.chipvaultx.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.afrtzsrg.chipvaultx.data.repository.CloudChipVaultRepository
import com.afrtzsrg.chipvaultx.domain.model.AppResult
import com.afrtzsrg.chipvaultx.domain.model.AuthUserSession
import com.afrtzsrg.chipvaultx.domain.model.CloudLeaderboardEntry
import com.afrtzsrg.chipvaultx.domain.model.CloudTransactionRecord
import com.afrtzsrg.chipvaultx.domain.model.CloudUserProfile
import com.afrtzsrg.chipvaultx.domain.model.TransactionType
import com.afrtzsrg.chipvaultx.domain.usecase.CloudLeaderboardCalculator
import com.afrtzsrg.chipvaultx.domain.usecase.FormatUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CloudRankedPlayerItem(
    val user: CloudUserProfile,
    val rank: Int?,
    val isCurrentUser: Boolean
)

data class CloudPlayersUiState(
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val showArchived: Boolean = false,
    val players: List<CloudRankedPlayerItem> = emptyList(),
    val activeCount: Int = 0,
    val archivedCount: Int = 0
)

class CloudPlayersViewModel(
    private val session: AuthUserSession,
    cloudRepository: CloudChipVaultRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val showArchived = MutableStateFlow(false)

    val uiState: StateFlow<CloudPlayersUiState> = combine(
        cloudRepository.observeAllUsers(),
        searchQuery,
        showArchived
    ) { allUsers, query, includeArchived ->
        val activeUsers = allUsers.filter { !it.isArchived && it.isActive }
        val rankMap = CloudLeaderboardCalculator.rankMap(activeUsers)

        val scoped = if (includeArchived) allUsers else activeUsers
        val cleanQuery = query.trim().lowercase()
        val filtered = if (cleanQuery.isEmpty()) {
            scoped
        } else {
            scoped.filter { it.usernameLowercase.contains(cleanQuery) }
        }

        val sorted = filtered
            .sortedWith(
                compareBy<CloudUserProfile> { it.isArchived }
                    .thenByDescending { it.balance }
                    .thenBy { it.usernameLowercase }
            )
            .map { user ->
                CloudRankedPlayerItem(
                    user = user,
                    rank = if (user.isArchived || !user.isActive) null else rankMap[user.uid],
                    isCurrentUser = user.uid == session.uid
                )
            }

        CloudPlayersUiState(
            isLoading = false,
            searchQuery = query,
            showArchived = includeArchived,
            players = sorted,
            activeCount = activeUsers.size,
            archivedCount = allUsers.size - activeUsers.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CloudPlayersUiState()
    )

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onToggleShowArchived(show: Boolean) {
        showArchived.value = show
    }
}

data class CloudPlayerDetailUiState(
    val isLoading: Boolean = true,
    val profile: CloudUserProfile? = null,
    val rank: Int? = null,
    val transactions: List<CloudTransactionRecord> = emptyList(),
    val isCurrentUser: Boolean = false,
    val canModifyBalance: Boolean = false,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
)

class CloudPlayerDetailViewModel(
    targetUid: String,
    private val session: AuthUserSession,
    private val cloudRepository: CloudChipVaultRepository
) : ViewModel() {

    private val feedbackMessage = MutableStateFlow<String?>(null)
    private val errorMessage = MutableStateFlow<String?>(null)

    private val isOwner = targetUid == session.uid

    val uiState: StateFlow<CloudPlayerDetailUiState> = combine(
        cloudRepository.observeUser(targetUid),
        cloudRepository.observeAllUsers(),
        cloudRepository.observeTransactionsForUser(targetUid),
        feedbackMessage,
        errorMessage
    ) { profile, allUsers, txs, feedback, error ->
        val activeUsers = allUsers.filter { !it.isArchived && it.isActive }
        val rank = if (profile != null && !profile.isArchived && profile.isActive) {
            CloudLeaderboardCalculator.rankMap(activeUsers)[profile.uid]
        } else {
            null
        }
        CloudPlayerDetailUiState(
            isLoading = false,
            profile = profile,
            rank = rank,
            transactions = txs,
            isCurrentUser = isOwner,
            canModifyBalance = isOwner,
            feedbackMessage = feedback,
            errorMessage = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CloudPlayerDetailUiState(
            isCurrentUser = isOwner,
            canModifyBalance = isOwner
        )
    )

    fun clearMessages() {
        feedbackMessage.value = null
        errorMessage.value = null
    }

    fun submitTransaction(
        amountRaw: String,
        type: TransactionType,
        descriptionRaw: String,
        onResult: (AppResult<Long>) -> Unit
    ) {
        val amount = FormatUtils.parseChipAmount(amountRaw)
        if (amount == null || amount <= 0L) {
            onResult(AppResult.Error("Enter a valid positive chip amount."))
            return
        }

        val available = uiState.value.profile?.balance ?: 0L
        try {
            if (type == TransactionType.CREDIT) {
                Math.addExact(available, amount)
            } else {
                Math.subtractExact(available, amount)
            }
        } catch (_: ArithmeticException) {
            onResult(AppResult.Error("Transaction amount exceeds supported chip range."))
            return
        }

        viewModelScope.launch {
            val result = if (isOwner) {
                cloudRepository.processOwnTransaction(amount, type, descriptionRaw)
            } else {
                AppResult.Error("You can only modify your own chip balance.")
            }

            when (result) {
                is AppResult.Success -> {
                    feedbackMessage.value = if (type == TransactionType.CREDIT) {
                        "Added ${FormatUtils.formatChips(amount)} chips."
                    } else {
                        "Deducted ${FormatUtils.formatChips(amount)} chips."
                    }
                    onResult(AppResult.Success(amount))
                }
                is AppResult.Error -> {
                    onResult(AppResult.Error(result.message))
                }
            }
        }
    }
}

data class CloudTransactionsUiState(
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val selectedPlayerId: String? = null,
    val selectedType: TransactionType? = null,
    val sortOrder: TransactionSortOrder = TransactionSortOrder.NEWEST,
    val availablePlayers: List<CloudUserProfile> = emptyList(),
    val transactions: List<CloudTransactionRecord> = emptyList(),
    val totalTransactionCount: Int = 0
)

class CloudTransactionsViewModel(
    cloudRepository: CloudChipVaultRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedPlayerId = MutableStateFlow<String?>(null)
    private val selectedType = MutableStateFlow<TransactionType?>(null)
    private val sortOrder = MutableStateFlow(TransactionSortOrder.NEWEST)

    private data class Filters(
        val query: String,
        val playerId: String?,
        val type: TransactionType?,
        val sort: TransactionSortOrder
    )

    private val filters = combine(searchQuery, selectedPlayerId, selectedType, sortOrder) { q, p, t, s ->
        Filters(q, p, t, s)
    }

    val uiState: StateFlow<CloudTransactionsUiState> = combine(
        cloudRepository.observeAllTransactions(),
        cloudRepository.observeAllUsers(),
        filters
    ) { allTx, allUsers, filter ->
        val query = filter.query.trim().lowercase()
        val filtered = allTx.filter { tx ->
            val matchesPlayer = filter.playerId == null || tx.playerId == filter.playerId
            val matchesType = filter.type == null || tx.type == filter.type
            val matchesQuery = query.isEmpty() ||
                tx.playerUsername.lowercase().contains(query) ||
                tx.description.lowercase().contains(query)
            matchesPlayer && matchesType && matchesQuery
        }

        val sorted = when (filter.sort) {
            TransactionSortOrder.NEWEST -> filtered.sortedByDescending { it.timestampMillis }
            TransactionSortOrder.OLDEST -> filtered.sortedBy { it.timestampMillis }
        }

        CloudTransactionsUiState(
            isLoading = false,
            searchQuery = filter.query,
            selectedPlayerId = filter.playerId,
            selectedType = filter.type,
            sortOrder = filter.sort,
            availablePlayers = allUsers.sortedBy { it.usernameLowercase },
            transactions = sorted,
            totalTransactionCount = allTx.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CloudTransactionsUiState()
    )

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onSelectPlayer(playerId: String?) {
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

data class CloudLeaderboardUiState(
    val isLoading: Boolean = true,
    val entries: List<CloudLeaderboardEntry> = emptyList(),
    val totalChipsInPlay: Long = 0L,
    val currentUid: String = ""
)

class CloudLeaderboardViewModel(
    session: AuthUserSession,
    cloudRepository: CloudChipVaultRepository
) : ViewModel() {

    val uiState: StateFlow<CloudLeaderboardUiState> = cloudRepository.observeAllUsers()
        .map { users ->
            val ranked = CloudLeaderboardCalculator.calculate(users)
            CloudLeaderboardUiState(
                isLoading = false,
                entries = ranked,
                totalChipsInPlay = ranked.sumOf { it.user.balance },
                currentUid = session.uid
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = CloudLeaderboardUiState(currentUid = session.uid)
        )
}
