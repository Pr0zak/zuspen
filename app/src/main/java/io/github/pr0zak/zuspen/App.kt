package io.github.pr0zak.zuspen

import android.app.Application

/** Starts the app log before anything else in the process runs, and records crashes in it. */
class App : Application() {
    override fun onCreate() {
        super.onCreate()
        val prefs = Prefs(this)
        Units.metric = prefs.metric
        ThemeMode.choice = prefs.theme
        ThemeMode.palette = prefs.palette
        AppLog.init(this)
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            runCatching { AppLog.crash(t.name, e) }
            previous?.uncaughtException(t, e)
        }
    }
}
