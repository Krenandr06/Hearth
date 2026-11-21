package com.ST.Hearth.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.ST.Hearth.HearthController
import com.ST.Hearth.data.AppEntry
import com.ST.Hearth.remote.Screen
import com.ST.Hearth.settings.SPECTRUM
import com.ST.Hearth.inputs.HdmiRail
import com.ST.Hearth.ui.GearIcon
import com.ST.Hearth.ui.HearthActionRow
import com.ST.Hearth.ui.HearthBackground
import com.ST.Hearth.ui.HearthOverlay
import com.ST.Hearth.ui.HearthRow
import com.ST.Hearth.ui.HearthSurface
import com.ST.Hearth.ui.HearthText
import com.ST.Hearth.ui.HearthTile
import com.ST.Hearth.ui.RequestFocusOnce
import com.ST.Hearth.ui.SafeMargin
import com.ST.Hearth.ui.TilePlaceholder
import com.ST.Hearth.ui.TileWidth
import com.ST.Hearth.ui.theme.Accents
import com.ST.Hearth.ui.theme.HearthType
import com.ST.Hearth.ui.theme.TextSecondary

private const val SETTINGS = "settings"
private const val LIVE = "live"
private const val RAIL = "rail:"

@Composable
fun HomeScreen(c: HearthController) {
    val visible = c.visibleApps()
    val settingsFr = remember { FocusRequester() }
    val liveFr = remember { FocusRequester() }
    val appFrs = remember { HashMap<String, FocusRequester>() }
    val railFrs = remember { HashMap<String, FocusRequester>() }
    fun appFr(pkg: String) = appFrs.getOrPut(pkg) { FocusRequester() }
    fun railFr(id: String) = railFrs.getOrPut(id) { FocusRequester() }

    val settings = c.state.settings
    val fixed = settings.accent != SPECTRUM
    val accent = if (fixed) Accents[settings.accent].color else c.focusAccent
    val railExpanded = c.lastFocus?.startsWith(RAIL) == true

    // Restore focus to wherever the viewer left, or the first tile.
    LaunchedEffect(Unit) {
        withFrameNanos { }
        val last = c.lastFocus
        val target = when {
            last == SETTINGS -> settingsFr
            last == LIVE -> liveFr
            last != null && last.startsWith(RAIL) -> railFrs[last.removePrefix(RAIL)]
            last != null && appFrs.containsKey(last) -> appFrs[last]
            else -> null
        } ?: visible.firstOrNull()?.let { appFr(it.pkg) } ?: settingsFr
        runCatching { target.requestFocus() }
    }

    // If the focused app disappears (hidden, uninstalled, disabled), move focus somewhere sensible.
    LaunchedEffect(visible.map { it.pkg }) {
        val last = c.lastFocus
        if (last != null && last != SETTINGS && last != LIVE && !last.startsWith(RAIL) && visible.none { it.pkg == last }) {
            withFrameNanos { }
            runCatching { (visible.firstOrNull()?.let { appFr(it.pkg) } ?: settingsFr).requestFocus() }
        }
    }

    // Input key: jump to the first HDMI input.
    LaunchedEffect(c.railFocusRequest) {
        if (c.railFocusRequest > 0) c.hdmi.firstOrNull()?.let { runCatching { railFr(it.id).requestFocus() } }
    }

    // Keep the lifted tile focused as it moves between rows in edit mode.
    LaunchedEffect(c.state.layout.order, c.editing) {
        c.editing?.let { pkg ->
            withFrameNanos { }
            runCatching { appFr(pkg).requestFocus() }
        }
    }

    BoxWithConstraints(
        Modifier.fillMaxSize().onPreviewKeyEvent { ev ->
            if (c.editing == null || c.menuOpen) return@onPreviewKeyEvent false
            val (dx, dy) = when (ev.key) {
                Key.DirectionLeft -> -1 to 0
                Key.DirectionRight -> 1 to 0
                Key.DirectionUp -> 0 to -1
                Key.DirectionDown -> 0 to 1
                Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                    if (ev.type == KeyEventType.KeyDown) c.menuOpen = true
                    return@onPreviewKeyEvent true
                }
                else -> return@onPreviewKeyEvent false
            }
            if (ev.type == KeyEventType.KeyDown) c.moveEditing(dx, dy)
            true
        },
    ) {
        HearthBackground(accent = accent, spectrum = !fixed)

        val sideStart = 128.dp + SafeMargin
        val available = maxWidth - sideStart - SafeMargin
        val columns = ((available + 28.dp) / (TileWidth + 28.dp)).toInt().coerceIn(2, 6)
        SideEffect { c.columns = columns }

        Column(
            Modifier
                .fillMaxSize()
                .padding(top = SafeMargin)
                .focusProperties { canFocus = !c.menuOpen },
        ) {
            // Header stays put; only the tiles scroll beneath it.
            Row(Modifier.fillMaxWidth().padding(start = sideStart, end = SafeMargin), verticalAlignment = Alignment.CenterVertically) {
                HearthText("Hearth", style = HearthType.hero)
                Spacer(Modifier.weight(1f))
                HearthSurface(
                    Modifier.height(68.dp).focusProperties { down = visible.firstOrNull()?.let { appFr(it.pkg) } ?: FocusRequester.Default },
                    accent = accent,
                    shape = RoundedCornerShape(34.dp),
                    focusRequester = liveFr,
                    onFocus = { c.lastFocus = LIVE },
                    onClick = { c.openLive() },
                ) { HearthText("Live", Modifier.padding(horizontal = 34.dp, vertical = 16.dp), HearthType.title) }
                Spacer(Modifier.width(20.dp))
                HearthSurface(
                    Modifier.size(68.dp).focusProperties { down = visible.firstOrNull()?.let { appFr(it.pkg) } ?: FocusRequester.Default },
                    accent = accent,
                    shape = CircleShape,
                    focusRequester = settingsFr,
                    onFocus = { c.lastFocus = SETTINGS },
                    onClick = { c.screen = Screen.Settings },
                ) { GearIcon(Modifier.fillMaxSize().padding(18.dp)) }
            }
            Column(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            Brush.verticalGradient(0f to Color.Transparent, 0.05f to Color.Black, 1f to Color.Black),
                            blendMode = BlendMode.DstIn,
                        )
                    }
                    .verticalScroll(rememberScrollState())
                    .padding(start = sideStart, end = SafeMargin, top = 36.dp, bottom = SafeMargin + 24.dp),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(40.dp),
            ) {
                if (visible.isEmpty()) {
                    HearthText("No apps are shown. Open settings to show some.", style = HearthType.body, color = TextSecondary)
                }
                visible.chunked(columns).forEachIndexed { row, rowApps ->
                    HearthRow {
                        rowApps.forEach { app ->
                            key(app.pkg) {
                                AppTile(c, app, appFr(app.pkg), settingsFr.takeIf { row == 0 })
                            }
                        }
                    }
                }
            }
        }

        HdmiRail(
            inputs = c.hdmi,
            expanded = railExpanded,
            selectedId = null,
            requesterFor = ::railFr,
            onFocus = { c.lastFocus = RAIL + it.id },
            onSelect = { c.openInput(it) },
            modifier = Modifier.align(Alignment.CenterStart),
        )

        c.message?.let { msg ->
            Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 56.dp)) {
                HearthSurface(accent = accent) { HearthText(msg, Modifier.padding(horizontal = 28.dp, vertical = 14.dp), HearthType.body) }
            }
        }

        if (c.editing != null) EditHint(Modifier.align(Alignment.BottomCenter))
        if (c.menuOpen) EditMenu(c, accent)
    }
}

