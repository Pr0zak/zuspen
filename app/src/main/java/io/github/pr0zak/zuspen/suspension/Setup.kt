package io.github.pr0zak.zuspen.suspension

import org.json.JSONObject
import kotlin.math.abs

/** The fork and shock on one bike, from the catalog, at the bike's travel and stroke. */
data class Kit(val fork: Part, val shock: Part) {
    /** Every click adjuster: the fork's, then the shock's. */
    val adjs: List<Adj> = fork.adjusters.map { Adj(true, it) } + shock.adjusters.map { Adj(false, it) }

    fun adj(key: String): Adj? = adjs.firstOrNull { it.key.equals(key, ignoreCase = true) }
    fun adj(fork: Boolean, id: String): Adj? = adjs.firstOrNull { it.fork == fork && it.a.id == id }
    fun part(fork: Boolean): Part = if (fork) this.fork else shock

    /** The other dial of a pair, if any. */
    fun partner(a: Adj): Adj? = a.a.partner?.let { adj(a.fork, it) }

    /** Where this pair's setup is kept when the bike gets another fork or shock. */
    val key: String get() = "${fork.id}|${shock.id}"
}

/** The string at [k], or null when it is missing, JSON null or blank (Android's optString gives "null" for JSON null). */
fun JSONObject.str(k: String): String? = if (!has(k) || isNull(k)) null else optString(k).ifBlank { null }

/** The rear wheel setups a rider can pick. */
val WHEELS = listOf("29", "27.5", "mullet")

/**
 * The fork [forkId] and shock [shockId], at [travel] mm of fork travel and [stroke] mm of shock
 * stroke when given. An unknown or missing part is the catalog's default.
 */
fun Catalog.kit(forkId: String? = null, shockId: String? = null, travel: Double? = null, stroke: Double? = null): Kit =
    Kit((fork(forkId) ?: defaultFork).sized(travel), (shock(shockId) ?: defaultShock).sized(stroke))

/** The kit a saved setup (or one bike's entry in it) belongs to; a setup saved by bike model uses that model's parts. */
fun Catalog.kitOf(o: JSONObject): Kit {
    val legacy = Catalog.LEGACY_BIKES[o.str("bike")]
    fun mm(k: String) = o.optDouble(k).takeIf { it.isFinite() && it > 0 }
    return kit(
        o.str("fork_part") ?: legacy?.first,
        o.str("shock_part") ?: legacy?.second,
        mm("fork_travel_mm"), mm("shock_stroke_mm"),
    )
}

/** One click adjuster on one part. [key] ("fork_hsc") is how Ask AI and the setup JSON name it. */
data class Adj(val fork: Boolean, val a: Adjuster) {
    val side: String get() = if (fork) "fork" else "shock"
    val key: String get() = "${side}_${a.id}"
    val label: String get() = "${if (fork) "Fork" else "Shock"} ${a.short}"
    val max: Int? get() = a.max
    /** Rebound knobs speed up when opened; compression knobs soften. */
    val rebound: Boolean get() = a.outWord == "faster"

    /** [d] clicks, held to one on a dial with so few clicks that each is a large step (RockShox's five positions). */
    fun turnBy(d: Int): Int = if ((a.max ?: 99) <= 4) d.coerceIn(-1, 1) else d
}

/**
 * The rider's working setup: air and clicks by [Adj.key]. [lever] is the shock lever's
 * position and [forkLever] the fork's, when the part has one.
 */
