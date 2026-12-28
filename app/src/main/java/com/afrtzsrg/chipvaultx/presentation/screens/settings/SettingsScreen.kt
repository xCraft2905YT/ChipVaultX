package com.afrtzsrg.chipvaultx.presentation.screens.settings

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Dataset
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.afrtzsrg.chipvaultx.BuildConfig
import com.afrtzsrg.chipvaultx.presentation.components.ConfirmActionDialog
import com.afrtzsrg.chipvaultx.presentation.components.SectionHeader
import com.afrtzsrg.chipvaultx.presentation.components.VaultCard
import com.afrtzsrg.chipvaultx.presentation.theme.DebitBorder
import com.afrtzsrg.chipvaultx.presentation.theme.DebitRed
import com.afrtzsrg.chipvaultx.presentation.theme.EmeraldLight
import com.afrtzsrg.chipvaultx.presentation.theme.EmeraldPrimary
import com.afrtzsrg.chipvaultx.presentation.theme.TextMuted
import com.afrtzsrg.chipvaultx.presentation.theme.TextPrimary
import com.afrtzsrg.chipvaultx.presentation.theme.TextSecondary
import com.afrtzsrg.chipvaultx.presentation.theme.VaultBackground
import com.afrtzsrg.chipvaultx.presentation.theme.VaultBorderSubtle
import com.afrtzsrg.chipvaultx.presentation.theme.VaultSurface
import com.afrtzsrg.chipvaultx.viewmodel.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var showSeedConfirm by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(state.feedbackMessage, state.errorMessage) {
        val msg = state.feedbackMessage ?: state.errorMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessages()
        }
    }

    Scaffold(
        containerColor = VaultBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = VaultBackground,
                    titleContentColor = TextPrimary
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Application Info
            item {
                SectionHeader(title = "Application")
                Spacer(modifier = Modifier.height(8.dp))
                VaultCard(contentPadding = 16.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = EmeraldLight,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "ChipVaultX — Phase 1",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    InfoRow("Version", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = VaultBorderSubtle
                    )
                    InfoRow("Mode", "Offline Single-Device Bank")
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = VaultBorderSubtle
                    )
                    InfoRow("Chip Policy", "Virtual game points only (no real money)")
                }
            }

            // Local Database Info
            item {
                SectionHeader(title = "Local Database (Room / SQLite)")
                Spacer(modifier = Modifier.height(8.dp))
                VaultCard(contentPadding = 16.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Storage,
                            contentDescription = null,
                            tint = EmeraldLight,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = state.stats.databaseName,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    InfoRow("Active Players", state.stats.activePlayerCount.toString())
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = VaultBorderSubtle
                    )
                    InfoRow("Archived Players", state.stats.archivedPlayerCount.toString())
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = VaultBorderSubtle
                    )
                    InfoRow("Ledger Transactions", state.stats.transactionCount.toString())
                }
            }

            // Basic Preferences
            item {
                SectionHeader(title = "Preferences")
                Spacer(modifier = Modifier.height(8.dp))
                VaultCard(contentPadding = 16.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Include archived players by default",
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = "Applies when browsing the Players screen",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                        Switch(
                            checked = state.showArchivedOnPlayersByDefault,
                            onCheckedChange = viewModel::onToggleShowArchivedDefault,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF04261B),
                                checkedTrackColor = EmeraldPrimary,
                                uncheckedThumbColor = TextSecondary,
                                uncheckedTrackColor = VaultSurface
                            )
                        )
                    }
                }
            }

            // Administrative Actions
            item {
                SectionHeader(title = "Administrative Tools")
                Spacer(modifier = Modifier.height(8.dp))
                VaultCard(contentPadding = 16.dp) {
                    Text(
                        text = "Optional Demo Data",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Populate sample Texas Hold'em players and transactions for testing. Never runs automatically on launch.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        enabled = !state.isBusy,
                        onClick = { showSeedConfirm = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Dataset,
                            contentDescription = null,
                            tint = EmeraldLight,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Load Demo Data", color = EmeraldLight)
                    }
                }
            }

            // Danger Zone
            item {
                VaultCard(
                    borderColor = DebitBorder,
                    contentPadding = 16.dp
                ) {
                    Text(
                        text = "Reset Local Database",
                        style = MaterialTheme.typography.titleMedium,
                        color = DebitRed
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Permanently deletes all player profiles and ledger transactions on this device. This action cannot be undone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        enabled = !state.isBusy,
                        onClick = { showResetConfirm = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DebitRed,
                            contentColor = TextPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteForever,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Reset All Data", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showSeedConfirm) {
        ConfirmActionDialog(
            title = "Load Demo Data?",
            message = "This will insert 5 sample players (Sal, Maya Chen, Devon Brooks, Elena Park, Marcus Reid) and sample transactions into your local database.",
            confirmLabel = "Load Data",
            isDestructive = false,
            onConfirm = {
                showSeedConfirm = false
                viewModel.loadDemoData()
            },
            onDismiss = { showSeedConfirm = false }
        )
    }

    if (showResetConfirm) {
        ConfirmActionDialog(
            title = "Reset Local Database?",
            message = "All ${state.stats.activePlayerCount + state.stats.archivedPlayerCount} players and ${state.stats.transactionCount} transactions will be permanently erased from this device.",
            confirmLabel = "Erase Everything",
            isDestructive = true,
            onConfirm = {
                showResetConfirm = false
                viewModel.resetDatabase()
            },
            onDismiss = { showResetConfirm = false }
        )
    }
}

@Composable
private fun InfoRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary
        )
    }
}
