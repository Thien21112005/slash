"""Effects: bomb explosion, slash impact crescent, spark burst, hand cursor."""

from __future__ import annotations

import math
import random

from palette import CYAN, GREY, GREY_LIGHT, HAZARD, INK, MAGENTA, SPARK, STEEL, WHITE
from pixel import Canvas, Sheet, dither, with_alpha
from sprites.entities import Debris

# ---------------------------------------------------------------------------------------
# Explosion, 64x64
# ---------------------------------------------------------------------------------------

BOOM = 64
FIRE = [WHITE, SPARK[4], SPARK[3], HAZARD[4], HAZARD[3], HAZARD[2], HAZARD[1]]


def explosion() -> Sheet:
    cx, cy = 32, 32
    radii = [6, 11, 16, 20, 23, 25, 26, 27, 27, 27]
    heat = [0.0, 0.0, 0.5, 1.2, 2.0, 3.0, 4.0, 5.0, 6.0, 7.0]  # shifts colors toward smoke
    rng = random.Random(41)
    puffs = [(rng.uniform(0, math.tau), rng.uniform(0.45, 0.95), rng.uniform(3.5, 6.5)) for _ in range(11)]
    embers = Debris(42, cx, cy, 34, [SPARK[4], SPARK[3], HAZARD[3], WHITE], (1.6, 3.4), gravity=0.08)
    glitch = random.Random(43)
    sheet = Sheet("explosion", BOOM, BOOM)
    frames = []
    for i, base_r in enumerate(radii):
        f = Canvas(BOOM, BOOM)
        smoke_amount = max(0.0, (i - 3) / 6)
        # Smoke puffs, behind the fire, growing and fading.
        if i >= 3:
            for angle, dist, size in puffs:
                px = cx + math.cos(angle) * base_r * dist
                py = cy + math.sin(angle) * base_r * dist - (i - 3) * 0.8
                r = size + (i - 3) * 0.7
                fade = 1 - max(0.0, (i - 6) / 4)
                for x, y, nx, ny in f.ellipse_points(px, py, r, r):
                    shade = STEEL[3] if nx + ny < -0.3 else STEEL[2] if nx + ny < 0.4 else STEEL[1]
                    if fade >= 1 or dither(x, y, fade):
                        f.set(x, y, shade)
        # Fire ball with a wobbly edge.
        fire_r = base_r * (1 - smoke_amount * 0.75)
        if fire_r > 1:
            for y in range(BOOM):
                for x in range(BOOM):
                    dx, dy = x + 0.5 - cx, y + 0.5 - cy
                    angle = math.atan2(dy, dx)
                    edge = fire_r * (1 + 0.13 * math.sin(5 * angle + i) + 0.08 * math.sin(9 * angle - 2 * i))
                    d = math.hypot(dx, dy) / edge
                    if d > 1:
                        continue
                    level = d * 4.2 + heat[i]
                    index = int(level)
                    if dither(x, y, level - index):
                        index += 1
                    if index >= len(FIRE):
                        if smoke_amount > 0 and dither(x, y, 0.5):
                            f.set(x, y, STEEL[2])
                        continue
                    f.set(x, y, FIRE[index])
        # Shock ring.
        if 1 <= i <= 5:
            ring_color = [WHITE, WHITE, CYAN[4], CYAN[3], MAGENTA[3]][i - 1]
            f.ring(cx, cy, 9 + i * 4.5, 1.2 if i < 4 else 0.8, ring_color)
        embers.draw(f, i, 10)
        # Corruption glitch lines.
        if 3 <= i <= 8:
            for _ in range(3):
                gy = glitch.randint(cy - base_r, cy + base_r)
                gx = glitch.randint(cx - base_r, cx + base_r - 6)
                length = glitch.randint(3, 8)
                color = glitch.choice([MAGENTA[3], CYAN[3], MAGENTA[4]])
                for k in range(length):
                    f.set(gx + k, gy, color)
        frames.append(f)
    sheet.add("boom", frames, [40, 40, 50, 50, 60, 60, 70, 70, 80, 90])
    return sheet


# ---------------------------------------------------------------------------------------
# Slash impact: a crescent swept left to right, 48x48 (the game rotates it to the slash)
# ---------------------------------------------------------------------------------------

SLASH = 48


