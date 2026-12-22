package io.github.pr0zak.zuspen.ai

import io.github.pr0zak.zuspen.suspension.Adj
import io.github.pr0zak.zuspen.suspension.Kit
import io.github.pr0zak.zuspen.suspension.sagFixPsi
import io.github.pr0zak.zuspen.suspension.sagOnTarget
import org.json.JSONObject

/**
 * Ask AI with Gemini Nano. The model is small: asked for dial values it mixes up
 * which way a dial turns. So it only says which problem in [PROBLEMS] the rider
 * describes, and the dial changes and their explanation come from here.
 */
internal object NanoAdvice {
    /** [ids]: the dial to turn, or the next one when the part does not have it. [delta] in clicks out. */
    class Move(val fork: Boolean, val ids: List<String>, val delta: Int, val why: String)

    /** [text] is what the model reads; [title] is what the rider reads. [air]: fork or shock, and more (true) or less. */
    class Problem(val id: String, val text: String, val title: String, val moves: List<Move> = emptyList(), val air: Pair<Boolean, Boolean>? = null)

    private val HSC = listOf("hsc", "lsc")
    private val LSC = listOf("lsc", "hsc")
    private val LSR = listOf("lsr")

    val PROBLEMS = listOf(
        Problem("fork_dive", "The fork or front end dives or drops under braking", "Fork dives under braking",
            listOf(Move(true, LSC, -2, "Firmer compression holds the front up under braking."))),
        Problem("fork_harsh", "The fork is harsh on rocks and sharp hits; sore hands, wrists or arms", "Fork is harsh on sharp hits",
            listOf(Move(true, HSC, 2, "Softer compression lets the fork move more on sharp hits."))),
        Problem("fork_bottom", "The fork bottoms out on drops or hits, or uses all its travel too easily", "Fork bottoms out",
            listOf(Move(true, HSC, -2, "Firmer compression slows the fork on big hits."))),
        Problem("fork_fast", "The fork or front wheel springs back too fast or bounces", "Fork springs back too fast",
            listOf(Move(true, LSR, -2, "Slower rebound calms the fork after a hit."))),
        Problem("fork_slow", "The fork stays down or gets harsh over repeated bumps", "Fork packs down over repeated bumps",
            listOf(Move(true, LSR, 2, "Faster rebound lets the fork extend before the next bump."))),
        Problem("rear_fast", "The rear kicks up or bucks on jumps", "Rear kicks up on jumps",
            listOf(Move(false, LSR, -2, "Slower rebound stops the shock pushing the rear up."))),
        Problem("rear_slow", "The rear stays down or gets harsh over repeated bumps, returns too slowly", "Rear packs down over repeated bumps",
            listOf(Move(false, LSR, 2, "Faster rebound lets the shock extend before the next bump."))),
        Problem("rear_harsh", "The rear is harsh or stiff on small bumps", "Rear is harsh on small bumps",
            listOf(Move(false, LSC, 2, "Softer compression lets the shock move more on small bumps."))),
        Problem("rear_bottom", "The rear or the shock bottoms out on drops, landings or big hits", "Shock bottoms out",
            listOf(Move(false, HSC, -2, "Firmer compression slows the shock on big hits."))),
        Problem("rear_bob", "The rear bobs or squats when pedaling", "Rear bobs when pedaling",
            listOf(Move(false, LSC, -2, "Firmer compression holds the rear up when pedaling."))),
        Problem("rear_grip", "The rear tire loses grip on climbs or needs more traction", "Rear needs more grip",
            listOf(
                Move(false, LSR, 1, "Faster rebound keeps the tire on the ground."),
                Move(false, LSC, 1, "Softer compression lets the tire follow the ground."),
            )),
        Problem("support", "Wants more support or pop on jumps", "More support and pop",
            listOf(
                Move(true, LSC, -1, "Firmer compression gives the front more support."),
                Move(false, LSC, -1, "Firmer compression gives the rear more support."),
            )),
        Problem("plush", "Wants the whole bike plusher or more comfortable", "Plusher front and rear",
            listOf(
                Move(true, LSC, 1, "Softer compression lets the fork move more on small bumps."),
                Move(false, LSC, 1, "Softer compression lets the shock move more on small bumps."),
            )),
        Problem("calm", "Wants the bike calmer or more stable at high speed", "Calmer at high speed",
            listOf(
                Move(true, LSR, -1, "Slower rebound calms the front."),
                Move(false, LSR, -1, "Slower rebound calms the rear."),
            )),
        Problem("fork_deep", "The fork sits too low or has too much sag", "Fork sits too low", air = true to true),
        Problem("fork_high", "The fork sits too high or has too little sag", "Fork sits too high", air = true to false),
        Problem("rear_deep", "The rear sits too low or too deep, or has too much sag", "Rear sits too low", air = false to true),
        Problem("rear_high", "The rear sits too high or has too little sag", "Rear sits too high", air = false to false),
        Problem("other", "Anything else: tires, brakes, handlebar, saddle, chain, leaks, repairs, other topics", ""),
    )

    /** The same problem at the other end of the bike. */
    private val OTHER_END = listOf("harsh", "bottom", "fast", "slow", "deep", "high")
        .flatMap { listOf("fork_$it" to "rear_$it", "rear_$it" to "fork_$it") }.toMap()

