package com.afrtzsrg.chipvaultx.data.model

import androidx.room.ColumnInfo

/**
 * Aggregated SQLite projection calculating credits and debits straight from the
 * immutable transaction ledger so that balances are always ledger-derived.
 */
data class PlayerBalanceSummaryRow(
    @ColumnInfo(name = "id") val id: Long,
    @ColumnInfo(name = "username") val username: String,
    @ColumnInfo(name = "display_name") val displayName: String,
    @ColumnInfo(name = "initial_balance") val initialBalance: Long,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "is_archived") val isArchived: Boolean,
    @ColumnInfo(name = "total_credits") val totalCredits: Long,
    @ColumnInfo(name = "total_debits") val totalDebits: Long
)

data class TransactionWithPlayerRow(
    @ColumnInfo(name = "id") val id: Long,
    @ColumnInfo(name = "player_id") val playerId: Long,
    @ColumnInfo(name = "player_username") val playerUsername: String,
    @ColumnInfo(name = "player_display_name") val playerDisplayName: String,
    @ColumnInfo(name = "player_is_archived") val playerIsArchived: Boolean,
    @ColumnInfo(name = "amount") val amount: Long,
    @ColumnInfo(name = "transaction_type") val transactionType: String,
    @ColumnInfo(name = "description") val description: String,
    @ColumnInfo(name = "timestamp") val timestamp: Long,
    @ColumnInfo(name = "created_by") val createdBy: String
)
