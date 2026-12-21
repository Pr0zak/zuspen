package io.github.pr0zak.zuspen
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarDuration
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PedalBike
import androidx.compose.material.icons.filled.Tune
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.filled.Visibility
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
import io.github.pr0zak.zuspen.suspension.WHEELS
import io.github.pr0zak.zuspen.suspension.Part
import io.github.pr0zak.zuspen.ai.mmText
import io.github.pr0zak.zuspen.suspension.SYMPTOMS
import io.github.pr0zak.zuspen.suspension.Sag
import io.github.pr0zak.zuspen.suspension.Setup
import io.github.pr0zak.zuspen.suspension.Symptom
import io.github.pr0zak.zuspen.suspension.baseline
import io.github.pr0zak.zuspen.suspension.defaultSetup
import io.github.pr0zak.zuspen.suspension.kit
import io.github.pr0zak.zuspen.suspension.kitOf
import io.github.pr0zak.zuspen.suspension.parseSetup
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Which provider Ask AI uses on this phone and whether it is ready; never the key itself. */
internal data class AiKeyStatus(
    val provider: AiProvider, val enabled: Boolean, val hint: String, val used: Int, val limit: Int,
    val nano: io.github.pr0zak.zuspen.ai.Nano.State,
    /** Counts saves, so a re-saved key with the same ending still closes the key field. */
    val saves: Int = 0,
)

internal typealias AiProvider = io.github.pr0zak.zuspen.ai.AskAi.Provider

internal fun io.github.pr0zak.zuspen.ai.AskAi.Status.toKeyStatus() =
    AiKeyStatus(provider, enabled, hint.orEmpty(), usedToday, dailyLimit, nano)

internal suspend fun fetchAiStatus(context: android.content.Context): AiKeyStatus =
    io.github.pr0zak.zuspen.ai.AskAi.status(context).toKeyStatus()

/** Save [key] for [p] (checked with the provider first) or, with null, remove it. */
internal suspend fun saveAiKey(context: android.content.Context, p: AiProvider, key: String?): Pair<AiKeyStatus?, String?> = try {
    io.github.pr0zak.zuspen.ai.AskAi.saveKey(context, p, key).toKeyStatus() to null
} catch (e: io.github.pr0zak.zuspen.ai.AskAi.Failure) {
    null to e.message
} catch (e: kotlinx.coroutines.CancellationException) {
    throw e
} catch (e: Exception) {
    // Not shown as is: an unexpected error's text could hold the key.
    AppLog.w("Zuspen", "Ask AI failed: ${e.javaClass.simpleName}")
    null to "Something went wrong (${e.javaClass.simpleName})."
}


