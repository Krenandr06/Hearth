package com.ST.Hearth.ui

import android.graphics.RuntimeShader
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.runtime.withFrameNanos
import com.ST.Hearth.ui.theme.Warmth

/**
 * Cool dark surface with an inner warmth that radiates outward and shifts across the spectrum.
 * Drawn by one AGSL shader at half resolution and scaled up, so it stays cheap on modest hardware.
 *
 * [accent] tints the outer glow. When [spectrum] is true the hue also drifts over time.
 */
@Composable
fun HearthBackground(
    accent: Color,
    spectrum: Boolean,
    modifier: Modifier = Modifier,
) {
    val motion = LocalMotion.current
    val animatedAccent by animateColorAsState(accent, tween(motion.ms(500)), label = "accent")
    var time by remember { mutableFloatStateOf(0f) }
    val shader = remember { RuntimeShader(HEARTH_SHADER) }
    val brush = remember { ShaderBrush(shader) }

    LaunchedEffect(motion.drift) {
        if (motion.drift > 0f) {
            var last = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                time += (now - last) / 1_000_000_000f * motion.drift
                last = now
            }
        }
    }

    Box(modifier.fillMaxSize()) {
        Canvas(
            Modifier
                .layout { measurable, c ->
                    val p = measurable.measure(Constraints.fixed(c.maxWidth / 2, c.maxHeight / 2))
                    layout(c.maxWidth, c.maxHeight) { p.place(0, 0) }
                }
                .graphicsLayer {
                    scaleX = 2f
                    scaleY = 2f
                    transformOrigin = TransformOrigin(0f, 0f)
                },
        ) {
            shader.setFloatUniform("res", size.width, size.height)
            shader.setFloatUniform("time", time)
            shader.setFloatUniform("accent", animatedAccent.red, animatedAccent.green, animatedAccent.blue)
            shader.setFloatUniform("warm", Warmth.red, Warmth.green, Warmth.blue)
            shader.setFloatUniform("spectrum", if (spectrum) 1f else 0f)
            drawRect(brush)
        }
    }
}

private const val HEARTH_SHADER = """
uniform float2 res;
uniform float time;
uniform float3 accent;
uniform float3 warm;
uniform float spectrum;

half3 hue(float h) {
    float3 k = clamp(abs(mod(h * 6.0 + float3(0.0, 4.0, 2.0), 6.0) - 3.0) - 1.0, 0.0, 1.0);
    return half3(k);
}

half4 main(float2 fc) {
    float2 uv = fc / res;
    float2 centre = float2(0.5 + 0.06 * sin(time * 0.21), 0.62 + 0.05 * cos(time * 0.17));
    float2 p = uv - centre;
    p.x *= res.x / res.y;
    float d = length(p);

    float3 base = float3(0.039, 0.051, 0.078);
    float core = exp(-d * 3.4);
    float halo = exp(-d * 1.5);

    float3 spec = float3(hue(fract(time * 0.02 + d * 0.8)));
    float3 outer = mix(accent, spec, spectrum * 0.55);

    float3 c = base + warm * core * 0.30 + outer * halo * 0.22;
    c = min(c, float3(0.38));
    return half4(half3(c), 1.0);
}
"""
