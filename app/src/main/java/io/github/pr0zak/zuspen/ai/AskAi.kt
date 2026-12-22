package io.github.pr0zak.zuspen.ai

import android.content.Context
import io.github.pr0zak.zuspen.SecretStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import io.github.pr0zak.zuspen.suspension.Catalog
import io.github.pr0zak.zuspen.suspension.Kit
import io.github.pr0zak.zuspen.suspension.kit
import io.github.pr0zak.zuspen.suspension.kitOf
import io.github.pr0zak.zuspen.suspension.str
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Ask AI on the phone.
 * The rider's setup and wish go to the chosen provider (Claude, ChatGPT or Gemini,
 * with the adjuster ranges; Gemini Nano works differently, see [NanoAdvice]); the answer comes back as
 * changes, each held to a small step and clamped to the adjuster's real range here, so a bad suggestion can
 * never set an impossible value. API keys are kept in [SecretStore]; a daily cap
 * limits spend on the cloud providers.
 *
 * Plain HTTPS rather than the providers' SDKs: those would grow the APK a lot
 * (minify is off), for one request type each.
 */
object AskAi {
    const val DAILY_LIMIT = 40

    /** The most one answer may change a dial, in clicks, and the air, as a share of the pressure now. */
    private const val MAX_CLICKS = 3
    private const val MAX_AIR = 0.2

    data class Change(val setting: String, val label: String, val side: String, val key: String, val from: Int?, val to: Int, val unit: String, val why: String)
    data class Answer(val summary: String, val changes: List<Change>, val notes: List<String>)

    /** An error to show as is. */
    class Failure(message: String) : Exception(message)

    private class Spec(val label: String, val side: String, val key: String, val lo: Int, val hi: Int, val unit: String, val step: Int)

    /** The spacers in a saved setup's fork or shock, or -1. */
    private fun spacers(setup: JSONObject?, fork: Boolean): Int = setup?.optJSONObject(if (fork) "fork" else "shock")?.optInt("spacers", -1) ?: -1

    /** Air and every click adjuster of the bike's fork and shock, with their ranges. */
    private fun settings(kit: Kit, setup: JSONObject?): LinkedHashMap<String, Spec> {
        val out = LinkedHashMap<String, Spec>()
        for (fork in listOf(true, false)) {
            val part = kit.part(fork)
            val side = if (fork) "fork" else "shock"
            val name = if (fork) "Fork" else "Shock"
            out["${side}_psi"] = Spec("$name air", side, "psi", part.sag.psiLo, part.maxPsi(spacers(setup, fork)), "psi", part.sag.psiStep)
            kit.adjs.filter { it.fork == fork }.forEach { a ->
                out[a.key] = Spec(a.label, side, a.a.id, 0, a.max ?: 99, "clicks", 1)
            }
        }
        return out
    }

