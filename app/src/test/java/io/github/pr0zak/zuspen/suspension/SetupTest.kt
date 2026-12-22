package io.github.pr0zak.zuspen.suspension

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Starting points, saving and loading for a fork and shock picked from the catalog. */
class SetupTest {

    private val cat = Catalog.parse(File("src/main/assets/suspension-catalog.json").readText())
    private val kit = cat.kit()

    private data class V(val fPsi: Int, val fHsc: Int, val fLsc: Int, val fHsr: Int, val fLsr: Int, val sPsi: Int, val sLsc: Int, val sLsr: Int)
    private fun Setup.v() = V(forkPsi, get(kit.adj("fork_hsc")!!), get(kit.adj("fork_lsc")!!), get(kit.adj("fork_hsr")!!),
        get(kit.adj("fork_lsr")!!), shockPsi, get(kit.adj("shock_lsc")!!), get(kit.adj("shock_lsr")!!))
    private fun Setup.v(k: Kit, key: String) = get(k.adj(key)!!)

    @Test
    fun the_default_parts_are_the_fox_36_and_float_x() {
        assertEquals("fox36-factory-gripx2", kit.fork.id)
        assertEquals("fox-floatx-factory", kit.shock.id)
        assertEquals("fox36-factory-gripx2|fox-floatx-factory", kit.key)
    }

    @Test
    fun baseline_uses_fox_standard_chart_and_weight_as_shock_psi() {
        val s = baseline(kit, 180, "balanced", "29", null)
        assertEquals(V(89, 5, 10, 4, 6, 180, 5, 6), s.v())   // FOX 36 FLOAT column 180-190 lb; shock = weight in lb
    }

    @Test
    fun an_ebike_uses_the_e_bike_column() {
        assertEquals(99, baseline(kit, 180, "balanced", "29", null, ebike = true).forkPsi)
        val k27 = cat.kit("fox38-factory-gripx2-2027")
        // FOX prints one column for the 2027 38, so both give the same.
        assertEquals(80, baseline(k27, 180, "balanced", "29", null).forkPsi)
        assertEquals(80, baseline(k27, 180, "balanced", "29", null, ebike = true).forkPsi)
        val k26 = cat.kit("fox38-factory-gripx2-2026")
        assertEquals(97, baseline(k26, 180, "balanced", "29", null).forkPsi)
        assertEquals(106, baseline(k26, 180, "balanced", "29", null, ebike = true).forkPsi)
    }

    @Test
    fun riding_style_moves_air_and_dials() {
        val b = baseline(kit, 180, "balanced", "29", null)
        val p = baseline(kit, 180, "park", "29", null)
        assertEquals(b.forkPsi + 7, p.forkPsi)
        assertEquals(b.shockPsi + 15, p.shockPsi)
        assertEquals(b.v(kit, "fork_lsc") - 3, p.v(kit, "fork_lsc"))
        val plush = baseline(kit, 100, "plush", "29", null)
        assertEquals(100, plush.shockPsi)                    // kept inside the shock's range
    }

    @Test
    fun default_setup_has_every_dial_in_range() {
        for (f in cat.forks) for (sh in cat.shocks) {
            val k = cat.kit(f.id, sh.id)
            val d = defaultSetup(k)
            for (a in k.adjs) a.max?.let { m -> assertTrue("${k.key} ${a.key}", d.get(a) in Setup.UNSET..m) }
            for (fork in listOf(true, false)) {
                val s = k.part(fork).sag
                assertTrue("${k.key} psi", d.psi(fork) in s.psiLo..s.psiHi)
            }
        }
    }

