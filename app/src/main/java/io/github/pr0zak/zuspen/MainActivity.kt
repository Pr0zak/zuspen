package io.github.pr0zak.zuspen

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

/** The suspension setup, with Settings drawn over it so the setup screen keeps its state. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ZuspenTheme {
                // Status bar icons follow the app's own light or dark choice, not only the phone's.
                val dark = Avx.c.dark
                LaunchedEffect(dark) {
                    val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
                        else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                }
                var settings by rememberSaveable { mutableStateOf(false) }
                Box {
                    SuspensionScreen(onSettings = { settings = true }, settingsOpen = settings)
                    if (settings) {
                        BackHandler { settings = false }
                        SettingsScreen(onBack = { settings = false })
                    }
                }
            }
        }
    }
}
