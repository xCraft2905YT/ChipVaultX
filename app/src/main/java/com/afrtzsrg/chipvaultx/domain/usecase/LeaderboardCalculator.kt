package com.afrtzsrg.chipvaultx.domain.usecase

import com.afrtzsrg.chipvaultx.domain.model.LeaderboardEntry
import com.afrtzsrg.chipvaultx.domain.model.PlayerBalance

/**
 * Computes the active leaderboard using standard competition ranking (1, 2, 2, 4).
 * Archived players are always excluded from active leaderboard calculations.
 */
object LeaderboardCalculator {

    fun calculate(players: List<PlayerBalance>): List<LeaderboardEntry> {
        val sortedActive = players
            .filter { !it.isArchived }
            .sortedWith(
                compareByDescending<PlayerBalance> { it.currentBalance }
                    .thenBy { it.displayName.lowercase() }
                    .thenBy { it.username.lowercase() }
            )

        if (sortedActive.isEmpty()) return emptyList()

        val result = ArrayList<LeaderboardEntry>(sortedActive.size)
        var currentRank = 1
        var previousBalance: Long? = null

        sortedActive.forEachIndexed { index, player ->
            if (previousBalance != null && player.currentBalance < previousBalance) {
                currentRank = index + 1
            }
            result.add(LeaderboardEntry(rank = currentRank, player = player))
            previousBalance = player.currentBalance
        }

        return result
    }

    fun rankMap(players: List<PlayerBalance>): Map<Long, Int> {
        return calculate(players).associate { it.player.id to it.rank }
    }
}
