package io.github.pr0zak.zuspen

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/** The top bar's display button: the theme option, light or dark, and the weight unit. */
@Composable
fun ThemeMenu() {
    val prefs = Prefs(LocalContext.current)
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Filled.Palette, "Theme and units", tint = Avx.c.ink2) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            @Composable
            fun item(label: String, on: Boolean, pick: () -> Unit) = DropdownMenuItem(
                text = { Text(label) },
                onClick = { pick(); open = false },
                trailingIcon = { if (on) Icon(Icons.Filled.Check, null, tint = Avx.c.accent) },
            )
            Palettes.all.forEach { p ->
                item(p.name, ThemeMode.palette == p.id) { ThemeMode.palette = p.id; prefs.palette = p.id }
            }
            HorizontalDivider()
            listOf("system" to "As phone", "light" to "Light", "dark" to "Dark").forEach { (id, label) ->
                item(label, ThemeMode.choice == id) { ThemeMode.choice = id; prefs.theme = id }
            }
            HorizontalDivider()
            listOf(false to "Pounds (lb)", true to "Kilograms (kg)").forEach { (metric, label) ->
                item(label, Units.metric == metric) { Units.metric = metric; prefs.metric = metric }
            }
        }
    }
}
