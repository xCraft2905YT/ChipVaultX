package com.afrtzsrg.chipvaultx.presentation.screens.transactions

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.afrtzsrg.chipvaultx.domain.model.TransactionType
import com.afrtzsrg.chipvaultx.presentation.components.EmptyStateCard
import com.afrtzsrg.chipvaultx.presentation.components.TransactionRowCard
import com.afrtzsrg.chipvaultx.presentation.components.VaultSearchBar
import com.afrtzsrg.chipvaultx.presentation.theme.DebitContainer
import com.afrtzsrg.chipvaultx.presentation.theme.DebitRed
import com.afrtzsrg.chipvaultx.presentation.theme.EmeraldContainer
import com.afrtzsrg.chipvaultx.presentation.theme.EmeraldLight
import com.afrtzsrg.chipvaultx.presentation.theme.EmeraldPrimary
import com.afrtzsrg.chipvaultx.presentation.theme.TextMuted
import com.afrtzsrg.chipvaultx.presentation.theme.TextPrimary
import com.afrtzsrg.chipvaultx.presentation.theme.TextSecondary
import com.afrtzsrg.chipvaultx.presentation.theme.VaultBorder
import com.afrtzsrg.chipvaultx.presentation.theme.VaultSurface
import com.afrtzsrg.chipvaultx.presentation.theme.VaultSurfaceElevated
import com.afrtzsrg.chipvaultx.viewmodel.TransactionsViewModel

@Composable
fun TransactionsScreen(
    viewModel: TransactionsViewModel,
    onPlayerClick: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var playerMenuExpanded by remember { mutableStateOf(false) }

    val selectedPlayer = state.availablePlayers.firstOrNull { it.id == state.selectedPlayerId }
    val hasActiveFilters = state.searchQuery.isNotBlank() ||
        state.selectedPlayerId != null ||
        state.selectedType != null

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Transactions",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${state.transactions.size} of ${state.totalTransactionCount} ledger entries",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }

                if (hasActiveFilters) {
                    TextButton(onClick = viewModel::clearFilters) {
                        Text("Reset", color = EmeraldLight)
                    }
                }
            }
        }

        item {
            VaultSearchBar(
                query = state.searchQuery,
                onQueryChange = viewModel::onSearchQueryChange,
                placeholder = "Search player or description"
            )
        }

        // Filter & sort row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = false,
                    onClick = viewModel::onToggleSortOrder,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.SwapVert,
                            contentDescription = "Sort order",
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(state.sortOrder.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = VaultSurface,
                        labelColor = TextPrimary,
                        iconColor = EmeraldLight
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = false,
                        borderColor = VaultBorder
                    )
                )

                Box {
                    FilterChip(
                        selected = selectedPlayer != null,
                        onClick = { playerMenuExpanded = true },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.FilterList,
                                contentDescription = "Filter by player",
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(selectedPlayer?.displayName ?: "All Players") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldContainer,
                            selectedLabelColor = EmeraldLight,
                            selectedLeadingIconColor = EmeraldLight,
                            containerColor = VaultSurface,
                            labelColor = TextSecondary,
                            iconColor = TextMuted
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedPlayer != null,
                            borderColor = VaultBorder,
                            selectedBorderColor = EmeraldPrimary.copy(alpha = 0.6f)
                        )
                    )
                    DropdownMenu(
                        expanded = playerMenuExpanded,
                        onDismissRequest = { playerMenuExpanded = false },
                        containerColor = VaultSurfaceElevated
                    ) {
                        DropdownMenuItem(
                            text = { Text("All Players", color = TextPrimary) },
                            onClick = {
                                viewModel.onSelectPlayer(null)
                                playerMenuExpanded = false
                            }
                        )
                        state.availablePlayers.forEach { player ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (player.isArchived) {
                                            "${player.displayName} (Archived)"
                                        } else {
                                            player.displayName
                                        },
                                        color = if (player.isArchived) TextSecondary else TextPrimary
                                    )
                                },
                                onClick = {
                                    viewModel.onSelectPlayer(player.id)
                                    playerMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                FilterChip(
                    selected = state.selectedType == TransactionType.CREDIT,
                    onClick = {
                        viewModel.onSelectType(
                            if (state.selectedType == TransactionType.CREDIT) null else TransactionType.CREDIT
                        )
                    },
                    label = { Text("Credits") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldContainer,
                        selectedLabelColor = EmeraldLight,
                        containerColor = VaultSurface,
                        labelColor = TextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = state.selectedType == TransactionType.CREDIT,
                        borderColor = VaultBorder,
                        selectedBorderColor = EmeraldPrimary.copy(alpha = 0.6f)
                    )
                )

                FilterChip(
                    selected = state.selectedType == TransactionType.DEBIT,
                    onClick = {
                        viewModel.onSelectType(
                            if (state.selectedType == TransactionType.DEBIT) null else TransactionType.DEBIT
                        )
                    },
                    label = { Text("Debits") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = DebitContainer,
                        selectedLabelColor = DebitRed,
                        containerColor = VaultSurface,
                        labelColor = TextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = state.selectedType == TransactionType.DEBIT,
                        borderColor = VaultBorder,
                        selectedBorderColor = DebitRed.copy(alpha = 0.6f)
                    )
                )

                Spacer(modifier = Modifier.width(4.dp))
            }
        }

        if (state.transactions.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                    title = if (hasActiveFilters) "No matching transactions" else "Transaction ledger is empty",
                    subtitle = if (hasActiveFilters) {
                        "Try clearing filters or searching with different keywords."
                    } else {
                        "All chip credits and debits recorded from player profiles will appear here in chronological order."
                    },
                    actionLabel = if (hasActiveFilters) "Clear Filters" else null,
                    onActionClick = if (hasActiveFilters) viewModel::clearFilters else null
                )
            }
        } else {
            items(
                items = state.transactions,
                key = { it.id }
            ) { tx ->
                TransactionRowCard(
                    transaction = tx,
                    showPlayerName = true,
                    onClick = { onPlayerClick(tx.playerId) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}
