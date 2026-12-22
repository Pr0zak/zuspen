package io.github.pr0zak.zuspen

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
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

/** Settings: light or dark, the weight unit, which AI answers Ask AI, and app updates. */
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
            Lbl("App")
            AppCard(prefs)
        }
    }
}

/** The version, and in the GitHub build looking for a newer one and installing it. */
@Composable
private fun AppCard(prefs: Prefs) {
    val context = LocalContext.current
    val c = Avx.c
    val update = Updater.available
    var daily by remember { mutableStateOf(prefs.updateCheck) }
    LifecycleResumeEffect(Unit) { Updater.recheckPermission(context); onPauseOrDispose {} }
    fun open(intent: Intent) { runCatching { context.startActivity(intent) } }
    Panel {
        Text("Zuspen ${BuildConfig.VERSION_NAME}", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
        if (!BuildConfig.SELF_UPDATE) {
            Text("Updates come from Google Play.", fontSize = 12.5.sp, color = c.ink2)
            return@Panel
        }
        if (update != null) Text("Version ${update.version} is available (${update.size / 1_000_000} MB).", fontSize = 13.sp, color = c.accent)
        Row(
            Modifier.fillMaxWidth().toggleable(daily, role = Role.Switch) { daily = it; prefs.updateCheck = it }.heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Check for updates once a day", fontSize = 14.sp, color = c.ink, modifier = Modifier.weight(1f))
            Switch(daily, null)
        }
        if (Updater.needsPermission) {
            Text("Android has not allowed Zuspen to install updates.", fontSize = 12.5.sp, color = c.ink2)
            OutlinedButton({ open(Updater.permissionIntent(context)) }, shape = AvxButtonShape) { Text("Open Android's setting") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (update != null) {
                Button({ Updater.install(context, update) }, enabled = !Updater.busy, shape = AvxButtonShape) { Text("Update") }
                TextButton({ open(Intent(Intent.ACTION_VIEW, Uri.parse(update.page))) }) { Text("What's new") }
            } else OutlinedButton({ Updater.check(context) }, enabled = !Updater.busy, shape = AvxButtonShape) { Text("Check for updates") }
        }
        if (Updater.message.isNotEmpty()) Text(
            Updater.message, fontSize = 12.5.sp, color = c.ink2,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}
