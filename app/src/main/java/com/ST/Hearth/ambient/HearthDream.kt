package com.ST.Hearth.ambient

import android.service.dreams.DreamService
import android.text.format.DateFormat
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.ST.Hearth.HearthApplication
import com.ST.Hearth.settings.SPECTRUM
import com.ST.Hearth.ui.HearthBackground
import com.ST.Hearth.ui.HearthMotion
import com.ST.Hearth.ui.HearthText
import com.ST.Hearth.ui.LocalMotion
import com.ST.Hearth.ui.effectiveMotion
import com.ST.Hearth.ui.theme.Accents
import com.ST.Hearth.ui.theme.HearthType
import kotlinx.coroutines.delay
import java.util.Date
import kotlin.random.Random

/**
 * Hearth's screensaver: slow color fills in the Hearth palette plus a drifting clock.
 * Fully local; it follows the viewer's ambient mood and motion settings. Any key dismisses it.
 */
class HearthDream : DreamService(), LifecycleOwner, SavedStateRegistryOwner {
    private val registry = LifecycleRegistry(this)
    private val savedState = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = registry
    override val savedStateRegistry: SavedStateRegistry get() = savedState.savedStateRegistry

    override fun onCreate() {
        super.onCreate()
        savedState.performAttach()
        savedState.performRestore(null)
        registry.currentState = Lifecycle.State.CREATED
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = false
        isFullscreen = true
        val controller = (application as HearthApplication).controller
        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@HearthDream)
            setViewTreeSavedStateRegistryOwner(this@HearthDream)
            setContent {
                val motion = HearthMotion(effectiveMotion(controller.state.settings.motion, controller.systemScale))
                CompositionLocalProvider(LocalMotion provides motion) {
                    DreamContent(controller.state.settings.accent)
                }
            }
        }
        setContentView(view)
        registry.currentState = Lifecycle.State.RESUMED
    }

    override fun onDetachedFromWindow() {
        registry.currentState = Lifecycle.State.DESTROYED
        super.onDetachedFromWindow()
    }
}

@Composable
private fun DreamContent(accentSetting: Int) {
    val fixed = accentSetting != SPECTRUM
    val accent = if (fixed) Accents[accentSetting].color else Accents[0].color
    var time by remember { mutableStateOf(clock()) }
    var spot by remember { mutableStateOf(IntOffset(240, 200)) }
    val motion = LocalMotion.current

    LaunchedEffect(Unit) {
        while (true) {
            time = clock()
            delay(60_000L - System.currentTimeMillis() % 60_000L)
        }
    }
    // The clock moves every minute so no pixel stays bright for long.
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            spot = IntOffset(Random.nextInt(60, 700), Random.nextInt(60, 420))
        }
    }
    val animated by animateIntOffsetAsState(spot, tween(motion.ms(4000)), label = "clock")

    Box(Modifier.fillMaxSize()) {
        HearthBackground(accent = accent, spectrum = !fixed)
        HearthText(time, Modifier.offset(animated.x.dp, animated.y.dp), HearthType.hero)
    }
}

private fun clock(): String = DateFormat.format("h:mm", Date()).toString()
