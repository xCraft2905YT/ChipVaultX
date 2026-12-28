package com.afrtzsrg.chipvaultx.presentation.screens.players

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.afrtzsrg.chipvaultx.domain.model.AppResult
import com.afrtzsrg.chipvaultx.domain.model.PlayerBalance
import com.afrtzsrg.chipvaultx.domain.usecase.FormatUtils
import com.afrtzsrg.chipvaultx.presentation.components.ConfirmActionDialog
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
import com.afrtzsrg.chipvaultx.presentation.theme.VaultBackground
import com.afrtzsrg.chipvaultx.presentation.theme.VaultBorder
import com.afrtzsrg.chipvaultx.presentation.theme.VaultSurface
import com.afrtzsrg.chipvaultx.presentation.theme.VaultSurfaceElevated
import com.afrtzsrg.chipvaultx.viewmodel.PlayersViewModel
import com.afrtzsrg.chipvaultx.viewmodel.RankedPlayerItem

@Composable
fun PlayersScreen(
    viewModel: PlayersViewModel,
    onPlayerClick: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var showAddDialog by remember { mutableStateOf(false) }
    var editingPlayer by remember { mutableStateOf<PlayerBalance?>(null) }
    var archivingPlayer by remember { mutableStateOf<PlayerBalance?>(null) }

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
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = EmeraldPrimary,
                contentColor = Color(0xFF04261B),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.PersonAdd,
                    contentDescription = "Add Player"
                )
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 14.dp,
                bottom = 88.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Players",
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
                    placeholder = "Search by name or @username"
                )
            }

            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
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

            if (state.players.isEmpty()) {
                item {
                    val isSearching = state.searchQuery.isNotBlank()
                    EmptyStateCard(
                        icon = Icons.Outlined.Group,
                        title = if (isSearching) "No matching players" else "No players yet",
                        subtitle = if (isSearching) {
                            "Try another username or display name."
                        } else {
                            "Add your first Texas Hold'em player to start tracking balances and transactions."
                        },
                        actionLabel = if (!isSearching) "Add Player" else null,
                        onActionClick = if (!isSearching) ({ showAddDialog = true }) else null
                    )
                }
            } else {
                items(
                    items = state.players,
                    key = { it.player.id }
                ) { item ->
                    PlayerRowCard(
                        item = item,
                        onClick = { onPlayerClick(item.player.id) },
                        onEdit = { editingPlayer = item.player },
                        onToggleArchive = {
                            if (item.player.isArchived) {
                                viewModel.setArchived(item.player, archived = false)
                            } else {
                                archivingPlayer = item.player
                            }
                        }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddEditPlayerDialog(
            existingPlayer = null,
            onDismiss = { showAddDialog = false },
            onSave = { username, displayName, initialBalanceRaw, onResult ->
                viewModel.addPlayer(username, displayName, initialBalanceRaw) { res ->
                    onResult(
                        when (res) {
                            is AppResult.Success -> AppResult.Success(Unit)
                            is AppResult.Error -> res
                        }
                    )
                }
            }
        )
    }

    editingPlayer?.let { player ->
        AddEditPlayerDialog(
            existingPlayer = player,
            onDismiss = { editingPlayer = null },
            onSave = { username, displayName, _, onResult ->
                viewModel.editPlayer(player.id, username, displayName, onResult)
            }
        )
    }

    archivingPlayer?.let { player ->
        ConfirmActionDialog(
            title = "Archive Player?",
            message = "${player.displayName} will be hidden from the active leaderboard and dashboard totals. All past transactions remain permanently accessible.",
            confirmLabel = "Archive",
            isDestructive = true,
            onConfirm = {
                viewModel.setArchived(player, archived = true)
                archivingPlayer = null
            },
            onDismiss = { archivingPlayer = null }
        )
    }
}

@Composable
private fun PlayerRowCard(
    item: RankedPlayerItem,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onToggleArchive: () -> Unit
) {
    val player = item.player
    var menuExpanded by remember { mutableStateOf(false) }

    VaultCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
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
                        text = player.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (player.isArchived) TextSecondary else TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (player.isArchived) {
                        StatusPill(
                            text = "Archived",
                            containerColor = SlateBadge.copy(alpha = 0.55f),
                            contentColor = TextSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "@${player.username}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = FormatUtils.formatChips(player.currentBalance),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (player.isArchived) TextSecondary else EmeraldLight
                )
                Text(
                    text = "chips",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = "Player options",
                        tint = TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = VaultSurfaceElevated
                ) {
                    DropdownMenuItem(
                        text = { Text("Edit Profile", color = TextPrimary) },
                        leadingIcon = {
                            Icon(Icons.Outlined.Edit, contentDescription = null, tint = TextSecondary)
                        },
                        onClick = {
                            menuExpanded = false
                            onEdit()
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = if (player.isArchived) "Restore Player" else "Archive Player",
                                color = if (player.isArchived) EmeraldLight else DebitRed
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (player.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                contentDescription = null,
                                tint = if (player.isArchived) EmeraldLight else DebitRed
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onToggleArchive()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun AddEditPlayerDialog(
    existingPlayer: PlayerBalance?,
    onDismiss: () -> Unit,
    onSave: (
        username: String,
        displayName: String,
        initialBalanceRaw: String,
        onResult: (AppResult<Unit>) -> Unit
    ) -> Unit
) {
    val isEditing = existingPlayer != null
    var username by remember(existingPlayer) { mutableStateOf(existingPlayer?.username ?: "") }
    var displayName by remember(existingPlayer) { mutableStateOf(existingPlayer?.displayName ?: "") }
    var initialBalance by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        containerColor = VaultSurfaceElevated,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = if (isEditing) "Edit Player" else "Add Player",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = {
                        displayName = it
                        errorMessage = null
                    },
                    label = { Text("Display Name") },
                    placeholder = { Text("e.g., Sal") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = VaultBorder,
                        focusedLabelColor = EmeraldLight,
                        unfocusedLabelColor = TextMuted,
                        focusedContainerColor = VaultSurface,
                        unfocusedContainerColor = VaultSurface,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = EmeraldPrimary
                    )
                )

                OutlinedTextField(
                    value = username,
                    onValueChange = {
                        username = it.replace(" ", "")
                        errorMessage = null
                    },
                    label = { Text("Username (unique)") },
                    placeholder = { Text("e.g., sal_player") },
                    prefix = { Text("@", color = TextMuted) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = VaultBorder,
                        focusedLabelColor = EmeraldLight,
                        unfocusedLabelColor = TextMuted,
                        focusedContainerColor = VaultSurface,
                        unfocusedContainerColor = VaultSurface,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = EmeraldPrimary
                    )
                )

                if (!isEditing) {
                    OutlinedTextField(
                        value = initialBalance,
                        onValueChange = { input ->
                            initialBalance = input.filter { it.isDigit() || it == ',' }
                            errorMessage = null
                        },
                        label = { Text("Initial Chip Balance") },
                        placeholder = { Text("0") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        supportingText = {
                            Text(
                                text = "Preserved permanently as starting ledger balance.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldPrimary,
                            unfocusedBorderColor = VaultBorder,
                            focusedLabelColor = EmeraldLight,
                            unfocusedLabelColor = TextMuted,
                            focusedContainerColor = VaultSurface,
                            unfocusedContainerColor = VaultSurface,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = EmeraldPrimary
                        )
                    )
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = DebitRed
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving,
                onClick = {
                    isSaving = true
                    errorMessage = null
                    onSave(username, displayName, initialBalance) { result ->
                        isSaving = false
                        when (result) {
                            is AppResult.Success -> onDismiss()
                            is AppResult.Error -> errorMessage = result.message
                        }
                    }
                },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = Color(0xFF04261B)
                )
            ) {
                Text(
                    text = if (isSaving) "Saving..." else if (isEditing) "Save" else "Create Player",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isSaving,
                onClick = onDismiss
            ) {
                Text(text = "Cancel", color = TextSecondary)
            }
        }
    )
}
