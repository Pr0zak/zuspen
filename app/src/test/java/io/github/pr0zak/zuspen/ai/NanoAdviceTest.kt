package io.github.pr0zak.zuspen.ai

import io.github.pr0zak.zuspen.suspension.Catalog
import io.github.pr0zak.zuspen.suspension.kit
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Gemini Nano names the problem; the dial changes come from the app. */
class NanoAdviceTest {
    private val catalog = Catalog.parse(File("src/main/assets/suspension-catalog.json").readText())
    private val kit = catalog.kit("fox36-factory-gripx2", "fox-floatx-factory")
    private fun setup(shockMm: Double = 15.7, shockPsi: Int = 175) = JSONObject("""{"fork":{"psi":92,"hsc":5,"lsc":9,"hsr":5,"lsr":7},"shock":{"psi":$shockPsi,"lsc":6,"lsr":8},
        "sag":{"fork":{"mm":28,"psi":92},"shock":{"mm":$shockMm,"psi":175}}}""")
    private fun changes(id: String, s: JSONObject = setup()) =
        NanoAdvice.answer(NanoAdvice.PROBLEMS.first { it.id == id }, s, kit).changes.map { Triple(it.setting, it.from, it.to) }

    @Test fun every_problem_turns_the_right_way() {
        assertEquals(listOf(Triple("fork_lsc", 9, 7)), changes("fork_dive"))
        assertEquals(listOf(Triple("fork_hsc", 5, 7)), changes("fork_harsh"))
        assertEquals(listOf(Triple("fork_hsc", 5, 3)), changes("fork_bottom"))
        assertEquals(listOf(Triple("fork_lsr", 7, 5)), changes("fork_fast"))
        assertEquals(listOf(Triple("fork_lsr", 7, 9)), changes("fork_slow"))
        assertEquals(listOf(Triple("shock_lsr", 8, 6)), changes("rear_fast"))
        assertEquals(listOf(Triple("shock_lsr", 8, 10)), changes("rear_slow"))
        assertEquals(listOf(Triple("shock_lsc", 6, 8)), changes("rear_harsh"))
        assertEquals(listOf(Triple("shock_lsc", 6, 4)), changes("rear_bottom")) // the Float X has no HSC
        assertEquals(listOf(Triple("shock_lsc", 6, 4)), changes("rear_bob"))
        assertEquals(listOf(Triple("shock_lsr", 8, 9), Triple("shock_lsc", 6, 7)), changes("rear_grip"))
        assertEquals(listOf(Triple("fork_lsc", 9, 8), Triple("shock_lsc", 6, 5)), changes("support"))
        assertEquals(listOf(Triple("fork_lsc", 9, 10), Triple("shock_lsc", 6, 7)), changes("plush"))
        assertEquals(listOf(Triple("fork_lsr", 7, 6), Triple("shock_lsr", 8, 7)), changes("calm"))
        assertTrue(changes("other").isEmpty())
    }

    @Test fun air_follows_the_measured_sag() {
        assertEquals(listOf(Triple("shock_psi", 175, 200)), changes("rear_deep", setup(shockMm = 20.0)))
        assertTrue(changes("rear_deep").isEmpty())                                    // sag is on target
        assertTrue(changes("rear_high", setup(shockMm = 20.0)).isEmpty())             // the reading says the opposite
        assertTrue(changes("rear_deep", setup(shockMm = 20.0, shockPsi = 190)).isEmpty()) // measured at another pressure
        val dive = NanoAdvice.answer(NanoAdvice.PROBLEMS.first { it.id == "fork_dive" }, setup(shockMm = 20.0), kit)
        assertEquals(listOf("Shock sag is 36.4%, target 28.5%. The Sag page has the pressure for it."), dive.notes)
    }

    @Test fun a_part_without_the_dial_says_so() {
        for (f in catalog.forks) for (s in catalog.shocks) {
            val k = catalog.kit(f.id, s.id)
            val all = JSONObject().put("fork", JSONObject().put("psi", 90)).put("shock", JSONObject().put("psi", 180))
            k.adjs.forEach { all.getJSONObject(it.side).put(it.a.id, (it.max ?: 10) / 2) }
            for (p in NanoAdvice.PROBLEMS.filter { it.moves.isNotEmpty() }) {
                val a = NanoAdvice.answer(p, all, k)
                assertEquals("${f.id} ${s.id} ${p.id}", p.moves.size, a.changes.size + a.notes.size)
                a.changes.forEach { ch -> assertTrue(p.moves.any { m -> (m.fork == (ch.side == "fork")) && (ch.to > ch.from!!) == (m.delta > 0) }) }
            }
        }
        val unset = setup().apply { getJSONObject("fork").put("lsc", -1) }
        assertEquals(listOf("Fork LSC is not set in the app."), NanoAdvice.answer(NanoAdvice.PROBLEMS.first { it.id == "fork_dive" }, unset, kit).notes)
    }

    @Test fun reads_the_reply() {
        assertEquals("rear_fast", NanoAdvice.read(" rear_fast\n", "bucks me on jumps").id)
        assertEquals("other", NanoAdvice.read("fork_leaks", "The fork is leaking oil").id)
        assertEquals("other", NanoAdvice.read("", "x").id)
        assertEquals("fork_bottom", NanoAdvice.read("rear_bottom", "The fork bottoms out on drops").id)
        assertEquals("rear_bottom", NanoAdvice.read("rear_bottom", "Fork is fine but the rear bottoms out").id)
        assertEquals("rear_bob", NanoAdvice.read("rear_bob", "The front lifts when I pedal").id)
    }

    @Test fun knows_when_both_ends_are_named() {
        assertTrue(NanoAdvice.namesBothEnds("Fork dives and the rear bucks"))
        assertTrue(!NanoAdvice.namesBothEnds("The rear bucks me on jumps"))
        assertTrue(!NanoAdvice.namesBothEnds("The fork springs back too fast"))
        assertTrue(NanoAdvice.namesBothEnds("The fork is fine, the back end bucks"))
    }
}
