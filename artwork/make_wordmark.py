#!/usr/bin/env python3
"""Writes WordmarkArt.kt: the pixel P followed by "ixelMachine" in Google Sans Flex (SIL Open Font License).

Needs fonttools and brotli, and the bold latin woff2 of @fontsource/google-sans-flex:
    python3 artwork/make_wordmark.py google-sans-flex-latin-700-normal.woff2
"""
import sys
from pathlib import Path

from fontTools.pens.boundsPen import BoundsPen
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
from fontTools.ttLib import TTFont

ROOT = Path(__file__).resolve().parent.parent
CAP = 240.0  # the mark is six 40-unit pixels tall and the capitals match it


def main():
    font = TTFont(sys.argv[1])
    glyphs, cmap, hmtx = font.getGlyphSet(), font.getBestCmap(), font["hmtx"]
    bounds = BoundsPen(glyphs)
    glyphs[cmap[ord("M")]].draw(bounds)
    scale = CAP / bounds.bounds[3]
    pen = SVGPathPen(glyphs, ntos=lambda v: f"{v:.1f}".rstrip("0").rstrip("."))
    x = 200 + 34.0
    top = CAP
    for char in "ixelMachine":
        name = cmap[ord(char)]
        box = BoundsPen(glyphs)
        glyphs[name].draw(box)
        if x == 234.0:
            x -= box.bounds[0] * scale
        glyphs[name].draw(TransformPen(pen, (scale, 0, 0, -scale, x, CAP)))
        top = min(top, CAP - box.bounds[3] * scale)
        right = x + box.bounds[2] * scale
        x += hmtx[name][0] * scale - 3
    path = pen.getCommands()
    lines = [path[i:i + 150] for i in range(0, len(path), 150)]
    literal = " +\n".join(f'        "{line}"' for line in lines)
    (ROOT / "app/src/main/java/com/droiddeck/launcher/hud/WordmarkArt.kt").write_text(f'''package com.droiddeck.launcher.hud

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.vector.PathParser

/** The PixelMachine wordmark. Written by artwork/make_wordmark.py; the letters are Google Sans Flex (SIL OFL). */
internal object WordmarkArt {{
    const val BOX_Y = {min(top, 0):.1f}f
    const val BOX_W = {right:.1f}f
    const val BOX_H = {CAP + 4 - min(top, 0):.1f}f

    const val LETTERS =
{literal}

    private val letters: Path by lazy {{ PathParser().parsePathString(LETTERS).toPath().asAndroidPath() }}
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {{ style = Paint.Style.FILL }}

    fun widthFor(height: Float): Float = height * BOX_W / BOX_H

    fun draw(canvas: Canvas, left: Float, top: Float, height: Float, inkColor: Int, coreColor: Int) {{
        val k = height / BOX_H
        canvas.save()
        canvas.translate(left, top - BOX_Y * k)
        canvas.scale(k, k)
        paint.color = inkColor
        canvas.drawPath(letters, paint)
        canvas.restore()
        DroidDeckMark.draw(canvas, left, top - BOX_Y * k, DroidDeckMark.VIEW_H * k, inkColor, coreColor)
    }}
}}
''')


if __name__ == "__main__":
    main()
