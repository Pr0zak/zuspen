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
}
