package io.github.pr0zak.zuspen

import android.content.Context

/** App settings and the suspension setup kept on this phone. */
class Prefs(context: Context) {
    /** For reading app assets (the suspension catalog) where only Prefs is at hand. */
    val appContext: Context = context.applicationContext ?: context
    private val sp = context.getSharedPreferences("zuspen", Context.MODE_PRIVATE)

    /** "system", "light" or "dark". */
    var theme: String
        get() = sp.getString("theme", "system")?.takeIf { it in setOf("system", "light", "dark") } ?: "system"
        set(v) = sp.edit().putString("theme", v).apply()

    /** Metric units (kg, bar) instead of US units. */
    var metric: Boolean
        get() = sp.getBoolean("metric", false)
        set(v) = sp.edit().putBoolean("metric", v).apply()

    /** Look for a newer version once a day (GitHub build only). */
    var updateCheck: Boolean
        get() = sp.getBoolean("update_check", true)
        set(v) = sp.edit().putBoolean("update_check", v).apply()
    var updateCheckedAt: Long
        get() = sp.getLong("update_checked_at", 0)
        set(v) = sp.edit().putLong("update_checked_at", v).apply()
    /** The newest release at the last check, as JSON, or "". */
    var updateFound: String
        get() = sp.getString("update_found", "") ?: ""
        set(v) = sp.edit().putString("update_found", v).apply()

    /** The suspension setup as last edited on this phone, as JSON. */
    var suspensionJson: String
        get() = sp.getString("suspension_json", "") ?: ""
        set(v) { sp.edit().putString("suspension_json", v).commit() } // commit: an edit must survive a kill
}
