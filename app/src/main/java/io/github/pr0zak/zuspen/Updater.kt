package io.github.pr0zak.zuspen

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

/**
 * App updates from this repo's GitHub releases (`vX.Y.Z` with an .apk). Installing goes through Android's package
 * installer, which asks first and refuses an APK not signed with this app's key. The Play build has none of this
 * (`BuildConfig.SELF_UPDATE`): Google Play does not allow an app to update itself.
 */
object Updater {
    data class Release(val version: String, val code: Int, val url: String, val size: Long) {
        val page get() = "https://github.com/$REPO/releases/tag/v$version"
    }

    private const val REPO = "Pr0zak/zuspen"
    private const val DAY_MS = 86_400_000L
    private const val MAX_APK = 200_000_000L
    private val TAG = Regex("""^v(\d{1,4})\.(\d{1,2})\.(\d{1,2})$""")

    /** Outlives the Settings screen, so leaving it does not stop a download. */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /** A release newer than this app, or null. */
    var available by mutableStateOf<Release?>(null)
        private set
    /** What the last check or install came to; empty when there is nothing to say. */
    var message by mutableStateOf("")
        internal set
    var busy by mutableStateOf(false)
        private set
    /** Android does not yet let this app install updates. */
    var needsPermission by mutableStateOf(false)
        private set

    private class Failure(message: String) : Exception(message)

    /** On opening the app: the release found earlier, and a new check when the last one is a day old. */
    fun start(context: Context) {
        if (!BuildConfig.SELF_UPDATE) return
        val prefs = Prefs(context)
        if (!prefs.updateCheck) return
        available = fromJson(prefs.updateFound)?.takeIf { it.code > BuildConfig.VERSION_CODE }
        if (System.currentTimeMillis() - prefs.updateCheckedAt in 0 until DAY_MS || busy) return
        scope.launch { runCatching { look(prefs) }.onFailure { AppLog.w("Update", "daily check failed", it) } }
    }

    /** The Check for updates button. */
    fun check(context: Context) = work {
        look(Prefs(context))
        message = if (available == null) "No newer version." else ""
    }

    private suspend fun look(prefs: Prefs) {
        val r = withContext(Dispatchers.IO) { newest(fetch()) }
        prefs.updateCheckedAt = System.currentTimeMillis()
        prefs.updateFound = r?.let { toJson(it) }.orEmpty()
        available = r?.takeIf { it.code > BuildConfig.VERSION_CODE }
    }

    /** Downloads [r] and hands it to Android, which asks before it replaces the app. */
    fun install(context: Context, r: Release) {
        val app = context.applicationContext
        needsPermission = !app.packageManager.canRequestPackageInstalls()
        if (needsPermission) return
        work {
            val apk = withContext(Dispatchers.IO) { download(app, r) }
            message = "Waiting for Android's install screen."
            withContext(Dispatchers.IO) { hand(app, apk) }
        }
    }

