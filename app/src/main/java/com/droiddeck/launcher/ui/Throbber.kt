package com.droiddeck.launcher.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.boundingRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import com.droiddeck.launcher.hud.PixelMark

@Composable
internal fun LogoThrobber(modifier: Modifier = Modifier, running: Boolean = true) {
    val ink = MaterialTheme.colorScheme.onBackground
    val ball = LocalPalette.current.signal
    val loop = rememberInfiniteTransition(label = "throbber")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(LOOP_MS, easing = LinearEasing)), label = "loop")
    val still = !running || Motion.scale == 0f
    val left = remember { Path() }
    val right = remember { Path() }
    Canvas(modifier.aspectRatio(LogoShape.WIDTH / LogoShape.HEIGHT)) {
        val p = if (still) 0f else loop.value
        val bend = when {
            p < 0.10f -> 0f
            p < 0.24f -> Settle.transform((p - 0.10f) / 0.14f)
            p < 0.76f -> 1f
            p < 0.90f -> 1f - Settle.transform((p - 0.76f) / 0.14f)
            else -> 0f
        }
        val turn = if (p < 0.16f || p > 0.84f) 0f else Turn.transform((p - 0.16f) / 0.68f) * 360f
        val ballScale = when {
            p < 0.12f -> 1f
            p < 0.30f -> 1f - 0.2f * Settle.transform((p - 0.12f) / 0.18f)
            p < 0.70f -> 0.8f
            p < 0.88f -> 0.8f + 0.2f * Settle.transform((p - 0.70f) / 0.18f)
            else -> 1f
        }
        val s = size.width / LogoShape.WIDTH
        fun px(x: Float, y: Float) = Offset((x - LogoShape.LEFT) * s, y * s)
        val centre = px(LogoShape.CX, LogoShape.CY)
        LogoShape.left(left, bend, ::px)
        LogoShape.right(right, bend, ::px)
        // Pixels swell into dots while the core turns, and settle back into the letter.
        drawPath(left, ink)
        drawPath(right, ink)
        val half = LogoShape.BALL * s * (2f - ballScale)
        rotate(turn, centre) {
            val core = LogoShape.pixel(centre - Offset(half, half), centre + Offset(half, half), 0.3f)
            drawRoundRect(ball, core.boundingRect.topLeft, core.boundingRect.size, core.topLeftCornerRadius)
        }
    }
}

internal fun throbberBall(bounds: androidx.compose.ui.geometry.Rect): Pair<Offset, Float> {
    val s = bounds.width / LogoShape.WIDTH
    return Offset(bounds.left + (LogoShape.CX - LogoShape.LEFT) * s, bounds.top + LogoShape.CY * s) to LogoShape.BALL * s
}

private const val LOOP_MS = 1900
private val Settle = CubicBezierEasing(0.5f, 0f, 0.3f, 1f)
private val Turn = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)

/** The pixel P in its own units, for the places that animate it. The core sits at ([CX], [CY]). */
internal object LogoShape {
    const val LEFT = 0f
    const val WIDTH = PixelMark.CELL * PixelMark.COLUMNS
    const val HEIGHT = PixelMark.CELL * PixelMark.ROWS
    val CX = (PixelMark.core.first + 0.5f) * PixelMark.CELL
    val CY = (PixelMark.core.second + 0.5f) * PixelMark.CELL
    /** Half of the core's side. */
    const val BALL = PixelMark.CELL * PixelMark.SIDE / 2f

    /** The stem; [bend] turns its pixels from squares at 0 to dots at 1. */
    fun left(path: Path, bend: Float, px: (Float, Float) -> Offset) = pixels(path, PixelMark.stem, bend, px)

    fun right(path: Path, bend: Float = 0f, px: (Float, Float) -> Offset) = pixels(path, PixelMark.bowl, bend, px)

    private fun pixels(path: Path, cells: List<Pair<Int, Int>>, bend: Float, px: (Float, Float) -> Offset) {
        path.reset()
        for ((column, row) in cells) {
            val x = (column + 0.5f) * PixelMark.CELL
            val y = (row + 0.5f) * PixelMark.CELL
            path.addRoundRect(pixel(px(x - BALL, y - BALL), px(x + BALL, y + BALL), bend))
        }
    }

    fun pixel(topLeft: Offset, bottomRight: Offset, bend: Float): RoundRect {
        val side = bottomRight.x - topLeft.x
        return RoundRect(Rect(topLeft, bottomRight), CornerRadius(side * (CORNER + (0.5f - CORNER) * bend.coerceIn(0f, 1f))))
    }

    private const val CORNER = PixelMark.CORNER / PixelMark.SIDE
}
