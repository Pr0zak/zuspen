package io.github.pr0zak.zuspen

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveable
import kotlin.math.roundToInt
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarDuration
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import io.github.pr0zak.zuspen.suspension.Adj
import io.github.pr0zak.zuspen.suspension.Catalog
import io.github.pr0zak.zuspen.suspension.Change
import io.github.pr0zak.zuspen.suspension.Kit
import io.github.pr0zak.zuspen.suspension.STYLES
import io.github.pr0zak.zuspen.suspension.WHEELS
import io.github.pr0zak.zuspen.suspension.styleName
import io.github.pr0zak.zuspen.suspension.wheelName
import io.github.pr0zak.zuspen.suspension.Part
import io.github.pr0zak.zuspen.ai.mmText
import io.github.pr0zak.zuspen.suspension.SYMPTOMS
import io.github.pr0zak.zuspen.suspension.Sag
import io.github.pr0zak.zuspen.suspension.Setup
import io.github.pr0zak.zuspen.suspension.Symptom
import io.github.pr0zak.zuspen.suspension.baseline
import io.github.pr0zak.zuspen.suspension.clicksText
import io.github.pr0zak.zuspen.suspension.defaultSetup
import io.github.pr0zak.zuspen.suspension.resized
import io.github.pr0zak.zuspen.suspension.kit
import io.github.pr0zak.zuspen.suspension.kitOf
import io.github.pr0zak.zuspen.suspension.parseSetup
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/*
 * Suspension setup for the chosen bike's fork and shock, from the parts
 * catalog (web/suspension-catalog.json).
 *
 * The working setup (what the knobs are set to now) autosaves on the phone.
 * Saved profiles only change when the rider presses Save or edits them, so the
 * screen can always show how far the knobs are from the chosen profile and
 * which way to turn them to get back.
 */

private val AirOrange = Color(0xFFEB6834)
private const val NO_PROFILE = "custom"

private data class Profile(val name: String, val setup: Setup)

internal fun hueOf(name: String, rebound: Boolean = false): DialHue = when (name) {
    "blue" -> DialHue.Blue; "red" -> DialHue.Red; "black-red" -> DialHue.BlackRed; "silver" -> DialHue.Silver; "gray" -> DialHue.Gray
    "black-blue" -> DialHue.BlackBlue; "gold" -> DialHue.Gold
    else -> if (rebound) DialHue.BlackRebound else DialHue.Black
}
internal val Adj.hue: DialHue get() = hueOf(a.hue, rebound)


/** "5/10/4/6" for one part's dials, in catalog order. */
private fun Setup.dialsText(kit: Kit, fork: Boolean): String = kit.adjs.filter { it.fork == fork }.joinToString("/") { shown(it) }

/** "HSC/LSC/HSR/LSR" for one part. */
private fun dialNames(kit: Kit, fork: Boolean): String = kit.adjs.filter { it.fork == fork }.joinToString("/") { it.a.short }

/** "/8", or nothing when the maker does not publish the count. */
private fun Adj.ofMax(): String = max?.let { "/$it" } ?: ""

// ---------- sag ----------

/** A measured sag, valid only at the air pressure it was taken at. */
private data class SagReading(val mm: Double, val psi: Int, val at: String)

private data class SagState(val pct: Double, val ok: Boolean, val stale: Boolean, val suggestPsi: Int, val measuredPsi: Int)

/*
 * Air springs sag roughly in inverse proportion to pressure, so scaling the
 * pressure by measured/target estimates the fix. The spring ramps up through
 * the stroke, so that overshoots: go half way, round to the pump step, and
 * measure again. Same rule as the web page.
 */
private fun sagState(spec: Sag, r: SagReading?, psiNow: Int, maxPsi: Int): SagState? {
    if (r == null || r.mm <= 0) return null
    val pct = 100 * r.mm / spec.strokeMm
    val full = r.psi * pct / spec.targetPct
    val half = r.psi + (full - r.psi) / 2
    val psi = (Math.round(half / spec.psiStep) * spec.psiStep).toInt().coerceIn(spec.psiLo, maxPsi)
    return SagState(pct, kotlin.math.abs(pct - spec.targetPct) <= 1.5, r.psi != psiNow, psi, r.psi)
}

private fun Map<String, SagReading>.toJson(): JSONObject = JSONObject().apply {
    forEach { (k, r) -> put(k, JSONObject().put("mm", r.mm).put("psi", r.psi).put("at", r.at)) }
}

private fun parseSag(o: JSONObject?): Map<String, SagReading> {
    if (o == null) return emptyMap()
    return listOf("fork", "shock").mapNotNull { k ->
        val r = o.optJSONObject(k) ?: return@mapNotNull null
        val mm = r.optDouble("mm", 0.0)
        if (mm <= 0) null else k to SagReading(mm, r.optInt("psi", 0), r.optString("at", ""))
    }.toMap()
}

// ---------- Ask AI ----------

/** [from]: null for a dial that is not set. */
private data class AiChange(val setting: String, val label: String, val from: Int?, val to: Int, val unit: String, val why: String)
private data class AiAnswer(val summary: String, val changes: List<AiChange>, val notes: List<String>)

private val AI_FEELS = listOf(
    "More support and pop on jumps", "Plusher over roots and chatter", "More rear traction on loose climbs",
    "Less brake dive on steeps", "Calmer at high speed in rough terrain",
)

/** "2 clicks clockwise (firmer)", "add 5 psi", or "to 3 clicks out" when there is no value to count from. */
private fun turnWords(kit: Kit, k: String, from: Int?, to: Int): String {
    if (from == null) return if (k.endsWith("psi")) "to $to psi" else "to $to ${if (to == 1) "click" else "clicks"} out"
    val d = to - from
    if (k.endsWith("psi")) return if (d > 0) "add $d psi" else "let out ${-d} psi"
    val a = kit.adj(k) ?: return ""
    val n = kotlin.math.abs(d); val w = if (n == 1) "click" else "clicks"
    return if (d < 0) "$n $w clockwise (${a.a.inWord})" else "$n $w counter-clockwise (${a.a.outWord})"
}

/** Ask the chosen provider from this phone; returns the answer or an error message. */
private suspend fun askAi(context: android.content.Context, feel: String, setup: JSONObject): Pair<AiAnswer?, String?> = try {
    val a = io.github.pr0zak.zuspen.ai.AskAi.ask(context, feel, setup)
    AiAnswer(a.summary, a.changes.map { AiChange(it.setting, it.label, it.from, it.to, it.unit, it.why) }, a.notes) to null
} catch (e: io.github.pr0zak.zuspen.ai.AskAi.Failure) {
    null to e.message
} catch (e: kotlinx.coroutines.CancellationException) {
    throw e
} catch (e: Exception) {
    // Not shown as is: an unexpected error's text could hold the key.
    AppLog.w("Zuspen", "Ask AI failed: ${e.javaClass.simpleName}")
    null to "Something went wrong (${e.javaClass.simpleName})."
}

/** One of the rider's bikes: its own model, parts, dials and profiles. */
private data class GarageBike(val id: String, val name: String)

/** [name], or with " 2", " 3", … added when another bike already has it. */
private fun uniqueName(name: String, taken: List<String>): String {
    if (taken.none { it.equals(name, ignoreCase = true) }) return name
    var n = 2
    while (taken.any { it.equals("$name $n", ignoreCase = true) }) n++
    return "$name $n"
}

/** One thread for saving, so an older save can never land after a newer one. */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
private val saveDispatcher = Dispatchers.IO.limitedParallelism(1)

