package com.afrtzsrg.chipvaultx.data.repository

import com.afrtzsrg.chipvaultx.domain.model.AppResult
import com.afrtzsrg.chipvaultx.domain.model.AuthState
import com.afrtzsrg.chipvaultx.domain.model.AuthUserSession
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    val authState: StateFlow<AuthState>

    suspend fun signInWithEmail(
        email: String,
        password: String
    ): AppResult<AuthUserSession>

    suspend fun registerAccount(
        username: String,
        email: String,
        password: String
    ): AppResult<AuthUserSession>

    suspend fun refreshSession()

    fun signOut()
}
