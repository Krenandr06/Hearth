package com.ST.Hearth.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ST.Hearth.ui.theme.HearthType
import com.ST.Hearth.ui.theme.Surface
import com.ST.Hearth.ui.theme.SurfaceFocused
import com.ST.Hearth.ui.theme.TextPrimary
import kotlin.math.cos
import kotlin.math.sin

/** TV-safe margin: content stays inside this inset from every screen edge. */
val SafeMargin = 48.dp

@Composable
fun HearthText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = HearthType.body,
    color: Color = Color.Unspecified,
    maxLines: Int = 1,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = if (color == Color.Unspecified) style else style.copy(color = color),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * Select = click, holding Select = long click. Shared by every focusable Hearth component.
 */
@Composable
private fun Modifier.selectHandler(onClick: () -> Unit, onLongClick: (() -> Unit)?): Modifier {
    var down by remember { mutableStateOf(false) }
    var longFired by remember { mutableStateOf(false) }
    return onKeyEvent { ev ->
        val k = ev.key
        if (k != Key.DirectionCenter && k != Key.Enter && k != Key.NumPadEnter) return@onKeyEvent false
        when (ev.type) {
            KeyEventType.KeyDown -> {
                if (!down) {
                    down = true
                    longFired = false
                } else if (!longFired && onLongClick != null && ev.nativeKeyEvent.repeatCount >= 1) {
                    longFired = true
                    onLongClick()
                }
                true
            }
            KeyEventType.KeyUp -> {
                val wasDown = down
                down = false
                if (wasDown && !longFired) onClick()
                longFired = false
                true
            }
            else -> false
        }
    }
}

/**
 * The one focusable surface everything is built from: tiles, rail entries, buttons and settings rows
 * all get the same focus lift, glow, and motion from here.
 */
@Composable
fun HearthSurface(
    modifier: Modifier = Modifier,
    accent: Color = Color(0xFFFF8A4C),
    shape: Shape = RoundedCornerShape(18.dp),
    focusRequester: FocusRequester? = null,
    lifted: Boolean = false,
    selected: Boolean = false,
    focusScale: Float = 1.08f,
    onFocus: () -> Unit = {},
    onClick: () -> Unit = {},
    onLongClick: (() -> Unit)? = null,
    content: @Composable BoxScope.(focused: Boolean) -> Unit,
) {
    val motion = LocalMotion.current
    var focused by remember { mutableStateOf(false) }
    val emphasis = focused || lifted
    val scale by animateFloatAsState(
        if (lifted) focusScale + 0.04f else if (focused) focusScale else 1f,
        tween(motion.ms(220)), label = "scale",
    )
    val glow by animateFloatAsState(if (emphasis) 1f else 0f, tween(motion.ms(300)), label = "glow")
    val fill by animateColorAsState(if (emphasis) SurfaceFocused else Surface, tween(motion.ms(220)), label = "fill")

    Box(
        modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationY = if (lifted) -12f else 0f
            }
            .drawBehind {
                if (glow > 0f) {
                    val r = minOf(size.maxDimension * 0.85f, size.minDimension * 1.6f)
                    drawCircle(
                        Brush.radialGradient(
                            listOf(accent.copy(alpha = 0.45f * glow), Color.Transparent),
                            center = center, radius = r,
                        ),
                        radius = r, center = center,
                    )
                }
            }
            .background(fill, shape)
            .border(
                BorderStroke(if (emphasis || selected) 2.dp else 0.dp, if (emphasis) accent else accent.copy(alpha = 0.6f)),
                shape,
            )
            .let { if (focusRequester != null) it.focusRequester(focusRequester) else it }
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocus()
            }
            .selectHandler(onClick, onLongClick)
            .focusable(),
    ) { content(focused) }
}