private sealed interface SheetKind {
    data class Dial(val adj: Adj) : SheetKind
    data class Air(val fork: Boolean) : SheetKind
    data class Spacers(val fork: Boolean) : SheetKind
    data class PartInfo(val fork: Boolean) : SheetKind
    data object Rider : SheetKind
    data object Profiles : SheetKind
    data class EditProfile(val name: String) : SheetKind
    data object Bike : SheetKind
}

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun SuspensionScreen(onSettings: () -> Unit = {}, settingsOpen: Boolean = false) {
    val context = LocalContext.current
    val prefs = remember { Prefs(context) }
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    val catalog = remember { Catalog.load(context) }
    var kit by remember { mutableStateOf(catalog.kit()) }
    var setup by remember { mutableStateOf(defaultSetup(kit)) }
    var profiles by remember { mutableStateOf(emptyList<Profile>()) }
    var activeName by remember { mutableStateOf(NO_PROFILE) }
    // The setups of the other bikes picked on this phone, by bike id, kept as saved.
    var otherBikes by remember { mutableStateOf(JSONObject()) }
    // The rider's bikes. The active one's state is in the variables above; the others as saved.
    var garage by remember { mutableStateOf(listOf(GarageBike("b1", FIRST_BIKE))) }
    var bikeId by remember { mutableStateOf("b1") }
    var stored by remember { mutableStateOf(mapOf<String, JSONObject>()) }
    var addBikeDialog by remember { mutableStateOf(false) }
    var aiJob by remember { mutableStateOf<Job?>(null) }
    // The Undo on offer, and the setup and profile it belongs to.
    var undoJob by remember { mutableStateOf<Job?>(null) }
    var undoFor by remember { mutableStateOf<Pair<Setup, String>?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var sheet by remember { mutableStateOf<SheetKind?>(null) }
    var showCompare by remember { mutableStateOf(false) }
    var newNameDialog by remember { mutableStateOf(false) }
    var confirmLoad by remember { mutableStateOf<Profile?>(null) }
    var sag by remember { mutableStateOf<Map<String, SagReading>>(emptyMap()) }
    var aiFeel by rememberSaveable { mutableStateOf("") }
    var aiBusy by remember { mutableStateOf(false) }
    var aiAnswer by remember { mutableStateOf<AiAnswer?>(null) }
    var aiError by remember { mutableStateOf<String?>(null) }
    var aiKey by remember { mutableStateOf<AiKeyStatus?>(null) }
    var tab by rememberSaveable { mutableStateOf(HomeTab.Dials) }
    var sagFork by rememberSaveable { mutableStateOf(true) }
    // Nothing saved yet: ask for the rider's own parts first.
    var firstRun by remember { mutableStateOf(prefs.suspensionJson.isBlank()) }
    LaunchedEffect(tab == HomeTab.Ask, settingsOpen) {
        if (!settingsOpen) aiKey = fetchAiStatus(context)
    }

    val active = profiles.firstOrNull { it.name == activeName }
    val changes = active?.let { setup.changesFrom(kit, it.setup) } ?: emptyList()

    fun applyJson(obj: JSONObject) {
        // Re-keyed by parts, so pairs saved under an old bike-model key are found again.
        otherBikes = JSONObject().also { out ->
            obj.optJSONObject("other_bikes")?.let { ob -> ob.keys().forEach { k -> ob.optJSONObject(k)?.let { out.put(catalog.kitOf(it).key, it) } } }
        }
        kit = catalog.kitOf(obj)
        // A setup saved before the app kept spacers has the maker's factory count.
        // The rider's weight is one value for every bike: only the first load takes it from what was saved.
        val rider = setup.weightLbs.takeIf { loaded }
        setup = parseSetup(obj, kit).withFactorySpacers(kit).let { if (rider != null) it.copy(weightLbs = rider) else it }
        sag = parseSag(obj.optJSONObject("sag"))
        val arr = obj.optJSONArray("profiles")
        val read = (0 until (arr?.length() ?: 0)).mapNotNull { i ->
            val p = arr?.optJSONObject(i) ?: return@mapNotNull null
            Profile(p.optString("name", "Profile ${i + 1}"), parseSetup(p, kit))
        }
        profiles = read
        val act = obj.optString("active_profile", "")
        activeName = when {
            act.isBlank() -> profiles.firstOrNull()?.name ?: NO_PROFILE
            act == NO_PROFILE || act == "Working Setup" -> NO_PROFILE
            else -> act
        }
    }

    /** Starts [k] from its defaults, keeping the rider's weight. */
    fun startFresh(k: Kit) {
        val w = setup.weightLbs
        kit = k
        profiles = emptyList()
        setup = baseline(k, w, defaultSetup(k).style, WHEELS.first(), defaultSetup(k))
        activeName = NO_PROFILE
        sag = emptyMap()
        otherBikes = JSONObject()
    }

    /** Reads the saved bikes; a setup saved before there was a bike list becomes the first bike. */
    fun applyAll(obj: JSONObject) {
        val arr = obj.optJSONArray("garage")
        if (arr == null) {
            applyJson(obj)
            garage = listOf(GarageBike("b1", FIRST_BIKE))
            bikeId = "b1"
            stored = emptyMap()
            return
        }
        val list = mutableListOf<GarageBike>()
        val saved = mutableMapOf<String, JSONObject>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            var id = o.optString("id").ifBlank { "b${i + 1}" }
            while (list.any { it.id == id }) id += "x"
            list += GarageBike(id, o.optString("name").ifBlank { "Bike ${i + 1}" })
            o.optJSONObject("setup")?.let { saved[id] = it }
        }
        if (list.isEmpty()) return
        val act = obj.optString("active_bike").takeIf { a -> list.any { it.id == a } } ?: list.first().id
        garage = list
        bikeId = act
        stored = saved - act
        saved[act]?.let { applyJson(it) }
    }

    // Load the setup kept on this phone (the defaults until the first change).
    LaunchedEffect(Unit) {
        prefs.suspensionJson.takeIf { it.isNotBlank() }
            ?.let { runCatching { JSONObject(it) }.getOrNull() }
            ?.let { applyAll(it) }
        loaded = true
    }

    /** This bike's setup, sag and profiles, as saved. */
    fun bikeJson(): JSONObject = setup.toJson(kit).apply {
        put("active_profile", if (profiles.any { it.name == activeName }) activeName else NO_PROFILE)
        put("sag", sag.toJson())
        put("profiles", JSONArray().apply { profiles.forEach { p -> put(p.setup.toJson(kit).put("name", p.name)) } })
    }

    fun payloadJson(): JSONObject = bikeJson().apply { if (otherBikes.length() > 0) put("other_bikes", otherBikes) }

    /** Every bike, the active one as it is now. */
    fun payload(): String = JSONObject().put("active_bike", bikeId).put("garage", JSONArray().apply {
        garage.forEach { b ->
            val o = JSONObject().put("id", b.id).put("name", b.name)
            (if (b.id == bikeId) payloadJson() else stored[b.id])?.let { o.put("setup", it) }
            put(o)
        }
    }).toString()

    /** Clears what belongs to the bike being left: Ask AI, a pending Undo, an open question. */
    fun leaveBike() {
        aiJob?.cancel(); aiJob = null
        aiBusy = false; aiAnswer = null; aiError = null; aiFeel = ""
        undoJob?.cancel()
        confirmLoad = null
    }

    fun switchBike(id: String) {
        if (id == bikeId || garage.none { it.id == id }) return
        val keep = stored + (bikeId to payloadJson())
        val saved = keep[id]
        stored = keep - id
        bikeId = id
        leaveBike()
        if (saved != null) applyJson(saved) else startFresh(catalog.kit())
    }

    fun addBike(name: String, forkId: String, shockId: String) {
        val id = "b" + java.util.UUID.randomUUID().toString().take(8)
        stored = stored + (bikeId to payloadJson())
        garage = garage + GarageBike(id, uniqueName(name, garage.map { it.name }))
        bikeId = id
        leaveBike()
        startFresh(catalog.kit(forkId, shockId))
    }

    /** Renames the active bike; returns the name used (with a number added when taken). */
    fun renameBike(name: String): String {
        val n = uniqueName(name, garage.filter { it.id != bikeId }.map { it.name })
        garage = garage.map { if (it.id == bikeId) it.copy(name = n) else it }
        return n
    }

    fun deleteBike() {
        val rest = garage.filterNot { it.id == bikeId }
        if (rest.isEmpty()) return
        val next = rest.first()
        val saved = stored[next.id]
        garage = rest
        stored = stored - next.id
        bikeId = next.id
        leaveBike()
        if (saved != null) applyJson(saved) else startFresh(catalog.kit())
    }

    /** The first bike on a new phone, at the starting values for this rider. */
    fun firstBike(f: FirstBike) {
        val k = catalog.kit(f.forkId, f.shockId)
        kit = k
        setup = baseline(k, f.weightLbs, setup.style, setup.wheel, defaultSetup(k), f.ebike)
        garage = listOf(GarageBike(bikeId, f.name.ifBlank { FIRST_BIKE }))
        prefs.suspensionJson = payload()
        firstRun = false
    }

    /**
     * Fits [k] on this bike (another fork or shock, or another travel or stroke). A new fork or
     * shock: this pair's setup is kept, and the other pair comes back as it was, or starts from
     * its defaults with the part that stayed keeping its settings.
     */
    fun pickKit(k: Kit) {
        if (k.key == kit.key) {
            // Travel or stroke only: a sag reading taken at the old size no longer holds.
            if (k == kit) return
            leaveBike()
            if (k.fork.sag.strokeMm != kit.fork.sag.strokeMm) sag = sag - "fork"
            if (k.shock.sag.strokeMm != kit.shock.sag.strokeMm) sag = sag - "shock"
            // RockShox's starting values depend on fork travel.
            setup = resized(kit, k, setup)
            kit = k
            return
        }
        val prev = kit
        leaveBike()
        val keep = JSONObject(otherBikes.toString()).put(kit.key, bikeJson())
        val saved = keep.optJSONObject(k.key)
        keep.remove(k.key)
        if (saved != null) {
            applyJson(saved.put("other_bikes", keep))
        } else {
            kit = k
            profiles = emptyList()
            var fresh = baseline(k, setup.weightLbs, setup.style, setup.wheel, defaultSetup(k), setup.ebike)
            // The part that stayed keeps its settings.
            for (fork in listOf(true, false)) {
                if (k.part(fork).id != prev.part(fork).id) continue
                val side = if (fork) "fork_" else "shock_"
                fresh = fresh.copy(clicks = fresh.clicks + setup.clicks.filterKeys { it.startsWith(side) })
                    .let { if (fork) it.copy(forkPsi = setup.forkPsi, forkLever = setup.forkLever, forkSpacers = setup.forkSpacers) else it.copy(shockPsi = setup.shockPsi, lever = setup.lever, shockSpacers = setup.shockSpacers) }
            }
            setup = fresh
            activeName = NO_PROFILE
            sag = emptyMap()
            otherBikes = keep
        }
    }

    // Save on the phone on each change, so nothing is lost when the app is closed right after.
    LaunchedEffect(setup, profiles, activeName, sag, kit, otherBikes, garage, bikeId, stored, firstRun) {
        if (!loaded || firstRun) return@LaunchedEffect
        val body = payload()
        withContext(NonCancellable + saveDispatcher) { if (body != prefs.suspensionJson) prefs.suspensionJson = body }
    }

    fun saveToProfile(name: String) {
        val idx = profiles.indexOfFirst { it.name.equals(name, ignoreCase = true) }
        val entry = Profile(if (idx >= 0) profiles[idx].name else name, setup)
        val before = profiles
        val after = if (idx >= 0) profiles.toMutableList().apply { set(idx, entry) } else profiles + entry
        profiles = after
        activeName = entry.name
        undoJob?.cancel()
        scope.launch {
            // Undo brings the profile's old values back, unless the profiles have changed again.
            val r = snackbar.showSnackbar("Saved to \"${entry.name}\"", actionLabel = if (idx >= 0) "Undo" else null, duration = if (idx >= 0) SnackbarDuration.Long else SnackbarDuration.Short)
            if (r == SnackbarResult.ActionPerformed && profiles == after) profiles = before
        }
    }

    /** Changes [old]'s name, riding style or wheels; its air, clicks and spacers stay. */
    fun editProfile(old: Profile, name: String, style: String, wheel: String) {
        val n = uniqueName(name, profiles.filter { it !== old }.map { it.name })
        profiles = profiles.map { if (it === old) Profile(n, old.setup.copy(style = style, wheel = wheel)) else it }
        if (activeName == old.name) {
            activeName = n
            setup = setup.copy(style = style, wheel = wheel)
        }
        sheet = SheetKind.Profiles
    }

    fun loadProfile(p: Profile) {
        // Saved at another travel or stroke, its pressure can be above the maximum at this one.
        // One saved before the app kept spacers leaves them as they are.
        setup = p.setup.copy(weightLbs = setup.weightLbs, lever = setup.lever, forkLever = setup.forkLever, ebike = setup.ebike,
            forkSpacers = if (p.setup.forkSpacers < 0) setup.forkSpacers else p.setup.forkSpacers,
            shockSpacers = if (p.setup.shockSpacers < 0) setup.shockSpacers else p.setup.shockSpacers).withinLimits(kit)
        activeName = p.name
        sheet = null
    }

    /** Loads [p], asking first when dials that are not in a saved profile would be lost. */
    fun pickProfile(p: Profile) {
        val now = profiles.firstOrNull { it.name == activeName }
        val unsaved = if (now != null) setup.changesFrom(kit, now.setup) else setup.changesFrom(kit, p.setup)
        when {
            p.name == activeName && unsaved.isEmpty() -> sheet = null
            unsaved.isNotEmpty() -> confirmLoad = p
            else -> loadProfile(p)
        }
    }

    if (firstRun) {
        FirstBikeScreen(catalog) { firstBike(it) }
        return
    }

    /** Runs [change] on the setup, shows the dials, and offers Undo until the next change. */
    fun applyWithUndo(message: String, change: (Setup) -> Setup) {
        val before = setup
        undoJob?.cancel()
        setup = change(setup)
        undoFor = setup to activeName
        tab = HomeTab.Dials
        undoJob = scope.launch {
            val r = snackbar.showSnackbar(message, actionLabel = "Undo", duration = SnackbarDuration.Long)
            if (r == SnackbarResult.ActionPerformed && undoFor == setup to activeName) setup = before
        }
    }
    // Any later change takes the Undo away, so it can never wipe that change.
    LaunchedEffect(setup, activeName) { if (undoFor != setup to activeName) undoJob?.cancel() }

    // Back from another page goes to the dials. Settings, drawn over this, handles its own.
    BackHandler(enabled = tab != HomeTab.Dials && !settingsOpen) { tab = HomeTab.Dials }

    val c = Avx.c
    val bikes = garage.map { b ->
        BikeEntry(b.id, b.name, if (b.id == bikeId) kit.shortText() else catalog.kitOf(stored[b.id] ?: JSONObject()).shortText())
    }
    Scaffold(
        topBar = {
            HomeHeader(bikes, bikeId, onSwitch = { switchBike(it) }, onAdd = { addBikeDialog = true }, onEdit = { sheet = SheetKind.Bike },
                onSettings = onSettings)
        },
        bottomBar = { HomeBar(tab) { tab = it } },
        snackbarHost = {
            SnackbarHost(snackbar) { Snackbar(it, containerColor = c.panel2, contentColor = c.ink, actionColor = c.accent, shape = RoundedCornerShape(14.dp)) }
        },
        containerColor = c.app,
        contentWindowInsets = barInsets,
    ) { pad ->
        val page = Modifier.fillMaxSize().padding(pad).consumeWindowInsets(pad).imePadding()
        when (tab) {
            HomeTab.Dials -> Column(
                page.verticalScroll(rememberScrollState()).padding(horizontal = 14.dp).padding(top = 2.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (profiles.isEmpty()) {
                    SwitchChip("Save as profile", null, Icons.Filled.Add) { newNameDialog = true }
                } else {
                    // Beside the row, not in it, so it stays on screen however many profiles there are.
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) {
                            SwitchRow {
                                profiles.forEach { p ->
                                    val on = p.name == activeName
                                    val shown = remember { BringIntoViewRequester() }
                                    // The profile in use can be past the edge of the row.
                                    LaunchedEffect(on) { if (on) shown.bringIntoView() }
                                    Box(Modifier.bringIntoViewRequester(shown)) {
                                        SwitchChip(p.name, on, if (on && changes.isEmpty()) Icons.Filled.Check else null) { pickProfile(p) }
                                    }
                                }
                            }
                        }
                        TextButton(onClick = { sheet = SheetKind.Profiles }) {
                            Text("Edit", modifier = Modifier.semantics { contentDescription = "Edit profiles" })
                        }
                    }
                }
                // The check on the chip says the dials match; anything else is spelled out.
                if (profiles.isNotEmpty() && active == null) Text("No profile in use", fontSize = 12.sp, color = c.ink2, modifier = Modifier.padding(horizontal = 4.dp))
                if (active != null && changes.isNotEmpty()) ChangedLine(active.name, changes) { saveToProfile(active.name) }
                RiderLine(setup) { sheet = SheetKind.Rider }
                for (fork in listOf(true, false)) {
                    PartPanel(kit, fork, setup, active, sag[if (fork) "fork" else "shock"],
                        onDial = { sheet = SheetKind.Dial(it) }, onAir = { sheet = SheetKind.Air(fork) }, onSpacers = { sheet = SheetKind.Spacers(fork) }, onInfo = { sheet = SheetKind.PartInfo(fork) },
                        onLever = { setup = setup.withLever(fork, it) })
                }
                Text("Clicks are counted out ↺ from fully closed (0 = turned fully clockwise).", fontSize = 12.sp, lineHeight = 17.sp, color = c.ink2,
                    modifier = Modifier.padding(horizontal = 4.dp))
            }
            HomeTab.Sag -> Column(page.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 10.dp)) {
                val k = if (sagFork) "fork" else "shock"
                SagPage(kit, sagFork, setup, sag[k], onReading = { r -> sag = if (r == null) sag - k else sag + (k to r) },
                    onSetPsi = { setup = it }, onSwitch = { sagFork = it })
            }
            HomeTab.Symptoms -> Column(page.padding(horizontal = 18.dp).padding(top = 10.dp)) {
                key(bikeId, kit.key) { DiagnosePage(kit, setup) { what, change -> applyWithUndo("Applied: $what", change) } }
            }
            HomeTab.Ask -> Column(page.padding(horizontal = 18.dp).padding(top = 10.dp)) {
                AskPage(
                    kit, setup, aiFeel, aiBusy, aiAnswer, aiError,
                    keyStatus = aiKey,
                    onSettings = onSettings,
                    onFeel = { aiFeel = it },
                    onAsk = {
                        aiBusy = true; aiError = null; aiAnswer = null
                        val body = setup.toJson(kit).apply {
                            put("active_profile", if (active != null) activeName else NO_PROFILE)
                            put("sag", sag.toJson())
                        }
                        aiJob?.cancel()
                        aiJob = scope.launch {
                            val (a, err) = askAi(context, aiFeel.trim(), body)
                            aiAnswer = a; aiError = err; aiBusy = false
                            aiKey = fetchAiStatus(context).copy(saves = aiKey?.saves ?: 0) // the day's question count
                        }
                    },
                    onApply = { list ->
                        applyWithUndo("Applied ${list.size} ${if (list.size == 1) "change" else "changes"}") {
                            list.fold(it) { acc, ch -> acc.withSetting(kit, ch.setting, ch.to) }
                        }
                    },
                    onClear = { aiAnswer = null; aiError = null },
                )
            }
        }
    }

    // ---------- sheets ----------
    val current = sheet
    if (current != null) {
        val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { sheet = null },
            sheetState = state,
            containerColor = Avx.c.panel,
        ) {
            // The other sheets scroll by themselves; these need it in landscape or with large text.
            val scrolls = current is SheetKind.Dial || current is SheetKind.Air || current is SheetKind.Spacers || current is SheetKind.PartInfo ||
                current is SheetKind.EditProfile || current == SheetKind.Rider
            Column(
                Modifier.fillMaxWidth().then(if (scrolls) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                    .padding(horizontal = 18.dp).padding(bottom = 18.dp).navigationBarsPadding(),
            ) {
                when (current) {
                    is SheetKind.Dial -> DialSheet(kit, current.adj, setup, active, onSwitch = { sheet = SheetKind.Dial(it) },
                        onChange = { a, v -> setup = setup.with(a, v) }, onUnset = { a -> setup = setup.unset(a) }, onDone = { sheet = null })
                    is SheetKind.Air -> AirSheet(kit, current.fork, setup, active, onChange = { setup = it }, onDone = { sheet = null })
                    is SheetKind.Spacers -> SpacerSheet(kit, current.fork, setup, active, onChange = { setup = it }, onDone = { sheet = null })
                    is SheetKind.PartInfo -> PartSheet(kit.part(current.fork), setup, onDone = { sheet = null })
                    SheetKind.Rider -> RiderSheet(kit, setup, onChange = { setup = it }, onDone = { sheet = null })
                    SheetKind.Bike -> BikeSheet(
                        catalog, kit, garage.firstOrNull { it.id == bikeId }?.name ?: FIRST_BIKE, canDelete = garage.size > 1,
                        onRename = { renameBike(it) },
                        onDelete = { deleteBike(); sheet = null },
                    ) { pickKit(it); sheet = null }
                    SheetKind.Profiles -> ProfileSheet(
                        kit, profiles, activeName,
                        onEdit = { sheet = SheetKind.EditProfile(it.name) },
                        onSaveNew = { newNameDialog = true },
                        onDetach = { activeName = NO_PROFILE; sheet = null },
                        onCompare = { showCompare = true },
                    )
                    is SheetKind.EditProfile -> profiles.firstOrNull { it.name == current.name }?.let { p ->
                        // The profile in use shows the style and wheels as set now, which Save then keeps.
                        val now = if (p.name == activeName) setup else p.setup
                        EditProfileSheet(kit, p, now.style, now.wheel,
                            onSave = { name, style, wheel -> editProfile(p, name, style, wheel) },
                            onDelete = {
                                profiles = profiles.filterNot { it.name == p.name }
                                if (activeName == p.name) activeName = NO_PROFILE
                                sheet = if (profiles.isEmpty()) null else SheetKind.Profiles
                            })
                    }
                }
            }
        }
    }

    if (newNameDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { newNameDialog = false },
            title = { Text("Save as new profile") },
            text = { OutlinedTextField(name, { name = it }, singleLine = true, placeholder = { Text("e.g. Moab slickrock") }) },
            confirmButton = { Button(shape = AvxButtonShape, onClick = { if (name.isNotBlank()) { saveToProfile(name.trim()); newNameDialog = false; sheet = null } }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { newNameDialog = false }) { Text("Cancel") } },
        )
    }

    confirmLoad?.let { p ->
        AlertDialog(
            onDismissRequest = { confirmLoad = null },
            title = { Text("Load \"${p.name}\"?") },
            text = {
                Text(
                    if (active == null) "The dials as set now are not in a profile and will be replaced."
                    else "${changes.size} unsaved ${if (changes.size == 1) "change" else "changes"} to \"$activeName\" will be lost.",
                )
            },
            confirmButton = { Button(shape = AvxButtonShape, onClick = { loadProfile(p); confirmLoad = null }) { Text("Load") } },
            dismissButton = { TextButton(onClick = { confirmLoad = null }) { Text("Cancel") } },
        )
    }

    if (showCompare) CompareDialog(kit, setup, profiles) { showCompare = false }

    if (addBikeDialog) AddBikeDialog(catalog, kit, onDismiss = { addBikeDialog = false }) { name, forkId, shockId ->
        addBike(name, forkId, shockId)
        addBikeDialog = false
    }
}

