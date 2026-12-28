package com.afrtzsrg.chipvaultx.data.repository

import com.afrtzsrg.chipvaultx.data.remote.FirestoreManager
import com.afrtzsrg.chipvaultx.domain.model.AppResult
import com.afrtzsrg.chipvaultx.domain.model.CloudTransactionRecord
import com.afrtzsrg.chipvaultx.domain.model.CloudUserProfile
import com.afrtzsrg.chipvaultx.domain.model.DEFAULT_PLAYER_ROLE
import com.afrtzsrg.chipvaultx.domain.model.TransactionType
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Equal-player Cloud Firestore implementation (Firebase Spark Plan compatible).
 * All authenticated users have the `player` role and may modify ONLY their own
 * chip balance using atomic [FirebaseFirestore.runTransaction] operations.
 *
 * Tracks all active [ListenerRegistration] instances so they can be synchronously
 * removed before [FirebaseAuth.signOut] and automatically cleaned up when the
 * authentication state becomes null.
 */
class FirestoreChipVaultRepository(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) : CloudChipVaultRepository {

    private class ActiveListenerHandle(
        val registration: ListenerRegistration,
        val onCancel: () -> Unit
    )

    private val lock = Any()
    private val activeListeners = mutableSetOf<ActiveListenerHandle>()

