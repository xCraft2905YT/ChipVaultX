package com.afrtzsrg.chipvaultx.presentation.screens.cloud

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.afrtzsrg.chipvaultx.domain.usecase.FormatUtils
import com.afrtzsrg.chipvaultx.presentation.components.EmptyStateCard
import com.afrtzsrg.chipvaultx.presentation.components.RankBadge
import com.afrtzsrg.chipvaultx.presentation.components.StatusPill
import com.afrtzsrg.chipvaultx.presentation.components.VaultCard
import com.afrtzsrg.chipvaultx.presentation.components.VaultSearchBar
import com.afrtzsrg.chipvaultx.presentation.theme.DebitRed
import com.afrtzsrg.chipvaultx.presentation.theme.EmeraldContainer
import com.afrtzsrg.chipvaultx.presentation.theme.EmeraldLight
import com.afrtzsrg.chipvaultx.presentation.theme.EmeraldPrimary
import com.afrtzsrg.chipvaultx.presentation.theme.SlateBadge
import com.afrtzsrg.chipvaultx.presentation.theme.TextMuted
import com.afrtzsrg.chipvaultx.presentation.theme.TextPrimary
import com.afrtzsrg.chipvaultx.presentation.theme.TextSecondary
import com.afrtzsrg.chipvaultx.presentation.theme.VaultBorder
import com.afrtzsrg.chipvaultx.presentation.theme.VaultSurface
import com.afrtzsrg.chipvaultx.viewmodel.CloudPlayersViewModel

@Composable
fun CloudPlayersScreen(
    viewModel: CloudPlayersViewModel,
    onPlayerClick: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Player Directory",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${state.activeCount} active • ${state.archivedCount} archived",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        }

        item {
            VaultSearchBar(
                query = state.searchQuery,
                onQueryChange = viewModel::onSearchQueryChange,
                placeholder = "Search players by @username"
            )
        }

        if (state.archivedCount > 0) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !state.showArchived,
                        onClick = { viewModel.onToggleShowArchived(false) },
                        label = { Text("Active (${state.activeCount})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldContainer,
                            selectedLabelColor = EmeraldLight,
                            containerColor = VaultSurface,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = !state.showArchived,
                            borderColor = VaultBorder,
                            selectedBorderColor = EmeraldPrimary.copy(alpha = 0.6f)
                        )
                    )
                    FilterChip(
                        selected = state.showArchived,
                        onClick = { viewModel.onToggleShowArchived(true) },
                        label = { Text("Include Archived (${state.archivedCount})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldContainer,
                            selectedLabelColor = EmeraldLight,
                            containerColor = VaultSurface,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = state.showArchived,
                            borderColor = VaultBorder,
                            selectedBorderColor = EmeraldPrimary.copy(alpha = 0.6f)
                        )
                    )
                }
            }
        }

        if (state.players.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Group,
                    title = if (state.searchQuery.isNotBlank()) "No matching players" else "No players found",
                    subtitle = if (state.searchQuery.isNotBlank()) {
                        "Try searching with a different username."
                    } else {
                        "Registered ChipVaultX members will appear here."
                    }
                )
            }
        } else {
            items(
                items = state.players,
                key = { it.user.uid }
            ) { item ->
                val user = item.user
                VaultCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onPlayerClick(user.uid) },
                    contentPadding = 14.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RankBadge(rank = item.rank, size = 40.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "@${user.username}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (user.isArchived) TextSecondary else TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (item.isCurrentUser) {
                                    StatusPill(
                                        text = "YOU",
                                        containerColor = EmeraldContainer,
                                        contentColor = EmeraldLight
                                    )
                                }
                                if (user.isArchived) {
                                    StatusPill(
                                        text = "ARCHIVED",
                                        containerColor = SlateBadge.copy(alpha = 0.55f),
                                        contentColor = TextSecondary
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Player",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = FormatUtils.formatBalance(user.balance),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = when {
                                    user.isArchived -> TextSecondary
                                    user.balance < 0L -> DebitRed
                                    else -> EmeraldLight
                                }
                            )
                            Text(
                                text = "chips",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}
