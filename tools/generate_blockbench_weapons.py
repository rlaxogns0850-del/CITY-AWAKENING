#!/usr/bin/env python3
"""Build 50 Blockbench-editable, multi-part Java item weapon models for CITY: AWAKENING.

The model and texture format follows the open Blockbench Java Block/Item workflow.
All weapon geometry and artwork are original project assets; Blockbench is credited as
an open-source authoring format/tool, not as the source of third-party weapon assets.
"""
from __future__ import annotations
import base64
import json
import struct
import uuid
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RP = ROOT / "resourcepack"
ASSET = RP / "assets" / "cityawakening"
MODEL_DIR = ASSET / "models" / "item"
TEX_DIR = ASSET / "textures" / "item"
SOURCE_DIR = RP / "blockbench_source"
SWATCH_UV = {"edge": [0, 0, 4, 4], "metal": [4, 0, 8, 4], "accent": [8, 0, 12, 4], "gem": [12, 0, 16, 4]}
NAMESPACE = uuid.UUID("85f6d40e-bf0a-4f67-ae53-88a0c9d99f7c")
ARCHETYPES = ["Arcblade", "Ember Cleaver", "Void Trident", "Astral Staff", "Tempest Bow", "Bloodfang Twin Daggers", "Titan Hammer", "Glacial Reaper", "Rift Crescents", "Venom Flail"]
DISPLAY = {
    "thirdperson_righthand": {"rotation": [0, -90, 55], "translation": [0, 4, 0.5], "scale": [0.85, 0.85, 0.85]},
    "thirdperson_lefthand": {"rotation": [0, 90, -55], "translation": [0, 4, 0.5], "scale": [0.85, 0.85, 0.85]},
    "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
    "firstperson_lefthand": {"rotation": [0, 90, -25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
    "gui": {"rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [0.78, 0.78, 0.78]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
    "fixed": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [0.62, 0.62, 0.62]},
}


def cube_faces(kind: str, sprite: bool = False):
    faces = {}
    for side in ("north", "south", "east", "west", "up", "down"):
        if sprite and side in ("north", "south"):
            faces[side] = {"uv": [0, 0, 16, 16], "texture": "#layer0"}
        else:
            faces[side] = {"uv": SWATCH_UV[kind], "texture": "#swatches"}
    return faces


def build_elements(index: int):
    shape, tier = index % 10, index // 10
    elements = []
    def add(name, x1, y1, z1, x2, y2, z2, material="metal", angle=0, axis="z", origin=None, sprite=False):
        if min(x1, y1, z1) < 0 or max(x2, y2, z2) > 16 or x1 >= x2 or y1 >= y2 or z1 >= z2:
            raise ValueError(f"out-of-bounds or degenerate cuboid in {index+1}: {name} {(x1,y1,z1,x2,y2,z2)}")
        el = {"name": name, "from": [round(v, 3) for v in (x1, y1, z1)], "to": [round(v, 3) for v in (x2, y2, z2)], "faces": cube_faces(material, sprite)}
        if angle:
            if axis not in ("x", "y", "z") or abs(angle) not in (22.5, 45):
                raise ValueError(f"unsupported Java item rotation: {angle} {axis}")
            el["rotation"] = {"angle": angle, "axis": axis, "origin": [round(v, 3) for v in (origin or ((x1+x2)/2, (y1+y2)/2, (z1+z2)/2))], "rescale": True}
        elements.append(el)
    add("Weapon silhouette inlay", 1.0, 0.25, 6.4, 15.0, 15.75, 9.6, "edge", sprite=True)

    if shape == 0:
        add("Fuller spine", 7.15, 5.0, 5.45, 8.85, 15.35, 10.55, "accent")
        add("Left blade bevel", 5.9, 6.2, 6.0, 7.0, 14.0, 10.0, "metal", 22.5, "z", (7.0, 10.0, 8.0))
        add("Right blade bevel", 9.0, 6.2, 6.0, 10.1, 14.0, 10.0, "metal", -22.5, "z", (9.0, 10.0, 8.0))
        add("Cross guard", 2.8, 4.2, 5.7, 13.2, 5.35, 10.3, "metal")
        add("Guard wing left", 2.4, 4.6, 6.0, 4.8, 6.0, 10.0, "accent", 22.5, "z", (3.5,5.2,8))
        add("Guard wing right", 11.2, 4.6, 6.0, 13.6, 6.0, 10.0, "accent", -22.5, "z", (12.5,5.2,8))
        add("Grip core", 7.15, 1.0, 6.0, 8.85, 4.15, 10.0, "edge")
        for y in (1.45, 2.2, 2.95, 3.7): add("Grip wrap", 6.85, y, 5.8, 9.15, y+0.22, 10.2, "accent")
        add("Pommel collar", 6.6, 0.45, 5.7, 9.4, 1.25, 10.3, "metal")
        add("Pommel crystal", 7.1, 0.1, 5.9, 8.9, 0.75, 10.1, "gem")
    elif shape == 1:
        add("Forged haft", 7.1, 0.55, 5.7, 8.9, 11.9, 10.3, "edge")
        for y in (1.4, 2.5, 3.6, 4.7): add("Leather haft binding", 6.75, y, 5.45, 9.25, y+0.34, 10.55, "accent")
        add("Axe socket", 5.9, 10.0, 5.4, 10.1, 13.6, 10.6, "edge")
        add("Axe head body", 2.7, 11.1, 5.6, 13.5, 15.25, 10.4, "metal")
        add("Axe cutting bevel", 1.2, 11.4, 6.0, 4.0, 14.9, 10.0, "accent", 22.5, "z", (3.0,13.0,8))
        add("Axe crown ridge", 4.0, 14.3, 5.8, 12.5, 15.2, 10.2, "gem")
        add("Rear counter spike", 12.0, 12.1, 6.0, 15.0, 13.2, 10.0, "edge", -22.5, "z", (13.5,12.6,8))
        add("Head jewel socket", 6.6, 11.1, 5.1, 9.4, 13.6, 10.9, "accent")
        add("Head core gem", 7.15, 11.55, 5.0, 8.85, 13.0, 11.0, "gem")
        add("Lower ferrule", 6.7, 0.4, 5.6, 9.3, 1.4, 10.4, "metal")
    elif shape == 2:
        add("Trident haft", 7.2, 0.45, 5.8, 8.8, 11.8, 10.2, "edge")
        for y in (1.0, 2.0, 3.0, 4.0): add("Haft ring", 6.8, y, 5.5, 9.2, y+0.24, 10.5, "accent")
        add("Central tine base", 6.1, 10.6, 5.5, 9.9, 12.5, 10.5, "metal")
        add("Central void tine", 7.15, 12.0, 5.7, 8.85, 16.0, 10.3, "gem")
        add("Left tine", 2.9, 11.3, 6.0, 5.3, 15.1, 10.0, "metal", 22.5, "z", (4.2,13.2,8))
        add("Right tine", 10.7, 11.3, 6.0, 13.1, 15.1, 10.0, "metal", -22.5, "z", (11.8,13.2,8))
        add("Left tine energy edge", 3.6, 12.1, 5.65, 4.8, 14.5, 10.35, "accent")
        add("Right tine energy edge", 11.2, 12.1, 5.65, 12.4, 14.5, 10.35, "accent")
        add("Trident crossbar", 3.2, 10.7, 5.7, 12.8, 11.45, 10.3, "edge")
        add("Central socket", 6.25, 10.0, 5.1, 9.75, 12.0, 10.9, "accent")
        add("Socket gem", 7.15, 10.4, 5.0, 8.85, 11.7, 11.0, "gem")
    elif shape == 3:
        add("Staff shaft", 7.0, 0.35, 5.7, 9.0, 12.3, 10.3, "edge")
        for y in (1.2, 2.0, 2.8, 3.6, 4.4, 10.5): add("Staff grip collar", 6.65, y, 5.45, 9.35, y+0.28, 10.55, "accent")
        add("Head pedestal", 5.5, 11.3, 5.4, 10.5, 13.5, 10.6, "metal")
        add("Crystal core", 6.4, 12.0, 5.4, 9.6, 15.4, 10.6, "gem")
        add("Orbital hoop left", 3.9, 12.1, 6.0, 5.7, 15.5, 10.0, "accent", -22.5, "z", (4.8,13.8,8))
        add("Orbital hoop right", 10.3, 12.1, 6.0, 12.1, 15.5, 10.0, "accent", 22.5, "z", (11.2,13.8,8))
        add("Cage bridge", 4.3, 13.3, 5.6, 11.7, 14.0, 10.4, "metal")
        add("Floating shard left", 3.4, 13.2, 5.5, 5.2, 15.0, 10.5, "gem", 22.5, "y", (4.3,14.1,8))
        add("Floating shard right", 10.8, 13.2, 5.5, 12.6, 15.0, 10.5, "gem", -22.5, "y", (11.7,14.1,8))
        add("Lower cap", 6.5, 0.3, 5.5, 9.5, 1.25, 10.5, "metal")
    elif shape == 4:
        add("Bow grip", 6.8, 6.6, 5.5, 9.2, 9.6, 10.5, "edge")
        add("Grip wrap upper", 6.5, 8.2, 5.3, 9.5, 8.65, 10.7, "accent")
        add("Grip wrap lower", 6.5, 6.95, 5.3, 9.5, 7.4, 10.7, "accent")
        add("Upper limb inner", 4.7, 9.0, 5.8, 7.0, 13.4, 10.2, "metal", 22.5, "z", (5.8,11.2,8))
        add("Upper limb outer", 2.0, 12.4, 6.0, 4.7, 15.4, 10.0, "edge", -22.5, "z", (3.3,13.9,8))
        add("Upper limb tip", 1.4, 14.1, 5.8, 3.1, 15.6, 10.2, "gem", 22.5, "z", (2.2,14.8,8))
        add("Lower limb inner", 9.0, 2.6, 5.8, 11.3, 7.0, 10.2, "metal", -22.5, "z", (10.2,4.8,8))
        add("Lower limb outer", 11.2, 0.7, 6.0, 13.7, 3.4, 10.0, "edge", 22.5, "z", (12.4,2.0,8))
        add("Lower limb tip", 12.9, 0.4, 5.8, 14.6, 2.0, 10.2, "gem", -22.5, "z", (13.7,1.2,8))
        add("Bow string", 7.75, 1.0, 6.2, 8.25, 15.0, 9.8, "accent")
        add("Nock", 7.0, 14.7, 5.8, 9.0, 15.7, 10.2, "metal")
    elif shape == 5:
        for side, x in ((-1, 3.2), (1, 10.8)):
            add("Dagger blade core", x, 8.2, 5.7, x+2.0, 15.5, 10.3, "metal")
            add("Dagger edge strip", x-0.45, 9.3, 5.9, x+0.45, 14.9, 10.1, "accent", 22.5*side, "z", (x+0.5,12.0,8))
            add("Dagger guard", x-1.0, 7.4, 5.5, x+3.0, 8.1, 10.5, "edge", 22.5*side, "z", (x+1,7.8,8))
            add("Dagger grip", x+0.35, 3.7, 5.9, x+1.65, 7.35, 10.1, "edge")
            for y in (4.3, 5.4, 6.5): add("Dagger grip binding", x+0.2, y, 5.7, x+1.8, y+0.26, 10.3, "accent")
            add("Dagger pommel", x+0.15, 2.8, 5.6, x+1.85, 3.8, 10.4, "gem")
        add("Twin pommel bridge", 6.0, 2.3, 6.1, 10.0, 3.1, 9.9, "metal")
    elif shape == 6:
        add("Hammer haft", 7.0, 0.45, 5.7, 9.0, 12.1, 10.3, "edge")
        for y in (1.2, 2.3, 3.4, 4.5): add("Hammer grip wrap", 6.65, y, 5.4, 9.35, y+0.32, 10.6, "accent")
        add("Head neck", 5.7, 10.5, 5.3, 10.3, 12.6, 10.7, "edge")
        add("Hammer head", 1.4, 11.8, 5.6, 14.6, 15.2, 10.4, "metal")
        add("Left striking face", 1.0, 12.2, 5.3, 4.0, 14.8, 10.7, "accent")
        add("Right striking face", 12.0, 12.2, 5.3, 15.0, 14.8, 10.7, "edge")
        add("Raised head ridge", 4.0, 14.5, 5.5, 12.0, 15.6, 10.5, "gem")
        add("Core socket", 6.3, 12.1, 5.1, 9.7, 14.6, 10.9, "edge")
        add("Core crystal", 7.1, 12.7, 5.0, 8.9, 14.1, 11.0, "gem")
        add("Haft pommel", 6.5, 0.2, 5.4, 9.5, 1.2, 10.6, "metal")
    elif shape == 7:
        add("Reaper haft", 6.0, 0.55, 5.8, 7.8, 14.0, 10.2, "edge", -22.5, "z", (6.9,7.2,8))
        add("Haft ferrule", 5.5, 1.2, 5.4, 8.3, 2.0, 10.6, "accent")
        add("Crescent base", 7.2, 11.1, 5.5, 11.5, 15.7, 10.5, "metal", -22.5, "z", (9.5,13.3,8))
        add("Crescent outer tip", 10.6, 14.0, 5.7, 15.4, 15.6, 10.3, "edge", 22.5, "z", (13.0,14.8,8))
        add("Crescent inner blade", 8.7, 12.0, 5.3, 13.6, 15.0, 10.7, "accent", -22.5, "z", (11.2,13.5,8))
        add("Blade bevel", 9.8, 13.1, 5.15, 14.4, 14.2, 10.85, "gem", 22.5, "z", (12.1,13.6,8))
        add("Blade socket", 7.3, 10.5, 5.2, 10.2, 12.4, 10.8, "edge")
        add("Socket gem", 8.0, 10.9, 5.05, 9.5, 12.0, 10.95, "gem")
        add("Lower grip collar", 5.5, 4.0, 5.45, 8.3, 4.85, 10.55, "accent")
    elif shape == 8:
        for side, x in ((-1, 2.0), (1, 11.2)):
            add("Crescent handle", x, 1.2, 5.6, x+1.8, 6.4, 10.4, "edge")
            for y in (2.0, 3.2, 4.4): add("Crescent handle band", x-0.25, y, 5.4, x+2.05, y+0.24, 10.6, "accent")
            add("Crescent root", x-0.6, 6.0, 5.5, x+2.4, 8.4, 10.5, "metal", 22.5*side, "z", (x+0.9,7.2,8))
            add("Crescent mid", x-0.2, 8.0, 5.7, x+2.8, 11.2, 10.3, "edge", 22.5*side, "z", (x+1.2,9.5,8))
            add("Crescent tip", x+0.8, 10.6, 5.8, x+3.4, 14.6, 10.2, "gem", 22.5*side, "z", (x+2.1,12.5,8))
        add("Central rift core", 6.5, 6.4, 5.1, 9.5, 9.2, 10.9, "accent")
        add("Central crystal", 7.25, 7.1, 5.0, 8.75, 8.5, 11.0, "gem")
    else:
        add("Flail handle", 6.7, 0.4, 5.8, 8.5, 5.7, 10.2, "edge")
        for y in (1.1, 2.2, 3.3, 4.4): add("Flail grip bands", 6.4, y, 5.5, 8.8, y+0.25, 10.5, "accent")
        add("Chain link lower", 7.15, 5.4, 5.9, 8.05, 7.8, 10.1, "metal", 22.5, "z", (7.6,6.6,8))
        add("Chain link middle", 7.4, 7.2, 5.8, 9.6, 9.6, 10.2, "accent", -22.5, "z", (8.5,8.4,8))
        add("Chain link upper", 8.0, 9.2, 5.9, 9.0, 11.4, 10.1, "metal", 22.5, "z", (8.5,10.3,8))
        add("Flail head core", 5.4, 11.0, 5.3, 11.6, 15.2, 10.7, "edge")
        add("Flail head shell", 6.0, 11.6, 5.0, 11.0, 14.7, 11.0, "metal")
        add("Flail core gem", 7.1, 12.2, 4.9, 9.0, 14.3, 11.1, "gem")
        for name, box, angle, origin in [("Spike north", (7.2,14.6,6.4,8.8,16.0,9.6), 0, None), ("Spike left", (4.2,12.5,6.4,6.0,13.5,9.6), -22.5, (5.0,13.0,8)), ("Spike right", (11.0,12.5,6.4,12.8,13.5,9.6), 22.5, (12.0,13.0,8)), ("Spike lower", (7.2,10.2,6.4,8.8,11.7,9.6), 0, None)]:
            add(name, *box, "accent", angle, "z", origin)

    if tier >= 1:
        add("Tier I side stud left", 4.9, 7.4, 5.0, 5.8, 8.2, 11.0, "accent")
        add("Tier I side stud right", 10.2, 7.4, 5.0, 11.1, 8.2, 11.0, "accent")
    if tier >= 2:
        y = 13.6 + (shape % 2) * 0.35
        add("Tier II crown crystal", 7.0, y, 4.9, 9.0, min(15.8, y+1.7), 11.1, "gem")
        add("Tier II rune plate", 6.0, 9.1, 5.3, 10.0, 9.8, 10.7, "accent", 22.5, "y", (8,9.45,8))
    if tier >= 3:
        add("Tier III left wing", 3.0, 13.7, 5.4, 5.0, 15.4, 10.6, "gem", 22.5, "z", (4.0,14.5,8))
        add("Tier III right wing", 11.0, 13.7, 5.4, 13.0, 15.4, 10.6, "gem", -22.5, "z", (12.0,14.5,8))
    if tier >= 4:
        shift = (shape % 3) * 0.25
        add("Tier IV mythic crest", 6.0, 14.2-shift, 4.8, 10.0, 15.8, 11.2, "gem", 22.5, "y", (8,15.0,8))
        add("Tier IV lower sigil", 6.7, 2.0+shift, 5.0, 9.3, 2.8+shift, 11.0, "accent")

    jewel_y = [8.5, 12.1, 10.8, 13.8, 7.8, 6.5, 13.0, 11.6, 7.8, 13.0][shape]
    jewel_x = [8.0, 8.0, 8.0, 8.0, 8.0, 8.0, 8.0, 10.0, 8.0, 8.0][shape]
    w = 0.65 + tier * 0.12
    add("Signature jewel bezel", jewel_x-w-0.45, jewel_y-w, 4.95, jewel_x+w+0.45, jewel_y+w, 11.05, "edge")
    add("Signature jewel", jewel_x-w, jewel_y-w, 4.8, jewel_x+w, jewel_y+w, 11.2, "gem")
    return elements


def png_read_rgba(path: Path):
    raw = path.read_bytes()
    if raw[:8] != b"\x89PNG\r\n\x1a\n": raise ValueError(f"Not PNG: {path}")
    pos, compressed = 8, bytearray()
    width = height = bit_depth = color_type = None
    while pos < len(raw):
        length = struct.unpack(">I", raw[pos:pos+4])[0]
        tag, body = raw[pos+4:pos+8], raw[pos+8:pos+8+length]
        if tag == b"IHDR":
            width, height, bit_depth, color_type, comp, filt, interlace = struct.unpack(">IIBBBBB", body)
            if bit_depth != 8 or color_type != 6 or interlace != 0: raise ValueError(f"Expected RGBA PNG: {path}")
        elif tag == b"IDAT": compressed.extend(body)
        pos += 12 + length
    pixels = zlib.decompress(compressed)
    stride = width * 4
    if len(pixels) != height * (stride+1) or any(pixels[y*(stride+1)] != 0 for y in range(height)): raise ValueError(f"Unexpected PNG data: {path}")
    return width, height, [pixels[y*(stride+1)+1:(y+1)*(stride+1)] for y in range(height)]


def png_write_rgba(path: Path, width: int, height: int, rows):
    def chunk(tag, data):
        body = tag + data
        return struct.pack(">I", len(data)) + body + struct.pack(">I", zlib.crc32(body) & 0xffffffff)
    raw = b"".join(b"\0" + bytes(row) for row in rows)
    data = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0))
    data += chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b"")
    path.write_bytes(data)


