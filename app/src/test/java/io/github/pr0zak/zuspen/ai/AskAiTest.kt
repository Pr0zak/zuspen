package io.github.pr0zak.zuspen.ai

import io.github.pr0zak.zuspen.suspension.Catalog
import io.github.pr0zak.zuspen.suspension.kit
import org.json.JSONObject
import org.junit.Assert.assertTrue
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

/** The clamping rules that keep suggestions inside each adjuster's range. */
class AskAiTest {
    private val kit = Catalog.parse(File("src/main/assets/suspension-catalog.json").readText()).kit()
    private val setup = JSONObject("""{"fork":{"psi":90,"hsc":4,"lsc":8,"hsr":4,"lsr":8},"shock":{"psi":200,"lsc":5,"lsr":7}}""")

    private fun ch(setting: String, to: Any) = JSONObject().put("setting", setting).put("to", to).put("why", "w")

    @Test fun clamps_rounds_and_drops_no_ops() {
        val out = AskAi.clean(
            listOf(
                ch("fork_lsc", 40),        // above 16 → 16, 3 clicks at most from 8 → 11
                ch("fork_hsc", -3),        // below 0 → 0, 3 clicks at most from 4 → 1
                ch("shock_psi", 203),      // 5 psi steps → 205
                ch("shock_psi", 207),      // a repeat: the last one wins → 205 (207/5=41.4)
                ch("fork_psi", 90),        // unchanged → dropped
                ch("shock_lever", 1),      // not a setting → dropped
                ch("shock_lsr", "x"),      // not a number → dropped
            ),
            setup, kit,
        )
        assertEquals(listOf("fork_lsc" to 11, "fork_hsc" to 1, "shock_psi" to 205), out.map { it.setting to it.to })
        assertEquals(8, out[0].from)
        assertEquals("Fork LSC", out[0].label)
        assertEquals("w The AI suggested 16; one answer changes this by at most 3 clicks.", out[0].why)
        assertEquals("w", out[2].why)
        assertEquals(240, AskAi.clean(listOf(ch("shock_psi", 300)), setup, kit).single().to)
    }

    @Test fun a_dial_that_is_not_set_has_no_value_to_count_from() {
        val setup = JSONObject().put("fork", JSONObject().put("psi", 80).put("lsc", -1))
        val out = AskAi.clean(listOf(ch("fork_lsc", 3)), setup, Catalog.parse(File("src/main/assets/suspension-catalog.json").readText()).kit("rs-zeb-select-2026"))
        assertEquals(null, out.single().from)
        assertEquals(3, out.single().to)
    }

    @Test fun prompt_names_the_bikes_parts_and_ranges() {
        val p = AskAi.systemPrompt(kit)
        assertTrue(p.contains("Fork: FOX 36 Factory GRIP X2, 160 mm travel"))
        assertTrue(p.contains("- fork_lsc: 0-16 clicks."))
        assertTrue(p.contains("- shock_psi: air pressure, 100-320 psi, set in 5 psi steps."))
        assertTrue(p.contains("- shock_lsr: 0-14 clicks."))
        assertTrue(p.contains("shock's climb switch (OPEN/FIRM) is set while riding"))
        assertTrue(p.contains("Shock: FOX Float X Factory EVOL (55 mm stroke)"))
        assertTrue(!p.contains("Avinox") && !p.contains("e-MTB"))
    }

    @Test fun spacers_are_described_and_lower_the_pressure_limit() {
        val k = Catalog.parse(File("src/main/assets/suspension-catalog.json").readText()).kit("rs-zeb-rc2-2027", "rs-vivid-rc2t")
        val s = JSONObject("""{"fork":{"psi":130,"spacers":1},"shock":{"psi":290,"spacers":5}}""")
        assertTrue(AskAi.systemPrompt(k, s).contains("- shock_psi: air pressure, 50-300 psi"))
        assertTrue(AskAi.systemPrompt(k, s).contains("- Bottomless Tokens: 0 to 6;"))
        assertEquals(300, AskAi.clean(listOf(ch("shock_psi", 350)), s, k).single().to)
        val text = AskAi.describe(s, k)
        assertTrue(text.contains("Fork Bottomless Tokens: 1 (from the factory: 0)."))
        assertTrue(AskAi.describe(setup, kit).contains("Shock volume spacer: not known."))
    }

    private val schema = JSONObject("""{"type":"object","additionalProperties":false,"required":["summary"],
        "properties":{"summary":{"type":"string"},"changes":{"type":"array","items":{"type":"object","additionalProperties":false,"properties":{"to":{"type":"integer"}}}}}}""")