    /** The system prompt for this bike's parts. */
    internal fun systemPrompt(kit: Kit, setup: JSONObject? = null): String {
        val specs = settings(kit, setup)
        fun part(fork: Boolean): String {
            val p = kit.part(fork)
            val side = if (fork) "fork" else "shock"
            val head = if (fork) "Fork: ${p.name}${p.travelMm?.let { ", $it mm travel" } ?: ""}, air spring. Target sag about ${p.sag.targetPct}%."
                else "Shock: ${p.name} (${mmText(p.sag.strokeMm)} mm stroke). Target sag about ${p.sag.targetPct}%."
            val psi = specs.getValue("${side}_psi")
            val lines = mutableListOf(head, "- ${side}_psi: air pressure, ${psi.lo}-${psi.hi} psi, set in ${psi.step} psi steps.")
            kit.adjs.filter { it.fork == fork }.forEach { a ->
                val range = a.max?.let { "0-$it clicks" } ?: "clicks (the maker does not publish how many)"
                lines += "- ${a.key}: $range. ${a.a.what}"
            }
            p.lever?.let { l -> lines += "- The ${side}'s ${l.label.lowercase()} (${l.positions.joinToString("/")}) is set while riding; never change it." }
            val row = p.spacerRow
            p.spacers?.let { sp -> if (row != null) lines += "- ${sp.name}: ${if (sp.position) "one token in a numbered position, " else ""}0 to ${sp.text(row.max)}; more means more support near the end of the travel. They are inside the ${side}, so suggest a change to them in notes only, inside this range." }
            return lines.joinToString("\n")
        }
        return """You are a mountain-bike suspension tuner helping one rider set up their bike. The rider describes how they want the bike to feel; you suggest a few concrete changes to the settings below and explain each in plain words. The rider's message says whether it is an e-bike and which wheels it has.

${part(true)}

${part(false)}

Every click value is counted OUT from fully closed (clockwise). More clicks means softer compression or faster rebound; fewer clicks means firmer compression or slower rebound. Say "clockwise" (firmer/slower) or "counter-clockwise" (softer/faster) when you explain.

How to tune:
- Sag and air pressure come first. If a sag reading is outside the target, fix air before damping, and say so. If no sag reading is given, suggest the rider measure it.
- A sag reading is valid only at the pressure it was measured at. If the pressure has changed since, the reading is stale; say so.
- Keep changes small: 1-3 clicks or a few psi per setting, and at most 4 settings. One ride's test should be able to tell whether it worked.
- Keep the fork and shock balanced; if you change one end a lot, consider the other.
- If the request is something damping or air cannot fix (tire pressure, volume spacers, bar height, a service), put it in notes instead of forcing a change.
- If the request contradicts itself, explain the trade-off and pick the best compromise.
- Return only settings whose value actually changes, using the absolute new value.
"""
    }

    /** The answer's JSON schema. */
    private fun schema(kit: Kit): Map<String, Any> = mapOf(
        "type" to "object",
        "additionalProperties" to false,
        "required" to listOf("summary", "changes", "notes"),
        "properties" to mapOf(
            "summary" to mapOf("type" to "string", "description" to "Two or three sentences on the plan."),
            "changes" to mapOf(
                "type" to "array",
                "items" to mapOf(
                    "type" to "object",
                    "additionalProperties" to false,
                    "required" to listOf("setting", "to", "why"),
                    "properties" to mapOf(
                        "setting" to mapOf("type" to "string", "enum" to settings(kit, null).keys.toList()),
                        "to" to mapOf("type" to "integer", "description" to "The new absolute value (psi or clicks out)."),
                        "why" to mapOf("type" to "string", "description" to "One or two sentences: what the rider will feel."),
                    ),
                ),
            ),
            "notes" to mapOf(
                "type" to "array", "items" to mapOf("type" to "string"),
                "description" to "Checks or advice beyond the knobs; may be empty.",
            ),
        ),
    )

    /** Where Ask AI sends the question. [secret] names the key in [SecretStore]; Gemini Nano needs none. */
    enum class Provider(val id: String, val label: String, val company: String, val secret: String?, val model: String, val keyHelp: String, val placeholder: String) {
        ANTHROPIC("anthropic", "Claude", "Anthropic", SecretStore.ANTHROPIC_KEY, "claude-opus-5-5",
            "Anthropic API key (platform.claude.com → API Keys).", "sk-ant-…"),
        OPENAI("openai", "ChatGPT", "OpenAI", SecretStore.OPENAI_KEY, "gpt-6.2-sol",
            "OpenAI API key (platform.openai.com → API keys).", "sk-…"),
        GEMINI("gemini", "Gemini", "Google", SecretStore.GEMINI_KEY, "gemini-helium",
            "Gemini API key (aistudio.google.com → Get API key). Google has a free tier.", "AIza…"),
        NANO("nano", "Gemini Nano", "Google", null, "",
            "Runs on this phone, with no key and no internet.", "");

        companion object {
            fun of(id: String?): Provider = entries.firstOrNull { it.id == id } ?: ANTHROPIC
        }
    }

    data class Status(
        val provider: Provider,
        /** A key is saved, or Gemini Nano is ready. */
        val enabled: Boolean,
        val hint: String?,
        val usedToday: Int,
        val dailyLimit: Int,
        val nano: Nano.State,
    )