    @Test
    fun a_setup_saved_with_a_bike_model_loads_that_models_parts() {
        val old = JSONObject("""{"bike":"pr-carbon","weight_lbs":205,"style":"park","wheel":"mullet",
            "fork":{"psi":101,"lsr":5},"shock":{"psi":210}}""")
        val k = cat.kitOf(old)
        assertEquals("fox-awlhd-rail|fox-float-rhythm", k.key)
        val s = parseSetup(old, k)
        assertEquals(listOf(205, "park", "mullet", 101, 210), listOf(s.weightLbs, s.style, s.wheel, s.forkPsi, s.shockPsi))
        // A fitted part saved then wins over the model's.
        val swapped = JSONObject("""{"bike":"pl-carbon-pro","fork_part":"fox38-factory-gripx2-2026"}""")
        assertEquals("fox38-factory-gripx2-2026|fox-floatx-factory", cat.kitOf(swapped).key)
    }

    @Test
    fun parts_travel_and_stroke_save_and_load() {
        val k = cat.kit("fox36-performance-grip", "fox-floatx2-2026", 150.0, 62.5)
        val s = defaultSetup(k).withLever(true, "FIRM").copy(ebike = true, wheel = "27.5")
        val json = s.toJson(k)
        val k2 = cat.kitOf(json)
        assertEquals(k.key, k2.key)
        assertEquals(150.0, k2.fork.sag.strokeMm, 0.0)
        assertEquals(150, k2.fork.travelMm)
        assertEquals(62.5, k2.shock.sag.strokeMm, 0.0)
        val back = parseSetup(json, k2)
        assertEquals(listOf("FIRM", true, "27.5"), listOf(back.forkLever, back.ebike, back.wheel))
    }

    @Test
    fun missing_values_fall_back_to_the_defaults() {
        val s = parseSetup(JSONObject("""{"fork":{"psi":90},"shock":{}}"""), kit)
        assertEquals(V(90, 5, 10, 4, 6, 180, 5, 6), s.v())
        assertEquals("29", parseSetup(JSONObject("""{"wheel":"26"}"""), kit).wheel)
    }

    @Test
    fun an_unknown_part_id_falls_back_to_the_default() {
        assertEquals("fox36-factory-gripx2", cat.kit("nope").fork.id)
    }

    @Test
    fun clicks_are_kept_inside_the_adjuster_range() {
        val d = defaultSetup(kit)
        val hsc = kit.adj("fork_hsc")!!
        assertEquals(8, d.with(hsc, 12).get(hsc))
        assertEquals(0, d.with(hsc, -3).get(hsc))
        assertEquals(130, d.withSetting(kit, "fork_psi", 500).forkPsi)
    }

    @Test
    fun symptoms_turn_the_right_dials() {
        val d = defaultSetup(kit)
        fun s(id: String) = SYMPTOMS.first { it.id == id }
        assertTrue(SYMPTOMS.all { it.fits(kit) })
        assertTrue(SYMPTOMS.none { it.id == "motor_squat" })
        assertEquals(8, s("brake_dive").apply(kit, d).get(kit.adj("fork_lsc")!!))
        assertEquals(7, s("harsh_hands").apply(kit, d).get(kit.adj("fork_hsc")!!))
        assertEquals(4, s("bucking").apply(kit, d).get(kit.adj("shock_lsr")!!))
        assertEquals(8, s("packing_down").apply(kit, d).get(kit.adj("shock_lsr")!!))
        assertEquals(4, s("fork_bottoming").apply(kit, d).get(kit.adj("fork_hsc")!!))
        s("poor_traction").apply(kit, d).let { assertEquals(7, it.get(kit.adj("shock_lsr")!!)); assertEquals(6, it.get(kit.adj("shock_lsc")!!)) }
        assertEquals(
            "Turn the fork's inner LSC knob 2 clicks clockwise (firmer). It props the front up under braking without making square-edge hits harsh.",
            s("brake_dive").remedy(kit, d),
        )
        assertEquals("Fork LSC 2 clicks firmer", s("brake_dive").action(kit))
        assertTrue(!s("poor_traction").remedy(kit, d).contains("motor"))
    }

