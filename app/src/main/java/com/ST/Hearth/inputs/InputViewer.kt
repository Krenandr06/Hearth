package com.ST.Hearth.inputs

import android.media.tv.TvContract
import android.media.tv.TvView
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.viewinterop.AndroidView
import com.ST.Hearth.HearthController
import com.ST.Hearth.remote.Screen
import com.ST.Hearth.ui.HearthOverlay
import kotlinx.coroutines.delay

/** A TvView that plays one tuned URI and reports whether video is showing. */
@Composable
fun TunedView(
    inputId: String,
    uri: Uri,
    onVideoAvailable: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            TvView(ctx).apply {
                setCallback(object : TvView.TvInputCallback() {
                    override fun onVideoAvailable(inputId: String) = onVideoAvailable(true)
                    override fun onVideoUnavailable(inputId: String, reason: Int) = onVideoAvailable(false)
                })
            }
        },
        update = { view ->
            if (view.tag != uri) {
                view.tag = uri
                view.tune(inputId, uri)
            }
        },
        onRelease = { it.reset() },
    )
}

/** Full-screen view of one HDMI input, with the rail available on Left to switch inputs. */
@Composable
fun InputScreen(c: HearthController, screen: Screen.Input) {
    var current by remember { mutableStateOf(screen) }
    var railShown by remember { mutableStateOf(false) }
    var videoUp by remember { mutableStateOf(false) }
    var waited by remember { mutableStateOf(false) }
    val root = remember { FocusRequester() }
    val railFrs = remember { HashMap<String, FocusRequester>() }

    val live = c.hdmi.firstOrNull { it.id == current.id }
    val connected = live?.connected ?: current.connected

    LaunchedEffect(current.id) {
        videoUp = false
        waited = false
        delay(1800)
        waited = true
    }
    LaunchedEffect(railShown, c.hdmi) {
        if (railShown) {
            delay(30)
            c.hdmi.firstOrNull { it.id == current.id }?.let { runCatching { railFrs.getOrPut(it.id) { FocusRequester() }.requestFocus() } }
            delay(5000)
            railShown = false
        }
        runCatching { root.requestFocus() }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(root)
            .onKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyDown && (ev.key == Key.DirectionLeft) && c.hdmi.size > 1) {
                    railShown = true
                    true
                } else false
            }
            .focusable(),
    ) {
        TunedView(
            inputId = current.id,
            uri = TvContract.buildChannelUriForPassthroughInput(current.id),
            onVideoAvailable = { videoUp = it },
            modifier = Modifier.fillMaxSize(),
        )
        if (!videoUp && (!connected || waited)) {
            HearthOverlay(title = "No signal", body = "${current.label} has nothing connected. Press Back to return home.")
        }
        if (railShown) {
            HdmiRail(
                inputs = c.hdmi,
                expanded = true,
                selectedId = current.id,
                requesterFor = { railFrs.getOrPut(it) { FocusRequester() } },
                onFocus = {},
                onSelect = {
                    current = Screen.Input(it.id, it.label, it.connected)
                    c.openInput(it)
                    railShown = false
                },
                modifier = Modifier.align(Alignment.CenterStart),
            )
        }
    }
}
