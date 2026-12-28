package com.afrtzsrg.chipvaultx.data.remote

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings

/**
 * Centralized Cloud Firestore provider and collection registry.
 * Configures persistent local caching once so previously fetched public data
 * remains readable offline while balance writes still require backend confirmation.
 */
object FirestoreManager {
    const val COLLECTION_USERS = "users"
    const val COLLECTION_USER_PRIVATE = "userPrivate"
    const val COLLECTION_USERNAMES = "usernames"
    const val COLLECTION_TRANSACTIONS = "transactions"

    @Volatile
    private var configured = false

    fun getInstance(): FirebaseFirestore {
        val instance = FirebaseFirestore.getInstance()
        if (!configured) {
            synchronized(this) {
                if (!configured) {
                    val settings = FirebaseFirestoreSettings.Builder()
                        .setLocalCacheSettings(
                            PersistentCacheSettings.newBuilder().build()
                        )
                        .build()
                    runCatching {
                        instance.firestoreSettings = settings
                    }
                    configured = true
                }
            }
        }
        return instance
    }
}
