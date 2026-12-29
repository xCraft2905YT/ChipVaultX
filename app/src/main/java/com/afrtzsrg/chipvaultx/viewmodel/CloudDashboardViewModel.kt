package com.afrtzsrg.chipvaultx.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.afrtzsrg.chipvaultx.data.repository.CloudChipVaultRepository
import com.afrtzsrg.chipvaultx.domain.model.AppResult
import com.afrtzsrg.chipvaultx.domain.model.AuthUserSession
import com.afrtzsrg.chipvaultx.domain.model.CloudTransactionRecord
import com.afrtzsrg.chipvaultx.domain.model.CloudUserProfile
import com.afrtzsrg.chipvaultx.domain.model.TransactionType
import com.afrtzsrg.chipvaultx.domain.usecase.CloudLeaderboardCalculator
import com.afrtzsrg.chipvaultx.domain.usecase.FormatUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CloudDashboardUiState(
    val isLoading: Boolean = true,
    val session: AuthUserSession,
    val myProfile: CloudUserProfile? = null,
    val myRank: Int? = null,
    val totalActivePlayers: Int = 0,
    val totalPoolChips: Long = 0L,
    val myTransactionCount: Int = 0,
    val recentPersonalTransactions: List<CloudTransactionRecord> = emptyList(),
    val isRefreshing: Boolean = false,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
)

class CloudDashboardViewModel(
    private val session: AuthUserSession,
    private val cloudRepository: CloudChipVaultRepository
) : ViewModel() {

    private val isRefreshing = MutableStateFlow(false)
    private val feedbackMessage = MutableStateFlow<String?>(null)
    private val errorMessage = MutableStateFlow<String?>(null)

    private val statusFlow = combine(
        isRefreshing,
        feedbackMessage,
        errorMessage
    ) { refreshing, feedback, error -> Triple(refreshing, feedback, error) }

    val uiState: StateFlow<CloudDashboardUiState> = combine(
        cloudRepository.observeAllUsers(),
        cloudRepository.observeTransactionsForUser(session.uid),
        statusFlow
    ) { allUsers, myTransactions, status ->
        val myProfile = allUsers.firstOrNull { it.uid == session.uid }
        val activeUsers = allUsers.filter { !it.isArchived && it.isActive }
        val rankMap = CloudLeaderboardCalculator.rankMap(activeUsers)

        CloudDashboardUiState(
            isLoading = false,
            session = session,
            myProfile = myProfile,
            myRank = if (myProfile != null && !myProfile.isArchived && myProfile.isActive) rankMap[myProfile.uid] else null,
            totalActivePlayers = activeUsers.size,
            totalPoolChips = activeUsers.sumOf { it.balance },
            myTransactionCount = myTransactions.size,
            recentPersonalTransactions = myTransactions.take(5),
            isRefreshing = status.first,
            feedbackMessage = status.second,
            errorMessage = status.third
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CloudDashboardUiState(session = session)
    )

    fun clearMessages() {
        feedbackMessage.value = null
        errorMessage.value = null
    }

    fun refresh() {
        viewModelScope.launch {
            isRefreshing.value = true
            val result = cloudRepository.refreshAll()
            if (result is AppResult.Error) {
                errorMessage.value = result.message
            }
            isRefreshing.value = false
        }
    }

    fun submitOwnTransaction(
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

        val currentBalance = uiState.value.myProfile?.balance ?: 0L
        try {
            if (type == TransactionType.CREDIT) {
                Math.addExact(currentBalance, amount)
            } else {
                Math.subtractExact(currentBalance, amount)
            }
        } catch (_: ArithmeticException) {
            onResult(AppResult.Error("Transaction amount exceeds supported chip range."))
            return
        }

        viewModelScope.launch {
            when (val res = cloudRepository.processOwnTransaction(amount, type, descriptionRaw)) {
                is AppResult.Success -> {
                    feedbackMessage.value = if (type == TransactionType.CREDIT) {
                        "Added ${FormatUtils.formatChips(amount)} chips to your vault."
                    } else {
                        "Deducted ${FormatUtils.formatChips(amount)} chips from your vault."
                    }
                    onResult(AppResult.Success(amount))
                }
                is AppResult.Error -> {
                    onResult(AppResult.Error(res.message))
                }
            }
        }
    }
}
