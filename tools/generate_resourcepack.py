#!/usr/bin/env python3
"""Generate reproducible 64x64 weapon artwork and 3D item models using only Python stdlib."""
from __future__ import annotations
import json
import math
import os
import struct
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RP = ROOT / "resourcepack"
OUT = RP / "assets" / "cityawakening"
TEXTURE = OUT / "textures" / "item" / "weapon_atlas.png"
TEXTURE_DIR = TEXTURE.parent
MODELS = OUT / "models" / "item"
CELL = 64
COLS = 10
ROWS = 5

PALETTES = [
    ((70, 216, 255), (14, 76, 125), (220, 250, 255)),
    ((255, 184, 66), (128, 57, 18), (255, 242, 185)),
    ((179, 128, 255), (65, 38, 125), (239, 220, 255)),
    ((82, 243, 184), (18, 104, 80), (218, 255, 234)),
    ((255, 95, 119), (130, 25, 53), (255, 220, 225)),
    ((111, 153, 255), (31, 49, 128), (226, 236, 255)),
    ((255, 221, 92), (128, 91, 18), (255, 250, 207)),
    ((117, 239, 255), (30, 87, 117), (227, 255, 255)),
    ((241, 120, 255), (111, 37, 128), (255, 222, 255)),
    ((173, 255, 112), (54, 106, 29), (241, 255, 221)),
]

def rgba(rgb, alpha=255):
    return (rgb[0], rgb[1], rgb[2], alpha)

