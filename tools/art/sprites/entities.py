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




def thick_line(canvas: Canvas, x0: float, y0: float, x1: float, y1: float, color, shade=None) -> None:
    """A two pixel wide line: the second pass sits one pixel lower, optionally darker."""
    canvas.line(x0, y0 + 1, x1, y1 + 1, shade or color)
    canvas.line(x0, y0, x1, y1, color)


# ---------------------------------------------------------------------------------------
# Byte bug: a beetle-shaped virus with a circuit shell, 48x48
# ---------------------------------------------------------------------------------------

BUG = 48


def bug_frame(t: int, frames: int = 6) -> Canvas:
    phase = t / frames * math.tau
    bob = round(math.sin(phase) * 1.5)
    cx, cy = 24, 27 + bob

    wings = Canvas(BUG, BUG)
    spread = round((math.sin(phase * 2) + 1) * 1.5)  # 0..3, flaps twice per cycle
    for side in (-1, 1):
        wx = cx + side * (9 + spread)
        wy = cy - 8 - spread
        rx, ry = 7.0 + spread * 0.6, 4.6 - spread * 0.4
        for x, y, nx, ny in wings.ellipse_points(wx, wy, rx, ry):
            edge = nx * nx + ny * ny > 0.62
            wings.set(x, y, with_alpha(CYAN[4] if edge else CYAN[3], 190 if edge else 80))
        root_x, root_y = cx + side * 4, cy - 6
        for tip in ((wx + side * rx * 0.9, wy - 1), (wx + side * rx * 0.4, wy - ry * 0.8), (wx + side * rx * 0.5, wy + ry * 0.6)):
            wings.line(root_x, root_y, tip[0], tip[1], with_alpha(CYAN[4], 150))

    body = Canvas(BUG, BUG)
    # Legs: three per side in a tripod gait, two-pixel thighs.
    for i, ly in enumerate((cy - 3, cy + 3, cy + 9)):
        for side in (-1, 1):
            lift = 1 if (i + (side > 0) + t) % 2 == 0 else -1
            hip_x = cx + side * 10
            knee_x, knee_y = cx + side * 15, ly - 2 + lift
            foot_x, foot_y = cx + side * 19, ly + 3 + lift
            thick_line(body, hip_x, ly, knee_x, knee_y, VIOLET[2], VIOLET[1])
            body.line(knee_x, knee_y, foot_x, foot_y, VIOLET[1])
            body.set(foot_x, foot_y, CYAN[2])
            body.set(foot_x + side, foot_y, CYAN[3])
    # Shell, split into plates by darker seams.
    body.shaded_ellipse(cx, cy + 1, 13, 12.5, [VIOLET[0], VIOLET[1], VIOLET[2], VIOLET[3], VIOLET[4]], rim=VIOLET[0])
    for y in range(cy - 10, cy + 14):
        body.set(cx, y, INK_2)  # elytra seam
    for plate_y in (cy - 1, cy + 6):
        for x in range(cx - 11, cx + 12):
            if abs(x - cx) > 1 and body.opaque(x, plate_y) and dither(x, plate_y, 0.75):
                body.set(x, plate_y, VIOLET[1])
    # Circuit traces glowing on the shell; nodes pulse.
    dim = CYAN[2]
    for side in (-1, 1):
        x0 = cx + side * 3
        for path in ([(x0, cy - 5), (x0 + side * 5, cy - 5), (x0 + side * 5, cy + 2), (x0 + side * 8, cy + 5)],
                     [(x0, cy + 3), (x0 + side * 2, cy + 3), (x0 + side * 2, cy + 10)]):
            for (ax, ay), (bx, by) in zip(path, path[1:]):
                body.line(ax, ay, bx, by, dim)
        for k, (nx_, ny_) in enumerate(((x0 + side * 8, cy + 5), (x0 + side * 2, cy + 10), (x0, cy - 5))):
            lit = (t + k + (side > 0)) % 3 != 0
            body.rect(nx_ - (1 if side < 0 else 0), ny_, 2, 2 if k < 2 else 1, CYAN[4] if lit else CYAN[3])
    # Head with compound eyes.
    body.shaded_ellipse(cx, cy - 12, 7.5, 5.3, [STEEL[0], STEEL[1], STEEL[2], STEEL[3], STEEL[4]])
    blink = t == 4
    for side in (-1, 1):
        ex = cx + 2 if side > 0 else cx - 5
        if blink:
            body.rect(ex, cy - 12, 3, 1, MAGENTA[2])
        else:
            body.rect(ex, cy - 14, 3, 3, MAGENTA[3])
            body.rect(ex, cy - 12, 3, 1, MAGENTA[2])
            body.set(ex + (0 if side < 0 else 2), cy - 14, MAGENTA[4])
            body.set(ex + 1, cy - 14, WHITE)
    # Mandibles.
    for side in (-1, 1):
        mx = cx + (1 if side > 0 else -2)
        body.set(mx, cy - 8, STEEL[3])
        body.set(mx + side, cy - 7, STEEL[4])
    # Antennae: two segments, swaying, glowing tips.
    sway = round(math.sin(phase + 1.2) * 1.8)
    for side in (-1, 1):
        bx = cx + side * 3 - (1 if side < 0 else 0)
        mx, my = bx + side * 3, cy - 20
        tx, ty = bx + side * 6 + sway, cy - 24
        body.line(bx, cy - 16, mx, my, STEEL[3])
        body.line(mx, my, tx, ty, STEEL[2])
        body.set(mx, my, STEEL[4])
        body.rect(tx, ty, 2, 2, CYAN[4] if t % 2 else CYAN[3])
    body.outline(INK)

    out = Canvas(BUG, BUG)
    out.blit(wings, 0, 0)
    out.blit(body, 0, 0)
    return out


