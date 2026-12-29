package com.afrtzsrg.chipvaultx.presentation.screens.cloud

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.afrtzsrg.chipvaultx.domain.model.TransactionType
import com.afrtzsrg.chipvaultx.domain.usecase.FormatUtils
import com.afrtzsrg.chipvaultx.presentation.components.ChipTransactionDialog
import com.afrtzsrg.chipvaultx.presentation.components.EmptyStateCard
import com.afrtzsrg.chipvaultx.presentation.components.RankBadge
import com.afrtzsrg.chipvaultx.presentation.components.SectionHeader
import com.afrtzsrg.chipvaultx.presentation.components.StatusPill
import com.afrtzsrg.chipvaultx.presentation.components.VaultCard
import com.afrtzsrg.chipvaultx.presentation.theme.DebitRed
import com.afrtzsrg.chipvaultx.presentation.theme.EmeraldBorder
import com.afrtzsrg.chipvaultx.presentation.theme.EmeraldContainer
import com.afrtzsrg.chipvaultx.presentation.theme.EmeraldLight
import com.afrtzsrg.chipvaultx.presentation.theme.EmeraldPrimary
import com.afrtzsrg.chipvaultx.presentation.theme.TextMuted
import com.afrtzsrg.chipvaultx.presentation.theme.TextPrimary
import com.afrtzsrg.chipvaultx.presentation.theme.TextSecondary
import com.afrtzsrg.chipvaultx.presentation.theme.VaultBackground
import com.afrtzsrg.chipvaultx.presentation.theme.VaultBorder
import com.afrtzsrg.chipvaultx.presentation.theme.VaultSurface
import com.afrtzsrg.chipvaultx.presentation.theme.VaultSurfaceElevated
import com.afrtzsrg.chipvaultx.viewmodel.CloudDashboardViewModel

@Composable
fun CloudDashboardScreen(
    viewModel: CloudDashboardViewModel,
    onNavigateToTransactions: () -> Unit,
    onNavigateToLeaderboard: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var activeTxDialog by remember { mutableStateOf<TransactionType?>(null) }

    LaunchedEffect(state.feedbackMessage, state.errorMessage) {
        val msg = state.feedbackMessage ?: state.errorMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessages()
        }
    }

    val profile = state.myProfile
    val displayUsername = profile?.username ?: state.session.username ?: "Player"
    val balance = profile?.balance ?: 0L
    val totalCredits = profile?.totalCredits ?: 0L
    val totalDebits = profile?.totalDebits ?: 0L
    val netChange = totalCredits - totalDebits

    Scaffold(
        containerColor = VaultBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "ChipVaultX",
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary
                            )
                            StatusPill(
                                text = "PLAYER",
                                containerColor = EmeraldContainer,
                                contentColor = EmeraldLight
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Signed in as @$displayUsername",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(
                            onClick = viewModel::refresh,
                            enabled = !state.isRefreshing,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(VaultSurface)
                                .border(1.dp, VaultBorder, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Refresh",
                                tint = TextSecondary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        IconButton(
                            onClick = onNavigateToSettings,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(VaultSurface)
                                .border(1.dp, VaultBorder, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "Settings",
                                tint = TextSecondary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            // Personal Balance Hero Card
            item {
                VaultCard(
                    containerColor = VaultSurfaceElevated,
                    borderColor = EmeraldBorder,
                    cornerRadius = 20.dp,
                    contentPadding = 20.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "YOUR CHIP BALANCE",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldLight
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "@$displayUsername",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                        RankBadge(rank = state.myRank, size = 40.dp)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = FormatUtils.formatBalance(balance),
                        style = MaterialTheme.typography.displaySmall,
                        color = if (balance < 0L) DebitRed else TextPrimary
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (state.myRank != null) {
                                "Ranked #${state.myRank} of ${state.totalActivePlayers} active players"
                            } else {
                                "${state.totalActivePlayers} active players in vault"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { activeTxDialog = TransactionType.CREDIT },
                            enabled = profile != null && !profile.isArchived && profile.isActive,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = Color(0xFF04261B)
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Chips", style = MaterialTheme.typography.labelLarge)
                        }

                        Button(
                            onClick = { activeTxDialog = TransactionType.DEBIT },
                            enabled = profile != null && !profile.isArchived && profile.isActive,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DebitRed,
                                contentColor = TextPrimary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Remove,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Deduct Chips", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Personal Statistics Grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    VaultCard(
                        modifier = Modifier.weight(1f),
                        contentPadding = 14.dp
                    ) {
                        Text("TOTAL RECEIVED", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "+${FormatUtils.formatChips(totalCredits)}",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = EmeraldLight
                        )
                    }
                    VaultCard(
                        modifier = Modifier.weight(1f),
                        contentPadding = 14.dp
                    ) {
                        Text("TOTAL DEDUCTED", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "−${FormatUtils.formatChips(totalDebits)}",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = DebitRed
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    VaultCard(
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToLeaderboard,
                        contentPadding = 14.dp
                    ) {
                        Text("NET CHANGE", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (netChange >= 0L) {
                                "+${FormatUtils.formatChips(netChange)}"
                            } else {
                                "−${FormatUtils.formatChips(-netChange)}"
                            },
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (netChange >= 0L) EmeraldLight else DebitRed
                        )
                    }
                    VaultCard(
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToTransactions,
                        contentPadding = 14.dp
                    ) {
                        Text("MY TRANSACTIONS", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = state.myTransactionCount.toString(),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                    }
                }
            }

            // Recent Personal Transactions
            item {
                SectionHeader(
                    title = "Recent Personal Transactions",
                    actionLabel = "Global ledger",
                    onActionClick = onNavigateToTransactions
                )
            }

            if (state.recentPersonalTransactions.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                        title = "No personal transactions yet",
                        subtitle = "Use Add Chips or Deduct Chips above to record your first cloud transaction."
                    )
                }
            } else {
                items(
                    items = state.recentPersonalTransactions,
                    key = { it.id }
                ) { tx ->
                    CloudTransactionRowCard(
                        transaction = tx,
                        showPlayerName = false
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }

    if (activeTxDialog != null && profile != null) {
        val type = activeTxDialog!!
        ChipTransactionDialog(
            playerName = "@${profile.username}",
            availableBalance = profile.balance,
            type = type,
            onDismiss = { activeTxDialog = null },
            onSubmit = { amountRaw, descriptionRaw, onResult ->
                viewModel.submitOwnTransaction(amountRaw, type, descriptionRaw, onResult)
            }
        )
    }
}
