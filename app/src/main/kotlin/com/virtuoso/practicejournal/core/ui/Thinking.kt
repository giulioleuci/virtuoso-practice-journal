package com.virtuoso.practicejournal.core.ui

import android.graphics.Matrix
import androidx.compose.animation.core.InfiniteTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SweepGradientShader
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// How an AI at work looks. Compose itself holds all of it still where the phone has animations off.

/** Terracotta, amber, teal and plum: the inks of the app, a little brighter. */
private val Inks = listOf(Color(0xFFB5532F), Color(0xFFE08A20), Color(0xFF3D8F8A), Color(0xFF8A4F78))
/** True while an answer the musician asked for is waited for: the margins of the screen glow. */
val LocalThinking = compositionLocalOf { false }

@Composable
private fun InfiniteTransition.round(millis: Int, name: String) = animateFloat(0f, 1f, infiniteRepeatable(tween(millis, easing = LinearEasing)), name)
private fun wave(turns: Float) = 0.5f + 0.5f * cos(2 * PI * turns).toFloat()

/** A thin line around a pill, crossed by a blade of light. It lies outside, so it goes before any `clip`. */
@Composable
internal fun Modifier.working(on: Boolean): Modifier {
    if (!on) return this
    val at by rememberInfiniteTransition("working").round(2360, "light")
    return drawBehind {
        val out = 4.dp.toPx(); val area = Size(size.width + 2 * out, size.height + 2 * out); val from = Offset(-out, -out); val round = CornerRadius(area.height / 2)
        drawRoundRect(Inks[0], from, area, round, Stroke(2.dp.toPx()), alpha = 0.3f)
        val half = 46.dp.toPx(); val x = at * 1.3f * (size.width + 120.dp.toPx()) - 60.dp.toPx()
        drawRoundRect(Brush.linearGradient(0f to Inks[1].copy(0f), 0.35f to Inks[1], 0.65f to Inks[2], 1f to Inks[2].copy(0f), start = Offset(x - half, 0f), end = Offset(x + half, size.height)), from, area, round, style = Stroke(3.4.dp.toPx()))
    }
}

/** Centre and reach of each star, on a side of 20. */
private val Sky = listOf(Triple(8f, 11f, 7f), Triple(16f, 4.5f, 3.8f), Triple(16.5f, 16f, 2.8f))
/** Three stars that twinkle in turn, in the place of an icon. */
@Composable
internal fun Stars() {
    val ink = LocalTextStyle.current.color; val at by rememberInfiniteTransition("stars").round(1600, "twinkle")
    Canvas(Modifier.size(20.dp)) { val unit = size.width / 20; Sky.forEachIndexed { i, (x, y, reach) -> val light = wave(at - i * 0.31f); drawPath(star(x * unit, y * unit, reach * unit * (0.35f + 0.65f * light)), ink, 0.4f + 0.6f * light) } }
}
private fun star(x: Float, y: Float, r: Float) = Path().apply { val near = r * 0.18f
    moveTo(x, y - r); quadraticTo(x + near, y - near, x + r, y); quadraticTo(x + near, y + near, x, y + r); quadraticTo(x - near, y + near, x - r, y); quadraticTo(x - near, y - near, x, y - r); close()
}

/** The light that goes round the margins while [LocalThinking], in a layer of its own over what it is laid on. `top`: how round its upper corners are; `above`: how much further up it begins. */
@Composable
internal fun Glow(modifier: Modifier, top: Dp = 34.dp, above: Dp = 0.dp) {
    val strength by animateFloatAsState(if (LocalThinking.current) 1f else 0f, tween(600), label = "glow"); if (strength == 0f) return
    val turns = rememberInfiniteTransition("glow"); val turn by turns.round(5240, "turn"); val swell by turns.round(2860, "swell")
    Canvas(modifier.graphicsLayer { alpha = strength }) {
        val brush = object : ShaderBrush() { override fun createShader(size: Size) = SweepGradientShader(size.center, Inks + Inks[0]).apply { setLocalMatrix(Matrix().apply { setRotate(turn * 360, size.width / 2, size.height / 2) }) } }
        val upper = CornerRadius(top.toPx()); val lower = CornerRadius(34.dp.toPx()); val edge = Path().apply { addRoundRect(RoundRect(Rect(0f, -above.toPx(), size.width, size.height), upper, upper, lower, lower)) }
        val breath = 1 + 0.2f * sin(2 * PI * swell).toFloat()
        listOf(44 to 0.07f, 28 to 0.12f, 14 to 0.24f, 5 to 0.9f).forEach { (width, light) -> drawPath(edge, brush, light, Stroke(width.dp.toPx() * breath)) }
    }
}
