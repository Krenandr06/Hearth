package com.ST.Hearth.inputs

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ST.Hearth.ui.HearthSurface
import com.ST.Hearth.ui.HearthText
import com.ST.Hearth.ui.LocalMotion
import com.ST.Hearth.ui.theme.Accents
import com.ST.Hearth.ui.theme.HearthType
import com.ST.Hearth.ui.theme.TextSecondary

private val ActiveColor = Accents[1].color // Aurora
private val InactiveColor = Color(0xFF7C879A)

/**
 * The left-edge HDMI rail. Compact (number + status) until an entry is focused, then it expands
 * to show names and state. Active inputs show a filled dot, inactive ones a hollow ring.
 */
@Composable
fun HdmiRail(
    inputs: List<HdmiInput>,
    expanded: Boolean,
    selectedId: String?,
    requesterFor: (String) -> FocusRequester,
    onFocus: (HdmiInput) -> Unit,
    onSelect: (HdmiInput) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (inputs.isEmpty()) return
    val motion = LocalMotion.current
    val width by animateDpAsState(if (expanded) 300.dp else 104.dp, tween(motion.ms(260)), label = "railWidth")
    Box(
        modifier
            .fillMaxHeight()
            .width(width + 24.dp)
            .background(
                Brush.horizontalGradient(listOf(Color(if (expanded) 0xEE05070C else 0x00000000), Color.Transparent)),
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Column(
            Modifier.padding(start = 20.dp).width(width - 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            inputs.forEachIndexed { i, input ->
                RailEntry(input, i + 1, expanded, input.id == selectedId, requesterFor(input.id), { onFocus(input) }, { onSelect(input) })
            }
        }
    }
}

@Composable
private fun RailEntry(
    input: HdmiInput,
    number: Int,
    expanded: Boolean,
    selected: Boolean,
    requester: FocusRequester,
    onFocus: () -> Unit,
    onClick: () -> Unit,
) {
    val tone = if (input.connected) ActiveColor else InactiveColor
    HearthSurface(
        Modifier.fillMaxWidth().height(76.dp),
        accent = tone,
        shape = RoundedCornerShape(20.dp),
        focusRequester = requester,
        selected = selected,
        focusScale = 1.04f,
        onFocus = onFocus,
        onClick = onClick,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(76.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatusGlyph(input.connected, tone)
            if (expanded) {
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    HearthText(input.label, style = HearthType.body)
                    HearthText(
                        when {
                            selected -> "Viewing"
                            input.connected -> "Connected"
                            else -> "No signal"
                        },
                        style = HearthType.label,
                        color = if (input.connected) TextSecondary else InactiveColor,
                    )
                }
            } else {
                Spacer(Modifier.width(14.dp))
                HearthText("$number", style = HearthType.title, color = if (input.connected) Color.Unspecified else InactiveColor)
            }
        }
    }
}

/** Filled dot = a source is connected; hollow ring = nothing connected. Shape, not just color. */
@Composable
private fun StatusGlyph(active: Boolean, tone: Color) {
    if (active) {
        Box(Modifier.width(16.dp).height(16.dp).background(tone, CircleShape))
    } else {
        Box(Modifier.width(16.dp).height(16.dp).border(2.dp, tone, CircleShape))
    }
}