class Canvas:
    def __init__(self, width=CELL, height=CELL):
        self.w, self.h = width, height
        self.p = [[(0, 0, 0, 0) for _ in range(width)] for _ in range(height)]

    def put(self, x, y, color):
        x, y = int(x), int(y)
        if 0 <= x < self.w and 0 <= y < self.h:
            self.p[y][x] = color

    def rect(self, x0, y0, x1, y1, color):
        for y in range(max(0, int(y0)), min(self.h, int(y1) + 1)):
            for x in range(max(0, int(x0)), min(self.w, int(x1) + 1)):
                self.put(x, y, color)

    def circle(self, cx, cy, radius, color, fill=True, thickness=1):
        r2 = radius * radius
        inner = max(0, radius - thickness) ** 2
        for y in range(max(0, int(cy-radius-1)), min(self.h, int(cy+radius+2))):
            for x in range(max(0, int(cx-radius-1)), min(self.w, int(cx+radius+2))):
                d2 = (x-cx)*(x-cx) + (y-cy)*(y-cy)
                if (fill and d2 <= r2) or (not fill and inner <= d2 <= r2):
                    self.put(x, y, color)

    def line(self, x0, y0, x1, y1, color, width=1):
        x0, y0, x1, y1 = map(int, (x0, y0, x1, y1))
        dx, dy = abs(x1-x0), abs(y1-y0)
        sx = 1 if x0 < x1 else -1
        sy = 1 if y0 < y1 else -1
        err = dx - dy
        radius = max(0, width // 2)
        while True:
            for oy in range(-radius, radius+1):
                for ox in range(-radius, radius+1):
                    if ox*ox + oy*oy <= radius*radius + 1:
                        self.put(x0+ox, y0+oy, color)
            if x0 == x1 and y0 == y1:
                break
            e2 = 2 * err
            if e2 > -dy:
                err -= dy
                x0 += sx
            if e2 < dx:
                err += dx
                y0 += sy

    def polygon(self, points, fill, outline=None, width=2):
        ys = [p[1] for p in points]
        for y in range(max(0, int(min(ys))), min(self.h, int(max(ys))+1)):
            intersections = []
            for i, (x1, y1) in enumerate(points):
                x2, y2 = points[(i+1) % len(points)]
                if y1 == y2:
                    continue
                if (y1 <= y < y2) or (y2 <= y < y1):
                    intersections.append(x1 + (y-y1) * (x2-x1) / (y2-y1))
            intersections.sort()
            for i in range(0, len(intersections)-1, 2):
                left, right = intersections[i], intersections[i+1]
                for x in range(max(0, math.ceil(left)), min(self.w, math.floor(right)+1)):
                    self.put(x, y, fill)
        if outline:
            for i, point in enumerate(points):
                nxt = points[(i+1) % len(points)]
                self.line(point[0], point[1], nxt[0], nxt[1], outline, width)

def weapon_icon(index):
    canvas = Canvas()
    tier = index // 10
    accent, dark, light = PALETTES[(index * 7 + tier * 3) % len(PALETTES)]
    outline = (20, 28, 48, 255)
    metal = (198, 220, 238, 255)
    gold = (255, 210, 111, 255)
    accent_c, dark_c, light_c = rgba(accent), rgba(dark), rgba(light)
    # Subtle circular emblem behind each transparent weapon sprite.
    canvas.circle(32, 30, 25, rgba(dark, 62))
    canvas.circle(32, 30, 25, rgba(accent, 150), fill=False, thickness=2)
    canvas.circle(32, 30, 20, (255, 255, 255, 22), fill=False, thickness=1)

    # Five visual tiers add distinct silhouettes instead of repeating ten icons
    # with only palette changes.
    if tier == 1:
        canvas.polygon([(5,18),(13,12),(19,22),(13,26)], rgba(accent,170))
        canvas.polygon([(59,18),(51,12),(45,22),(51,26)], rgba(accent,170))
        canvas.line(8, 38, 16, 43, light_c, 2)
        canvas.line(56, 38, 48, 43, light_c, 2)
    elif tier == 2:
        canvas.circle(32, 30, 16, rgba(light,110), fill=False, thickness=2)
        canvas.polygon([(32,3),(36,10),(32,14),(28,10)], rgba(accent,220))
        canvas.polygon([(32,57),(36,50),(32,46),(28,50)], rgba(accent,220))
        canvas.circle(12, 30, 3, rgba(light,210))
        canvas.circle(52, 30, 3, rgba(light,210))
    elif tier == 3:
        canvas.line(8, 16, 17, 7, accent_c, 3)
        canvas.line(56, 16, 47, 7, accent_c, 3)
        canvas.line(8, 44, 17, 53, light_c, 3)
        canvas.line(56, 44, 47, 53, light_c, 3)
        canvas.circle(12, 12, 3, rgba(light,220))
        canvas.circle(52, 12, 3, rgba(light,220))
        canvas.circle(12, 48, 3, rgba(accent,220))
        canvas.circle(52, 48, 3, rgba(accent,220))
    elif tier == 4:
        canvas.polygon([(18,8),(23,14),(27,5),(32,14),(37,5),(41,14),(46,8),(42,19),(22,19)],
                       rgba(accent,190), dark_c, 1)
        canvas.line(7, 30, 14, 30, light_c, 3)
        canvas.line(50, 30, 57, 30, light_c, 3)
        canvas.circle(32, 30, 4, rgba(light,220), fill=False, thickness=2)

    shape = index % 10
    if shape == 0:  # sword
        canvas.polygon([(32,5),(39,23),(36,38),(28,38),(25,23)], metal, outline, 2)
        canvas.line(32,9,32,34,light_c,2)
        canvas.line(22,39,42,39,gold,4)
        canvas.line(32,39,32,56,dark_c,5)
        canvas.line(32,44,32,52,accent_c,2)
    elif shape == 1:  # axe
        canvas.line(31,18,35,57,dark_c,6)
        canvas.line(31,18,35,57,gold,2)
        canvas.polygon([(31,23),(39,12),(52,15),(55,26),(48,36),(35,34)], metal, outline, 2)
        canvas.polygon([(39,17),(49,18),(49,26),(40,30)], light_c, accent_c, 1)
    elif shape == 2:  # trident
        canvas.line(32,17,32,57,dark_c,5)
        canvas.line(32,17,32,57,gold,2)
        canvas.polygon([(29,14),(32,4),(35,14),(35,30),(29,30)], metal, outline, 2)
        canvas.line(24,7,24,21,accent_c,4)
        canvas.line(40,7,40,21,accent_c,4)
        canvas.line(24,21,32,28,light_c,2)
        canvas.line(40,21,32,28,light_c,2)
    elif shape == 3:  # staff
        canvas.line(31,16,34,58,dark_c,7)
        canvas.line(31,17,34,55,gold,2)
        canvas.circle(32,12,10,dark_c)
        canvas.circle(32,12,7,accent_c)
        canvas.circle(29,9,2,light_c)
        canvas.line(26,34,39,34,accent_c,3)
    elif shape == 4:  # bow
        canvas.line(25,8,19,18,accent_c,4)
        canvas.line(19,18,17,32,accent_c,4)
        canvas.line(17,32,21,46,accent_c,4)
        canvas.line(21,46,29,56,accent_c,4)
        canvas.line(25,8,29,56,light_c,1)
        canvas.line(20,16,44,47,metal,2)
        canvas.line(32,31,52,11,gold,3)
        canvas.polygon([(52,11),(45,14),(49,20)], light_c, outline, 1)
    elif shape == 5:  # dagger
        canvas.polygon([(32,13),(39,29),(36,41),(28,41),(25,29)], metal, outline, 2)
        canvas.line(32,16,32,38,light_c,2)
        canvas.line(24,41,40,41,gold,3)
        canvas.line(32,42,32,56,dark_c,5)
        canvas.circle(32,55,3,accent_c)
    elif shape == 6:  # hammer
        canvas.line(32,23,32,58,dark_c,7)
        canvas.line(32,28,32,56,gold,2)
        canvas.polygon([(10,10),(25,7),(39,7),(54,11),(51,26),(38,31),(25,29),(11,25)], metal, outline, 3)
        canvas.line(15,15,49,15,light_c,3)
        canvas.circle(32,21,4,accent_c)
    elif shape == 7:  # scythe
        canvas.line(37,18,27,58,dark_c,5)
        canvas.line(37,18,27,58,gold,2)
        canvas.polygon([(34,22),(35,8),(46,5),(55,10),(49,18),(40,16),(36,31)], metal, outline, 2)
        canvas.line(40,12,52,10,light_c,2)
    elif shape == 8:  # twin blades
        canvas.polygon([(16,8),(25,16),(28,35),(23,40),(18,26)], metal, outline, 2)
        canvas.polygon([(48,8),(39,16),(36,35),(41,40),(46,26)], metal, outline, 2)
        canvas.line(22,36,15,55,dark_c,5)
        canvas.line(42,36,49,55,dark_c,5)
        canvas.line(22,36,15,55,gold,2)
        canvas.line(42,36,49,55,gold,2)
    else:  # chain / claw
        canvas.circle(32,17,8,rgba(accent,230),fill=False,thickness=3)
        canvas.circle(32,34,7,rgba(light,230),fill=False,thickness=3)
        canvas.circle(32,50,8,rgba(accent,230),fill=False,thickness=3)
        canvas.line(32,23,32,27,gold,4)
        canvas.line(32,41,32,43,gold,4)
        canvas.polygon([(22,7),(32,3),(42,7),(37,14),(27,14)], metal, outline, 2)

    # Unique runic core, spark points and an index-specific gem cut.
    gem_x = 16 + (index * 7) % 33
    gem_y = 48 + (index % 3)
    canvas.polygon([(gem_x,gem_y-4),(gem_x+4,gem_y),(gem_x,gem_y+4),(gem_x-4,gem_y)],
                   light_c, outline, 1)
    canvas.circle(11 + (index * 3) % 42, 8 + (index * 11) % 45, 1, light_c)
    canvas.circle(52 - (index * 5) % 38, 11 + (index * 7) % 40, 1, accent_c)
    canvas.line(8, 58, 14, 58, rgba(accent, 180), 1)
    canvas.line(50, 5, 56, 5, rgba(light, 180), 1)
    return canvas

def png_chunk(tag, body):
    data = tag + body
    return struct.pack(">I", len(body)) + data + struct.pack(">I", zlib.crc32(data) & 0xffffffff)

def write_png(path, width, height, pixels):
    raw = bytearray()
    for row in pixels:
        raw.append(0)
        for pixel in row:
            raw.extend(pixel)
    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    image = b"\x89PNG\r\n\x1a\n"
    image += png_chunk(b"IHDR", ihdr)
    image += png_chunk(b"IDAT", zlib.compress(bytes(raw), 9))
    image += png_chunk(b"IEND", b"")
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(image)

def make_model(index):
    """Build a clean, thin 3D-backed weapon silhouette using its own 64x64 texture.

    A previous version reused the entire atlas UV on every cuboid face. That made
    every small geometry piece repeat the sprite and produced a tiled/mosaic look.
    The new model draws the full individual weapon sprite only on the two broad
    faces; the narrow edges use a separate solid metal texture.
    """
    texture_name = f"weapon_{index+1:02d}"
    faces = {
        "north": {"uv": [0, 0, 16, 16], "texture": "#layer0"},
        "south": {"uv": [0, 0, 16, 16], "texture": "#layer0"},
        "east": {"uv": [0, 0, 16, 16], "texture": "#edge"},
        "west": {"uv": [0, 0, 16, 16], "texture": "#edge"},
        "up": {"uv": [0, 0, 16, 16], "texture": "#edge"},
        "down": {"uv": [0, 0, 16, 16], "texture": "#edge"},
    }
    return {
        "parent": "minecraft:item/handheld",
        "textures": {
            "layer0": f"cityawakening:item/{texture_name}",
            "edge": "cityawakening:item/weapon_edge"
        },
        "elements": [{
            "from": [1.0, 0.0, 7.45],
            "to": [15.0, 16.0, 8.55],
            "faces": faces
        }]
    }

def main():
    atlas = [[(0,0,0,0) for _ in range(CELL*COLS)] for _ in range(CELL*ROWS)]
    TEXTURE_DIR.mkdir(parents=True, exist_ok=True)
    MODELS.mkdir(parents=True, exist_ok=True)

    for index in range(50):
        icon = weapon_icon(index)
        ox, oy = (index % COLS) * CELL, (index // COLS) * CELL
        for y in range(CELL):
            for x in range(CELL):
                atlas[oy+y][ox+x] = icon.p[y][x]

        # Keep the atlas as a preview sheet, but give each model its own texture.
        # This prevents atlas UV scaling/mipmap bleed between adjacent weapon cells.
        texture_path = TEXTURE_DIR / f"weapon_{index+1:02d}.png"
        write_png(texture_path, CELL, CELL, icon.p)

        model_path = MODELS / f"weapon_{index+1:02d}.json"
        model_path.write_text(json.dumps(make_model(index), ensure_ascii=False, separators=(",", ":")) + "\n", encoding="utf-8")

    write_png(TEXTURE, CELL*COLS, CELL*ROWS, atlas)
    write_png(TEXTURE_DIR / "weapon_edge.png", 16, 16,
              [[rgba((22, 32, 48)) for _ in range(16)] for _ in range(16)])

    (RP / "pack.mcmeta").write_text(json.dumps({
        "pack": {"pack_format": 34, "description": "CITY: AWAKENING - 50 individually textured 3D weapon models"}
    }, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

    lang_dir = RP / "assets" / "minecraft" / "lang"
    lang_dir.mkdir(parents=True, exist_ok=True)
    (lang_dir / "ko_kr.json").write_text(json.dumps({
        "item.minecraft.iron_sword": "CITY 전투 무기",
        "item.minecraft.nether_star": "궁극기 코어",
        "item.minecraft.blaze_rod": "능력 매개체"
    }, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

    print("Generated 50 individual 64x64 weapon textures, a preview atlas, and 50 3D item models.")
    print(f"Atlas preview: {TEXTURE} ({CELL*COLS}x{CELL*ROWS})")
    print(f"Individual weapon textures: {TEXTURE_DIR}/weapon_01.png ... weapon_50.png")

if __name__ == "__main__":
    main()
