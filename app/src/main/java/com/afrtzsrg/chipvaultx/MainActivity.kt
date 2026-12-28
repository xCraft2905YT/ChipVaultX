package com.afrtzsrg.chipvaultx

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.afrtzsrg.chipvaultx.presentation.navigation.ChipVaultApp
import com.afrtzsrg.chipvaultx.presentation.theme.ChipVaultXTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val appContainer = (application as ChipVaultApplication).container
        setContent {
            ChipVaultXTheme {
                ChipVaultApp(container = appContainer)
            }
        }
    }
}