@Composable
private fun AppTile(c: HearthController, app: AppEntry, requester: FocusRequester, up: FocusRequester?) {
    val visual by produceState(c.cachedVisual(app), app.pkg) { value = c.visual(app) ?: value }
    val accent = visual?.accent ?: Accents[0].color
    val editingThis = c.editing == app.pkg
    HearthTile(
        label = app.label,
        modifier = if (up != null) Modifier.focusProperties { this.up = up } else Modifier,
        accent = accent,
        focusRequester = requester,
        lifted = editingThis,
        pinned = app.pkg in c.state.layout.pinned,
        onFocus = {
            c.lastFocus = app.pkg
            c.focusAccent = accent
        },
        onClick = { if (c.editing == null) c.launch(app) },
        onLongClick = { if (c.editing == null) c.enterEdit(app.pkg) },
    ) {
        val v = visual
        if (v == null) {
            TilePlaceholder(accent)
        } else {
            Image(
                bitmap = v.image,
                contentDescription = app.label,
                contentScale = if (v.isBanner) ContentScale.Crop else ContentScale.Fit,
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)).padding(if (v.isBanner) 0.dp else 22.dp),
            )
        }
    }
}

@Composable
private fun EditHint(modifier: Modifier) {
    Box(modifier.padding(bottom = 40.dp)) {
        HearthSurface { HearthText("D-pad moves  ·  Select for options  ·  Back when done", Modifier.padding(horizontal = 28.dp, vertical = 14.dp), HearthType.label) }
    }
}

@Composable
private fun EditMenu(c: HearthController, accent: androidx.compose.ui.graphics.Color) {
    val first = remember { FocusRequester() }
    val pkg = c.editing ?: return
    val pinned = pkg in c.state.layout.pinned
    HearthOverlay(title = "Edit ${c.apps.firstOrNull { it.pkg == pkg }?.label ?: "app"}") {
        Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) {
            HearthActionRow(if (pinned) "Unpin" else "Pin to front", accent, focusRequester = first, onClick = { c.togglePinnedEditing() })
            HearthActionRow("Hide this app", accent, onClick = { c.hideEditing() })
            HearthActionRow("Done", accent, onClick = { c.menuOpen = false; c.back() })
        }
    }
    RequestFocusOnce(first)
}
