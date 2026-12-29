package com.afrtzsrg.chipvaultx.domain.usecase

import com.afrtzsrg.chipvaultx.data.repository.ChipVaultRepository
import com.afrtzsrg.chipvaultx.domain.model.AppResult
import com.afrtzsrg.chipvaultx.domain.model.TransactionType

/**
 * Business logic and input validation for ledger operations.
 * Keeps validation rules cleanly separated from UI composables and easily unit-testable.
 */
class ChipLedgerUseCases(
    private val repository: ChipVaultRepository
) {
    suspend fun addPlayer(
        usernameRaw: String,
        displayNameRaw: String,
        initialBalanceRaw: String
    ): AppResult<Long> {
        val username = usernameRaw.trim()
        val displayName = displayNameRaw.trim()

        val usernameError = validateUsername(username)
        if (usernameError != null) return AppResult.Error(usernameError)

        if (displayName.isEmpty()) {
            return AppResult.Error("Display name is required.")
        }

        val initialBalance = if (initialBalanceRaw.isBlank()) {
            0L
        } else {
            FormatUtils.parseChipAmount(initialBalanceRaw)
                ?: return AppResult.Error("Enter a valid numeric initial balance.")
        }

        if (initialBalance < 0L) {
            return AppResult.Error("Initial balance cannot be negative.")
        }

        return repository.createPlayer(
            username = username,
            displayName = displayName,
            initialBalance = initialBalance
        )
    }

    suspend fun editPlayer(
        playerId: Long,
        usernameRaw: String,
        displayNameRaw: String
    ): AppResult<Unit> {
        val username = usernameRaw.trim()
        val displayName = displayNameRaw.trim()

        val usernameError = validateUsername(username)
        if (usernameError != null) return AppResult.Error(usernameError)

        if (displayName.isEmpty()) {
            return AppResult.Error("Display name is required.")
        }

        return repository.updatePlayer(
            playerId = playerId,
            username = username,
            displayName = displayName
        )
    }

    suspend fun addChips(
        playerId: Long,
        amountRaw: String,
        descriptionRaw: String
    ): AppResult<Long> {
        val amount = FormatUtils.parseChipAmount(amountRaw)
            ?: return AppResult.Error("Enter a valid numeric chip amount.")

        if (amount <= 0L) {
            return AppResult.Error("Amount must be greater than zero.")
        }

        return repository.recordTransaction(
            playerId = playerId,
            amount = amount,
            type = TransactionType.CREDIT,
            description = descriptionRaw.trim()
        )
    }

    suspend fun deductChips(
        playerId: Long,
        amountRaw: String,
        descriptionRaw: String,
        availableBalance: Long
    ): AppResult<Long> {
        val amount = FormatUtils.parseChipAmount(amountRaw)
            ?: return AppResult.Error("Enter a valid numeric chip amount.")

        if (amount <= 0L) {
            return AppResult.Error("Amount must be greater than zero.")
        }

        try {
            Math.subtractExact(availableBalance, amount)
        } catch (_: ArithmeticException) {
            return AppResult.Error("Transaction amount exceeds supported chip range.")
        }

        return repository.recordTransaction(
            playerId = playerId,
            amount = amount,
            type = TransactionType.DEBIT,
            description = descriptionRaw.trim()
        )
    }

    private fun validateUsername(username: String): String? {
        if (username.isEmpty()) return "Username is required."
        if (username.length < 2) return "Username must be at least 2 characters."
        if (!USERNAME_REGEX.matches(username)) {
            return "Username can only contain letters, numbers, underscores, and dots."
        }
        return null
    }

    companion object {
        private val USERNAME_REGEX = Regex("^[a-zA-Z0-9._]+$")
    }
}
