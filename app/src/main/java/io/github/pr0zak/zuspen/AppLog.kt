package io.github.pr0zak.zuspen

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

/**
 * The app's own log: each line goes to logcat and to files/logs/app.log
 * (about 1 MB, then the older half is dropped), so a user can share what
 * happened. Never log keys, tokens or the ride data itself; [report] also
 * removes the bike serial, positions and addresses before sharing.
 */
object AppLog {
    private const val MAX = 1_000_000L
    private var dir: File? = null
    private val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.ROOT)
    private val fileTime = DateTimeFormatter.ofPattern("yyyyMMdd-HHmm", Locale.ROOT)

    fun init(context: Context) {
        dir = File(context.filesDir, "logs").apply { mkdirs() }
    }

    fun i(tag: String, msg: String) { Log.i(tag, msg); write("I", tag, msg, null) }
    fun w(tag: String, msg: String, e: Throwable? = null) { Log.w(tag, msg, e); write("W", tag, msg, e) }
    fun e(tag: String, msg: String, e: Throwable? = null) { Log.e(tag, msg, e); write("E", tag, msg, e) }

    @Synchronized
    private fun write(level: String, tag: String, msg: String, e: Throwable?) {
        val d = dir ?: return
        runCatching {
            val f = File(d, "app.log")
            if (f.length() > MAX) {
                // Keep the newer half.
                val keep = f.readText().takeLast((MAX / 2).toInt())
                f.writeText(keep.substringAfter('\n'))
            }
            val err = e?.let { " | ${it.javaClass.simpleName}: ${it.message.orEmpty().take(300)}" }.orEmpty()
            f.appendText("${time.format(Date())} $level $tag: $msg$err\n")
        }
    }

    /** An uncaught crash: the stack (up to 40 frames, with causes) written before the process dies. */
    fun crash(thread: String, e: Throwable) {
        val sb = StringBuilder("crash in $thread: ")
        var t: Throwable? = e
        var depth = 0
        while (t != null && depth < 4) {
            if (depth > 0) sb.append("\n  caused by: ")
            sb.append(t.javaClass.name).append(": ").append(t.message.orEmpty().take(300))
            for (f in t.stackTrace.take(40)) sb.append("\n    at ").append(f)
            t = t.cause
            depth++
        }
        Log.e("ZuspenCrash", sb.toString())
        write("E", "ZuspenCrash", sb.toString(), null)
    }

    fun clear() = synchronized(this) { dir?.let { File(it, "app.log").delete() } }

    /** "2026-12-10 16:18:36.192 I …" → "-1:02:05 I …" (time before [now]); no dates, so riding habits do not show. */
    internal fun relativeTimes(log: String, now: Long): String = log.lineSequence().joinToString("\n") { line ->
        val at = runCatching { SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.ROOT).parse(line.take(23))?.time }.getOrNull()
        if (at == null || line.length < 23) line else {
            val d = ((now - at) / 1000).coerceAtLeast(0)
            "-%d:%02d:%02d".format(Locale.ROOT, d / 3600, d / 60 % 60, d % 60) + line.substring(23)
        }
    }

    /**
     * Removes: the given exact values (serials, server addresses and host
     * names, tokens, keys), anything shaped like a bike serial, Bluetooth
     * addresses and bike names, IP (v4 and v6), web and e-mail addresses,
     * local host names, positions, and values after words like token, key,
     * secret, password or cookie.
     */
    internal fun redact(text: String, exact: Collection<String>): String {
        var t = text
        for (s in exact.filter { it.length >= 4 }.toSet().sortedByDescending { it.length }) t = t.replace(s, "[removed]", ignoreCase = true)
        t = t.replace(Regex("""(?i)\bhttps?://[^\s"']+"""), "[address]")
        t = t.replace(Regex("""[\w.+-]+@[\w-]+\.[\w.]+"""), "[email]")
        t = t.replace(Regex("""(?i)\b(?:[0-9a-f]{2}[:-]){5}[0-9a-f]{2}\b"""), "[bt-address]")
        t = t.replace(Regex("""(?i)\bAVINOX[\s_-]*(?=[0-9a-z_ -]*\d)[0-9a-z]+(?:[_ -][0-9a-z]+)*\b"""), "AVINOX [bike]")
        // Also between underscores, as in a ride file name (cloud_ride_rec_<serial>_<n>.proto).
        t = t.replace(Regex("""(?<![A-Za-z0-9])(?=[A-Z0-9]*\d)(?=[A-Z0-9]*[A-Z])[A-Z0-9]{10,20}(?![A-Za-z0-9])"""), "[serial]")
        t = t.replace(Regex("""sk-ant-[A-Za-z0-9_\-]+"""), "[key]")
        t = t.replace(Regex("""(?i)\b(gh[pousr]_[A-Za-z0-9]{20,}|github_pat_[A-Za-z0-9_]{20,})"""), "[key]")
        // Names may carry a prefix or suffix (api_key, access_token, client_secret); "Basic" and
        // "Bearer" schemes after authorization are kept and only the credential goes.
        t = t.replace(Regex("""(?i)([a-z0-9]*_?(?:bearer|token|key|secret|password|passwd|cookie|authorization)(?:_[a-z0-9]+)?)(["']?\s*[=:]?\s*["']?(?:(?:basic|bearer)\s+)?)[A-Za-z0-9._~+/=\-]{8,}"""), "$1$2[removed]")
        // IPv6: full (eight groups) or compressed ("::" anywhere), digits-only groups included.
        t = t.replace(Regex("""(?i)(?<![\w:])(?:(?:[0-9a-f]{1,4}:){7}[0-9a-f]{1,4}|(?:[0-9a-f]{1,4}:){0,6}[0-9a-f]{0,4}::(?:[0-9a-f]{1,4}:){0,6}[0-9a-f]{1,4})(?![\w:])"""), "[ip]")
        t = t.replace(Regex("""\b(?:\d{1,3}\.){3}\d{1,3}\b"""), "[ip]")
        t = t.replace(Regex("""(?i)\b[a-z0-9-]+(?:\.[a-z0-9-]+)*\.(?:lan|local|home|internal|localdomain|home\.arpa)\b"""), "[host]")
        t = t.replace(Regex("""-?\d{1,3}\.\d{3,}"""), "[pos]")
        return t
    }

    /** Suggested filename for saving a log copy at [nowMs] in [zone] (local time by default). */
    fun fileName(nowMs: Long = System.currentTimeMillis(), zone: ZoneId = ZoneId.systemDefault()): String =
        "zevosync-log-${fileTime.format(Instant.ofEpochMilli(nowMs).atZone(zone))}.txt"

    /** Writes the cleaned log [text] to the user-chosen [uri]. */
    suspend fun saveTo(context: Context, uri: Uri, text: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val out = context.contentResolver.openOutputStream(uri) ?: return@withContext false
            out.bufferedWriter().use { it.write(text) }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            w("Zuspen", "could not save log", e)
            false
        }
    }

    /** Opens the share sheet with the cleaned log as a text file. */
    fun share(context: Context, text: String) {
        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        val f = File(dir, "zevosync-log.txt")
        f.writeText(text)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", f)
        val send = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .putExtra(Intent.EXTRA_SUBJECT, "Zuspen log")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(send, "Share the log").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
