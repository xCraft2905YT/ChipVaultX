package com.afrtzsrg.chipvaultx.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.afrtzsrg.chipvaultx.domain.model.AppResult
import com.afrtzsrg.chipvaultx.domain.model.TransactionType
import com.afrtzsrg.chipvaultx.domain.usecase.FormatUtils
import com.afrtzsrg.chipvaultx.presentation.theme.DebitBorder
import com.afrtzsrg.chipvaultx.presentation.theme.DebitContainer
import com.afrtzsrg.chipvaultx.presentation.theme.DebitRed
import com.afrtzsrg.chipvaultx.presentation.theme.EmeraldBorder
import com.afrtzsrg.chipvaultx.presentation.theme.EmeraldContainer
import com.afrtzsrg.chipvaultx.presentation.theme.EmeraldLight
import com.afrtzsrg.chipvaultx.presentation.theme.EmeraldPrimary
import com.afrtzsrg.chipvaultx.presentation.theme.TextMuted
import com.afrtzsrg.chipvaultx.presentation.theme.TextPrimary
import com.afrtzsrg.chipvaultx.presentation.theme.TextSecondary
import com.afrtzsrg.chipvaultx.presentation.theme.VaultBorder
import com.afrtzsrg.chipvaultx.presentation.theme.VaultSurface
import com.afrtzsrg.chipvaultx.presentation.theme.VaultSurfaceElevated

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChipTransactionDialog(
    playerName: String,
    availableBalance: Long,
    type: TransactionType,
    onDismiss: () -> Unit,
    onSubmit: (amountRaw: String, descriptionRaw: String, onResult: (AppResult<Long>) -> Unit) -> Unit
) {
    val isCredit = type == TransactionType.CREDIT
    val accent = if (isCredit) EmeraldPrimary else DebitRed
    val accentText = if (isCredit) EmeraldLight else DebitRed
    val containerTint = if (isCredit) EmeraldContainer else DebitContainer
    val borderTint = if (isCredit) EmeraldBorder else DebitBorder

    var amountText by remember { mutableStateOf("") }
    var descriptionText by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isConfirmStep by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }

    val quickAmounts = listOf(500L, 1_000L, 2_500L, 5_000L)

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        containerColor = VaultSurfaceElevated,
        shape = RoundedCornerShape(20.dp),
        title = {
            Column {
                Text(
                    text = if (isConfirmStep) {
                        if (isCredit) "Confirm Chip Credit" else "Confirm Chip Debit"
                    } else {
                        if (isCredit) "Add Chips" else "Deduct Chips"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = playerName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        },
        text = {
            if (!isConfirmStep) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = containerTint,
                        border = BorderStroke(1.dp, borderTint),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Current Balance",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            Text(
                                text = "${FormatUtils.formatBalance(availableBalance)} chips",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (availableBalance < 0L) DebitRed else TextPrimary
                            )
                        }
                    }

                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { input ->
                            amountText = input.filter { it.isDigit() || it == ',' }
                            errorMessage = null
                        },
                        label = { Text("Chip Amount") },
                        placeholder = { Text("e.g., 1000") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent,
                            unfocusedBorderColor = VaultBorder,
                            focusedLabelColor = accentText,
                            unfocusedLabelColor = TextMuted,
                            focusedContainerColor = VaultSurface,
                            unfocusedContainerColor = VaultSurface,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = accent
                        )
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickAmounts.forEach { preset ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(VaultSurface)
                                    .clickable {
                                        amountText = preset.toString()
                                        errorMessage = null
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "${if (isCredit) "+" else "−"}${FormatUtils.formatChips(preset)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accentText
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = descriptionText,
                        onValueChange = {
                            descriptionText = it
                            errorMessage = null
                        },
                        label = { Text("Description") },
                        placeholder = {
                            Text(
                                if (isCredit) "e.g., Friday table win" else "e.g., Table buy-in"
                            )
                        },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent,
                            unfocusedBorderColor = VaultBorder,
                            focusedLabelColor = accentText,
                            unfocusedLabelColor = TextMuted,
                            focusedContainerColor = VaultSurface,
                            unfocusedContainerColor = VaultSurface,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = accent
                        )
                    )

                    if (errorMessage != null) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = DebitRed
                        )
                    }
                }
            } else {
                val parsedAmount = FormatUtils.parseChipAmount(amountText) ?: 0L
                val projectedBalance = try {
                    if (isCredit) {
                        Math.addExact(availableBalance, parsedAmount)
                    } else {
                        Math.subtractExact(availableBalance, parsedAmount)
                    }
                } catch (_: ArithmeticException) {
                    null
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Please verify this ledger entry. Transactions cannot be edited or deleted once recorded.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = VaultSurface,
                        border = BorderStroke(1.dp, VaultBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SummaryRow("Type", type.value, accentText)
                            SummaryRow(
                                "Amount",
                                FormatUtils.formatSignedChips(parsedAmount, isCredit),
                                accentText
                            )
                            SummaryRow(
                                "New Balance",
                                if (projectedBalance != null) {
                                    "${FormatUtils.formatBalance(projectedBalance)} chips"
                                } else {
                                    "Out of range"
                                },
                                if (projectedBalance != null && projectedBalance < 0L) DebitRed else TextPrimary
                            )
                            SummaryRow(
                                "Note",
                                descriptionText.trim().ifEmpty {
                                    if (isCredit) "Chip credit" else "Chip debit"
                                },
                                TextSecondary
                            )
                        }
                    }

                    if (errorMessage != null) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = DebitRed
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (!isConfirmStep) {
                Button(
                    onClick = {
                        val parsed = FormatUtils.parseChipAmount(amountText)
                        when {
                            parsed == null -> errorMessage = "Enter a valid numeric chip amount."
                            parsed <= 0L -> errorMessage = "Amount must be greater than zero."
                            isCredit && availableBalance > Long.MAX_VALUE - parsed -> {
                                errorMessage = "Amount exceeds maximum supported chip balance."
                            }
                            !isCredit && availableBalance < Long.MIN_VALUE + parsed -> {
                                errorMessage = "Amount exceeds supported negative chip range."
                            }
                            else -> {
                                errorMessage = null
                                isConfirmStep = true
                            }
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = if (isCredit) Color(0xFF04261B) else TextPrimary
                    )
                ) {
                    Text(text = "Review", style = MaterialTheme.typography.labelLarge)
                }
            } else {
                Button(
                    enabled = !isSubmitting,
                    onClick = {
                        isSubmitting = true
                        errorMessage = null
                        onSubmit(amountText, descriptionText) { result ->
                            isSubmitting = false
                            when (result) {
                                is AppResult.Success -> onDismiss()
                                is AppResult.Error -> {
                                    errorMessage = result.message
                                }
                            }
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = if (isCredit) Color(0xFF04261B) else TextPrimary
                    )
                ) {
                    Text(
                        text = if (isSubmitting) "Saving..." else "Confirm",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isSubmitting,
                onClick = {
                    if (isConfirmStep) {
                        isConfirmStep = false
                        errorMessage = null
                    } else {
                        onDismiss()
                    }
                }
            ) {
                Text(
                    text = if (isConfirmStep) "Back" else "Cancel",
                    color = TextSecondary
                )
            }
        }
    )
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    valueColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = valueColor
        )
    }
}
