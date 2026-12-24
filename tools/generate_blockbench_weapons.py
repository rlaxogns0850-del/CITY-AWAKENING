#!/usr/bin/env python3
"""Generate 50 individually designed mythic 3D weapons and Blockbench projects.

Each weapon is driven by the exact deity/weapon name registered in AbilityManager.
Geometry is built from independent cuboids: there is deliberately no full-size
2D sprite slab behind the model. Textures are original, deterministic pixel art.
"""
from __future__ import annotations

import ast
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
NAMESPACE = uuid.UUID("85f6d40e-bf0a-4f67-ae53-88a0c9d99f7c")

# id, deity, in-game weapon name, shape, accent, shadow, highlight, myth motif
WEAPONS = [
    ("aether", "아이테르", "성운의 창", "spear", (83,151,247), (24,48,112), (226,241,255), "star"),
    ("atlas", "아틀라스", "천축 건틀릿", "gauntlet", (190,132,68), (79,48,26), (255,224,155), "globe"),
    ("helios", "헬리오스", "태양광 검", "sword", (245,190,55), (116,57,20), (255,245,184), "sun"),
    ("selene", "셀레네", "월광 활", "bow", (180,204,245), (50,62,112), (255,255,255), "moon"),
    ("nyx", "닉스", "암야 단검", "dagger", (134,104,201), (39,29,75), (231,216,255), "night"),
    ("zephyr", "제피로스", "질풍 쌍검", "twin_swords", (84,210,190), (23,83,89), (221,255,246), "wind"),
    ("gaia", "가이아", "대지 분쇄기", "hammer", (117,162,76), (47,75,39), (229,245,181), "root"),
    ("poseidon", "포세이돈", "해일 삼지창", "trident", (54,177,211), (20,68,111), (197,247,255), "wave"),
    ("ares", "아레스", "전쟁 도끼", "axe", (202,68,57), (83,27,34), (255,216,161), "war"),
    ("athena", "아테나", "현자의 방패", "shield", (211,174,82), (78,67,42), (219,239,255), "owl"),
    ("hermes", "헤르메스", "전령의 단검", "dagger", (216,173,77), (86,59,29), (255,239,177), "wing"),
    ("artemis", "아르테미스", "월식 장궁", "bow", (143,176,219), (38,53,96), (235,246,255), "eclipse"),
    ("hephaestus", "헤파이스토스", "용광로 망치", "hammer", (220,91,43), (80,35,24), (255,219,124), "forge"),
    ("demeter", "데메테르", "생명의 낫", "scythe", (121,166,78), (48,76,36), (244,227,152), "grain"),
    ("dionysus", "디오니소스", "환희의 지팡이", "staff", (174,100,196), (71,37,92), (248,218,255), "vine"),
    ("hades", "하데스", "명계의 낫", "scythe", (124,56,83), (38,23,42), (221,145,169), "underworld"),
    ("persephone", "페르세포네", "회생의 꽃검", "sword", (208,119,162), (80,43,77), (235,247,188), "flower"),
    ("thor", "토르", "천둥 망치", "hammer", (93,151,214), (31,55,91), (235,246,255), "lightning"),
    ("freya", "프레이야", "여신의 깃털", "feather", (222,178,92), (94,64,38), (255,245,211), "feather"),
    ("odin", "오딘", "현자의 창", "spear", (116,151,191), (39,49,73), (255,224,147), "rune"),
    ("loki", "로키", "변화의 단검", "dagger", (119,169,89), (43,72,42), (227,239,143), "serpent"),
    ("fenrir", "펜리르", "늑대 송곳니", "fang", (158,166,179), (45,48,60), (243,226,212), "wolf"),
    ("jormungandr", "요르문간드", "세계뱀의 사슬", "chain", (48,145,105), (18,62,57), (163,235,192), "serpent"),
    ("valkyrie", "발키리", "선봉의 창", "spear", (207,203,190), (79,86,107), (255,243,204), "wing"),
    ("ra", "라", "새벽의 홀", "staff", (246,185,51), (115,62,19), (255,246,170), "sun"),
    ("anubis", "아누비스", "심판의 낫", "scythe", (186,149,86), (53,43,35), (241,211,145), "jackal"),
    ("isis", "이시스", "부활의 지팡이", "staff", (72,164,204), (22,58,93), (235,255,255), "wing"),
    ("horus", "호루스", "매의 발톱", "claw", (196,163,80), (64,66,75), (249,230,161), "eagle"),
    ("set", "세트", "폭풍의 철퇴", "mace", (166,65,69), (57,27,49), (247,162,126), "storm"),
    ("osiris", "오시리스", "재생의 검", "sword", (80,151,109), (25,73,59), (216,247,194), "rebirth"),
    ("amaterasu", "아마테라스", "천조의 칼날", "katana", (246,182,52), (117,48,33), (255,247,189), "sun"),
    ("susanoo", "스사노오", "폭풍검", "katana", (69,143,201), (24,61,92), (203,235,255), "wave"),
    ("tsukuyomi", "츠쿠요미", "월영의 부채", "fan", (160,149,213), (50,42,91), (240,235,255), "moon"),
    ("izanagi", "이자나기", "창세의 창", "spear", (187,204,220), (65,84,111), (255,236,177), "creation"),
    ("izanami", "이자나미", "황천의 낫", "scythe", (131,90,164), (52,35,73), (225,187,255), "underworld"),
    ("indra", "인드라", "바즈라", "vajra", (232,190,75), (86,72,37), (255,251,192), "lightning"),
    ("agni", "아그니", "화염의 창", "spear", (233,88,38), (101,35,20), (255,226,125), "flame"),
    ("varuna", "바루나", "심해의 사슬", "chain", (47,121,174), (16,50,81), (161,224,255), "wave"),
    ("vayu", "바유", "질풍의 활", "bow", (166,216,237), (53,103,131), (255,255,255), "wind"),
    ("kali", "칼리", "종말의 칼날", "sword", (156,51,77), (45,18,35), (248,154,164), "destruction"),
    ("shiva", "시바", "윤회의 삼지창", "trident", (132,176,207), (47,68,96), (240,247,255), "cycle"),
    ("ganesha", "가네샤", "수호의 방패", "shield", (208,132,73), (82,47,36), (255,227,153), "lotus"),
    ("fenice", "피닉스", "불사조의 깃", "feather", (235,113,49), (97,38,24), (255,231,117), "phoenix"),
    ("griffin", "그리핀", "천공의 발톱", "claw", (204,164,82), (80,54,32), (255,242,195), "eagle"),
    ("kraken", "크라켄", "심연의 촉수", "tentacle", (47,112,126), (17,48,61), (160,226,218), "tentacle"),
    ("chimera", "키메라", "삼중의 송곳니", "fang", (190,79,89), (63,32,60), (239,199,126), "chimera"),
    ("cerberus", "케르베로스", "삼두의 파쇄기", "tri_mace", (127,57,51), (44,22,28), (244,160,95), "hound"),
    ("pegasus", "페가수스", "비상의 창", "spear", (220,219,201), (89,106,134), (255,253,229), "wing"),
    ("titan", "티탄", "거신의 주먹", "gauntlet", (144,133,110), (55,50,47), (229,213,174), "mountain"),
    ("oracle", "오라클", "예지의 수정", "crystal", (151,126,215), (53,43,101), (231,224,255), "eye"),
]
assert len(WEAPONS) == 50
assert len({row[0] for row in WEAPONS}) == 50
assert len({row[2] for row in WEAPONS}) == 50

