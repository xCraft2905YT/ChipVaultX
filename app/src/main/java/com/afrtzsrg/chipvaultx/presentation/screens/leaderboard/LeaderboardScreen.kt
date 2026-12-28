package com.afrtzsrg.chipvaultx.presentation.screens.leaderboard

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Icon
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
import com.afrtzsrg.chipvaultx.domain.model.LeaderboardEntry
import com.afrtzsrg.chipvaultx.domain.usecase.FormatUtils
import com.afrtzsrg.chipvaultx.presentation.components.EmptyStateCard
import com.afrtzsrg.chipvaultx.presentation.components.RankBadge
import com.afrtzsrg.chipvaultx.presentation.components.StatusPill
import com.afrtzsrg.chipvaultx.presentation.components.VaultCard
import com.afrtzsrg.chipvaultx.presentation.theme.EmeraldLight
import com.afrtzsrg.chipvaultx.presentation.theme.RankBronze
import com.afrtzsrg.chipvaultx.presentation.theme.RankBronzeContainer
import com.afrtzsrg.chipvaultx.presentation.theme.RankGold
import com.afrtzsrg.chipvaultx.presentation.theme.RankGoldContainer
import com.afrtzsrg.chipvaultx.presentation.theme.RankSilver
import com.afrtzsrg.chipvaultx.presentation.theme.RankSilverContainer
import com.afrtzsrg.chipvaultx.presentation.theme.TextMuted
import com.afrtzsrg.chipvaultx.presentation.theme.TextPrimary
import com.afrtzsrg.chipvaultx.presentation.theme.TextSecondary
import com.afrtzsrg.chipvaultx.presentation.theme.VaultBorder
import com.afrtzsrg.chipvaultx.presentation.theme.VaultSurface
import com.afrtzsrg.chipvaultx.presentation.theme.VaultSurfaceElevated
import com.afrtzsrg.chipvaultx.viewmodel.LeaderboardViewModel

@Composable
fun LeaderboardScreen(
    viewModel: LeaderboardViewModel,
    onPlayerClick: (Long) -> Unit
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
                    text = "Leaderboard",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Competition ranking (1, 2, 2, 4) • Active players only",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        }

        if (state.entries.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.EmojiEvents,
                    title = "No rankings available",
                    subtitle = "Add active players to populate the ChipVaultX leaderboard."
                )
            }
        } else {
            item {
                VaultCard(
                    containerColor = VaultSurfaceElevated,
                    contentPadding = 16.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "TOTAL ACTIVE POOL",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${FormatUtils.formatChips(state.totalChipsInPlay)} chips",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                        }
                        Text(
                            text = "${state.entries.size} ranked",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldLight
                        )
                    }
                }
            }

            items(
                items = state.entries,
                key = { it.player.id }
            ) { entry ->
                LeaderboardRowCard(
                    entry = entry,
                    totalPool = state.totalChipsInPlay,
                    onClick = { onPlayerClick(entry.player.id) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun LeaderboardRowCard(
    entry: LeaderboardEntry,
    totalPool: Long,
    onClick: () -> Unit
) {
    val player = entry.player
    val isTopThree = entry.rank in 1..3

    val cardBg = when (entry.rank) {
        1 -> RankGoldContainer.copy(alpha = 0.55f)
        2 -> RankSilverContainer.copy(alpha = 0.65f)
        3 -> RankBronzeContainer.copy(alpha = 0.55f)
        else -> VaultSurface
    }

    val borderColor = when (entry.rank) {
        1 -> RankGold.copy(alpha = 0.45f)
        2 -> RankSilver.copy(alpha = 0.35f)
        3 -> RankBronze.copy(alpha = 0.4f)
        else -> VaultBorder
    }

    val badgeLabel = when (entry.rank) {
        1 -> "LEADER"
        2 -> "2ND PLACE"
        3 -> "3RD PLACE"
        else -> null
    }

    val badgeColor = when (entry.rank) {
        1 -> RankGold
        2 -> RankSilver
        3 -> RankBronze
        else -> TextSecondary
    }

    val sharePercent = if (totalPool > 0L) {
        (player.currentBalance.toDouble() / totalPool.toDouble() * 100.0)
    } else {
        0.0
    }

    VaultCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = cardBg,
        borderColor = borderColor,
        contentPadding = if (isTopThree) 16.dp else 14.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RankBadge(
                rank = entry.rank,
                size = if (isTopThree) 44.dp else 38.dp
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = player.displayName,
                        style = if (isTopThree) {
                            MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        } else {
                            MaterialTheme.typography.titleMedium
                        },
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (badgeLabel != null) {
                        StatusPill(
                            text = badgeLabel,
                            containerColor = badgeColor.copy(alpha = 0.16f),
                            contentColor = badgeColor
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "@${player.username} • ${String.format("%.1f", sharePercent)}% of pool",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(horizontalAlignment = Alignment.End) {
                if (entry.rank == 1) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = "Leader",
                            tint = RankGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = FormatUtils.formatChips(player.currentBalance),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = RankGold
                        )
                    }
                } else {
                    Text(
                        text = FormatUtils.formatChips(player.currentBalance),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = EmeraldLight
                    )
                }
                Text(
                    text = "chips",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        }
    }
}
