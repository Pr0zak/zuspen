package io.github.pr0zak.zuspen.suspension

import android.content.Context
import org.json.JSONObject

/**
 * The forks and shocks Zuspen knows, from `assets/suspension-catalog.json`.
 *
 * Click counts are clicks out from fully closed. An adjuster's [Adjuster.max]
 * is null when the maker does not publish how many clicks it has; a part's
 * [Part.chart] is empty when there is no sourced pressure chart.
 */
data class Catalog(val forks: List<Part>, val shocks: List<Part>) {

    fun fork(id: String?): Part? = forks.firstOrNull { it.id == id }
    fun shock(id: String?): Part? = shocks.firstOrNull { it.id == id }

    /** The parts a new bike starts with. */
    val defaultFork: Part get() = forks.first()
    val defaultShock: Part get() = shocks.first()

    companion object {
        const val ASSET = "suspension-catalog.json"

        /**
         * The bikes the app knew before it chose parts first, with their stock fork and shock,
         * so a setup saved then still loads with the right parts.
         */
        val LEGACY_BIKES = mapOf(
            "pl-carbon-pro" to ("fox36-factory-gripx2" to "fox-floatx-factory"),
            "pl-carbon" to ("fox36-performance-grip" to "fox-float-performance"),
            "px-carbon-pro" to ("fox36-factory-gripx2" to "fox-floatx-factory"),
            "px-carbon" to ("fox36-performance-grip" to "fox-floatx-performance"),
            "pr-carbon-pro" to ("fox36-performance-grip" to "fox-floatx-performance"),
            "pr-carbon" to ("fox-awlhd-rail" to "fox-float-rhythm"),
        )

        @Volatile private var cached: Catalog? = null

        fun load(context: Context): Catalog = cached ?: parse(
            context.assets.open(ASSET).use { it.readBytes().decodeToString() },
        ).also { cached = it }

        fun parse(text: String): Catalog {
            val o = JSONObject(text)
            val forks = o.getJSONArray("forks").let { a -> (0 until a.length()).map { Part.parse(a.getJSONObject(it), fork = true) } }
            val shocks = o.getJSONArray("shocks").let { a -> (0 until a.length()).map { Part.parse(a.getJSONObject(it), fork = false) } }
            require(forks.isNotEmpty() && shocks.isNotEmpty()) { "catalog needs a fork and a shock" }
            require(forks.map { it.id }.toSet().size == forks.size && shocks.map { it.id }.toSet().size == shocks.size) { "part ids repeat" }
            return Catalog(forks, shocks)
        }
    }
}

data class Sag(
    val targetPct: Double,
    /** Fork travel or shock stroke, in mm. */
    val strokeMm: Double,
    val psiStep: Int,
    val psiLo: Int,
    val psiHi: Int,
    val mmStep: Double,
    val what: String,
    val how: String,
    /** A lower maximum pressure (second) from this stroke in mm (first) up. */
    val hiLong: Pair<Double, Int>? = null,
) {
    /** The highest pressure the maker allows at this size. */
    val maxPsi: Int get() = hiLong?.takeIf { strokeMm >= it.first }?.second ?: psiHi
}

/** [angles]: where a lever that turns around a cap points for each position, degrees clockwise from 12 o'clock; empty for a switch. */
data class Lever(val label: String, val positions: List<String>, val angles: List<Float> = emptyList(), val hue: String = "black")

/** Which of the app's drawings shows where a part's dials sit; [id] is its name in the catalog. */
enum class Drawing(val id: String, val fork: Boolean = false) {
    Fork("fork", true),
    /** A downhill fork, with a crown above and below the head tube. */
    DualCrown("fork-dual-crown", true),
    Float("float"), FloatX("float-x"), FloatX2("float-x2"),
    /** To 2026, with the rebound ring round the shock; the 2027 one has a rebound knob at its side. */
    SuperDeluxe("super-deluxe"), SuperDeluxe2027("super-deluxe-2027"), Vivid("vivid"), Deluxe("deluxe"),
}

/** The factory count (null when it depends on the bike) and the maximum of [Spacers] at one size. */
data class SpacerRow(val mm: Double, val stock: Int?, val stockEbike: Int?, val max: Int)

/**
 * What makes a part's air chamber smaller: volume spacers (FOX, Marzocchi) or Bottomless Tokens (RockShox).
 * Values are whole numbers; the shown one is the value over [scale] (10 for tenths of a cubic inch).
 */
