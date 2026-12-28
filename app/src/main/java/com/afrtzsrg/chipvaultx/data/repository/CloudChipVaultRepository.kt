package com.afrtzsrg.chipvaultx.data.repository

import com.afrtzsrg.chipvaultx.domain.model.AppResult
import com.afrtzsrg.chipvaultx.domain.model.CloudTransactionRecord
import com.afrtzsrg.chipvaultx.domain.model.CloudUserProfile
import com.afrtzsrg.chipvaultx.domain.model.TransactionType
import kotlinx.coroutines.flow.Flow

/**
 * Equal-player Cloud Firestore repository abstraction (Firebase Spark Plan compatible).
 * Every authenticated player can read shared public data and modify only their own balance
 * via atomic `FirebaseFirestore.runTransaction` operations.
 */
interface CloudChipVaultRepository {
    fun observeAllUsers(): Flow<List<CloudUserProfile>>
    fun observeUser(uid: String): Flow<CloudUserProfile?>
    fun observeAllTransactions(): Flow<List<CloudTransactionRecord>>
    fun observeTransactionsForUser(uid: String): Flow<List<CloudTransactionRecord>>

    /**
     * Synchronously removes all active Firestore snapshot listeners, clears listener
     * references, and closes active Flows. Must be called before `FirebaseAuth.signOut()`.
     */
    fun stopAllListeners()

    /**
     * Explicit one-shot refresh for manual pull-to-refresh or post-operation sync.
     */
    suspend fun refreshAll(): AppResult<Unit>

    /**
     * Executes an atomic CREDIT or DEBIT for the currently authenticated player's own account.
     * The target UID is always derived from Firebase Authentication — never supplied by the UI.
     */
    suspend fun processOwnTransaction(
        amount: Long,
        type: TransactionType,
        description: String
    ): AppResult<String>
}
