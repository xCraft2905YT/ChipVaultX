package com.afrtzsrg.chipvaultx.data.repository

import com.afrtzsrg.chipvaultx.domain.model.AppResult
import com.afrtzsrg.chipvaultx.domain.model.DatabaseStats
import com.afrtzsrg.chipvaultx.domain.model.PlayerBalance
import com.afrtzsrg.chipvaultx.domain.model.TransactionRecord
import com.afrtzsrg.chipvaultx.domain.model.TransactionType
import kotlinx.coroutines.flow.Flow

/**
 * Abstraction over local storage (Room in Phase 1).
 * Designed so a future remote/cloud data source (e.g., Firebase) can be swapped in
 * without rewriting UI or ViewModel layers.
 */
interface ChipVaultRepository {
    fun observeActivePlayerBalances(): Flow<List<PlayerBalance>>
    fun observeAllPlayerBalances(): Flow<List<PlayerBalance>>
    fun observePlayerBalance(playerId: Long): Flow<PlayerBalance?>
    fun observeAllTransactions(): Flow<List<TransactionRecord>>
    fun observeTransactionsForPlayer(playerId: Long): Flow<List<TransactionRecord>>
    fun observeRecentTransactions(limit: Int = 5): Flow<List<TransactionRecord>>
    fun observeDatabaseStats(): Flow<DatabaseStats>

    suspend fun createPlayer(
        username: String,
        displayName: String,
        initialBalance: Long
    ): AppResult<Long>

    suspend fun updatePlayer(
        playerId: Long,
        username: String,
        displayName: String
    ): AppResult<Unit>

    suspend fun setPlayerArchived(
        playerId: Long,
        archived: Boolean
    ): AppResult<Unit>

    suspend fun recordTransaction(
        playerId: Long,
        amount: Long,
        type: TransactionType,
        description: String,
        createdBy: String = DEFAULT_ADMIN_NAME
    ): AppResult<Long>

    suspend fun seedDemoData(): AppResult<Unit>

    suspend fun clearAllData(): AppResult<Unit>

    companion object {
        const val DEFAULT_ADMIN_NAME = "Admin"
    }
}