/** A row of chips that scrolls sideways when they do not fit. */
@Composable
internal fun SwitchRow(content: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}

/** A bike or profile to switch to ([on] true or false), or an action button ([on] null). */
@Composable
internal fun SwitchChip(label: String, on: Boolean?, icon: ImageVector?, onClick: () -> Unit) {
    val c = Avx.c
    val picked = on == true
    Row(
        Modifier.minimumInteractiveComponentSize().clip(AvxButtonShape)
            .background(if (picked) c.accentSoft else c.panel)
            .border(1.dp, if (picked) c.accent.copy(alpha = 0.6f) else c.line, AvxButtonShape)
            .then(
                if (on == null) Modifier.clickable(role = Role.Button, onClick = onClick)
                else Modifier.selectable(selected = on, role = Role.RadioButton, onClick = onClick),
            )
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = if (picked) c.accent else c.ink2, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(label, color = if (picked) c.accent else c.ink, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 220.dp))
    }
}

@Composable
private fun AddBikeDialog(catalog: Catalog, current: Kit, onDismiss: () -> Unit, onAdd: (String, String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var forkId by remember { mutableStateOf(current.fork.id) }
    var shockId by remember { mutableStateOf(current.shock.id) }
    val c = Avx.c
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add a bike") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(name, { name = it }, singleLine = true, label = { Text("Name") },
                    placeholder = { Text("e.g. Trail bike") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                PartPicker("Fork", "Choose a fork", catalog.forks, forkId) { forkId = it }
                Spacer(Modifier.height(10.dp))
                PartPicker("Shock", "Choose a shock", catalog.shocks, shockId) { shockId = it }
            }
        },
        confirmButton = {
            Button(shape = AvxButtonShape, onClick = { onAdd(name.trim().ifBlank { "Bike" }, forkId, shockId) }) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** The name a new phone gives its first bike. */
private const val FIRST_BIKE = "My bike"

private fun changedNames(s: Setup, p: Setup?, vararg adj: Adj): List<String> =
    if (p == null) emptyList() else adj.filter { s.get(it) != p.get(it) }.map { it.a.short }

/** What differs from the profile in use, with Save beside it. */
@Composable
private fun ChangedLine(profile: String, changes: List<Change>, onSave: () -> Unit) {
    val c = Avx.c
    Row(Modifier.fillMaxWidth().padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("${changes.size} unsaved ${if (changes.size == 1) "change" else "changes"}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.warn)
            Text(changes.joinToString(" · ") { "${it.label} ${it.was}→${it.now}" }, fontSize = 12.sp, lineHeight = 16.sp, color = c.ink2)
        }
        Spacer(Modifier.width(10.dp))
        Button(onClick = onSave, shape = AvxButtonShape) { Text("Save", modifier = Modifier.semantics { contentDescription = "Save to $profile" }) }
    }
}

/** The rider's weight, riding style and wheels; opens the sheet that sets them. */
@Composable
private fun RiderLine(setup: Setup, onClick: () -> Unit) {
    val c = Avx.c
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.panel).border(1.dp, c.line, RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick).heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Person, null, tint = c.ink2, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Rider", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
        Text("${Units.weight(setup.weightLbs)} ${Units.weightUnit} · ${styleName(setup.style)} · ${wheelName(setup.wheel)}",
            fontSize = 13.sp, color = c.ink2, textAlign = TextAlign.End, modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
        Text("›", fontSize = 18.sp, color = c.accent, modifier = Modifier.clearAndSetSemantics { })
    }
}

/** One part on one row: air, compression and rebound, with any lever's switch under them. */
@Composable
private fun PartPanel(
    kit: Kit, fork: Boolean, setup: Setup, active: Profile?, reading: SagReading?,
    onDial: (Adj) -> Unit, onAir: () -> Unit, onSpacers: () -> Unit, onInfo: () -> Unit, onLever: (String) -> Unit,
) {
    val c = Avx.c
    val part = kit.part(fork)
    val ap = active?.setup
    val st = sagState(part.sag, reading, setup.psi(fork), part.maxPsi(setup.spacers(fork)))
    val sagText = when {
        st == null -> "target sag ${part.sag.targetPct}%"
        st.stale -> "air changed since the sag reading"
        else -> "sag ${"%.1f".format(st.pct)}%, target ${part.sag.targetPct}%"
    }
    val lever = part.lever
    val leverNow = lever?.let { l -> setup.lever(fork) ?: l.positions.first() }
    val side = if (fork) "Fork" else "Shock"
    Panel {
        PartHead(side, part.name, "${mmText(part.sag.strokeMm)} mm${if (fork) "" else " stroke"} · $sagText", onInfo)
        Spacer(Modifier.height(10.dp))
        BoxWithConstraints {
            // The width in units of the text size: large text needs the room a narrow phone lacks.
            val room = maxWidth / LocalDensity.current.fontScale
            val stacked = room < 200.dp
            val dial = if (stacked) DIAL else minOf(DIAL, (maxWidth - 14.dp) / 3 - 6.dp)
            Column {
                TileRow(stacked) { tile ->
                    DialTile(tile, side, "Air", stacked, onClick = onAir, dial = { AirCap(hueOf(part.airHue), Modifier.size(dial)) }) {
                        Num("${setup.psi(fork)}", 24, unit = "psi", color = if (ap != null && setup.psi(fork) != ap.psi(fork)) c.warn else c.ink)
                        part.spacers?.let { sp ->
                            val max = part.spacerRow?.max ?: return@let
                            val n = setup.spacers(fork)
                            val was = ap?.spacers(fork) ?: Setup.UNSET
                            // A button of its own inside the Air tile.
                            Box(
                                Modifier.padding(top = 2.dp).heightIn(min = 36.dp).clip(RoundedCornerShape(10.dp)).background(c.panel).border(1.dp, c.line, RoundedCornerShape(10.dp))
                                    .clickable(role = Role.Button, onClickLabel = "Set the ${sp.inText}", onClick = onSpacers).padding(horizontal = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) { ValueLine(sp.brief, sp.number(n), if (n < 0) "" else "/${sp.number(max)}", was >= 0 && minOf(was, max) != n) }
                        }
                    }
                    for (rebound in listOf(false, true)) {
                        val label = if (rebound) "Rebound" else "Compression"
                        // One dial, an outer and inner pair, or two dials of their own (CatalogTest holds the catalog to that).
                        val group = kit.adjs.filter { it.fork == fork && it.rebound == rebound }
                        val outer = group.firstOrNull { it.a.outer && kit.partner(it) != null }
                        val inner = outer?.let { kit.partner(it) }
                        when {
                            outer != null && inner != null -> DialTile(tile, side, label, stacked, onClick = { onDial(inner) }, dial = {
                                val outerMax = outer.max
                                val innerMax = inner.max
                                if (outerMax != null && innerMax != null) {
                                    ConcentricDial(setup.get(outer), outerMax, setup.get(inner), innerMax, outer.hue, Modifier.size(dial), innerHue = inner.hue, numbers = false,
                                        outerHex = outer.a.tool != null, innerHex = inner.a.tool != null,
                                        outerProfile = ap?.get(outer), innerProfile = ap?.get(inner))
                                }
                            }) {
                                listOf(outer, inner).forEach { a -> ValueLine(a.a.short, setup.shown(a), a.ofMax(), a.a.short in changedNames(setup, ap, a)) }
                            }
                            group.size > 1 -> DialTile(tile, side, label, stacked, onClick = { onDial(group.last()) }, dial = {
                                // Staggered, so each can be two thirds of the size of the other tiles' dials.
                                Box(Modifier.size(dial)) {
                                    group.forEachIndexed { i, a ->
                                        a.max?.let {
                                            AdjusterDial(setup.get(a), it, a.hue, Modifier.align(if (i == 0) Alignment.TopStart else Alignment.BottomEnd).size(dial * 0.68f),
                                                profile = ap?.get(a), numbers = false, hex = a.a.tool != null)
                                        }
                                    }
                                }
                            }) {
                                group.forEach { a -> ValueLine(a.a.short, setup.shown(a), a.ofMax(), a.a.short in changedNames(setup, ap, a)) }
                            }
                            group.isNotEmpty() -> {
                                val a = group.first()
                                val max = a.max
                                DialTile(tile, side, label, stacked, onClick = { onDial(a) }, dial = {
                                    if (max != null) AdjusterDial(setup.get(a), max, a.hue, Modifier.size(dial), profile = ap?.get(a), numbers = false, hex = a.a.tool != null)
                                    // No published click count, so no scale to draw.
                                    else Box(Modifier.widthIn(min = dial).heightIn(min = dial), contentAlignment = Alignment.Center) {
                                        Text(setup.shown(a), style = AvxType.num(38, FontWeight.Bold), color = if (ap != null && setup.get(a) != ap.get(a)) c.warn else c.ink)
                                    }
                                }) {
                                    if (max != null) ValueLine(a.a.short, setup.shown(a), a.ofMax(), a.a.short in changedNames(setup, ap, a))
                                    else Text("clicks out", fontSize = 12.sp, color = c.ink2)
                                }
                            }
                            // A fork whose compression is the lever: the lever drawn, its switch below.
                            !rebound && lever != null && lever.angles.isNotEmpty() -> DialTile(tile, side, label, stacked, onClick = null, dial = {
                                LeverCap(lever.angles[lever.positions.indexOf(leverNow).coerceAtLeast(0)], lever.angles, Modifier.size(dial), hueOf(lever.hue))
                            }) {
                                Text(leverNow!!.lowercase().replaceFirstChar { it.uppercase() }, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                            }
                        }
                    }
                }
                if (lever != null) {
                    Spacer(Modifier.height(10.dp))
                    val name = @Composable { m: Modifier -> Text(lever.label, fontSize = 12.5.sp, lineHeight = 16.sp, color = c.ink2, modifier = m) }
                    if (room < 240.dp) {
                        name(Modifier.padding(bottom = 6.dp))
                        LeverSwitch(lever.positions, leverNow!!, onLever)
                    } else Row(verticalAlignment = Alignment.CenterVertically) {
                        name(Modifier.widthIn(max = 96.dp))
                        Spacer(Modifier.width(10.dp))
                        Box(Modifier.weight(1f)) { LeverSwitch(lever.positions, leverNow!!, onLever) }
                    }
                }
            }
        }
    }
}

/** A part's tiles side by side at equal heights, or one under another when [stacked]. */
@Composable
private fun TileRow(stacked: Boolean, tiles: @Composable (Modifier) -> Unit) {
    if (stacked) Column(verticalArrangement = Arrangement.spacedBy(7.dp)) { tiles(Modifier.fillMaxWidth()) }
    else Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(7.dp)) { tiles(Modifier.weight(1f).fillMaxHeight()) }
}

/** The size of a dial on the main screen. */
private val DIAL = 88.dp

@Composable
private fun BikeSheet(
    catalog: Catalog,
    kit: Kit,
    name: String,
    canDelete: Boolean,
    onRename: (String) -> String,
    onDelete: () -> Unit,
    onPick: (Kit) -> Unit,
) {
    val c = Avx.c
    var field by remember(name) { mutableStateOf(name) }
    var confirmDelete by remember { mutableStateOf(false) }
    SheetTitle("Your bike")
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(field, { field = it }, singleLine = true, label = { Text("Name") }, modifier = Modifier.weight(1f))
        TextButton(onClick = { field = onRename(field.trim()) }, enabled = field.isNotBlank() && field.trim() != name) { Text("Rename") }
    }
    Spacer(Modifier.height(6.dp))
    Text("Each fork and shock pair keeps its own dials and profiles.", fontSize = 12.5.sp, color = c.ink2)
    Spacer(Modifier.height(10.dp))
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (forkSide in listOf(true, false)) {
            val now = kit.part(forkSide)
            PartPicker(if (forkSide) "Fork" else "Shock", if (forkSide) "Choose a fork" else "Choose a shock", if (forkSide) catalog.forks else catalog.shocks, now.id) { id ->
                if (id != now.id) onPick(if (forkSide) catalog.kit(id, kit.shock.id, null, kit.shock.sag.strokeMm) else catalog.kit(kit.fork.id, id, kit.fork.sag.strokeMm, null))
            }
            now.note?.let { Text(it, fontSize = 12.sp, color = c.mute) }
            val sizes = (catalog.fork(now.id) ?: catalog.shock(now.id))?.sizes.orEmpty().plus(now.sag.strokeMm).distinct().sorted()
            if (sizes.size > 1) {
                Spacer(Modifier.height(4.dp))
                Lbl(if (forkSide) "Fork travel (mm)" else "Shock stroke (mm)")
                Row(Modifier.horizontalScroll(rememberScrollState()).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    sizes.forEach { mm ->
                        SwitchChip(mmText(mm), mm == now.sag.strokeMm, null) {
                            onPick(if (forkSide) catalog.kit(kit.fork.id, kit.shock.id, mm, kit.shock.sag.strokeMm) else catalog.kit(kit.fork.id, kit.shock.id, kit.fork.sag.strokeMm, mm))
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(shape = AvxButtonShape, onClick = { confirmDelete = true }, enabled = canDelete, modifier = Modifier.fillMaxWidth()) {
            Text("Delete this bike")
        }
        if (!canDelete) Text("The only bike can't be deleted.", fontSize = 11.5.sp, color = c.mute, modifier = Modifier.padding(top = 4.dp))
    }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Delete \"$name\"?") },
        text = { Text("Deletes the bike, its dials and its profiles from this phone.") },
        confirmButton = { Button(shape = AvxButtonShape, onClick = { confirmDelete = false; onDelete() }) { Text("Delete") } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
    )
}

/** The maker's manuals for a part, one per model year; each opens in the browser. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ManualLinks(side: String, part: Part) {
    if (part.manuals.isEmpty()) return
    val context = LocalContext.current
    val uri = androidx.compose.ui.platform.LocalUriHandler.current
    // "FOX manual  2025 ↗  2026 ↗": the shared words once, then a link per year.
    part.manuals.groupBy { it.label.substringBeforeLast(' ') }.forEach { (title, list) ->
        FlowRow(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("$side: $title", fontSize = 12.sp, color = Avx.c.ink2, modifier = Modifier.align(Alignment.CenterVertically).padding(end = 4.dp))
            list.forEach { m ->
                Box(
                    Modifier.minimumInteractiveComponentSize().clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button, onClickLabel = "Open in the browser") {
                            // A phone without a browser has nothing to open it with.
                            runCatching { uri.openUri(m.url) }.onFailure {
                                android.widget.Toast.makeText(context, "No app on this phone opens web pages.", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }.semantics { contentDescription = "$side: ${m.label}" }.padding(6.dp),
                ) { Text("${m.label.substringAfterLast(' ')} ↗", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Avx.c.accent) }
            }
        }
    }
}

/** The heading of a part's card; it opens the page about the part. */
@Composable
private fun PartHead(title: String, name: String, spec: String, onInfo: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button, onClickLabel = "Show details", onClick = onInfo).heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(title, style = AvxType.num(21, FontWeight.Bold), color = Avx.c.ink, modifier = Modifier.semantics { heading() })
                Spacer(Modifier.width(8.dp))
                Text(spec, fontSize = 11.sp, lineHeight = 14.sp, color = Avx.c.mute, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(bottom = 3.dp))
            }
            Text(name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Avx.c.ink)
        }
        Text("›", fontSize = 24.sp, color = Avx.c.accent, modifier = Modifier.padding(horizontal = 6.dp).clearAndSetSemantics { })
    }
}