    private val FRONT = Regex("""\b(fork|front|hands?|wrists?|arms?|forearms?)\b""", RegexOption.IGNORE_CASE)
    // "back" alone can be a direction: "the fork springs back".
    private val REAR = Regex("""\b(rear|shock|(the|my) back|back (end|wheel|tire))\b""", RegexOption.IGNORE_CASE)

    fun prompt(wish: String): String =
        "A mountain bike rider describes a problem or a wish. Pick the line from the list that matches best. " +
            "\"Front\" means the fork, \"rear\" or \"back\" means the shock.\n\n" +
            PROBLEMS.joinToString("\n") { "${it.id}: ${it.text}" } +
            "\n\nAnswer with only the word before the colon.\n\nRider: $wish"

    /** The problem named in the model's [reply]. A word that is not in the list counts as "other". */
    fun read(reply: String, wish: String): Problem {
        val byId = PROBLEMS.associateBy { it.id }
        var id = Regex("[a-z_]+").find(reply.lowercase())?.value?.takeIf { it in byId } ?: "other"
        // The model sometimes names the wrong end when the rider names only one.
        val front = FRONT.containsMatchIn(wish); val rear = REAR.containsMatchIn(wish)
        if ((front && !rear && id.startsWith("rear_")) || (rear && !front && id.startsWith("fork_"))) id = OTHER_END[id] ?: id
        return byId.getValue(id)
    }

    /** Whether the rider names both ends of the bike; the model picks one problem only. */
    fun namesBothEnds(wish: String): Boolean = FRONT.containsMatchIn(wish) && REAR.containsMatchIn(wish)

    fun answer(p: Problem, setup: JSONObject, kit: Kit): AskAi.Answer {
        if (p.id == "other") return AskAi.Answer("Gemini Nano did not match this to a fork or shock problem Zuspen has a dial change for.", emptyList(), emptyList())
        val changes = mutableListOf<JSONObject>()
        val notes = mutableListOf<String>()
        for (m in p.moves) {
            val end = if (m.fork) "fork" else "shock"
            val a: Adj? = m.ids.firstNotNullOfOrNull { kit.adj(m.fork, it) }
            if (a == null) { notes += "The $end has no ${if (m.ids == LSR) "rebound" else "compression"} dial."; continue }
            val now = setup.optJSONObject(end)?.optInt(a.a.id, -1) ?: -1
            if (now < 0) { notes += "${a.label} is not set in the app."; continue }
            val to = (now + a.turnBy(m.delta)).coerceIn(0, a.max ?: 99)
            if (to == now) { notes += "${a.label} is already at the end of its range."; continue }
            changes += JSONObject().put("setting", a.key).put("to", to).put("why", m.why)
        }
        p.air?.let { (fork, more) -> airFix(fork, more, setup, kit, changes, notes) }
        for (fork in listOf(true, false)) if (p.air?.first != fork) offTarget(fork, setup, kit)?.let { notes += it }
        return AskAi.Answer("${p.title}.", AskAi.clean(changes, setup, kit), notes)
    }

    private class Reading(val mm: Double, val psi: Int, val stale: Boolean)

    private fun reading(fork: Boolean, setup: JSONObject): Reading? {
        val end = if (fork) "fork" else "shock"
        val r = setup.optJSONObject("sag")?.optJSONObject(end) ?: return null
        val mm = r.optDouble("mm", 0.0)
        val psi = r.optInt("psi", 0)
        return if (mm > 0 && psi > 0) Reading(mm, psi, psi != (setup.optJSONObject(end)?.optInt("psi", 0) ?: 0)) else null
    }

    /** Air follows the measured sag, never the feeling alone. */
    private fun airFix(fork: Boolean, more: Boolean, setup: JSONObject, kit: Kit, changes: MutableList<JSONObject>, notes: MutableList<String>) {
        val end = if (fork) "fork" else "shock"
        val name = if (fork) "Fork" else "Shock"
        val sag = kit.part(fork).sag
        val r = reading(fork, setup)
        if (r == null) { notes += "$name sag is not measured. The Sag page works out the pressure from it."; return }
        if (r.stale) { notes += "$name sag was measured at ${r.psi} psi, not at the pressure set now."; return }
        val pct = 100 * r.mm / sag.strokeMm
        val measured = "$name sag is ${pctText(pct)}, target ${pctText(sag.targetPct)}"
        val to = sag.sagFixPsi(r.mm, r.psi, kit.part(fork).maxPsi(setup.optJSONObject(end)?.optInt("spacers", -1) ?: -1))
        if (sag.sagOnTarget(r.mm) || (to > r.psi) != more || to == r.psi) { notes += "$measured."; return }
        changes += JSONObject().put("setting", "${end}_psi").put("to", to).put("why", "$measured. ${if (more) "More" else "Less"} air makes it sit ${if (more) "higher" else "lower"}.")
        notes += "Sag has to be measured again at the new pressure."
    }

    private fun offTarget(fork: Boolean, setup: JSONObject, kit: Kit): String? {
        val sag = kit.part(fork).sag
        val r = reading(fork, setup)?.takeIf { !it.stale } ?: return null
        if (sag.sagOnTarget(r.mm)) return null
        return "${if (fork) "Fork" else "Shock"} sag is ${pctText(100 * r.mm / sag.strokeMm)}, target ${pctText(sag.targetPct)}. The Sag page has the pressure for it."
    }

    private fun pctText(v: Double): String = "%.1f".format(java.util.Locale.ROOT, v).removeSuffix(".0") + "%"
}
