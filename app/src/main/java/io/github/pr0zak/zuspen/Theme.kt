package io.github.pr0zak.zuspen

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp

/**
 * Design tokens, carried over from ZevoSync. [Palettes] sets Zuspen's own
 * ground, text and accent on top of these.
 */
@Immutable
data class AvxColors(
    val dark: Boolean,
    val app: Color, val panel: Color, val panel2: Color, val line: Color,
    val ink: Color, val ink2: Color, val mute: Color,
    val accent: Color, val accentInk: Color, val accentSoft: Color,
    val you: Color, val motor: Color, val hr: Color, val alt: Color,
    val good: Color, val warn: Color, val crit: Color,
    /**
     * Assist levels 0..5 (Off, Eco, Trail, Turbo, Auto, Boost): one violet ramp from Eco
     * to Boost, Auto neutral, so no level shares a colour with power, brand or warnings.
     */
    val assist: List<Color>,
    val mapBg: Color, val topo: Color,
    /** Heart-rate zones Z1..Z5: five steps of one red, as on the web (--z1..--z5). */
    val zones: List<Color>,
    /** Battery drain per mile (--drain) and its low → high map ramp. */
    val drain: Color, val drainRamp: List<Color>,
    /** Route ramps, low → high, the web dashboard's speed ramp and a neutral elevation ramp. */
    val speedRamp: List<Color>, val altRamp: List<Color>,
)

val DarkTokens = AvxColors(
    dark = true,
    app = Color(0xFF0E1211), panel = Color(0xFF151A18), panel2 = Color(0xFF1C2320), line = Color(0xFF26302C),
    ink = Color(0xFFE8EDE9), ink2 = Color(0xFFA6B1AC), mute = Color(0xFF84918B),
    accent = Color(0xFF4FD6A0), accentInk = Color(0xFF04261A), accentSoft = Color(0x244FD6A0),
    you = Color(0xFF7CB8FF), motor = Color(0xFFFF8A3D), hr = Color(0xFFFF6B6B), alt = Color(0xFF8F9D97),
    good = Color(0xFF4FD6A0), warn = Color(0xFFFFB54A), crit = Color(0xFFFF6B6B),
    assist = listOf(Color(0xFF5B6560), Color(0xFFB9A7FF), Color(0xFF9A7CFF), Color(0xFFC45CF0), Color(0xFFD0D8D4), Color(0xFFFF4FA8)),
    mapBg = Color(0xFF101614), topo = Color(0x10A0BEAF),
    zones = listOf(Color(0xFFA33A3A), Color(0xFFC45050), Color(0xFFE66767), Color(0xFFF39D99), Color(0xFFFBD0CC)),
    drain = Color(0xFFE9C84A), drainRamp = listOf(Color(0xFF6B5714), Color(0xFFE9C84A), Color(0xFFFFF3C4)),
    speedRamp = listOf(Color(0xFF1F5F49), Color(0xFF4FD6A0), Color(0xFFD6F7E9)),
    altRamp = listOf(Color(0xFF3A4541), Color(0xFF8F9D97), Color(0xFFE3EBE7)),
)

val LightTokens = AvxColors(
    dark = false,
    app = Color(0xFFF6F8F7), panel = Color(0xFFFFFFFF), panel2 = Color(0xFFEEF2F0), line = Color(0xFFDDE3E0),
    ink = Color(0xFF0F1513), ink2 = Color(0xFF4A5551), mute = Color(0xFF5F6A66),
    accent = Color(0xFF0E8A5F), accentInk = Color(0xFFFFFFFF), accentSoft = Color(0x1A0E8A5F),
    you = Color(0xFF2A6FD6), motor = Color(0xFFE0621F), hr = Color(0xFFD03B3B), alt = Color(0xFF6F7C77),
    good = Color(0xFF0E8A5F), warn = Color(0xFFC98600), crit = Color(0xFFD03B3B),
    assist = listOf(Color(0xFFA9B2AE), Color(0xFF8A73E0), Color(0xFF6A45D6), Color(0xFFA52FC9), Color(0xFF4A5551), Color(0xFFD6247F)),
    mapBg = Color(0xFFE4EBE7), topo = Color(0x101E4637),
    zones = listOf(Color(0xFFEC958E), Color(0xFFE66D68), Color(0xFFD23A39), Color(0xFFA82A2A), Color(0xFF721313)),
    drain = Color(0xFF9A7B00), drainRamp = listOf(Color(0xFFF3E3A2), Color(0xFFC49A00), Color(0xFF5E4400)),
    speedRamp = listOf(Color(0xFFB9E6D4), Color(0xFF0E8A5F), Color(0xFF053D29)),
    altRamp = listOf(Color(0xFFD3DBD7), Color(0xFF6F7C77), Color(0xFF2B3431)),
)

