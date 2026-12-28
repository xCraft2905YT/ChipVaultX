package com.afrtzsrg.chipvaultx.presentation.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.afrtzsrg.chipvaultx.AppContainer
import com.afrtzsrg.chipvaultx.domain.model.AuthState
import com.afrtzsrg.chipvaultx.domain.model.AuthUserSession
import com.afrtzsrg.chipvaultx.presentation.screens.auth.LoginScreen
import com.afrtzsrg.chipvaultx.presentation.screens.auth.RegisterScreen
import com.afrtzsrg.chipvaultx.presentation.screens.cloud.CloudDashboardScreen
import com.afrtzsrg.chipvaultx.presentation.screens.cloud.CloudLeaderboardScreen
import com.afrtzsrg.chipvaultx.presentation.screens.cloud.CloudPlayerDetailScreen
import com.afrtzsrg.chipvaultx.presentation.screens.cloud.CloudPlayersScreen
import com.afrtzsrg.chipvaultx.presentation.screens.cloud.CloudSettingsScreen
import com.afrtzsrg.chipvaultx.presentation.screens.cloud.CloudTransactionsScreen
import com.afrtzsrg.chipvaultx.presentation.components.VaultCard
import com.afrtzsrg.chipvaultx.presentation.theme.DebitBorder
import com.afrtzsrg.chipvaultx.presentation.theme.DebitContainer
import com.afrtzsrg.chipvaultx.presentation.theme.DebitRed
import com.afrtzsrg.chipvaultx.presentation.theme.EmeraldContainer
import com.afrtzsrg.chipvaultx.presentation.theme.EmeraldLight
import com.afrtzsrg.chipvaultx.presentation.theme.EmeraldPrimary
import com.afrtzsrg.chipvaultx.presentation.theme.TextMuted
import com.afrtzsrg.chipvaultx.presentation.theme.TextPrimary
import com.afrtzsrg.chipvaultx.presentation.theme.TextSecondary
import com.afrtzsrg.chipvaultx.presentation.theme.VaultBackground
import com.afrtzsrg.chipvaultx.presentation.theme.VaultBorder
import com.afrtzsrg.chipvaultx.presentation.theme.VaultBorderSubtle
import com.afrtzsrg.chipvaultx.presentation.theme.VaultSurface
import com.afrtzsrg.chipvaultx.presentation.theme.VaultSurfaceElevated
import com.afrtzsrg.chipvaultx.viewmodel.AuthViewModel
import com.afrtzsrg.chipvaultx.viewmodel.CloudDashboardViewModel
import com.afrtzsrg.chipvaultx.viewmodel.CloudLeaderboardViewModel
import com.afrtzsrg.chipvaultx.viewmodel.CloudPlayerDetailViewModel
import com.afrtzsrg.chipvaultx.viewmodel.CloudPlayersViewModel
import com.afrtzsrg.chipvaultx.viewmodel.CloudTransactionsViewModel

@Composable
fun ChipVaultApp(
    container: AppContainer
) {
    val authFactory = remember(container) {
        simpleFactory { AuthViewModel(container.authRepository) }
    }
    val authViewModel: AuthViewModel = viewModel(factory = authFactory)
    val authState by authViewModel.authState.collectAsStateWithLifecycle()

    when (val state = authState) {
        AuthState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(VaultBackground),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = EmeraldPrimary)
            }
        }
        AuthState.Unauthenticated -> {
            UnauthenticatedNavHost(authViewModel = authViewModel)
        }
        is AuthState.MissingProfile -> {
            MissingProfileScreen(
                state = state,
                onRetry = authViewModel::refreshSession,
                onSignOut = authViewModel::signOut
            )
        }
        is AuthState.Authenticated -> {
            AuthenticatedNavHost(
                container = container,
                session = state.session,
                onSignOut = authViewModel::signOut
            )
        }
    }
}

