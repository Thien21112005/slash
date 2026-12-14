"""Draws every SLASH.exe sprite and exports it.

For each sheet:
  art/<name>.aseprite                         editable source (open it in Aseprite)
  app/src/main/assets/sprites/<name>.png      horizontal sprite strip
  app/src/main/assets/sprites/<name>.json     Aseprite "array" JSON (frames, durations, frameTags)

Usage: python -I tools/art/build.py [--only NAME ...] [--preview DIR]
The output is deterministic, so re-running it on unchanged code changes no file.
"""

from __future__ import annotations

import argparse
import importlib
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))

from PIL import Image, ImageDraw  # noqa: E402

import aseprite  # noqa: E402
import palette  # noqa: E402
from pixel import Sheet  # noqa: E402

ROOT = HERE.parent.parent
ART_DIR = ROOT / "art"
SPRITE_DIR = ROOT / "app" / "src" / "main" / "assets" / "sprites"


def collect() -> list[Sheet]:
    sheets: list[Sheet] = []
    for path in sorted((HERE / "sprites").glob("*.py")):
        if path.stem.startswith("_"):
            continue
        module = importlib.import_module(f"sprites.{path.stem}")
        sheets.extend(module.build())
    return sheets


def export(sheet: Sheet) -> None:
    images = [frame.image for frame in sheet.frames]
    tags = [aseprite.Tag(name, start, end) for name, start, end in sheet.tags]
    source = aseprite.AseSprite(sheet.width, sheet.height, images, sheet.durations, tags,
                                [tuple(c) for c in palette.ALL])
    ase_path = ART_DIR / f"{sheet.name}.aseprite"
    aseprite.write(str(ase_path), source)
    check(ase_path, sheet)

    strip = Image.new("RGBA", (sheet.width * len(images), sheet.height), (0, 0, 0, 0))
    frames = []
    for i, (image, duration) in enumerate(zip(images, sheet.durations)):
        strip.paste(image, (i * sheet.width, 0))
        frames.append({
            "filename": f"{sheet.name} {i}.aseprite",
            "frame": {"x": i * sheet.width, "y": 0, "w": sheet.width, "h": sheet.height},
            "rotated": False,
            "trimmed": False,
            "spriteSourceSize": {"x": 0, "y": 0, "w": sheet.width, "h": sheet.height},
            "sourceSize": {"w": sheet.width, "h": sheet.height},
            "duration": duration,
        })
    strip.save(SPRITE_DIR / f"{sheet.name}.png", optimize=True)
    meta = {
        "app": "SLASH.exe tools/art (Aseprite compatible)",
        "version": "1.3",
        "image": f"{sheet.name}.png",
        "format": "RGBA8888",
        "size": {"w": strip.width, "h": strip.height},
        "scale": "1",
        "frameTags": [{"name": n, "from": s, "to": e, "direction": "forward"} for n, s, e in sheet.tags],
        "layers": [{"name": "art", "opacity": 255, "blendMode": "normal"}],
        "slices": [],
    }
    with open(SPRITE_DIR / f"{sheet.name}.json", "w", encoding="utf-8", newline="\n") as out:
        json.dump({"frames": frames, "meta": meta}, out, indent=1)
        out.write("\n")


def check(path: Path, sheet: Sheet) -> None:
    """Reads the written file back and compares it with what was drawn."""
    back = aseprite.read(str(path))
    if (back.width, back.height, len(back.frames)) != (sheet.width, sheet.height, len(sheet.frames)):
        raise SystemExit(f"{path.name}: header does not match")
    if back.durations != sheet.durations:
        raise SystemExit(f"{path.name}: durations do not match")
    if [(t.name, t.start, t.end) for t in back.tags] != sheet.tags:
        raise SystemExit(f"{path.name}: tags do not match")
    for i, (a, b) in enumerate(zip(back.frames, sheet.frames)):
        if a.tobytes() != b.image.tobytes():
            raise SystemExit(f"{path.name}: frame {i} differs after reading back")


def preview(sheets: list[Sheet], directory: Path) -> None:
    """One contact sheet per sprite: a row per tag, frames enlarged on two backgrounds."""
    directory.mkdir(parents=True, exist_ok=True)
    for sheet in sheets:
        scale = max(1, min(8, 192 // max(sheet.width, sheet.height)))
        cell_w, cell_h = sheet.width * scale + 8, sheet.height * scale + 8
        columns = max(e - s + 1 for _, s, e in sheet.tags)
        out = Image.new("RGBA", (columns * cell_w + 90, len(sheet.tags) * cell_h * 2 + 4), palette.INK)
        draw = ImageDraw.Draw(out)
        for row, (name, start, end) in enumerate(sheet.tags):
            for band, bg in enumerate([palette.INK, (70, 80, 90, 255)]):
                y = (row * 2 + band) * cell_h + 4
                draw.text((4, y + 4), name, fill=palette.TEXT)
                for col, index in enumerate(range(start, end + 1)):
                    x = 90 + col * cell_w
                    draw.rectangle([x, y, x + cell_w - 5, y + cell_h - 5], fill=bg)
                    big = sheet.frames[index].image.resize(
                        (sheet.width * scale, sheet.height * scale), Image.NEAREST)
                    out.alpha_composite(big, (x + 2, y + 2))
        out.save(directory / f"{sheet.name}.png")


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--only", nargs="*", default=None)
    parser.add_argument("--preview", type=Path, default=None)
    args = parser.parse_args()

    ART_DIR.mkdir(exist_ok=True)
    SPRITE_DIR.mkdir(parents=True, exist_ok=True)
    sheets = collect()
    if args.only:
        sheets = [s for s in sheets if s.name in args.only]
    for sheet in sheets:
        export(sheet)
        print(f"{sheet.name}: {len(sheet.frames)} frames, tags {[t[0] for t in sheet.tags]}")
    if args.preview:
        preview(sheets, args.preview)


if __name__ == "__main__":
    main()