    @Test
    fun changes_list_air_and_each_dial() {
        val d = defaultSetup(kit)
        // Riding style and wheels are kept with a profile; the rider's weight is not.
        assertEquals(listOf("Riding style: Balanced → Park", "Wheels: 29\" → Mullet"),
            d.copy(style = "park", wheel = "mullet", weightLbs = d.weightLbs + 20).changesFrom(kit, d.copy(style = "balanced", wheel = "29")).map { "${it.label}: ${it.was} → ${it.now}" })
        val c = d.withSetting(kit, "fork_psi", 99).withSetting(kit, "shock_lsr", 4).changesFrom(kit, d)
        assertEquals(listOf(Change("Fork air", 89, 99, "psi"), Change("Shock LSR", 6, 4, "clicks")), c)
    }

    @Test
    fun a_shock_with_no_published_rebound_start_stays_unset() {
        val k = cat.kit("fox-awlhd-rail", "fox-float-rhythm")
        val s = baseline(k, 180, "balanced", "29", null)
        assertEquals(Setup.UNSET, s.v(k, "shock_lsr"))
        assertEquals("—", s.shown(k.adj("shock_lsr")!!))
        assertEquals(7, s.v(k, "fork_lsr"))                  // FOX AWL HD rebound, 180-190 lb
        assertEquals(Setup.UNSET, SYMPTOMS.first { it.id == "bucking" }.apply(k, s).v(k, "shock_lsr"))
    }

    @Test
    fun float_x2_starts_from_fox_table_by_pressure() {
        val k = cat.kit(null, "fox-floatx2-2026")
        val s = baseline(k, 170, "balanced", "29", null)
        assertEquals(170, s.shockPsi)
        assertEquals(listOf(9, 5, 9, 4), listOf(s.v(k, "shock_lsr"), s.v(k, "shock_hsr"), s.v(k, "shock_lsc"), s.v(k, "shock_hsc")))  // 160-180 psi row
    }

    /** RockShox's 2026 and 2027 specification sheets: the pressures at 120, 140, 160, 180, 200 and 220 lb. */
    @Test
    fun rockshox_fork_pressure_follows_the_printed_chart_for_the_travel() {
        val charts = mapOf(
            ("rs-zeb-rc2-2026" to 160.0) to listOf(45, 54, 62, 70, 78, 87), ("rs-zeb-rc2-2026" to 170.0) to listOf(37, 45, 54, 62, 70, 78),
            ("rs-zeb-rc2-2026" to 190.0) to listOf(29, 37, 46, 54, 62, 70), ("rs-zeb-rc2-2027" to 150.0) to listOf(106, 125, 142, 157, 170, 181),
            ("rs-zeb-rc2-2027" to 180.0) to listOf(76, 95, 112, 127, 140, 151), ("rs-lyrik-rc2-2026" to 140.0) to listOf(60, 70, 80, 90, 100, 110),
            ("rs-lyrik-rc2-2026" to 160.0) to listOf(50, 60, 70, 80, 90, 100), ("rs-lyrik-rc2-2027" to 170.0) to listOf(84, 103, 120, 133, 144, 151),
            ("rs-pike-rc2-2024" to 120.0) to listOf(55, 65, 75, 85, 95, 105), ("rs-pike-rc2-2027" to 140.0) to listOf(50, 60, 70, 80, 90, 100),
        )
        for ((fork, psi) in charts) {
            val k = cat.kit(fork.first, travel = fork.second)
            listOf(120, 140, 160, 180, 200, 220).zip(psi).forEach { (lb, want) ->
                assertEquals("$fork at $lb lb", want.toDouble(), baseline(k, lb, "balanced", "29", null).forkPsi.toDouble(), 1.0)
                assertEquals("$fork at $lb lb, e-bike", want + 10.0, baseline(k, lb, "balanced", "29", null, ebike = true).forkPsi.toDouble(), 1.0)
            }
        }
    }

