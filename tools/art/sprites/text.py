"""Pixel lettering: score digits in two sizes, the 3-2-1-GO countdown, combo banners and a
shockwave ring. Glyphs are hand-authored bitmaps with two pixel strokes, filled with a
vertical color ramp, outlined, and given a drop shadow."""

from __future__ import annotations

import math

from palette import CYAN, HAZARD, INK, MAGENTA, SPARK, VIOLET, WHITE
from pixel import Canvas, Sheet, dither, with_alpha

# ---------------------------------------------------------------------------------------
# Glyph bitmaps
# ---------------------------------------------------------------------------------------

# 7x9 numerals and the few characters scores and the countdown need.
BIG = {
    "0": [".#####.", "##...##", "##..###", "##.####", "####.##", "###..##", "##...##", "##...##", ".#####."],
    "1": ["..##...", ".###...", "####...", "..##...", "..##...", "..##...", "..##...", "..##...", "######."],
    "2": [".#####.", "##...##", ".....##", "....##.", "..###..", ".##....", "##.....", "##.....", "#######"],
    "3": [".#####.", "##...##", ".....##", "..####.", ".....##", ".....##", ".....##", "##...##", ".#####."],
    "4": ["....##.", "...###.", "..####.", ".##.##.", "##..##.", "#######", "....##.", "....##.", "....##."],
    "5": ["#######", "##.....", "##.....", "######.", ".....##", ".....##", ".....##", "##...##", ".#####."],
    "6": [".#####.", "##...##", "##.....", "######.", "##...##", "##...##", "##...##", "##...##", ".#####."],
    "7": ["#######", ".....##", "....##.", "....##.", "...##..", "...##..", "..##...", "..##...", "..##..."],
    "8": [".#####.", "##...##", "##...##", ".#####.", "##...##", "##...##", "##...##", "##...##", ".#####."],
    "9": [".#####.", "##...##", "##...##", "##...##", ".######", ".....##", ".....##", "##...##", ".#####."],
    "+": [".......", ".......", "..##...", "..##...", "######.", "######.", "..##...", "..##...", "......."],
    "x": [".......", ".......", "##..##.", ".####..", "..##...", ".####..", "##..##.", ".......", "......."],
    "G": [".#####.", "##...##", "##.....", "##.....", "##..###", "##...##", "##...##", "##...##", ".#####."],
    "O": [".#####.", "##...##", "##...##", "##...##", "##...##", "##...##", "##...##", "##...##", ".#####."],
    "!": ["##", "##", "##", "##", "##", "##", "..", "##", "##"],
}