@Composable
private fun MissingProfileScreen(
    state: AuthState.MissingProfile,
    onRetry: () -> Unit,
    onSignOut: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VaultBackground)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        VaultCard(
            containerColor = VaultSurfaceElevated,
            borderColor = DebitBorder,
            cornerRadius = 20.dp,
            contentPadding = 24.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(DebitContainer)
                        .border(1.dp, DebitBorder, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ErrorOutline,
                        contentDescription = "Profile Error",
                        tint = DebitRed,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Profile Verification Required",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = state.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(VaultSurface)
                        .border(1.dp, VaultBorder, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Account: ${state.email ?: "Unknown"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Text(
                            text = "UID: ${state.uid}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Sign Out", color = DebitRed)
                    }

                    Button(
                        onClick = onRetry,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = Color(0xFF04261B)
                        )
                    ) {
                        Text("Retry", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun UnauthenticatedNavHost(
    authViewModel: AuthViewModel
) {
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = Screen.Login.route,
        modifier = Modifier
            .fillMaxSize()
            .background(VaultBackground),
        enterTransition = { fadeIn(animationSpec = tween(180)) },
        exitTransition = { fadeOut(animationSpec = tween(140)) }
    ) {
        composable(Screen.Login.route) {
            LoginScreen(
                viewModel = authViewModel,
                onNavigateToRegister = { navController.navigate(Screen.Register.route) }
            )
        }
        composable(Screen.Register.route) {
            RegisterScreen(
                viewModel = authViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}

@Composable
private fun AuthenticatedNavHost(
    container: AppContainer,
    session: AuthUserSession,
    onSignOut: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val currentRoute = currentDestination?.route

    val showBottomBar = currentRoute in bottomNavDestinations.map { it.screen.route }

    val navigateToTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = VaultBackground,
        bottomBar = {
            if (showBottomBar) {
                Box(modifier = Modifier.background(VaultSurface)) {
                    HorizontalDivider(color = VaultBorderSubtle, thickness = 1.dp)
                    NavigationBar(
                        containerColor = VaultSurface,
                        tonalElevation = 0.dp
                    ) {
                        bottomNavDestinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any {
                                it.route == dest.screen.route
                            } == true

                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTopLevel(dest.screen.route) },
                                icon = {
                                    Icon(
                                        imageVector = dest.icon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = EmeraldLight,
                                    selectedTextColor = EmeraldLight,
                                    indicatorColor = EmeraldContainer,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Dashboard.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            enterTransition = { fadeIn(animationSpec = tween(180)) },
            exitTransition = { fadeOut(animationSpec = tween(140)) }
        ) {
            composable(Screen.Dashboard.route) {
                val vm: CloudDashboardViewModel = viewModel(
                    key = "cloud_dashboard_${session.uid}",
                    factory = simpleFactory {
                        CloudDashboardViewModel(session, container.cloudRepository)
                    }
                )
                CloudDashboardScreen(
                    viewModel = vm,
                    onNavigateToTransactions = { navigateToTopLevel(Screen.Transactions.route) },
                    onNavigateToLeaderboard = { navigateToTopLevel(Screen.Leaderboard.route) },
                    onNavigateToSettings = { navController.navigate(Screen.Settings.route) }
                )
            }

            composable(Screen.Players.route) {
                val vm: CloudPlayersViewModel = viewModel(
                    key = "cloud_players_${session.uid}",
                    factory = simpleFactory {
                        CloudPlayersViewModel(session, container.cloudRepository)
                    }
                )
                CloudPlayersScreen(
                    viewModel = vm,
                    onPlayerClick = { uid ->
                        navController.navigate(Screen.CloudPlayerDetail.createRoute(uid))
                    }
                )
            }

            composable(Screen.Transactions.route) {
                val vm: CloudTransactionsViewModel = viewModel(
                    key = "cloud_transactions_${session.uid}",
                    factory = simpleFactory {
                        CloudTransactionsViewModel(container.cloudRepository)
                    }
                )
                CloudTransactionsScreen(
                    viewModel = vm,
                    onPlayerClick = { uid ->
                        navController.navigate(Screen.CloudPlayerDetail.createRoute(uid))
                    }
                )
            }

            composable(Screen.Leaderboard.route) {
                val vm: CloudLeaderboardViewModel = viewModel(
                    key = "cloud_leaderboard_${session.uid}",
                    factory = simpleFactory {
                        CloudLeaderboardViewModel(session, container.cloudRepository)
                    }
                )
                CloudLeaderboardScreen(
                    viewModel = vm,
                    onPlayerClick = { uid ->
                        navController.navigate(Screen.CloudPlayerDetail.createRoute(uid))
                    }
                )
            }

            composable(Screen.Settings.route) {
                CloudSettingsScreen(
                    session = session,
                    onSignOut = onSignOut,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(
                route = Screen.CloudPlayerDetail.route,
                arguments = listOf(
                    navArgument(Screen.CloudPlayerDetail.ARG_UID) {
                        type = NavType.StringType
                    }
                )
            ) { entry ->
                val targetUid = entry.arguments?.getString(Screen.CloudPlayerDetail.ARG_UID) ?: return@composable
                val vm: CloudPlayerDetailViewModel = viewModel(
                    key = "cloud_player_detail_${session.uid}_$targetUid",
                    factory = simpleFactory {
                        CloudPlayerDetailViewModel(targetUid, session, container.cloudRepository)
                    }
                )
                CloudPlayerDetailScreen(
                    viewModel = vm,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }
    }
}

private inline fun <reified T : ViewModel> simpleFactory(
    crossinline creator: () -> T
): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <VM : ViewModel> create(modelClass: Class<VM>): VM {
        return creator() as VM
    }
}