    @Test
    fun rockshox_rebound_comes_from_weight_and_compression_starts_in_the_middle() {
        val k = cat.kit("rs-zeb-rc2-2026", "rs-vivid-rc2t")
        val s = baseline(k, 180, "balanced", "29", null)
        assertEquals(listOf(2, 7, 10), listOf("fork_hsc", "fork_lsc", "fork_lsr").map { s.v(k, it) })
        assertEquals(listOf(2, 2, 12), listOf("shock_hsc", "shock_lsc", "shock_lsr").map { s.v(k, it) })
        assertEquals(180, s.shockPsi)
        // An e-bike counts as 15 lb more for the shock's rebound, and changes nothing on the fork's.
        val e = baseline(k, 180, "balanced", "29", null, ebike = true)
        assertEquals(listOf(10, 10), listOf(e.v(k, "fork_lsr"), e.v(k, "shock_lsr")))
        // Past the ends of the lines.
        assertEquals(1, baseline(k, 400, "balanced", "29", null).v(k, "shock_lsr"))
        assertEquals(17, baseline(cat.kit("rs-zeb-rc2-2026", travel = 190.0), 60, "balanced", "29", null).let { it.get(cat.kit("rs-zeb-rc2-2026").adj("fork_lsr")!!) })
    }

    @Test
    fun five_position_dials_move_one_click_at_a_time() {
        val k = cat.kit("rs-zeb-rc2-2026", "rs-superdeluxe-rc2t-2026")
        val park = baseline(k, 180, "park", "29", null)
        assertEquals(listOf(1, 4), listOf("fork_hsc", "fork_lsc").map { park.v(k, it) })
        assertEquals(1, baseline(k, 180, "enduro", "29", null).v(k, "shock_lsc"))
        val harsh = SYMPTOMS.first { it.id == "harsh_hands" }
        assertEquals("Fork HSC 1 click softer", harsh.action(k))
        assertTrue(harsh.remedy(k, park).contains("1 click counter-clockwise"))
        assertEquals(2, harsh.apply(k, park).v(k, "fork_hsc"))
    }

    @Test
    fun a_new_travel_moves_only_untouched_starting_values() {
        val a = cat.kit("rs-zeb-rc2-2026", travel = 170.0)
        val b = cat.kit("rs-zeb-rc2-2026", travel = 150.0)
        val s = baseline(a, 180, "balanced", "29", null)
        assertEquals(62 to 70, s.forkPsi to resized(a, b, s).forkPsi)
        assertEquals(baseline(b, 180, "balanced", "29", null), resized(a, b, s))
        val own = s.copy(forkPsi = 65)
        assertEquals(own.copy(forkSpacers = 2), resized(a, b, own))   // 1 token from the factory at 170 mm, 2 at 150
        // FOX's charts do not depend on travel; its factory spacers do.
        val fox = defaultSetup(kit)
        assertEquals(fox.copy(forkSpacers = 2), resized(kit, cat.kit(travel = 150.0), fox))
    }

    @Test
    fun odd_sizes_and_nulls_are_ignored() {
        for (bad in listOf(Double.NaN, Double.POSITIVE_INFINITY, 0.0, 5.0, 1e9)) {
            assertEquals(160.0, cat.defaultFork.sized(bad).sag.strokeMm, 0.0)
        }
        assertEquals(45.0, cat.defaultShock.sized(45.0).sag.strokeMm, 0.0)
        val o = JSONObject("""{"bike":"pr-carbon","fork_part":null,"fork_travel_mm":"x"}""")
        assertEquals("fox-awlhd-rail", cat.kitOf(o).fork.id)
        assertEquals(null, o.str("fork_part"))
    }

    @Test
    fun an_old_e_bike_setup_loads_as_an_e_bike() {
        val old = JSONObject("""{"bike":"pl-carbon-pro","fork":{"psi":99}}""")
        assertTrue(parseSetup(old, cat.kitOf(old)).ebike)
        assertTrue(!parseSetup(JSONObject("""{"fork":{"psi":99}}"""), kit).ebike)
        assertTrue(!parseSetup(JSONObject("""{"bike":"pl-carbon-pro","ebike":false}"""), kit).ebike)
    }