/**
 * Zuspen's theme options, each a dark and a light set. The base sets above keep the
 * colours the screen does not theme (rider, motor, zones); these change the ground,
 * panels, text and the brand accent. "valve" matches the Valve Z logo.
 */
object Palettes {
    data class Option(val id: String, val name: String, val dark: AvxColors, val light: AvxColors)

    /** Near-black like the logo's valve cap, lime accent, teal for the light set's accent. */
    val Valve = Option(
        "valve", "Valve",
        dark = DarkTokens.copy(
            app = Color(0xFF111316), panel = Color(0xFF181B20), panel2 = Color(0xFF20242A), line = Color(0xFF2C3139),
            ink = Color(0xFFE8EAEE), ink2 = Color(0xFFA9AFB8), mute = Color(0xFF8A919B),
            accent = Color(0xFFC6F432), accentInk = Color(0xFF14161B), accentSoft = Color(0x26C6F432),
            good = Color(0xFFC6F432),
        ),
        light = LightTokens.copy(
            app = Color(0xFFF5F6F3), panel = Color(0xFFFFFFFF), panel2 = Color(0xFFECEFEA), line = Color(0xFFDADFD7),
            ink = Color(0xFF14161B), ink2 = Color(0xFF474D55), mute = Color(0xFF5E646C),
            accent = Color(0xFF1E6B66), accentInk = Color(0xFFFFFFFF), accentSoft = Color(0x33C6F432),
            good = Color(0xFF1E6B66),
        ),
    )

    /** The logo's teal as the ground, lime accent. */
    val Teal = Option(
        "teal", "Teal",
        dark = DarkTokens.copy(
            app = Color(0xFF0B1C1B), panel = Color(0xFF112725), panel2 = Color(0xFF17312E), line = Color(0xFF214340),
            ink = Color(0xFFE6F0EE), ink2 = Color(0xFFA3BAB7), mute = Color(0xFF86A09C),
            accent = Color(0xFFC6F432), accentInk = Color(0xFF0B1C1B), accentSoft = Color(0x26C6F432),
            good = Color(0xFFC6F432),
        ),
        light = LightTokens.copy(
            app = Color(0xFFEEF5F4), panel = Color(0xFFFFFFFF), panel2 = Color(0xFFE0EDEB), line = Color(0xFFCADDDA),
            ink = Color(0xFF0B1C1B), ink2 = Color(0xFF3E5653), mute = Color(0xFF55706C),
            accent = Color(0xFF1E6B66), accentInk = Color(0xFFFFFFFF), accentSoft = Color(0x261E6B66),
            good = Color(0xFF1E6B66),
        ),
    )

    /** Warm stone ground, teal accent with lime kept for highlights; light-first. */
    val Stone = Option(
        "stone", "Stone",
        dark = DarkTokens.copy(
            app = Color(0xFF171614), panel = Color(0xFF201E1B), panel2 = Color(0xFF2A2723), line = Color(0xFF38342E),
            ink = Color(0xFFEDEAE4), ink2 = Color(0xFFB3ADA3), mute = Color(0xFF948E84),
            accent = Color(0xFF5CC2B8), accentInk = Color(0xFF0E2422), accentSoft = Color(0x265CC2B8),
            good = Color(0xFF5CC2B8),
        ),
        light = LightTokens.copy(
            app = Color(0xFFF3F1EA), panel = Color(0xFFFFFDF8), panel2 = Color(0xFFE9E5DA), line = Color(0xFFD9D3C5),
            ink = Color(0xFF1C1A17), ink2 = Color(0xFF4F4A42), mute = Color(0xFF686257),
            accent = Color(0xFF1E6B66), accentInk = Color(0xFFFFFFFF), accentSoft = Color(0x40C6F432),
            good = Color(0xFF1E6B66),
        ),
    )

    val all = listOf(Valve, Teal, Stone)
    fun of(id: String) = all.firstOrNull { it.id == id } ?: Valve
}

val LocalAvx = staticCompositionLocalOf { Palettes.Valve.dark }

/** The current token set: `Avx.c.accent`, `Avx.c.motor`, … */
object Avx {
    val c: AvxColors @Composable get() = LocalAvx.current
}

/** Condensed instrument numerals (Saira Semi Condensed, OFL, bundled in res/font). */
val NumFont = FontFamily(
    Font(R.font.saira_medium, FontWeight.Medium),
    Font(R.font.saira_semibold, FontWeight.SemiBold),
    Font(R.font.saira_bold, FontWeight.Bold),
)

/** Mono labels (JetBrains Mono Medium, OFL, bundled in res/font). */
val MonoFont = FontFamily(Font(R.font.jetbrains_mono_medium, FontWeight.Medium))

