package io.github.pr0zak.zuspen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp

/** Settings: light or dark, the weight unit, and which AI answers Ask AI. */
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) { Prefs(context) }
    val c = Avx.c
    Scaffold(topBar = { Bar("Settings", null, onBack) }, containerColor = c.app) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Panel {
                Lbl("Theme")
                SwitchRow {
                    listOf("system" to "As phone", "light" to "Light", "dark" to "Dark").forEach { (id, label) ->
                        SwitchChip(label, ThemeMode.choice == id, null) { ThemeMode.choice = id; prefs.theme = id }
                    }
                }
            }
            Panel {
                Lbl("Weight")
                SwitchRow {
                    listOf(false to "Pounds (lb)", true to "Kilograms (kg)").forEach { (metric, label) ->
                        SwitchChip(label, Units.metric == metric, null) { Units.metric = metric; prefs.metric = metric }
                    }
                }
            }
            Lbl("Ask AI")
            AiSettings()
        }
    }
}
