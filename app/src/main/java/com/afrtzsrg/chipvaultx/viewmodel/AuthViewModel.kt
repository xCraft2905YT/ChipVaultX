package com.afrtzsrg.chipvaultx.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.afrtzsrg.chipvaultx.data.repository.AuthRepository
import com.afrtzsrg.chipvaultx.domain.model.AppResult
import com.afrtzsrg.chipvaultx.domain.model.AuthState
import com.afrtzsrg.chipvaultx.domain.usecase.AuthValidation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthFormUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    val authState: StateFlow<AuthState> = authRepository.authState

    private val _formState = MutableStateFlow(AuthFormUiState())
    val formState: StateFlow<AuthFormUiState> = _formState.asStateFlow()

    fun clearError() {
        _formState.update { it.copy(errorMessage = null) }
    }

    fun login(email: String, password: String) {
        if (_formState.value.isLoading) return

        val emailError = AuthValidation.validateEmail(email)
        if (emailError != null) {
            _formState.update { it.copy(errorMessage = emailError) }
            return
        }
        if (password.isEmpty()) {
            _formState.update { it.copy(errorMessage = "Password is required.") }
            return
        }

        viewModelScope.launch {
            _formState.value = AuthFormUiState(isLoading = true, errorMessage = null)
            when (val result = authRepository.signInWithEmail(email, password)) {
                is AppResult.Success -> {
                    _formState.value = AuthFormUiState(isLoading = false, errorMessage = null)
                }
                is AppResult.Error -> {
                    _formState.value = AuthFormUiState(isLoading = false, errorMessage = result.message)
                }
            }
        }
    }

    fun register(
        username: String,
        email: String,
        password: String,
        confirmPassword: String
    ) {
        if (_formState.value.isLoading) return

        val validationError = AuthValidation.validateUsername(username)
            ?: AuthValidation.validateEmail(email)
            ?: AuthValidation.validatePassword(password)
            ?: AuthValidation.validateConfirmPassword(password, confirmPassword)

        if (validationError != null) {
            _formState.update { it.copy(errorMessage = validationError) }
            return
        }

        viewModelScope.launch {
            _formState.value = AuthFormUiState(isLoading = true, errorMessage = null)
            when (val result = authRepository.registerAccount(username, email, password)) {
                is AppResult.Success -> {
                    _formState.value = AuthFormUiState(isLoading = false, errorMessage = null)
                }
                is AppResult.Error -> {
                    _formState.value = AuthFormUiState(isLoading = false, errorMessage = result.message)
                }
            }
        }
    }

    fun refreshSession() {
        viewModelScope.launch {
            authRepository.refreshSession()
        }
    }

    fun signOut() {
        _formState.value = AuthFormUiState()
        authRepository.signOut()
    }
}