    private val authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        if (firebaseAuth.currentUser == null) {
            stopAllListeners()
        }
    }

    init {
        auth.addAuthStateListener(authStateListener)
    }

    override fun stopAllListeners() {
        val toStop: List<ActiveListenerHandle> = synchronized(lock) {
            if (activeListeners.isEmpty()) return
            val snapshot = activeListeners.toList()
            activeListeners.clear()
            snapshot
        }

        for (handle in toStop) {
            handle.registration.remove()
            handle.onCancel()
        }
    }

    private fun registerHandle(handle: ActiveListenerHandle) {
        // Re-check auth state while holding the lock to close any race with signOut().
        val shouldRemoveImmediately = synchronized(lock) {
            if (auth.currentUser == null) {
                true
            } else {
                activeListeners.add(handle)
                false
            }
        }
        if (shouldRemoveImmediately) {
            handle.registration.remove()
            handle.onCancel()
        }
    }

    private fun unregisterHandle(handle: ActiveListenerHandle) {
        val removed = synchronized(lock) { activeListeners.remove(handle) }
        if (removed) {
            handle.registration.remove()
        }
    }

    override fun observeAllUsers(): Flow<List<CloudUserProfile>> = callbackFlow {
        if (auth.currentUser == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val registration = firestore.collection(FirestoreManager.COLLECTION_USERS)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    if (auth.currentUser == null) {
                        trySend(emptyList())
                        close()
                    }
                    return@addSnapshotListener
                }
                val users = snapshot?.documents
                    ?.mapNotNull { it.toUserProfile() }
                    ?: emptyList()
                trySend(users)
            }

        val handle = ActiveListenerHandle(
            registration = registration,
            onCancel = {
                trySend(emptyList())
                close()
            }
        )
        registerHandle(handle)

        awaitClose { unregisterHandle(handle) }
    }

    override fun observeUser(uid: String): Flow<CloudUserProfile?> = callbackFlow {
        if (auth.currentUser == null) {
            trySend(null)
            close()
            return@callbackFlow
        }

        val registration = firestore.collection(FirestoreManager.COLLECTION_USERS)
            .document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    if (auth.currentUser == null) {
                        trySend(null)
                        close()
                    }
                    return@addSnapshotListener
                }
                if (snapshot == null || !snapshot.exists()) {
                    trySend(null)
                    return@addSnapshotListener
                }
                trySend(snapshot.toUserProfile())
            }

        val handle = ActiveListenerHandle(
            registration = registration,
            onCancel = {
                trySend(null)
                close()
            }
        )
        registerHandle(handle)

        awaitClose { unregisterHandle(handle) }
    }

    override fun observeAllTransactions(): Flow<List<CloudTransactionRecord>> = callbackFlow {
        if (auth.currentUser == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val registration = firestore.collection(FirestoreManager.COLLECTION_TRANSACTIONS)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    if (auth.currentUser == null) {
                        trySend(emptyList())
                        close()
                    }
                    return@addSnapshotListener
                }
                val records = snapshot?.documents
                    ?.mapNotNull { it.toTransactionRecord() }
                    ?: emptyList()
                trySend(records)
            }

        val handle = ActiveListenerHandle(
            registration = registration,
            onCancel = {
                trySend(emptyList())
                close()
            }
        )
        registerHandle(handle)

        awaitClose { unregisterHandle(handle) }
    }

    override fun observeTransactionsForUser(uid: String): Flow<List<CloudTransactionRecord>> =
        observeAllTransactions().map { list -> list.filter { it.playerId == uid } }

    override suspend fun refreshAll(): AppResult<Unit> {
        if (auth.currentUser == null) {
            return AppResult.Error("Your session has expired. Please sign in again.")
        }
        return try {
            firestore.collection(FirestoreManager.COLLECTION_USERS).get().await()
            firestore.collection(FirestoreManager.COLLECTION_TRANSACTIONS)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .get()
                .await()
            AppResult.Success(Unit)
        } catch (e: FirebaseFirestoreException) {
            AppResult.Error(mapFirestoreError(e))
        } catch (e: Exception) {
            AppResult.Error(e.localizedMessage ?: "Failed to refresh cloud data.")
        }
    }

    /**
     * Atomically reads the currently authenticated player's `users/{uid}` document,
     * validates active status and balance, updates `balance` + `totalCredits`/`totalDebits`,
     * and inserts the matching immutable record into `transactions/{transactionId}`.
     *
     * Never accepts a target UID from the UI layer.
     */
    override suspend fun processOwnTransaction(
        amount: Long,
        type: TransactionType,
        description: String
    ): AppResult<String> {
        val currentUser = auth.currentUser
            ?: return AppResult.Error("Your session has expired. Please sign in again.")

        if (amount <= 0L) {
            return AppResult.Error("Transaction amount must be greater than zero.")
        }

        val currentUid = currentUser.uid
        val cleanDescription = description.trim().ifEmpty {
            if (type == TransactionType.CREDIT) "Chip credit" else "Chip debit"
        }.take(200)

        val userRef = firestore.collection(FirestoreManager.COLLECTION_USERS).document(currentUid)
        val txRef = firestore.collection(FirestoreManager.COLLECTION_TRANSACTIONS).document()

        return try {
            val createdTxId = firestore.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                if (!userSnap.exists()) {
                    throw TransactionValidationException("Player profile not found.")
                }

                val isArchived = userSnap.getBoolean("isArchived") ?: false
                val isActive = userSnap.getBoolean("isActive") ?: !isArchived
                if (isArchived || !isActive) {
                    throw TransactionValidationException(
                        "Inactive or archived players cannot perform chip transactions."
                    )
                }

                val username = userSnap.getString("username") ?: "Player"
                val currentBalance = userSnap.getLong("balance") ?: 0L
                val totalCredits = userSnap.getLong("totalCredits") ?: 0L
                val totalDebits = userSnap.getLong("totalDebits") ?: 0L

                val newBalance: Long
                val newTotalCredits: Long
                val newTotalDebits: Long

                if (type == TransactionType.CREDIT) {
                    if (currentBalance > Long.MAX_VALUE - amount || totalCredits > Long.MAX_VALUE - amount) {
                        throw TransactionValidationException(
                            "Transaction amount exceeds maximum supported chip balance."
                        )
                    }
                    newBalance = currentBalance + amount
                    newTotalCredits = totalCredits + amount
                    newTotalDebits = totalDebits
                } else {
                    if (amount > currentBalance) {
                        throw TransactionValidationException(
                            "Insufficient balance. Available: $currentBalance chips."
                        )
                    }
                    if (totalDebits > Long.MAX_VALUE - amount) {
                        throw TransactionValidationException(
                            "Transaction amount exceeds maximum supported debit total."
                        )
                    }
                    newBalance = currentBalance - amount
                    newTotalCredits = totalCredits
                    newTotalDebits = totalDebits + amount
                }

                tx.update(
                    userRef,
                    mapOf(
                        "balance" to newBalance,
                        "totalCredits" to newTotalCredits,
                        "totalDebits" to newTotalDebits
                    )
                )

                tx.set(
                    txRef,
                    mapOf(
                        "transactionId" to txRef.id,
                        "playerId" to currentUid,
                        "playerUsername" to username,
                        "amount" to amount,
                        "type" to type.value,
                        "description" to cleanDescription,
                        "timestamp" to FieldValue.serverTimestamp(),
                        "createdBy" to currentUid,
                        "status" to STATUS_COMPLETED,
                        "transactionStatus" to STATUS_COMPLETED
                    )
                )

                txRef.id
            }.await()

            AppResult.Success(createdTxId)
        } catch (e: TransactionValidationException) {
            AppResult.Error(e.message ?: "Transaction rejected.")
        } catch (e: FirebaseFirestoreException) {
            AppResult.Error(mapFirestoreError(e))
        } catch (e: Exception) {
            val rootMessage = e.cause?.takeIf { it is TransactionValidationException }?.message
            AppResult.Error(rootMessage ?: e.localizedMessage ?: "Firestore transaction failed.")
        }
    }

    private fun DocumentSnapshot.toUserProfile(): CloudUserProfile? {
        val username = getString("username") ?: return null
        val isArchived = getBoolean("isArchived") ?: false
        val isActive = getBoolean("isActive") ?: !isArchived
        val createdAtMillis = getTimestamp("createdAt")?.toDate()?.time
            ?: getLong("createdAt")
            ?: 0L
        return CloudUserProfile(
            uid = getString("uid") ?: id,
            username = username,
            usernameLowercase = getString("usernameLowercase") ?: username.lowercase(),
            role = DEFAULT_PLAYER_ROLE,
            balance = getLong("balance") ?: 0L,
            initialBalance = getLong("initialBalance") ?: 0L,
            totalCredits = getLong("totalCredits") ?: 0L,
            totalDebits = getLong("totalDebits") ?: 0L,
            createdAtMillis = createdAtMillis,
            isActive = isActive,
            isArchived = isArchived
        )
    }

    private fun DocumentSnapshot.toTransactionRecord(): CloudTransactionRecord? {
        val playerId = getString("playerId") ?: return null
        val playerUsername = getString("playerUsername") ?: "Unknown"
        val timestampMillis = getTimestamp("timestamp")?.toDate()?.time
            ?: getLong("timestamp")
            ?: 0L
        val status = getString("status")
            ?: getString("transactionStatus")
            ?: STATUS_COMPLETED
        return CloudTransactionRecord(
            id = getString("transactionId") ?: id,
            playerId = playerId,
            playerUsername = playerUsername,
            amount = getLong("amount") ?: 0L,
            type = TransactionType.fromValue(getString("type") ?: TransactionType.CREDIT.value),
            description = getString("description") ?: "",
            timestampMillis = timestampMillis,
            createdBy = getString("createdBy") ?: "System",
            transactionStatus = status
        )
    }

    private fun mapFirestoreError(e: FirebaseFirestoreException): String = when (e.code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "Permission denied. You can only modify your own chip balance."
        FirebaseFirestoreException.Code.UNAVAILABLE ->
            "Network unavailable. Check your internet connection and try again."
        FirebaseFirestoreException.Code.ABORTED ->
            "Transaction conflict. Please try again."
        FirebaseFirestoreException.Code.FAILED_PRECONDITION ->
            e.message ?: "Transaction rejected due to invalid account state."
        FirebaseFirestoreException.Code.NOT_FOUND ->
            "Player record not found."
        else -> e.localizedMessage ?: "Firestore error."
    }

    private class TransactionValidationException(message: String) : IllegalStateException(message)

    companion object {
        private const val STATUS_COMPLETED = "COMPLETED"
    }
}
