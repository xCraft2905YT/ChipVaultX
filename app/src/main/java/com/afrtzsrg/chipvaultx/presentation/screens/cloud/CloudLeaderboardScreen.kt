package com.afrtzsrg.chipvaultx.presentation.screens.cloud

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
import com.afrtzsrg.chipvaultx.domain.usecase.FormatUtils
import com.afrtzsrg.chipvaultx.presentation.components.EmptyStateCard
import com.afrtzsrg.chipvaultx.presentation.components.RankBadge
import com.afrtzsrg.chipvaultx.presentation.components.StatusPill
import com.afrtzsrg.chipvaultx.presentation.components.VaultCard
import com.afrtzsrg.chipvaultx.presentation.theme.DebitRed
import com.afrtzsrg.chipvaultx.presentation.theme.EmeraldContainer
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
import com.afrtzsrg.chipvaultx.viewmodel.CloudLeaderboardViewModel

@Composable
fun CloudLeaderboardScreen(
    viewModel: CloudLeaderboardViewModel,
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
                    text = "Global Leaderboard",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Competition ranking (1, 2, 2, 4) • Active cloud accounts",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        }

        if (state.entries.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.EmojiEvents,
                    title = "No active rankings yet",
                    subtitle = "Registered players will appear on the global leaderboard."
                )
            }
        } else {
            item {
                VaultCard(containerColor = VaultSurfaceElevated, contentPadding = 16.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("TOTAL ACTIVE POOL", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${FormatUtils.formatBalance(state.totalChipsInPlay)} chips",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (state.totalChipsInPlay < 0L) DebitRed else TextPrimary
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
                key = { it.user.uid }
            ) { entry ->
                val user = entry.user
                val isTopThree = entry.rank in 1..3
                val isMe = user.uid == state.currentUid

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

                val positivePool = state.entries.sumOf { it.user.balance.coerceAtLeast(0L) }
                val sharePercent = if (positivePool > 0L && user.balance > 0L) {
                    user.balance.toDouble() / positivePool.toDouble() * 100.0
                } else {
                    0.0
                }

                VaultCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = cardBg,
                    borderColor = borderColor,
                    contentPadding = if (isTopThree) 16.dp else 14.dp,
                    onClick = { onPlayerClick(user.uid) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RankBadge(rank = entry.rank, size = if (isTopThree) 44.dp else 38.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "@${user.username}",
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
                                if (isMe) {
                                    StatusPill(
                                        text = "YOU",
                                        containerColor = EmeraldContainer,
                                        contentColor = EmeraldLight
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = when {
                                    user.balance < 0L -> "In debt"
                                    state.totalChipsInPlay > 0L ->
                                        "${String.format(java.util.Locale.US, "%.1f", sharePercent)}% of active pool"
                                    else -> "No positive pool"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (user.balance < 0L) DebitRed else TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (entry.rank == 1 && user.balance > 0L) {
                                    Icon(
                                        imageVector = Icons.Rounded.EmojiEvents,
                                        contentDescription = "Leader",
                                        tint = RankGold,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                Text(
                                    text = FormatUtils.formatBalance(user.balance),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = when {
                                        user.balance < 0L -> DebitRed
                                        entry.rank == 1 -> RankGold
                                        else -> EmeraldLight
                                    }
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
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}