def crescent(f: Canvas, reveal: tuple[float, float], thickness: float, broken: float, seed: int) -> None:
    cx, cy, radius = 24, 49, 30
    start, end = math.radians(212), math.radians(328)
    rng = random.Random(seed)
    for y in range(SLASH):
        for x in range(SLASH):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            angle = math.atan2(dy, dx) % math.tau
            if not start <= angle <= end:
                continue
            s = (angle - start) / (end - start)
            if not reveal[0] <= s <= reveal[1]:
                continue
            width = thickness * math.sin(math.pi * s) ** 0.8
            depth = radius - math.hypot(dx, dy)  # 0 at the outer edge, grows inward
            if depth < 0 or depth > width:
                continue
            if broken > 0 and rng.random() < broken:
                continue
            k = depth / max(width, 0.01)
            color = WHITE if k < 0.35 else CYAN[4] if k < 0.6 else CYAN[3] if k < 0.82 else MAGENTA[3]
            f.set(x, y, color)


def slash_hit() -> Sheet:
    steps = [((0.0, 0.55), 3.0, 0.0), ((0.0, 1.0), 6.0, 0.0), ((0.05, 1.0), 5.0, 0.0),
             ((0.2, 1.0), 3.5, 0.1), ((0.4, 1.0), 2.5, 0.35), ((0.6, 1.0), 1.6, 0.6)]
    frames = []
    for i, (reveal, thickness, broken) in enumerate(steps):
        f = Canvas(SLASH, SLASH)
        crescent(f, reveal, thickness, broken, 50 + i)
        if 1 <= i <= 3:  # sparks thrown along the cut
            rng = random.Random(60 + i)
            for _ in range(6 - i):
                a = math.radians(rng.uniform(220, 320))
                r = 30 + rng.uniform(1, 4) + i * 1.5
                f.set(24 + math.cos(a) * r, 49 + math.sin(a) * r, rng.choice([WHITE, CYAN[4], SPARK[4]]))
        frames.append(f)
    sheet = Sheet("slash-hit", SLASH, SLASH)
    sheet.add("hit", frames, [30, 40, 40, 50, 50, 60])
    return sheet


# ---------------------------------------------------------------------------------------
# Spark burst, 16x16
# ---------------------------------------------------------------------------------------

SPARK_SIZE = 16


def spark() -> Sheet:
    c = 7.5
    plans = [  # (inner, outer, diagonal inner, diagonal outer, color, diagonal color)
        (0, 2, 0, 0, WHITE, WHITE),
        (0, 4, 0, 2, SPARK[4], SPARK[3]),
        (1, 6, 1, 4, SPARK[3], SPARK[3]),
        (3, 7, 3, 5, SPARK[3], HAZARD[3]),
        (5, 7, 4, 5, HAZARD[3], HAZARD[2]),
        (6, 7, 5, 5, HAZARD[2], HAZARD[1]),
    ]
    frames = []
    for i, (r0, r1, d0, d1, color, dcolor) in enumerate(plans):
        f = Canvas(SPARK_SIZE, SPARK_SIZE)
        for r in range(r0, r1 + 1):
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                f.set(c + dx * r, c + dy * r, WHITE if r <= 1 and i < 2 else color)
        if d1:
            for r in range(max(d0, 1), d1 + 1):
                for dx, dy in ((1, 1), (-1, 1), (1, -1), (-1, -1)):
                    if i < 4 or r == d1:
                        f.set(c + dx * r * 0.75, c + dy * r * 0.75, dcolor)
        if i == 0:
            f.set(c, c, WHITE)
        frames.append(f)
    sheet = Sheet("spark", SPARK_SIZE, SPARK_SIZE)
    sheet.add("burst", frames, [30, 40, 40, 50, 50, 60])
    return sheet


# ---------------------------------------------------------------------------------------
# Hand cursor, 16x16: corner brackets that breathe, solid or dashed
# ---------------------------------------------------------------------------------------

CURSOR = 16


def cursor_frame(offset: int, main, corner, center, arm: int, dashed: bool) -> Canvas:
    f = Canvas(CURSOR, CURSOR)
    for sx in (-1, 1):
        for sy in (-1, 1):
            x0 = 7 + (offset if sx > 0 else -offset) + (1 if sx > 0 else 0)
            y0 = 7 + (offset if sy > 0 else -offset) + (1 if sy > 0 else 0)
            for k in range(arm + 1):
                if dashed and k == 1:
                    continue
                f.set(x0 - sx * k, y0, main)
                f.set(x0, y0 - sy * k, main)
            f.set(x0, y0, corner)
    f.rect(7, 7, 2, 2, center)
    f.outline(with_alpha(INK, 200))
    return f


def cursor() -> Sheet:
    sheet = Sheet("cursor", CURSOR, CURSOR)
    sheet.add("track", [cursor_frame(o, CYAN[3], WHITE, WHITE, 2, False) for o in (4, 5, 6, 5)], 90)
    sheet.add("weak", [cursor_frame(o, GREY, GREY_LIGHT, GREY_LIGHT, 2, True) for o in (5, 5, 6, 6)], 140)
    return sheet


def build() -> list[Sheet]:
    return [explosion(), slash_hit(), spark(), cursor()]