# 5x7 capitals for banners (drawn at twice the size).
SMALL = {
    "B": ["####.", "#...#", "#...#", "####.", "#...#", "#...#", "####."],
    "C": [".####", "#....", "#....", "#....", "#....", "#....", ".####"],
    "D": ["####.", "#...#", "#...#", "#...#", "#...#", "#...#", "####."],
    "E": ["#####", "#....", "#....", "####.", "#....", "#....", "#####"],
    "I": ["#####", "..#..", "..#..", "..#..", "..#..", "..#..", "#####"],
    "L": ["#....", "#....", "#....", "#....", "#....", "#....", "#####"],
    "M": ["#...#", "##.##", "#.#.#", "#.#.#", "#...#", "#...#", "#...#"],
    "O": [".###.", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."],
    "P": ["####.", "#...#", "#...#", "####.", "#....", "#....", "#...."],
    "R": ["####.", "#...#", "#...#", "####.", "#.#..", "#..#.", "#...#"],
    "S": [".####", "#....", "#....", ".###.", "....#", "....#", "####."],
    "T": ["#####", "..#..", "..#..", "..#..", "..#..", "..#..", "..#.."],
    "U": ["#...#", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."],
}

DIGIT_ORDER = "0123456789+x"

# Ramps, top to bottom, sampled per glyph row.
GOLD = [WHITE, SPARK[4], SPARK[4], SPARK[3], SPARK[3], SPARK[3], SPARK[2], SPARK[2], HAZARD[3]]
ICE = [WHITE, CYAN[4], CYAN[4], CYAN[3], CYAN[3], CYAN[3], CYAN[2], CYAN[2], VIOLET[3]]
PINK = [WHITE, MAGENTA[4], MAGENTA[4], MAGENTA[3], MAGENTA[3], MAGENTA[3], MAGENTA[2], MAGENTA[2], VIOLET[2]]
RED = [WHITE, HAZARD[4], HAZARD[4], HAZARD[3], HAZARD[3], HAZARD[3], HAZARD[2], HAZARD[2], HAZARD[1]]
SHADOW = with_alpha(INK, 170)


def text_mask(text: str, font: dict[str, list[str]], scale: int, gap: int = 1) -> tuple[set[tuple[int, int]], int, int]:
    """Pixels of [text] in [font] at an integer [scale], with the glyph rows they came from."""
    pixels = set()
    x = 0
    height = len(next(iter(font.values()))) * scale
    for ch in text:
        rows = font[ch]
        for j, row in enumerate(rows):
            for i, cell in enumerate(row):
                if cell == "#":
                    for sy in range(scale):
                        for sx in range(scale):
                            pixels.add((x + i * scale + sx, j * scale + sy))
        x += (len(rows[0]) + gap) * scale
    return pixels, x - gap * scale, height


def draw_text(canvas: Canvas, text: str, font, scale: int, ramp: list, ox: int, oy: int, shadow: bool = True,
              outline=INK) -> None:
    """Fills, outlines and shadows [text] with its top-left at (ox, oy)."""
    mask, _, height = text_mask(text, font, scale)
    layer = Canvas(canvas.width, canvas.height)
    for x, y in mask:
        level = y * len(ramp) / height
        index = int(level)
        if index + 1 < len(ramp) and dither(x, y, level - index):
            index += 1
        layer.set(ox + x, oy + y, ramp[min(index, len(ramp) - 1)])
    layer.outline(outline)
    if shadow:
        under = Canvas(canvas.width, canvas.height)
        for y in range(canvas.height):
            for x in range(canvas.width):
                if layer.opaque(x, y):
                    under.set(x + 1, y + 1, SHADOW)
        canvas.blit(under, 0, 0)
    canvas.blit(layer, 0, 0)


# ---------------------------------------------------------------------------------------
# Score digits: "digits" 12x14 (popups) and "digits-big" 20x24 (HUD), three colors each
# ---------------------------------------------------------------------------------------

DIGIT_SM = (12, 14)
DIGIT_LG = (20, 24)


def digit_sheet(name: str, size: tuple[int, int], scale: int) -> Sheet:
    w, h = size
    sheet = Sheet(name, w, h)
    for tag, ramp in (("gold", GOLD), ("ice", ICE), ("pink", PINK)):
        frames = []
        for ch in DIGIT_ORDER:
            f = Canvas(w, h)
            _, gw, gh = text_mask(ch, BIG, scale)
            draw_text(f, ch, BIG, scale, ramp, (w - 1 - gw) // 2, (h - 1 - gh) // 2)
            frames.append(f)
        sheet.add(tag, frames, 100)
    return sheet


# ---------------------------------------------------------------------------------------
# Countdown: "countdown" 96x96, tags 3, 2, 1, go; each pops in, holds, then breaks up
# ---------------------------------------------------------------------------------------

COUNT = 96


def glitch_rows(src: Canvas, seed: int, strength: int) -> Canvas:
    out = src.copy()
    rng_state = seed
    for y in range(src.height):
        rng_state = (rng_state * 1103515245 + 12345) & 0x7FFFFFFF
        if rng_state % 7 != 0:
            continue
        shift = (rng_state >> 8) % (2 * strength + 1) - strength
        row = [src.get(x, y) for x in range(src.width)]
        for x in range(src.width):
            out.px[x, y] = (0, 0, 0, 0)
        for x in range(src.width):
            if row[x][3]:
                out.set(x + shift, y, row[x])
    return out


def countdown_frames(text: str, ramp: list, scales: list[int], seed: int) -> list[Canvas]:
    frames = []
    for i, scale in enumerate(scales):
        f = Canvas(COUNT, COUNT)
        # Ring bursting out behind the number.
        r = 14 + i * 7
        if i < 5:
            f.ring(COUNT / 2, COUNT / 2, r, 2.5 if i < 2 else 1.5, with_alpha(ramp[1], 200 - i * 35))
        glyph = Canvas(COUNT, COUNT)
        _, gw, gh = text_mask(text, BIG, scale)
        if i == 0:  # first frame: a white flash silhouette
            draw_text(glyph, text, BIG, scale, [WHITE] * 9, (COUNT - gw) // 2, (COUNT - gh) // 2, shadow=False)
        else:
            draw_text(glyph, text, BIG, scale, ramp, (COUNT - gw) // 2, (COUNT - gh) // 2)
        if i >= 4:  # breaking up
            glyph = glitch_rows(glyph, seed + i, 3 + (i - 4) * 3)
            if i == 5:
                glyph = glyph.fade(0.55)
        f.blit(glyph, 0, 0)
        frames.append(f)
    return frames


def countdown() -> Sheet:
    sheet = Sheet("countdown", COUNT, COUNT)
    # Each tag lasts about one second: pop (big, then settle), hold, break up.
    durations = [60, 70, 120, 550, 110, 90]
    for k, (text, ramp) in enumerate((("3", ICE), ("2", ICE), ("1", ICE))):
        sheet.add(text, countdown_frames(text, ramp, [9, 8, 7, 7, 7, 7], seed=10 + k), durations)
    sheet.add("go", countdown_frames("GO!", PINK, [5, 5, 4, 4, 4, 4], seed=20), [60, 70, 120, 400, 110, 90])
    return sheet


# ---------------------------------------------------------------------------------------
# Banners: "banners" 128x32, one tag per word, 5 frames: flash, split, settle, shine x2
# ---------------------------------------------------------------------------------------

BANNER_W, BANNER_H = 128, 32
WORDS = [("double", "DOUBLE", ICE), ("triple", "TRIPLE", PINK), ("multi", "MULTI", GOLD),
         ("combo", "COMBO", GOLD), ("miss", "MISS", RED)]


def banner_frames(word: str, ramp: list) -> list[Canvas]:
    _, gw, gh = text_mask(word, SMALL, 2)
    ox, oy = (BANNER_W - gw) // 2, (BANNER_H - gh) // 2
    frames = []
    for i in range(5):
        f = Canvas(BANNER_W, BANNER_H)
        if i == 0:
            draw_text(f, word, SMALL, 2, [WHITE] * 9, ox, oy, shadow=False)
        elif i == 1:  # chromatic split
            draw_text(f, word, SMALL, 2, [with_alpha(MAGENTA[3], 200)] * 9, ox - 2, oy, shadow=False, outline=with_alpha(INK, 0))
            draw_text(f, word, SMALL, 2, [with_alpha(CYAN[3], 200)] * 9, ox + 2, oy, shadow=False, outline=with_alpha(INK, 0))
            draw_text(f, word, SMALL, 2, ramp, ox, oy)
        else:
            draw_text(f, word, SMALL, 2, ramp, ox, oy)
            if i >= 3:  # a diagonal shine sweeping across
                at = ox + (gw * (i - 3 + 0.5)) / 2
                for y in range(BANNER_H):
                    for x in range(BANNER_W):
                        if abs((x - at) + (y - BANNER_H / 2) * 0.6) < 2 and f.get(x, y)[3] == 255 and f.get(x, y)[:3] != INK[:3]:
                            f.set(x, y, WHITE)
        frames.append(f)
    return frames


def banners() -> Sheet:
    sheet = Sheet("banners", BANNER_W, BANNER_H)
    for tag, word, ramp in WORDS:
        sheet.add(tag, banner_frames(word, ramp), [50, 60, 120, 70, 70])
    return sheet


# ---------------------------------------------------------------------------------------
# Shockwave: "shockwave" 64x64, an expanding, thinning ring
# ---------------------------------------------------------------------------------------

WAVE = 64


def shockwave() -> Sheet:
    sheet = Sheet("shockwave", WAVE, WAVE)
    frames = []
    colors = [WHITE, WHITE, CYAN[4], CYAN[3], VIOLET[3], VIOLET[2]]
    for i in range(6):
        f = Canvas(WAVE, WAVE)
        r = 6 + i * 5
        thick = 4.0 - i * 0.55
        c = WAVE / 2
        for x, y, nx, ny in f.ellipse_points(c, c, r, r):
            d = math.hypot(nx, ny) * r
            if d < r - thick:
                continue
            if i >= 3 and not dither(x, y, 1.0 - (i - 2) * 0.2):
                continue
            f.set(x, y, colors[i])
        # Inner faint fill on the first frames.
        if i < 2:
            for x, y, _, _ in f.ellipse_points(c, c, r - thick, r - thick):
                if dither(x, y, 0.25):
                    f.set(x, y, with_alpha(CYAN[4], 140))
        frames.append(f)
    sheet.add("ring", frames, [30, 40, 40, 50, 60, 70])
    return sheet


def build() -> list[Sheet]:
    return [digit_sheet("digits", DIGIT_SM, 1), digit_sheet("digits-big", DIGIT_LG, 2), countdown(), banners(), shockwave()]
