package com.afrtzsrg.chipvaultx.domain.model

data class PlayerBalance(
    val id: Long,
    val username: String,
    val displayName: String,
    val initialBalance: Long,
    val totalCredits: Long,
    val totalDebits: Long,
    val createdAt: Long,
    val isArchived: Boolean
) {
    /**
     * Source-of-truth balance derived strictly from initial balance and ledger totals.
     */
    val currentBalance: Long
        get() = initialBalance + totalCredits - totalDebits
}

data class LeaderboardEntry(
    val rank: Int,
    val player: PlayerBalance
)

data class TransactionRecord(
    val id: Long,
    val playerId: Long,
    val playerUsername: String,
    val playerDisplayName: String,
    val playerIsArchived: Boolean,
    val amount: Long,
    val type: TransactionType,
    val description: String,
    val timestamp: Long,
    val createdBy: String
)

data class DashboardSnapshot(
    val totalChipsInPlay: Long,
    val activePlayerCount: Int,
    val topPlayer: LeaderboardEntry?,
    val recentTransactions: List<TransactionRecord>
)

data class DatabaseStats(
    val activePlayerCount: Int,
    val archivedPlayerCount: Int,
    val transactionCount: Int,
    val databaseName: String
)