data class Setup(
    val weightLbs: Int = 180,
    val style: String = "balanced",
    val wheel: String = "29",
    val forkPsi: Int,
    val shockPsi: Int,
    val clicks: Map<String, Int>,
    val lever: String? = null,
    val forkLever: String? = null,
    /** An e-bike: starting fork pressure from the maker's e-bike column. */
    val ebike: Boolean = false,
) {
    fun lever(fork: Boolean): String? = if (fork) forkLever else lever
    fun withLever(fork: Boolean, v: String): Setup = if (fork) copy(forkLever = v) else copy(lever = v)

    /** Clicks out; [UNSET] when no source gives a starting value and the rider has not set it. */
    fun get(a: Adj): Int = clicks[a.key] ?: UNSET

    /** The value as shown: "—" while unset. */
    fun shown(a: Adj): String = clicksText(get(a))
    fun psi(fork: Boolean): Int = if (fork) forkPsi else shockPsi

    /** [a] set to [v], kept between 0 and the adjuster's clicks (or 99 when the maker does not say). */
    fun with(a: Adj, v: Int): Setup = copy(clicks = clicks + (a.key to v.coerceIn(0, a.max ?: 99)))

    /** [a] back to not set. */
    fun unset(a: Adj): Setup = copy(clicks = clicks + (a.key to UNSET))

    companion object {
        /** A dial with no known value. Saved as -1. */
        const val UNSET = -1
    }

    fun withPsi(kit: Kit, fork: Boolean, v: Int): Setup {
        val s = kit.part(fork).sag
        val x = v.coerceIn(s.psiLo, s.maxPsi)
        return if (fork) copy(forkPsi = x) else copy(shockPsi = x)
    }

    /** Both pressures inside what the maker allows for [kit] at its travel and stroke. */
    fun withinLimits(kit: Kit): Setup = withPsi(kit, true, forkPsi).withPsi(kit, false, shockPsi)

    /** "fork_psi", "shock_psi" or an adjuster key. */
    fun getSetting(kit: Kit, k: String): Int? = when (k) {
        "fork_psi" -> forkPsi
        "shock_psi" -> shockPsi
        else -> kit.adj(k)?.let { get(it) }
    }

    fun withSetting(kit: Kit, k: String, v: Int): Setup = when (k) {
        "fork_psi" -> withPsi(kit, true, v)
        "shock_psi" -> withPsi(kit, false, v)
        else -> kit.adj(k)?.let { with(it, v) } ?: this
    }

    /** The values that are the same kind of thing in both setups, in screen order. */
    fun changesFrom(kit: Kit, p: Setup): List<Change> = buildList {
        if (forkPsi != p.forkPsi) add(Change("Fork air", p.forkPsi, forkPsi, "psi"))
        kit.adjs.filter { it.fork }.forEach { a -> if (get(a) != p.get(a)) add(Change(a.label, p.get(a), get(a), "clicks")) }
        kit.adjs.filter { !it.fork }.forEach { a -> if (get(a) != p.get(a)) add(Change(a.label, p.get(a), get(a), "clicks")) }
        if (shockPsi != p.shockPsi) add(Change("Shock air", p.shockPsi, shockPsi, "psi"))
    }

    fun toJson(kit: Kit): JSONObject = JSONObject().apply {
        put("fork_part", kit.fork.id); put("shock_part", kit.shock.id)
        put("fork_travel_mm", kit.fork.sag.strokeMm); put("shock_stroke_mm", kit.shock.sag.strokeMm)
        put("weight_lbs", weightLbs); put("style", style); put("wheel", wheel); put("ebike", ebike)
        for (fork in listOf(true, false)) {
            val o = JSONObject().put("psi", psi(fork))
            kit.adjs.filter { it.fork == fork }.forEach { o.put(it.a.id, get(it)) }
            lever(fork)?.let { o.put("lever", it) }
            put(if (fork) "fork" else "shock", o)
        }
    }
}

data class Change(val label: String, val from: Int, val to: Int, val unit: String)

/** A number of clicks as shown: "—" for a dial that is not set. */
fun clicksText(v: Int): String = if (v < 0) "—" else "$v"

/** A new setup for [kit]: the parts' catalog defaults, or the baseline for 180 lb where they give none. */
fun defaultSetup(kit: Kit): Setup {
    val base = baseline(kit, 180, "balanced", WHEELS.first(), null)
    val clicks = kit.adjs.associate { a -> a.key to (kit.part(a.fork).default[a.a.id] ?: base.get(a)) }
    return base.copy(
        forkPsi = kit.fork.default["psi"] ?: base.forkPsi,
        shockPsi = kit.shock.default["psi"] ?: base.shockPsi,
        clicks = clicks,
    )
}

/**
 * Reads a saved setup (or profile) for [kit]. Values that are missing come from [d];
 * the JSON shape is the one the app has always saved (`fork: {psi, hsc, …}`, `shock: {psi, lsc, lsr, lever}`).
 */
fun parseSetup(o: JSONObject, kit: Kit, d: Setup = defaultSetup(kit)): Setup {
    val f = o.optJSONObject("fork"); val s = o.optJSONObject("shock")
    val clicks = kit.adjs.associate { a ->
        val src = if (a.fork) f else s
        a.key to (if (src != null && src.has(a.a.id) && !src.isNull(a.a.id)) src.optInt(a.a.id, d.get(a)) else d.get(a))
    }
    return Setup(
        weightLbs = o.optInt("weight_lbs", d.weightLbs),
        style = o.optString("style", d.style),
        wheel = o.optString("wheel", d.wheel).takeIf { it in WHEELS } ?: d.wheel,
        // A setup saved with one of the old e-bike models, before the e-bike setting existed, is an e-bike.
        ebike = if (o.has("ebike")) o.optBoolean("ebike") else d.ebike || o.str("bike") in Catalog.LEGACY_BIKES,
        forkPsi = f?.optInt("psi", d.forkPsi) ?: d.forkPsi,
        shockPsi = s?.optInt("psi", d.shockPsi) ?: d.shockPsi,
        clicks = clicks,
        lever = kit.shock.lever?.let { l -> s?.optString("lever", d.lever ?: l.positions.first())?.takeIf { it in l.positions } ?: d.lever ?: l.positions.first() },
        forkLever = kit.fork.lever?.let { l -> f?.optString("lever", d.forkLever ?: l.positions.first())?.takeIf { it in l.positions } ?: d.forkLever ?: l.positions.first() },
    ).withinLimits(kit)
}

