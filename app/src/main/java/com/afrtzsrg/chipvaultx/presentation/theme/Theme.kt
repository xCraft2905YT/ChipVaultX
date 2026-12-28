package com.afrtzsrg.chipvaultx.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val ChipVaultDarkColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = TextOnAccent,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldLight,
    secondary = TextSecondary,
    onSecondary = VaultBackground,
    secondaryContainer = VaultSurfaceHighlight,
    onSecondaryContainer = TextPrimary,
    tertiary = RankGold,
    onTertiary = VaultBackground,
    tertiaryContainer = RankGoldContainer,
    onTertiaryContainer = RankGold,
    background = VaultBackground,
    onBackground = TextPrimary,
    surface = VaultSurface,
    onSurface = TextPrimary,
    surfaceVariant = VaultSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = VaultBackground,
    surfaceContainerLow = VaultSurface,
    surfaceContainer = VaultSurfaceElevated,
    surfaceContainerHigh = VaultSurfaceHighlight,
    outline = VaultBorder,
    outlineVariant = VaultBorderSubtle,
    error = DebitRed,
    onError = TextPrimary,
    errorContainer = DebitContainer,
    onErrorContainer = DebitRed
)

@Composable
fun ChipVaultXTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ChipVaultDarkColorScheme,
        typography = ChipVaultTypography,
        content = content
    )
}
