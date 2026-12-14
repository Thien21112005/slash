"""Minimal writer and reader for Aseprite files (.aseprite / .ase).

Follows the official spec: https://github.com/aseprite/aseprite/blob/main/docs/ase-file-specs.md
Writes RGBA (32 bpp) sprites with one layer, one compressed cel per frame, per-frame
durations, animation tags and a palette. The reader parses the same subset back so the
generator can check every file it writes.
"""

from __future__ import annotations

import struct
import zlib
from dataclasses import dataclass, field

from PIL import Image

HEADER_MAGIC = 0xA5E0
FRAME_MAGIC = 0xF1FA
CHUNK_COLOR_PROFILE = 0x2007
CHUNK_PALETTE = 0x2019
CHUNK_LAYER = 0x2004
CHUNK_CEL = 0x2005
CHUNK_TAGS = 0x2018
CEL_COMPRESSED_IMAGE = 2

HEADER = struct.Struct("<IHHHHHIHIIB3xHBBhhHH84x")
FRAME = struct.Struct("<IHHH2xI")
CHUNK = struct.Struct("<IH")
assert HEADER.size == 128 and FRAME.size == 16


@dataclass
class Tag:
    name: str
    start: int
    end: int
    color: tuple[int, int, int] = (0, 0, 0)


@dataclass
class AseSprite:
    width: int
    height: int
    frames: list[Image.Image]
    durations: list[int]
    tags: list[Tag] = field(default_factory=list)
    palette: list[tuple[int, int, int, int]] = field(default_factory=list)
    layer_name: str = "art"


def _string(text: str) -> bytes:
    data = text.encode("utf-8")
    return struct.pack("<H", len(data)) + data


def _chunk(kind: int, data: bytes) -> bytes:
    return CHUNK.pack(CHUNK.size + len(data), kind) + data


def write(path: str, sprite: AseSprite) -> None:
    if len(sprite.frames) != len(sprite.durations):
        raise ValueError("Each frame needs a duration")
    frames_data = []
    for index, (image, duration) in enumerate(zip(sprite.frames, sprite.durations)):
        if image.size != (sprite.width, sprite.height) or image.mode != "RGBA":
            raise ValueError(f"Frame {index} must be RGBA {sprite.width}x{sprite.height}")
        chunks = []
        if index == 0:
            # sRGB color profile, no flags, no gamma.
            chunks.append(_chunk(CHUNK_COLOR_PROFILE, struct.pack("<HHI8x", 1, 0, 0)))
            if sprite.palette:
                entries = b"".join(struct.pack("<HBBBB", 0, *rgba) for rgba in sprite.palette)
                count = len(sprite.palette)
                chunks.append(_chunk(CHUNK_PALETTE, struct.pack("<III8x", count, 0, count - 1) + entries))
            # Visible + editable normal layer, full opacity.
            chunks.append(_chunk(CHUNK_LAYER, struct.pack("<HHHHHHB3x", 3, 0, 0, 0, 0, 0, 255) + _string(sprite.layer_name)))
            if sprite.tags:
                body = struct.pack("<H8x", len(sprite.tags))
                for tag in sprite.tags:
                    body += struct.pack("<HHBH6x3Bx", tag.start, tag.end, 0, 0, *tag.color) + _string(tag.name)
                chunks.append(_chunk(CHUNK_TAGS, body))
        pixels = zlib.compress(image.tobytes(), 9)
        cel = struct.pack("<HhhBHh5x", 0, 0, 0, 255, CEL_COMPRESSED_IMAGE, 0) + struct.pack("<HH", sprite.width, sprite.height) + pixels
        chunks.append(_chunk(CHUNK_CEL, cel))
        body = b"".join(chunks)
        header = FRAME.pack(FRAME.size + len(body), FRAME_MAGIC, min(len(chunks), 0xFFFF), duration, len(chunks))
        frames_data.append(header + body)

    content = b"".join(frames_data)
    palette_size = len(sprite.palette) if sprite.palette else 0
    header = HEADER.pack(
        HEADER.size + len(content), HEADER_MAGIC, len(sprite.frames), sprite.width, sprite.height,
        32, 1, 100, 0, 0, 0, palette_size, 1, 1, 0, 0, 16, 16,
    )
    with open(path, "wb") as out:
        out.write(header + content)


def read(path: str) -> AseSprite:
    with open(path, "rb") as source:
        data = source.read()
    (size, magic, count, width, height, depth, _flags, _speed, _z1, _z2,
     _transparent, _colors, _pw, _ph, _gx, _gy, _gw, _gh) = HEADER.unpack_from(data, 0)
    if magic != HEADER_MAGIC or size != len(data) or depth != 32:
        raise ValueError(f"{path}: not a 32 bpp Aseprite file of the expected size")
    frames, durations, tags, palette = [], [], [], []
    offset = HEADER.size
    for _ in range(count):
        frame_size, frame_magic, old_chunks, duration, new_chunks = FRAME.unpack_from(data, offset)
        if frame_magic != FRAME_MAGIC:
            raise ValueError(f"{path}: bad frame magic at {offset}")
        chunks = new_chunks or old_chunks
        position = offset + FRAME.size
        image = Image.new("RGBA", (width, height), (0, 0, 0, 0))
        for _ in range(chunks):
            chunk_size, kind = CHUNK.unpack_from(data, position)
            body = data[position + CHUNK.size: position + chunk_size]
            if kind == CHUNK_CEL:
                _layer, x, y, _opacity, cel_type, _z = struct.unpack_from("<HhhBHh5x", body, 0)
                if cel_type != CEL_COMPRESSED_IMAGE:
                    raise ValueError(f"{path}: unsupported cel type {cel_type}")
                w, h = struct.unpack_from("<HH", body, 16)
                cel = Image.frombytes("RGBA", (w, h), zlib.decompress(body[20:]))
                image.paste(cel, (x, y))
            elif kind == CHUNK_TAGS:
                (number,) = struct.unpack_from("<H8x", body, 0)
                p = 10
                for _ in range(number):
                    start, end, _direction, _repeat, r, g, b = struct.unpack_from("<HHBH6x3Bx", body, p)
                    p += 17
                    (length,) = struct.unpack_from("<H", body, p)
                    name = body[p + 2: p + 2 + length].decode("utf-8")
                    p += 2 + length
                    tags.append(Tag(name, start, end, (r, g, b)))
            elif kind == CHUNK_PALETTE:
                entries, first, last = struct.unpack_from("<III8x", body, 0)
                p = 20
                for _ in range(last - first + 1):
                    flags, r, g, b, a = struct.unpack_from("<HBBBB", body, p)
                    p += 6
                    if flags & 1:
                        (length,) = struct.unpack_from("<H", body, p)
                        p += 2 + length
                    palette.append((r, g, b, a))
            position += chunk_size
        if position != offset + frame_size:
            raise ValueError(f"{path}: frame size mismatch at {offset}")
        frames.append(image)
        durations.append(duration)
        offset += frame_size
    if offset != len(data):
        raise ValueError(f"{path}: trailing bytes")
    return AseSprite(width, height, frames, durations, tags, palette)
