package io.github.pr0zak.zuspen

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PedalBike
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.pr0zak.zuspen.suspension.Catalog
import io.github.pr0zak.zuspen.suspension.Kit
import io.github.pr0zak.zuspen.suspension.Part

/** The pages of the main screen, in the order of the bar at the bottom. */
internal enum class HomeTab(val label: String, val icon: ImageVector) {
    Dials("Dials", Icons.Filled.Speed),
    Sag("Sag", Icons.Filled.Straighten),
    Symptoms("Symptoms", Icons.Filled.Build),
    Ask("Ask AI", Icons.Filled.AutoAwesome),
}

/** One of the rider's bikes in the switcher: its name, and its fork and shock. */
internal data class BikeEntry(val id: String, val name: String, val parts: String)

/** "FOX 36 GRIP X2 · FOX Float X". */
internal fun Kit.shortText(): String = "${fork.short} · ${shock.short}"

internal val barInsets: WindowInsets @Composable get() = WindowInsets.systemBars.union(WindowInsets.displayCutout)

/** The app's icon, drawn from the launcher icon's layers. */
@Composable
internal fun AppLogo(size: Dp) {
    Box(Modifier.size(size).clip(RoundedCornerShape(size * 0.225f)).background(Color(0xFF1E6B66)), contentAlignment = Alignment.Center) {
        // The launcher layer keeps a wide margin for the phone's icon mask, which is not needed here.
        Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.requiredSize(size * 1.2f))
    }
}

