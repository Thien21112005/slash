"""Targets and hazards: byte bug, data core, corrupted bomb."""

from __future__ import annotations

import math
import random

from palette import CYAN, GREY, HAZARD, INK, INK_2, MAGENTA, SPARK, STEEL, TEXT, VIOLET, WHITE
from pixel import Canvas, Sheet, dither, with_alpha

# ---------------------------------------------------------------------------------------
# Shared destroy helpers
# ---------------------------------------------------------------------------------------


def split_halves(source: Canvas, cx: float, cy: float, nx: float, ny: float) -> tuple[Canvas, Canvas]:
    """Splits a sprite along the line through (cx, cy) whose normal is (nx, ny)."""
    a, b = Canvas(source.width, source.height), Canvas(source.width, source.height)
    for y in range(source.height):
        for x in range(source.width):
            c = source.get(x, y)
            if c[3]:
                side = (x + 0.5 - cx) * nx + (y + 0.5 - cy) * ny
                (a if side < 0 else b).set(x, y, c)
    return a, b


class Debris:
    """Deterministic pixel fragments flying out from a point."""

    def __init__(self, seed: int, cx: float, cy: float, count: int, colors, speed: tuple[float, float],
                 sizes=(1, 2), gravity: float = 0.0):
        rng = random.Random(seed)
        self.items = []
        for _ in range(count):
            angle = rng.uniform(0, math.tau)
            v = rng.uniform(*speed)
            self.items.append((cx, cy, math.cos(angle) * v, math.sin(angle) * v - gravity * 2,
                               rng.choice(colors), rng.choice(sizes), rng.uniform(0.55, 1.0)))
        self.gravity = gravity

    def draw(self, canvas: Canvas, t: int, frames: int) -> None:
        for x, y, vx, vy, color, size, life in self.items:
            age = t / frames
            if age > life:
                continue
            px = x + vx * t
            py = y + vy * t + self.gravity * t * t
            fade = 1 - age / life
            if fade < 0.35 and not dither(int(px), int(py), fade * 2.5):
                continue
            canvas.rect(int(px), int(py), size, size, color)


def hit_frames(base: Canvas) -> list[Canvas]:
    return [base.recolor(WHITE), base.recolor(MAGENTA[4])]


# ---------------------------------------------------------------------------------------
# Byte bug: a beetle-shaped virus with a circuit shell, 32x32
# ---------------------------------------------------------------------------------------

BUG = 32


def bug_frame(t: int, frames: int = 6) -> Canvas:
    phase = t / frames * math.tau
    bob = round(math.sin(phase) * 1.0)
    cx, cy = 16, 18 + bob

    wings = Canvas(BUG, BUG)
    spread = round((math.sin(phase * 2) + 1) * 1.0)  # 0..2, flaps twice per cycle
    for side in (-1, 1):
        wx = cx + side * (6 + spread)
        wy = cy - 5 - spread
        for x, y, nx, ny in wings.ellipse_points(wx, wy, 4.5 + spread * 0.5, 3.0 - spread * 0.3):
            edge = nx * nx + ny * ny > 0.6
            wings.set(x, y, with_alpha(CYAN[4] if edge else CYAN[3], 170 if edge else 90))
        wings.line(cx + side * 3, cy - 4, wx + side * 3, wy - 1, with_alpha(CYAN[4], 200))

    body = Canvas(BUG, BUG)
    # Legs: three per side, tripod gait.
    for i, ly in enumerate((cy - 2, cy + 2, cy + 6)):
        for side in (-1, 1):
            lift = 1 if (i + (side > 0) + t) % 2 == 0 else -1
            hip_x = cx + side * 7
            knee_x, knee_y = cx + side * 10, ly - 1 + lift
            foot_x, foot_y = cx + side * 12, ly + 2 + lift
            body.line(hip_x, ly, knee_x, knee_y, VIOLET[2])
            body.line(knee_x, knee_y, foot_x, foot_y, VIOLET[1])
            body.set(foot_x, foot_y, CYAN[2])
    # Shell.
    body.shaded_ellipse(cx, cy + 1, 8.5, 8.0, [VIOLET[0], VIOLET[1], VIOLET[2], VIOLET[3]], rim=VIOLET[0])
    for y in range(cy - 6, cy + 9):
        body.set(cx, y, INK_2)  # elytra seam
    # Circuit traces glowing on the shell; brightness pulses.
    glow = CYAN[3] if t % 3 else CYAN[4]
    dim = CYAN[2]
    for side in (-1, 1):
        x0 = cx + side * 2
        body.line(x0, cy - 3, x0 + side * 3, cy - 3, dim)
        body.line(x0 + side * 3, cy - 3, x0 + side * 3, cy + 2, dim)
        body.line(x0 + side * 3, cy + 2, x0 + side * 5, cy + 4, dim)
        body.set(x0 + side * 5, cy + 4, glow)
        body.set(x0 + side * 1, cy + 5, glow if (t + (side > 0)) % 2 else dim)
        body.set(x0 + side * 1, cy + 6, dim)
    # Head.
    body.shaded_ellipse(cx, cy - 8, 5.0, 3.6, [STEEL[0], STEEL[1], STEEL[2], STEEL[3]])
    blink = t == 4
    for side in (-1, 1):
        ex = cx + side * 2 - (1 if side < 0 else 0)
        if blink:
            body.rect(ex, cy - 8, 2, 1, MAGENTA[2])
        else:
            body.rect(ex, cy - 9, 2, 2, MAGENTA[3])
            body.set(ex + (0 if side < 0 else 1), cy - 9, MAGENTA[4])
    # Mandibles.
    body.set(cx - 2, cy - 5, STEEL[3])
    body.set(cx + 1, cy - 5, STEEL[3])
    # Antennae swaying, glowing tips.
    sway = round(math.sin(phase + 1.2) * 1.2)
    for side in (-1, 1):
        bx = cx + side * 2 - (1 if side < 0 else 0)
        mx, my = bx + side * 2, cy - 13
        tx, ty = bx + side * 4 + sway, cy - 16
        body.line(bx, cy - 11, mx, my, STEEL[2])
        body.line(mx, my, tx, ty, STEEL[2])
        body.set(tx, ty, CYAN[4])
        body.set(tx, ty - 1, CYAN[3] if t % 2 else with_alpha(CYAN[3], 120))
    body.outline(INK)

    out = Canvas(BUG, BUG)
    out.blit(wings, 0, 0)
    out.blit(body, 0, 0)
    return out