    private fun prefs(context: Context) = context.getSharedPreferences("zuspen", Context.MODE_PRIVATE)

    /** The provider picked on this phone. Gemini Nano stays picked when the phone loses it, so no question goes to a cloud provider unasked. */
    fun chosen(context: Context): Provider = Provider.of(prefs(context).getString("ai_provider", null))

    fun choose(context: Context, p: Provider) { prefs(context).edit().putString("ai_provider", p.id).apply() }

    suspend fun status(context: Context): Status = withContext(Dispatchers.IO) {
        val nano = Nano.state()
        val p = chosen(context)
        val key = p.secret?.let { SecretStore(context).get(it) }
        val enabled = if (p == Provider.NANO) nano == Nano.State.READY else !key.isNullOrEmpty()
        Status(p, enabled, key?.takeLast(4)?.let { "…$it" }, usedToday(context), DAILY_LIMIT, nano)
    }

    /** The request that checks a key: a list of models, which costs nothing. */
    private fun keyCheck(p: Provider, key: String): Pair<Int, String> = when (p) {
        Provider.ANTHROPIC -> call("GET", "$ANTHROPIC_API/v1/models?limit=1", anthropicHeaders(key), null, 20_000)
        Provider.OPENAI -> call("GET", "$OPENAI_API/v1/models", openaiHeaders(key), null, 20_000)
        Provider.GEMINI -> call("GET", "$GEMINI_API/v1beta/models?pageSize=1", geminiHeaders(key), null, 20_000)
        Provider.NANO -> 200 to ""
    }

    /** Google answers 400 with API_KEY_INVALID to a key it does not know; the others 401 or 403. */
    internal fun rejected(p: Provider, code: Int, body: String) = code == 401 || code == 403 ||
        (p == Provider.GEMINI && code == 400 && (body.contains("API_KEY_INVALID") || body.contains("API key not valid", ignoreCase = true)))

    /** Checks [key] with [p], then keeps it; null removes the key. */
    suspend fun saveKey(context: Context, p: Provider, key: String?): Status = withContext(Dispatchers.IO) {
        val store = SecretStore(context)
        val name = p.secret ?: throw Failure("Gemini Nano needs no key.")
        if (key == null) {
            store.put(name, null)
            return@withContext status(context)
        }
        val k = key.trim()
        if (!SecretStore.isHeaderSafe(k)) throw Failure("The key is empty or contains spaces or other characters a key does not have.")
        if (k.length > 300) throw Failure("The key is too long.")
        val (code, text) = try {
            keyCheck(p, k)
        } catch (e: IOException) {
            throw Failure("Could not reach ${p.company}.")
        }
        when {
            code == 200 -> Unit
            rejected(p, code, text) -> throw Failure("${p.company} rejected this API key.")
            else -> throw Failure("${p.company} API error $code.")
        }
        store.put(name, k)
        status(context)
    }

    /** Checks the saved key with its provider (a list of models); a sentence saying what happened. */
    suspend fun testKey(context: Context, p: Provider): String = withContext(Dispatchers.IO) {
        val key = p.secret?.let { SecretStore(context).get(it) } ?: return@withContext "No key saved."
        val (code, text) = try {
            keyCheck(p, key)
        } catch (e: IOException) {
            return@withContext "Could not reach ${p.company}."
        }
        when {
            code == 200 -> "${p.company} accepted the key."
            rejected(p, code, text) -> "${p.company} rejected the key."
            else -> "${p.company} API error $code."
        }
    }