/** What the catalog knows about a part: drawing, sizes and limits, its dials, and the maker's manuals. */
@Composable
private fun PartSheet(part: Part, setup: Setup, onDone: () -> Unit) {
    val c = Avx.c
    val s = part.sag
    SheetTitle(part.name)
    Text(if (part.fork) "Fork" else "Shock", fontSize = 12.5.sp, color = c.ink2)
    Spacer(Modifier.height(14.dp))
    val facts = buildList {
        val sizes = part.sizes.sorted()
        add((if (part.fork) "Travel" else "Stroke") to "${mmText(s.strokeMm)} mm" + if (sizes.size > 1) "\nSizes: ${sizes.joinToString(", ") { mmText(it) }} mm" else "")
        add("Target sag" to "${s.targetPct}% = ${"%.1f".format(s.strokeMm * s.targetPct / 100)} mm")
        add("Maximum pressure" to "${part.maxPsi(setup.spacers(part.fork))} psi")
        part.spacers?.let { sp ->
            val row = part.spacerRow ?: return@let
            val stock = part.stockSpacers(setup.ebike)
            add(sp.name to "${sp.text(row.max)} at most" + if (stock >= 0) ", ${sp.text(stock)} from the factory${if (setup.ebike && row.stockEbike != null) " (e-bike version)" else ""}" else "")
        }
        part.lever?.let { add(it.label to it.positions.joinToString(" / ")) }
        add("Air valve" to part.airWhere)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        DialLocator(part, null, Modifier.width(132.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            facts.forEach { (label, value) ->
                Column(Modifier.semantics(mergeDescendants = true) { }) {
                    Text(label, fontSize = 11.5.sp, lineHeight = 15.sp, color = c.ink2)
                    Text(value, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                }
            }
        }
    }
    Spacer(Modifier.height(18.dp))
    Text("Dials", style = AvxType.num(18, FontWeight.Bold), color = c.ink, modifier = Modifier.semantics { heading() })
    part.adjusters.forEach { a ->
        Column(Modifier.padding(top = 8.dp).semantics(mergeDescendants = true) { }) {
            Text("${a.short} · ${a.tool ?: a.part} · ${a.max?.let { "$it clicks" } ?: "click count not published"}", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
            Text(a.what, fontSize = 12.5.sp, color = c.ink2)
            Text(a.where, fontSize = 12.5.sp, color = c.ink2)
        }
    }
    part.note?.let { Text(it, fontSize = 12.5.sp, color = c.ink2, modifier = Modifier.padding(top = 12.dp)) }
    if (part.manuals.isNotEmpty()) {
        Spacer(Modifier.height(18.dp))
        Text("Maker's pages", style = AvxType.num(18, FontWeight.Bold), color = c.ink, modifier = Modifier.semantics { heading() })
        ManualLinks(if (part.fork) "Fork" else "Shock", part)
    }
    Spacer(Modifier.height(16.dp))
    Button(onClick = onDone, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = RoundedCornerShape(14.dp)) { Text("Done", fontWeight = FontWeight.SemiBold) }
}

/** A dial with its label and values: under it, or beside it when [stacked]. */
@Composable
private fun DialTile(
    modifier: Modifier, side: String, label: String, stacked: Boolean, onClick: (() -> Unit)?,
    dial: @Composable () -> Unit, values: @Composable ColumnScope.() -> Unit,
) {
    val c = Avx.c
    val box = modifier.clip(RoundedCornerShape(14.dp)).background(c.panel2).border(1.dp, c.line, RoundedCornerShape(14.dp))
        .let { if (onClick != null) it.clickable(role = Role.Button, onClick = onClick) else it }
    // Side by side, the label stops growing where "Compression" still fits.
    val grow = if (stacked) 1f else LocalDensity.current.fontScale.let { it.coerceAtMost(1.1f) / it }
    // Read out with the part's name: both parts have the same three tiles.
    val title = @Composable {
        Text(label, style = AvxType.num(14, FontWeight.Medium), fontSize = (14 * grow).sp, color = c.ink2, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { contentDescription = "$side $label" })
    }
    if (stacked) Row(box.padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        dial()
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) { title(); values() }
    } else Column(box.padding(horizontal = 3.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        title(); dial(); values()
    }
}

/** One value under a dial: "HSC 3/8". */
@Composable
private fun ValueLine(name: String, v: String, unit: String, changed: Boolean) {
    val c = Avx.c
    // Shown whole on a narrow phone with large text: only the name gives way.
    Row(verticalAlignment = Alignment.Bottom) {
        Text(name, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, fontSize = 11.5.sp, color = c.mute, modifier = Modifier.weight(1f, fill = false).padding(bottom = 1.dp))
        Spacer(Modifier.width(4.dp))
        Text(v, maxLines = 1, softWrap = false, style = AvxType.num(19, FontWeight.Bold), color = if (changed) c.warn else c.ink)
        Text(unit, maxLines = 1, softWrap = false, fontSize = 11.5.sp, color = c.ink2, modifier = Modifier.padding(bottom = 1.dp))
    }
}

@Composable
private fun LeverSwitch(positions: List<String>, value: String, onChange: (String) -> Unit) {
    val c = Avx.c
    Row(Modifier.fillMaxWidth().selectableGroup().clip(RoundedCornerShape(10.dp)).background(c.app).border(1.dp, c.line, RoundedCornerShape(10.dp))) {
        // The first position is open (mint); the firmer ones are amber.
        positions.mapIndexed { i, v -> v to (if (i == 0) c.accent else c.warn) }.forEach { (v, col) ->
            val on = value == v
            Box(
                // Wider for a longer word, so MEDIUM fits on a narrow phone.
                Modifier.weight(v.length.coerceAtLeast(4).toFloat()).selectable(selected = on, role = Role.RadioButton) { onChange(v) }.padding(3.dp)
                    .clip(RoundedCornerShape(8.dp)).background(if (on) col else Color.Transparent).heightIn(min = 42.dp).padding(vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) { Text(v, style = AvxType.mono, fontSize = 11.5.sp, color = if (!on) c.ink2 else if (v == positions.first()) c.accentInk else Color(0xFF14181C), maxLines = 1, softWrap = false) }
        }
    }
}

@Composable
internal fun Segmented(options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    val c = Avx.c
    Row(Modifier.fillMaxWidth().selectableGroup().clip(RoundedCornerShape(12.dp)).background(c.panel2).border(1.dp, c.line, RoundedCornerShape(12.dp))) {
        options.forEach { (k, label) ->
            val on = k == selected
            Box(
                Modifier.weight(1f).selectable(selected = on, role = Role.Tab) { onSelect(k) }.padding(3.dp)
                    .clip(RoundedCornerShape(9.dp)).background(if (on) c.ink else Color.Transparent).heightIn(min = 42.dp).padding(4.dp),
                contentAlignment = Alignment.Center,
            ) { Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (on) c.app else c.ink2, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
}

@Composable
private fun StepButton(top: String, bottom: String, modifier: Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val c = Avx.c
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(c.panel2).border(1.dp, c.line, RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(top, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = if (enabled) c.ink else c.mute, textAlign = TextAlign.Center)
        Text(bottom, fontSize = 11.sp, color = c.mute)
    }
}

/** The "how far to turn" box. */
@Composable
private fun TurnHint(text: String, ok: Boolean) {
    val c = Avx.c
    val col = if (ok) c.accent else c.warn
    Row(
        // A fixed minimum height, so the page does not move as the hint changes.
        Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(14.dp)).background(col.copy(alpha = 0.12f))
            .border(1.dp, col.copy(alpha = 0.35f), RoundedCornerShape(14.dp)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(if (ok) "✓" else "↻", fontSize = 20.sp, color = col)
        Spacer(Modifier.width(10.dp))
        Text(text, fontSize = 13.sp, color = c.ink)
    }
}

/** A sheet's title. */
@Composable
private fun SheetTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = AvxType.num(24, FontWeight.Bold), color = Avx.c.ink, modifier = modifier)
}

/** Primary (mint) and secondary (outlined) sheet buttons. */
@Composable
private fun SheetButtons(secondary: String, secondaryEnabled: Boolean, onSecondary: () -> Unit, primary: String, onPrimary: () -> Unit) {
    val c = Avx.c
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(onClick = onSecondary, enabled = secondaryEnabled, modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            shape = RoundedCornerShape(14.dp), border = androidx.compose.foundation.BorderStroke(1.dp, c.line)) {
            Text(secondary, textAlign = TextAlign.Center, color = if (secondaryEnabled) c.ink else c.mute)
        }
        Button(onClick = onPrimary, modifier = Modifier.weight(1f).heightIn(min = 48.dp), shape = RoundedCornerShape(14.dp)) { Text(primary, textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold) }
    }
}

/** [text] with room for [other] too, so the sheet keeps its height when switching between a pair of dials. */
@Composable
private fun SteadyText(text: String, other: String?, align: TextAlign = TextAlign.Start) {
    Box(Modifier.fillMaxWidth()) {
        if (other != null && other != text) Text(other, fontSize = 12.5.sp, textAlign = align, modifier = Modifier.fillMaxWidth().alpha(0f).clearAndSetSemantics { })
        Text(text, fontSize = 12.5.sp, color = Avx.c.ink2, textAlign = align, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun DialSheet(kit: Kit, adj: Adj, setup: Setup, active: Profile?, onSwitch: (Adj) -> Unit, onChange: (Adj, Int) -> Unit, onUnset: (Adj) -> Unit, onDone: () -> Unit) {
    val v = setup.get(adj)
    val pv = active?.setup?.get(adj)
    val partner = kit.partner(adj)
    val part = if (adj.fork) "Fork" else "Shock"
    val group = if (adj.rebound) "rebound" else "compression"
    Text(
        if (partner != null || adj.a.short.equals(group, ignoreCase = true)) "$part $group" else "$part $group (${adj.a.short})",
        style = AvxType.num(24, FontWeight.Bold), color = Avx.c.ink,
    )
    SteadyText(adj.a.where, partner?.a?.where)
    // A concentric pair is drawn as one; two separate dials share only the switch.
    val outer = partner?.let { p -> listOf(adj, p).firstOrNull { it.a.outer } }
    val inner = outer?.let { if (it == adj) partner else adj }
    if (partner != null) {
        Spacer(Modifier.height(10.dp))
        val pair = if (outer != null && inner != null) listOf(outer, inner) else kit.adjs.filter { it == adj || it == partner }
        Segmented(pair.map { it.key to "${it.a.short} · ${it.a.tool ?: it.a.part}" }, adj.key) { k -> kit.adj(k)?.let(onSwitch) }
    }
    val max = adj.max
    val onPart = kit.part(adj.fork)
    Spacer(Modifier.height(10.dp))
    // Where the dial sits on the part, beside the dial itself.
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val locator = minOf(maxWidth * 0.275f, 110.dp)
        val dial = minOf(if (onPart.drawing != null) maxWidth - locator - 6.dp else maxWidth, 300.dp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
            DialLocator(onPart, adj, Modifier.width(locator))
            // The bottom of the dial square is empty (the gap in the sweep), so let it overhang the text below.
            val square = Modifier.wrapContentHeight(Alignment.Top, unbounded = true).size(dial)
            if (max != null) Box(Modifier.width(dial).height(dial * 0.87f), contentAlignment = Alignment.TopCenter) {
                if (outer != null && inner != null && outer.max != null && inner.max != null) {
                    ConcentricDial(
                        setup.get(outer), outer.max!!, setup.get(inner), inner.max!!, outer.hue, square,
                        outerProfile = active?.setup?.get(outer), innerProfile = active?.setup?.get(inner), innerHue = inner.hue,
                        outerHex = outer.a.tool != null, innerHex = inner.a.tool != null,
                        focus = if (adj == outer) DialFocus.Outer else DialFocus.Inner, arrows = adj.a.outWord to adj.a.inWord,
                        labelColor = Avx.c.ink2,
                    ) { onChange(adj, it) }
                } else {
                    // A dial of its own per adjuster: switching between two is not a turn, so no click or glow.
                    key(adj.key) { AdjusterDial(v, max, adj.hue, square, profile = pv, every = if (max <= 8) 1 else 2, hex = adj.a.tool != null, arrows = adj.a.outWord to adj.a.inWord, labelColor = Avx.c.ink2) { onChange(adj, it) } }
                }
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    SteadyText(adj.a.what, partner?.a?.what, TextAlign.Center)
    Spacer(Modifier.height(10.dp))
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StepButton("↻ 1 click in", adj.a.inWord, Modifier.weight(1f)) { onChange(adj, if (v < 0) 0 else v - 1) }
        Column(Modifier.width(84.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(setup.shown(adj), style = AvxType.num(48, FontWeight.Bold), color = Avx.c.ink)
            Lbl(if (v < 0) "not set" else if (max != null) "of $max out" else "clicks out")
        }
        StepButton("1 click out ↺", adj.a.outWord, Modifier.weight(1f)) { onChange(adj, if (v < 0) 0 else v + 1) }
    }
    Spacer(Modifier.height(16.dp))
    // The way back to the profile is on the Reset button: the value, and the clicks and
    // direction (↻ clockwise, ↺ counter-clockwise) when the dial is off it.
    val back = if (pv == null || pv == v || v < 0 || pv < 0) "" else " · ${kotlin.math.abs(v - pv)} ${if (pv < v) "↻" else "↺"}"
    SheetButtons(if (pv != null) "Reset to ${clicksText(pv)}$back" else "Reset", pv != null && pv != v, { pv?.let { if (it < 0) onUnset(adj) else onChange(adj, it) } }, "Done", onDone)
}

@Composable
private fun AirSheet(kit: Kit, fork: Boolean, setup: Setup, active: Profile?, onChange: (Setup) -> Unit, onDone: () -> Unit) {
    val part = kit.part(fork)
    val v = setup.psi(fork)
    // The most that can be set now: the profile's pressure can be above the maximum with these spacers.
    val pv = active?.setup?.psi(fork)?.coerceAtMost(part.maxPsi(setup.spacers(fork)))
    val step = part.sag.psiStep
    fun set(x: Int) { onChange(setup.withPsi(kit, fork, x)) }
    SheetTitle(if (fork) "Fork air" else "Shock air")
    Text(part.airWhere, fontSize = 12.5.sp, color = Avx.c.ink2)
    Spacer(Modifier.height(18.dp))
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StepButton("− $step", "softer", Modifier.weight(1f)) { set(v - step) }
        Column(Modifier.width(120.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$v", style = AvxType.num(56, FontWeight.Bold), color = AirOrange)
            Lbl("psi")
        }
        StepButton("+ $step", "firmer", Modifier.weight(1f)) { set(v + step) }
    }
    Spacer(Modifier.height(14.dp))
    val sagMm = part.sag.strokeMm * part.sag.targetPct / 100
    Text(
        "Target sag ${part.sag.targetPct}%, about ${"%.2f".format(sagMm / 25.4)}\" (${"%.0f".format(sagMm)} mm) of ${part.sag.what}.",
        fontSize = 13.sp, color = Avx.c.ink,
    )
    Text(
        "After adding air, compress it about 25% of travel 10 times to equalize the chambers, then check again.",
        fontSize = 12.5.sp, color = Avx.c.ink2,
    )
    Spacer(Modifier.height(16.dp))
    val back = if (pv == null || pv == v) "" else " · ${if (pv > v) "+" else "−"}${kotlin.math.abs(pv - v)}"
    SheetButtons(if (pv != null) "Reset to $pv$back" else "Reset", pv != null && pv != v, { pv?.let { set(it) } }, "Done", onDone)
}

/** How many volume spacers or tokens are fitted, with the maker's factory count and limits. */
@Composable
private fun SpacerSheet(kit: Kit, fork: Boolean, setup: Setup, active: Profile?, onChange: (Setup) -> Unit, onDone: () -> Unit) {
    val part = kit.part(fork)
    val sp = part.spacers ?: return
    val row = part.spacerRow ?: return
    val v = setup.spacers(fork)
    val pv = active?.setup?.spacers(fork)?.takeIf { it >= 0 }?.coerceAtMost(row.max)
    fun set(x: Int) { onChange(setup.withSpacers(kit, fork, x.coerceAtLeast(0))) }
    val size = "${mmText(row.mm)} mm of ${if (fork) "travel" else "stroke"}"
    SheetTitle("${if (fork) "Fork" else "Shock"} ${sp.inText}")
    Text(if (sp.position) "A higher position gives more support near the end of the stroke." else "${if (sp.name.endsWith("s")) "They fill part of the air chamber and add" else "It fills part of the air chamber and adds"} support near the end of the ${if (fork) "travel" else "stroke"}.",
        fontSize = 12.5.sp, color = Avx.c.ink2)
    Spacer(Modifier.height(18.dp))
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StepButton("− ${sp.number(1)}", "less support", Modifier.weight(1f), enabled = v != 0) { set(v - 1) }
        // Read out again after each step.
        Column(Modifier.widthIn(min = 120.dp).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(sp.number(v), style = AvxType.num(56, FontWeight.Bold), color = Avx.c.ink, maxLines = 1, softWrap = false)
            Lbl(if (v < 0) "not set" else "of ${sp.text(row.max)}")
        }
        // From not set, both buttons start at 0.
        StepButton("+ ${sp.number(1)}", "more support", Modifier.weight(1f), enabled = v < row.max) { set(if (v < 0) 0 else v + 1) }
    }
    Spacer(Modifier.height(14.dp))
    val stock = part.stockSpacers(setup.ebike)
    val ebike = setup.ebike && row.stockEbike != null
    Text(
        "At $size: ${if (stock >= 0) "${sp.text(stock)} from the factory${if (ebike) " (e-bike version)" else ""}, " else ""}${sp.text(row.max)} at most." +
            if (stock < 0) " The factory setting depends on the bike." else "",
        fontSize = 13.sp, color = Avx.c.ink,
    )
    sp.psiHi?.takeIf { it.first <= row.max }?.let { (from, psi) ->
        Text("With ${sp.text(from)} or more, the maximum pressure is $psi psi. The app lowers a higher pressure to $psi psi.", fontSize = 13.sp, color = Avx.c.ink, modifier = Modifier.padding(top = 4.dp))
    }
    sp.note?.let { Text(it, fontSize = 12.5.sp, color = Avx.c.ink2, modifier = Modifier.padding(top = 4.dp)) }
    Text("Let out all the air before opening the ${if (fork) "fork" else "shock"}. A change here also affects sag.", fontSize = 12.5.sp, color = Avx.c.ink2, modifier = Modifier.padding(top = 4.dp))
    Spacer(Modifier.height(16.dp))
    SheetButtons(if (pv != null) "Reset to ${sp.number(pv)}" else "Reset", pv != null && pv != v, { pv?.let { set(it) } }, "Done", onDone)
}

/** Rider weight, 120 to 260 lb in steps of one. */
@Composable
internal fun WeightSlider(lbs: Int, onChange: (Int) -> Unit) {
    Slider(
        lbs.toFloat(), { onChange(it.roundToInt()) }, valueRange = 120f..260f, steps = 139,
        modifier = Modifier.semantics {
            contentDescription = "Weight with gear"
            stateDescription = "${Units.weight(lbs)} ${Units.weightUnit}"
        },
        colors = androidx.compose.material3.SliderDefaults.colors(
            thumbColor = Avx.c.accent, activeTrackColor = Avx.c.accent, inactiveTrackColor = Avx.c.panel2,
            activeTickColor = Color.Transparent, inactiveTickColor = Color.Transparent,
        ),
    )
}

@Composable
private fun RiderSheet(kit: Kit, setup: Setup, onChange: (Setup) -> Unit, onDone: () -> Unit) {
    val base = baseline(kit, setup.weightLbs, setup.style, setup.wheel, setup)
    SheetTitle("Rider and starting values")
    Spacer(Modifier.height(12.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Weight with gear", color = Avx.c.ink2, modifier = Modifier.weight(1f))
        Num("${Units.weight(setup.weightLbs)}", 24, unit = Units.weightUnit, color = Avx.c.accent)
    }
    WeightSlider(setup.weightLbs) { onChange(setup.copy(weightLbs = it)) }
    Text("One weight for every bike and profile. The dials do not move with it.", fontSize = 12.5.sp, color = Avx.c.ink2)
    Spacer(Modifier.height(12.dp))
    Lbl("Riding style")
    Spacer(Modifier.height(6.dp))
    Segmented(STYLES, setup.style) { onChange(setup.copy(style = it)) }
    Spacer(Modifier.height(10.dp))
    Lbl("Wheels")
    Spacer(Modifier.height(6.dp))
    Segmented(WHEELS.map { it to wheelName(it) }, setup.wheel) { onChange(setup.copy(wheel = it)) }
    Text("Riding style and wheels are kept with each profile.", fontSize = 12.5.sp, color = Avx.c.ink2, modifier = Modifier.padding(top = 6.dp))
    Spacer(Modifier.height(10.dp))
    Lbl("Bike type")
    Spacer(Modifier.height(6.dp))
    Segmented(listOf("no" to "Bike", "yes" to "E-bike"), if (setup.ebike) "yes" else "no") { onChange(setup.withEbike(kit, it == "yes")) }
    Spacer(Modifier.height(14.dp))
    Lbl("Suggested start")
    Text(
        listOf(true, false).joinToString("\n") { f ->
            "${if (f) "Fork" else "Shock"} ${base.psi(f)} psi · " + kit.adjs.filter { it.fork == f }.joinToString(" · ") { "${it.a.short} ${base.shown(it)}" }
        },
        style = AvxType.mono, color = Avx.c.ink2, modifier = Modifier.padding(top = 2.dp),
    )
    Spacer(Modifier.height(12.dp))
    SheetButtons("Set dials to this", true, { onChange(base.copy(lever = setup.lever, forkLever = setup.forkLever)); onDone() }, "Done", onDone)
}

/** The bike's profiles; tapping one edits it. Switching is on the main screen. */
@Composable
private fun ProfileSheet(
    kit: Kit,
    profiles: List<Profile>,
    activeName: String,
    onEdit: (Profile) -> Unit,
    onSaveNew: () -> Unit,
    onDetach: () -> Unit,
    onCompare: () -> Unit,
) {
    val c = Avx.c
    Column(Modifier.verticalScroll(rememberScrollState())) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SheetTitle("Edit profiles", Modifier.weight(1f))
            TextButton(onClick = onCompare) { Text("Compare") }
        }
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            profiles.forEach { p ->
                val on = p.name == activeName
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (on) c.accentSoft else c.panel2)
                        .border(1.dp, if (on) c.accent.copy(alpha = 0.5f) else c.line, RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button, onClickLabel = "Edit") { onEdit(p) }.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(p.name + if (on) " (in use)" else "", fontWeight = FontWeight.SemiBold, color = if (on) c.accent else c.ink)
                        Text("${styleName(p.setup.style)} · ${wheelName(p.setup.wheel)}", fontSize = 12.5.sp, color = c.ink2)
                        Text(p.valuesText(kit), style = AvxType.mono, fontSize = 11.sp, color = c.ink2)
                    }
                    Icon(Icons.Filled.Edit, null, tint = c.ink2, modifier = Modifier.size(18.dp))
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(shape = AvxButtonShape, onClick = onSaveNew, modifier = Modifier.weight(1f).heightIn(min = 46.dp)) { Text("Save as new…") }
            OutlinedButton(shape = AvxButtonShape, onClick = onDetach, enabled = profiles.any { it.name == activeName }, modifier = Modifier.weight(1f).heightIn(min = 46.dp)) { Text("Use no profile") }
        }
        Text("Fork values read ${dialNames(kit, true)}, shock ${dialNames(kit, false)}, in clicks out.", fontSize = 11.5.sp,
            color = c.mute, modifier = Modifier.padding(top = 8.dp))
    }
}

private fun Profile.valuesText(kit: Kit) =
    "Fork ${setup.forkPsi} psi · ${setup.dialsText(kit, true)}  ·  Shock ${setup.shockPsi} psi · ${setup.dialsText(kit, false)}"

/** A profile's name, riding style and wheels. Its air, clicks and spacers are changed on the dials. */
@Composable
private fun EditProfileSheet(kit: Kit, p: Profile, style0: String, wheel0: String, onSave: (String, String, String) -> Unit, onDelete: () -> Unit) {
    var name by remember(p) { mutableStateOf(p.name) }
    var style by remember(p) { mutableStateOf(style0) }
    var wheel by remember(p) { mutableStateOf(wheel0) }
    var confirmDelete by remember { mutableStateOf(false) }
    SheetTitle("Edit profile")
    Spacer(Modifier.height(8.dp))
    OutlinedTextField(name, { name = it }, singleLine = true, label = { Text("Name") }, modifier = Modifier.fillMaxWidth())
    Spacer(Modifier.height(12.dp))
    Lbl("Riding style")
    Spacer(Modifier.height(6.dp))
    Segmented(STYLES, style) { style = it }
    Spacer(Modifier.height(12.dp))
    Lbl("Wheels")
    Spacer(Modifier.height(6.dp))
    Segmented(WHEELS.map { it to wheelName(it) }, wheel) { wheel = it }
    Spacer(Modifier.height(12.dp))
    Lbl("Saved dials")
    Text(p.valuesText(kit), style = AvxType.mono, color = Avx.c.ink2, modifier = Modifier.padding(top = 2.dp))
    Text("To change these, use the profile, set the dials and tap Save on the main screen.", fontSize = 12.5.sp, color = Avx.c.ink2, modifier = Modifier.padding(top = 4.dp))
    Spacer(Modifier.height(16.dp))
    SheetButtons("Delete", true, { confirmDelete = true }, "Save") { onSave(name.trim().ifBlank { p.name }, style, wheel) }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Delete \"${p.name}\"?") },
        text = { Text("Deletes the profile from this phone.") },
        confirmButton = { Button(shape = AvxButtonShape, onClick = { confirmDelete = false; onDelete() }) { Text("Delete") } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
    )
}

@Composable
private fun DiagnosePage(kit: Kit, setup: Setup, onApply: (String, (Setup) -> Setup) -> Unit) {
    var picked by remember { mutableStateOf<Symptom?>(null) }
    SheetTitle("What does it feel like?")
    Spacer(Modifier.height(10.dp))
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val fitting = SYMPTOMS.filter { it.fits(kit, setup) }
        if (fitting.isEmpty()) Text(if (SYMPTOMS.any { it.fits(kit) }) "The symptoms for this bike use dials that are not set yet (shown as —)." else "No symptom here applies to this bike's dials.", fontSize = 13.sp, color = Avx.c.ink2)
        fitting.forEach { s ->
            val on = picked?.id == s.id
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                    .background(if (on) Avx.c.accentSoft else Avx.c.panel2)
                    .border(1.dp, if (on) Avx.c.accent.copy(alpha = 0.5f) else Avx.c.line, RoundedCornerShape(12.dp))
                    .clickable { picked = if (on) null else s }.padding(12.dp),
            ) {
                Text(s.name, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                    color = Avx.c.ink)
                if (on) {
                    Spacer(Modifier.height(4.dp))
                    Text(s.summary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Avx.c.ink)
                    Text(s.remedy(kit, setup), fontSize = 13.sp, color = Avx.c.ink2)
                    Spacer(Modifier.height(8.dp))
                    val fixes = listOfNotNull(
                        if (s.dialsFit(kit, setup)) s.action(kit) to { x: Setup -> s.apply(kit, x) } else null,
                        s.spacerAction(kit, setup)?.let { it to { x: Setup -> s.applySpacers(kit, x) } },
                    )
                    fixes.forEach { (what, change) ->
                        Button(onClick = { onApply(what, change) }, contentPadding = PaddingValues(horizontal = 14.dp), shape = RoundedCornerShape(12.dp)) { Text("Apply: $what") }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun CompareDialog(kit: Kit, current: Setup, profiles: List<Profile>, onDismiss: () -> Unit) {
    val options = listOf(Profile("Current dials", current)) + profiles
    var a by remember { mutableStateOf(0) }
    var b by remember { mutableStateOf(if (options.size > 1) 1 else 0) }
    val pa = options[a.coerceIn(0, options.lastIndex)].setup
    val pb = options[b.coerceIn(0, options.lastIndex)].setup
    val rows = buildList {
        add(Triple("Fork air", pa.forkPsi, pb.forkPsi))
        kit.adjs.filter { it.fork }.forEach { add(Triple(it.label, pa.get(it), pb.get(it))) }
        add(Triple("Shock air", pa.shockPsi, pb.shockPsi))
        kit.adjs.filter { !it.fork }.forEach { add(Triple(it.label, pa.get(it), pb.get(it))) }
    }
    val rebound = kit.adjs.filter { it.rebound }.map { it.label }.toSet()
    val spacers = listOf(true, false).filter { kit.part(it).spacerRow != null }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Compare setups") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(a to { i: Int -> a = i }, b to { i: Int -> b = i }).forEachIndexed { k, (idx, set) ->
                        Column(Modifier.weight(1f)) {
                            Text(if (k == 0) "A (tap to change)" else "B (tap to change)", style = AvxType.label, color = Avx.c.mute)
                            Text(options[idx].name, maxLines = 1, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Avx.c.panel2)
                                    .clickable { set((idx + 1) % options.size) }.padding(8.dp))
                        }
                    }
                }
                rows.forEach { (label, va, vb) ->
                    val psi = label.endsWith("air")
                    val d = vb - va
                    val word = when {
                        d == 0 -> "same"
                        va < 0 || vb < 0 -> "—"
                        psi -> if (d > 0) "+$d psi" else "$d psi"
                        else -> if (label in rebound) { if (d > 0) "$d faster" else "${-d} slower" } else if (d > 0) "$d softer" else "${-d} firmer"
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(label, Modifier.weight(1.2f), style = MaterialTheme.typography.bodySmall)
                        Text(if (va < 0) "—" else "$va", Modifier.weight(0.6f), style = AvxType.num(15))
                        Text(if (vb < 0) "—" else "$vb", Modifier.weight(0.6f), style = AvxType.num(15))
                        Text(word, Modifier.weight(1f), textAlign = TextAlign.End, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                            color = if (d == 0) Avx.c.mute else Avx.c.warn)
                    }
                }
                spacers.forEach { f ->
                    val sp = kit.part(f).spacers!!
                    val va = pa.spacers(f); val vb = pb.spacers(f)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${if (f) "Fork" else "Shock"} ${sp.inText}", Modifier.weight(1.2f), style = MaterialTheme.typography.bodySmall)
                        Text(sp.number(va), Modifier.weight(0.6f), style = AvxType.num(15))
                        Text(sp.number(vb), Modifier.weight(0.6f), style = AvxType.num(15))
                        Text(if (va == vb) "same" else if (va < 0 || vb < 0) "—" else "${sp.text(kotlin.math.abs(vb - va))} ${if (sp.position) (if (vb > va) "higher" else "lower") else if (vb > va) "more" else if (sp.unit == null) "fewer" else "less"}",
                            Modifier.weight(1f), textAlign = TextAlign.End, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (va == vb) Avx.c.mute else Avx.c.warn)
                    }
                }
                Text("Clicks are counted out from closed, so more clicks is softer or faster.", fontSize = 11.5.sp, color = Avx.c.mute)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
private fun SagPage(
    kit: Kit, fork: Boolean, setup: Setup, reading: SagReading?,
    onReading: (SagReading?) -> Unit, onSetPsi: (Setup) -> Unit, onSwitch: (Boolean) -> Unit,
) {
    val c = Avx.c
    val spec = kit.part(fork).sag
    val psiNow = setup.psi(fork)
    val targetMm = spec.strokeMm * spec.targetPct / 100
    val st = sagState(spec, reading, psiNow, kit.part(fork).maxPsi(setup.spacers(fork)))
    fun record(mm: Double) {
        val v = (Math.round(mm / spec.mmStep) * spec.mmStep).coerceIn(0.0, spec.strokeMm.toDouble())
        onReading(if (v <= 0) null else SagReading(v, psiNow, java.time.LocalDate.now().toString()))
    }
    SheetTitle("Sag")
    Text("Target ${spec.targetPct}% = ${"%.1f".format(targetMm)} mm (${"%.2f".format(targetMm / 25.4)}\") of ${spec.what}", fontSize = 12.5.sp, color = c.ink2)
    Spacer(Modifier.height(10.dp))
    Segmented(listOf("fork" to "Fork", "shock" to "Shock"), if (fork) "fork" else "shock") { onSwitch(it == "fork") }
    Spacer(Modifier.height(10.dp))
    Text(kit.part(fork).name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
    Spacer(Modifier.height(16.dp))
    val mm = reading?.mm
    val stepLbl = if (spec.mmStep < 1) "0.5" else "1"
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StepButton("− $stepLbl mm", "less", Modifier.weight(1f)) { record((mm ?: targetMm) - spec.mmStep) }
        Column(Modifier.width(120.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (mm == null) "—" else if (spec.mmStep < 1) "%.1f".format(mm) else "%.0f".format(mm),
                style = AvxType.num(48, FontWeight.Bold), color = if (st == null) c.mute else if (st.ok && !st.stale) c.accent else c.warn)
            Lbl(if (st == null) "mm measured" else "mm · ${"%.1f".format(st.pct)}%")
        }
        StepButton("+ $stepLbl mm", "more", Modifier.weight(1f)) { record((mm ?: targetMm) + spec.mmStep) }
    }
    if (reading != null) {
        Text("${"%.2f".format(reading.mm / 25.4)}\" · measured at ${reading.psi} psi${if (reading.at.isNotBlank()) " · ${reading.at}" else ""}",
            style = AvxType.mono, fontSize = 11.sp, color = c.mute, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
    }
    Spacer(Modifier.height(12.dp))
    when {
        st == null -> TurnHint("Enter the measured reading with − and +. Starts at the target.", ok = false)
        st.stale -> TurnHint("Measured at ${st.measuredPsi} psi; the air is now $psiNow psi.", ok = false)
        st.ok -> TurnHint("${"%.1f".format(st.pct)}% is on target.", ok = true)
        else -> TurnHint(
            "${if (st.pct > spec.targetPct) "Sag above target" else "Sag below target"}. About ${st.suggestPsi} psi " +
                "(${if (st.suggestPsi > psiNow) "+" else "−"}${kotlin.math.abs(st.suggestPsi - psiNow)}).",
            ok = false,
        )
    }
    Spacer(Modifier.height(8.dp))
    Text(spec.how, fontSize = 12.5.sp, color = c.ink2)
    Spacer(Modifier.height(12.dp))
    val canSet = st != null && !st.ok && !st.stale && st.suggestPsi != psiNow
    if (canSet) {
        SheetButtons("Clear", true, { onReading(null) }, "Set ${st!!.suggestPsi} psi") {
            onSetPsi(setup.withPsi(kit, fork, st.suggestPsi))
        }
    } else {
        if (reading != null) OutlinedButton(shape = AvxButtonShape, onClick = { onReading(null) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Clear") }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AskPage(
    kit: Kit, setup: Setup, feel: String, busy: Boolean, answer: AiAnswer?, error: String?,
    keyStatus: AiKeyStatus?, onSettings: () -> Unit,
    onFeel: (String) -> Unit, onAsk: () -> Unit, onApply: (List<AiChange>) -> Unit, onClear: () -> Unit,
) {
    val c = Avx.c
    Column(Modifier.verticalScroll(rememberScrollState())) {
        SheetTitle("Ask AI")
        // Not set up: say so, with the way to Settings.
        if (keyStatus != null && !keyStatus.enabled) {
            AiOffNote(keyStatus, onSettings)
            Spacer(Modifier.height(12.dp))
        }
        Text("How the bike should feel. Dials, sag readings and weight go with the question.", fontSize = 12.5.sp, color = c.ink2)
        Spacer(Modifier.height(10.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AI_FEELS.forEach { f ->
                Text(f, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (feel == f) c.accentInk else c.ink,
                    modifier = Modifier.clip(AvxButtonShape).background(if (feel == f) c.accent else c.panel2)
                        .border(1.dp, c.line, AvxButtonShape).clickable { onFeel(f) }.padding(horizontal = 11.dp, vertical = 6.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            feel, onFeel, modifier = Modifier.fillMaxWidth(), minLines = 3, maxLines = 6,
            placeholder = { Text("e.g. The rear feels dead on jumps; I want more pop but keep it grippy on roots.") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
        )
        Spacer(Modifier.height(10.dp))
        val keyOff = keyStatus?.enabled != true
        Button(onClick = onAsk, enabled = !keyOff && !busy && feel.isNotBlank(), modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = RoundedCornerShape(14.dp)) {
            if (busy) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text("Thinking…")
            } else Text("Ask AI", fontWeight = FontWeight.SemiBold)
        }
        error?.let { Text(it, fontSize = 13.sp, color = c.warn, modifier = Modifier.padding(top = 10.dp)) }
        answer?.let { a ->
            val live = a.changes.filter { setup.getSetting(kit, it.setting) != it.to }
            Spacer(Modifier.height(12.dp))
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.panel2).border(1.dp, c.line, RoundedCornerShape(14.dp)).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(a.summary, fontSize = 13.5.sp, color = c.ink)
                if (a.changes.isEmpty()) Text("No dial changes suggested.", fontSize = 12.5.sp, color = c.ink2)
                a.changes.forEach { ch ->
                    val done = setup.getSetting(kit, ch.setting) == ch.to
                    Column(Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(ch.label, fontWeight = FontWeight.Bold, color = if (done) c.mute else c.ink)
                            Spacer(Modifier.width(8.dp))
                            Text("${ch.from ?: "—"} → ${ch.to}${if (ch.unit == "psi") " psi" else ""}", style = AvxType.num(15), color = if (done) c.mute else c.warn)
                        }
                        Text(if (done) "applied" else turnWords(kit, ch.setting, ch.from, ch.to), style = AvxType.mono, fontSize = 11.sp, color = c.ink2)
                        Text(ch.why, fontSize = 12.5.sp, color = c.ink2)
                    }
                }
                a.notes.forEach { n -> Text("• $n", fontSize = 12.5.sp, color = c.ink2) }
            }
            Spacer(Modifier.height(12.dp))
            if (live.isNotEmpty()) {
                SheetButtons("Clear", true, onClear, "Apply ${live.size}") { onApply(live) }
                Text("Applies to the dials here.", fontSize = 11.5.sp, color = c.mute, modifier = Modifier.padding(top = 8.dp))
            } else {
                OutlinedButton(onClick = onClear, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, c.line)) {
                    Text("Clear", color = c.ink)
                }
            }
        }
        if (keyStatus != null && keyStatus.enabled) {
            Spacer(Modifier.height(12.dp))
            Text("${keyStatus.provider.label}${if (keyStatus.provider != AiProvider.NANO) " · ${keyStatus.used} of ${keyStatus.limit} questions today" else ""}",
                fontSize = 12.sp, color = c.mute)
            TextButton(onClick = onSettings) { Text("Change in Settings") }
        }
        Spacer(Modifier.height(14.dp))
    }
}

