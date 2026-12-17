#!/usr/bin/env python3
"""Draws the desktop wallpaper: a wall of unlit pixels around PixelMachine's P, lit by its one orange pixel.

The same wall with every light out is what Plasma's splash screen starts from.

The light is traced from the orange pixel, so it leaves only through the gaps in the P. Plain rectangles and flat
colours, because Qt draws this file with its small SVG renderer.
"""
import math
import random
from pathlib import Path

DESKTOP = Path(__file__).resolve().parents[1] / "linuxfs/desktop"
OUT = DESKTOP / "pixelmachine-wallpaper.svg"
UNLIT = DESKTOP / "splash/wall.svg"
WIDTH, HEIGHT = 1920, 1080
PITCH, SIZE, RADIUS = 48, 42, 5
COLUMNS, ROWS = WIDTH // PITCH, math.ceil(HEIGHT / PITCH)
TOP = (HEIGHT - ROWS * PITCH) / 2
LETTER = ("####.", "#...#", "#.o.#", "####.", "#....", "#....")
LEFT, ABOVE = 18, 8
INK, TILE = (10, 15, 21), (17, 25, 33)
EMBER, CREAM, ORANGE = (255, 107, 74), (244, 241, 234), (255, 107, 74)


def mix(a, b, t):
    t = min(max(t, 0.0), 1.0)
    return tuple(x + (y - x) * t for x, y in zip(a, b))


def colour(rgb):
    return "#%02x%02x%02x" % tuple(round(v) for v in rgb)


def letter():
    cells = {(LEFT + x, ABOVE + y): c for y, row in enumerate(LETTER) for x, c in enumerate(row) if c != "."}
    lamp = next(cell for cell, c in cells.items() if c == "o")
    return {cell for cell, c in cells.items() if c == "#"}, lamp


def blocked(a, b, walls):
    """Whether the line from a to b crosses a wall tile (slab test against each)."""
    dx, dy = b[0] - a[0], b[1] - a[1]
    for x, y in walls:
        near, far = 0.0, 1.0
        for start, step, low in ((a[0], dx, x), (a[1], dy, y)):
            low, high = low + 0.06, low + 0.94
            if abs(step) < 1e-9:
                if not low < start < high:
                    far = -1.0
                continue
            t0, t1 = sorted(((low - start) / step, (high - start) / step))
            near, far = max(near, t0), min(far, t1)
        if near < far:
            return True
    return False


def inside(cell):
    return LEFT < cell[0] < LEFT + 4 and ABOVE < cell[1] < ABOVE + 3


def light(cell, walls, lamp, rng):
    seen = 0
    samples = 160
    for _ in range(samples):
        a = (lamp[0] + rng.uniform(0.1, 0.9), lamp[1] + rng.uniform(0.1, 0.9))
        b = (cell[0] + rng.random(), cell[1] + rng.random())
        seen += not blocked(a, b, walls)
    distance = math.hypot(cell[0] - lamp[0], cell[1] - lamp[1])
    # Inside the letter the light is held back, so the orange pixel stays the only bright one there.
    reach = 0.20 if inside(cell) else 2.6 / (1 + (distance / 9) ** 1.5)
    return min(seen / samples * reach, 0.82) + 0.12 * math.exp(-distance / 6)


def draw(lit=True):
    walls, lamp = letter()
    rng = random.Random(6)
    out = ['<svg xmlns="http://www.w3.org/2000/svg" width="%d" height="%d" viewBox="0 0 %d %d">' % (WIDTH, HEIGHT, WIDTH, HEIGHT),
           '<rect width="%d" height="%d" fill="%s"/>' % (WIDTH, HEIGHT, colour(INK))]
    for y in range(ROWS):
        for x in range(COLUMNS):
            cell = (x, y)
            if not lit and (cell == lamp or cell in walls):
                fill = TILE
            elif cell == lamp:
                fill = ORANGE
            elif cell in walls:
                fill = CREAM
            else:
                base = mix(TILE, INK, rng.random() * 0.45)
                glow = light(cell, walls, lamp, rng)
                fill = mix(base, EMBER, glow if lit else 0)
            gap = (PITCH - SIZE) / 2
            out.append('<rect x="%g" y="%g" width="%d" height="%d" rx="%d" fill="%s"/>'
                       % (x * PITCH + gap, TOP + y * PITCH + gap, SIZE, SIZE, RADIUS, colour(fill)))
    out.append("</svg>")
    return "\n".join(out) + "\n"


if __name__ == "__main__":
    UNLIT.parent.mkdir(exist_ok=True)
    for path, text in ((OUT, draw()), (UNLIT, draw(lit=False))):
        path.write_text(text, encoding="utf-8")
        print(path, path.stat().st_size)
