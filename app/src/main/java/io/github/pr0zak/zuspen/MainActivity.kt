package io.github.pr0zak.zuspen

import android.animation.ValueAnimator
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import java.time.Duration
import java.time.Instant

/** The suspension setup, with Settings drawn over it so the setup screen keeps its state. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= 31) finishLaunchAnimation()
        setContent {
            ZuspenTheme {
                // Status bar icons follow the app's own light or dark choice, not only the phone's.
                val dark = Avx.c.dark
                LaunchedEffect(dark) {
                    val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
                        else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                }
                LaunchedEffect(Unit) { Updater.start(applicationContext) }
                var settings by rememberSaveable { mutableStateOf(false) }
                Box {
                    SuspensionScreen(onSettings = { settings = true }, settingsOpen = settings)
                    if (settings) {
                        BackHandler { settings = false }
                        SettingsScreen(onBack = { settings = false })
                    }
                }
            }
        }
    }

    /** Lets the launch icon finish drawing (the app is often ready sooner), then fades into the app. */
    @RequiresApi(31)
    private fun finishLaunchAnimation() {
        splashScreen.setOnExitAnimationListener { splash ->
            // "Remove animations" is on: no waiting and no fade.
            if (!ValueAnimator.areAnimatorsEnabled()) { splash.remove(); return@setOnExitAnimationListener }
            val start = splash.iconAnimationStart
            val length = splash.iconAnimationDuration
            val left = if (start == null || length == null) 0L
                else (length.toMillis() - Duration.between(start, Instant.now()).toMillis()).coerceIn(0, length.toMillis())
            // The icon is on a layer of its own that the splash view's fade does not reach.
            splash.iconView?.animate()?.alpha(0f)?.scaleX(0.6f)?.scaleY(0.6f)?.setStartDelay(left)?.setDuration(140)?.start()
            splash.animate().alpha(0f).setStartDelay(left).setDuration(180).withEndAction { splash.remove() }.start()
        }
    }
}
