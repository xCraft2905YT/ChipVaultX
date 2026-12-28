package com.afrtzsrg.chipvaultx

import android.app.Application
import com.afrtzsrg.chipvaultx.data.local.ChipVaultDatabase
import com.afrtzsrg.chipvaultx.data.remote.FirestoreManager
import com.afrtzsrg.chipvaultx.data.repository.AuthRepository
import com.afrtzsrg.chipvaultx.data.repository.ChipVaultRepository
import com.afrtzsrg.chipvaultx.data.repository.CloudChipVaultRepository
import com.afrtzsrg.chipvaultx.data.repository.FirebaseAuthRepository
import com.afrtzsrg.chipvaultx.data.repository.FirestoreChipVaultRepository
import com.afrtzsrg.chipvaultx.data.repository.OfflineChipVaultRepository
import com.afrtzsrg.chipvaultx.domain.usecase.ChipLedgerUseCases
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class AppContainer(application: Application) {
    // Phase 1 local Room database preserved for future offline caching / optional migration
    val database: ChipVaultDatabase by lazy {
        ChipVaultDatabase.getInstance(application)
    }

    val repository: ChipVaultRepository by lazy {
        OfflineChipVaultRepository(database)
    }

    val ledgerUseCases: ChipLedgerUseCases by lazy {
        ChipLedgerUseCases(repository)
    }

    // Phase 2 Firebase cloud services (Spark Plan compatible: Auth + Firestore transactions)
    val firebaseAuth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    val firestore: FirebaseFirestore by lazy { FirestoreManager.getInstance() }

    val cloudRepository: CloudChipVaultRepository by lazy {
        FirestoreChipVaultRepository(firestore, firebaseAuth)
    }

    val authRepository: AuthRepository by lazy {
        FirebaseAuthRepository(
            auth = firebaseAuth,
            firestore = firestore,
            onBeforeSignOut = { cloudRepository.stopAllListeners() }
        )
    }
}

class ChipVaultApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
