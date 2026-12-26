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
TIER_NAMES = ["STANDARD", "REFINED", "ARCANE", "LEGENDARY", "MYTHIC"]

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

def shade(rgb, amount):
    return tuple(max(0, min(255, int(c + amount))) for c in rgb)


def draw_gem(canvas, x, y, radius, accent, dark, light):
    canvas.polygon([(x, y-radius), (x+radius, y), (x, y+radius), (x-radius, y)],
                   rgba(accent), rgba(dark), 2)
    canvas.polygon([(x, y-radius+2), (x-2, y), (x, y+radius-2), (x+2, y)],
                   rgba(light), None)
    canvas.put(x-1, y-1, rgba((255, 255, 255)))


def wrap_grip(canvas, x, y0, y1, dark, gold, light, width=5):
    canvas.line(x, y0, x, y1, rgba(dark), width+2)
    canvas.line(x, y0, x, y1, rgba(shade(dark, 20)), width)
    for y in range(y0+2, y1-1, 5):
        canvas.line(x-2, y, x+2, y+3, rgba(gold), 1)
    canvas.line(x-1, y0+1, x-1, y1-2, rgba(light, 190), 1)


def draw_blade(canvas, points, accent, dark, light, tier):
    canvas.polygon(points, rgba((194, 211, 229)), rgba(dark), 3)
    if len(points) >= 5:
        canvas.polygon(points[:4], rgba((213, 229, 244)), None)
    canvas.line(points[0][0], points[0][1]+2, points[-1][0], points[-1][1]-1,
                rgba(light), 1)
    if tier >= 1:
        canvas.line(points[0][0]+1, points[0][1]+4, points[-1][0]+1,
                    points[-1][1]-2, rgba(accent), 1)
    if tier >= 2:
        mid = points[len(points)//2]
        draw_gem(canvas, mid[0], mid[1], 3, accent, dark, light)


def draw_tier_aura(canvas, accent, dark, light, tier):
    a, g = rgba(accent, 185), rgba(light, 220)
    if tier == 1:
        canvas.polygon([(7,19),(13,13),(18,22),(13,28)], a, rgba(dark), 1)
        canvas.polygon([(57,19),(51,13),(46,22),(51,28)], a, rgba(dark), 1)
    elif tier == 2:
        draw_gem(canvas, 11, 15, 4, accent, dark, light)
        draw_gem(canvas, 53, 15, 4, accent, dark, light)
        draw_gem(canvas, 11, 49, 3, accent, dark, light)
        draw_gem(canvas, 53, 49, 3, accent, dark, light)
    elif tier == 3:
        canvas.line(7,13,15,5,a,2); canvas.line(57,13,49,5,a,2)
        canvas.line(7,49,15,58,g,2); canvas.line(57,49,49,58,g,2)
        canvas.circle(11,11,3,g); canvas.circle(53,11,3,g)
    elif tier == 4:
        canvas.polygon([(16,8),(22,13),(27,3),(32,12),(37,3),(42,13),(48,8),
                        (42,19),(22,19)], a, rgba(dark), 2)
        canvas.line(4,29,13,25,g,2); canvas.line(60,29,51,25,g,2)
        canvas.circle(9,39,2,a); canvas.circle(55,39,2,a)
        draw_gem(canvas, 32, 28, 4, accent, dark, light)


def weapon_icon(index):
    shape, tier = index % 10, index // 10
    accent, dark, light = PALETTES[shape]
    gold = (255, 211, 125)
    metal = (194, 211, 229)
    glow = tuple(min(255, int((accent[i] + light[i]) / 2 + 34)) for i in range(3))
    c = Canvas()
    draw_tier_aura(c, accent, dark, glow, tier)

    if shape == 0:  # ARC BLADE - long split-edge energy sword
        draw_blade(c, [(32,3),(40,20),(37,38),(32,45),(27,38),(24,20)],
                   accent, dark, light, tier)
        c.polygon([(20,39),(28,41),(32,38),(36,41),(44,39),(47,43),
                   (36,47),(32,44),(28,47),(17,43)], rgba(gold), rgba(dark), 2)
        wrap_grip(c,32,44,58,dark,gold,light,6)
        draw_gem(c,32,43,3,accent,dark,light)
        c.polygon([(27,57),(32,62),(37,57),(32,54)],rgba(gold),rgba(dark),2)
    elif shape == 1:  # EMBER CLEAVER - hooked heavy axe
        wrap_grip(c,34,18,59,dark,gold,light,6)
        c.polygon([(30,14),(40,6),(53,7),(60,15),(56,29),(48,37),
                   (36,33),(30,25)],rgba(metal),rgba(dark),3)
        c.polygon([(39,10),(52,10),(56,16),(52,27),(46,32),(40,27)],rgba(shade(metal,15)),None)
        c.polygon([(52,9),(60,15),(57,29),(50,35),(54,21)],rgba(light),None)
        c.polygon([(30,17),(22,13),(18,20),(29,27)],rgba(gold),rgba(dark),2)
        c.line(43,13,51,20,rgba(accent),2)
        draw_gem(c,44,22,5,accent,dark,light)
        c.line(34,30,34,55,rgba(light),1)
    elif shape == 2:  # VOID TRIDENT - three prongs and a crystal socket
        wrap_grip(c,32,20,60,dark,gold,light,5)
        c.line(23,7,23,22,rgba(dark),6); c.line(23,7,23,20,rgba(accent),3)
        c.line(41,7,41,22,rgba(dark),6); c.line(41,7,41,20,rgba(accent),3)
        draw_blade(c,[(32,2),(38,14),(36,25),(28,25),(26,14)],accent,dark,light,tier)
        c.polygon([(19,5),(23,1),(27,8),(25,14),(21,13)],rgba(metal),rgba(dark),1)
        c.polygon([(37,8),(41,1),(45,5),(43,14),(39,13)],rgba(metal),rgba(dark),1)
        c.line(23,21,32,28,rgba(light),2); c.line(41,21,32,28,rgba(light),2)
        draw_gem(c,32,26,4,accent,dark,light)
        c.line(27,34,37,34,rgba(gold),3)
    elif shape == 3:  # ASTRAL STAFF - orbital crystal cage and rune rings
        wrap_grip(c,32,16,61,dark,gold,light,6)
        c.circle(32,11,15,rgba(gold),fill=False,thickness=2)
        c.circle(32,11,11,rgba(accent),fill=False,thickness=2)
        draw_gem(c,32,10,10,accent,dark,light)
        draw_gem(c,18,12,3,accent,dark,light)
        draw_gem(c,46,12,3,accent,dark,light)
        draw_gem(c,32,31,4,accent,dark,light)
        c.line(21,20,27,25,rgba(gold),2); c.line(43,20,37,25,rgba(gold),2)
        c.polygon([(27,58),(32,62),(37,58),(32,54)],rgba(gold),rgba(dark),1)
    elif shape == 4:  # TEMPEST BOW - curved limbs, taut string and nocked arrow
        c.line(28,5,20,13,rgba(dark),7); c.line(20,13,15,27,rgba(dark),7)
        c.line(15,27,18,42,rgba(dark),7); c.line(18,42,29,58,rgba(dark),7)
        c.line(28,5,20,13,rgba(metal),3); c.line(20,13,15,27,rgba(accent),3)
        c.line(15,27,18,42,rgba(accent),3); c.line(18,42,29,58,rgba(metal),3)
        c.line(28,5,29,58,rgba(light),1)
        c.polygon([(29,25),(35,29),(38,34),(33,39),(28,34)],rgba(gold),rgba(dark),2)
        draw_gem(c,33,33,4,accent,dark,light)
        c.line(21,17,45,43,rgba(light),2)
        c.line(34,31,58,7,rgba(dark),4); c.line(34,31,58,7,rgba(gold),2)
        c.polygon([(60,4),(53,8),(57,13)],rgba(light),rgba(dark),1)
        c.polygon([(36,29),(30,25),(33,33)],rgba(accent),rgba(dark),1)
    elif shape == 5:  # BLOODFANG - twin hooked daggers
        for side in (-1,1):
            x=32+side*13
            draw_blade(c,[(x,5),(x+side*5,19),(x+side*3,34),(x,38),
                          (x-side*3,34),(x-side*4,19)],accent,dark,light,tier)
            c.polygon([(x-side*6,37),(x,40),(x+side*6,37),(x+side*4,43),
                       (x,45),(x-side*4,43)],rgba(gold),rgba(dark),2)
            wrap_grip(c,x,43,59,dark,gold,light,4)
            c.polygon([(x-3,58),(x,62),(x+3,58),(x,55)],rgba(accent),rgba(dark),1)
        draw_gem(c,32,47,4,accent,dark,light)
    elif shape == 6:  # TITAN HAMMER - broad block head with a radiant core
        wrap_grip(c,32,17,60,dark,gold,light,7)
        c.polygon([(7,9),(15,5),(49,5),(57,9),(55,27),(48,32),
                   (16,32),(9,27)],rgba(metal),rgba(dark),3)
        c.polygon([(8,10),(15,8),(19,25),(12,27)],rgba(light),None)
        c.polygon([(48,8),(56,10),(52,27),(45,25)],rgba(shade(metal,-30)),None)
        c.rect(20,11,44,25,rgba(dark)); c.rect(22,13,42,23,rgba(accent))
        c.rect(24,14,40,18,rgba(glow))
        draw_gem(c,32,18,6,accent,dark,light)
        c.line(32,33,32,56,rgba(light),2)
    elif shape == 7:  # GLACIAL REAPER - crescent scythe with a cold cutting edge
        c.line(39,17,27,60,rgba(dark),7); c.line(39,17,27,60,rgba(gold),3)
        for y in range(31,57,7): c.line(30,y,35,y+2,rgba(light),1)
        c.polygon([(39,27),(43,14),(55,5),(61,6),(56,18),(49,28),
                   (39,34),(31,31),(40,25),(49,17),(54,10),(46,14)],
                  rgba(metal),rgba(dark),3)
        c.polygon([(44,24),(51,15),(56,9),(52,19),(45,28),(38,31)],rgba(light),None)
        c.line(41,26,53,10,rgba(accent),2)
        draw_gem(c,40,28,4,accent,dark,light)
        c.line(30,49,36,51,rgba(gold),3)
    elif shape == 8:  # RIFT CRESCENTS - dual curved blades
        c.polygon([(17,5),(25,11),(26,22),(22,34),(13,41),(8,38),
                   (16,30),(19,20),(16,12)],rgba(metal),rgba(dark),3)
        c.polygon([(47,5),(39,11),(38,22),(42,34),(51,41),(56,38),
                   (48,30),(45,20),(48,12)],rgba(metal),rgba(dark),3)
        c.line(18,9,20,24,rgba(light),2); c.line(46,9,44,24,rgba(light),2)
        c.line(18,22,12,36,rgba(accent),2); c.line(46,22,52,36,rgba(accent),2)
        c.polygon([(20,37),(27,41),(27,47),(22,52),(17,48)],rgba(gold),rgba(dark),2)
        c.polygon([(44,37),(37,41),(37,47),(42,52),(47,48)],rgba(gold),rgba(dark),2)
        wrap_grip(c,22,46,60,dark,gold,light,4); wrap_grip(c,42,46,60,dark,gold,light,4)
        draw_gem(c,32,47,4,accent,dark,light)
    else:  # VENOM FLAIL - linked chain and a spiked energy mace
        c.circle(31,8,6,rgba(metal),fill=False,thickness=2)
        c.circle(33,19,5,rgba(accent),fill=False,thickness=2)
        c.line(31,13,33,15,rgba(gold),3)
        c.circle(34,29,5,rgba(metal),fill=False,thickness=2)
        c.line(32,33,34,37,rgba(gold),3); c.line(34,37,35,41,rgba(dark),3)
        c.circle(35,48,10,rgba(dark)); c.circle(35,48,8,rgba(metal))
        c.circle(35,48,5,rgba(accent)); c.circle(33,45,2,rgba(light))
        for dx,dy in [(-12,0),(12,0),(0,-12),(0,12),(-8,-8),(8,-8),(-8,8),(8,8)]:
            c.polygon([(35+dx,48+dy),(35+int(dx*.65),48+int(dy*.65)),
                       (35+int(dx*.55)-2,48+int(dy*.55)-2)],rgba(gold),rgba(dark),1)
        wrap_grip(c,25,53,62,dark,gold,light,5)
    if tier == 1:
        draw_gem(c,32,7,3,accent,dark,light)
    elif tier == 2:
        draw_gem(c,32,7,4,accent,dark,light)
        c.line(24,31,40,31,rgba(glow),1)
    elif tier == 3:
        draw_gem(c,32,7,5,accent,dark,light)
        c.line(22,31,42,31,rgba(glow),2)
        c.line(25,35,39,35,rgba(accent),1)
    elif tier == 4:
        draw_gem(c,32,7,6,accent,dark,light)
        c.line(19,31,45,31,rgba(glow),2)
        c.line(22,35,42,35,rgba(accent),2)
        c.circle(32,31,10,rgba(glow,90),fill=False,thickness=1)
    return c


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

def face(texture, uv):
    return {"uv": uv, "texture": texture}


def part(x1, y1, z1, x2, y2, z2, kind):
    uv = {"edge": [0, 0, 4, 4], "metal": [4, 0, 8, 4],
          "accent": [8, 0, 12, 4], "gem": [12, 0, 16, 4]}
    side = face("#swatches", uv[kind])
    return {
        "from": [x1, y1, z1],
        "to": [x2, y2, z2],
        "faces": {name: dict(side) for name in
                  ("north", "south", "east", "west", "up", "down")}
    }


def extra_geometry(shape, tier):
    """Add weapon-specific guard plates, crystal sockets, caps and raised bevels."""
    e = []
    add = e.append
    if shape == 0:  # sword guard, fuller socket and pommel
        add(part(3,3.2,6.1,13,4.6,9.9,"metal"))
        add(part(6.5,4.1,5.9,9.5,6.1,10.1,"gem" if tier >= 2 else "accent"))
        add(part(7,0.2,6.4,9,1.8,9.6,"accent"))
    elif shape == 1:  # axe head and rear counterweight
        add(part(3.5,10.5,6,6,15,10,"metal"))
        add(part(6,12,6.1,13,14,9.9,"accent"))
        add(part(10.8,11,5.8,13.6,14,10.2,"gem" if tier >= 3 else "edge"))
    elif shape == 2:  # three trident prongs
        add(part(3.1,12.5,6,4.6,16,10,"metal"))
        add(part(7.1,12,5.8,8.9,16,10.2,"gem" if tier >= 2 else "accent"))
        add(part(11.4,12.5,6,12.9,16,10,"metal"))
        add(part(4,11.5,6.5,12,12.7,9.5,"accent"))
    elif shape == 3:  # staff crystal cage and grip rings
        add(part(5.7,11.7,5.7,10.3,15.7,10.3,"gem"))
        add(part(6,10.8,6,10,11.9,10,"accent"))
        add(part(6.5,7.3,6.2,9.5,8,9.8,"metal"))
        add(part(7,1,6.2,9,2,9.8,"accent"))
    elif shape == 4:  # bow limb tips and raised grip
        add(part(2.7,8.8,6,4.6,13.2,10,"accent"))
        add(part(5.6,5.2,5.9,8.8,10.4,10.1,"metal"))
        add(part(11.3,4.3,6,13.2,8,10,"gem" if tier >= 2 else "accent"))
        add(part(8.8,13.1,6.3,13.4,14,9.7,"metal"))
    elif shape == 5:  # twin dagger guards and pommels
        for x in (3.5,10.8):
            add(part(x,3.4,6.1,x+2.2,4.5,9.9,"metal"))
            add(part(x+0.4,0.2,6.3,x+1.8,1.5,9.7,"accent"))
        add(part(7.1,4.2,5.9,8.9,6.2,10.1,"gem"))
    elif shape == 6:  # hammer head end caps and central core
        add(part(1,11.2,5.7,4.1,15.5,10.3,"metal"))
        add(part(11.9,11.2,5.7,15,15.5,10.3,"metal"))
        add(part(5,12,6,11,15.2,10,"accent"))
        add(part(7,12.7,5.8,9,14.5,10.2,"gem"))
    elif shape == 7:  # scythe crescent spine and ferrule
        add(part(3,11.5,5.8,6,15,10.2,"metal"))
        add(part(5,12.8,6,11,14.3,10,"accent"))
        add(part(7.2,8,6.2,9,10.1,9.8,"gem" if tier >= 3 else "metal"))
    elif shape == 8:  # twin crescent blades and grips
        add(part(1.7,10.7,5.8,4,14.8,10.2,"metal"))
        add(part(12,10.7,5.8,14.3,14.8,10.2,"metal"))
        add(part(3.8,3,6.1,5.6,6,9.9,"accent"))
        add(part(10.4,3,6.1,12.2,6,9.9,"accent"))
        add(part(7,5.3,5.9,9,7.2,10.1,"gem"))
    else:  # flail chain links and spiked weighted head
        add(part(6.6,11.8,6.1,9.4,14.7,9.9,"metal"))
        add(part(5,5,5.6,11,10.8,10.4,"edge"))
        add(part(6,6,5.2,10,9.8,10.8,"gem" if tier >= 3 else "accent"))
        add(part(7.1,0,6.2,8.9,2,9.8,"metal"))
    # Each tier receives extra, genuinely separate block geometry.
    if tier >= 1:
        add(part(1.2,7.2,6.2,2.6,9,9.8,"accent"))
        add(part(13.4,7.2,6.2,14.8,9,9.8,"accent"))
    if tier >= 2:
        add(part(6.8,8,6,9.2,9.7,10,"gem"))
    if tier >= 3:
        add(part(5,14.1,5.9,6.5,16,10.1,"accent"))
        add(part(9.5,14.1,5.9,11,16,10.1,"accent"))
    if tier >= 4:
        add(part(7.2,14.2,5.3,8.8,16,10.7,"gem"))
    return e


def make_model(index):
    """Build a weapon-specific layered cuboid model with a 64x64 front/back sprite."""
    shape, tier = index % 10, index // 10
    name = f"weapon_{index+1:02d}"
    main = part(0.8,0.0,7.25,15.2,16.0,8.75,"edge")
    main["faces"]["north"] = face("#layer0",[0,0,16,16])
    main["faces"]["south"] = face("#layer0",[0,0,16,16])
    elements = [main]
    elements.extend(extra_geometry(shape,tier))
    return {
        "parent": "minecraft:item/handheld",
        "textures": {
            "layer0": f"cityawakening:item/{name}",
            "swatches": f"cityawakening:item/{name}_materials"
        },
        "elements": elements
    }

def draw_medical_supply_icons():
    """Original 64x64 pixel-art icons for instant-heal combat supplies."""
    bandage = Canvas()
    bandage.polygon([(8,30),(29,8),(56,34),(35,57)], rgba((238,242,244)), rgba((34,48,65)), 3)
    bandage.polygon([(12,29),(30,12),(51,33),(34,52)], rgba((255,255,255)), None)
    for n in range(4):
        bandage.line(17+n*7,30-n*6,34+n*5,47-n*5,rgba((174,190,202)),1)
    bandage.polygon([(28,27),(35,27),(35,34),(42,34),(42,41),(35,41),(35,48),(28,48),(28,41),(21,41),(21,34),(28,34)], rgba((210,54,66)), rgba((120,29,44)), 1)
    bandage.put(30,29,rgba((255,255,255)))

    medkit = Canvas()
    medkit.rect(10,18,54,52,rgba((20,43,57)))
    medkit.rect(12,20,52,50,rgba((28,104,114)))
    medkit.rect(14,22,50,48,rgba((48,151,154)))
    medkit.rect(23,10,41,19,rgba((20,43,57)))
    medkit.rect(25,12,39,17,rgba((28,104,114)))
    medkit.rect(26,13,38,16,rgba((171,205,207)))
    medkit.rect(27,25,37,45,rgba((210,220,224)))
    medkit.rect(28,26,36,44,rgba((247,248,240)))
    medkit.rect(20,32,44,38,rgba((210,220,224)))
    medkit.rect(21,33,43,37,rgba((247,248,240)))
    medkit.rect(12,20,17,25,rgba((101,68,30)))
    medkit.rect(13,21,16,24,rgba((255,210,92)))
    medkit.rect(47,20,52,25,rgba((101,68,30)))
    medkit.rect(48,21,51,24,rgba((255,210,92)))
    medkit.line(16,51,48,51,rgba((116,210,195)),1)

    injector = Canvas()
    injector.polygon([(10,45),(17,52),(44,24),(37,17)],rgba((205,218,226)),rgba((40,54,70)),2)
    injector.polygon([(18,48),(24,43),(43,24),(37,18)],rgba((235,241,243)),None)
    injector.polygon([(28,37),(34,42),(43,31),(37,25)],rgba((206,52,66)),rgba((112,31,49)),1)
    injector.line(42,22,55,9,rgba((198,211,219)),2)
    injector.line(54,10,59,5,rgba((47,57,72)),1)
    injector.line(12,48,6,55,rgba((42,54,70)),2)
    injector.line(14,39,22,47,rgba((64,91,111)),2)
    injector.line(28,25,34,31,rgba((255,255,255)),1)
    injector.rect(7,35,14,43,rgba((79,58,33)))
    injector.rect(8,36,13,42,rgba((245,192,78)))
    return {"supply_bandage": bandage, "supply_medkit": medkit, "supply_injector": injector}


def write_medical_supply_resources():
    models_dir = OUT / "models" / "item"
    vanilla_models = RP / "assets" / "minecraft" / "models" / "item"
    models_dir.mkdir(parents=True, exist_ok=True)
    vanilla_models.mkdir(parents=True, exist_ok=True)
    icons = draw_medical_supply_icons()
    model_ids = {
        "supply_bandage": ("paper", 501),
        "supply_medkit": ("honey_bottle", 502),
        "supply_injector": ("glass_bottle", 503),
    }
    for name, icon in icons.items():
        write_png(TEXTURE_DIR / f"{name}.png", 64, 64, icon.p)
        (models_dir / f"{name}.json").write_text(json.dumps({
            "parent": "minecraft:item/generated",
            "textures": {"layer0": f"cityawakening:item/{name}"},
            "display": {
                "thirdperson_righthand": {"rotation": [0, -90, 55], "translation": [0, 4, 0.5], "scale": [0.85, 0.85, 0.85]},
                "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13], "scale": [0.75, 0.75, 0.75]},
                "gui": {"rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [0.9, 0.9, 0.9]},
                "ground": {"translation": [0, 2, 0], "scale": [0.6, 0.6, 0.6]}
            }
        }, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    for base_item in ("paper", "honey_bottle", "glass_bottle"):
        data = {
            "parent": "minecraft:item/generated",
            "textures": {"layer0": f"minecraft:item/{base_item}"},
            "overrides": []
        }
        for name, (material_item, cmd) in model_ids.items():
            if material_item == base_item:
                data["overrides"].append({
                    "predicate": {"custom_model_data": cmd},
                    "model": f"cityawakening:item/{name}"
                })
        (vanilla_models / f"{base_item}.json").write_text(
            json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")




def armor_layer_texture(material, layer, overlay=False):
    """Create 64x32 vanilla armor UV textures for the four CITY class materials."""
    c = Canvas(64, 32)
    palettes = {
        "iron": ((62, 88, 112), (25, 39, 57), (155, 204, 225), (245, 194, 82)),
        "chainmail": ((63, 67, 76), (24, 28, 36), (147, 158, 173), (235, 105, 66)),
        "leather": ((220, 220, 220), (132, 132, 132), (255, 255, 255), (180, 180, 180)),
        "gold": ((194, 151, 48), (92, 62, 22), (255, 222, 119), (245, 245, 224)),
    }
    base, dark, light, accent = palettes[material]
    regions = [
        (0, 0, 15, 15), (16, 0, 39, 15), (40, 0, 55, 15),
        (0, 16, 15, 31), (16, 16, 31, 31), (32, 16, 47, 31), (48, 16, 63, 31),
    ]
    for index, (x0, y0, x1, y1) in enumerate(regions):
        if overlay:
            # Leather overlays stay transparent except for tactical panels and trim.
            c.rect(x0 + 2, y0 + 2, x1 - 2, y0 + 3, rgba(dark))
            c.rect(x0 + 2, y1 - 3, x1 - 2, y1 - 2, rgba(dark))
            c.line(x0 + 2, y0 + 4, x0 + 2, y1 - 4, rgba(accent), 1)
            c.line(x1 - 2, y0 + 4, x1 - 2, y1 - 4, rgba(accent), 1)
            if index in (1, 4, 5):
                c.rect((x0 + x1) // 2 - 1, y0 + 5, (x0 + x1) // 2 + 1, y1 - 5, rgba(dark))
            continue
        local = shade(base, 8 if (index + layer) % 2 == 0 else -7)
        c.rect(x0, y0, x1, y1, rgba(local))
        c.rect(x0, y0, x1, y0, rgba(light))
        c.rect(x0, y1, x1, y1, rgba(dark))
        c.line(x0, y0, x0, y1, rgba(dark), 1)
        c.line(x1, y0, x1, y1, rgba(dark), 1)
        c.rect(x0 + 3, y0 + 3, x1 - 3, y1 - 3, rgba(shade(base, 16)))
        if index in (1, 4, 5):
            c.rect((x0 + x1) // 2 - 1, y0 + 2, (x0 + x1) // 2 + 1, y1 - 2, rgba(accent))
        if material == "chainmail":
            for yy in range(y0 + 4, y1 - 2, 4):
                for xx in range(x0 + 3 + ((yy // 4) % 2) * 2, x1 - 2, 4):
                    c.put(xx, yy, rgba(light))
        elif material == "iron":
            c.line(x0 + 3, y0 + 4, x1 - 3, y0 + 4, rgba(light), 1)
            c.line(x0 + 3, y1 - 4, x1 - 3, y1 - 4, rgba(dark), 1)
        elif material == "gold":
            c.line(x0 + 3, y0 + 5, x1 - 3, y0 + 5, rgba(accent), 1)
            c.line(x0 + 3, y1 - 5, x1 - 3, y1 - 5, rgba(accent), 1)
    return c


def armor_item_icon(role, piece):
    """Draw a compact, individually recognizable class armor inventory icon."""
    c = Canvas(32, 32)
    palettes = {
        "guardian": ((75, 116, 151), (20, 34, 52), (220, 240, 250), (246, 194, 82)),
        "assault": ((155, 57, 42), (55, 24, 25), (240, 139, 84), (255, 211, 125)),
        "recon": ((64, 125, 91), (22, 55, 47), (150, 224, 177), (80, 220, 205)),
        "medic": ((215, 202, 157), (87, 77, 58), (255, 250, 225), (196, 145, 48)),
    }
    base, dark, light, accent = palettes[role]
    outline = rgba(dark)
    fill = rgba(base)
    hi = rgba(light)
    if piece == "helmet":
        points = [(6, 12), (8, 6), (13, 3), (19, 3), (24, 7), (26, 13), (24, 22), (8, 22)]
    elif piece == "chestplate":
        points = [(8, 4), (13, 5), (16, 9), (19, 5), (24, 4), (29, 11), (25, 28), (7, 28), (3, 11)]
    elif piece == "leggings":
        points = [(6, 4), (26, 4), (24, 15), (22, 28), (17, 28), (16, 17), (15, 28), (10, 28), (8, 15)]
    else:
        points = [(5, 7), (15, 7), (16, 20), (13, 27), (3, 27), (3, 20)]
        c.polygon(points, fill, outline, 2)
        c.polygon([(18, 7), (28, 7), (29, 20), (29, 27), (19, 27), (16, 20)], fill, outline, 2)
        c.line(5, 22, 13, 22, hi, 2)
        c.line(21, 22, 28, 22, hi, 2)
        if role == "medic":
            c.rect(8, 13, 10, 18, rgba(accent))
            c.rect(4, 16, 14, 18, rgba(accent))
            c.rect(22, 13, 24, 18, rgba(accent))
            c.rect(18, 16, 28, 18, rgba(accent))
        return c
    c.polygon(points, fill, outline, 2)
    if piece == "helmet":
        c.rect(8, 13, 24, 16, rgba(dark))
        c.line(10, 9, 22, 9, hi, 2)
        c.rect(14, 18, 18, 20, rgba(accent))
    elif piece == "chestplate":
        c.line(16, 9, 16, 25, hi, 2)
        c.line(8, 12, 12, 20, rgba(accent), 2)
        c.line(24, 12, 20, 20, rgba(accent), 2)
    else:
        c.line(11, 8, 13, 24, hi, 2)
        c.line(21, 8, 19, 24, hi, 2)
        c.rect(14, 9, 18, 13, rgba(accent))
    if role == "medic":
        c.rect(14, 11, 18, 21, rgba(accent))
        c.rect(10, 15, 22, 18, rgba(accent))
    elif role == "recon":
        c.line(11, 7, 21, 7, rgba(accent), 2)
    elif role == "assault":
        c.line(8, 24, 23, 9, rgba(accent), 2)
    else:
        c.circle(16, 16, 3, rgba(accent), fill=True)
    return c


def write_armor_resources():
    """Write class armor item models plus the worn armor layer textures Minecraft actually renders."""
    # Do not replace vanilla worn-armor layer textures with hand-drawn atlas
    # rectangles. Armor layer UVs are model-specific; incorrect UV layouts
    # stretch unrelated regions across the player mesh. Keep vanilla layer
    # textures until proper UV-authored armor layers are supplied.

    vanilla_models = RP / "assets" / "minecraft" / "models" / "item"
    item_textures = OUT / "textures" / "item" / "armor"
    item_textures.mkdir(parents=True, exist_ok=True)
    vanilla_models.mkdir(parents=True, exist_ok=True)
    roles = [
        ("guardian", "iron", 0), ("assault", "chainmail", 1),
        ("recon", "leather", 2), ("medic", "golden", 3),
    ]
    pieces = ("helmet", "chestplate", "leggings", "boots")
    for role, material, role_index in roles:
        for piece_index, piece in enumerate(pieces):
            name = f"armor_{role}_{piece}"
            texture = armor_item_icon(role, piece)
            write_png(item_textures / f"{name}.png", 32, 32, texture.p)
            model_path = MODELS / f"{name}.json"
            model_path.write_text(json.dumps({
                "parent": "minecraft:item/generated",
                "textures": {"layer0": f"cityawakening:item/armor/{name}"}
            }, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
            base_item = f"{material}_{piece}"
            cmd = 601 + role_index * 4 + piece_index
            vanilla_model = vanilla_models / f"{base_item}.json"
            vanilla_model.write_text(json.dumps({
                "parent": "minecraft:item/generated",
                "textures": {"layer0": f"minecraft:item/{base_item}"},
                "overrides": [{
                    "predicate": {"custom_model_data": cmd},
                    "model": f"cityawakening:item/{name}"
                }]
            }, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print("Generated four CITY class armor sets, 16 custom inventory models, and worn armor textures.")

def write_hud_font_resources():
    """Write four original 16px glyphs for the in-game ability ActionBar."""
    atlas = Canvas(64, 16)
    icons = []

    ability = Canvas(16, 16)
    ability.polygon([(8,1),(14,5),(12,12),(8,15),(4,12),(2,5)],
                    rgba((27,54,85)), rgba((246,197,89)), 1)
    ability.polygon([(8,3),(11,6),(8,12),(5,6)],
                    rgba((91,196,223)), rgba((228,244,251)), 1)
    ability.put(8,7,rgba((255,255,255)))
    icons.append(ability)

    active = Canvas(16,16)
    active.polygon([(9,0),(3,9),(7,9),(5,16),(13,6),(9,6)],
                   rgba((255,207,75)), rgba((117,67,25)), 1)
    active.line(9,2,6,8,rgba((255,255,228)),1)
    icons.append(active)

    ultimate = Canvas(16,16)
    ultimate.polygon([(8,0),(10,5),(15,5),(11,9),(13,15),(8,12),(3,15),(5,9),(1,5),(6,5)],
                     rgba((202,157,255)), rgba((74,45,129)), 1)
    ultimate.circle(8,7,2,rgba((255,255,255)))
    icons.append(ultimate)

    ready = Canvas(16,16)
    ready.circle(8,8,7,rgba((66,194,130)),fill=False,thickness=2)
    ready.line(4,8,7,11,rgba((236,255,246)),2)
    ready.line(7,11,12,5,rgba((236,255,246)),2)
    icons.append(ready)

    for index, icon in enumerate(icons):
        for y in range(16):
            for x in range(16):
                atlas.p[y][index*16+x] = icon.p[y][x]

    font_texture = OUT / "textures" / "font" / "hud_icons.png"
    font_definition = OUT / "font" / "hud.json"
    write_png(font_texture, 64, 16, atlas.p)
    font_definition.parent.mkdir(parents=True, exist_ok=True)
    font_definition.write_text(json.dumps({
        "providers": [{
            "type": "bitmap",
            "file": "cityawakening:font/hud_icons.png",
            "ascent": 12,
            "height": 16,
            "chars": ["\ue000\ue001\ue002\ue003"]
        }]
    }, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print("Generated CITY: AWAKENING HUD bitmap font: ability, active, ultimate, ready.")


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
        name = f"weapon_{index+1:02d}"
        write_png(TEXTURE_DIR / f"{name}.png", CELL, CELL, icon.p)

        shape, tier = index % 10, index // 10
        accent, dark, light = PALETTES[shape]
        metal = (194, 211, 229)
        glow = tuple(min(255, int((accent[i]+light[i])/2+34)) for i in range(3))
        gold = (255, 211, 125)
        swatches = [shade(dark,-8), shade(metal,tier*4), shade(accent,tier*7), shade(glow,tier*5)]
        material_pixels = [[rgba(swatches[min(3,x//4)]) for x in range(16)] for _ in range(16)]
        for tile, color in enumerate(swatches):
            for x in range(tile*4,tile*4+4):
                material_pixels[1][x] = rgba(shade(color,28))
        write_png(TEXTURE_DIR / f"{name}_materials.png",16,16,material_pixels)

        model_path = MODELS / f"{name}.json"
        model_path.write_text(
            json.dumps(make_model(index),ensure_ascii=False,separators=(",",":"))+"\n",
            encoding="utf-8")

    # AbilityManager assigns iron swords CustomModelData 1..50. Generate the
    # matching vanilla item override table so Minecraft actually selects the
    # custom weapon models instead of silently showing the default iron sword.
    vanilla_models = RP / "assets" / "minecraft" / "models" / "item"
    vanilla_models.mkdir(parents=True, exist_ok=True)
    weapon_overrides = {
        "parent": "minecraft:item/handheld",
        "textures": {"layer0": "minecraft:item/iron_sword"},
        "overrides": [
            {
                "predicate": {"custom_model_data": index + 1},
                "model": f"cityawakening:item/weapon_{index+1:02d}"
            }
            for index in range(50)
        ]
    }
    (vanilla_models / "iron_sword.json").write_text(
        json.dumps(weapon_overrides, ensure_ascii=False, indent=2) + "\\n",
        encoding="utf-8"
    )

    write_png(TEXTURE, CELL*COLS, CELL*ROWS, atlas)
    write_png(TEXTURE_DIR / "weapon_edge.png", 16, 16,
              [[rgba((17,25,42)) for _ in range(16)] for _ in range(16)])
    write_medical_supply_resources()
    write_armor_resources()
    write_hud_font_resources()
    (RP / "pack.mcmeta").write_text(json.dumps({
        "pack": {"pack_format": 34,
                 "description": "CITY: AWAKENING v0.13.5 - 50 mythic weapons, four class armor sets, medical supplies, and combat HUD"}
    },ensure_ascii=False,indent=2)+"\n",encoding="utf-8")

    lang_dir = RP / "assets" / "minecraft" / "lang"
    lang_dir.mkdir(parents=True,exist_ok=True)
    (lang_dir / "ko_kr.json").write_text(json.dumps({
        "item.minecraft.iron_sword": "CITY 전투 무기",
        "item.minecraft.nether_star": "궁극기 코어",
        "item.minecraft.blaze_rod": "능력 매개체"
    },ensure_ascii=False,indent=2)+"\n",encoding="utf-8")

    print("Generated 50 3D weapons plus custom bandage, medkit and adrenaline-injector item skins.")
    print(f"Atlas preview: {TEXTURE} ({CELL*COLS}x{CELL*ROWS})")

if __name__ == "__main__":
    main()
