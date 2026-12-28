package com.afrtzsrg.chipvaultx.domain.usecase

/**
 * Shared validation rules for Firebase Email/Password authentication and unique usernames.
 */
object AuthValidation {
    private val USERNAME_REGEX = Regex("^[a-zA-Z0-9._]{3,20}$")
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val RESERVED_USERNAMES = setOf("system", "chipvaultx")

    fun validateUsername(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return "Username is required."
        if (trimmed.length < 3) return "Username must be at least 3 characters."
        if (trimmed.length > 20) return "Username must be at most 20 characters."
        if (!USERNAME_REGEX.matches(trimmed)) {
            return "Username can only contain letters, numbers, dots, and underscores."
        }
        if (trimmed.lowercase() in RESERVED_USERNAMES) {
            return "This username is reserved and cannot be registered."
        }
        return null
    }

    fun validateEmail(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return "Email address is required."
        if (!EMAIL_REGEX.matches(trimmed)) return "Enter a valid email address."
        return null
    }

    fun validatePassword(password: String): String? {
        if (password.isEmpty()) return "Password is required."
        if (password.length < 6) return "Password must be at least 6 characters."
        return null
    }

    fun validateConfirmPassword(password: String, confirm: String): String? {
        if (confirm.isEmpty()) return "Please confirm your password."
        if (password != confirm) return "Passwords do not match."
        return null
    }
}