/**
 * Starting point from rider weight, riding style and, for an [ebike], the maker's e-bike column.
 *
 * Air: the part's chart, its lines by weight and travel, else the maker's rule of weight
 * in lb as psi, else the catalog default. Clicks: the chart's row, the lines by weight,
 * FOX's table by air pressure, the maker's start, the default, or as in [current].
 * Then the riding style's offsets.
 */
fun baseline(kit: Kit, weight: Int, style: String, wheel: String, current: Setup?, ebike: Boolean = current?.ebike ?: false): Setup {
    fun side(fork: Boolean) = if (fork) "fork" else "shock"
    fun psiFor(fork: Boolean): Int {
        val part = kit.part(fork)
        part.chartRow(weight)?.let { return if (ebike) it.psiEbike ?: it.psi else it.psi }
        part.atWeight(weight, ebike)["psi"]?.let { return it }
        if (part.psiRule == "weight") return weight
        return part.default["psi"] ?: current?.psi(fork) ?: part.sag.psiLo
    }
    val psi = mapOf(true to psiFor(true), false to psiFor(false))
    val clicks = mutableMapOf<String, Int>()
    // Dials with only the rider's own value: a riding style would move them again each time it is applied.
    val own = mutableSetOf<String>()
    for (fork in listOf(true, false)) {
        val part = kit.part(fork)
        val row = part.chartRow(weight)
        val lines = part.atWeight(weight, ebike)
        val byPsi = part.byPsi(psi.getValue(fork))
        for (a in part.adjusters) {
            val key = "${side(fork)}_${a.id}"
            val v = row?.clicks?.get(a.id) ?: lines[a.id] ?: byPsi?.get(a.id) ?: a.start ?: part.default[a.id]
                ?: current?.clicks?.get(key)?.also { own += key }
            if (v != null) clicks[key] = v
        }
    }
    var fPsi = psi.getValue(true)
    var sPsi = psi.getValue(false)
    fun bump(fork: Boolean, id: String, d: Int) {
        val a = kit.adj(fork, id) ?: return
        if (a.key in own) return
        val v = clicks[a.key]?.takeIf { it >= 0 } ?: return
        clicks[a.key] = (v + a.turnBy(d)).coerceIn(0, a.max ?: 99)
    }
    when (style) {
        "plush" -> { fPsi -= 4; sPsi -= 8; bump(true, "lsc", 2); bump(true, "hsc", 1); bump(false, "lsc", 2) }
        "enduro" -> { fPsi += 4; sPsi += 8; bump(true, "lsc", -2); bump(true, "hsc", -1); bump(false, "lsc", -2) }
        "park" -> { fPsi += 7; sPsi += 15; bump(true, "lsc", -3); bump(true, "hsc", -2); bump(true, "hsr", -1); bump(false, "lsr", -1) }
    }
    // Keep the air inside the part's published range after the offsets above.
    fPsi = fPsi.coerceIn(kit.fork.sag.psiLo, maxOf(kit.fork.sag.psiLo, kit.fork.sag.maxPsi))
    sPsi = sPsi.coerceIn(kit.shock.sag.psiLo, maxOf(kit.shock.sag.psiLo, kit.shock.sag.maxPsi))
    return Setup(
        weightLbs = weight, style = style, wheel = wheel, ebike = ebike,
        forkPsi = fPsi, shockPsi = sPsi,
        clicks = kit.adjs.associate { a -> a.key to (clicks[a.key] ?: current?.get(a) ?: Setup.UNSET) },
        lever = kit.shock.lever?.positions?.first(),
        forkLever = kit.fork.lever?.positions?.first(),
    )
}

/**
 * [setup] after [old] changes size to [new] (same fork and shock). A fork or shock still at its starting values
 * moves to the starting values for the new size; one the rider has changed stays as it is.
 */
