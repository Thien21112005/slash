"""The player's weapon: a data blade in 16 directions, and the brush stamped along slashes."""

from __future__ import annotations

import math

from palette import CYAN, GREY, GREY_LIGHT, INK, MAGENTA, STEEL, VIOLET, WHITE
from pixel import Canvas, Sheet, dither, with_alpha

# ---------------------------------------------------------------------------------------
# Data blade, 128x128, tip TIP_REACH px from the center
# ---------------------------------------------------------------------------------------
#
# Each direction is rasterized straight from the blade's geometry instead of rotating a
# drawing, so every angle keeps clean single pixels. Direction k points the tip
# k * 22.5 degrees clockwise from straight up. The game draws the frame centered at
# tip - direction * TIP_REACH.

BLADE = 128
DIRECTIONS = 16
TIP_REACH = 56  # tip, from the center along the blade
BLADE_LEN = 74  # tip to guard
GUARD = (-23.0, -18.0)  # along-axis range of the guard
HANDLE = (-48.0, -23.0)
POMMEL = (-53.0, -48.0)
SWEEP_FRAMES = 4

BLADE_RAMP = [CYAN[1], CYAN[2], CYAN[3], CYAN[4], WHITE]  # spine to edge
WEAK_RAMP = [STEEL[2], STEEL[3], GREY, GREY_LIGHT, GREY_LIGHT]


def half_width(s: float) -> float:
    """Blade half width at distance s from the tip."""
    if s < 14:
        return 0.7 + s * 0.33
    return 5.32 + (s - 14) * 0.015


def blade_color(along: float, across: float, frame: int, weak: bool) -> tuple | None:
    s = TIP_REACH - along  # distance from the tip
    ramp = WEAK_RAMP if weak else BLADE_RAMP
    if 0 <= s <= BLADE_LEN:
        w = half_width(s)
        if abs(across) > w:
            return None
        t = across / w  # -1 spine .. 1 edge
        level = 0 if t < -0.6 else 1 if t < -0.15 else 2 if t < 0.5 else 3
        if t > 0.8:
            level = 4
        # Fuller: a dark groove with data dots running down the blade.
        if 16 <= s <= BLADE_LEN - 6 and -0.45 <= t <= -0.05:
            level = 0
            if not weak and int(s) % 7 == 0:
                return MAGENTA[3]
        if not weak:
            sweep_at = BLADE_LEN - 4 - frame * (BLADE_LEN - 8) / (SWEEP_FRAMES - 1)
            if abs(s - sweep_at) < 5:
                level = min(4, level + 2)
        return ramp[level]
    if GUARD[0] <= along < GUARD[1]:
        if abs(across) > 13:
            return None
        if abs(across) > 10:
            return STEEL[3] if weak else MAGENTA[3] if along > -21 else MAGENTA[2]
        return STEEL[3] if along > -20 else STEEL[2] if along > -22 else STEEL[1]
    if HANDLE[0] <= along < HANDLE[1]:
        if abs(across) > 3.8:
            return None
        if abs(across) > 2.8:
            return STEEL[0]
        wrap = (math.floor((along + across) / 3) + math.floor((along - across) / 3)) % 2
        return STEEL[2] if weak else (VIOLET[2] if wrap else STEEL[1])
    if POMMEL[0] <= along < POMMEL[1]:
        r = 5.5 - (along - POMMEL[0]) * 0.2
        if abs(across) > r:
            return None
        if weak:
            return STEEL[3]
        return MAGENTA[4] if across < -1 and along > -50 else MAGENTA[2]
    return None


def in_glow(along: float, across: float, pad: float) -> bool:
    s = TIP_REACH - along
    if -pad <= s <= BLADE_LEN:
        return abs(across) <= half_width(max(0.0, s)) + pad
    return False


def blade_frame(direction: int, frame: int, weak: bool) -> Canvas:
    angle = math.radians(direction * 360 / DIRECTIONS)
    dx_, dy_ = math.sin(angle), -math.cos(angle)  # toward the tip
    px_, py_ = math.cos(angle), math.sin(angle)  # toward the edge
    c = BLADE / 2
    body = Canvas(BLADE, BLADE)
    locals_ = {}
    for y in range(BLADE):
        for x in range(BLADE):
            ox, oy = x + 0.5 - c, y + 0.5 - c
            along = ox * dx_ + oy * dy_
            across = ox * px_ + oy * py_
            locals_[(x, y)] = (along, across)
            body.set(x, y, blade_color(along, across, frame, weak))
    body.outline(INK)
    if weak:
        return body.fade(0.8)

    out = Canvas(BLADE, BLADE)
    # Soft neon glow around the blade (not the hilt), thicker near the moving light.
    for (x, y), (along, across) in locals_.items():
        if in_glow(along, across, 3.5):
            near = in_glow(along, across, 2.2)
            alpha = 120 if near else 60
            if near or dither(x, y, 0.5):
                out.set(x, y, with_alpha(CYAN[3], alpha))
    out.blit(body, 0, 0)
    # A glint at the tip on the last sweep frame.
    if frame == SWEEP_FRAMES - 1:
        tx, ty = c + dx_ * (TIP_REACH + 1), c + dy_ * (TIP_REACH + 1)
        for k in range(1, 5):
            alpha = 255 if k < 3 else 150
            for sx, sy in ((k, 0), (-k, 0), (0, k), (0, -k)):
                out.set(tx + sx, ty + sy, with_alpha(WHITE, alpha))
        out.set(tx, ty, WHITE)
    return out


def blade() -> Sheet:
    sheet = Sheet("blade", BLADE, BLADE)
    for d in range(DIRECTIONS):
        sheet.add(f"d{d:02d}", [blade_frame(d, f, weak=False) for f in range(SWEEP_FRAMES)], 70)
    for d in range(DIRECTIONS):
        sheet.add(f"w{d:02d}", [blade_frame(d, 0, weak=True)], 100)
    return sheet


# ---------------------------------------------------------------------------------------
# Trail brush, 16x16: stamped along a slash, frame chosen by the age of the point
# ---------------------------------------------------------------------------------------

BRUSH = 16


def brush_frame(i: int) -> Canvas:
    f = Canvas(BRUSH, BRUSH)
    c = BRUSH / 2
    # Solid shrinking core for the first frames, scattered embers for the last ones.
    layers = [
        [(6.0, MAGENTA[3]), (4.2, MAGENTA[4]), (2.4, WHITE)],
        [(5.0, MAGENTA[2]), (3.6, MAGENTA[3]), (1.8, MAGENTA[4])],
        [(4.0, MAGENTA[2]), (2.4, MAGENTA[3])],
        [(3.0, VIOLET[2]), (1.6, MAGENTA[2])],
    ]
    if i < len(layers):
        for r, color in layers[i]:
            for x, y, nx, ny in f.ellipse_points(c, c, r, r):
                edge = nx * nx + ny * ny > 0.7
                if not edge or dither(x, y, 0.6) or r < 3:
                    f.set(x, y, color)
        return f
    embers = [(-3, -1), (2, -3), (3, 2), (-1, 3), (0, 0)] if i == 4 else [(-2, 1), (2, -1)]
    color = VIOLET[3] if i == 4 else with_alpha(VIOLET[2], 170)
    for ex, ey in embers:
        f.set(c + ex, c + ey, color)
    return f


def trail() -> Sheet:
    sheet = Sheet("trail", BRUSH, BRUSH)
    sheet.add("age", [brush_frame(i) for i in range(6)], 40)
    return sheet


def build() -> list[Sheet]:
    return [blade(), trail()]