data class Spacers(
    /** "Volume spacers", "Bottomless Tokens" or "Token position". */
    val name: String,
    /** "in³" or "cc" when the parts are measured by size, null when they are counted. */
    val unit: String?,
    val scale: Int,
    /** The step the advice uses. */
    val change: Int,
    /** One token that sits in a numbered position. */
    val position: Boolean,
    val rows: List<SpacerRow>,
    val note: String?,
    /** A lower maximum pressure (second) from this many (first) up. */
    val psiHi: Pair<Int, Int>?,
) {
    /** The name inside a sentence; "Bottomless Tokens" is a product name and keeps its capitals. */
    val inText: String get() = if (name.startsWith("Bottomless")) name else name.replaceFirstChar { it.lowercase() }

    /** The name in one word, for the Air tile. */
    val brief: String get() = when {
        position -> "Position"
        name.startsWith("Bottomless") -> "Tokens"
        else -> name.substringAfterLast(' ').replaceFirstChar { it.uppercase() }
    }

    /** "2" or "0.4", without the unit; "—" when not set. */
    fun number(v: Int): String = when {
        v < 0 -> "—"
        v % scale == 0 -> "${v / scale}"
        else -> "${v / scale}.${v % scale}"
    }

    /** "2" or "0.4 in³". */
    fun text(v: Int): String = number(v) + if (unit != null && v >= 0) " $unit" else ""
}

/** A page of the maker's own documentation. */
data class Manual(val label: String, val url: String)

data class Adjuster(
    /** The adjuster's role on its part: hsc, lsc, hsr, lsr, … Also its key in the saved setup. */
    val id: String,
    val short: String,
    /** How advice names it, e.g. "inner LSC knob". */
    val name: String,
    val part: String,
    val max: Int?,
    /** The colour of the real dial: blue, red, black, black-red (black with a red rim), silver (with a blue rim) or gray. */
    val hue: String,
    val outWord: String,
    val inWord: String,
    /** The part's other dial of the same kind, if any: the other half of a concentric pair, or a dial of its own. */
    val partner: String?,
    /** The maker's starting click, when it gives one. */
    val start: Int?,
    val where: String,
    val what: String,
    /** The key that turns it ("3 mm hex") when it is a socket and not a knob. */
    val tool: String? = null,
) {
    /** The outer one of a concentric pair (a ring on most parts, a knob on the Float X2's rebound). */
    val outer: Boolean get() = part.startsWith("outer")
}

/** FOX's starting clicks for an air pressure from [lo] (inclusive) to [hi] psi. */
data class PsiRow(val lo: Int, val hi: Int, val clicks: Map<String, Int>)

/**
 * One row of a pressure chart: rider weight from [min] (inclusive) to [max] lb, and the values to start from.
 * [psiEbike] is the maker's e-bike column, when it prints one.
 */
data class ChartRow(val min: Int, val max: Int, val psi: Int, val clicks: Map<String, Int>, val psiEbike: Int? = null)

/**
 * Starting values as straight lines over rider weight, for the makers that give a formula or a chart per travel
 * (RockShox). [travels] are the fork travels it is for; empty means every size.
 */
data class WeightLines(
    val travels: List<Double>,
    /** By "psi" or adjuster id: weight in lb and value, in order of weight. */
    val lines: Map<String, List<Pair<Double, Double>>>,
    /** Added to the air pressure on an e-bike. */
    val ebikePsi: Int,
    /** Added to the rider's weight on an e-bike before reading the other lines. */
    val ebikeLbs: Int,
) {
    /** The rounded values at a weight; past either end of a line, its end value. */
    fun at(weightLbs: Int, ebike: Boolean): Map<String, Int> = lines.mapValues { (k, line) ->
        val w = (weightLbs + if (ebike) ebikeLbs else 0).toDouble()
        val v = when {
            w <= line.first().first -> line.first().second
            w >= line.last().first -> line.last().second
            else -> {
                val i = line.indexOfLast { it.first <= w }
                val (w0, v0) = line[i]
                val (w1, v1) = line[i + 1]
                v0 + (v1 - v0) * (w - w0) / (w1 - w0)
            }
        }
        Math.round(v).toInt() + if (ebike && k == "psi") ebikePsi else 0
    }
}

