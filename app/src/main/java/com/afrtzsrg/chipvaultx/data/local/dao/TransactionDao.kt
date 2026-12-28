package com.afrtzsrg.chipvaultx.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.afrtzsrg.chipvaultx.data.local.entity.TransactionEntity
import com.afrtzsrg.chipvaultx.data.model.TransactionWithPlayerRow
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    @Query(
        """
        SELECT 
            t.id,
            t.player_id,
            p.username AS player_username,
            p.display_name AS player_display_name,
            p.is_archived AS player_is_archived,
            t.amount,
            t.transaction_type,
            t.description,
            t.timestamp,
            t.created_by
        FROM transactions t
        INNER JOIN players p ON p.id = t.player_id
        ORDER BY t.timestamp DESC, t.id DESC
        """
    )
    fun observeAllTransactionsWithPlayer(): Flow<List<TransactionWithPlayerRow>>

    @Query(
        """
        SELECT 
            t.id,
            t.player_id,
            p.username AS player_username,
            p.display_name AS player_display_name,
            p.is_archived AS player_is_archived,
            t.amount,
            t.transaction_type,
            t.description,
            t.timestamp,
            t.created_by
        FROM transactions t
        INNER JOIN players p ON p.id = t.player_id
        WHERE t.player_id = :playerId
        ORDER BY t.timestamp DESC, t.id DESC
        """
    )
    fun observeTransactionsForPlayer(playerId: Long): Flow<List<TransactionWithPlayerRow>>

    @Query(
        """
        SELECT 
            t.id,
            t.player_id,
            p.username AS player_username,
            p.display_name AS player_display_name,
            p.is_archived AS player_is_archived,
            t.amount,
            t.transaction_type,
            t.description,
            t.timestamp,
            t.created_by
        FROM transactions t
        INNER JOIN players p ON p.id = t.player_id
        ORDER BY t.timestamp DESC, t.id DESC
        LIMIT :limit
        """
    )
    fun observeRecentTransactions(limit: Int): Flow<List<TransactionWithPlayerRow>>

    @Query("SELECT COUNT(*) FROM transactions")
    fun observeTransactionCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Query("DELETE FROM transactions")
    suspend fun deleteAllTransactions()
}