def downsample_64_to_16(path: Path):
    w, h, rows = png_read_rgba(path)
    if (w, h) != (64, 64): raise ValueError(f"Expected 64x64 sprite: {path}")
    out = []
    for y in range(16):
        row = bytearray()
        for x in range(16): row.extend(rows[y*4][x*4:x*4+4])
        out.append(row)
    tmp = path.parent / (path.stem + "_bb16.png")
    png_write_rgba(tmp, 16, 16, out)
    return tmp


def model_json(index: int, elements):
    name = f"weapon_{index+1:02d}"
    return {"parent": "minecraft:item/handheld", "textures": {"layer0": f"cityawakening:item/{name}", "swatches": f"cityawakening:item/{name}_materials"}, "gui_light": "front", "display": DISPLAY, "elements": elements}


def bbmodel_json(index: int, elements, sprite_path: Path, swatch_path: Path):
    name = f"weapon_{index+1:02d}"
    sprite_raw = sprite_path.read_bytes()
    sprite_width, sprite_height = struct.unpack(">II", sprite_raw[16:24])
    sprite_data = "data:image/png;base64," + base64.b64encode(sprite_raw).decode("ascii")
    swatch_raw = swatch_path.read_bytes()
    swatch_width, swatch_height = struct.unpack(">II", swatch_raw[16:24])
    swatch_data = "data:image/png;base64," + base64.b64encode(swatch_raw).decode("ascii")
    el_out, outliner = [], []
    for ei, el in enumerate(elements):
        uid = str(uuid.uuid5(NAMESPACE, f"{name}:{ei}:{el['name']}"))
        outliner.append(uid)
        rot, origin = [0, 0, 0], [8, 8, 8]
        if "rotation" in el:
            r = el["rotation"]
            rot[{"x":0,"y":1,"z":2}[r["axis"]]] = r["angle"]
            origin = r["origin"]
        faces = {side: {"uv": face["uv"], "texture": 0 if face["texture"] == "#layer0" else 1} for side, face in el["faces"].items()}
        el_out.append({"name": el["name"], "uuid": uid, "type": "cube", "from": el["from"], "to": el["to"], "origin": origin, "rotation": rot, "autouv": 0, "color": 0, "shade": True, "faces": faces})
    def tex(tex_id, tex_name, data, pixel_width, pixel_height):
        return {"uuid": str(uuid.uuid5(NAMESPACE, f"{name}:texture:{tex_id}")), "id": tex_id, "name": tex_name, "folder": "", "namespace": "cityawakening", "path": "", "relative_path": "", "particle": False, "visible": True, "mode": "bitmap", "saved": False, "width": pixel_width, "height": pixel_height, "uv_width": 16, "uv_height": 16, "source": data, "internal": True}
    return {"meta": {"format_version": "5.0", "model_format": "java_block", "box_uv": False}, "name": f"CITY AWAKENING {ARCHETYPES[index%10]} {['Standard','Refined','Arcane','Legendary','Mythic'][index//10]}", "model_identifier": name, "parent": "minecraft:item/handheld", "java_block_version": "1.9.0", "resolution": {"width": 16, "height": 16}, "ambientocclusion": True, "elements": el_out, "groups": [], "outliner": outliner, "textures": [tex("layer0", f"{name}.png", sprite_data, sprite_width, sprite_height), tex("swatches", f"{name}_materials.png", swatch_data, swatch_width, swatch_height)], "display": DISPLAY}


