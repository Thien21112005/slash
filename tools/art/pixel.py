"""Small pixel-art toolkit: a canvas with exact, non anti-aliased drawing helpers."""

from __future__ import annotations

import math
from dataclasses import dataclass, field

from PIL import Image

Color = tuple[int, int, int, int]

# 4x4 ordered (Bayer) dither thresholds in [0, 1).
BAYER4 = [[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]


def hex_color(value: str, alpha: int = 255) -> Color:
    value = value.lstrip("#")
    return (int(value[0:2], 16), int(value[2:4], 16), int(value[4:6], 16), alpha)


def with_alpha(color: Color, alpha: int) -> Color:
    return (color[0], color[1], color[2], max(0, min(255, alpha)))


def dither(x: int, y: int, amount: float) -> bool:
    """True where an ordered dither of [amount] (0..1) puts a pixel."""
    return amount > (BAYER4[y % 4][x % 4] + 0.5) / 16


class Canvas:
    def __init__(self, width: int, height: int):
        self.width = width
        self.height = height
        self.image = Image.new("RGBA", (width, height), (0, 0, 0, 0))
        self.px = self.image.load()

    # Basic access -----------------------------------------------------------------
    def inside(self, x: int, y: int) -> bool:
        return 0 <= x < self.width and 0 <= y < self.height

    def set(self, x: float, y: float, color: Color | None) -> None:
        x, y = int(math.floor(x)), int(math.floor(y))
        if color is not None and self.inside(x, y):
            self.px[x, y] = color

    def get(self, x: int, y: int) -> Color:
        return self.px[x, y] if self.inside(x, y) else (0, 0, 0, 0)

    def opaque(self, x: int, y: int) -> bool:
        return self.get(x, y)[3] > 0

    def copy(self) -> "Canvas":
        other = Canvas(self.width, self.height)
        other.image.paste(self.image)
        other.px = other.image.load()
        return other

    # Shapes -------------------------------------------------------------------------
    def rect(self, x: int, y: int, w: int, h: int, color: Color) -> None:
        for j in range(y, y + h):
            for i in range(x, x + w):
                self.set(i, j, color)

    def line(self, x0: int, y0: int, x1: int, y1: int, color: Color) -> None:
        x0, y0, x1, y1 = int(round(x0)), int(round(y0)), int(round(x1)), int(round(y1))
        dx, dy = abs(x1 - x0), -abs(y1 - y0)
        sx, sy = (1 if x0 < x1 else -1), (1 if y0 < y1 else -1)
        err = dx + dy
        while True:
            self.set(x0, y0, color)
            if x0 == x1 and y0 == y1:
                break
            e2 = 2 * err
            if e2 >= dy:
                err += dy
                x0 += sx
            if e2 <= dx:
                err += dx
                y0 += sy

    def ellipse_points(self, cx: float, cy: float, rx: float, ry: float):
        """Pixels whose centers fall inside the ellipse, with their normalized offsets."""
        for y in range(int(cy - ry - 1), int(cy + ry + 2)):
            for x in range(int(cx - rx - 1), int(cx + rx + 2)):
                nx = (x + 0.5 - cx) / rx
                ny = (y + 0.5 - cy) / ry
                if nx * nx + ny * ny <= 1.0:
                    yield x, y, nx, ny

    def ellipse(self, cx: float, cy: float, rx: float, ry: float, color: Color) -> None:
        for x, y, _, _ in self.ellipse_points(cx, cy, rx, ry):
            self.set(x, y, color)

    def ring(self, cx: float, cy: float, r: float, thickness: float, color: Color) -> None:
        for x, y, nx, ny in self.ellipse_points(cx, cy, r, r):
            if math.hypot(nx, ny) * r >= r - thickness:
                self.set(x, y, color)

    def shaded_ellipse(self, cx: float, cy: float, rx: float, ry: float, ramp: list[Color],
                       light: tuple[float, float] = (-0.6, -0.8), rim: Color | None = None) -> None:
        """Sphere-like shading: ramp goes dark to light; dithered between steps."""
        lx, ly = light
        lz = math.sqrt(max(0.0, 1 - lx * lx - ly * ly))
        steps = len(ramp) - 1
        for x, y, nx, ny in self.ellipse_points(cx, cy, rx, ry):
            nz = math.sqrt(max(0.0, 1 - nx * nx - ny * ny))
            light_amount = max(0.0, nx * lx + ny * ly + nz * lz)
            level = light_amount * steps
            base = int(level)
            frac = level - base
            index = min(steps, base + (1 if dither(x, y, frac) else 0))
            self.set(x, y, ramp[index])
            if rim is not None and nx * nx + ny * ny > 0.82 and nx * lx + ny * ly < -0.2:
                self.set(x, y, rim)

    # Whole-canvas passes ------------------------------------------------------------------
    def outline(self, color: Color, diagonal: bool = False) -> None:
        """Adds a one pixel outline around every opaque area."""
        neighbours = [(1, 0), (-1, 0), (0, 1), (0, -1)]
        if diagonal:
            neighbours += [(1, 1), (-1, -1), (1, -1), (-1, 1)]
        marks = []
        for y in range(self.height):
            for x in range(self.width):
                if self.opaque(x, y):
                    continue
                if any(self.opaque(x + dx, y + dy) for dx, dy in neighbours):
                    marks.append((x, y))
        for x, y in marks:
            self.set(x, y, color)

    def recolor(self, color: Color, keep_alpha: bool = True) -> "Canvas":
        """Copy with every opaque pixel set to [color] (hit flash silhouettes)."""
        out = Canvas(self.width, self.height)
        for y in range(self.height):
            for x in range(self.width):
                a = self.get(x, y)[3]
                if a:
                    out.set(x, y, with_alpha(color, a if keep_alpha else color[3]))
        return out

    def blit(self, other: "Canvas", dx: int, dy: int) -> None:
        """Draws [other] on top at an offset (straight alpha over)."""
        for y in range(other.height):
            for x in range(other.width):
                c = other.get(x, y)
                if c[3] == 255:
                    self.set(x + dx, y + dy, c)
                elif c[3] > 0:
                    self.blend(x + dx, y + dy, c)

    def blend(self, x: int, y: int, color: Color) -> None:
        if not self.inside(x, y):
            return
        r, g, b, a = self.get(x, y)
        ca = color[3] / 255
        out_a = ca + a / 255 * (1 - ca)
        if out_a <= 0:
            return
        mix = lambda s, d: int(round((s * ca + d * (a / 255) * (1 - ca)) / out_a))
        self.px[x, y] = (mix(color[0], r), mix(color[1], g), mix(color[2], b), int(round(out_a * 255)))

    def fade(self, factor: float) -> "Canvas":
        out = self.copy()
        for y in range(self.height):
            for x in range(self.width):
                c = out.get(x, y)
                if c[3]:
                    out.px[x, y] = with_alpha(c, int(c[3] * factor))
        return out

    def rotated(self, degrees: float) -> "Canvas":
        out = Canvas(self.width, self.height)
        out.image = self.image.rotate(degrees, resample=Image.NEAREST)
        out.px = out.image.load()
        return out

    def shifted(self, dx: int, dy: int) -> "Canvas":
        out = Canvas(self.width, self.height)
        out.blit(self, dx, dy)
        return out


@dataclass
class Sheet:
    """Frames of one sprite with Aseprite-style tags."""

    name: str
    width: int
    height: int
    frames: list[Canvas] = field(default_factory=list)
    durations: list[int] = field(default_factory=list)
    tags: list[tuple[str, int, int]] = field(default_factory=list)

    def add(self, tag: str, canvases: list[Canvas], duration: int | list[int]) -> None:
        start = len(self.frames)
        for i, canvas in enumerate(canvases):
            if (canvas.width, canvas.height) != (self.width, self.height):
                raise ValueError(f"{self.name}/{tag}: frame {i} has the wrong size")
            self.frames.append(canvas)
            self.durations.append(duration[i] if isinstance(duration, list) else duration)
        self.tags.append((tag, start, len(self.frames) - 1))