data class Part(
    val id: String,
    val fork: Boolean,
    val name: String,
    val short: String,
    val travelMm: Int?,
    val sag: Sag,
    /** Where the air valve is. */
    val airWhere: String,
    /** The colour of the cap over it, as [Adjuster.hue]. */
    val airHue: String,
    val lever: Lever?,
    val adjusters: List<Adjuster>,
    val chart: List<ChartRow>,
    /** Air ("psi") and clicks for a new setup; empty when the catalog gives none. */
    val default: Map<String, Int>,
    /** Starting clicks by air pressure (FOX's shock tables). */
    val reboundByPsi: List<PsiRow>,
    /** "weight": the maker's starting pressure (FOX, RockShox) is the rider's weight in lb as psi. */
    val psiRule: String?,
    /** Travel (fork) or stroke (shock) the part comes in, mm; the first is the catalog's default. */
    val sizes: List<Double>,
    /** A short note shown with the part, e.g. how its starting values were chosen. */
    val note: String? = null,
    val manuals: List<Manual> = emptyList(),
    /** Null when no drawing fits the part. */
    val drawing: Drawing? = null,
    /** Starting values by weight, one entry per group of travels; empty when the part uses [chart] or [reboundByPsi]. */
    val byWeight: List<WeightLines> = emptyList(),
    val spacers: Spacers? = null,
) {
    /** The spacer limits at this part's travel or stroke; null when the maker gives none for it. */
    val spacerRow: SpacerRow? get() = spacers?.rows?.firstOrNull { it.mm == sag.strokeMm }

    /** The maker's factory count at this size, or [Setup.UNSET]. */
    fun stockSpacers(ebike: Boolean): Int = spacerRow?.let { (if (ebike) it.stockEbike else null) ?: it.stock } ?: Setup.UNSET

    /** The highest pressure the maker allows at this size with [spacers] fitted. */
    fun maxPsi(spacers: Int): Int = minOf(sag.maxPsi, this.spacers?.psiHi?.takeIf { spacers >= it.first }?.second ?: Int.MAX_VALUE)

    /** The starting values for a weight at this part's travel (the nearest listed one), or none. */
    fun atWeight(weightLbs: Int, ebike: Boolean): Map<String, Int> =
        byWeight.minByOrNull { l -> l.travels.minOfOrNull { kotlin.math.abs(it - sag.strokeMm) } ?: 0.0 }?.at(weightLbs, ebike) ?: emptyMap()

    /** This part at [mm] of fork travel or shock stroke; null keeps the catalog's. */
    fun sized(mm: Double?): Part {
        if (mm == null || !mm.isFinite() || mm == sag.strokeMm) return this
        // Fork travel 60-250 mm, shock stroke 20-120 mm; anything else is not a real size.
        if (mm !in (if (fork) 60.0..250.0 else 20.0..120.0)) return this
        return copy(sag = sag.copy(strokeMm = mm), travelMm = if (fork) mm.toInt() else travelMm)
    }

    /** The starting clicks for an air pressure, if the part has such a table. */
    fun byPsi(psi: Int): Map<String, Int>? = reboundByPsi.firstOrNull { psi >= it.lo && psi < it.hi }?.clicks

    fun adjuster(id: String): Adjuster? = adjusters.firstOrNull { it.id == id }

    /** The chart row for a rider weight; below or above the chart, its first or last row. Null without a chart. */
    fun chartRow(weightLbs: Int): ChartRow? =
        chart.firstOrNull { weightLbs >= it.min && weightLbs < it.max }
            ?: if (chart.isEmpty()) null else if (weightLbs < chart.first().min) chart.first() else chart.last()

    companion object {
        fun parse(o: JSONObject, fork: Boolean): Part {
            val s = o.getJSONObject("sag")
            val adj = o.getJSONArray("adjusters").let { a ->
                (0 until a.length()).map { i ->
                    val j = a.getJSONObject(i)
                    Adjuster(
                        id = j.getString("id"), short = j.getString("short"), name = j.optString("name").ifBlank { j.getString("short") },
                        part = j.optString("part", "knob"),
                        max = if (j.isNull("max") || !j.has("max")) null else j.getInt("max"),
                        hue = j.optString("hue", "black"), outWord = j.getString("out"), inWord = j.getString("in"),
                        partner = j.optString("partner").ifBlank { null },
                        start = if (j.has("start") && !j.isNull("start")) j.getInt("start") else null,
                        where = j.optString("where"), what = j.optString("what"),
                        tool = j.str("tool"),
                    )
                }
            }
            val chart = o.optJSONArray("chart")?.let { a ->
                (0 until a.length()).map { i ->
                    val r = a.getJSONObject(i)
                    val clicks = r.keys().asSequence().filter { it !in setOf("min", "max", "psi", "psi_ebike") }.associateWith { r.getInt(it) }
                    ChartRow(r.getInt("min"), r.getInt("max"), r.getInt("psi"), clicks, if (r.has("psi_ebike")) r.getInt("psi_ebike") else null)
                }
            } ?: emptyList()
            val ids = adj.map { it.id }
            val default = o.optJSONObject("default")?.let { d -> d.keys().asSequence().associateWith { d.getInt(it) } } ?: emptyMap()
            require(default.keys.all { it == "psi" || it in ids }) { "${o.optString("id")}: default names an unknown adjuster" }
            val byPsi = o.optJSONArray("rebound_by_psi")?.let { a ->
                (0 until a.length()).map { i ->
                    val r = a.getJSONObject(i)
                    PsiRow(r.getInt("lo"), r.getInt("hi"), r.keys().asSequence().filter { it != "lo" && it != "hi" }.associateWith { r.getInt(it) })
                }
            } ?: emptyList()
            require(byPsi.all { r -> r.clicks.keys.all { it in ids } }) { "${o.optString("id")}: rebound_by_psi names an unknown adjuster" }
            val byWeight = o.optJSONArray("by_weight")?.let { a ->
                (0 until a.length()).map { i ->
                    val r = a.getJSONObject(i)
                    val lines = r.getJSONObject("lines").let { l ->
                        l.keys().asSequence().associateWith { k ->
                            l.getJSONArray(k).let { p -> (0 until p.length()).map { n -> p.getJSONArray(n).let { it.getDouble(0) to it.getDouble(1) } } }
                        }
                    }
                    require(lines.keys.all { it == "psi" || it in ids }) { "${o.optString("id")}: by_weight names an unknown adjuster" }
                    require(lines.values.all { l -> l.isNotEmpty() && l.zipWithNext().all { (x, y) -> x.first < y.first } }) { "${o.optString("id")}: by_weight is not in order of weight" }
                    WeightLines(
                        r.optJSONArray("travels")?.let { t -> (0 until t.length()).map { t.getDouble(it) } } ?: emptyList(),
                        lines, r.optInt("ebike_psi", 0), r.optInt("ebike_lbs", 0),
                    )
                }
            } ?: emptyList()
            require(ids.size == ids.toSet().size) { "${o.optString("id")}: adjuster ids repeat" }
            for (a in adj) require(a.partner == null || a.partner in ids) { "${o.optString("id")}: ${a.id} partner ${a.partner} missing" }
            for (r in chart) require(r.clicks.keys.all { it in ids }) { "${o.optString("id")}: chart names an unknown adjuster" }
            return Part(
                id = o.getString("id"), fork = fork, name = o.getString("name"), short = o.optString("short").ifBlank { o.getString("name") },
                travelMm = o.optInt("travel_mm", 0).takeIf { it > 0 },
                sag = Sag(s.getDouble("target_pct"), s.getDouble("stroke_mm"), s.getInt("psi_step"), s.getInt("psi_lo"), s.getInt("psi_hi"),
                    s.getDouble("mm_step"), s.getString("what"), s.getString("how"),
                    s.optJSONObject("psi_hi_long")?.let { it.getDouble("from_mm") to it.getInt("psi") }),
                airWhere = o.optString("air_where").ifBlank { "Air valve" },
                airHue = o.optString("air_hue", "black"),
                lever = o.optJSONObject("lever")?.let { l ->
                    val positions = l.getJSONArray("positions").let { a -> (0 until a.length()).map { a.getString(it) } }
                    val angles = l.optJSONArray("angles")?.let { a -> (0 until a.length()).map { a.getDouble(it).toFloat() } } ?: emptyList()
                    require(angles.isEmpty() || angles.size == positions.size) { "${o.optString("id")}: lever angles do not match its positions" }
                    Lever(l.getString("label"), positions, angles, l.optString("hue", "black"))
                },
                adjusters = adj,
                chart = chart,
                default = default,
                reboundByPsi = byPsi,
                psiRule = o.optString("psi_rule").ifBlank { null },
                sizes = o.optJSONArray("sizes")?.let { a -> (0 until a.length()).map { a.getDouble(it) } }
                    ?: listOf(s.getDouble("stroke_mm")),
                note = o.optString("note").ifBlank { null },
                manuals = o.optJSONArray("manuals")?.let { a ->
                    (0 until a.length()).map { i -> a.getJSONObject(i).let { Manual(it.getString("label"), it.getString("url")) } }
                } ?: emptyList(),
                drawing = o.str("drawing")?.let { d ->
                    requireNotNull(Drawing.entries.firstOrNull { it.id == d }) { "${o.optString("id")}: unknown drawing $d" }
                        .also { require(it.fork == fork) { "${o.optString("id")}: drawing $d is for the other end" } }
                },
                byWeight = byWeight,
                spacers = o.optJSONObject("spacers")?.let { sp ->
                    Spacers(
                        name = sp.getString("name"), unit = sp.str("unit"), scale = sp.optInt("scale", 1), change = sp.optInt("change", 1),
                        position = sp.optBoolean("position"),
                        rows = sp.getJSONArray("rows").let { a ->
                            (0 until a.length()).map { i ->
                                val r = a.getJSONObject(i)
                                fun n(k: String) = if (r.has(k)) r.getInt(k) else null
                                SpacerRow(r.getDouble("mm"), n("stock"), n("stock_ebike"), r.getInt("max")).also {
                                    require((it.stock ?: 0) in 0..it.max && (it.stockEbike ?: 0) in 0..it.max) { "${o.optString("id")}: factory spacers above the maximum" }
                                }
                            }
                        },
                        note = sp.str("note"),
                        psiHi = sp.optJSONObject("psi_hi")?.let { it.getInt("from") to it.getInt("psi") },
                    )
                },
            )
        }
    }
}
