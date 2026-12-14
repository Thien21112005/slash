"""Cyberspace backdrop shown while the camera is off, 360x640. Kept dark and low in
contrast so the sprites on top stay readable."""

from __future__ import annotations

import math
import random

from palette import CYAN, HAZARD, INK, INK_2, INK_3, MAGENTA, VIOLET
from pixel import Canvas, Sheet, dither, with_alpha

W, H = 360, 640
HORIZON = 430


def sky(f: Canvas) -> None:
    for y in range(HORIZON):
        t = y / HORIZON
        for x in range(W):
            color = INK
            if dither(x, y, max(0.0, (t - 0.35) * 1.3)):
                color = INK_2
            if dither(x, y, max(0.0, (t - 0.8) * 2.5)):
                color = INK_3
            f.set(x, y, color)


def data_stars(f: Canvas) -> None:
    rng = random.Random(90)
    for _ in range(260):
        x, y = rng.randrange(W), rng.randrange(HORIZON - 60)
        roll = rng.random()
        if roll < 0.06:
            f.set(x, y, CYAN[3])
            f.set(x + 1, y, CYAN[1])
        elif roll < 0.25:
            f.set(x, y, VIOLET[2])
        else:
            f.set(x, y, INK_3)
    # Falling binary columns, faint.
    for _ in range(9):
        x = rng.randrange(8, W - 8)
        y0 = rng.randrange(0, HORIZON - 160)
        for k in range(rng.randint(6, 14)):
            y = y0 + k * 6
            bit = rng.random() < 0.5
            color = CYAN[1] if k < 3 else with_alpha(CYAN[1], 140)
            if bit:
                f.rect(x, y, 1, 4, color)
            else:
                f.rect(x - 1, y, 3, 1, color)
                f.rect(x - 1, y + 3, 3, 1, color)
                f.set(x - 1, y + 1, color)
                f.set(x - 1, y + 2, color)
                f.set(x + 1, y + 1, color)
                f.set(x + 1, y + 2, color)


def sun(f: Canvas) -> None:
    cx, cy, r = W // 2, HORIZON - 18, 74
    for x, y, nx, ny in f.ellipse_points(cx, cy, r, r):
        if y >= HORIZON:
            continue
        v = (ny + 1) / 2  # 0 top .. 1 bottom
        # Synthwave stripes, wider toward the bottom.
        band = (HORIZON - y)
        if v > 0.45 and (band // 3) % max(2, int(9 - v * 8)) == 0:
            continue
        color = HAZARD[2] if v < 0.25 else HAZARD[1] if v < 0.5 else MAGENTA[1] if v < 0.75 else MAGENTA[0]
        if 0.2 < v < 0.3 and dither(x, y, (v - 0.2) * 10):
            color = HAZARD[1]
        if 0.45 < v < 0.55 and dither(x, y, (v - 0.45) * 10):
            color = MAGENTA[1]
        f.set(x, y, color)
    # Soft glow ring.
    for x, y, nx, ny in f.ellipse_points(cx, cy, r + 14, r + 14):
        d = math.hypot(nx, ny) * (r + 14)
        if r < d and y < HORIZON and dither(x, y, (1 - (d - r) / 14) * 0.45):
            if f.get(x, y) in (INK, INK_2, INK_3):
                f.set(x, y, MAGENTA[0])


def towers(f: Canvas) -> None:
    rng = random.Random(91)
    x = -4
    while x < W:
        w = rng.randint(14, 30)
        h = rng.randint(26, 92)
        if abs(x + w / 2 - W / 2) < 50:
            h = rng.randint(18, 40)
        top = HORIZON - h
        f.rect(x, top, w, h, INK_2)
        f.rect(x, top, 1, h, INK_3)
        for wy in range(top + 4, HORIZON - 3, 5):  # windows
            for wx in range(x + 3, x + w - 3, 4):
                roll = rng.random()
                if roll < 0.12:
                    f.set(wx, wy, CYAN[2])
                elif roll < 0.17:
                    f.set(wx, wy, MAGENTA[2])
        if rng.random() < 0.4:  # antenna
            ax = x + w // 2
            f.rect(ax, top - 8, 1, 8, INK_3)
            f.set(ax, top - 9, HAZARD[3])
        x += w + rng.randint(0, 6)


def floor(f: Canvas) -> None:
    for y in range(HORIZON, H):
        for x in range(W):
            f.set(x, y, INK if dither(x, y, (y - HORIZON) / (H - HORIZON) * 0.6) else INK_2)
    vx = W / 2
    # Horizontal lines, spaced out with distance.
    k = 0
    while True:
        y = HORIZON + int(2 + k * k * 0.9)
        if y >= H:
            break
        color = MAGENTA[0] if k < 6 else MAGENTA[1] if k < 14 else MAGENTA[2]
        for x in range(W):
            if k < 4 and not dither(x, y, 0.5 + k * 0.12):
                continue
            f.set(x, y, color)
        k += 1
    # Lines converging to the vanishing point.
    for i in range(-12, 13):
        x_bottom = vx + i * 46
        for y in range(HORIZON + 1, H):
            t = (y - HORIZON) / (H - HORIZON)
            x = vx + (x_bottom - vx) * t
            color = MAGENTA[0] if t < 0.3 else MAGENTA[1] if t < 0.7 else MAGENTA[2]
            if t < 0.12 and not dither(int(x), y, t * 8):
                continue
            f.set(x, y, color)
    f.rect(0, HORIZON, W, 1, MAGENTA[1])


def vignette(f: Canvas) -> None:
    for y in range(H):
        for x in range(W):
            dx = (x + 0.5 - W / 2) / (W / 2)
            dy = (y + 0.5 - H / 2) / (H / 2)
            d = math.sqrt(dx * dx * 0.9 + dy * dy * 0.7)
            if d > 0.78 and dither(x, y, min(1.0, (d - 0.78) * 2.2)):
                f.set(x, y, INK)


def build() -> list[Sheet]:
    f = Canvas(W, H)
    sky(f)
    data_stars(f)
    sun(f)
    towers(f)
    floor(f)
    vignette(f)
    sheet = Sheet("bg-cyberspace", W, H)
    sheet.add("idle", [f], 1000)
    return [sheet]
