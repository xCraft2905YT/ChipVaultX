package com.afrtzsrg.chipvaultx.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.afrtzsrg.chipvaultx.data.local.entity.PlayerEntity
import com.afrtzsrg.chipvaultx.data.model.PlayerBalanceSummaryRow
import kotlinx.coroutines.flow.Flow

@Dao
interface PlayerDao {

    @Query(
        """
        SELECT 
            p.id,
            p.username,
            p.display_name,
            p.initial_balance,
            p.created_at,
            p.is_archived,
            COALESCE(SUM(CASE WHEN t.transaction_type = 'CREDIT' THEN t.amount ELSE 0 END), 0) AS total_credits,
            COALESCE(SUM(CASE WHEN t.transaction_type = 'DEBIT' THEN t.amount ELSE 0 END), 0) AS total_debits
        FROM players p
        LEFT JOIN transactions t ON t.player_id = p.id
        WHERE p.is_archived = 0
        GROUP BY p.id
        ORDER BY (p.initial_balance + COALESCE(SUM(CASE WHEN t.transaction_type = 'CREDIT' THEN t.amount ELSE 0 END), 0)
            - COALESCE(SUM(CASE WHEN t.transaction_type = 'DEBIT' THEN t.amount ELSE 0 END), 0)) DESC,
            p.display_name COLLATE NOCASE ASC
        """
    )
    fun observeActivePlayerBalances(): Flow<List<PlayerBalanceSummaryRow>>

    @Query(
        """
        SELECT 
            p.id,
            p.username,
            p.display_name,
            p.initial_balance,
            p.created_at,
            p.is_archived,
            COALESCE(SUM(CASE WHEN t.transaction_type = 'CREDIT' THEN t.amount ELSE 0 END), 0) AS total_credits,
            COALESCE(SUM(CASE WHEN t.transaction_type = 'DEBIT' THEN t.amount ELSE 0 END), 0) AS total_debits
        FROM players p
        LEFT JOIN transactions t ON t.player_id = p.id
        GROUP BY p.id
        ORDER BY p.is_archived ASC, p.display_name COLLATE NOCASE ASC
        """
    )
    fun observeAllPlayerBalances(): Flow<List<PlayerBalanceSummaryRow>>

    @Query(
        """
        SELECT 
            p.id,
            p.username,
            p.display_name,
            p.initial_balance,
            p.created_at,
            p.is_archived,
            COALESCE(SUM(CASE WHEN t.transaction_type = 'CREDIT' THEN t.amount ELSE 0 END), 0) AS total_credits,
            COALESCE(SUM(CASE WHEN t.transaction_type = 'DEBIT' THEN t.amount ELSE 0 END), 0) AS total_debits
        FROM players p
        LEFT JOIN transactions t ON t.player_id = p.id
        WHERE p.id = :playerId
        GROUP BY p.id
        """
    )
    fun observePlayerBalanceById(playerId: Long): Flow<PlayerBalanceSummaryRow?>

    @Query(
        """
        SELECT 
            p.id,
            p.username,
            p.display_name,
            p.initial_balance,
            p.created_at,
            p.is_archived,
            COALESCE(SUM(CASE WHEN t.transaction_type = 'CREDIT' THEN t.amount ELSE 0 END), 0) AS total_credits,
            COALESCE(SUM(CASE WHEN t.transaction_type = 'DEBIT' THEN t.amount ELSE 0 END), 0) AS total_debits
        FROM players p
        LEFT JOIN transactions t ON t.player_id = p.id
        WHERE p.id = :playerId
        GROUP BY p.id
        """
    )
    suspend fun getPlayerBalanceById(playerId: Long): PlayerBalanceSummaryRow?

    @Query("SELECT * FROM players WHERE id = :playerId LIMIT 1")
    suspend fun getPlayerById(playerId: Long): PlayerEntity?

    @Query("SELECT * FROM players WHERE username = :username COLLATE NOCASE LIMIT 1")
    suspend fun getPlayerByUsername(username: String): PlayerEntity?

    @Query("SELECT * FROM players ORDER BY is_archived ASC, display_name COLLATE NOCASE ASC")
    fun observeAllPlayers(): Flow<List<PlayerEntity>>

    @Query("SELECT COUNT(*) FROM players WHERE is_archived = 0")
    fun observeActivePlayerCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM players WHERE is_archived = 1")
    fun observeArchivedPlayerCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPlayer(player: PlayerEntity): Long

    @Update
    suspend fun updatePlayer(player: PlayerEntity)

    @Query("UPDATE players SET is_archived = :archived WHERE id = :playerId")
    suspend fun setArchived(playerId: Long, archived: Boolean)

    @Query("DELETE FROM players")
    suspend fun deleteAllPlayers()
}
