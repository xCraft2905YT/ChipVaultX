package com.afrtzsrg.chipvaultx.domain.model

const val DEFAULT_PLAYER_ROLE = "player"

data class CloudUserProfile(
    val uid: String,
    val username: String,
    val usernameLowercase: String,
    val role: String = DEFAULT_PLAYER_ROLE,
    val balance: Long,
    val initialBalance: Long,
    val totalCredits: Long,
    val totalDebits: Long,
    val createdAtMillis: Long,
    val isActive: Boolean = true,
    val isArchived: Boolean = false
) {
    val netChange: Long
        get() = totalCredits - totalDebits
}

data class CloudTransactionRecord(
    val id: String,
    val playerId: String,
    val playerUsername: String,
    val amount: Long,
    val type: TransactionType,
    val description: String,
    val timestampMillis: Long,
    val createdBy: String,
    val transactionStatus: String
)

data class CloudLeaderboardEntry(
    val rank: Int,
    val user: CloudUserProfile
)

data class AuthUserSession(
    val uid: String,
    val email: String?,
    val username: String?,
    val role: String = DEFAULT_PLAYER_ROLE
)

sealed class AuthState {
    data object Loading : AuthState()
    data object Unauthenticated : AuthState()
    data class MissingProfile(
        val uid: String,
        val email: String?,
        val message: String
    ) : AuthState()
    data class Authenticated(val session: AuthUserSession) : AuthState()
}
