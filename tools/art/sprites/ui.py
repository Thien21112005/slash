"""Interface art: hearts, icons and the SLASH.exe logo."""

from __future__ import annotations

import math
import random
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

from palette import CYAN, GREY, GREY_LIGHT, HAZARD, INK, INK_2, INK_3, MAGENTA, VIOLET, WHITE
from pixel import Canvas, Sheet, dither

FONT = Path(__file__).resolve().parents[3] / "app" / "src" / "main" / "assets" / "fonts" / "VT323-Regular.ttf"

# ---------------------------------------------------------------------------------------
# Heart, 17x16
# ---------------------------------------------------------------------------------------

HEART_W, HEART_H = 17, 16


def heart_mask(width: float) -> set[tuple[int, int]]:
    """Pixels inside the classic heart curve (x^2 + y^2 - 1)^3 - x^2 y^3 <= 0, centered."""
    cells = set()
    s = width / 2.3
    for y in range(HEART_H):
        for x in range(HEART_W):
            u = (x + 0.5 - HEART_W / 2) / s
            v = -(y + 0.5 - HEART_H / 2 + 0.6) / s
            if (u * u + v * v - 1) ** 3 - u * u * v ** 3 <= 0:
                cells.add((x, y))
    return cells


def heart(width: float, glow: bool = False) -> Canvas:
    f = Canvas(HEART_W, HEART_H)
    cells = heart_mask(width)
    xs = [x for x, _ in cells]
    ys = [y for _, y in cells]
    x0, x1, y0, y1 = min(xs), max(xs), min(ys), max(ys)
    for x, y in cells:
        u = (x - x0) / max(1, x1 - x0)
        v = (y - y0) / max(1, y1 - y0)
        light = 1 - (u * 0.5 + v * 0.7)
        color = MAGENTA[4] if light > 0.72 else MAGENTA[3] if light > 0.32 else MAGENTA[2]
        if 0.32 < light <= 0.42 and dither(x, y, 0.5):
            color = MAGENTA[2]
        f.set(x, y, color)
    f.set(x0 + 2, y0 + 1, WHITE)
    f.set(x0 + 1, y0 + 2, WHITE)
    f.outline(INK)
    if glow:
        for x in range(HEART_W):
            for y in range(HEART_H):
                if not f.opaque(x, y) and any(f.get(x + dx, y + dy) == INK for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                    if dither(x, y, 0.5):
                        f.set(x, y, MAGENTA[1])
    return f


def heart_break(base: Canvas) -> list[Canvas]:
    cx = HEART_W // 2
    left, right = Canvas(HEART_W, HEART_H), Canvas(HEART_W, HEART_H)
    zig = [0, 1, 0, -1, 0, 1, 0, -1, 0, 1, 0, -1, 0, 1, 0, 0]
    for y in range(HEART_H):
        for x in range(HEART_W):
            c = base.get(x, y)
            if c[3]:
                (left if x < cx + zig[y] else right).set(x, y, c)
    frames = []
    for i in range(5):
        f = Canvas(HEART_W, HEART_H)
        if i == 0:
            f.blit(base, 0, 0)
            for y in range(2, HEART_H - 2):
                f.set(cx + zig[y], y, INK)
        else:
            d = i
            fade = 1 - (i - 1) / 4
            f.blit(left.rotated(4 * i).shifted(-d, i).fade(fade), 0, 0)
            f.blit(right.rotated(-4 * i).shifted(d, i + 1).fade(fade), 0, 0)
            rng = random.Random(70 + i)
            for _ in range(4):
                f.set(cx + rng.randint(-2, 2), 5 + rng.randint(0, 6) + i, MAGENTA[3])
        frames.append(f)
    return frames


def empty_heart() -> Canvas:
    f = Canvas(HEART_W, HEART_H)
    for x, y in heart_mask(13):
        f.set(x, y, INK_3 if (x + y) % 2 else INK_2)
    f.outline(GREY)
    return f


def hearts() -> Sheet:
    sheet = Sheet("heart", HEART_W, HEART_H)
    normal = heart(13)
    sheet.add("full", [heart(14, glow=True), normal, heart(12.5), normal], [110, 120, 140, 500])
    sheet.add("break", heart_break(normal), [60, 70, 80, 90, 100])
    sheet.add("empty", [empty_heart()], 1000)
    return sheet


# ---------------------------------------------------------------------------------------
# Icons, 16x16
# ---------------------------------------------------------------------------------------

ICON = 16


def icon_camera(off: bool) -> Canvas:
    f = Canvas(ICON, ICON)
    body, light, dark, lens = (GREY, GREY_LIGHT, INK_3, INK_2) if off else (CYAN[2], CYAN[3], CYAN[1], INK_2)
    f.rect(5, 3, 5, 2, dark)
    f.rect(2, 5, 12, 8, body)
    f.rect(2, 5, 12, 1, light)
    f.rect(2, 12, 12, 1, dark)
    f.ellipse(8, 9, 3.2, 3.2, lens)
    f.ring(8, 9, 3.2, 1.0, dark if off else CYAN[4])
    f.set(7, 8, WHITE if not off else GREY_LIGHT)
    f.set(12, 6, HAZARD[3] if not off else GREY)
    f.outline(INK)
    if off:
        for k in range(1, 15):
            f.set(k, k, HAZARD[3])
            f.set(k + 1, k, INK)
    return f


def icon_switch() -> Canvas:
    f = Canvas(ICON, ICON)
    for x, y, nx, ny in f.ellipse_points(8, 8, 6, 6):
        if nx * nx + ny * ny > 0.55 and not (abs(ny) < 0.35):
            f.set(x, y, CYAN[3] if ny < 0 else CYAN[2])
    # Arrow heads: top-right points down, bottom-left points up.
    for dx, dy in ((0, 0), (1, 0), (2, 0), (1, 1)):
        f.set(12 + dx, 7 + dy, CYAN[4])
    for dx, dy in ((0, 0), (1, 0), (2, 0), (1, -1)):
        f.set(1 + dx, 8 + dy, CYAN[3])
    f.outline(INK)
    return f


def icon_pause() -> Canvas:
    f = Canvas(ICON, ICON)
    for x0 in (4, 9):
        f.rect(x0, 3, 3, 10, CYAN[3])
        f.rect(x0, 3, 1, 10, CYAN[4])
    f.outline(INK)
    return f


def icon_play() -> Canvas:
    f = Canvas(ICON, ICON)
    for y in range(3, 13):
        half = min(y - 3, 12 - y)  # 0 at the tips, 4 in the middle rows
        for x in range(5, 6 + half * 2):
            f.set(x, y, CYAN[4] if y < 7 else CYAN[3])
    f.outline(INK)
    return f


def icons() -> Sheet:
    sheet = Sheet("icons", ICON, ICON)
    sheet.add("camera-on", [icon_camera(False)], 1000)
    sheet.add("camera-off", [icon_camera(True)], 1000)
    sheet.add("switch", [icon_switch()], 1000)
    sheet.add("pause", [icon_pause()], 1000)
    sheet.add("play", [icon_play()], 1000)
    return sheet


# ---------------------------------------------------------------------------------------
# Logo, 192x48: VT323 lettering with gradient, outline, shadow, shine and glitch frames
# ---------------------------------------------------------------------------------------

LOGO_W, LOGO_H = 192, 48


def logo_base() -> Canvas:
    font = ImageFont.truetype(str(FONT), 50)
    mask = Image.new("1", (LOGO_W, LOGO_H), 0)
    draw = ImageDraw.Draw(mask)
    draw.fontmode = "1"
    text = "SLASH.exe"
    width = draw.textlength(text, font=font)
    left = int((LOGO_W - width) / 2)
    draw.text((left, -4), text, font=font, fill=1)
    split = left + draw.textlength("SLASH", font=font)
    px = mask.load()
    cells = [(x, y) for y in range(LOGO_H) for x in range(LOGO_W) if px[x, y]]
    top = min(y for _, y in cells)
    bottom = max(y for _, y in cells)

    letters = Canvas(LOGO_W, LOGO_H)
    for x, y in cells:
        v = (y - top) / max(1, bottom - top)
        ramp = CYAN if x < split else MAGENTA
        color = ramp[4] if v < 0.2 else ramp[3] if v < 0.62 else ramp[2]
        if (y - top) % 4 == 3:  # scanline
            color = ramp[2] if v < 0.62 else ramp[1]
        letters.set(x, y, color)
    letters.outline(INK, diagonal=True)
    shadow = letters.recolor(VIOLET[1])
    out = Canvas(LOGO_W, LOGO_H)
    out.blit(shadow, 2, 3)
    out.blit(letters, 0, 0)
    return out


def shine(base: Canvas, at: int) -> Canvas:
    f = base.copy()
    for y in range(LOGO_H):
        for x in range(LOGO_W):
            c = f.get(x, y)
            if c[3] and c not in (INK, VIOLET[1]) and 0 <= (x + y * 0.6) - at < 5:
                f.set(x, y, WHITE)
    return f


def glitch(base: Canvas, seed: int, strength: int) -> Canvas:
    rng = random.Random(seed)
    f = base.copy()
    for _ in range(strength):
        y0 = rng.randint(4, LOGO_H - 8)
        h = rng.randint(1, 4)
        shift = rng.choice([-4, -3, 3, 4, 6])
        for y in range(y0, y0 + h):
            row = [base.get(x, y) for x in range(LOGO_W)]
            for x in range(LOGO_W):
                f.px[x, y] = (0, 0, 0, 0)
            for x in range(LOGO_W):
                if row[x][3]:
                    f.set(x + shift, y, row[x])
                    if rng.random() < 0.08:
                        f.set(x + shift - 1, y, MAGENTA[3])
                    elif rng.random() < 0.08:
                        f.set(x + shift + 1, y, CYAN[3])
    return f


def logo() -> Sheet:
    base = logo_base()
    frames = [base, shine(base, 30), shine(base, 90), shine(base, 150), glitch(base, 80, 4), glitch(base, 81, 1)]
    sheet = Sheet("logo", LOGO_W, LOGO_H)
    sheet.add("glitch", frames, [900, 50, 50, 50, 70, 120])
    return sheet


def build() -> list[Sheet]:
    return [hearts(), icons(), logo()]
