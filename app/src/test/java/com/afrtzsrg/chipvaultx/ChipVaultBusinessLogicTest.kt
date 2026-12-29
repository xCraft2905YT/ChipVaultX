package com.afrtzsrg.chipvaultx

import com.afrtzsrg.chipvaultx.data.repository.ChipVaultRepository
import com.afrtzsrg.chipvaultx.domain.model.AppResult
import com.afrtzsrg.chipvaultx.domain.model.DatabaseStats
import com.afrtzsrg.chipvaultx.domain.model.PlayerBalance
import com.afrtzsrg.chipvaultx.domain.model.TransactionRecord
import com.afrtzsrg.chipvaultx.domain.model.TransactionType
import com.afrtzsrg.chipvaultx.domain.usecase.ChipLedgerUseCases
import com.afrtzsrg.chipvaultx.domain.usecase.LeaderboardCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Verifies core ChipVaultX business logic, validation rules, ledger balance derivation,
 * competition ranking (including ties), and archiving behavior.
 */
class ChipVaultBusinessLogicTest {

    private lateinit var repository: FakeChipVaultRepository
    private lateinit var useCases: ChipLedgerUseCases

    @Before
    fun setup() {
        repository = FakeChipVaultRepository()
        useCases = ChipLedgerUseCases(repository)
    }

    @Test
    fun createPlayer_validInput_persistsWithInitialBalance() = runTest {
        val result = useCases.addPlayer("sal", "Sal", "15000")
        assertTrue(result is AppResult.Success)

        val active = repository.observeActivePlayerBalances().first()
        assertEquals(1, active.size)
        assertEquals("sal", active.first().username)
        assertEquals("Sal", active.first().displayName)
        assertEquals(15_000L, active.first().initialBalance)
        assertEquals(15_000L, active.first().currentBalance)
    }

    @Test
    fun createPlayer_emptyNameOrDuplicateUsername_isRejected() = runTest {
        val emptyResult = useCases.addPlayer("", "NoUser", "1000")
        assertTrue(emptyResult is AppResult.Error)

        val emptyDisplay = useCases.addPlayer("alex", "   ", "1000")
        assertTrue(emptyDisplay is AppResult.Error)

        val first = useCases.addPlayer("Sal", "Sal", "5000")
        assertTrue(first is AppResult.Success)

        val dup = useCases.addPlayer("sal", "Second Sal", "2000")
        assertTrue(dup is AppResult.Error)
    }

    @Test
    fun createPlayer_negativeInitialBalance_isRejected() = runTest {
        val result = useCases.addPlayer("neg", "Negative", "-500")
        assertTrue(result is AppResult.Error)
    }

    @Test
    fun addAndDeductChips_updatesDerivedBalanceAndRecordsLedger() = runTest {
        val playerId = (useCases.addPlayer("maya", "Maya Chen", "10000") as AppResult.Success).data

        val credit = useCases.addChips(playerId, "5000", "Table win")
        assertTrue(credit is AppResult.Success)

        val debit = useCases.deductChips(playerId, "2500", "Buy-in", availableBalance = 15_000L)
        assertTrue(debit is AppResult.Success)

        val player = repository.observePlayerBalance(playerId).first()!!
        assertEquals(10_000L, player.initialBalance)
        assertEquals(5_000L, player.totalCredits)
        assertEquals(2_500L, player.totalDebits)
        assertEquals(12_500L, player.currentBalance)

        val txs = repository.observeTransactionsForPlayer(playerId).first()
        assertEquals(2, txs.size)
        assertTrue(txs.any { it.type == TransactionType.CREDIT && it.amount == 5_000L })
        assertTrue(txs.any { it.type == TransactionType.DEBIT && it.amount == 2_500L })
    }

    @Test
    fun deductChips_exceedingAvailableBalance_createsNegativeDebtBalance() = runTest {
        val playerId = (useCases.addPlayer("devon", "Devon", "200") as AppResult.Success).data

        val overDebit = useCases.deductChips(playerId, "500", "Debt buy-in", availableBalance = 200L)
        assertTrue(overDebit is AppResult.Success)

        val player = repository.observePlayerBalance(playerId).first()!!
        assertEquals(200L, player.initialBalance)
        assertEquals(0L, player.totalCredits)
        assertEquals(500L, player.totalDebits)
        assertEquals(-300L, player.currentBalance)
        assertEquals(1, repository.observeTransactionsForPlayer(playerId).first().size)
    }

