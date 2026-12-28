package com.afrtzsrg.chipvaultx.domain.model

enum class TransactionType(val value: String, val label: String) {
    CREDIT("CREDIT", "Credit"),
    DEBIT("DEBIT", "Debit");

    companion object {
        fun fromValue(value: String): TransactionType {
            return entries.firstOrNull { it.value.equals(value, ignoreCase = true) } ?: CREDIT
        }
    }
}