/** Which AI answers, and its key (or Gemini Nano's state on this phone). */
@Composable
internal fun AiKeySection(
    st: AiKeyStatus, busy: Boolean, error: String?, onKey: (AiProvider, String?) -> Unit,
    onProvider: (AiProvider) -> Unit, onNanoDownload: () -> Unit, onRefresh: () -> Unit,
) {
    val c = Avx.c
    var editing by remember { mutableStateOf(false) }
    var confirmRemove by remember { mutableStateOf(false) }
    var key by remember { mutableStateOf("") }
    var testing by remember { mutableStateOf(false) }
    // The note names the provider it is about, so it is not shown under another one.
    var testNote by remember { mutableStateOf<Pair<AiProvider, String>?>(null) }
    var testJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val p = st.provider
    // Another provider: the key field starts empty, so a key typed for one provider never goes to another.
    LaunchedEffect(p) { editing = false; key = ""; testJob?.cancel(); testing = false; testNote = null }
    // A saved key closes the field.
    LaunchedEffect(st.enabled, st.saves) { if (st.enabled) { editing = false; key = "" } }
    // While Android downloads Gemini Nano, look again every few seconds.
    LaunchedEffect(st.nano) {
        while (st.nano == io.github.pr0zak.zuspen.ai.Nano.State.DOWNLOADING) { kotlinx.coroutines.delay(5_000); onRefresh() }
    }
    Column(Modifier.fillMaxWidth().border(1.dp, c.line, RoundedCornerShape(14.dp)).padding(12.dp)) {
        // Gemini Nano is offered only on a phone that has it.
        val choices = AiProvider.entries.filter { it != AiProvider.NANO || it == p || st.nano != io.github.pr0zak.zuspen.ai.Nano.State.UNAVAILABLE }
        Row(Modifier.horizontalScroll(rememberScrollState()).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            choices.forEach { x -> SwitchChip(x.label, x == p, null) { if (x != p) onProvider(x) } }
        }
        Spacer(Modifier.height(8.dp))
        if (p == AiProvider.NANO) {
            Text(p.keyHelp, fontSize = 12.sp, color = c.ink2)
            Spacer(Modifier.height(6.dp))
            when (st.nano) {
                io.github.pr0zak.zuspen.ai.Nano.State.READY -> Text("Gemini Nano is ready on this phone.", fontSize = 13.sp, color = c.good)
                io.github.pr0zak.zuspen.ai.Nano.State.DOWNLOADING -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Android is downloading Gemini Nano.", fontSize = 13.sp, color = c.ink)
                }
                io.github.pr0zak.zuspen.ai.Nano.State.UNAVAILABLE -> Text("This phone does not have Gemini Nano.", fontSize = 13.sp, color = c.warn)
                else -> {
                    Text("Android has to download Gemini Nano first.", fontSize = 13.sp, color = c.ink)
                    Spacer(Modifier.height(6.dp))
                    Button(onClick = onNanoDownload, enabled = !busy, shape = RoundedCornerShape(14.dp)) {
                        if (busy) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Downloading…")
                        } else Text("Download", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        } else if (st.enabled && !editing) {
            Text("${p.company} API key ${st.hint}", fontSize = 13.sp, color = c.ink)
            Text("${st.used} of ${st.limit} questions today", fontSize = 12.sp, color = c.ink2)
            Row {
                TextButton(enabled = !testing, onClick = {
                    testing = true
                    testNote = null
                    testJob = scope.launch {
                        testNote = p to try {
                            io.github.pr0zak.zuspen.ai.AskAi.testKey(context, p)
                        } catch (e: kotlinx.coroutines.CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            AppLog.w("Zuspen", "Key test failed: ${e.javaClass.simpleName}")
                            "Something went wrong (${e.javaClass.simpleName})."
                        } finally {
                            testing = false
                        }
                    }
                }) { Text(if (testing) "Testing…" else "Test") }
                TextButton(onClick = { editing = true }) { Text("Change") }
                TextButton(onClick = { confirmRemove = true }, enabled = !busy) { Text("Remove") }
            }
        } else {
            Text("${p.keyHelp} Kept encrypted on this phone. Each question counts against the key.", fontSize = 12.sp, color = c.ink2)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                key, { key = it.trim() }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                placeholder = { Text(p.placeholder) },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = { onKey(p, key) }, enabled = !busy && key.isNotBlank(), shape = RoundedCornerShape(14.dp)) {
                    if (busy) {
                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Checking…")
                    } else Text("Save key", fontWeight = FontWeight.SemiBold)
                }
                if (editing) TextButton(onClick = { editing = false; key = "" }) { Text("Cancel") }
            }
        }
        testNote?.takeIf { it.first == p }?.second?.let { Text(it, fontSize = 13.sp, color = if (it.contains("accepted the key")) c.good else c.warn, modifier = Modifier.padding(top = 4.dp)) }
        error?.let { Text(it, fontSize = 13.sp, color = c.warn, modifier = Modifier.padding(top = 8.dp)) }
    }
    if (confirmRemove) AlertDialog(
        onDismissRequest = { confirmRemove = false },
        title = { Text("Remove the ${st.provider.company} API key?") },
        text = { Text("Ask AI with ${st.provider.label} turns off until a key is added again.") },
        confirmButton = { TextButton(onClick = { confirmRemove = false; onKey(p, null) }) { Text("Remove") } },
        dismissButton = { TextButton(onClick = { confirmRemove = false }) { Text("Cancel") } },
    )
}

/** "Ask AI is off: no Google API key." or the Gemini Nano equivalent. */
internal fun aiOffText(st: AiKeyStatus): String = when {
    st.provider != AiProvider.NANO -> "Ask AI is off: no ${st.provider.company} API key."
    st.nano == io.github.pr0zak.zuspen.ai.Nano.State.UNAVAILABLE -> "Ask AI is off: this phone does not have Gemini Nano."
    else -> "Ask AI is off: Gemini Nano is not ready."
}

/** Why Ask AI is off, with a button to Settings. */
@Composable
internal fun AiOffNote(st: AiKeyStatus, onSettings: () -> Unit) {
    val c = Avx.c
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.panel2).border(1.dp, c.line, RoundedCornerShape(14.dp)).padding(12.dp)) {
        Text(aiOffText(st), fontSize = 13.sp, color = c.ink)
        Spacer(Modifier.height(8.dp))
        Button(onClick = onSettings, shape = RoundedCornerShape(14.dp)) { Text("Set up in Settings", fontWeight = FontWeight.SemiBold) }
    }
}

/** Ask AI's part of Settings: which AI, its key or Gemini Nano's state. */
@Composable
internal fun AiSettings() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var st by remember { mutableStateOf<AiKeyStatus?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { st = fetchAiStatus(context) }
    fun refresh() { scope.launch { st = fetchAiStatus(context).copy(saves = st?.saves ?: 0) } }
    val cur = st ?: return
    AiKeySection(
        cur, busy, error,
        onKey = { p, key ->
            busy = true; error = null
            scope.launch {
                val (s2, err) = try { saveAiKey(context, p, key) } finally { busy = false }
                if (s2 != null) st = s2.copy(saves = (st?.saves ?: 0) + 1)
                error = err
            }
        },
        onProvider = { p ->
            io.github.pr0zak.zuspen.ai.AskAi.choose(context, p)
            error = null
            refresh()
        },
        onNanoDownload = {
            busy = true; error = null
            scope.launch {
                try {
                    if (!io.github.pr0zak.zuspen.ai.Nano.download()) error = "The Gemini Nano download did not finish."
                    st = fetchAiStatus(context).copy(saves = st?.saves ?: 0)
                } finally {
                    busy = false
                }
            }
        },
        onRefresh = { refresh() },
    )
}