    @Test
    fun negativeBalance_edgeCases_exactZero_furtherDebit_andRecovery() = runTest {
        val playerId = (useCases.addPlayer("maya", "Maya", "500") as AppResult.Success).data

        // Deducting exactly current balance -> 0
        assertTrue(useCases.deductChips(playerId, "500", "Exact zero", availableBalance = 500L) is AppResult.Success)
        assertEquals(0L, repository.observePlayerBalance(playerId).first()!!.currentBalance)

        // Deducting when balance is already 0 -> -400
        assertTrue(useCases.deductChips(playerId, "400", "Zero to debt", availableBalance = 0L) is AppResult.Success)
        assertEquals(-400L, repository.observePlayerBalance(playerId).first()!!.currentBalance)

        // Deducting when balance is already negative -> -650
        assertTrue(useCases.deductChips(playerId, "250", "More debt", availableBalance = -400L) is AppResult.Success)
        assertEquals(-650L, repository.observePlayerBalance(playerId).first()!!.currentBalance)

        // Adding chips when negative (partial recovery) -> -150
        assertTrue(useCases.addChips(playerId, "500", "Partial repay") is AppResult.Success)
        assertEquals(-150L, repository.observePlayerBalance(playerId).first()!!.currentBalance)

        // Adding enough to reach exactly 0 -> 0
        assertTrue(useCases.addChips(playerId, "150", "Break even") is AppResult.Success)
        assertEquals(0L, repository.observePlayerBalance(playerId).first()!!.currentBalance)

        // Adding to bring back to positive -> +300
        assertTrue(useCases.addChips(playerId, "300", "Profit") is AppResult.Success)
        val finalState = repository.observePlayerBalance(playerId).first()!!
        assertEquals(300L, finalState.currentBalance)
        assertEquals(950L, finalState.totalCredits)
        assertEquals(1_150L, finalState.totalDebits)
    }

    @Test
    fun deductChips_underflow_isRejectedSafely() = runTest {
        val playerId = (useCases.addPlayer("edge", "Edge", "0") as AppResult.Success).data
        val underflow = useCases.deductChips(playerId, "10", "Underflow", availableBalance = Long.MIN_VALUE)
        assertTrue(underflow is AppResult.Error)
    }

    @Test
    fun recordTransaction_zeroNegativeOrInvalidAmounts_areRejected() = runTest {
        val playerId = (useCases.addPlayer("elena", "Elena", "5000") as AppResult.Success).data

        assertTrue(useCases.addChips(playerId, "0", "Zero") is AppResult.Error)
        assertTrue(useCases.addChips(playerId, "-100", "Negative") is AppResult.Error)
        assertTrue(useCases.addChips(playerId, "abc", "Invalid") is AppResult.Error)
        assertTrue(useCases.deductChips(playerId, "0", "Zero", 5_000L) is AppResult.Error)
        assertTrue(useCases.deductChips(playerId, "-50", "Neg", 5_000L) is AppResult.Error)
    }

    @Test
    fun leaderboard_sortsDescendingAndUsesCompetitionRankingForTies() {
        val players = listOf(
            PlayerBalance(1L, "p1", "Sal", 15_000L, 0L, 0L, 1L, false),
            PlayerBalance(2L, "p2", "Maya", 12_500L, 0L, 0L, 2L, false),
            PlayerBalance(3L, "p3", "Devon", 12_500L, 0L, 0L, 3L, false),
            PlayerBalance(4L, "p4", "Elena", 8_000L, 0L, 0L, 4L, false)
        )

        val ranked = LeaderboardCalculator.calculate(players)
        assertEquals(listOf(1, 2, 2, 4), ranked.map { it.rank })
        assertEquals(listOf("Sal", "Devon", "Maya", "Elena"), ranked.map { it.player.displayName })
    }

    @Test
    fun archivedPlayer_isExcludedFromLeaderboard_butHistoryRemainsAccessible() = runTest {
        val salId = (useCases.addPlayer("sal", "Sal", "15000") as AppResult.Success).data
        val alexId = (useCases.addPlayer("alex", "Alex", "20000") as AppResult.Success).data

        useCases.addChips(alexId, "1000", "Before archive")
        val archiveRes = repository.setPlayerArchived(alexId, archived = true)
        assertTrue(archiveRes is AppResult.Success)

        val activePlayers = repository.observeActivePlayerBalances().first()
        val leaderboard = LeaderboardCalculator.calculate(activePlayers)
        assertEquals(1, leaderboard.size)
        assertEquals(salId, leaderboard.first().player.id)
        assertEquals(1, leaderboard.first().rank)

        val allTx = repository.observeAllTransactions().first()
        assertEquals(1, allTx.size)
        assertEquals(alexId, allTx.first().playerId)
        assertTrue(allTx.first().playerIsArchived)
    }

    private class FakeChipVaultRepository : ChipVaultRepository {
        private var nextPlayerId = 1L
        private var nextTxId = 1L
        private var clock = 1_000L

        private data class StoredPlayer(
            val id: Long,
            val username: String,
            val displayName: String,
            val initialBalance: Long,
            val createdAt: Long,
            val isArchived: Boolean
        )

