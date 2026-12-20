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

    /** The theme option ([Palettes]): "valve", "teal" or "stone". */
    var palette: String
        get() = sp.getString("palette", "valve") ?: "valve"
        set(v) = sp.edit().putString("palette", v).apply()

    /** Metric units (kg, bar) instead of US units. */
    var metric: Boolean
        get() = sp.getBoolean("metric", false)
        set(v) = sp.edit().putBoolean("metric", v).apply()

    /** The suspension setup as last edited on this phone, as JSON. */
    var suspensionJson: String
        get() = sp.getString("suspension_json", "") ?: ""
        set(v) { sp.edit().putString("suspension_json", v).commit() } // commit: an edit must survive a kill
}