fun resized(old: Kit, new: Kit, setup: Setup): Setup {
    val from = baseline(old, setup.weightLbs, setup.style, setup.wheel, setup)
    val to = baseline(new, setup.weightLbs, setup.style, setup.wheel, setup)
    val out = listOf(true, false).fold(setup) { s, fork ->
        val dials = old.adjs.filter { it.fork == fork }
        if (s.psi(fork) != from.psi(fork) || dials.any { s.get(it) != from.get(it) }) return@fold s
        val moved = s.copy(clicks = s.clicks + dials.associate { it.key to to.get(it) })
        if (fork) moved.copy(forkPsi = to.forkPsi) else moved.copy(shockPsi = to.shockPsi)
    }
    // A pressure the rider set can be above the maximum at the new size.
    return out.withinLimits(new)
}

// ---------- Diagnose ----------

/** One dial change: [delta] in clicks out (negative = clockwise, firmer or slower). */
data class Step(val fork: Boolean, val id: String, val delta: Int)

class Symptom(
    val id: String,
    val name: String,
    val summary: String,
    val steps: List<Step>,
    private val text: (Kit, (Step) -> String) -> String,
) {
    /** Shown only when the bike has every adjuster the fix turns, and each has a known value in [setup]. */
    fun fits(kit: Kit, setup: Setup? = null): Boolean = steps.all { st ->
        val a = kit.adj(st.fork, st.id) ?: return@all false
        setup == null || setup.get(a) >= 0
    }

    fun remedy(kit: Kit): String = text(kit) { s -> turn(kit, s) }

    /** "Fork LSC 2 clicks firmer". */
    fun action(kit: Kit): String = steps.joinToString(", ") { s ->
        val a = kit.adj(s.fork, s.id)!!
        val n = abs(a.turnBy(s.delta))
        "${a.label} $n ${if (n == 1) "click" else "clicks"} ${if (s.delta < 0) a.a.inWord else a.a.outWord}"
    }

    /** Turns each dial; a dial with no known value is left as it is. */
    fun apply(kit: Kit, setup: Setup): Setup = steps.fold(setup) { acc, s ->
        val a = kit.adj(s.fork, s.id)!!
        if (acc.get(a) < 0) acc else acc.with(a, acc.get(a) + a.turnBy(s.delta))
    }

    companion object {
        /** "the fork's inner LSC knob 2 clicks clockwise (firmer)". */
        fun turn(kit: Kit, s: Step): String {
            val a = kit.adj(s.fork, s.id)!!
            val n = abs(a.turnBy(s.delta))
            val dir = if (s.delta < 0) "clockwise (${a.a.inWord})" else "counter-clockwise (${a.a.outWord})"
            return "the ${a.side}'s ${a.a.name} $n ${if (n == 1) "click" else "clicks"} $dir"
        }
    }
}

val SYMPTOMS = listOf(
    Symptom("brake_dive", "Fork dives under braking or in steep berms",
        "The fork has too little compression support.", listOf(Step(true, "lsc", -2))) { kit, t ->
        // A fork with one compression dial firms up on hits as well.
        "Turn ${t(Step(true, "lsc", -2))}. It props the front up under braking" +
            if (kit.adj(true, "hsc") != null) " without making square-edge hits harsh." else ", and hits feel firmer too."
    },
    Symptom("harsh_hands", "Harsh hands and arm pump in rock gardens",
        "High-speed compression is too firm and spikes on sharp edges.", listOf(Step(true, "hsc", 2))) { _, t ->
        "Turn ${t(Step(true, "hsc", 2))}. Also check the front tire is at 21–24 psi."
    },
    Symptom("bucking", "Rear kicks up on jumps",
        "Shock rebound is too fast and kicks the rear up when unweighting.", listOf(Step(false, "lsr", -2))) { _, t ->
        "Turn ${t(Step(false, "lsr", -2))}."
    },
    Symptom("packing_down", "Rear packs down and gets harsh over repeated bumps",
        "Rebound is too slow, so the shock cannot recover before the next hit.", listOf(Step(false, "lsr", 2))) { _, t ->
        "Turn ${t(Step(false, "lsr", 2))}."
    },
    Symptom("bottoming_out", "Harsh bottom-out on medium drops",
        "Not enough end-stroke support.", listOf(Step(true, "hsc", -1))) { kit, t ->
        "If sag is right, turn ${t(Step(true, "hsc", -1))}." + (kit.shock.tips["bottoming"]?.let { " $it" } ?: "")
    },
    Symptom("poor_traction", "Rear tire skips and loses grip on loose climbs",
        "The rear is too stiff to follow loose rock and roots.", listOf(Step(false, "lsr", 1), Step(false, "lsc", 1))) { _, t ->
        "Turn ${t(Step(false, "lsr", 1))} and ${t(Step(false, "lsc", 1))}, so the tire can follow the ground."
    },
)