    @Test
    fun fox_34_and_40_start_from_their_own_charts() {
        fun at(id: String, lb: Int) = cat.kit(id).let { k -> k to baseline(k, lb, "balanced", "29", null) }
        assertEquals(92, at("fox34-performance-grip", 180).second.forkPsi)
        assertEquals(86, at("fox34-rhythm-grip", 180).second.forkPsi)
        // GRIP X on the 34SL: 10 clicks out in the 2026 manual, 5 in the 2027 one.
        for ((id, start) in listOf("fox34sl-gripx-2026" to 10, "fox34sl-gripx-2027" to 5)) {
            val (k, s) = at(id, 180)
            assertEquals(listOf(92, start, start, 7), listOf(s.forkPsi, s.v(k, "fork_hsc"), s.v(k, "fork_lsc"), s.v(k, "fork_lsr")))
        }
        // The 40's chart gives 76-87 psi for 180-210 lb.
        val (k, s) = at("fox40-factory-gripx2", 180)
        assertEquals(listOf(78, 5, 10, 6, 6), listOf(s.forkPsi, s.v(k, "fork_hsc"), s.v(k, "fork_lsc"), s.v(k, "fork_hsr"), s.v(k, "fork_lsr")))
        assertEquals(8, at("fox40-factory-gripx2", 125).let { (k2, s2) -> s2.v(k2, "fork_hsr") })   // printed as 10; the dial has 8
        val (g, gs) = at("fox40-grip", 180)
        assertEquals(listOf(78, 4, 7), listOf(gs.forkPsi, gs.v(g, "fork_lsc"), gs.v(g, "fork_lsr")))
        assertEquals("Turn the fork's compression knob 2 clicks clockwise (firmer). It props the front up under braking, and hits feel firmer too.",
            SYMPTOMS.first { it.id == "brake_dive" }.remedy(g, gs))
    }

    @Test
    fun marzocchi_starts_from_its_own_charts() {
        fun fork(id: String) = cat.kit(id).let { k -> baseline(k, 180, "balanced", "29", null).let { listOf(it.forkPsi, it.v(k, "fork_lsr")) } }
        assertEquals(listOf(80, 7), fork("mz-z1-grip"))
        assertEquals(listOf(80, 7), fork("mz-z1-rail"))
        assertEquals(listOf(79, 7), fork("mz-super-z"))
        assertEquals(listOf(86, 8), fork("mz-z2"))
        assertEquals(listOf(96, 7), fork("mz-z2-ebike"))
        val k = cat.kit(shockId = "mz-bomber-air")
        val s = baseline(k, 210, "balanced", "29", null)
        assertEquals(listOf(210, 5), listOf(s.shockPsi, s.v(k, "shock_lsr")))
    }

    /** RockShox's 2027 chart: ZEB Select at 170 mm, 137-150 psi for 180-200 lb; Lyrik Base at 160 mm, 80-90 psi. */
    @Test
    fun cheaper_rockshox_forks_start_from_their_own_values() {
        fun fork(id: String) = cat.kit(id).let { k -> k to baseline(k, 180, "balanced", "29", null) }
        assertEquals(137, fork("rs-zeb-select-2027").second.forkPsi)
        assertEquals(80, fork("rs-lyrik-base-2027").second.forkPsi)
        // The 2026 and 2027 charts, 20-25 psi above the 2025 one: 105 psi for 180 lb at 140 mm.
        assertEquals(105, fork("rs-psylo-gold").second.forkPsi)
        // RockShox gives no click count for this dial, so the app gives no starting click.
        val (k, s) = fork("rs-zeb-select-2026")
        assertEquals(Setup.UNSET, s.v(k, "fork_lsc"))
        assertEquals(12, s.v(k, "fork_lsr"))
    }

    @Test
    fun a_pressure_above_the_maximum_at_the_new_size_comes_down() {
        val short = cat.kit("rs-zeb-rc2-2027", "rs-vivid-rc2t", null, 65.0)
        val long = cat.kit("rs-zeb-rc2-2027", "rs-vivid-rc2t", null, 75.0)
        val s = baseline(short, 180, "balanced", "29", null).withPsi(short, false, 350)
        assertEquals(350, s.shockPsi)
        assertEquals(300, resized(short, long, s).shockPsi)
    }