        private val playersFlow = MutableStateFlow<List<StoredPlayer>>(emptyList())
        private val txFlow = MutableStateFlow<List<TransactionRecord>>(emptyList())

        private fun computeBalance(player: StoredPlayer, txs: List<TransactionRecord>): PlayerBalance {
            val playerTxs = txs.filter { it.playerId == player.id }
            val credits = playerTxs.filter { it.type == TransactionType.CREDIT }.sumOf { it.amount }
            val debits = playerTxs.filter { it.type == TransactionType.DEBIT }.sumOf { it.amount }
            return PlayerBalance(
                id = player.id,
                username = player.username,
                displayName = player.displayName,
                initialBalance = player.initialBalance,
                totalCredits = credits,
                totalDebits = debits,
                createdAt = player.createdAt,
                isArchived = player.isArchived
            )
        }

        override fun observeActivePlayerBalances(): Flow<List<PlayerBalance>> =
            playersFlow.map { list -> list.filter { !it.isArchived }.map { computeBalance(it, txFlow.value) } }

        override fun observeAllPlayerBalances(): Flow<List<PlayerBalance>> =
            playersFlow.map { list -> list.map { computeBalance(it, txFlow.value) } }

        override fun observePlayerBalance(playerId: Long): Flow<PlayerBalance?> =
            playersFlow.map { list -> list.firstOrNull { it.id == playerId }?.let { computeBalance(it, txFlow.value) } }

        override fun observeAllTransactions(): Flow<List<TransactionRecord>> = txFlow

        override fun observeTransactionsForPlayer(playerId: Long): Flow<List<TransactionRecord>> =
            txFlow.map { list -> list.filter { it.playerId == playerId } }

        override fun observeRecentTransactions(limit: Int): Flow<List<TransactionRecord>> =
            txFlow.map { it.take(limit) }

        override fun observeDatabaseStats(): Flow<DatabaseStats> =
            playersFlow.map { list ->
                DatabaseStats(
                    activePlayerCount = list.count { !it.isArchived },
                    archivedPlayerCount = list.count { it.isArchived },
                    transactionCount = txFlow.value.size,
                    databaseName = "test.db"
                )
            }

        override suspend fun createPlayer(
            username: String,
            displayName: String,
            initialBalance: Long
        ): AppResult<Long> {
            val cleanUser = username.trim().lowercase()
            if (playersFlow.value.any { it.username.equals(cleanUser, ignoreCase = true) }) {
                return AppResult.Error("Duplicate username")
            }
            val id = nextPlayerId++
            playersFlow.value = playersFlow.value + StoredPlayer(
                id = id,
                username = cleanUser,
                displayName = displayName.trim(),
                initialBalance = initialBalance,
                createdAt = clock++,
                isArchived = false
            )
            return AppResult.Success(id)
        }

        override suspend fun updatePlayer(
            playerId: Long,
            username: String,
            displayName: String
        ): AppResult<Unit> {
            val cleanUser = username.trim().lowercase()
            if (playersFlow.value.any { it.id != playerId && it.username.equals(cleanUser, ignoreCase = true) }) {
                return AppResult.Error("Duplicate username")
            }
            playersFlow.value = playersFlow.value.map {
                if (it.id == playerId) it.copy(username = cleanUser, displayName = displayName.trim()) else it
            }
            return AppResult.Success(Unit)
        }

        override suspend fun setPlayerArchived(playerId: Long, archived: Boolean): AppResult<Unit> {
            playersFlow.value = playersFlow.value.map {
                if (it.id == playerId) it.copy(isArchived = archived) else it
            }
            txFlow.value = txFlow.value.map {
                if (it.playerId == playerId) it.copy(playerIsArchived = archived) else it
            }
            return AppResult.Success(Unit)
        }

        override suspend fun recordTransaction(
            playerId: Long,
            amount: Long,
            type: TransactionType,
            description: String,
            createdBy: String
        ): AppResult<Long> {
            val player = playersFlow.value.firstOrNull { it.id == playerId }
                ?: return AppResult.Error("Player not found")
            val id = nextTxId++
            txFlow.value = listOf(
                TransactionRecord(
                    id = id,
                    playerId = playerId,
                    playerUsername = player.username,
                    playerDisplayName = player.displayName,
                    playerIsArchived = player.isArchived,
                    amount = amount,
                    type = type,
                    description = description,
                    timestamp = clock++,
                    createdBy = createdBy
                )
            ) + txFlow.value
            return AppResult.Success(id)
        }

        override suspend fun seedDemoData(): AppResult<Unit> = AppResult.Success(Unit)

        override suspend fun clearAllData(): AppResult<Unit> {
            playersFlow.value = emptyList()
            txFlow.value = emptyList()
            return AppResult.Success(Unit)
        }
    }
}
