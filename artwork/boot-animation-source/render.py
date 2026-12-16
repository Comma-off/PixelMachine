#!/usr/bin/env python3
"""Draws and scores the Steam startup movie: pixels drop into the letter P, its core lights, the name slides out.

Needs cairocffi, numpy, fonttools and an ffmpeg with libvpx and libopus. From the repository root:
    python3 artwork/boot-animation-source/render.py 30 app/src/main/assets/steam-startup/droiddeck-startup.webm
    python3 artwork/boot-animation-source/render.py 60 app/src/main/assets/steam-startup/droiddeck-startup-60.webm
    python3 artwork/boot-animation-source/render.py stills out_folder
"""
import math
import re
import subprocess
import sys
import tempfile
import wave
from pathlib import Path

import cairocffi as cairo
import numpy as np
from fontTools.pens.recordingPen import DecomposingRecordingPen
from fontTools.svgLib.path import parse_path

ROOT = Path(__file__).resolve().parents[2]
W, H, DURATION, RATE = 1280, 720, 4.6, 48000
INK, CORE = (0.957, 0.945, 0.918), (1.0, 0.42, 0.29)
GRID = ("####.", "#...#", "#.o.#", "####.", "#....", "#....")
CELL, MARK_H = 46.0, 276.0

source = (ROOT / "app/src/main/java/com/droiddeck/launcher/hud/WordmarkArt.kt").read_text()
BOX_W = float(re.search(r"BOX_W = ([\d.]+)f", source).group(1))
LETTERS = "".join(re.findall(r'^\s+"([^"]+)"', source, re.M))

# Bottom rows land first; neighbours follow each other closely.
pixels = [(x, y) for y in range(5, -1, -1) for x in range(5) if GRID[y][x] == "#"]
LAND = {p: 0.62 + i * 0.085 for i, p in enumerate(pixels)}
FALL = 0.42
LIGHT = max(LAND.values()) + 0.28
SLIDE = LIGHT + 0.42
OUT = DURATION - 0.45


def clamp(v):
    return min(1.0, max(0.0, v))


def spring(t, damping=0.55, speed=17.0):
    if t <= 0:
        return 0.0
    w = speed * math.sqrt(1 - damping ** 2)
    return 1 - math.exp(-damping * speed * t) * (math.cos(w * t) + damping * speed / w * math.sin(w * t))


def square(c, cx, cy, side, corner, color, alpha=1.0, sx=1.0, sy=1.0):
    w, h = side * sx, side * sy
    x, y, r = cx - w / 2, cy - h / 2, min(side * corner, w / 2, h / 2)
    c.new_sub_path()
    for ax, ay, a in ((x + w - r, y + r, -90), (x + w - r, y + h - r, 0), (x + r, y + h - r, 90), (x + r, y + r, 180)):
        c.arc(ax, ay, r, math.radians(a), math.radians(a + 90))
    c.close_path()
    c.set_source_rgba(*color, alpha)
    c.fill()


class CairoPen:
    def __init__(self, c):
        self.c = c

    def moveTo(self, p):
        self.c.move_to(*p)
        self.at = p

    def lineTo(self, p):
        self.c.line_to(*p)
        self.at = p

    def curveTo(self, *p):
        self.c.curve_to(*p[0], *p[1], *p[2])
        self.at = p[2]

    def qCurveTo(self, *p):
        (x0, y0), (x1, y1), (x2, y2) = self.at, p[0], p[1]
        self.curveTo((x0 + 2 / 3 * (x1 - x0), y0 + 2 / 3 * (y1 - y0)), (x2 + 2 / 3 * (x1 - x2), y2 + 2 / 3 * (y1 - y2)), p[1])

    def closePath(self):
        self.c.close_path()

    endPath = closePath


