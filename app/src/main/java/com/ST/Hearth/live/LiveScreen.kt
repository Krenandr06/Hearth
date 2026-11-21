package com.ST.Hearth.live

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ST.Hearth.HearthController
import com.ST.Hearth.inputs.TunedView
import com.ST.Hearth.ui.HearthOverlay
import com.ST.Hearth.ui.HearthSurface
import com.ST.Hearth.ui.HearthText
import com.ST.Hearth.ui.theme.HearthType
import kotlinx.coroutines.delay

/** Full-screen live TV. Channel up/down is handled at the Activity (remote keys) and applied via the controller. */
@Composable
fun LiveScreen(c: HearthController) {
    val root = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { root.requestFocus() } }

    Box(Modifier.fillMaxSize().background(Color.Black).focusRequester(root).focusable()) {
        when (val mode = c.liveMode) {
            is LiveMode.InApp -> {
                val ch = mode.channels.getOrNull(c.liveIndex)
                if (ch != null) {
                    TunedView(ch.inputId, c.channelUri(ch), onVideoAvailable = {}, modifier = Modifier.fillMaxSize())
                    var banner by remember(ch.id) { mutableStateOf(true) }
                    LaunchedEffect(ch.id) {
                        banner = true
                        delay(2500)
                        banner = false
                    }
                    AnimatedVisibility(banner, Modifier.align(Alignment.BottomStart)) {
                        HearthSurface(Modifier.padding(48.dp)) {
                            HearthText("${ch.number}  ${ch.name}", Modifier.padding(horizontal = 28.dp, vertical = 16.dp), HearthType.title)
                        }
                    }
                }
            }
            LiveMode.NoTuner -> HearthOverlay("No live TV tuner found", body = "This device has no over-the-air tuner. Press Back to return home.")
            LiveMode.NoChannels -> HearthOverlay("No channels available", body = "A tuner was found but no channels could be opened. Scan for channels in your TV's settings, then try again. Press Back to return home.")
            is LiveMode.HandOff, null -> Unit
        }
    }
}
