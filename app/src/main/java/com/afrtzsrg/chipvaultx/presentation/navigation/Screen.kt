package com.afrtzsrg.chipvaultx.presentation.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String) {
    data object Login : Screen("login")
    data object Register : Screen("register")

    data object Dashboard : Screen("dashboard")
    data object Players : Screen("players")
    data object Transactions : Screen("transactions")
    data object Leaderboard : Screen("leaderboard")
    data object Settings : Screen("settings")

    data object CloudPlayerDetail : Screen("cloud_player_detail/{uid}") {
        const val ARG_UID = "uid"
        fun createRoute(uid: String): String = "cloud_player_detail/$uid"
    }

    data object PlayerDetail : Screen("player_detail/{playerId}") {
        const val ARG_PLAYER_ID = "playerId"
        fun createRoute(playerId: Long): String = "player_detail/$playerId"
    }
}

data class BottomNavDestination(
    val screen: Screen,
    val label: String,
    val icon: ImageVector
)

val bottomNavDestinations = listOf(
    BottomNavDestination(
        screen = Screen.Dashboard,
        label = "Dashboard",
        icon = Icons.Outlined.Dashboard
    ),
    BottomNavDestination(
        screen = Screen.Players,
        label = "Players",
        icon = Icons.Outlined.Group
    ),
    BottomNavDestination(
        screen = Screen.Transactions,
        label = "Ledger",
        icon = Icons.AutoMirrored.Outlined.ReceiptLong
    ),
    BottomNavDestination(
        screen = Screen.Leaderboard,
        label = "Rankings",
        icon = Icons.Outlined.Leaderboard
    )
)