def frame(t):
    surface = cairo.ImageSurface(cairo.FORMAT_ARGB32, W, H)
    c = cairo.Context(surface)
    c.set_source_rgb(0, 0, 0)
    c.paint()
    # Once lit, the mark shrinks and moves left to make room for the name.
    move = spring(t - SLIDE, 0.8, 11)
    final = 112.0 / MARK_H
    scale = 1 + (final - 1) * move
    total = BOX_W * 112.0 / 240
    x0 = (W - 5 * CELL) / 2 + ((W - total) / 2 - (W - 5 * CELL) / 2) * move
    y0 = (H - MARK_H * scale) / 2
    fade = 1 - clamp((t - OUT) / 0.35)

    cx, cy = x0 + 2.5 * CELL * scale, y0 + 2.5 * CELL * scale
    ring = clamp((t - LIGHT) / 0.9)
    if 0 < ring < 1:
        ease = 1 - (1 - ring) ** 3
        c.arc(cx, cy, 30 + 620 * ease, 0, 2 * math.pi)
        c.set_source_rgba(*CORE, 0.5 * (1 - ring) ** 1.5 * fade)
        c.set_line_width(10 * (1 - ring) + 1)
        c.stroke()
    for (x, y), land in LAND.items():
        p = (t - land + FALL) / FALL
        if p <= 0:
            continue
        drop = (1 - min(p, 1.0) ** 2) * -(y0 + (y + 1) * CELL + 40)
        hit = t - land
        squash = 0.26 * math.exp(-hit * 11) * math.cos(hit * 26) if hit > 0 else -0.10 * clamp(p)
        away = math.hypot(x - 2, y - 2) * 0.045
        pulse = 0.10 * math.exp(-(t - LIGHT - away) * 8) if t > LIGHT + away else 0
        square(c, x0 + (x + 0.5) * CELL * scale, y0 + (y + 0.5) * CELL * scale + drop + squash * CELL * 0.4 * scale,
               CELL * 0.88 * scale * (1 + pulse), 0.125, INK, fade, 1 + squash, 1 - squash)
    if t > LIGHT:
        grow = spring(t - LIGHT, 0.45, 20)
        c.save()
        c.translate(cx, cy)
        c.rotate((1 - clamp((t - LIGHT) / 0.45)) ** 3 * -math.pi)
        square(c, 0, 0, CELL * 0.88 * scale * max(grow, 0), 0.125 + 0.2 * max(0, 1 - (t - LIGHT) / 0.5), CORE, fade)
        c.restore()
    shown = clamp((t - SLIDE - 0.12) / 0.55)
    if shown > 0:
        k = 112.0 / 240
        ease = 1 - (1 - shown) ** 4
        c.save()
        c.rectangle(x0 + 5 * CELL * scale + 4, 0, W, H)
        c.clip()
        c.translate((W - total) / 2 - (1 - ease) * 90, (H - 112) / 2)
        c.scale(k, k)
        LETTER_PATH.replay(CairoPen(c))
        c.set_source_rgba(*INK, ease * fade)
        c.fill()
        c.restore()
    return bytes(surface.get_data())


def sound():
    n = int(DURATION * RATE)
    out = np.zeros(n)

    def note(at, hz, length, gain, bright=0.25, attack=0.002):
        start, count = int(at * RATE), int(length * RATE)
        t = np.arange(min(count, n - start)) / RATE
        tone = np.sin(2 * np.pi * hz * t) + bright * np.sin(4 * np.pi * hz * t) * np.exp(-t * 14)
        out[start:start + len(t)] += gain * tone * np.exp(-t * 5.2 / length) * np.clip(t / attack, 0, 1)

    scale = [146.83, 164.81, 220.0, 246.94, 293.66, 329.63, 440.0]
    for i, at in enumerate(LAND.values()):
        note(at, scale[i % 7] * (1 if i < 7 else 2), 0.30, 0.16)
        note(at, 70, 0.10, 0.22, 0)
    for i, hz in enumerate((146.83, 293.66, 369.99, 440.0, 659.26)):
        note(LIGHT + i * 0.018, hz, 2.4, 0.17, 0.3, 0.01)
    note(LIGHT, 73.42, 1.6, 0.3, 0.1, 0.01)
    dry = out.copy()
    for delay, gain in ((0.031, 0.22), (0.067, 0.16), (0.113, 0.11), (0.171, 0.07)):
        d = int(delay * RATE)
        out[d:] += dry[:-d] * gain
    out *= np.clip((DURATION - np.arange(n) / RATE) / 0.5, 0, 1)
    return out / np.abs(out).max() * 0.6


def main():
    if sys.argv[1] == "stills":
        folder = Path(sys.argv[2])
        folder.mkdir(parents=True, exist_ok=True)
        for t in (0.95, 1.45, LIGHT + 0.12, SLIDE + 0.2, 3.9):
            cairo.ImageSurface.create_for_data(bytearray(frame(t)), cairo.FORMAT_ARGB32, W, H).write_to_png(str(folder / f"{t:.2f}.png"))
        return
    fps, target = int(sys.argv[1]), Path(sys.argv[2])
    with tempfile.TemporaryDirectory() as folder:
        wav = Path(folder) / "sound.wav"
        with wave.open(str(wav), "wb") as f:
            f.setnchannels(1)
            f.setsampwidth(2)
            f.setframerate(RATE)
            f.writeframes((sound() * 32767).astype("<i2").tobytes())
        made = Path(folder) / "movie.webm"
        encoder = subprocess.Popen(
            ["ffmpeg", "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "bgra", "-s", f"{W}x{H}", "-r", str(fps), "-i", "-", "-i", str(wav),
             "-vf", "scale=out_color_matrix=bt709:out_range=tv,format=yuv420p", "-c:v", "libvpx", "-b:v", "2M", "-crf", "10", "-deadline", "good", "-cpu-used", "3",
             "-g", str(fps * 2), "-c:a", "libopus", "-b:a", "128k", "-ac", "2", "-colorspace", "bt709", "-color_primaries", "bt709", "-color_trc", "bt709", str(made)],
            stdin=subprocess.PIPE)
        for i in range(round(DURATION * fps)):
            encoder.stdin.write(frame(i / fps))
        encoder.stdin.close()
        if encoder.wait():
            sys.exit("ffmpeg failed")
        target.write_bytes(made.read_bytes())


LETTER_PATH = DecomposingRecordingPen({})
parse_path(LETTERS, LETTER_PATH)

if __name__ == "__main__":
    main()