/** An app tile: artwork on a card with its name below. */
@Composable
fun HearthTile(
    label: String,
    modifier: Modifier = Modifier,
    accent: Color,
    focusRequester: FocusRequester? = null,
    lifted: Boolean = false,
    pinned: Boolean = false,
    onFocus: () -> Unit = {},
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    art: @Composable BoxScope.() -> Unit,
) {
    Column(modifier.width(TileWidth), horizontalAlignment = Alignment.CenterHorizontally) {
        HearthSurface(
            Modifier.width(TileWidth).height(TileHeight),
            accent = accent,
            focusRequester = focusRequester,
            lifted = lifted,
            onFocus = onFocus,
            onClick = onClick,
            onLongClick = onLongClick,
        ) {
            art()
            if (pinned) {
                Box(
                    Modifier.align(Alignment.TopEnd).padding(8.dp).width(12.dp).height(12.dp)
                        .background(accent, CircleShape),
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        HearthText(label, style = HearthType.label)
    }
}

val TileWidth: Dp = 220.dp
val TileHeight: Dp = 124.dp

/** A horizontal run of tiles. */
@Composable
fun HearthRow(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Row(modifier, horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(28.dp)) { content() }
}

/** A message or menu floating over a dimmed screen. */
@Composable
fun HearthOverlay(
    title: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    content: @Composable () -> Unit = {},
) {
    Box(modifier.fillMaxSize().background(Color(0xCC05070C)), contentAlignment = Alignment.Center) {
        Column(
            Modifier.background(Surface, RoundedCornerShape(24.dp)).padding(36.dp).width(520.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            HearthText(title, style = HearthType.title, maxLines = 2)
            if (body != null) {
                Spacer(Modifier.height(12.dp))
                HearthText(body, style = HearthType.body, maxLines = 6)
            }
            Spacer(Modifier.height(24.dp))
            content()
        }
    }
}

/** A full-width labelled action, used by menus, confirmations and settings. */
@Composable
fun HearthActionRow(
    title: String,
    accent: Color,
    modifier: Modifier = Modifier,
    detail: String? = null,
    focusRequester: FocusRequester? = null,
    onFocus: () -> Unit = {},
    onClick: () -> Unit,
) {
    HearthSurface(
        modifier.fillMaxWidth(),
        accent = accent,
        focusRequester = focusRequester,
        focusScale = 1.03f,
        onFocus = onFocus,
        onClick = onClick,
    ) {
        Row(Modifier.padding(horizontal = 24.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            HearthText(title, Modifier.weight(1f), HearthType.body)
            if (detail != null) HearthText(detail, style = HearthType.label)
        }
    }
}

/** A labelled row of chips; exactly one is selected (or none, when [selectedIndex] is null). */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun HearthChoiceRow(
    title: String,
    options: List<String>,
    selectedIndex: Int?,
    accent: Color,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    firstRequester: FocusRequester? = null,
    swatches: List<Color?>? = null,
) {
    Column(modifier) {
        HearthText(title, style = HearthType.label)
        Spacer(Modifier.height(10.dp))
        FlowRow(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(14.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(14.dp)) {
            options.forEachIndexed { i, name ->
                HearthSurface(
                    focusRequester = if (i == 0) firstRequester else null,
                    accent = swatches?.getOrNull(i) ?: accent,
                    shape = RoundedCornerShape(14.dp),
                    selected = i == selectedIndex,
                    focusScale = 1.06f,
                    onClick = { onSelect(i) },
                ) {
                    Row(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        val sw = swatches?.getOrNull(i)
                        if (sw != null) {
                            Box(Modifier.width(14.dp).height(14.dp).background(sw, CircleShape))
                            Spacer(Modifier.width(10.dp))
                        }
                        HearthText(name, style = HearthType.body, color = if (i == selectedIndex) TextPrimary else Color.Unspecified)
                        if (i == selectedIndex) {
                            Spacer(Modifier.width(10.dp))
                            HearthText("✓", style = HearthType.body)
                        }
                    }
                }
            }
        }
    }
}

/** Hearth's own gear glyph, drawn so no external icon set is needed. */
@Composable
fun GearIcon(modifier: Modifier = Modifier, color: Color = TextPrimary) {
    Canvas(modifier) {
        val c = Offset(size.width / 2, size.height / 2)
        val r = size.minDimension * 0.28f
        drawCircle(color, r, c, style = Stroke(width = size.minDimension * 0.09f))
        for (i in 0 until 8) {
            val a = i * Math.PI / 4
            val s = Offset(c.x + (r * 1.25f * cos(a)).toFloat(), c.y + (r * 1.25f * sin(a)).toFloat())
            val e = Offset(c.x + (r * 1.7f * cos(a)).toFloat(), c.y + (r * 1.7f * sin(a)).toFloat())
            drawLine(color, s, e, strokeWidth = size.minDimension * 0.10f)
        }
    }
}

/** Placeholder art for tiles with no loaded artwork yet. */
@Composable
fun TilePlaceholder(accent: Color) {
    Box(Modifier.fillMaxSize().background(accent.copy(alpha = 0.15f)))
}

@Suppress("unused")
private fun unusedSize(s: Size) = s

@Composable
fun RequestFocusOnce(requester: FocusRequester, key: Any? = Unit) {
    LaunchedEffect(key) {
        androidx.compose.runtime.withFrameNanos { }
        runCatching { requester.requestFocus() }
    }
}
