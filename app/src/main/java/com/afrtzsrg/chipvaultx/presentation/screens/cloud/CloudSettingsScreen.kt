package com.afrtzsrg.chipvaultx.presentation.screens.cloud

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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.afrtzsrg.chipvaultx.BuildConfig
import com.afrtzsrg.chipvaultx.domain.model.AuthUserSession
import com.afrtzsrg.chipvaultx.presentation.components.ConfirmActionDialog
import com.afrtzsrg.chipvaultx.presentation.components.SectionHeader
import com.afrtzsrg.chipvaultx.presentation.components.StatusPill
import com.afrtzsrg.chipvaultx.presentation.components.VaultCard
import com.afrtzsrg.chipvaultx.presentation.theme.DebitBorder
import com.afrtzsrg.chipvaultx.presentation.theme.DebitRed
import com.afrtzsrg.chipvaultx.presentation.theme.EmeraldContainer
import com.afrtzsrg.chipvaultx.presentation.theme.EmeraldLight
import com.afrtzsrg.chipvaultx.presentation.theme.TextPrimary
import com.afrtzsrg.chipvaultx.presentation.theme.TextSecondary
import com.afrtzsrg.chipvaultx.presentation.theme.VaultBackground
import com.afrtzsrg.chipvaultx.presentation.theme.VaultBorderSubtle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloudSettingsScreen(
    session: AuthUserSession,
    onSignOut: () -> Unit,
    onNavigateBack: () -> Unit
) {
    var showLogoutConfirm by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = VaultBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Account & Settings",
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
                    containerColor = VaultBackground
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
            item {
                SectionHeader(title = "Signed-in Account")
                Spacer(modifier = Modifier.height(8.dp))
                VaultCard(contentPadding = 16.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.AccountCircle,
                                contentDescription = null,
                                tint = EmeraldLight,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = session.username?.let { "@$it" } ?: "Account",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                        StatusPill(
                            text = "PLAYER",
                            containerColor = EmeraldContainer,
                            contentColor = EmeraldLight
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    SettingsInfoRow("Email", session.email ?: "—")
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = VaultBorderSubtle)
                    SettingsInfoRow("Role", "Player")
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = VaultBorderSubtle)
                    SettingsInfoRow("UID", session.uid.take(12) + "…")
                }
            }

            item {
                SectionHeader(title = "Cloud Backend")
                Spacer(modifier = Modifier.height(8.dp))
                VaultCard(contentPadding = 16.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.CloudDone,
                            contentDescription = null,
                            tint = EmeraldLight,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Firebase Connected",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    SettingsInfoRow("Primary Store", "Cloud Firestore")
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = VaultBorderSubtle)
                    SettingsInfoRow("Transactions", "Firestore Transactions (Spark Plan)")
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = VaultBorderSubtle)
                    SettingsInfoRow("Phase 1 Room DB", "Preserved for future caching")
                }
            }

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
                            text = "ChipVaultX — Phase 2",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    SettingsInfoRow("Version", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = VaultBorderSubtle)
                    SettingsInfoRow("Chip Policy", "Virtual game chips only")
                }
            }

            item {
                VaultCard(borderColor = DebitBorder, contentPadding = 16.dp) {
                    Text(
                        text = "Session",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Sign out and clear in-memory session state on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { showLogoutConfirm = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DebitRed,
                            contentColor = TextPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sign Out", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showLogoutConfirm) {
        ConfirmActionDialog(
            title = "Sign Out?",
            message = "You will be redirected to the Login screen. Your cloud chip balance and transaction history remain safely stored.",
            confirmLabel = "Sign Out",
            isDestructive = true,
            onConfirm = {
                showLogoutConfirm = false
                onSignOut()
            },
            onDismiss = { showLogoutConfirm = false }
        )
    }
}

@Composable
private fun SettingsInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Text(text = value, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
    }
}