    /** The ZEB Select's compression dial has no published start: only the rider sets it. */
    @Test
    fun a_riding_style_does_not_move_a_dial_only_the_rider_has_set() {
        val k = cat.kit("rs-zeb-select-2026")
        val a = k.adj("fork_lsc")!!
        var s = baseline(k, 180, "balanced", "29", null)
        assertEquals("—", s.shown(a))
        s = s.with(a, 6)
        repeat(3) { s = baseline(k, 180, "park", "29", s) }
        assertEquals(6, s.get(a))
        assertEquals("—", s.unset(a).shown(a))
    }

    @Test
    fun a_saved_pressure_above_the_maximum_loads_at_the_maximum() {
        val k = cat.kit("rs-zeb-rc2-2027", "rs-vivid-rc2t", null, 75.0)
        val o = baseline(k, 180, "balanced", "29", null).copy(shockPsi = 340).toJson(k)
        assertEquals(300, parseSetup(o, k).shockPsi)
    }

    @Test
    fun every_size_of_a_part_has_spacer_limits_unless_the_maker_gives_none() {
        val without = mutableListOf<String>()
        for (p in cat.forks + cat.shocks) for (mm in p.sizes) {
            val row = p.sized(mm).spacerRow
            if (row == null) without += "${p.id} $mm" else if (p.fork) assertTrue("${p.id} $mm", row.stock != null)
        }
        assertEquals(listOf("fox-float-performance 70.0", "fox-float-performance 75.0", "fox-float-rhythm 70.0", "fox-float-rhythm 75.0", "fox-floatx2-2026 45.0"), without)
    }

    @Test
    fun a_new_setup_has_the_factory_spacers_for_the_travel_and_version() {
        assertEquals(listOf(1, Setup.UNSET), defaultSetup(kit).let { listOf(it.forkSpacers, it.shockSpacers) })
        assertEquals(3, baseline(kit, 180, "balanced", "29", null, ebike = true).forkSpacers)
        assertEquals(3, baseline(kit, 180, "balanced", "29", defaultSetup(kit), ebike = true).forkSpacers)
        assertEquals(2, defaultSetup(cat.kit(travel = 150.0)).forkSpacers)
        // The rider's own count stays when the starting values are set again.
        assertEquals(5, baseline(kit, 180, "park", "29", defaultSetup(kit).withSpacers(kit, true, 5)).forkSpacers)
        assertEquals(3, defaultSetup(kit).withEbike(kit, true).forkSpacers)
        assertEquals(5, defaultSetup(kit).withSpacers(kit, true, 5).withEbike(kit, true).forkSpacers)
    }

    @Test
    fun spacers_stay_inside_the_limit_for_the_travel() {
        val d = defaultSetup(kit)
        assertEquals(6, d.withSpacers(kit, true, 9).forkSpacers)
        val k140 = cat.kit(travel = 140.0)
        val eight = defaultSetup(k140).withSpacers(k140, true, 8)
        assertEquals(6, resized(k140, kit, eight).forkSpacers)
        // A profile saved with 8 loads as 6 here, so it is not a change.
        assertEquals(emptyList<Change>(), resized(k140, kit, eight).changesFrom(kit, eight))
        assertEquals(4, resized(kit, k140, d).forkSpacers)         // factory count to factory count
        // A Float at 70 mm: no limit published, so no count.
        val f65 = cat.kit(shockId = "fox-float-performance", stroke = 65.0); val f70 = cat.kit(shockId = "fox-float-performance", stroke = 70.0)
        val four = defaultSetup(f65).withSpacers(f65, false, 4)
        assertEquals(Setup.UNSET, resized(f65, f70, four).shockSpacers)
        assertEquals(emptyList<Change>(), resized(f65, f70, four).changesFrom(f70, four))
    }