DISPLAY = {
    "thirdperson_righthand": {"rotation": [0, -90, 55], "translation": [0, 4, 0.5], "scale": [0.85, 0.85, 0.85]},
    "thirdperson_lefthand": {"rotation": [0, 90, -55], "translation": [0, 4, 0.5], "scale": [0.85, 0.85, 0.85]},
    "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
    "firstperson_lefthand": {"rotation": [0, 90, -25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
    "gui": {"rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [0.78, 0.78, 0.78]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
    "fixed": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [0.62, 0.62, 0.62]},
}

MATERIALS = [
    "metal", "metal_light", "metal_dark", "gold",
    "gold_dark", "accent", "accent_dark", "gem",
    "grip", "wrap", "wood", "stone",
    "ivory", "glow", "rune", "edge",
]
TILE_UV = {}
for i, material in enumerate(MATERIALS):
    x, y = i % 4, i // 4
    TILE_UV[material] = [x * 4, y * 4, (x + 1) * 4, (y + 1) * 4]
SWATCH_UV = {"edge": [0, 0, 4, 4], "metal": [4, 0, 8, 4], "accent": [8, 0, 12, 4], "gem": [12, 0, 16, 4]}


def rgba(rgb, alpha=255):
    return (rgb[0], rgb[1], rgb[2], alpha)


def shade(rgb, amount):
    return tuple(max(0, min(255, int(c + amount))) for c in rgb)


class Canvas:
    def __init__(self, width=64, height=64):
        self.w, self.h = width, height
        self.p = [[(0, 0, 0, 0) for _ in range(width)] for _ in range(height)]

    def put(self, x, y, color):
        x, y = int(round(x)), int(round(y))
        if 0 <= x < self.w and 0 <= y < self.h:
            self.p[y][x] = color

    def rect(self, x0, y0, x1, y1, color):
        for y in range(max(0, int(y0)), min(self.h, int(y1) + 1)):
            for x in range(max(0, int(x0)), min(self.w, int(x1) + 1)):
                self.put(x, y, color)

    def line(self, x0, y0, x1, y1, color, width=1):
        x0, y0, x1, y1 = map(int, map(round, (x0, y0, x1, y1)))
        dx, dy = abs(x1 - x0), abs(y1 - y0)
        sx, sy = (1 if x0 < x1 else -1), (1 if y0 < y1 else -1)
        err, radius = dx - dy, max(0, width // 2)
        while True:
            for oy in range(-radius, radius + 1):
                for ox in range(-radius, radius + 1):
                    if ox * ox + oy * oy <= radius * radius + 1:
                        self.put(x0 + ox, y0 + oy, color)
            if x0 == x1 and y0 == y1:
                break
            e2 = 2 * err
            if e2 > -dy:
                err -= dy
                x0 += sx
            if e2 < dx:
                err += dx
                y0 += sy

    def polygon(self, points, fill, outline=None, width=1):
        ys = [p[1] for p in points]
        for y in range(max(0, int(min(ys))), min(self.h, int(max(ys)) + 1)):
            intersections = []
            for i, (x1, y1) in enumerate(points):
                x2, y2 = points[(i + 1) % len(points)]
                if y1 == y2:
                    continue
                if (y1 <= y < y2) or (y2 <= y < y1):
                    intersections.append(x1 + (y - y1) * (x2 - x1) / (y2 - y1))
            intersections.sort()
            for i in range(0, len(intersections) - 1, 2):
                for x in range(max(0, int(intersections[i])), min(self.w, int(intersections[i + 1]) + 1)):
                    self.put(x, y, fill)
        if outline:
            for i, point in enumerate(points):
                nxt = points[(i + 1) % len(points)]
                self.line(point[0], point[1], nxt[0], nxt[1], outline, width)

    def circle(self, cx, cy, radius, color, fill=True, thickness=1):
        outer, inner = radius * radius, max(0, radius - thickness) ** 2
        for y in range(max(0, int(cy - radius - 1)), min(self.h, int(cy + radius + 2))):
            for x in range(max(0, int(cx - radius - 1)), min(self.w, int(cx + radius + 2))):
                d = (x - cx) ** 2 + (y - cy) ** 2
                if (fill and d <= outer) or (not fill and inner <= d <= outer):
                    self.put(x, y, color)

    def rows(self):
        return [bytearray(channel for pixel in row for channel in pixel) for row in self.p]


def material_tile_atlas(spec):
    _, _, _, _, accent, dark, highlight, _ = spec
    canvas = Canvas(64, 64)
    metal = (177, 194, 211)
    gold = (222, 179, 91)
    grip = (78, 57, 47)
    colors = {
        "metal": metal, "metal_light": shade(metal, 42), "metal_dark": (77, 91, 110),
        "gold": gold, "gold_dark": (113, 76, 32), "accent": accent,
        "accent_dark": dark, "gem": highlight, "grip": grip,
        "wrap": shade(grip, 35), "wood": (112, 77, 49),
        "stone": (121, 119, 114), "ivory": (235, 226, 194),
        "glow": shade(highlight, 16), "rune": shade(accent, 22), "edge": shade(dark, -18),
    }
    for i, key in enumerate(MATERIALS):
        tx, ty = (i % 4) * 16, (i // 4) * 16
        base = colors[key]
        canvas.rect(tx, ty, tx + 15, ty + 15, rgba(base))
        canvas.rect(tx, ty, tx + 15, ty + 1, rgba(shade(base, 28)))
        canvas.rect(tx, ty + 14, tx + 15, ty + 15, rgba(shade(base, -38)))
        for k in range(3, 15, 4):
            canvas.line(tx + 1, ty + k, tx + 14, ty + k, rgba(shade(base, 8 if k % 2 else -12)), 1)
        canvas.put(tx + 2 + (i % 5), ty + 3 + (i % 7), rgba(highlight))
        canvas.put(tx + 11 - (i % 4), ty + 10 + (i % 3), rgba(shade(base, -22)))
        if key in ("gem", "glow", "rune"):
            canvas.polygon([(tx + 8, ty + 2), (tx + 13, ty + 7), (tx + 8, ty + 13), (tx + 3, ty + 7)],
                           rgba(highlight), rgba(dark), 1)
            canvas.put(tx + 7, ty + 5, rgba((255, 255, 255)))
    return canvas.rows()


def material_swatches(spec):
    _, _, _, _, accent, dark, highlight, _ = spec
    canvas = Canvas(16, 16)
    colors = [shade(dark, -18), (188, 204, 219), accent, highlight]
    for i, color in enumerate(colors):
        x, y = (i % 4) * 4, (i // 4) * 4
        canvas.rect(x, y, x + 3, y + 3, rgba(color))
        canvas.put(x, y, rgba(shade(color, 22)))
        canvas.put(x + 3, y + 3, rgba(shade(color, -25)))
    return canvas.rows()


def weapon_icon(spec):
    _, god, weapon_name, kind, accent, dark, highlight, motif = spec
    c = Canvas()
    silver = rgba((208, 221, 236))
    gold = rgba((236, 190, 94))
    outline = rgba(dark)
    main = rgba(accent)
    bright = rgba(highlight)

    def grip(x=32, y0=39, y1=59, width=6):
        c.line(x, y0, x, y1, outline, width + 2)
        c.line(x, y0, x, y1, rgba((103, 74, 55)), width)
        for y in range(y0 + 3, y1 - 1, 5):
            c.line(x - 2, y, x + 2, y + 3, gold, 1)

    def blade(points):
        c.polygon(points, silver, outline, 2)
        c.line(points[0][0], points[0][1] + 3, points[-1][0], points[-1][1] - 1, bright, 1)

    if kind in ("sword", "katana"):
        blade([(32, 3), (38, 22), (36, 38), (32, 43), (28, 38), (26, 22)])
        if kind == "katana":
            c.line(29, 8, 34, 29, main, 2)
        c.line(17, 40, 47, 40, gold, 4)
        c.line(23, 38, 17, 45, outline, 2); c.line(41, 38, 47, 45, outline, 2)
        grip()
        c.polygon([(27, 58), (32, 63), (37, 58), (32, 55)], gold, outline, 1)
    elif kind in ("spear", "trident", "vajra"):
        grip(y0=18 if kind != "vajra" else 24, y1=61)
        c.line(32, 14, 32, 43, outline, 4)
        if kind == "trident":
            blade([(32, 2), (37, 12), (35, 23), (29, 23), (27, 12)])
            c.line(20, 5, 22, 25, main, 4); c.line(44, 5, 42, 25, main, 4)
            c.line(22, 23, 32, 30, gold, 2); c.line(42, 23, 32, 30, gold, 2)
        elif kind == "vajra":
            c.polygon([(32, 2), (38, 10), (35, 15), (42, 18), (32, 23), (22, 18), (29, 15), (26, 10)],
                      gold, outline, 2)
            c.polygon([(32, 62), (38, 54), (35, 49), (42, 46), (32, 41), (22, 46), (29, 49), (26, 54)],
                      gold, outline, 2)
        else:
            blade([(32, 2), (39, 16), (35, 25), (29, 25), (25, 16)])
            c.polygon([(24, 17), (18, 25), (27, 23)], main, outline, 1)
            c.polygon([(40, 17), (46, 25), (37, 23)], main, outline, 1)
    elif kind == "axe":
        grip()
        c.polygon([(33, 8), (44, 5), (56, 12), (54, 28), (43, 36), (33, 30), (38, 20)],
                  silver, outline, 3)
        c.polygon([(44, 9), (54, 14), (51, 25), (44, 31), (49, 18)], bright)
        c.polygon([(33, 13), (25, 10), (20, 18), (31, 28)], gold, outline, 2)
    elif kind in ("hammer", "mace", "tri_mace"):
        grip()
        c.polygon([(9, 10), (17, 5), (47, 5), (56, 11), (54, 29), (46, 35), (18, 35), (10, 28)],
                  silver, outline, 3)
        c.rect(20, 12, 44, 26, main)
        c.polygon([(32, 12), (40, 19), (32, 27), (24, 19)], bright, outline, 1)
        if kind == "tri_mace":
            c.line(14, 11, 7, 3, gold, 3); c.line(49, 11, 57, 3, gold, 3)
    elif kind == "staff":
        grip(y0=24, y1=61)
        c.line(32, 17, 32, 48, outline, 5)
        c.circle(32, 15, 12, gold, False, 2)
        c.circle(32, 15, 8, main, False, 2)
        c.polygon([(32, 3), (40, 13), (36, 25), (32, 29), (28, 25), (24, 13)],
                  bright, outline, 2)
        c.line(32, 5, 32, 25, silver, 2)
        c.circle(20, 15, 3, bright); c.circle(44, 15, 3, main)
    elif kind == "bow":
        c.line(28, 4, 18, 14, outline, 7); c.line(18, 14, 16, 31, outline, 7)
        c.line(16, 31, 21, 47, outline, 7); c.line(21, 47, 31, 60, outline, 7)
        c.line(28, 4, 18, 14, silver, 3); c.line(18, 14, 16, 31, main, 3)
        c.line(16, 31, 21, 47, main, 3); c.line(21, 47, 31, 60, silver, 3)
        c.line(28, 4, 31, 60, bright, 1)
        c.polygon([(29, 26), (36, 30), (39, 35), (33, 41), (28, 34)], gold, outline, 2)
        c.line(32, 33, 56, 8, outline, 3); c.line(32, 33, 56, 8, bright, 1)
    elif kind in ("dagger", "fang", "claw", "gauntlet"):
        if kind == "gauntlet":
            c.rect(21, 34, 43, 57, main); c.rect(18, 28, 46, 43, silver)
            for x in (20, 27, 34, 41): c.rect(x, 14, x + 4, 34, silver)
            c.circle(32, 41, 6, gold)
        elif kind == "claw":
            c.rect(23, 40, 41, 57, main)
            for x, dx in ((19, -4), (28, -1), (37, 2), (46, 5)):
                blade([(x, 43), (x + 5, 19), (x + dx, 4), (x + 2, 25)])
            grip(32, 49, 61, 5)
        elif kind == "fang":
            grip()
            for x in (20, 32, 44):
                blade([(x, 5), (x + 5, 22), (x + 2, 41), (x - 3, 37), (x - 4, 20)])
        else:
            grip()
            blade([(32, 4), (39, 24), (35, 40), (32, 43), (29, 40), (25, 24)])
            c.line(23, 42, 41, 42, gold, 3)
    elif kind == "scythe":
        c.line(38, 18, 25, 61, outline, 7); c.line(38, 18, 25, 61, gold, 3)
        c.polygon([(39, 27), (44, 14), (56, 5), (62, 7), (57, 19), (48, 30),
                   (38, 35), (31, 31), (42, 25), (51, 16), (55, 10), (46, 15)],
                  silver, outline, 3)
        c.line(42, 26, 55, 10, bright, 2)
    elif kind == "shield":
        c.polygon([(32, 5), (48, 11), (46, 35), (32, 50), (18, 35), (16, 11)],
                  main, outline, 3)
        c.polygon([(32, 10), (43, 15), (41, 33), (32, 43), (23, 33), (21, 15)],
                  silver, gold, 2)
        c.circle(32, 25, 6, bright, True)
        c.line(32, 13, 32, 39, gold, 2)
        grip(32, 48, 60, 5)
    elif kind == "feather":
        c.line(32, 12, 32, 60, outline, 3)
        c.polygon([(32, 4), (45, 17), (42, 31), (35, 43), (32, 58),
                   (27, 43), (21, 31), (19, 17)],
                  silver, outline, 2)
        for y in (19, 27, 35, 43):
            c.line(32, y, 22, y - 5, main, 2); c.line(32, y, 42, y - 5, bright, 2)
    elif kind == "fan":
        c.line(32, 41, 32, 61, outline, 6); c.line(32, 41, 32, 61, gold, 3)
        for endx in (7, 19, 32, 45, 57):
            c.line(32, 42, endx, 7, outline, 4)
        c.polygon([(32, 42), (7, 7), (18, 4), (32, 24), (46, 4), (57, 7)],
                  main, outline, 2)
        c.circle(32, 42, 5, bright)
    elif kind in ("chain", "tentacle"):
        grip(y0=39, y1=60)
        points = [(32, 38), (25, 31), (38, 25), (25, 18), (36, 12), (32, 5)]
        for (x1, y1), (x2, y2) in zip(points, points[1:]):
            c.line(x1, y1, x2, y2, outline, 5)
            c.line(x1, y1, x2, y2, main, 2)
        for x, y in points[1:-1]:
            c.circle(x, y, 3, gold, False, 1)
        if kind == "tentacle":
            for x, y in ((22, 21), (41, 15), (23, 30)):
                c.circle(x, y, 2, bright)
    elif kind == "twin_swords":
        for x in (19, 45):
            blade([(x, 3), (x + 5, 21), (x + 3, 39), (x - 2, 41), (x - 5, 21)])
            c.line(x - 8, 42, x + 8, 42, gold, 3)
            c.line(x, 43, x, 60, outline, 5)
            c.line(x, 43, x, 60, main, 3)
    elif kind == "crystal":
        c.line(32, 24, 32, 61, outline, 5); c.line(32, 24, 32, 61, gold, 2)
        c.polygon([(32, 2), (45, 17), (40, 32), (32, 39), (24, 32), (19, 17)],
                  main, outline, 3)
        c.polygon([(32, 5), (40, 18), (32, 31), (25, 18)], bright, None)
        c.circle(32, 43, 5, gold, False, 2)
    elif kind == "vajra":
        c.line(32, 12, 32, 53, outline, 4)
        for y in (9, 49):
            c.polygon([(32, y - 7), (40, y), (36, y + 5), (32, y + 2),
                       (28, y + 5), (24, y)], gold, outline, 2)
        c.circle(32, 31, 5, bright)
    else:
        grip()
        blade([(32, 4), (41, 18), (38, 32), (32, 40), (26, 32), (23, 18)])
    # Myth-specific focal mark keeps same-form weapons visually distinct.
    c.circle(32, 30, 4, main, False, 2)
    c.put(32, 30, bright)
    if motif in ("sun", "lightning", "star", "rune", "eclipse"):
        c.circle(32, 30, 10, gold if motif == "sun" else bright, False, 1)
        c.line(32, 17, 32, 11, bright, 2); c.line(32, 43, 32, 49, bright, 2)
    elif motif in ("wing", "eagle", "owl", "phoenix", "feather"):
        c.line(23, 29, 14, 22, gold, 2); c.line(23, 32, 12, 32, bright, 2)
        c.line(41, 29, 50, 22, gold, 2); c.line(41, 32, 52, 32, bright, 2)
    elif motif in ("serpent", "wave", "tentacle"):
        c.line(20, 27, 25, 23, bright, 2); c.line(39, 36, 45, 31, main, 2)
    elif motif in ("flower", "lotus", "grain", "root", "vine"):
        for x, y in ((26, 26), (38, 26), (32, 22), (32, 37)):
            c.circle(x, y, 3, bright, False, 1)
    else:
        c.put(28, 27, gold); c.put(36, 33, bright)
    return c


def cube_faces(material, grip_front=False):
    if grip_front:
        return {
            "north": {"uv": TILE_UV["grip"], "texture": "#layer0"},
            "south": {"uv": TILE_UV["grip"], "texture": "#layer0"},
            "east": {"uv": SWATCH_UV["edge"], "texture": "#swatches"},
            "west": {"uv": SWATCH_UV["edge"], "texture": "#swatches"},
            "up": {"uv": SWATCH_UV["edge"], "texture": "#swatches"},
            "down": {"uv": SWATCH_UV["edge"], "texture": "#swatches"},
        }
    return {side: {"uv": TILE_UV[material], "texture": "#layer0"}
            for side in ("north", "south", "east", "west", "up", "down")}


def build_elements(index: int):
    spec = WEAPONS[index]
    _, god, weapon_name, kind, accent, dark, highlight, motif = spec
    elements = []
    used_element_names = set()
    offset = (index + 1) * 0.002

    def add(name, x1, y1, z1, x2, y2, z2, material="metal",
            angle=0, axis="z", origin=None, grip_front=False):
        base_name = name
        suffix = 2
        while name in used_element_names:
            name = f"{base_name} {suffix}"
            suffix += 1
        used_element_names.add(name)
        values = (x1, y1, z1, x2, y2, z2)
        if min(values[:3]) < 0 or max(values[3:]) > 16 or any(a >= b for a, b in zip(values[:3], values[3:])):
            raise ValueError(f"Invalid weapon cuboid {index + 1}: {name} {values}")
        element = {
            "name": name,
            "from": [round(v, 3) for v in (x1, y1, z1)],
            "to": [round(v, 3) for v in (x2, y2, z2)],
            "faces": cube_faces(material, grip_front),
        }
        if angle:
            if axis not in ("x", "y", "z") or abs(angle) not in (22.5, 45):
                raise ValueError(f"Invalid cuboid rotation: {angle} {axis}")
            element["rotation"] = {
                "angle": angle, "axis": axis,
                "origin": [round(v, 3) for v in (origin or ((x1+x2)/2, (y1+y2)/2, (z1+z2)/2))],
                "rescale": True,
            }
        elements.append(element)

    # The first element is a real, narrow handhold, not a full-size icon plane.
    if kind in ("gauntlet", "claw"):
        grip_box = (6.5, 1.2, 6.5, 9.5, 5.2, 9.5)
    elif kind == "staff":
        grip_box = (7.2, 1.2, 6.8, 8.8, 5.6, 9.2)
    elif kind == "shield":
        grip_box = (7.15, 2.0, 9.2, 8.85, 5.4, 10.8)
    elif kind == "fan":
        grip_box = (7.2, 1.0, 6.8, 8.8, 5.4, 9.2)
    elif kind == "twin_swords":
        grip_box = (3.0, 1.2, 6.8, 4.4, 5.4, 9.2)
    else:
        grip_box = (7.2, 1.2, 6.8, 8.8, 5.6, 9.2)
    add("Grip core", *grip_box, "grip", grip_front=True)

    # Visible wrapping and end-caps establish a readable hand position.
    gx1, _, gz1, gx2, _, gz2 = grip_box
    for y in (2.0, 3.15, 4.3):
        add("Leather grip wrap", gx1 - 0.15, y, gz1 - 0.12, gx2 + 0.15, y + 0.25, gz2 + 0.12, "wrap")
    add("Grip pommel cap", max(0.3, gx1 - 0.25), 0.45, max(0.2, gz1 - 0.2),
        min(15.7, gx2 + 0.25), 1.1, min(15.8, gz2 + 0.2), "gold")

    def shaft(y0=5.1, y1=13.0, width=1.25, x=8.0, material="wood"):
        add("Long weapon haft", x-width/2, y0, 7.15, x+width/2, y1, 8.85, material)
        add("Upper haft ferrule", x-width/2-0.25, y1-0.55, 6.85, x+width/2+0.25, y1+0.1, 9.15, "gold")

    def guard(y=6.0, width=5.0):
        add("Cross guard", 8-width/2, y, 6.0, 8+width/2, y+0.7, 10.0, "gold")
        add("Guard wing left", 8-width/2-0.45, y+0.1, 6.2, 8-width/2+0.5, y+0.95, 9.8, "accent",
            22.5, "z", (8-width/2, y+0.45, 8))
        add("Guard wing right", 8+width/2-0.5, y+0.1, 6.2, 8+width/2+0.45, y+0.95, 9.8, "accent",
            -22.5, "z", (8+width/2, y+0.45, 8))

    if kind in ("spear", "staff", "trident", "vajra", "chain", "tentacle", "scythe", "hammer", "mace", "tri_mace", "axe"):
        shaft()

    if kind == "spear":
        add("Spear socket", 6.8, 11.9, 6.0, 9.2, 13.4, 10.0, "gold")
        add("Spearhead core", 6.55, 12.8, 5.9, 9.45, 15.25, 10.1, "metal")
        add("Spearhead point", 7.25, 14.7, 6.1, 8.75, 16.0, 9.9, "gem")
        add("Spear left bevel", 5.65, 12.6, 6.15, 6.8, 14.7, 9.85, "metal_light", 22.5, "z", (6.2, 13.6, 8))
        add("Spear right bevel", 9.2, 12.6, 6.15, 10.35, 14.7, 9.85, "accent", -22.5, "z", (9.8, 13.6, 8))
        add("Spear side barb left", 5.9, 11.7, 6.3, 7.0, 12.9, 9.7, "gold", 22.5, "z")
        add("Spear side barb right", 9.0, 11.7, 6.3, 10.1, 12.9, 9.7, "gold", -22.5, "z")
    elif kind == "trident":
        add("Trident socket", 6.2, 11.7, 6.1, 9.8, 13.0, 9.9, "gold")
        add("Central tine", 7.3, 12.0, 6.0, 8.7, 16.0, 10.0, "gem")
        add("Left tine", 4.8, 11.4, 6.2, 6.2, 15.1, 9.8, "metal", 22.5, "z", (5.5, 13.2, 8))
        add("Right tine", 9.8, 11.4, 6.2, 11.2, 15.1, 9.8, "metal", -22.5, "z", (10.5, 13.2, 8))
        add("Left tine tip", 4.55, 14.0, 6.1, 5.9, 15.4, 9.9, "accent")
        add("Right tine tip", 10.1, 14.0, 6.1, 11.45, 15.4, 9.9, "accent")
        add("Trident crossbar", 5.1, 11.0, 6.1, 10.9, 11.55, 9.9, "gold")
    elif kind in ("sword", "katana", "dagger"):
        if kind == "dagger":
            guard(6.0, 3.7)
            add("Dagger blade", 7.0, 6.7, 6.1, 9.0, 14.6, 9.9, "metal")
            add("Dagger bevel left", 6.3, 7.4, 6.3, 7.1, 14.1, 9.7, "metal_light", 22.5, "z", (6.8, 10.5, 8))
            add("Dagger bevel right", 8.9, 7.4, 6.3, 9.7, 14.1, 9.7, "accent", -22.5, "z", (9.2, 10.5, 8))
            add("Dagger point", 7.45, 14.0, 6.2, 8.55, 15.9, 9.8, "gem")
        else:
            guard(5.9, 6.0)
            add("Blade core", 6.45, 6.4, 6.15, 9.55, 14.9, 9.85, "metal")
            add("Blade left bevel", 5.95, 7.2, 6.25, 6.7, 14.2, 9.75, "metal_light", 22.5, "z", (6.3, 10.8, 8))
            add("Blade right bevel", 9.3, 7.2, 6.25, 10.05, 14.2, 9.75, "accent", -22.5, "z", (9.7, 10.8, 8))
            add("Blade tip", 7.2, 14.3, 6.2, 8.8, 16.0, 9.8, "gem")
            if kind == "katana":
                add("Katana spine", 6.95, 7.0, 5.7, 7.45, 14.6, 10.3, "gold")
        add("Blade fuller", 7.7, 7.2, 5.95, 8.3, 13.9, 10.05, "rune")
    elif kind == "axe":
        add("Axe head socket", 6.8, 11.1, 5.9, 9.2, 13.7, 10.1, "gold")
        add("Axe head body", 3.4, 11.2, 5.7, 12.6, 14.7, 10.3, "metal")
        add("Axe cutting blade", 1.0, 11.4, 5.9, 4.2, 14.5, 10.1, "metal_light")
        add("Axe edge facet", 1.3, 12.0, 6.0, 3.8, 14.0, 10.0, "accent", 22.5, "z", (2.5, 13.0, 8))
        add("Axe rear spike", 12.0, 12.0, 6.0, 15.0, 13.5, 10.0, "gold", -22.5, "z", (13.3, 12.7, 8))
        add("Axe crown crest", 6.5, 14.2, 6.0, 9.5, 15.5, 10.0, "gem")
    elif kind in ("hammer", "mace", "tri_mace"):
        add("Hammer neck", 6.5, 10.8, 5.8, 9.5, 12.5, 10.2, "gold")
        add("Hammer head body", 2.9, 11.6, 5.4, 13.1, 15.0, 10.6, "metal")
        add("Hammer left face", 1.7, 12.0, 5.2, 4.0, 14.7, 10.8, "metal_light")
        add("Hammer right face", 12.0, 12.0, 5.2, 14.3, 14.7, 10.8, "metal_dark")
        add("Hammer core plate", 6.1, 12.1, 5.2, 9.9, 14.4, 10.8, "accent")
        add("Hammer signature gem", 7.1, 12.5, 5.0, 8.9, 14.0, 11.0, "gem")
        if kind == "mace":
            for x, y, angle in ((3.2, 14.3, 22.5), (11.8, 14.3, -22.5), (5.0, 11.2, -22.5), (10.0, 11.2, 22.5)):
                add("Mace spike", x, y, 6.3, x+1.0, min(15.8, y+1.8), 9.7, "gold", angle, "z")
        elif kind == "tri_mace":
            add("Third head crown", 6.6, 14.7, 5.7, 9.4, 16.0, 10.3, "gem")
            add("Three head left barb", 2.0, 13.6, 6.0, 3.5, 15.0, 10.0, "accent", 22.5, "z")
            add("Three head right barb", 12.5, 13.6, 6.0, 14.0, 15.0, 10.0, "accent", -22.5, "z")
    elif kind == "bow":
        add("Bow central grip", 7.0, 6.1, 6.2, 9.0, 10.0, 9.8, "grip")
        add("Bow upper limb inner", 6.0, 9.0, 6.0, 8.0, 13.2, 10.0, "metal", 22.5, "z", (7.0, 11.0, 8))
        add("Bow upper limb outer", 3.0, 12.4, 6.0, 6.0, 15.0, 10.0, "accent", -22.5, "z", (4.5, 13.8, 8))
        add("Bow upper tip", 2.3, 14.0, 6.1, 4.0, 15.5, 9.9, "gem", 22.5, "z")
        add("Bow lower limb inner", 8.0, 2.7, 6.0, 10.0, 6.7, 10.0, "metal", -22.5, "z", (9.0, 4.7, 8))
        add("Bow lower limb outer", 10.0, 0.8, 6.0, 13.0, 3.4, 10.0, "accent", 22.5, "z", (11.5, 2.0, 8))
        add("Bow lower tip", 12.0, 0.5, 6.1, 13.8, 2.0, 9.9, "gem", -22.5, "z")
        add("Bow string", 7.8, 0.8, 7.2, 8.2, 15.2, 8.8, "glow")
    elif kind == "twin_swords":
        add("Second dagger grip", 11.6, 1.2, 6.8, 13.0, 5.4, 9.2, "grip")
        for x in (3.0, 11.2):
            add("Twin blade core", x, 6.0, 6.0, x+1.8, 15.2, 10.0, "metal")
            add("Twin blade edge", x-0.45, 7.3, 6.2, x+0.45, 14.2, 9.8, "metal_light", 22.5 if x < 8 else -22.5, "z")
            add("Twin guard", x-1.0, 5.6, 5.8, x+2.8, 6.3, 10.2, "gold", 22.5 if x < 8 else -22.5, "z")
            add("Twin pommel", x+0.3, 0.55, 6.4, x+1.5, 1.3, 9.6, "gem")
    elif kind == "scythe":
        add("Scythe haft collar", 6.0, 4.0, 6.0, 8.0, 4.8, 10.0, "gold")
        add("Scythe blade root", 7.0, 11.4, 5.7, 10.0, 14.8, 10.3, "metal")
        add("Scythe inner blade", 8.7, 12.4, 5.8, 12.3, 15.1, 10.2, "metal_light", -22.5, "z", (10.4, 13.7, 8))
        add("Scythe outer blade", 11.0, 14.0, 5.9, 15.6, 15.6, 10.1, "accent", 22.5, "z", (13.1, 14.8, 8))
        add("Scythe cutting edge", 10.6, 13.0, 5.3, 14.5, 14.1, 10.7, "gem", -22.5, "z")
    elif kind == "staff":
        add("Staff crown socket", 5.8, 11.3, 5.7, 10.2, 13.3, 10.3, "gold")
        add("Staff crystal core", 6.8, 12.1, 5.6, 9.2, 15.5, 10.4, "gem")
        add("Staff left orbital wing", 4.3, 12.0, 6.0, 6.0, 14.6, 10.0, "accent", 22.5, "z", (5.2, 13.3, 8))
        add("Staff right orbital wing", 10.0, 12.0, 6.0, 11.7, 14.6, 10.0, "metal_light", -22.5, "z", (10.8, 13.3, 8))
        add("Staff halo upper arc", 5.7, 14.0, 5.4, 10.3, 14.6, 10.6, "gold", 22.5, "y")
        add("Staff halo lower arc", 6.2, 11.3, 5.4, 9.8, 11.9, 10.6, "gold", -22.5, "y")
        add("Staff lower rune", 7.0, 8.8, 5.7, 9.0, 9.7, 10.3, "rune")
        add("Staff crown left prong", 5.0, 13.1, 5.9, 6.3, 15.1, 10.1, "accent", 22.5, "z")
        add("Staff crown right prong", 9.7, 13.1, 5.9, 11.0, 15.1, 10.1, "accent", -22.5, "z")
    elif kind == "shield":
        add("Shield reverse grip strap", 6.1, 3.0, 10.0, 9.9, 4.2, 11.4, "grip")
        add("Shield body", 4.5, 6.0, 6.2, 11.5, 14.8, 10.5, "accent")
        add("Shield rim left", 3.9, 6.6, 6.0, 4.7, 14.1, 10.7, "gold")
        add("Shield rim right", 11.3, 6.6, 6.0, 12.1, 14.1, 10.7, "gold")
        add("Shield crown", 5.0, 13.9, 6.0, 11.0, 15.4, 10.7, "metal")
        add("Shield base point", 6.2, 5.0, 6.2, 9.8, 7.0, 10.5, "metal", 22.5, "z")
        add("Shield boss", 6.4, 8.5, 5.5, 9.6, 11.4, 11.0, "gem")
        add("Shield crest", 7.3, 11.0, 5.4, 8.7, 13.5, 11.1, "gold")
    elif kind in ("gauntlet", "claw"):
        add("Wrist bracer", 5.7, 1.1, 5.9, 10.3, 5.8, 10.1, "gold")
        add("Palm armor", 5.1, 5.0, 5.7, 10.9, 9.2, 10.3, "metal")
        add("Knuckle plate", 5.0, 8.2, 5.4, 11.0, 10.1, 10.6, "accent")
        for x in (5.2, 6.8, 8.4, 10.0):
            add("Finger segment", x, 9.2, 6.0, x+0.9, 12.0, 10.0, "metal_light")
            add("Finger cap", x, 11.4, 6.0, x+0.9, 12.8, 10.0, "gold")
        if kind == "claw":
            for x, angle in ((4.8, 22.5), (7.0, 0), (9.2, -22.5)):
                add("Raptor talon", x, 12.0, 6.0, x+1.2, 15.8, 10.0, "gem", angle, "z")
        else:
            add("Titan knuckle gem", 7.0, 8.4, 5.2, 9.0, 10.2, 10.8, "gem")
    elif kind == "feather":
        shaft(0.8, 13.8, 0.9, 8.0, "wood")
        add("Feather quill", 7.65, 8.0, 5.8, 8.35, 15.8, 10.2, "gold")
        for y, width in ((8.8, 2.3), (10.0, 2.7), (11.3, 2.3), (12.6, 1.8), (13.8, 1.3)):
            add("Feather vane left", 8-width-0.7, y, 6.0, 8.0, y+0.65, 10.0, "accent", 22.5, "z")
            add("Feather vane right", 8.0, y, 6.0, 8+width+0.7, y+0.65, 10.0, "gem", -22.5, "z")
    elif kind == "fan":
        for x, angle in ((3.0, -45), (4.7, -22.5), (6.3, -22.5), (9.7, 22.5), (11.3, 22.5), (13.0, 45)):
            add("Fan rib", x, 5.0, 6.0, x+0.65, 14.5, 10.0, "gold", angle, "z", (8.0, 5.5, 8))
        add("Fan silk panel", 4.0, 8.0, 5.9, 12.0, 14.0, 10.1, "accent")
        add("Fan moon crest", 6.4, 10.2, 5.5, 9.6, 13.4, 10.5, "gem")
    elif kind == "chain":
        for y, angle in ((5.7, 22.5), (7.1, -22.5), (8.5, 22.5), (9.9, -22.5), (11.3, 22.5)):
            add("Linked chain segment", 7.1, y, 6.0, 8.9, y+1.1, 10.0, "gold", angle, "z", (8.0, y+0.55, 8))
            add("Chain centre link", 7.6, y+0.2, 5.8, 8.4, y+0.9, 10.2, "accent")
        add("Serpent chain head", 5.4, 12.5, 5.7, 10.6, 15.6, 10.3, "metal")
        add("Serpent eye gem", 7.2, 13.5, 5.5, 8.8, 15.0, 10.5, "gem")
    elif kind == "tentacle":
        for y, x, angle in ((5.5, 7.0, 22.5), (7.1, 8.0, -22.5), (8.7, 6.8, 22.5), (10.3, 7.6, -22.5)):
            add("Tentacle segment", x, y, 6.0, x+2.0, y+1.5, 10.0, "accent", angle, "z")
            add("Tentacle sucker", x+0.5, y+0.5, 5.7, x+1.5, y+1.2, 10.3, "gem")
        add("Tentacle crown", 5.0, 12.0, 5.5, 11.0, 15.5, 10.5, "metal")
        for x in (5.0, 7.0, 9.0, 11.0):
            add("Tentacle barb", x, 14.2, 6.1, x+0.7, 16.0, 9.9, "gold", 22.5 if x < 8 else -22.5, "z")
    elif kind == "fang":
        for x, angle in ((4.0, 22.5), (7.2, 0), (10.4, -22.5)):
            add("Fang blade", x, 7.4, 5.9, x+1.8, 15.2, 10.1, "metal_light", angle, "z")
            add("Fang root", x-0.2, 6.6, 6.0, x+2.0, 8.2, 10.0, "gold")
        add("Fang hilt crest", 6.2, 5.2, 5.4, 9.8, 7.1, 10.6, "gem")
    elif kind == "vajra":
        add("Vajra central grip", 7.1, 4.8, 6.1, 8.9, 11.2, 9.9, "gold")
        for y, direction in ((11.0, 1), (4.5, -1)):
            add("Vajra core", 6.3, y, 5.8, 9.7, y+1.8, 10.2, "metal")
            add("Vajra left prong", 4.0, y + (1.0 if direction > 0 else 0.0), 6.0, 6.8, y+2.5, 10.0, "gold", 22.5, "z")
            add("Vajra right prong", 9.2, y + (1.0 if direction > 0 else 0.0), 6.0, 12.0, y+2.5, 10.0, "accent", -22.5, "z")
    elif kind == "crystal":
        shaft(0.8, 11.4, 1.1, 8.0, "wood")
        add("Crystal pedestal", 5.6, 10.5, 5.7, 10.4, 12.3, 10.3, "gold")
        add("Oracle crystal core", 6.5, 12.0, 5.7, 9.5, 15.8, 10.3, "gem")
        add("Crystal left facet", 4.8, 12.2, 6.0, 6.6, 14.7, 10.0, "accent", 22.5, "z")
        add("Crystal right facet", 9.4, 12.2, 6.0, 11.2, 14.7, 10.0, "glow", -22.5, "z")
        add("Crystal halo upper", 5.5, 14.2, 5.3, 10.5, 14.7, 10.7, "gold", 22.5, "y")
    else:
        raise ValueError(f"Unknown weapon shape {kind}: {weapon_name}")

    # The deity's motif changes the 3D silhouette, not only its color palette.
    if motif == "sun":
        add("Solar ray left", 4.2, 13.7, 6.0, 5.7, 15.2, 10.0, "gold", -22.5, "z")
        add("Solar ray right", 10.3, 13.7, 6.0, 11.8, 15.2, 10.0, "gold", 22.5, "z")
        add("Solar crown", 6.6, 14.8, 5.7, 9.4, 15.8, 10.3, "glow")
        add("Solar side flare left", 5.0, 12.4, 5.8, 6.0, 13.2, 10.2, "accent", 22.5, "y")
        add("Solar side flare right", 10.0, 12.4, 5.8, 11.0, 13.2, 10.2, "accent", -22.5, "y")
    elif motif in ("moon", "eclipse", "night", "underworld"):
        add("Lunar crescent left", 4.4, 13.1, 5.7, 6.3, 15.5, 10.3, "gem", -22.5, "z")
        add("Lunar crescent right", 9.7, 13.1, 5.7, 11.6, 15.5, 10.3, "accent", 22.5, "z")
        add("Crescent inner point left", 5.2, 14.4, 5.5, 6.3, 15.8, 10.5, "glow")
        add("Crescent inner point right", 9.7, 14.4, 5.5, 10.8, 15.8, 10.5, "glow")
    elif motif in ("star", "rune", "creation", "eye", "globe", "mountain"):
        add("Mythic sigil frame", 6.3, 12.7, 5.4, 9.7, 15.2, 10.6, "gold")
        add("Sigil upper ray", 7.4, 14.8, 5.2, 8.6, 16.0, 10.8, "glow", 22.5, "z")
        add("Sigil left ray", 5.4, 13.3, 5.7, 6.8, 14.5, 10.3, "accent", -22.5, "z")
        add("Sigil right ray", 9.2, 13.3, 5.7, 10.6, 14.5, 10.3, "gem", 22.5, "z")
        add("Sigil eye stone", 7.25, 13.3, 5.1, 8.75, 14.9, 10.9, "gem")
    elif motif in ("serpent", "tentacle", "wolf", "hound", "chimera", "jackal"):
        for y, x in ((6.2, 6.0), (7.9, 9.0), (9.5, 6.2), (11.0, 9.0)):
            add("Mythic scale plate", x, y, 5.8, x+1.0, y+0.8, 10.2, "accent", 22.5 if x < 8 else -22.5, "z")
        add("Mythic fang left", 5.0, 12.7, 5.8, 6.2, 14.7, 10.2, "ivory", 22.5, "z")
        add("Mythic fang right", 9.8, 12.7, 5.8, 11.0, 14.7, 10.2, "ivory", -22.5, "z")
    elif motif in ("wing", "eagle", "owl", "phoenix", "feather"):
        for y, left, right in ((10.8, 4.5, 11.5), (12.0, 4.0, 12.0), (13.2, 4.8, 11.2)):
            add("Mythic feather left", left, y, 6.0, left+1.2, y+1.5, 10.0, "metal_light", -22.5, "z")
            add("Mythic feather right", right, y, 6.0, right+1.2, y+1.5, 10.0, "accent", 22.5, "z")
        add("Wing crest jewel", 7.2, 13.5, 5.3, 8.8, 15.1, 10.7, "gem")
    elif motif in ("flower", "lotus", "grain", "root", "vine", "rebirth"):
        add("Petal upper", 7.1, 14.2, 5.9, 8.9, 15.8, 10.1, "gem", 22.5, "z")
        add("Petal left", 5.6, 13.2, 5.9, 7.4, 14.4, 10.1, "accent", -22.5, "z")
        add("Petal right", 8.6, 13.2, 5.9, 10.4, 14.4, 10.1, "glow", 22.5, "z")
        add("Petal lower", 7.1, 12.3, 5.9, 8.9, 13.5, 10.1, "gold", -22.5, "z")
        add("Stem rune", 7.6, 9.7, 5.7, 8.4, 11.8, 10.3, "rune")
    elif motif in ("lightning", "storm", "wind", "wave", "cycle"):
        add("Storm fork left upper", 4.8, 12.5, 5.8, 6.6, 13.4, 10.2, "glow", 22.5, "z")
        add("Storm fork left lower", 5.5, 11.0, 5.8, 7.0, 12.1, 10.2, "accent", -22.5, "z")
        add("Storm fork right upper", 9.4, 12.5, 5.8, 11.2, 13.4, 10.2, "gem", -22.5, "z")
        add("Storm fork right lower", 9.0, 11.0, 5.8, 10.5, 12.1, 10.2, "accent", 22.5, "z")
        add("Storm core", 7.2, 12.2, 5.4, 8.8, 14.2, 10.6, "gold")
    elif motif in ("flame", "forge", "war", "destruction"):
        add("Flame crest centre", 7.0, 13.6, 5.8, 9.0, 15.7, 10.2, "glow", 22.5, "z")
        add("Flame tongue left", 5.0, 12.9, 5.9, 6.6, 15.0, 10.1, "accent", -22.5, "z")
        add("Flame tongue right", 9.4, 12.9, 5.9, 11.0, 15.0, 10.1, "gold", 22.5, "z")
        add("Ember spine", 7.6, 10.8, 5.6, 8.4, 13.0, 10.4, "rune")
    else:
        add("Relic crest left", 5.2, 12.7, 5.8, 6.6, 14.8, 10.2, "gold", 22.5, "z")
        add("Relic crest right", 9.4, 12.7, 5.8, 10.8, 14.8, 10.2, "accent", -22.5, "z")
        add("Relic jewel", 7.2, 13.3, 5.5, 8.8, 14.9, 10.5, "gem")
    # Four small angled fittings add visible depth while preserving hand clearance.
    # Their positions are varied per weapon, so repeated shapes never share geometry.
    top_y = 10.2 + (index % 4) * 0.35
    x_shift = ((index % 10) - 4.5) * 0.06
    add("Mythic side fitting left", 4.4 + x_shift, top_y, 5.8, 5.4 + x_shift, top_y + 0.8, 10.2,
        "accent", 22.5, "z", (4.9 + x_shift, top_y + 0.4, 8))
    add("Mythic side fitting right", 10.6 + x_shift, top_y, 5.8, 11.6 + x_shift, top_y + 0.8, 10.2,
        "gold", -22.5, "z", (11.1 + x_shift, top_y + 0.4, 8))
    add("Mythic rune bevel left", 5.6, 8.8 + (index % 3) * 0.2, 5.7, 6.4, 9.5 + (index % 3) * 0.2, 10.3,
        "rune", 22.5, "y", (6.0, 9.15, 8))
    add("Mythic rune bevel right", 9.6, 8.8 + (index % 3) * 0.2, 5.7, 10.4, 9.5 + (index % 3) * 0.2, 10.3,
        "glow", -22.5, "y", (10.0, 9.15, 8))
    # A unique, visible sigil position differentiates similarly shaped myth weapons.
    sigil_x = 6.5 + (index % 10) * 0.2
    sigil_y = 13.0 + (index // 10) * 0.25
    add(f"{god} signature sigil", sigil_x, sigil_y, 5.45, sigil_x + 1.0, sigil_y + 1.0, 10.55, "gem")
    return elements


def png_write_rgba(path: Path, width: int, height: int, rows):
    def chunk(tag, body):
        data = tag + body
        return struct.pack(">I", len(body)) + data + struct.pack(">I", zlib.crc32(data) & 0xffffffff)
    raw = b"".join(b"\0" + bytes(row) for row in rows)
    data = b"\x89PNG\r\n\x1a\n"
    data += chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0))
    data += chunk(b"IDAT", zlib.compress(raw, 9))
    data += chunk(b"IEND", b"")
    path.write_bytes(data)


def model_json(index, elements):
    name = f"weapon_{index + 1:02d}"
    return {
        "parent": "minecraft:item/handheld",
        "textures": {"layer0": f"cityawakening:item/{name}", "swatches": f"cityawakening:item/{name}_materials"},
        "gui_light": "front", "display": DISPLAY, "elements": elements,
    }


def bbmodel_json(index, elements, texture_path: Path, swatch_path: Path):
    name = f"weapon_{index + 1:02d}"
    weapon = WEAPONS[index]
    texture_bytes = texture_path.read_bytes()
    tw, th = struct.unpack(">II", texture_bytes[16:24])
    swatch_bytes = swatch_path.read_bytes()
    sw, sh = struct.unpack(">II", swatch_bytes[16:24])
    el_out, outliner = [], []
    for ei, el in enumerate(elements):
        uid = str(uuid.uuid5(NAMESPACE, f"{name}:{ei}:{el['name']}"))
        outliner.append(uid)
        rotation, origin = [0, 0, 0], [8, 8, 8]
        if "rotation" in el:
            rot = el["rotation"]
            rotation[("x", "y", "z").index(rot["axis"])] = rot["angle"]
            origin = rot["origin"]
        faces = {
            side: {"uv": face["uv"], "texture": 0 if face["texture"] == "#layer0" else 1}
            for side, face in el["faces"].items()
        }
        el_out.append({
            "name": el["name"], "uuid": uid, "type": "cube",
            "from": el["from"], "to": el["to"], "origin": origin,
            "rotation": rotation, "autouv": 0, "color": 0, "shade": True, "faces": faces,
        })

    def texture(tex_id, tex_name, data, width, height):
        return {
            "uuid": str(uuid.uuid5(NAMESPACE, f"{name}:texture:{tex_id}")),
            "id": tex_id, "name": tex_name, "folder": "", "namespace": "cityawakening",
            "path": "", "relative_path": "", "particle": False, "visible": True,
            "mode": "bitmap", "saved": False, "width": width, "height": height,
            "uv_width": 16, "uv_height": 16, "source": data, "internal": True,
        }

    return {
        "meta": {"format_version": "5.0", "model_format": "java_block", "box_uv": False},
        "name": f"CITY AWAKENING {weapon[1]} - {weapon[2]}",
        "model_identifier": name, "parent": "minecraft:item/handheld",
        "java_block_version": "1.9.0", "resolution": {"width": 16, "height": 16},
        "ambientocclusion": True, "elements": el_out, "groups": [], "outliner": outliner,
        "textures": [
            texture("layer0", f"{name}.png", "data:image/png;base64," + base64.b64encode(texture_bytes).decode("ascii"), tw, th),
            texture("swatches", f"{name}_materials.png", "data:image/png;base64," + base64.b64encode(swatch_bytes).decode("ascii"), sw, sh),
        ],
        "display": DISPLAY,
    }


def validate_geometry_shape_coverage():
    """Fail early when any registered weapon shape lacks a 3D geometry branch."""
    module = ast.parse(Path(__file__).read_text(encoding="utf-8"))
    builder = next(node for node in module.body
                   if isinstance(node, ast.FunctionDef) and node.name == "build_elements")
    shape_names = {row[3] for row in WEAPONS}
    primary = next((node for node in ast.walk(builder)
                    if isinstance(node, ast.If)
                    and isinstance(node.test, ast.Compare)
                    and isinstance(node.test.left, ast.Name)
                    and node.test.left.id == "kind"
                    and len(node.test.ops) == 1
                    and isinstance(node.test.ops[0], ast.Eq)
                    and any(isinstance(value, ast.Constant) and value.value == "spear"
                            for value in node.test.comparators)), None)
    if primary is None:
        raise RuntimeError("Could not locate the primary spear/staff/weapon geometry dispatch.")
    supported = set()
    branch = primary
    while isinstance(branch, ast.If):
        test = branch.test
        if isinstance(test, ast.Compare) and isinstance(test.left, ast.Name) and test.left.id == "kind":
            for comparator in test.comparators:
                if isinstance(comparator, ast.Constant) and isinstance(comparator.value, str):
                    supported.add(comparator.value)
                elif isinstance(comparator, (ast.Tuple, ast.List)):
                    supported.update(element.value for element in comparator.elts
                                     if isinstance(element, ast.Constant) and isinstance(element.value, str))
        has_geometry = any(isinstance(node, ast.Call)
                           and isinstance(node.func, ast.Name) and node.func.id == "add"
                           for statement in branch.body for node in ast.walk(statement))
        if not has_geometry:
            raise RuntimeError("Weapon geometry branch has no 3D cuboid parts: " + ast.dump(branch.test))
        branch = branch.orelse[0] if len(branch.orelse) == 1 and isinstance(branch.orelse[0], ast.If) else None
    missing = sorted(shape_names - supported)
    if missing:
        raise RuntimeError("Missing primary 3D geometry branches for weapon shapes: " + ", ".join(missing))
    return sorted(shape_names)


def main():
    covered_shapes = validate_geometry_shape_coverage()
    MODEL_DIR.mkdir(parents=True, exist_ok=True)
    TEX_DIR.mkdir(parents=True, exist_ok=True)
    SOURCE_DIR.mkdir(parents=True, exist_ok=True)
    atlas = Canvas(640, 320)
    total_elements = total_rotations = 0
    for index, weapon in enumerate(WEAPONS):
        name = f"weapon_{index + 1:02d}"
        texture_path = TEX_DIR / f"{name}.png"
        swatch_path = TEX_DIR / f"{name}_materials.png"
        png_write_rgba(texture_path, 64, 64, material_tile_atlas(weapon))
        png_write_rgba(swatch_path, 16, 16, material_swatches(weapon))
        icon = weapon_icon(weapon)
        ox, oy = (index % 10) * 64, (index // 10) * 64
        for y in range(64):
            for x in range(64):
                atlas.p[oy + y][ox + x] = icon.p[y][x]
        elements = build_elements(index)
        (MODEL_DIR / f"{name}.json").write_text(
            json.dumps(model_json(index, elements), ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
        (SOURCE_DIR / f"{name}.bbmodel").write_text(
            json.dumps(bbmodel_json(index, elements, texture_path, swatch_path), ensure_ascii=False, indent=2) + "\n",
            encoding="utf-8")
        total_elements += len(elements)
        total_rotations += sum("rotation" in e for e in elements)
    png_write_rgba(TEX_DIR / "weapon_atlas.png", 640, 320, atlas.rows())
    readme = """# CITY: AWAKENING — 50 mythic weapon models

Each weapon has its own name, 3D silhouette, material palette, and myth-inspired motif.
The Minecraft Java item models are independent cuboids with depth; no full-size flat
sprite plane is placed behind the model. The first cuboid is a narrow grip core, with
separate wrapping, fittings, guards, blades, heads, and ornaments.

Open any weapon_XX.bbmodel in Blockbench using File → Open Model. Textures are
embedded in each project. The matching Minecraft item JSON files are in
../assets/cityawakening/models/item/.

All weapon geometry and pixel artwork are original CITY: AWAKENING assets.
The project uses Blockbench's open Java Block/Item format as an editing workflow;
it does not redistribute Blockbench or copy third-party weapon models.
"""
    (SOURCE_DIR / "README.md").write_text(readme, encoding="utf-8")
    print(f"Validated {len(covered_shapes)} weapon geometry families before generating the 50 mythic weapons.")
    print(f"Generated {len(WEAPONS)} mythic weapons, {total_elements} cuboids, {total_rotations} rotated fittings.")
    print("Generated 50 individual 64x64 material atlases, 50 Blockbench projects, and a 640x320 icon atlas.")


if __name__ == "__main__":
    main()
