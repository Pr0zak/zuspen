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
}