def bug_destroy(base: Canvas) -> list[Canvas]:
    frames = []
    cx, cy = 16, 18
    nx, ny = 0.7071, -0.7071  # split along the "/" diagonal
    a, b = split_halves(base, cx, cy, nx, ny)
    debris = Debris(11, cx, cy, 26, [CYAN[3], CYAN[4], MAGENTA[3], VIOLET[3], WHITE], (0.9, 2.2), gravity=0.05)
    bits = Debris(12, cx, cy, 10, [CYAN[4], SPARK[3]], (0.5, 1.2), sizes=(1,))
    frames.append(base.recolor(WHITE))
    for i in range(1, 8):
        f = Canvas(BUG, BUG)
        d = i * 1.6
        if i < 6:
            fade = 1.0 if i < 3 else 1.0 - (i - 2) / 4
            ha, hb = a.shifted(round(-nx * d), round(-ny * d)), b.shifted(round(nx * d), round(ny * d) + i // 2)
            if i >= 3:
                ha, hb = ha.fade(fade), hb.fade(fade)
            f.blit(ha, 0, 0)
            f.blit(hb, 0, 0)
            if i <= 2:  # bright cut line
                for k in range(-12, 13):
                    f.set(cx + k * 0.7071, cy + k * 0.7071, WHITE if i == 1 else CYAN[4])
        debris.draw(f, i, 8)
        bits.draw(f, i, 8)
        frames.append(f)
    return frames


def byte_bug() -> Sheet:
    sheet = Sheet("byte-bug", BUG, BUG)
    fly = [bug_frame(t) for t in range(6)]
    sheet.add("fly", fly, 90)
    sheet.add("hit", hit_frames(fly[0]), 50)
    sheet.add("destroy", bug_destroy(fly[0]), [40, 50, 60, 60, 70, 70, 80, 80])
    return sheet


# ---------------------------------------------------------------------------------------
# Data core: a faceted crystal with orbiting data bits, 48x48
# ---------------------------------------------------------------------------------------

CORE = 48


def hexagon(cx: float, cy: float, r: float, rotation: float = 0.0):
    return [(cx + r * math.cos(rotation + math.pi / 6 + k * math.pi / 3),
             cy + r * math.sin(rotation + math.pi / 6 + k * math.pi / 3)) for k in range(6)]


def inside_triangle(px, py, a, b, c) -> bool:
    def cross(o, p, q):
        return (p[0] - o[0]) * (q[1] - o[1]) - (p[1] - o[1]) * (q[0] - o[0])
    d1, d2, d3 = cross(a, b, (px, py)), cross(b, c, (px, py)), cross(c, a, (px, py))
    return not ((d1 < 0 or d2 < 0 or d3 < 0) and (d1 > 0 or d2 > 0 or d3 > 0))


def crystal(canvas: Canvas, cx: float, cy: float, r: float, t: int, frames: int) -> None:
    pts = hexagon(cx, cy - 1, r)
    pts = [(x, cy - 1 + (y - (cy - 1)) * 1.25) for x, y in pts]  # taller than wide
    shades = [SPARK[1], SPARK[2], SPARK[3], SPARK[4], SPARK[3], SPARK[1]]
    shimmer = t % frames
    for k in range(6):
        a, b = pts[k], pts[(k + 1) % 6]
        color = shades[(k + 6) % 6]
        for y in range(int(cy - r * 1.4), int(cy + r * 1.4) + 1):
            for x in range(int(cx - r - 1), int(cx + r + 2)):
                if inside_triangle(x + 0.5, y + 0.5, (cx, cy - 1), a, b):
                    c = color
                    if k == (shimmer % 6) and dither(x, y, 0.5):
                        c = SPARK[4]
                    canvas.set(x, y, c)
    for k in range(6):  # facet edges
        canvas.line(cx, cy - 1, pts[k][0], pts[k][1], SPARK[0] if k in (2, 3, 4) else SPARK[2])
    # Inner core: a glowing diamond.
    pulse = 1 + (1 if math.sin(t / frames * math.tau) > 0 else 0)
    size = 3 + pulse
    for y in range(-size, size + 1):
        w = size - abs(y)
        for x in range(-w, w + 1):
            c = CYAN[4] if abs(x) + abs(y) < size - 1 else CYAN[3]
            canvas.set(cx + x, cy - 1 + y, c)
    canvas.set(cx - 1, cy - 2, WHITE)


def core_frame(t: int, frames: int = 8) -> Canvas:
    cx, cy = 24, 24
    bob = round(math.sin(t / frames * math.tau) * 1.0)
    back, front = Canvas(CORE, CORE), Canvas(CORE, CORE)
    # Aura.
    for x, y, nx, ny in back.ellipse_points(cx, cy + bob, 17, 19):
        d = nx * nx + ny * ny
        if d > 0.45 and dither(x, y, (1 - d) * 0.6):
            back.set(x, y, with_alpha(SPARK[3], 70))
    # Orbiting bits on a tilted ellipse.
    for k in range(10):
        angle = (k / 10 + t / frames / 5) * math.tau
        ox = cx + math.cos(angle) * 20
        oy = cy + bob + math.sin(angle) * 6 - math.cos(angle) * 3
        behind = math.sin(angle) < 0
        color = (CYAN[2] if behind else CYAN[4]) if k % 3 else (MAGENTA[2] if behind else MAGENTA[3])
        target = back if behind else front
        size = 1 if behind else 2
        target.rect(int(ox), int(oy), size, size, color)
    body = Canvas(CORE, CORE)
    crystal(body, cx, cy + bob, 11, t, frames)
    body.outline(INK)
    out = Canvas(CORE, CORE)
    out.blit(back, 0, 0)
    out.blit(body, 0, 0)
    out.blit(front, 0, 0)
    return out


def core_destroy(base: Canvas) -> list[Canvas]:
    cx, cy = 24, 23
    rng = random.Random(21)
    # Cut the crystal into wedge shards that fly outward and spin.
    shards = []
    for k in range(7):
        a0 = k / 7 * math.tau
        a1 = (k + 1) / 7 * math.tau
        piece = Canvas(CORE, CORE)
        for y in range(CORE):
            for x in range(CORE):
                c = base.get(x, y)
                if not c[3]:
                    continue
                ang = math.atan2(y + 0.5 - cy, x + 0.5 - cx) % math.tau
                if a0 <= ang < a1 and math.hypot(x - cx, y - cy) < 17:
                    piece.set(x, y, c)
        mid = (a0 + a1) / 2
        shards.append((piece, math.cos(mid), math.sin(mid), rng.uniform(-25, 25)))
    sparkle = Debris(23, cx, cy, 30, [SPARK[3], SPARK[4], CYAN[4], WHITE], (1.0, 2.6), gravity=0.06)
    frames = [base.recolor(WHITE)]
    for i in range(1, 8):
        f = Canvas(CORE, CORE)
        if i == 1:
            f.blit(base, 0, 0)
            for k in range(7):  # cracks
                a = k / 7 * math.tau
                f.line(cx, cy, cx + math.cos(a) * 12, cy + math.sin(a) * 14, WHITE)
        else:
            d = (i - 1) * 2.6
            fade = 1.0 if i < 5 else 1 - (i - 4) / 4
            for piece, dx, dy, spin in shards:
                moved = piece.rotated(spin * (i - 1) / 6).shifted(round(dx * d), round(dy * d + (i - 1) * 0.6))
                f.blit(moved.fade(fade) if fade < 1 else moved, 0, 0)
            if i <= 3:  # core flash
                f.ellipse(cx, cy, 6 - i, 6 - i, CYAN[4] if i == 2 else WHITE)
        sparkle.draw(f, i, 8)
        frames.append(f)
    return frames


def data_core() -> Sheet:
    sheet = Sheet("data-core", CORE, CORE)
    fly = [core_frame(t) for t in range(8)]
    sheet.add("fly", fly, 100)
    sheet.add("hit", hit_frames(fly[0]), 50)
    sheet.add("destroy", core_destroy(fly[0]), [40, 60, 60, 70, 70, 80, 80, 90])
    return sheet


# ---------------------------------------------------------------------------------------
# Corrupted bomb: dark metal sphere, glitching warning glyph, burning fuse, 32x32
# ---------------------------------------------------------------------------------------

BOMB = 32
WARNING = ["..##..", "..##..", "..##..", "..##..", "......", "..##.."]


def bomb_frame(t: int, frames: int = 6) -> Canvas:
    cx, cy = 15, 18
    c = Canvas(BOMB, BOMB)
    c.shaded_ellipse(cx, cy, 10, 10, [STEEL[1], STEEL[2], STEEL[3], STEEL[4]], rim=HAZARD[1])
    # Corruption cracks glowing hazard red.
    hot = HAZARD[3] if t % 2 == 0 else HAZARD[2]
    cracks = [[(cx - 8, cy - 2), (cx - 5, cy), (cx - 6, cy + 3), (cx - 3, cy + 6)],
              [(cx + 3, cy - 8), (cx + 5, cy - 5), (cx + 8, cy - 4)],
              [(cx + 4, cy + 8), (cx + 6, cy + 5), (cx + 9, cy + 4)]]
    for path in cracks:
        for (x0, y0), (x1, y1) in zip(path, path[1:]):
            c.line(x0, y0, x1, y1, hot)
    # Warning glyph, pulsing.
    pulse = [HAZARD[2], HAZARD[3], HAZARD[4], WHITE, HAZARD[4], HAZARD[3]][t % 6]
    for j, row in enumerate(WARNING):
        for i, ch in enumerate(row):
            if ch == "#":
                c.set(cx - 3 + i, cy - 3 + j, pulse)
    # Specular highlight.
    c.set(cx - 5, cy - 6, STEEL[4])
    c.set(cx - 4, cy - 7, TEXT)
    # Cap and fuse.
    c.rect(cx - 3, cy - 12, 6, 3, STEEL[3])
    c.rect(cx - 3, cy - 12, 6, 1, STEEL[4])
    fuse = [(cx + 1, cy - 13), (cx + 2, cy - 15), (cx + 4, cy - 15), (cx + 6, cy - 15), (cx + 7, cy - 16)]
    for (x0, y0), (x1, y1) in zip(fuse, fuse[1:]):
        c.line(x0, y0, x1, y1, GREY)
    c.outline(INK)
    # Glitch: some frames shift a band of rows with a chromatic split.
    if t in (2, 5):
        band = range(cy - 1, cy + 2) if t == 2 else range(cy + 4, cy + 6)
        shift = 2 if t == 2 else -2
        shifted = c.copy()
        for y in band:
            row = [c.get(x, y) for x in range(BOMB)]
            for x in range(BOMB):
                shifted.px[x, y] = (0, 0, 0, 0)
            xs = [x for x in range(BOMB) if row[x][3]]
            for x in xs:
                shifted.set(x + shift, y, row[x])
            if xs:  # chromatic fringes on the displaced band
                shifted.set(xs[0] + shift - 1, y, MAGENTA[3])
                shifted.set(xs[-1] + shift + 1, y, CYAN[3])
        c = shifted
    # Fuse spark (drawn after the outline so it stays bright).
    sx, sy = fuse[-1]
    star = [(0, 0, WHITE), (1, 0, SPARK[4]), (-1, 0, SPARK[3]), (0, -1, SPARK[4]), (0, 1, SPARK[3])]
    if t % 2:
        star += [(2, 0, SPARK[3]), (-2, 0, SPARK[2]), (0, -2, SPARK[3]), (2, -2, HAZARD[3]), (-2, -2, SPARK[2]),
                 (3, -1, HAZARD[2])]
    else:
        star += [(1, -1, SPARK[3]), (-1, -1, SPARK[3]), (1, 1, SPARK[2]), (-1, 1, HAZARD[3]), (0, -3, SPARK[4]),
                 (-3, 0, HAZARD[2]), (2, 2, HAZARD[2])]
    for dx, dy, col in star:
        c.set(sx + dx, sy + dy, col)
    return c


def corrupted_bomb() -> Sheet:
    sheet = Sheet("corrupted-bomb", BOMB, BOMB)
    fly = [bomb_frame(t) for t in range(6)]
    sheet.add("fly", fly, 80)
    sheet.add("hit", hit_frames(fly[0]), 50)
    return sheet


def build() -> list[Sheet]:
    return [byte_bug(), data_core(), corrupted_bomb()]