    /** Asks the chosen provider for changes toward [feel], given [setup] (the screen's setup JSON with sag). */
    suspend fun ask(context: Context, feel: String, setup: JSONObject): Answer = withContext(Dispatchers.IO) {
        val p = chosen(context)
        val wish = feel.trim()
        if (wish.isEmpty()) throw Failure("No feel entered.")
        if (wish.length > 2000) throw Failure("Longer than 2000 characters.")
        val kit = Catalog.load(context).kitOf(setup)
        if (p == Provider.NANO) {
            if (Nano.state() != Nano.State.READY) throw Failure("Gemini Nano is not ready on this phone.")
            val a = NanoAdvice.answer(NanoAdvice.read(Nano.generate(NanoAdvice.prompt(wish)), wish), setup, kit)
            return@withContext if (NanoAdvice.namesBothEnds(wish)) a.copy(notes = a.notes + "Gemini Nano answers one problem at a time.") else a
        }
        val system = systemPrompt(kit, setup)
        val user = "Current setup:\n${describe(setup, kit)}\n\nThe feel I want:\n$wish"
        val key = SecretStore(context).get(p.secret!!) ?: throw Failure("Ask AI is off: no ${p.company} API key.")
        // Check and count together, so parallel questions cannot pass the cap.
        val allowed = synchronized(this@AskAi) { if (usedToday(context) >= DAILY_LIMIT) false else { countUse(context); true } }
        if (!allowed) throw Failure("Daily Ask AI limit reached ($DAILY_LIMIT).")
        val text = try {
            cloud(p, key, system, user, kit)
        } catch (e: Throwable) {
            uncountUse(context) // only answered questions count
            throw e
        }
        val o = jsonIn(text) ?: throw Failure("No usable answer.")
        val changes = o.optJSONArray("changes") ?: JSONArray()
        val notes = o.optJSONArray("notes") ?: JSONArray()
        Answer(
            o.str("summary").orEmpty(),
            clean((0 until changes.length()).mapNotNull { changes.optJSONObject(it) }, setup, kit),
            (0 until notes.length()).map { notes.optString(it) }.filter { it.isNotBlank() },
        )
    }

    /** One question to a cloud provider; returns the answer's text (JSON by schema). */
    private fun cloud(p: Provider, key: String, system: String, user: String, kit: Kit): String {
        val schema = JSONObject(schema(kit))
        fun send(url: String, headers: Map<String, String>, body: JSONObject): Pair<Int, String> = try {
            call("POST", url, headers, body.toString(), 150_000)
        } catch (e: IOException) {
            throw Failure("Could not reach ${p.company}.")
        }
        fun check(code: Int, body: String) = when {
            code == 200 -> Unit
            rejected(p, code, body) -> throw Failure("${p.company} rejected this API key.")
            code == 429 -> throw Failure("${p.company} is rate limiting requests.")
            else -> throw Failure("${p.company} API error $code.")
        }
        return when (p) {
            Provider.ANTHROPIC -> {
                val (code, text) = send("$ANTHROPIC_API/v1/messages", anthropicHeaders(key) + ("anthropic-beta" to "server-side-fallback-2026-07-01"),
                    anthropicBody(system, user, schema))
                check(code, text)
                anthropicText(text)
            }
            Provider.OPENAI -> {
                val (code, text) = send("$OPENAI_API/v1/responses", openaiHeaders(key), openaiBody(p.model, system, user, schema))
                check(code, text)
                openaiText(text)
            }
            Provider.GEMINI -> {
                val url = "$GEMINI_API/v1beta/models/${p.model}:generateContent"
                var (code, text) = send(url, geminiHeaders(key), geminiBody(system, user, schema, jsonSchema = true))
                // A model that does not take full JSON Schema: the older OpenAPI-style field, without additionalProperties.
                if (code == 400 && (text.contains("responseJsonSchema") || text.contains("additionalProperties"))) {
                    val retry = send(url, geminiHeaders(key), geminiBody(system, user, schema, jsonSchema = false))
                    code = retry.first; text = retry.second
                }
                check(code, text)
                geminiText(text)
            }
            Provider.NANO -> error("not a cloud provider")
        }
    }

    private const val ANTHROPIC_API = "https://api.anthropic.com"
    private const val OPENAI_API = "https://api.openai.com"
    private const val GEMINI_API = "https://generativelanguage.googleapis.com"

    private fun anthropicHeaders(key: String) = mapOf("x-api-key" to key, "anthropic-version" to "2026-10-21")
    private fun openaiHeaders(key: String) = mapOf("Authorization" to "Bearer $key")
    private fun geminiHeaders(key: String) = mapOf("x-goog-api-key" to key)