/** The rounded square every button, switch and chip uses, matching the cards (14 dp) at button size. */
val AvxButtonShape = androidx.compose.foundation.shape.RoundedCornerShape(androidx.compose.ui.unit.Dp(12f))

/** Text styles shared by every screen. */
object AvxType {
    /** A small sentence-case label above a value: "Battery now". */
    val label = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp)
    val mono = TextStyle(fontFamily = MonoFont, fontWeight = FontWeight.Medium, fontSize = 12.sp)
    fun num(size: Int, weight: FontWeight = FontWeight.SemiBold) =
        TextStyle(
            fontFamily = NumFont, fontWeight = weight, fontSize = size.sp, lineHeight = (size * 1.0f).sp,
            // Saira's tall ascent/descent would pad big numbers; trim to the line.
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
        )
}

/** Static colours for places without a composition (kept for older call sites). */
object Palette {
    val Green = Color(0xFF4FD6A0)
    val Amber = Color(0xFFFFB54A)
    val Red = Color(0xFFFF6B6B)
    val Blue = Color(0xFF7CB8FF)
}

private fun scheme(t: AvxColors) = if (t.dark) darkColorScheme(
    primary = t.accent, onPrimary = t.accentInk,
    primaryContainer = t.panel2, onPrimaryContainer = t.accent,
    secondary = t.you, onSecondary = Color(0xFF0B2240),
    secondaryContainer = Color(0xFF22344F), onSecondaryContainer = Color(0xFFD3E4FF),
    background = t.app, onBackground = t.ink,
    surface = t.app, onSurface = t.ink,
    surfaceVariant = t.panel2, onSurfaceVariant = t.ink2,
    surfaceContainerLowest = t.app, surfaceContainerLow = t.panel,
    surfaceContainer = t.panel, surfaceContainerHigh = t.panel2, surfaceContainerHighest = t.panel2,
    outline = t.line, outlineVariant = t.line,
    error = t.crit,
) else lightColorScheme(
    primary = t.accent, onPrimary = t.accentInk,
    primaryContainer = t.panel2, onPrimaryContainer = t.accent,
    secondary = t.you, onSecondary = Color.White,
    secondaryContainer = Color(0xFFD7E6FB), onSecondaryContainer = Color(0xFF0B2240),
    background = t.app, onBackground = t.ink,
    surface = t.app, onSurface = t.ink,
    surfaceVariant = t.panel2, onSurfaceVariant = t.ink2,
    surfaceContainerLowest = t.panel, surfaceContainerLow = t.panel,
    surfaceContainer = t.panel, surfaceContainerHigh = t.panel2, surfaceContainerHighest = t.panel2,
    outline = t.line, outlineVariant = t.line,
    error = t.crit,
)

/** Light, dark, or as the phone is set ("system"), from Settings. Compose state, so the app redraws on change. */
object ThemeMode {
    var choice by androidx.compose.runtime.mutableStateOf("system")
    /** The theme option's id ([Palettes]). */
    var palette by androidx.compose.runtime.mutableStateOf("valve")
}

@Composable
fun ZuspenTheme(content: @Composable () -> Unit) {
    val dark = when (ThemeMode.choice) { "light" -> false; "dark" -> true; else -> isSystemInDarkTheme() }
    val p = Palettes.of(ThemeMode.palette)
    val t = if (dark) p.dark else p.light
    AssistColors.tokens = t
    CompositionLocalProvider(LocalAvx provides t) {
        MaterialTheme(colorScheme = scheme(t), content = content)
    }
}

/**
 * Assist-level colours, the concept's a0..a5: one colour per level on the
 * map, the charts and the ride lists. Follows the theme (set by [ZuspenTheme])
 * so the map's colour callbacks, which run outside composition, match it.
 */
object AssistColors {
    @Volatile internal var tokens: AvxColors = DarkTokens
    val Off: Color get() = tokens.assist[0]
    /** By mode name as BikeBle reports it. */
    fun of(name: String): Color = when (name) {
        "Eco" -> of(1); "Trail" -> of(2); "Turbo" -> of(3); "Auto" -> of(4); "Boost" -> of(5); else -> of(0)
    }
    /** By the level number in ride files / the bike (0 Off, 1 Eco, 2 Trail, 3 Turbo, 4 Auto, 5 Boost). */
    fun of(level: Int?): Color = tokens.assist[if (level != null && level in 1..5) level else 0]
    fun name(level: Int?): String = when (level) {
        0 -> "Off"; 1 -> "Eco"; 2 -> "Trail"; 3 -> "Turbo"; 4 -> "Auto"; 5 -> "Boost"; null -> "—"; else -> "Level $level"
    }
}
