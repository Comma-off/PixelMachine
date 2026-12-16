#!/usr/bin/env python3
"""Draws PixelMachine's mark and renders every launcher icon from it. Needs rsvg-convert."""
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "app/src/main/res"
MARK = ("####.", "#...#", "#.o.#", "####.", "#....", "#....")
DARK = dict(bg="#101820", ink="#F4F1EA", core="#FF6B4A")
LIGHT = dict(bg="#F4F1EA", ink="#101820", core="#E8502E")


def mark(colors, cell, x0, y0):
    gap = cell * 0.12
    out = []
    for y, row in enumerate(MARK):
        for x, pixel in enumerate(row):
            if pixel != ".":
                out.append(f'<rect x="{x0 + x * cell + gap / 2:.2f}" y="{y0 + y * cell + gap / 2:.2f}" width="{cell - gap:.2f}" '
                           f'height="{cell - gap:.2f}" rx="{cell * .1:.2f}" fill="{colors["core" if pixel == "o" else "ink"]}"/>')
    return "".join(out)


def svg(size, body):
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {size} {size}">{body}</svg>'


def render(source, size, path):
    subprocess.run(["rsvg-convert", "-w", str(size), "-h", str(size), "-o", str(path)], input=source.encode(), check=True)


def main():
    for suffix, colors in (("", DARK), ("_light", LIGHT)):
        back = svg(108, f'<rect width="108" height="108" fill="{colors["bg"]}"/>')
        front = svg(108, mark(colors, 9, 54 - 22.5, 54 - 27))
        for density, size in dict(mdpi=108, hdpi=162, xhdpi=216, xxhdpi=324, xxxhdpi=432).items():
            render(back, size, RES / f"mipmap-{density}/ic_launcher_background{suffix}.png")
            render(front, size, RES / f"mipmap-{density}/ic_launcher_foreground{suffix}.png")
    logo = svg(512, f'<circle cx="256" cy="256" r="256" fill="{DARK["bg"]}"/>' + mark(DARK, 54, 256 - 135, 256 - 162))
    (ROOT / "artwork/pixelmachine-mark.svg").write_text(logo + "\n")
    render(logo, 512, RES / "drawable-nodpi/logo.png")


if __name__ == "__main__":
    main()
