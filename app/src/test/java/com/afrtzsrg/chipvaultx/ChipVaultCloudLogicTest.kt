package com.afrtzsrg.chipvaultx

import com.afrtzsrg.chipvaultx.domain.model.CloudUserProfile
import com.afrtzsrg.chipvaultx.domain.model.DEFAULT_PLAYER_ROLE
import com.afrtzsrg.chipvaultx.domain.model.TransactionType
import com.afrtzsrg.chipvaultx.domain.usecase.AuthValidation
import com.afrtzsrg.chipvaultx.domain.usecase.CloudLeaderboardCalculator
import com.afrtzsrg.chipvaultx.domain.usecase.FormatUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ChipVaultCloudLogicTest {

    @Test
    fun validateUsername_enforcesFormatAndSystemReservations() {
        assertNull(AuthValidation.validateUsername("Sal123"))
        assertNull(AuthValidation.validateUsername("player_one.2"))

        assertNotNull(AuthValidation.validateUsername(""))
        assertNotNull(AuthValidation.validateUsername("ab"))
        assertNotNull(AuthValidation.validateUsername("bad name"))
        assertNotNull(AuthValidation.validateUsername("system"))
        assertNotNull(AuthValidation.validateUsername("chipvaultx"))
    }

    @Test
    fun validateEmailAndPassword_enforcesRequirements() {
        assertNull(AuthValidation.validateEmail("sal@example.com"))
        assertNotNull(AuthValidation.validateEmail("not-an-email"))
        assertNotNull(AuthValidation.validateEmail(""))

        assertNull(AuthValidation.validatePassword("secure123"))
        assertNotNull(AuthValidation.validatePassword("12345"))

        assertNull(AuthValidation.validateConfirmPassword("secure123", "secure123"))
        assertNotNull(AuthValidation.validateConfirmPassword("secure123", "different"))
    }

    @Test
    fun cloudLeaderboard_supportsNegativeBalancesAndCompetitionRanking() {
        val users = listOf(
            CloudUserProfile("u1", "PlayerA", "playera", DEFAULT_PLAYER_ROLE, 1_000L, 0L, 1_000L, 0L, 1L, isActive = true, isArchived = false),
            CloudUserProfile("u2", "PlayerB", "playerb", DEFAULT_PLAYER_ROLE, 500L, 0L, 500L, 0L, 2L, isActive = true, isArchived = false),
            CloudUserProfile("u3", "PlayerC", "playerc", DEFAULT_PLAYER_ROLE, 500L, 0L, 500L, 0L, 3L, isActive = true, isArchived = false),
            CloudUserProfile("u4", "PlayerZ", "playerz", DEFAULT_PLAYER_ROLE, 0L, 0L, 200L, 200L, 4L, isActive = true, isArchived = false),
            CloudUserProfile("u5", "PlayerD", "playerd", DEFAULT_PLAYER_ROLE, -200L, 0L, 0L, 200L, 5L, isActive = true, isArchived = false),
            CloudUserProfile("u6", "PlayerE", "playere", DEFAULT_PLAYER_ROLE, -800L, 0L, 0L, 800L, 6L, isActive = true, isArchived = false),
            CloudUserProfile("u7", "ArchivedHigh", "archivedhigh", DEFAULT_PLAYER_ROLE, 99_000L, 0L, 99_000L, 0L, 7L, isActive = false, isArchived = true),
            CloudUserProfile("u8", "InactivePlayer", "inactiveplayer", DEFAULT_PLAYER_ROLE, 50_000L, 0L, 50_000L, 0L, 8L, isActive = false, isArchived = false)
        )

        val ranked = CloudLeaderboardCalculator.calculate(users)
        assertEquals(6, ranked.size)
        assertEquals(listOf(1, 2, 2, 4, 5, 6), ranked.map { it.rank })
        assertEquals(
            listOf("PlayerA", "PlayerB", "PlayerC", "PlayerZ", "PlayerD", "PlayerE"),
            ranked.map { it.user.username }
        )
    }

    @Test
    fun formatBalance_displaysPositiveZeroAndNegativeValues() {
        assertEquals("+1,500", FormatUtils.formatBalance(1_500L))
        assertEquals("0", FormatUtils.formatBalance(0L))
        assertEquals("-300", FormatUtils.formatBalance(-300L))
    }

    @Test
    fun transactionType_supportsOnlyCreditAndDebit() {
        assertEquals(2, TransactionType.entries.size)
        assertEquals(TransactionType.CREDIT, TransactionType.fromValue("CREDIT"))
        assertEquals(TransactionType.DEBIT, TransactionType.fromValue("DEBIT"))
    }
}