    internal fun anthropicBody(system: String, user: String, schema: JSONObject): JSONObject = JSONObject()
        .put("model", Provider.ANTHROPIC.model)
        .put("max_tokens", 16000)
        .put("system", system)
        .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", user)))
        .put("output_config", JSONObject()
            .put("effort", "medium")
            .put("format", JSONObject().put("type", "json_schema").put("schema", schema)))
        // A request the model declines is retried on a fallback model.
        .put("fallbacks", "default")

    internal fun anthropicText(body: String): String {
        val resp = runCatching { JSONObject(body) }.getOrNull() ?: throw Failure("No usable answer.")
        when (resp.optString("stop_reason")) {
            "refusal" -> throw Failure("The model declined this request.")
            "max_tokens" -> throw Failure("The answer was cut off at its length limit.")
        }
        val blocks = resp.optJSONArray("content") ?: JSONArray()
        return (0 until blocks.length()).mapNotNull { blocks.optJSONObject(it) }
            .filter { it.optString("type") == "text" }.joinToString("") { it.optString("text") }
    }

    internal fun openaiBody(model: String, system: String, user: String, schema: JSONObject): JSONObject = JSONObject()
        .put("model", model)
        .put("input", JSONArray()
            .put(JSONObject().put("role", "system").put("content", system))
            .put(JSONObject().put("role", "user").put("content", user)))
        .put("text", JSONObject().put("format", JSONObject()
            .put("type", "json_schema").put("name", "dial_changes").put("schema", schema).put("strict", true)))

    internal fun openaiText(body: String): String {
        val resp = runCatching { JSONObject(body) }.getOrNull() ?: throw Failure("No usable answer.")
        when (resp.optString("status")) {
            "failed" -> throw Failure("OpenAI could not answer (${resp.optJSONObject("error")?.str("code") ?: "failed"}).")
            "incomplete" -> throw Failure("The answer is incomplete (${resp.optJSONObject("incomplete_details")?.str("reason") ?: "no reason given"}).")
        }
        val out = resp.optJSONArray("output") ?: JSONArray()
        val parts = (0 until out.length()).mapNotNull { out.optJSONObject(it) }
            .filter { it.optString("type") == "message" }
            .flatMap { m -> m.optJSONArray("content")?.let { c -> (0 until c.length()).mapNotNull { c.optJSONObject(it) } }.orEmpty() }
        if (parts.any { it.optString("type") == "refusal" }) throw Failure("The model declined this request.")
        return parts.filter { it.optString("type") == "output_text" }.joinToString("") { it.optString("text") }
    }