    /** The settings page where Android lets this app install updates. */
    fun permissionIntent(context: Context) =
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))

    /** Back from that page: the permission note goes when it was given. */
    fun recheckPermission(context: Context) {
        if (needsPermission) needsPermission = !context.packageManager.canRequestPackageInstalls()
    }

    private fun work(block: suspend () -> Unit) {
        if (busy) return
        busy = true; message = ""
        scope.launch {
            try {
                block()
            } catch (e: Failure) {
                message = e.message.orEmpty()
            } catch (e: IOException) {
                AppLog.w("Update", "failed", e)
                message = "Could not reach GitHub."
            } catch (e: Exception) {
                AppLog.w("Update", "failed", e)
                message = "The update failed: ${e.javaClass.simpleName}."
            } finally {
                busy = false
            }
        }
    }

    private fun fetch(): String {
        val conn = URL("https://api.github.com/repos/$REPO/releases?per_page=20").openConnection() as HttpURLConnection
        conn.connectTimeout = 10_000
        conn.readTimeout = 20_000
        conn.setRequestProperty("Accept", "application/vnd.github+json")
        try {
            return when (val code = conn.responseCode) {
                200 -> conn.inputStream.bufferedReader().use { it.readText() }
                403, 429 -> throw Failure("GitHub's hourly request limit is reached.")
                else -> throw Failure("GitHub answered with error $code.")
            }
        } finally {
            conn.disconnect()
        }
    }

    /** The highest version in GitHub's list of releases that has an APK. */
    internal fun newest(json: String): Release? {
        val list = try { JSONArray(json) } catch (e: JSONException) { throw Failure("GitHub's answer could not be read.") }
        return (0 until list.length()).mapNotNull { list.optJSONObject(it) }.mapNotNull { rel ->
            if (rel.optBoolean("draft") || rel.optBoolean("prerelease")) return@mapNotNull null
            val m = TAG.matchEntire(rel.optString("tag_name")) ?: return@mapNotNull null
            val assets = rel.optJSONArray("assets") ?: return@mapNotNull null
            val apk = (0 until assets.length()).mapNotNull { assets.optJSONObject(it) }.firstOrNull { it.optString("name").endsWith(".apk") }
                ?: return@mapNotNull null
            val (major, minor, patch) = m.destructured.toList().map { it.toInt() }
            // The same sum as versionCode in app/build.gradle.kts.
            Release("$major.$minor.$patch", major * 10000 + minor * 100 + patch, apk.optString("browser_download_url"), apk.optLong("size"))
                .takeIf { isOurs(it.url) && it.size in 1..MAX_APK }
        }.maxByOrNull { it.code }
    }

    /** A release download of this repo on github.com. No "%": an encoded ".." would pass the check and still climb out of the path. */
    internal fun isOurs(url: String): Boolean {
        val u = runCatching { URI(url) }.getOrNull() ?: return false
        return u.scheme == "https" && u.host == "github.com" && u.port == -1 && u.userInfo == null &&
            ".." !in url && '%' !in url && u.path.orEmpty().startsWith("/$REPO/releases/download/")
    }

    private fun toJson(r: Release) =
        JSONObject().put("version", r.version).put("code", r.code).put("url", r.url).put("size", r.size).toString()

    private fun fromJson(s: String): Release? = runCatching {
        JSONObject(s).let { Release(it.getString("version"), it.getInt("code"), it.getString("url"), it.getLong("size")) }
    }.getOrNull()?.takeIf { isOurs(it.url) }

    private suspend fun download(context: Context, r: Release): File {
        val dir = File(context.cacheDir, "update").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
        val apk = File(dir, "zuspen.apk")
        val conn = URL(r.url).openConnection() as HttpURLConnection
        conn.connectTimeout = 10_000
        conn.readTimeout = 60_000
        try {
            if (conn.responseCode != 200) throw Failure("The download failed: GitHub answered with error ${conn.responseCode}.")
            conn.inputStream.use { input ->
                apk.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    var total = 0L
                    var shown = -1L
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        total += n
                        if (total > r.size) throw Failure("The download does not match the release.")
                        out.write(buf, 0, n)
                        val percent = total * 100 / r.size
                        if (percent != shown) { shown = percent; withContext(Dispatchers.Main) { message = "Downloading ${r.version}: $percent%" } }
                    }
                }
            }
            if (apk.length() != r.size) throw Failure("The download is incomplete.")
        } catch (e: Exception) {
            apk.delete()
            throw e
        } finally {
            conn.disconnect()
        }
        return apk
    }

    private fun hand(context: Context, apk: File) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        params.setAppPackageName(context.packageName)
        val id = installer.createSession(params)
        try {
            installer.openSession(id).use { session ->
                session.openWrite("base.apk", 0, apk.length()).use { out ->
                    apk.inputStream().use { it.copyTo(out) }
                    session.fsync(out)
                }
                val done = PendingIntent.getBroadcast(
                    context, id, Intent(context, InstallReceiver::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE, // Android adds the result to it
                )
                session.commit(done.intentSender)
            }
        } catch (e: Exception) {
            runCatching { installer.abandonSession(id) }
            throw e
        } finally {
            apk.delete()
        }
    }
}

/** What became of an install: opens Android's confirmation when it asks for one. In the GitHub build's manifest only. */
class InstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirm = if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                    else @Suppress("DEPRECATION") intent.getParcelableExtra(Intent.EXTRA_INTENT)
                confirm?.let { context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }
            PackageInstaller.STATUS_SUCCESS -> AppLog.i("Update", "installed")
            PackageInstaller.STATUS_FAILURE_ABORTED -> Updater.message = "The update was cancelled."
            else -> {
                AppLog.w("Update", "install failed ($status): ${intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)}")
                Updater.message = "Android did not install the update (error $status)."
            }
        }
    }
}
