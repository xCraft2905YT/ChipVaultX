package com.afrtzsrg.chipvaultx.domain.usecase

import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object FormatUtils {
    private val numberFormat: NumberFormat
        get() = NumberFormat.getIntegerInstance(Locale.US)

    private val dateTimeFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("MMM dd, yyyy • HH:mm", Locale.US)

    private val shortDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("MMM dd • HH:mm", Locale.US)

    fun formatChips(amount: Long): String {
        return numberFormat.format(amount)
    }

    /**
     * Formats a player balance showing explicit '+' for positive values, '0' for zero,
     * and '-' for negative debt values (e.g., "+1,500", "0", "-300").
     */
    fun formatBalance(amount: Long): String {
        return when {
            amount > 0L -> "+${formatChips(amount)}"
            else -> formatChips(amount)
        }
    }

    fun formatSignedChips(amount: Long, isCredit: Boolean): String {
        val sign = if (isCredit) "+" else "−"
        return "$sign${formatChips(amount)}"
    }

    fun formatTimestamp(epochMillis: Long): String {
        val instant = Instant.ofEpochMilli(epochMillis)
        return dateTimeFormatter.format(instant.atZone(ZoneId.systemDefault()))
    }

    fun formatShortTimestamp(epochMillis: Long): String {
        val instant = Instant.ofEpochMilli(epochMillis)
        return shortDateFormatter.format(instant.atZone(ZoneId.systemDefault()))
    }

    fun parseChipAmount(raw: String): Long? {
        val cleaned = raw.trim().replace(",", "").replace(" ", "")
        if (cleaned.isEmpty()) return null
        return cleaned.toLongOrNull()
    }
}