def main():
    MODEL_DIR.mkdir(parents=True, exist_ok=True)
    SOURCE_DIR.mkdir(parents=True, exist_ok=True)
    summary = []
    for index in range(50):
        name = f"weapon_{index+1:02d}"
        elements = build_elements(index)
        (MODEL_DIR / f"{name}.json").write_text(json.dumps(model_json(index, elements), ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
        bb = bbmodel_json(index, elements, TEX_DIR / f"{name}.png", TEX_DIR / f"{name}_materials.png")
        (SOURCE_DIR / f"{name}.bbmodel").write_text(json.dumps(bb, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
        summary.append({"name": name, "archetype": ARCHETYPES[index%10], "tier": index//10, "elements": len(elements), "rotated": sum("rotation" in e for e in elements)})
    readme = """# CITY: AWAKENING — Blockbench weapon source files

This folder contains 50 editable Blockbench .bbmodel projects for the weapon set.
Open a file in Blockbench with File → Open Model. The files use the java_block
project format and carry the original 64×64 weapon art plus 16×16 material swatches
as embedded images on a 16×16 UV canvas, so they are portable and retain the original
game texture detail. The matching Minecraft Java item model JSON files are
in `../assets/cityawakening/models/item/`.

## Authoring basis and licensing
- Blockbench is an open-source low-poly model editor. Its source code is GPL-3.0.
- Its Java Block/Item format is used here as the modeling/export workflow reference.
- Weapon geometry and weapon artwork in this folder are original CITY: AWAKENING assets;
  they were not copied from third-party weapon packs. Blockbench-generated assets are
  the creator's own according to the Blockbench project license notice.
- This project does not redistribute Blockbench's application source or binary.

References: https://github.com/JannisX11/blockbench
https://blockbench.net/wiki/docs/bbmodel/
https://blockbench.net/wiki/blockbench/formats/
"""
    (SOURCE_DIR / "README.md").write_text(readme, encoding="utf-8")
    print(f"Generated {len(summary)} Blockbench projects and Minecraft models")
    print(f"Elements: min={min(s['elements'] for s in summary)}, max={max(s['elements'] for s in summary)}, rotated-models={sum(s['rotated']>0 for s in summary)}")

if __name__ == "__main__":
    main()