    internal fun geminiBody(system: String, user: String, schema: JSONObject, jsonSchema: Boolean): JSONObject = JSONObject()
        .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system))))
        .put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", JSONArray().put(JSONObject().put("text", user)))))
        .put("generationConfig", JSONObject()
            .put("responseMimeType", "application/json")
            .put(if (jsonSchema) "responseJsonSchema" else "responseSchema", if (jsonSchema) schema else withoutExtras(schema)))

    /** The schema without additionalProperties, which Gemini's older schema field does not take. */
    private fun withoutExtras(o: JSONObject): JSONObject {
        val out = JSONObject()
        for (k in o.keys()) {
            if (k == "additionalProperties") continue
            out.put(k, when (val v = o.get(k)) {
                is JSONObject -> withoutExtras(v)
                is JSONArray -> JSONArray().apply { for (i in 0 until v.length()) put(v.get(i).let { if (it is JSONObject) withoutExtras(it) else it }) }
                else -> v
            })
        }
        return out
    }

    internal fun geminiText(body: String): String {
        val resp = runCatching { JSONObject(body) }.getOrNull() ?: throw Failure("No usable answer.")
        resp.optJSONObject("promptFeedback")?.optString("blockReason")?.takeIf { it.isNotBlank() }?.let {
            throw Failure("Google blocked this request ($it).")
        }
        val cand = resp.optJSONArray("candidates")?.optJSONObject(0) ?: throw Failure("No usable answer.")
        val parts = cand.optJSONObject("content")?.optJSONArray("parts") ?: JSONArray()
        // Thinking models send their thoughts as parts marked "thought"; only the answer counts.
        val text = (0 until parts.length()).mapNotNull { parts.optJSONObject(it) }.filter { !it.optBoolean("thought") }.joinToString("") { it.optString("text") }
        val finish = cand.str("finishReason")
        if (finish != null && finish != "STOP") throw Failure("No usable answer (finish reason $finish).")
        if (text.isBlank()) throw Failure("No usable answer.")
        return text
    }

    /** The JSON object in a reply: the whole reply, or the part between the first { and the last }. */
    internal fun jsonIn(text: String): JSONObject? {
        runCatching { JSONObject(text.trim()) }.getOrNull()?.let { return it }
        val a = text.indexOf('{'); val b = text.lastIndexOf('}')
        return if (a in 0 until b) runCatching { JSONObject(text.substring(a, b + 1)) }.getOrNull() else null
    }

    /** One request; returns the status and the body (the error body on failure). */
    private fun call(method: String, url: String, headers: Map<String, String>, body: String?, timeoutMs: Int): Pair<Int, String> {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = method
        conn.instanceFollowRedirects = false // the key goes to the provider's own host only
        conn.connectTimeout = 15_000
        conn.readTimeout = timeoutMs
        headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
        try {
            if (body != null) {
                val bytes = body.toByteArray()
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")
                conn.setFixedLengthStreamingMode(bytes.size)
                conn.outputStream.use { it.write(bytes) }
            }
            val code = conn.responseCode
            val text = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
            return code to text
        } finally {
            conn.disconnect()
        }
    }

    /** Clamp each change to its adjuster's range (air in the part's pump steps); hold it to a small step from the value now; drop no-ops and repeats. */
    internal fun clean(changes: List<JSONObject>, setup: JSONObject, kit: Kit): List<Change> {
        val specs = settings(kit, setup)
        val out = LinkedHashMap<String, Change>()
        for (c in changes) {
            val name = c.optString("setting")
            val spec = specs[name] ?: continue
            if (!c.has("to")) continue
            val cur = setup.optJSONObject(spec.side)?.let { if (it.has(spec.key) && !it.isNull(spec.key)) it.optInt(spec.key) else null }
                ?.takeIf { it >= 0 }   // -1: a dial that is not set
            val raw = c.optDouble("to")
            if (raw.isNaN()) continue
            var to = raw.toInt().coerceIn(spec.lo, spec.hi)
            // For a 5 psi step, to / 5 never ends in .5 for a whole number, so this matches Python's round().
            if (spec.step > 1) to = ((to / spec.step.toDouble()).roundToInt() * spec.step).coerceIn(spec.lo, spec.hi)
            val asked = to
            if (cur != null) {
                val most = if (spec.key == "psi") ((cur * MAX_AIR / spec.step).toInt() * spec.step).coerceAtLeast(spec.step) else MAX_CLICKS
                to = to.coerceIn(cur - most, cur + most)
            }
            if (cur == to) continue
            val unit = if (spec.key == "psi") " psi" else ""
            val held = if (to != asked) " The AI suggested $asked$unit; one answer changes this by at most ${abs(to - cur!!)}${unit.ifEmpty { " clicks" }}." else ""
            out[name] = Change(name, spec.label, spec.side, spec.key, cur, to, spec.unit, c.optString("why").take(600) + held)
        }
        return out.values.toList()
    }

    internal fun describe(setup: JSONObject, kit: Kit): String {
        val f = setup.optJSONObject("fork") ?: JSONObject()
        val s = setup.optJSONObject("shock") ?: JSONObject()
        // Every value is cut short: the setup may come from the dashboard, and only
        // numbers and short words belong here.
        fun v(o: JSONObject, k: String): String = if (o.has(k) && !o.isNull(k)) o.get(k).toString().take(24) else "None"
        val wheel = when (setup.optString("wheel")) { "mullet" -> "mullet (29 in front, 27.5 in rear)"; "27.5" -> "27.5 in"; else -> "29 in" }
        val ebike = if (setup.optBoolean("ebike")) " It is an e-bike." else ""
        fun dials(fork: Boolean, o: JSONObject) = kit.adjs.filter { it.fork == fork }.joinToString(", ") { a -> if (o.optInt(a.a.id, 0) < 0) "${a.a.short} not set" else "${a.a.short} ${v(o, a.a.id)}${a.max?.let { "/$it" } ?: ""}" }
        val lines = mutableListOf(
            "Rider weight with gear: ${v(setup, "weight_lbs")} lb. Riding style: ${v(setup, "style")}. Wheels: $wheel.$ebike",
            "Fork now: ${v(f, "psi")} psi, ${dials(true, f)}" +
                (kit.fork.lever?.let { l -> ", ${l.label.lowercase()} ${if (f.has("lever") && !f.isNull("lever")) v(f, "lever") else l.positions.first()}" } ?: "") + ".",
            "Shock now: ${v(s, "psi")} psi, ${dials(false, s)}" +
                (kit.shock.lever?.let { l -> ", ${l.label.lowercase()} ${if (s.has("lever") && !s.isNull("lever")) v(s, "lever") else l.positions.first()}" } ?: "") + ".",
        )
        for (fork in listOf(true, false)) {
            val part = kit.part(fork)
            val sp = part.spacers ?: continue
            if (part.spacerRow == null) continue
            val n = spacers(setup, fork)
            val stock = part.stockSpacers(setup.optBoolean("ebike"))
            lines += "${if (fork) "Fork" else "Shock"} ${sp.inText}: ${if (n < 0) "not known" else sp.text(n)}${if (stock >= 0) " (from the factory: ${sp.text(stock)})" else ""}."
        }
        val sag = setup.optJSONObject("sag") ?: JSONObject()
        for ((side, stroke, label) in listOf(Triple("fork", kit.fork.sag.strokeMm, "Fork"), Triple("shock", kit.shock.sag.strokeMm, "Shock"))) {
            val r = sag.optJSONObject(side) ?: JSONObject()
            val mm = r.optDouble("mm")
            if (mm.isNaN() || mm <= 0) { lines += "$label sag: not measured."; continue }
            val pct = 100 * mm / stroke
            val atPsi = v(r, "psi")
            val nowPsi = (if (side == "fork") f else s).let { v(it, "psi").takeIf { p -> p != "None" } }
            val stale = atPsi != "None" && nowPsi != null && atPsi != nowPsi
            val mmStr = mmText(mm)
            lines += "$label sag: $mmStr mm of ${mmText(stroke)} mm = ${"%.1f".format(java.util.Locale.ROOT, pct)}%, measured at $atPsi psi" +
                (r.optString("at").take(32).takeIf { it.isNotBlank() && it != "null" }?.let { " on $it" } ?: "") +
                (if (stale) " (stale: air is now $nowPsi psi)." else ".")
        }
        val profile = if (setup.isNull("active_profile")) "" else setup.optString("active_profile")
        if (profile.isNotBlank() && profile != "custom") lines += "Started from the saved profile \"${profile.take(60)}\"."
        return lines.joinToString("\n")
    }

    private fun usedToday(context: Context): Int {
        val sp = prefs(context)
        return if (sp.getString("ai_used_day", "") == LocalDate.now().toString()) sp.getInt("ai_used", 0) else 0
    }

    private fun uncountUse(context: Context) = synchronized(this) {
        val sp = prefs(context)
        if (sp.getString("ai_used_day", "") == LocalDate.now().toString()) sp.edit().putInt("ai_used", (sp.getInt("ai_used", 0) - 1).coerceAtLeast(0)).commit()
    }

    private fun countUse(context: Context) {
        val sp = context.getSharedPreferences("zuspen", Context.MODE_PRIVATE)
        val today = LocalDate.now().toString()
        val n = if (sp.getString("ai_used_day", "") == today) sp.getInt("ai_used", 0) else 0
        sp.edit().putString("ai_used_day", today).putInt("ai_used", n + 1).commit()
    }
}

/** "55" or "52.5": millimetres without a trailing ".0". */
internal fun mmText(mm: Double): String = if (mm == Math.floor(mm)) mm.toLong().toString() else mm.toString()
