package io.github.pr0zak.zuspen.suspension

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CatalogTest {

    private val text = File("src/main/assets/suspension-catalog.json").readText()
    private val cat = Catalog.parse(text)

    @Test
    fun fox_36_grip_x2_has_its_dials_and_both_chart_columns() {
        val fork = cat.defaultFork
        assertEquals(listOf("hsc" to 8, "lsc" to 16, "hsr" to 8, "lsr" to 16), fork.adjusters.map { it.id to it.max })
        assertEquals("lsc", fork.adjuster("hsc")!!.partner)
        assertEquals(Sag(17.5, 160.0, 1, 50, 130, 1.0, fork.sag.what, fork.sag.how), fork.sag)
        // FOX's 36 chart: standard FLOAT column and E-Bike+ column.
        assertEquals(listOf(66, 70, 74, 78, 82, 86, 89, 94, 99, 105, 109, 113, 117), fork.chart.map { it.psi })
        assertEquals(listOf(71, 76, 81, 85, 90, 95, 99, 104, 109, 113, 115, 117, 120), fork.chart.map { it.psiEbike })
    }

    @Test
    fun chart_rows_outside_the_range_use_the_nearest_end() {
        val fork = cat.defaultFork
        assertEquals(66, fork.chartRow(100)!!.psi)
        assertEquals(89, fork.chartRow(180)!!.psi)
        assertEquals(117, fork.chartRow(300)!!.psi)
    }

    @Test
    fun no_shock_uses_a_frame_makers_table() {
        for (s in cat.shocks) assertTrue(s.id, s.chart.isEmpty())
        assertEquals("weight", cat.defaultShock.psiRule)
    }

    @Test
    fun every_saved_bike_model_names_parts_that_exist() {
        for ((_, parts) in Catalog.LEGACY_BIKES) { assertNotNull(cat.fork(parts.first)); assertNotNull(cat.shock(parts.second)) }
    }

    @Test
    fun sizes_change_travel_and_stroke() {
        val f = cat.defaultFork.sized(150.0)
        assertEquals(150.0, f.sag.strokeMm, 0.0)
        assertEquals(150, f.travelMm)
        assertEquals(cat.defaultFork, cat.defaultFork.sized(null))
        assertTrue(cat.defaultShock.sizes.contains(55.0))
    }

    @Test
    fun repeated_part_ids_are_refused() {
        val bad = text.replace("\"id\": \"fox36-performance-grip\"", "\"id\": \"fox36-factory-gripx2\"")
        assertThrows(IllegalArgumentException::class.java) { Catalog.parse(bad) }
    }

    @Test
    fun manuals_are_the_makers_pages_and_two_parts_have_none() {
        val parts = cat.forks + cat.shocks
        assertEquals(listOf("mz-super-z", "fox-float-rhythm"), parts.filter { it.manuals.isEmpty() }.map { it.id })
        for (p in parts) for (m in p.manuals) {
            val sites = if (p.id.startsWith("rs-")) listOf("https://docs.sram.com/en-US/publications/", "https://trailhead.rockshox.com/en/product/")
                else if (p.id.startsWith("mz-")) listOf("https://tech.ridefox.com/img/help/page2836-KNVM/")   // FOX owns Marzocchi
                else listOf("https://tech.ridefox.com/bike/owners-manuals/")
            assertTrue(m.url, sites.any { m.url.startsWith(it) })
        }
    }

    @Test
    fun hex_sockets_and_turning_levers() {
        val x2 = cat.shock("fox-floatx2-2026")!!
        assertEquals(listOf("6 mm hex", "3 mm hex", null, "3 mm hex"), listOf("hsc", "lsc", "hsr", "lsr").map { x2.adjuster(it)!!.tool })
        assertEquals(3, cat.fork("fox36-performance-grip")!!.lever!!.angles.size)
        assertTrue(cat.defaultShock.lever!!.angles.isEmpty())
    }

    @Test
    fun a_rail_lever_saved_as_open_loads_as_soft() {
        val k = cat.kit("fox-awlhd-rail")
        fun lever(v: String) = parseSetup(org.json.JSONObject("""{"fork":{"psi":90,"lever":"$v"}}"""), k).forkLever
        assertEquals(listOf("SOFT", "FIRM"), listOf(lever("OPEN"), lever("FIRM")))
    }

    @Test
    fun every_part_has_the_drawing_of_its_kind() {
        assertEquals(listOf("fox40-factory-gripx2", "fox40-grip"), cat.forks.filter { it.drawing != Drawing.Fork }.map { it.id })
        fun shocks(d: Drawing) = cat.shocks.filter { it.drawing == d }.map { it.id }
        assertEquals(listOf("fox-floatx-factory", "fox-floatx-performance", "mz-bomber-air"), shocks(Drawing.FloatX))
        assertEquals(listOf("fox-float-performance", "fox-float-rhythm"), shocks(Drawing.Float))
        assertEquals(listOf("fox-floatx2-2026"), shocks(Drawing.FloatX2))
        assertEquals(listOf("rs-deluxe-rt", "rs-deluxe-r"), shocks(Drawing.Deluxe))
        for (s in cat.shocks.filter { it.name.startsWith("RockShox") && it.drawing != Drawing.Deluxe }) {
            // The two Super Deluxe drawings differ in the rebound dial: a ring round the shock, or a knob.
            val want = when { "Vivid" in s.name -> Drawing.Vivid; s.adjuster("lsr")!!.part == "ring" -> Drawing.SuperDeluxe; else -> Drawing.SuperDeluxe2027 }
            assertEquals(s.id, want, s.drawing)
        }
        assertTrue((cat.forks + cat.shocks).all { it.drawing != null })
    }

    @Test
    fun dials_have_the_colors_of_the_real_parts() {
        fun hues(p: Part) = p.adjusters.associate { it.id to it.hue }
        assertEquals(mapOf("hsc" to "blue", "lsc" to "black", "hsr" to "red", "lsr" to "red"), hues(cat.defaultFork))
        assertEquals("blue", cat.defaultFork.airHue)
        assertEquals("black", cat.fork("fox36-performance-grip")!!.airHue)
        for (f in cat.forks.filter { it.id.startsWith("rs-") }) {
            assertEquals(f.id, "black", hues(f)["lsr"]); assertEquals(f.id, "black", f.airHue)
        }
        assertEquals(mapOf("hsc" to "silver", "lsc" to "black", "lsr" to "black"), hues(cat.shock("rs-superdeluxe-rc2t-2026")!!))
        assertEquals(mapOf("hsc" to "blue", "lsc" to "gray", "lsr" to "black-red"), hues(cat.shock("rs-superdeluxe-rc2t-2027")!!))
        val known = setOf("blue", "red", "black", "black-red", "silver", "gray", "black-blue", "gold")
        for (p in cat.forks + cat.shocks) assertTrue(p.id, known.containsAll(hues(p).values + p.airHue + listOfNotNull(p.lever?.hue)))
    }

    @Test
    fun a_long_stroke_vivid_has_a_lower_maximum() {
        for (s in cat.shocks.filter { it.id.startsWith("rs-vivid") }) {
            assertEquals(s.id, listOf(360, 360, 300, 300), listOf(55.0, 65.0, 67.5, 75.0).map { s.sized(it).sag.maxPsi })
        }
        assertEquals(360, cat.shock("rs-superdeluxe-rc2t-2027")!!.sag.maxPsi)
    }

    /** The part lists are grouped by the first word of the name. */
    @Test
    fun part_names_start_with_the_maker() {
        for (p in cat.forks + cat.shocks) assertTrue(p.name, p.name.substringBefore(' ') in setOf("FOX", "Marzocchi", "RockShox"))
    }

    /** The main screen draws one compression and one rebound tile per part: a single dial, an outer and inner pair, or two dials of their own. */
    @Test
    fun every_dial_has_a_place_on_the_main_screen() {
        for (kit in cat.forks.map { cat.kit(it.id) } + cat.shocks.map { cat.kit(shockId = it.id) }) {
            for ((group, dials) in kit.adjs.groupBy { it.fork to it.rebound }) {
                val where = "${kit.part(group.first).id}, ${if (group.second) "rebound" else "compression"}"
                if (dials.size == 1) continue
                assertEquals(where, 2, dials.size)
                // Two dials of their own have no outer one, and are drawn only with a click count.
                if (dials.none { it.a.outer }) assertTrue(where, dials.all { it.max != null })
                else assertEquals(where, 1, dials.count { it.a.outer })
                assertEquals(where, dials[1], kit.partner(dials[0]))
                assertEquals(where, dials[0], kit.partner(dials[1]))
            }
        }
    }
}
