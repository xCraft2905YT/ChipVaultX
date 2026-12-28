package com.afrtzsrg.chipvaultx.domain.usecase

import com.afrtzsrg.chipvaultx.domain.model.CloudLeaderboardEntry
import com.afrtzsrg.chipvaultx.domain.model.CloudUserProfile

/**
 * Computes active cloud leaderboard rankings using standard competition ranking (1, 2, 2, 4).
 * Archived accounts are excluded from active rankings.
 */
object CloudLeaderboardCalculator {

    fun calculate(users: List<CloudUserProfile>): List<CloudLeaderboardEntry> {
        val sortedActive = users
            .filter { !it.isArchived && it.isActive }
            .sortedWith(
                compareByDescending<CloudUserProfile> { it.balance }
                    .thenBy { it.usernameLowercase }
            )

        if (sortedActive.isEmpty()) return emptyList()

        val result = ArrayList<CloudLeaderboardEntry>(sortedActive.size)
        var currentRank = 1
        var previousBalance: Long? = null

        sortedActive.forEachIndexed { index, user ->
            if (previousBalance != null && user.balance < previousBalance) {
                currentRank = index + 1
            }
            result.add(CloudLeaderboardEntry(rank = currentRank, user = user))
            previousBalance = user.balance
        }

        return result
    }

    fun rankMap(users: List<CloudUserProfile>): Map<String, Int> {
        return calculate(users).associate { it.user.uid to it.rank }
    }
}