    /** RockShox's Vivid table: 360 psi with 0-4 tokens, 300 with 5 or 6. */
    @Test
    fun five_tokens_lower_the_vivids_maximum_pressure() {
        val k = cat.kit("rs-zeb-rc2-2027", "rs-vivid-rc2t", null, 65.0)
        val s = defaultSetup(k).withSpacers(k, false, 4).withPsi(k, false, 350)
        assertEquals(350, s.shockPsi)
        val five = s.withSpacers(k, false, 5)
        assertEquals(listOf(5, 300), listOf(five.shockSpacers, five.shockPsi))
        assertEquals(300, five.withPsi(k, false, 340).shockPsi)
        assertEquals(300, parseSetup(five.copy(shockPsi = 340).toJson(k), k).shockPsi)
        val short = cat.kit("rs-zeb-rc2-2027", "rs-vivid-rc2t", null, 45.0)
        assertEquals(4, resized(k, short, five).shockSpacers)
    }

    @Test
    fun spacers_save_load_and_show_as_a_change() {
        val d = defaultSetup(kit)
        val s = d.withSpacers(kit, true, 2).withSpacers(kit, false, 4)
        assertEquals(s, parseSetup(s.toJson(kit), kit))
        val c = s.changesFrom(kit, d.withSpacers(kit, false, 2))
        assertEquals(listOf("Fork volume spacers 1→2", "Shock volume spacer 0.2 in³→0.4 in³"), c.map { "${it.label} ${it.was}→${it.now}" })
        // Saved before the app kept spacers: not known in a profile, so no change; the factory count on the bike.
        val old = parseSetup(JSONObject("""{"fork":{"psi":89},"shock":{"psi":180}}"""), kit)
        assertEquals(Setup.UNSET, old.forkSpacers)
        assertEquals(emptyList<Change>(), s.changesFrom(kit, old))
        assertEquals(1, old.withFactorySpacers(kit).forkSpacers)
    }

    @Test
    fun symptoms_change_spacers_one_step_inside_the_limits() {
        fun s(id: String) = SYMPTOMS.first { it.id == id }
        val d = defaultSetup(kit)
        assertEquals("Turn the fork's outer HSC ring 1 click clockwise (firmer). If sag is right, changing the volume spacers from 1 to 2 (maximum 6) also helps.",
            s("fork_bottoming").remedy(kit, d))
        assertEquals("Fork volume spacers 1 → 2", s("fork_bottoming").spacerAction(kit, d))
        assertEquals(2, s("fork_bottoming").applySpacers(kit, d).forkSpacers)
        assertEquals("If sag is right, changing the volume spacers from 1 to 0 helps.", s("fork_short").remedy(kit, d))
        assertEquals("The volume spacers are already at 0.", s("fork_short").remedy(kit, d.withSpacers(kit, true, 0)))
        assertTrue(s("fork_bottoming").remedy(kit, d.withSpacers(kit, true, 6)).endsWith("The volume spacers are already at the maximum, 6."))
        // The Float X: sizes in cubic inches, and what the bike came with is not known.
        assertEquals("If sag is right, a larger volume spacer helps. The shock's volume spacer is not set in the app.", s("shock_bottoming").remedy(kit, d))
        assertEquals(null, s("shock_bottoming").spacerAction(kit, d))
        assertEquals("If sag is right, changing the volume spacer from 0.4 to 0.6 in³ (maximum 1 in³) helps.", s("shock_bottoming").remedy(kit, d.withSpacers(kit, false, 4)))
        assertEquals(10, s("shock_bottoming").applySpacers(kit, d.withSpacers(kit, false, 9)).shockSpacers)
        val sd = cat.kit(shockId = "rs-superdeluxe-rc2t-2027")
        assertTrue(s("shock_bottoming").remedy(sd, defaultSetup(sd).withSpacers(sd, false, 2)).endsWith("moving the token from 2 to 3 (maximum 5) also helps."))
    }
}
