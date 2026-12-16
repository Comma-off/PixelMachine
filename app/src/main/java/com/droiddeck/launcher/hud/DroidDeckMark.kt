package com.droiddeck.launcher.hud

import android.graphics.Canvas
import android.graphics.Paint

/** The PixelMachine mark: a letter P in six rows of pixels, with a lit core in its bowl. */
internal object PixelMark {
    const val CELL = 40f
    const val COLUMNS = 5
    const val ROWS = 6
    /** A pixel's side and corner, as parts of its cell. */
    const val SIDE = 0.88f
    const val CORNER = 0.11f
    private val MAP = listOf("####.", "#...#", "#.o.#", "####.", "#....", "#....")

    /** Cells as column to row: the stem, then the bowl. */
    val stem: List<Pair<Int, Int>> = cells('#').filter { it.first == 0 }
    val bowl: List<Pair<Int, Int>> = cells('#').filter { it.first > 0 }
    val core: Pair<Int, Int> = cells('o').single()

    private fun cells(mark: Char) = MAP.flatMapIndexed { y, row -> row.indices.filter { row[it] == mark }.map { it to y } }
}

internal object DroidDeckMark {
    const val VIEW_W = PixelMark.CELL * PixelMark.COLUMNS
    const val VIEW_H = PixelMark.CELL * PixelMark.ROWS
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    fun widthFor(height: Float): Float = height * VIEW_W / VIEW_H

    fun inkLeftFor(height: Float): Float = 0f
    fun inkRightFor(height: Float): Float = widthFor(height)

    fun draw(canvas: Canvas, left: Float, top: Float, height: Float, bodyColor: Int, orbColor: Int) {
        val cell = height / PixelMark.ROWS
        // Gaps thinner than a screen pixel only blur a small mark.
        val inset = cell * (1f - PixelMark.SIDE) / 2f * ((cell - 2f) / 3f).coerceIn(0f, 1f)
        val round = cell * PixelMark.CORNER
        fun pixel(at: Pair<Int, Int>) {
            val x = left + at.first * cell
            val y = top + at.second * cell
            canvas.drawRoundRect(x + inset, y + inset, x + cell - inset, y + cell - inset, round, round, paint)
        }
        paint.color = bodyColor
        PixelMark.stem.forEach(::pixel)
        PixelMark.bowl.forEach(::pixel)
        paint.color = orbColor
        pixel(PixelMark.core)
    }
}