    @Test fun openai_request_and_reply() {
        val b = AskAi.openaiBody("m", "sys", "hi", schema)
        assertEquals("system", b.getJSONArray("input").getJSONObject(0).getString("role"))
        val f = b.getJSONObject("text").getJSONObject("format")
        assertEquals(listOf("json_schema", true), listOf(f.getString("type"), f.getBoolean("strict")))
        val reply = """{"status":"completed","output":[{"type":"reasoning"},{"type":"message","content":[{"type":"output_text","text":"{\"summary\":"},{"type":"output_text","text":"\"ok\"}"}]}]}"""
        assertEquals("{\"summary\":\"ok\"}", AskAi.openaiText(reply))
        val refusal = """{"output":[{"type":"message","content":[{"type":"refusal","refusal":"no"}]}]}"""
        assertEquals("The model declined this request.", runCatching { AskAi.openaiText(refusal) }.exceptionOrNull()?.message)
    }

    @Test fun gemini_request_and_reply() {
        val b = AskAi.geminiBody("sys", "hi", schema, jsonSchema = true)
        assertEquals("sys", b.getJSONObject("systemInstruction").getJSONArray("parts").getJSONObject(0).getString("text"))
        assertTrue(b.getJSONObject("generationConfig").getJSONObject("responseJsonSchema").has("additionalProperties"))
        val old = AskAi.geminiBody("sys", "hi", schema, jsonSchema = false).getJSONObject("generationConfig").getJSONObject("responseSchema")
        assertTrue(!old.toString().contains("additionalProperties"))
        assertEquals("integer", old.getJSONObject("properties").getJSONObject("changes").getJSONObject("items").getJSONObject("properties").getJSONObject("to").getString("type"))
        val reply = """{"candidates":[{"content":{"parts":[{"text":"{\"summary\":\"ok\"}"}]},"finishReason":"STOP"}]}"""
        assertEquals("{\"summary\":\"ok\"}", AskAi.geminiText(reply))
        val blocked = """{"promptFeedback":{"blockReason":"SAFETY"}}"""
        assertEquals("Google blocked this request (SAFETY).", runCatching { AskAi.geminiText(blocked) }.exceptionOrNull()?.message)
    }

    @Test fun anthropic_reply() {
        assertEquals("{}", AskAi.anthropicText("""{"stop_reason":"end_turn","content":[{"type":"thinking"},{"type":"text","text":"{}"}]}"""))
    }

    @Test fun json_is_found_in_a_chatty_reply() {
        assertEquals("ok", AskAi.jsonIn("Sure! ```json\n{\"summary\": \"ok\"}\n```")?.getString("summary"))
        assertEquals(null, AskAi.jsonIn("no json here"))
    }

    @Test fun only_a_key_error_counts_as_a_rejected_key() {
        val g = AskAi.Provider.GEMINI
        assertTrue(AskAi.rejected(g, 400, """{"error":{"status":"INVALID_ARGUMENT","details":[{"reason":"API_KEY_INVALID"}]}}"""))
        assertTrue(!AskAi.rejected(g, 400, """{"error":{"status":"FAILED_PRECONDITION","message":"User location is not supported"}}"""))
        assertTrue(AskAi.rejected(AskAi.Provider.OPENAI, 401, ""))
        assertTrue(!AskAi.rejected(AskAi.Provider.OPENAI, 400, "API_KEY_INVALID"))
    }

    @Test fun gemini_thoughts_and_stops() {
        val reply = """{"candidates":[{"content":{"parts":[{"text":"I think {maybe}","thought":true},{"text":"{\"summary\":\"ok\"}"}]},"finishReason":"STOP"}]}"""
        assertEquals("{\"summary\":\"ok\"}", AskAi.geminiText(reply))
        val cut = """{"candidates":[{"content":{"parts":[{"text":"{\"summ"}]},"finishReason":"MAX_TOKENS"}]}"""
        assertEquals("No usable answer (finish reason MAX_TOKENS).", runCatching { AskAi.geminiText(cut) }.exceptionOrNull()?.message)
    }

    @Test fun openai_incomplete_and_anthropic_cut_off() {
        val inc = """{"status":"incomplete","incomplete_details":{"reason":"max_output_tokens"},"output":[]}"""
        assertEquals("The answer is incomplete (max_output_tokens).", runCatching { AskAi.openaiText(inc) }.exceptionOrNull()?.message)
        assertEquals("The answer was cut off at its length limit.",
            runCatching { AskAi.anthropicText("""{"stop_reason":"max_tokens","content":[]}""") }.exceptionOrNull()?.message)
    }
}