def bug_destroy(base: Canvas) -> list[Canvas]:
    frames = []
    cx, cy = 24, 27
    nx, ny = 0.7071, -0.7071  # split along the "/" diagonal
    a, b = split_halves(base, cx, cy, nx, ny)
    debris = Debris(11, cx, cy, 40, [CYAN[3], CYAN[4], MAGENTA[3], VIOLET[3], WHITE], (1.3, 3.2), sizes=(1, 2, 2), gravity=0.07)
    bits = Debris(12, cx, cy, 16, [CYAN[4], SPARK[3]], (0.7, 1.8), sizes=(1,))
    frames.append(base.recolor(WHITE))
    for i in range(1, 8):
        f = Canvas(BUG, BUG)
        d = i * 2.4
        if i < 6:
            fade = 1.0 if i < 3 else 1.0 - (i - 2) / 4
            ha, hb = a.shifted(round(-nx * d), round(-ny * d)), b.shifted(round(nx * d), round(ny * d) + i // 2)
            if i >= 3:
                ha, hb = ha.fade(fade), hb.fade(fade)
            f.blit(ha, 0, 0)
            f.blit(hb, 0, 0)
            if i <= 2:  # bright cut line
                for k in range(-18, 19):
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
# Data core: a faceted crystal with orbiting data bits, 64x64
# ---------------------------------------------------------------------------------------

CORE = 64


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
        color = shades[k]
        for y in range(int(cy - r * 1.4), int(cy + r * 1.4) + 1):
            for x in range(int(cx - r - 1), int(cx + r + 2)):
                if inside_triangle(x + 0.5, y + 0.5, (cx, cy - 1), a, b):
                    c = color
                    if k == (shimmer % 6) and dither(x, y, 0.5):
                        c = SPARK[4]
                    canvas.set(x, y, c)
    for k in range(6):  # facet edges
        canvas.line(cx, cy - 1, pts[k][0], pts[k][1], SPARK[0] if k in (2, 3, 4) else SPARK[2])
    # Bright rim on the lit (upper left) edges.
    for k in (3, 4):
        canvas.line(pts[k][0], pts[k][1], pts[(k + 1) % 6][0], pts[(k + 1) % 6][1], SPARK[4])
    # Inner core: a glowing diamond with a data glyph.
    pulse = 1 + (1 if math.sin(t / frames * math.tau) > 0 else 0)
    size = 4 + pulse
    for y in range(-size, size + 1):
        w = size - abs(y)
        for x in range(-w, w + 1):
            c = CYAN[4] if abs(x) + abs(y) < size - 1 else CYAN[3]
            canvas.set(cx + x, cy - 1 + y, c)
    canvas.set(cx - 1, cy - 3, WHITE)
    canvas.set(cx - 2, cy - 2, WHITE)
    for dy in (-1, 1):  # tiny "01" bars
        canvas.set(cx + 1, cy - 1 + dy, CYAN[1])
    canvas.set(cx - 1, cy, CYAN[1])


def core_frame(t: int, frames: int = 8) -> Canvas:
    cx, cy = 32, 32
    bob = round(math.sin(t / frames * math.tau) * 1.5)
    back, front = Canvas(CORE, CORE), Canvas(CORE, CORE)
    # Aura.
    for x, y, nx, ny in back.ellipse_points(cx, cy + bob, 23, 26):
        d = nx * nx + ny * ny
        if d > 0.45 and dither(x, y, (1 - d) * 0.6):
            back.set(x, y, with_alpha(SPARK[3], 70))
    # Dotted orbit ring on a tilted ellipse, then the bits riding it.
    for k in range(48):
        angle = k / 48 * math.tau
        ox = cx + math.cos(angle) * 27
        oy = cy + bob + math.sin(angle) * 8 - math.cos(angle) * 4
        behind = math.sin(angle) < 0
        if (k + t) % 3 == 0:
            (back if behind else front).set(ox, oy, with_alpha(CYAN[3], 110 if behind else 170))
    for k in range(14):
        angle = (k / 14 + t / frames / 7) * math.tau
        ox = cx + math.cos(angle) * 27
        oy = cy + bob + math.sin(angle) * 8 - math.cos(angle) * 4
        behind = math.sin(angle) < 0
        color = (CYAN[2] if behind else CYAN[4]) if k % 3 else (MAGENTA[2] if behind else MAGENTA[3])
        target = back if behind else front
        if behind:
            target.rect(int(ox), int(oy), 1, 1, color)
        elif k % 4 == 0:
            target.rect(int(ox) - 1, int(oy), 3, 1, color)  # data dash
        else:
            target.rect(int(ox), int(oy), 2, 2, color)
    body = Canvas(CORE, CORE)
    crystal(body, cx, cy + bob, 15, t, frames)
    body.outline(INK)
    out = Canvas(CORE, CORE)
    out.blit(back, 0, 0)
    out.blit(body, 0, 0)
    out.blit(front, 0, 0)
    return out


def core_destroy(base: Canvas) -> list[Canvas]:
    cx, cy = 32, 31
    rng = random.Random(21)
    # Cut the crystal into wedge shards that fly outward and spin.
    shards = []
    count = 9
    for k in range(count):
        a0 = k / count * math.tau
        a1 = (k + 1) / count * math.tau
        piece = Canvas(CORE, CORE)
        for y in range(CORE):
            for x in range(CORE):
                c = base.get(x, y)
                if not c[3]:
                    continue
                ang = math.atan2(y + 0.5 - cy, x + 0.5 - cx) % math.tau
                if a0 <= ang < a1 and math.hypot(x - cx, y - cy) < 23:
                    piece.set(x, y, c)
        mid = (a0 + a1) / 2
        shards.append((piece, math.cos(mid), math.sin(mid), rng.uniform(-25, 25)))
    sparkle = Debris(23, cx, cy, 44, [SPARK[3], SPARK[4], CYAN[4], WHITE], (1.4, 3.6), sizes=(1, 2), gravity=0.08)
    frames = [base.recolor(WHITE)]
    for i in range(1, 8):
        f = Canvas(CORE, CORE)
        if i == 1:
            f.blit(base, 0, 0)
            for k in range(count):  # cracks
                a = k / count * math.tau
                f.line(cx, cy, cx + math.cos(a) * 16, cy + math.sin(a) * 19, WHITE)
        else:
            d = (i - 1) * 3.4
            fade = 1.0 if i < 5 else 1 - (i - 4) / 4
            for piece, dx, dy, spin in shards:
                moved = piece.rotated(spin * (i - 1) / 6).shifted(round(dx * d), round(dy * d + (i - 1) * 0.8))
                f.blit(moved.fade(fade) if fade < 1 else moved, 0, 0)
            if i <= 3:  # core flash
                f.ellipse(cx, cy, 9 - i * 1.5, 9 - i * 1.5, CYAN[4] if i == 2 else WHITE)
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
# Corrupted bomb: riveted metal sphere, glitching warning sign, burning fuse, 48x48
# ---------------------------------------------------------------------------------------

BOMB = 48


def bomb_frame(t: int, frames: int = 6) -> Canvas:
    cx, cy = 23, 27
    r = 15
    c = Canvas(BOMB, BOMB)
    c.shaded_ellipse(cx, cy, r, r, [STEEL[1], STEEL[2], STEEL[3], STEEL[4]], rim=HAZARD[1])
    # Riveted belt around the lower half.
    for y in range(cy + 5, cy + 8):
        for x in range(cx - r, cx + r + 1):
            if c.opaque(x, y):
                c.set(x, y, STEEL[3] if y == cy + 5 else STEEL[1])
    for x in range(cx - 12, cx + 13, 4):
        if c.opaque(x, cy + 6):
            c.set(x, cy + 6, STEEL[4])
    # Corruption cracks glowing hazard red.
    hot = HAZARD[3] if t % 2 == 0 else HAZARD[2]
    cracks = [[(cx - 13, cy - 3), (cx - 9, cy), (cx - 10, cy + 3)],
              [(cx + 4, cy - 13), (cx + 7, cy - 9), (cx + 12, cy - 7), (cx + 13, cy - 4)],
              [(cx + 6, cy + 13), (cx + 9, cy + 10), (cx + 13, cy + 9)],
              [(cx - 7, cy + 13), (cx - 5, cy + 10)]]
    for path in cracks:
        for (x0, y0), (x1, y1) in zip(path, path[1:]):
            c.line(x0, y0, x1, y1, hot)
        c.set(path[0][0], path[0][1], HAZARD[4] if t % 2 == 0 else HAZARD[3])
    # Warning sign: a triangle with "!", pulsing.
    pulse = [HAZARD[2], HAZARD[3], HAZARD[4], WHITE, HAZARD[4], HAZARD[3]][t % 6]
    apex_y, base_y = cy - 10, cy + 2
    for y in range(apex_y, base_y + 1):
        half = (y - apex_y) * 0.58
        c.set(cx - half, y, pulse)
        c.set(cx + half, y, pulse)
        if y == base_y:
            for x in range(int(cx - half), int(cx + half) + 1):
                c.set(x, y, pulse)
    for y in range(apex_y + 4, base_y - 3):
        c.set(cx, y, pulse)
    c.set(cx, base_y - 2, pulse)
    # Specular highlight.
    c.set(cx - 9, cy - 8, STEEL[4])
    c.set(cx - 8, cy - 9, TEXT)
    c.set(cx - 7, cy - 10, STEEL[4])
    # Cap with hazard stripes, and a braided fuse.
    for y in range(cy - 18, cy - 14):
        for x in range(cx - 5, cx + 5):
            stripe = (x + y) % 4 < 2
            c.set(x, y, STEEL[4] if y == cy - 18 else (HAZARD[2] if stripe else STEEL[2]))
    fuse = [(cx + 1, cy - 19), (cx + 2, cy - 21), (cx + 4, cy - 22), (cx + 7, cy - 22), (cx + 9, cy - 23), (cx + 11, cy - 24)]
    for (x0, y0), (x1, y1) in zip(fuse, fuse[1:]):
        c.line(x0, y0, x1, y1, GREY)
    for k, (fx, fy) in enumerate(fuse[:-1]):
        if k % 2:
            c.set(fx, fy, STEEL[4])
    c.outline(INK)
    # Glitch: some frames shift a band of rows with a chromatic split.
    if t in (2, 5):
        band = range(cy - 2, cy + 2) if t == 2 else range(cy + 6, cy + 9)
        shift = 3 if t == 2 else -3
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
    star = [(0, 0, WHITE), (1, 0, SPARK[4]), (-1, 0, SPARK[3]), (0, -1, SPARK[4]), (0, 1, SPARK[3]), (1, -1, WHITE)]
    if t % 2:
        star += [(2, 0, SPARK[3]), (3, 0, SPARK[2]), (-2, 0, SPARK[2]), (0, -2, SPARK[3]), (0, -3, SPARK[4]),
                 (2, -2, HAZARD[3]), (-2, -2, SPARK[2]), (4, -1, HAZARD[2]), (-3, 1, HAZARD[2])]
    else:
        star += [(-1, -1, SPARK[3]), (1, 1, SPARK[2]), (-1, 1, HAZARD[3]), (0, -4, SPARK[4]), (2, -3, SPARK[3]),
                 (-3, 0, HAZARD[2]), (3, 2, HAZARD[2]), (-2, -3, SPARK[2])]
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