/** The logo, the bike in use (tap for the others, or to change this one) and Settings. */
@Composable
internal fun HomeHeader(
    bikes: List<BikeEntry>, bikeId: String,
    onSwitch: (String) -> Unit, onAdd: () -> Unit, onEdit: () -> Unit, onRider: () -> Unit, onSettings: () -> Unit,
) {
    val c = Avx.c
    var open by remember { mutableStateOf(false) }
    val now = bikes.firstOrNull { it.id == bikeId }
    val update = Updater.available
    Column(Modifier.background(c.app)) {
    Row(
        Modifier.fillMaxWidth().background(c.app).windowInsetsPadding(barInsets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppLogo(40.dp)
        Box(Modifier.weight(1f).padding(start = 4.dp)) {
            Column(
                Modifier.clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button, onClickLabel = "Switch or edit bikes") { open = true }
                    .heightIn(min = 48.dp).padding(horizontal = 6.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(now?.name.orEmpty(), style = AvxType.num(21, FontWeight.Bold), color = c.ink, maxLines = 1,
                        overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    Icon(Icons.Filled.KeyboardArrowDown, null, tint = c.accent, modifier = Modifier.size(22.dp))
                }
                Text(now?.parts.orEmpty(), fontSize = 12.sp, lineHeight = 15.sp, color = c.ink2, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            DropdownMenu(
                open, { open = false }, Modifier.widthIn(min = 260.dp), shape = RoundedCornerShape(16.dp), containerColor = c.panel,
                border = androidx.compose.foundation.BorderStroke(1.dp, c.line),
            ) {
                fun act(f: () -> Unit) { open = false; f() }
                bikes.forEach { b ->
                    val on = b.id == bikeId
                    DropdownMenuItem(
                        text = {
                            Column(Modifier.padding(vertical = 6.dp)) {
                                Text(b.name, fontWeight = FontWeight.SemiBold, color = if (on) c.accent else c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(b.parts, fontSize = 12.sp, lineHeight = 16.sp, color = c.ink2)
                            }
                        },
                        leadingIcon = { if (on) Icon(Icons.Filled.Check, "In use", tint = c.accent) },
                        onClick = { act { onSwitch(b.id) } },
                        modifier = if (on) Modifier.background(c.accentSoft) else Modifier,
                    )
                }
                HorizontalDivider(Modifier.padding(vertical = 4.dp), color = c.line)
                listOf(
                    Triple("Add a bike", Icons.Filled.Add, onAdd),
                    Triple("Edit this bike", Icons.Filled.PedalBike, onEdit),
                    Triple("Rider and starting values", Icons.Filled.Person, onRider),
                ).forEach { (label, icon, f) ->
                    DropdownMenuItem({ Text(label, color = c.ink) }, { act(f) }, leadingIcon = { Icon(icon, null, tint = c.ink2) })
                }
            }
        }
        IconButton(onClick = onSettings) { Icon(Icons.Filled.Settings, "Settings", tint = c.ink2) }
    }
        if (update != null) Text(
            "Zuspen ${update.version} is available", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = c.accent,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp).clip(RoundedCornerShape(12.dp)).background(c.accentSoft)
                .clickable(role = Role.Button, onClickLabel = "Open Settings", onClick = onSettings).heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 14.dp),
        )
    }
}

@Composable
internal fun HomeBar(tab: HomeTab, onTab: (HomeTab) -> Unit) {
    val c = Avx.c
    // The labels stop growing where four of them still fit side by side.
    val grow = LocalDensity.current.fontScale.let { it.coerceAtMost(1.2f) / it }
    Column(Modifier.fillMaxWidth().background(c.panel)) {
        HorizontalDivider(color = c.line)
        Row(Modifier.fillMaxWidth().windowInsetsPadding(barInsets.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)).selectableGroup()) {
            HomeTab.entries.forEach { t ->
                val on = t == tab
                Column(
                    Modifier.weight(1f).selectable(selected = on, role = Role.Tab) { onTab(t) }.heightIn(min = 56.dp).padding(vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    Icon(t.icon, null, tint = if (on) c.accent else c.ink2, modifier = Modifier.size(22.dp))
                    Text(t.label, fontSize = (12 * grow).sp, lineHeight = (16 * grow).sp, fontWeight = FontWeight.SemiBold, color = if (on) c.accent else c.ink2,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** What the rider entered on a new phone. */
internal data class FirstBike(val name: String, val forkId: String, val shockId: String, val weightLbs: Int, val ebike: Boolean)

/** A new phone: asks for the rider's fork, shock and weight before showing any dials. */
@Composable
internal fun FirstBikeScreen(catalog: Catalog, onDone: (FirstBike) -> Unit) {
    val c = Avx.c
    val context = LocalContext.current
    val prefs = remember(context) { Prefs(context) }
    var forkId by rememberSaveable { mutableStateOf<String?>(null) }
    var shockId by rememberSaveable { mutableStateOf<String?>(null) }
    var weight by rememberSaveable { mutableIntStateOf(180) }
    var ebike by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    Column(
        Modifier.fillMaxSize().background(c.app).windowInsetsPadding(barInsets).imePadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 24.dp),
    ) {
        AppLogo(72.dp)
        Spacer(Modifier.height(16.dp))
        Text("Set up your bike", style = AvxType.num(32, FontWeight.Bold), color = c.ink)
        Spacer(Modifier.height(6.dp))
        Text("Pick your fork and shock to see starting air pressure and clicks.", fontSize = 14.5.sp, lineHeight = 21.sp, color = c.ink2)
        Spacer(Modifier.height(18.dp))
        PartPicker("Fork", "Choose a fork", catalog.forks, forkId) { forkId = it }
        Spacer(Modifier.height(14.dp))
        PartPicker("Shock", "Choose a shock", catalog.shocks, shockId) { shockId = it }
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Weight with gear", fontSize = 13.sp, color = c.ink2, modifier = Modifier.weight(1f))
            Num("${Units.weight(weight)}", 24, unit = Units.weightUnit, color = c.accent)
        }
        WeightSlider(weight) { weight = it }
        Segmented(listOf("lb" to "Pounds (lb)", "kg" to "Kilograms (kg)"), Units.weightUnit) { (it == "kg").let { m -> Units.metric = m; prefs.metric = m } }
        Spacer(Modifier.height(16.dp))
        Text("Bike type", fontSize = 13.sp, color = c.ink2)
        Spacer(Modifier.height(6.dp))
        Segmented(listOf("no" to "Bike", "yes" to "E-bike"), if (ebike) "yes" else "no") { ebike = it == "yes" }
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(name, { name = it }, singleLine = true, label = { Text("Bike name (optional)") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { onDone(FirstBike(name.trim(), forkId!!, shockId!!, weight, ebike)) }, enabled = forkId != null && shockId != null,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(14.dp),
        ) { Text("Show starting values", fontWeight = FontWeight.SemiBold) }
    }
}

/** A labelled field that opens the list of parts, under a heading per maker. */
@Composable
internal fun PartPicker(label: String, hint: String, parts: List<Part>, picked: String?, onPick: (String) -> Unit) {
    val c = Avx.c
    var open by remember { mutableStateOf(false) }
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    Column {
    Text(label, fontSize = 13.sp, color = c.ink2)
    Spacer(Modifier.height(6.dp))
    Box {
        val shape = RoundedCornerShape(14.dp)
        Row(
            Modifier.fillMaxWidth().clip(shape).background(c.panel).border(1.dp, c.line, shape)
                .clickable(role = Role.DropdownList, onClickLabel = hint) { focus.clearFocus(); open = true }.heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(parts.firstOrNull { it.id == picked }?.name ?: hint, color = if (picked == null) c.ink2 else c.ink, modifier = Modifier.weight(1f))
            Icon(Icons.Filled.KeyboardArrowDown, null, tint = c.accent)
        }
        // A menu as tall as the screen runs under the navigation bar, and its last rows cannot be reached.
        val tallest = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * 0.6f).dp
        DropdownMenu(open, { open = false }, Modifier.heightIn(max = tallest), shape = shape, containerColor = c.panel, border = androidx.compose.foundation.BorderStroke(1.dp, c.line)) {
            // The maker is the first word of every name in the catalog.
            for ((maker, list) in parts.groupBy { it.name.substringBefore(' ') }) {
              Text(maker, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = c.ink2, modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 2.dp).semantics { heading() })
              list.forEach { p ->
                DropdownMenuItem(
                    { Text(p.name.substringAfter(' '), color = if (p.id == picked) c.accent else c.ink) }, { onPick(p.id); open = false },
                    trailingIcon = { if (p.id == picked) Icon(Icons.Filled.Check, "Picked", tint = c.accent, modifier = Modifier.width(20.dp)) },
                )
              }
            }
        }
    }
    }
}
