package com.afrtzsrg.chipvaultx.data.repository

import android.database.sqlite.SQLiteConstraintException
import androidx.room.withTransaction
import com.afrtzsrg.chipvaultx.data.local.ChipVaultDatabase
import com.afrtzsrg.chipvaultx.data.local.entity.PlayerEntity
import com.afrtzsrg.chipvaultx.data.local.entity.TransactionEntity
import com.afrtzsrg.chipvaultx.data.model.PlayerBalanceSummaryRow
import com.afrtzsrg.chipvaultx.data.model.TransactionWithPlayerRow
import com.afrtzsrg.chipvaultx.domain.model.AppResult
import com.afrtzsrg.chipvaultx.domain.model.DatabaseStats
import com.afrtzsrg.chipvaultx.domain.model.PlayerBalance
import com.afrtzsrg.chipvaultx.domain.model.TransactionRecord
import com.afrtzsrg.chipvaultx.domain.model.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class OfflineChipVaultRepository(
    private val database: ChipVaultDatabase,
    private val timeProvider: () -> Long = { System.currentTimeMillis() }
) : ChipVaultRepository {

    private val playerDao = database.playerDao()
    private val transactionDao = database.transactionDao()

    override fun observeActivePlayerBalances(): Flow<List<PlayerBalance>> =
        playerDao.observeActivePlayerBalances().map { rows -> rows.map { it.toDomain() } }

    override fun observeAllPlayerBalances(): Flow<List<PlayerBalance>> =
        playerDao.observeAllPlayerBalances().map { rows -> rows.map { it.toDomain() } }

    override fun observePlayerBalance(playerId: Long): Flow<PlayerBalance?> =
        playerDao.observePlayerBalanceById(playerId).map { it?.toDomain() }

    override fun observeAllTransactions(): Flow<List<TransactionRecord>> =
        transactionDao.observeAllTransactionsWithPlayer().map { rows -> rows.map { it.toDomain() } }

    override fun observeTransactionsForPlayer(playerId: Long): Flow<List<TransactionRecord>> =
        transactionDao.observeTransactionsForPlayer(playerId).map { rows -> rows.map { it.toDomain() } }

    override fun observeRecentTransactions(limit: Int): Flow<List<TransactionRecord>> =
        transactionDao.observeRecentTransactions(limit).map { rows -> rows.map { it.toDomain() } }

    override fun observeDatabaseStats(): Flow<DatabaseStats> = combine(
        playerDao.observeActivePlayerCount(),
        playerDao.observeArchivedPlayerCount(),
        transactionDao.observeTransactionCount()
    ) { active, archived, txCount ->
        DatabaseStats(
            activePlayerCount = active,
            archivedPlayerCount = archived,
            transactionCount = txCount,
            databaseName = ChipVaultDatabase.DATABASE_NAME
        )
    }

    override suspend fun createPlayer(
        username: String,
        displayName: String,
        initialBalance: Long
    ): AppResult<Long> {
        val cleanUsername = username.trim().lowercase()
        val cleanDisplayName = displayName.trim()

        if (cleanUsername.isEmpty()) {
            return AppResult.Error("Username cannot be empty.")
        }
        if (cleanDisplayName.isEmpty()) {
            return AppResult.Error("Display name cannot be empty.")
        }
        if (initialBalance < 0L) {
            return AppResult.Error("Initial balance cannot be negative.")
        }

        return try {
            val id = database.withTransaction {
                val existing = playerDao.getPlayerByUsername(cleanUsername)
                if (existing != null) {
                    throw IllegalStateException("Username '@$cleanUsername' is already taken.")
                }
                playerDao.insertPlayer(
                    PlayerEntity(
                        username = cleanUsername,
                        displayName = cleanDisplayName,
                        initialBalance = initialBalance,
                        createdAt = timeProvider(),
                        isArchived = false
                    )
                )
            }
            AppResult.Success(id)
        } catch (e: IllegalStateException) {
            AppResult.Error(e.message ?: "Unable to create player.")
        } catch (_: SQLiteConstraintException) {
            AppResult.Error("Username '@$cleanUsername' is already taken.")
        } catch (e: Exception) {
            AppResult.Error("Database error: ${e.localizedMessage ?: "Failed to create player."}")
        }
    }

    override suspend fun updatePlayer(
        playerId: Long,
        username: String,
        displayName: String
    ): AppResult<Unit> {
        val cleanUsername = username.trim().lowercase()
        val cleanDisplayName = displayName.trim()

        if (cleanUsername.isEmpty()) {
            return AppResult.Error("Username cannot be empty.")
        }
        if (cleanDisplayName.isEmpty()) {
            return AppResult.Error("Display name cannot be empty.")
        }

        return try {
            database.withTransaction {
                val current = playerDao.getPlayerById(playerId)
                    ?: throw IllegalStateException("Player record not found.")

                val duplicate = playerDao.getPlayerByUsername(cleanUsername)
                if (duplicate != null && duplicate.id != playerId) {
                    throw IllegalStateException("Username '@$cleanUsername' is already taken.")
                }

                playerDao.updatePlayer(
                    current.copy(
                        username = cleanUsername,
                        displayName = cleanDisplayName
                    )
                )
            }
            AppResult.Success(Unit)
        } catch (e: IllegalStateException) {
            AppResult.Error(e.message ?: "Unable to update player.")
        } catch (_: SQLiteConstraintException) {
            AppResult.Error("Username '@$cleanUsername' is already taken.")
        } catch (e: Exception) {
            AppResult.Error("Database error: ${e.localizedMessage ?: "Failed to update player."}")
        }
    }

    override suspend fun setPlayerArchived(playerId: Long, archived: Boolean): AppResult<Unit> {
        return try {
            database.withTransaction {
                playerDao.getPlayerById(playerId)
                    ?: throw IllegalStateException("Player record not found.")
                playerDao.setArchived(playerId, archived)
            }
            AppResult.Success(Unit)
        } catch (e: IllegalStateException) {
            AppResult.Error(e.message ?: "Unable to update player status.")
        } catch (e: Exception) {
            AppResult.Error("Database error: ${e.localizedMessage ?: "Failed to update player status."}")
        }
    }

    override suspend fun recordTransaction(
        playerId: Long,
        amount: Long,
        type: TransactionType,
        description: String,
        createdBy: String
    ): AppResult<Long> {
        if (amount <= 0L) {
            return AppResult.Error("Transaction amount must be greater than zero.")
        }

        val cleanDescription = description.trim().ifEmpty {
            when (type) {
                TransactionType.CREDIT -> "Chip credit"
                TransactionType.DEBIT -> "Chip debit"
            }
        }

        return try {
            val txId = database.withTransaction {
                val summary = playerDao.getPlayerBalanceById(playerId)
                    ?: throw IllegalStateException("Player record not found.")

                val currentBalance = summary.initialBalance + summary.totalCredits - summary.totalDebits

                try {
                    if (type == TransactionType.CREDIT) {
                        Math.addExact(currentBalance, amount)
                        Math.addExact(summary.totalCredits, amount)
                    } else {
                        Math.subtractExact(currentBalance, amount)
                        Math.addExact(summary.totalDebits, amount)
                    }
                } catch (_: ArithmeticException) {
                    throw IllegalStateException(
                        "Transaction amount exceeds supported chip range."
                    )
                }

                transactionDao.insertTransaction(
                    TransactionEntity(
                        playerId = playerId,
                        amount = amount,
                        transactionType = type.value,
                        description = cleanDescription,
                        timestamp = timeProvider(),
                        createdBy = createdBy.ifBlank { ChipVaultRepository.DEFAULT_ADMIN_NAME }
                    )
                )
            }
            AppResult.Success(txId)
        } catch (e: IllegalStateException) {
            AppResult.Error(e.message ?: "Transaction rejected.")
        } catch (e: Exception) {
            AppResult.Error("Database error: ${e.localizedMessage ?: "Transaction failed."}")
        }
    }

    override suspend fun seedDemoData(): AppResult<Unit> {
        return try {
            val now = timeProvider()
            val minute = 60_000L
            database.withTransaction {
                val demoPlayers = listOf(
                    Triple("sal", "Sal", 10_000L),
                    Triple("maya", "Maya Chen", 10_000L),
                    Triple("devon", "Devon Brooks", 7_500L),
                    Triple("elena", "Elena Park", 5_000L),
                    Triple("marcus", "Marcus Reid", 5_000L)
                )

                val ids = mutableMapOf<String, Long>()
                for ((index, spec) in demoPlayers.withIndex()) {
                    val (username, displayName, initial) = spec
                    val existing = playerDao.getPlayerByUsername(username)
                    val id = existing?.id ?: playerDao.insertPlayer(
                        PlayerEntity(
                            username = username,
                            displayName = displayName,
                            initialBalance = initial,
                            createdAt = now - (600L - index * 20L) * minute,
                            isArchived = false
                        )
                    )
                    ids[username] = id
                }

                val sampleTx = listOf(
                    Triple("sal", 5_000L to TransactionType.CREDIT, "Friday Hold'em table win" to (now - 180 * minute)),
                    Triple("maya", 3_500L to TransactionType.CREDIT, "Final table runner-up payout" to (now - 140 * minute)),
                    Triple("maya", 1_000L to TransactionType.DEBIT, "High-stakes side pot buy-in" to (now - 110 * minute)),
                    Triple("devon", 1_500L to TransactionType.CREDIT, "Rebuy bonus adjustment" to (now - 90 * minute)),
                    Triple("devon", 1_000L to TransactionType.DEBIT, "Session table buy-in" to (now - 75 * minute)),
                    Triple("elena", 1_200L to TransactionType.CREDIT, "Flush jackpot payout" to (now - 45 * minute)),
                    Triple("elena", 700L to TransactionType.DEBIT, "Ante settlement" to (now - 30 * minute)),
                    Triple("marcus", 500L to TransactionType.CREDIT, "Friendly bank top-up" to (now - 15 * minute))
                )

                for ((username, amountAndType, descAndTime) in sampleTx) {
                    val playerId = ids[username] ?: continue
                    val (amount, type) = amountAndType
                    val (description, timestamp) = descAndTime
                    transactionDao.insertTransaction(
                        TransactionEntity(
                            playerId = playerId,
                            amount = amount,
                            transactionType = type.value,
                            description = description,
                            timestamp = timestamp,
                            createdBy = ChipVaultRepository.DEFAULT_ADMIN_NAME
                        )
                    )
                }
            }
            AppResult.Success(Unit)
        } catch (e: Exception) {
            AppResult.Error("Failed to load demo data: ${e.localizedMessage ?: "Unknown error"}")
        }
    }

    override suspend fun clearAllData(): AppResult<Unit> {
        return try {
            database.withTransaction {
                transactionDao.deleteAllTransactions()
                playerDao.deleteAllPlayers()
            }
            AppResult.Success(Unit)
        } catch (e: Exception) {
            AppResult.Error("Failed to reset database: ${e.localizedMessage ?: "Unknown error"}")
        }
    }

    private fun PlayerBalanceSummaryRow.toDomain(): PlayerBalance = PlayerBalance(
        id = id,
        username = username,
        displayName = displayName,
        initialBalance = initialBalance,
        totalCredits = totalCredits,
        totalDebits = totalDebits,
        createdAt = createdAt,
        isArchived = isArchived
    )

    private fun TransactionWithPlayerRow.toDomain(): TransactionRecord = TransactionRecord(
        id = id,
        playerId = playerId,
        playerUsername = playerUsername,
        playerDisplayName = playerDisplayName,
        playerIsArchived = playerIsArchived,
        amount = amount,
        type = TransactionType.fromValue(transactionType),
        description = description,
        timestamp = timestamp,
        createdBy = createdBy
    )
}
