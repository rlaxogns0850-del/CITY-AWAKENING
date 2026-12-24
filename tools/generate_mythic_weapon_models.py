#!/usr/bin/env python3
"""Generate 50 mythology-specific weapon silhouettes, 3D cuboids and Blockbench sources.

This post-generator runs after the legacy resource generator and replaces its ten-shape
rarity family with one independently parameterized design per mythic ability ID.
"""
from __future__ import annotations
import colorsys, hashlib, json, math, re, sys
from pathlib import Path

ROOT=Path(__file__).resolve().parents[1]
sys.path.insert(0,str(ROOT/"tools"))
import generate_blockbench_weapons as bb

BIBLE=ROOT/"docs/mythic-weapon-redesign/WEAPON-DESIGN-BIBLE-v0.1.md"
RP=ROOT/"resourcepack"
TEX=RP/"assets/cityawakening/textures/item"
MODEL=RP/"assets/cityawakening/models/item"
SOURCE=RP/"blockbench_source"
KINDS={
"aether":"spear","atlas":"gauntlet","helios":"sword","selene":"bow","nyx":"dagger",
"zephyr":"dual_swords","gaia":"maul","poseidon":"trident","ares":"axe","athena":"shield",
"hermes":"dagger","artemis":"bow","hephaestus":"hammer","demeter":"sickle","dionysus":"staff",
"hades":"scythe","persephone":"sword","thor":"hammer","freya":"feather","odin":"spear",
"loki":"dagger","fenrir":"dagger","jormungandr":"chain","valkyrie":"spear","ra":"staff",
"anubis":"khopesh","isis":"staff","horus":"claw","set":"mace","osiris":"sword",
"amaterasu":"katana","susanoo":"sword","tsukuyomi":"fan","izanagi":"spear",
"izanami":"sickle","indra":"vajra","agni":"spear","varuna":"chain","vayu":"bow",
"kali":"khopesh","shiva":"trident","ganesha":"shield","fenice":"feather","griffin":"claw",
"kraken":"tentacle","chimera":"triple","cerberus":"hammer","pegasus":"spear",
"titan":"gauntlet","oracle":"crystal"
}

# Explicit myth-specific material keys. Each tuple is primary, secondary,
# luminous metal/energy, and deep shadow. These are art-directed, not hash-random.
WEAPON_PALETTES = {
"aether":("58BFD8","DCEFF5","A6D9E5","243F58"),
"atlas":("B77A3D","293B59","E0B56A","342A29"),
"helios":("D89A24","FFF1B0","F6C84A","81451E"),
"selene":("91B7D8","DDEAF5","CED5E2","2B3F63"),
"nyx":("342B4C","6F4C82","B6A1C7","14101E"),
"zephyr":("4FB9A6","D4EFE5","A3DCCB","245B58"),
"gaia":("6E6A40","7E9C5A","D0B070","3A3423"),
"poseidon":("176D8A","6CB8C8","C5DDE4","102F4A"),
"ares":("942C32","B95A45","C7A58A","29252A"),
"athena":("D8D0B1","9AA36B","F2E7C2","353A38"),
"hermes":("B88433","6BB6C9","F4D26F","392B27"),
"artemis":("8FA6C4","547A54","E4E4D2","323D4B"),
"hephaestus":("B84925","E7802F","E6B44D","282626"),
"demeter":("B69A49","668A4E","E6CC80","4C4129"),
"dionysus":("6D3B75","A45D80","D3B55B","2B2537"),
"hades":("342B35","6D283B","A88A75","120F1B"),
"persephone":("9C3449","6E975B","E6BD9A","382C35"),
"thor":("597DA5","C6D9E8","A6B8CA","243747"),
"freya":("BF876E","D7B36D","F0D8BD","63424D"),
"odin":("334D75","B89B54","D3D4C9","1D253C"),
"loki":("267B65","6B4379","9FC5A7","211E2F"),
"fenrir":("D8D8CF","7B8D9E","F4F0E5","313A45"),
"jormungandr":("1E6B62","267F87","B0C7AE","182F39"),
"valkyrie":("A4B7C9","E5E4D6","7F9FBD","4A5262"),
"ra":("D9A62E","1B6B7D","F4D97C","56402A"),
"anubis":("1D1B24","C19A46","6A8A8D","42313C"),
"isis":("1F6B83","D8D4C0","B89A4B","28424C"),
"horus":("4D8EB7","DBB85D","A6D4E7","25394D"),
"set":("9A4B38","C47C48","D1AA71","31262C"),
"osiris":("387653","1C302B","D2B36A","151F1B"),
"amaterasu":("B73F31","E1A93A","F4D9A1","3F2626"),
"susanoo":("376B91","82A8B8","D1E1E4","293342"),
"tsukuyomi":("493E76","A5A8C3","E4E0F0","24253F"),
"izanagi":("E1DDC9","6AA6B8","FAF4DC","465363"),
"izanami":("29232E","695066","A18B9D","13141C"),
"indra":("6C4CA3","A88BD8","E4C66B","2B254A"),
"agni":("B73C25","E36B35","F4C65C","4B2525"),
"varuna":("1B637A","438F93","B6D5CB","1F3441"),
"vayu":("5AAE9F","D5EDE1","A6D9C8","31555A"),
"kali":("2A222B","A33541","C7A6A0","111015"),
"shiva":("40567F","D3D5D9","A4B3C8","1D2A42"),
"ganesha":("C67535","4E9B8C","F1D2A0","49313A"),
"fenice":("C35B2C","E7A63C","F7D27B","54283A"),
"griffin":("A57A38","6FAAC3","E9D8A1","3B3440"),
"kraken":("1A3F59","6F4B7A","459AA2","111D30"),
"chimera":("AA4C31","87934A","E3B45C","34252A"),
"cerberus":("2B2328","943A3A","C28A57","151116"),
"pegasus":("D8DDE3","8DBCD4","F2F5F5","5A6577"),
"titan":("676A69","9A8A6C","C2B59C","2A2D31"),
"oracle":("64528D","A4A0D1","D7C8F0","28233D")
}

def read_designs():
    rows=[]
    for line in BIBLE.read_text(encoding="utf-8").splitlines():
        if not line.startswith("|"):continue
        cells=[x.strip() for x in line.strip().strip("|").split("|")]
        if len(cells)>=5 and cells[0] in KINDS:rows.append({"id":cells[0],"figure":cells[1],"weapon":cells[2],"skill":cells[3],"direction":cells[4]})
    if len(rows)!=50:raise SystemExit(f"Expected 50 design rows, found {len(rows)}")
    return rows

class Pixel:
    def __init__(self,n=64):self.n=n;self.p=[[(0,0,0,0) for _ in range(n)] for _ in range(n)]
    def put(self,x,y,c):
        x,y=round(x),round(y)
        if 0<=x<self.n and 0<=y<self.n:self.p[y][x]=(*c,255)
    def line(self,x0,y0,x1,y1,c,w=2):
        steps=max(1,math.ceil(max(abs(x1-x0),abs(y1-y0))))
        for j in range(steps+1):
            x=x0+(x1-x0)*j/steps;y=y0+(y1-y0)*j/steps
            for ox in range(-(w//2),w//2+1):
                for oy in range(-(w//2),w//2+1):self.put(x+ox,y+oy,c)
    def poly(self,pts,c,w=2):
        for j,a in enumerate(pts):self.line(*a,*pts[(j+1)%len(pts)],c,w)
    def circle(self,x,y,r,c,w=2):
        n=max(32,int(2*math.pi*r))
        for j in range(n):
            a=2*math.pi*j/n;b=2*math.pi*(j+1)/n
            self.line(x+r*math.cos(a),y+r*math.sin(a),x+r*math.cos(b),y+r*math.sin(b),c,w)

def colors(identity):
    if identity not in WEAPON_PALETTES:
        raise ValueError(f"Missing art-directed weapon palette for {identity}")
    return tuple(tuple(int(WEAPON_PALETTES[identity][j][k:k+2],16) for k in (0,2,4)) for j in range(4))


# Identity-specific icon crests layered over the central weapon grip/guard.
# Each entry is 64px pixel-art linework: (relative polyline, palette index, width).
ICON_SIGILS = {
"aether":[([(0,-5),(-3,-1),(0,0),(3,-1),(0,-5)],0,2), ([(0,0),(0,5)],2,2), ([(-5,0),(5,0)],1,1)],
"atlas":[([(-4,-3),(0,-5),(4,-3),(4,3),(0,5),(-4,3),(-4,-3)],0,1), ([(-4,0),(4,0)],2,1), ([(0,-4),(0,4)],1,1)],
"helios":[([(0,-5),(1,-2),(4,-4),(2,-1),(5,0),(2,1),(4,4),(1,2),(0,5),(-1,2),(-4,4),(-2,1),(-5,0),(-2,-1),(-4,-4),(-1,-2),(0,-5)],1,2), ([(0,-2),(2,0),(0,2),(-2,0),(0,-2)],0,1)],
"selene":[([(-4,-4),(0,-5),(4,-2),(4,2),(0,5),(-4,4)],1,2), ([(0,-3),(3,-1),(3,2),(1,4)],2,1)],
"nyx":[([(-4,-3),(-2,-1),(-4,1),(-2,1),(-1,3),(0,1),(2,1),(0,-1)],3,1), ([(3,-4),(4,-3),(5,-4),(4,-5)],1,1), ([(-5,4),(-4,3),(-3,4),(-4,5)],2,1)],
"zephyr":[([(-5,-3),(-1,-3),(2,-1),(5,-1)],1,2), ([(-5,1),(-1,1),(2,3),(5,3)],2,2), ([(-2,-5),(0,-3),(2,-5)],0,1)],
"gaia":[([(-5,3),(-2,-2),(0,1),(2,-4),(5,3)],2,2), ([(-3,4),(0,1),(3,4)],1,1)],
"poseidon":[([(-5,-2),(-3,-4),(-1,-2),(1,-4),(3,-2),(5,-4)],1,2), ([(-5,2),(-3,0),(-1,2),(1,0),(3,2),(5,0)],2,2)],
"ares":[([(-4,-4),(0,0),(4,4)],0,2), ([(4,-4),(0,0),(-4,4)],1,2), ([(-4,-1),(4,-1)],3,1)],
"athena":[([(-5,-1),(-3,-4),(0,-2),(3,-4),(5,-1),(3,3),(0,5),(-3,3),(-5,-1)],2,2), ([(-3,0),(-1,1)],1,2), ([(1,1),(3,0)],1,2)],
"hermes":[([(-5,-3),(-2,-2),(0,0),(2,-2),(5,-3)],1,2), ([(-4,0),(-1,1),(0,3),(1,1),(4,0)],2,2)],
"artemis":[([(-4,-4),(-1,-5),(2,-3),(4,0),(2,3)],1,2), ([(-4,4),(0,0),(4,-4)],2,2), ([(0,-4),(0,4)],0,1)],
"hephaestus":[([(-5,-2),(-3,-2),(-2,1),(2,1),(3,-2),(5,-2)],0,2), ([(-3,2),(-3,4),(3,4),(3,2)],2,2)],
"demeter":[([(0,5),(0,-4)],2,2), ([(-1,-3),(-4,-5),(-3,-2),(0,-1)],1,2), ([(1,-1),(4,-4),(3,-1),(0,1)],0,2)],
"dionysus":[([(0,5),(0,-2),(0,-5)],3,2), ([(-3,-3),(-5,-1),(-3,1),(-1,-1),(-3,-3)],1,1), ([(3,-3),(1,-1),(3,1),(5,-1),(3,-3)],2,1)],
"hades":[([(-4,-3),(-2,-5),(2,-5),(4,-3),(3,3),(0,5),(-3,3),(-4,-3)],3,2), ([(-2,-1),(-1,0)],1,1), ([(1,0),(2,-1)],1,1)],
"persephone":[([(0,-5),(1,-2),(4,-3),(2,0),(5,2),(1,2),(0,5),(-1,2),(-5,2),(-2,0),(-4,-3),(-1,-2),(0,-5)],1,2), ([(0,-1),(0,4)],2,1)],
"thor":[([(-2,-5),(2,-5),(-1,0),(2,0),(-3,5),(-1,1),(-4,1)],0,2), ([(-4,-3),(-2,-4)],2,1)],
"freya":[([(0,5),(-2,2),(-3,-2),(0,-5),(3,-2),(2,2),(0,5)],1,2), ([(-2,1),(0,0),(2,1)],2,1)],
"odin":[([(0,5),(0,-5)],0,2), ([(-3,-2),(0,-4),(3,-2)],1,2), ([(-3,1),(0,3),(3,1)],2,2)],
"loki":[([(-4,-4),(0,-1),(-3,3),(0,5),(3,2),(0,-1),(4,-4)],3,2), ([(-3,-1),(3,1)],1,1)],
"fenrir":[([(-4,-4),(-2,2),(0,5),(2,2),(4,-4)],0,2), ([(-3,-2),(-1,0)],3,1), ([(1,0),(3,-2)],3,1)],
"jormungandr":[([(-4,-3),(0,-5),(4,-3),(4,1),(0,4),(-3,2),(-2,-1),(2,-2),(3,0)],2,2), ([(3,0),(4,4),(0,5)],1,1)],
"valkyrie":[([(0,5),(0,-4)],3,2), ([(-5,-2),(-2,-4),(0,-1),(2,-4),(5,-2)],1,2), ([(-4,1),(0,0),(4,1)],0,1)],
"ra":[([(0,-5),(0,5)],3,1), ([(-4,-2),(-2,-4),(0,-5),(2,-4),(4,-2)],1,2), ([(-4,2),(-2,4),(0,5),(2,4),(4,2)],2,2)],
"anubis":[([(-4,-4),(-1,-2),(0,4),(1,-2),(4,-4)],3,2), ([(-4,2),(0,4),(4,2)],1,1)],
"isis":[([(0,-5),(0,5)],1,2), ([(-4,-2),(0,-4),(4,-2)],2,2), ([(-4,2),(0,0),(4,2)],0,2)],
"horus":[([(-5,-1),(-2,-3),(1,-3),(5,0),(1,3),(-2,3),(-5,-1)],1,2), ([(-1,-1),(1,1)],3,2)],
"set":[([(-5,-2),(-2,-4),(0,-1),(2,-4),(5,-2)],3,2), ([(-4,3),(-1,0),(2,3),(5,0)],0,1)],
"osiris":[([(-4,-4),(-2,-2),(-2,2),(2,2),(2,-2),(4,-4)],2,2), ([(-3,2),(0,5),(3,2)],1,2)],
"amaterasu":[([(0,-5),(4,-1),(0,5),(-4,-1),(0,-5)],1,2), ([(-4,0),(4,0)],2,1), ([(0,-4),(0,4)],0,1)],
"susanoo":[([(-5,-4),(-2,-3),(0,-1),(2,-3),(5,-4)],1,2), ([(-5,2),(-2,4),(0,1),(2,4),(5,2)],2,2), ([(-3,-1),(0,0),(3,-1)],0,1)],
"tsukuyomi":[([(0,5),(-5,-3),(-3,-5),(0,2),(3,-5),(5,-3),(0,5)],1,2), ([(-3,0),(3,0)],2,1)],
"izanagi":[([(0,-5),(4,0),(0,5),(-4,0),(0,-5)],1,2), ([(0,-2),(0,3)],2,1)],
"izanami":[([(-4,-4),(-1,-1),(-3,3),(0,5),(3,2),(1,-1),(4,-4)],3,2), ([(-3,2),(3,-2)],0,1)],
"indra":[([(0,-5),(2,-2),(0,0),(2,2),(0,5),(-2,2),(0,0),(-2,-2),(0,-5)],1,2), ([(-4,0),(4,0)],2,1)],
"agni":[([(0,-5),(-3,-1),(-1,-1),(-4,3),(0,1),(4,3),(1,-1),(3,-1),(0,-5)],0,2), ([(-3,2),(0,0),(3,2)],2,1)],
"varuna":[([(-4,-3),(-2,-5),(2,-5),(4,-3),(3,1),(0,5),(-3,1),(-4,-3)],1,2), ([(0,-2),(0,3)],2,1)],
"vayu":[([(-5,-4),(-1,-3),(2,-1),(5,-1)],1,2), ([(-5,0),(-1,1),(2,3),(5,3)],2,2), ([(-3,4),(0,2),(3,4)],0,1)],
"kali":[([(-4,-4),(-2,-1),(0,-5),(2,-1),(4,-4),(1,2),(0,5),(-1,2)],3,2), ([(-4,3),(4,-3)],0,1)],
"shiva":[([(0,5),(0,-5)],3,2), ([(-4,-2),(-2,-5),(0,-2),(2,-5),(4,-2)],1,2), ([(0,-1),(0,2)],0,2)],
"ganesha":[([(-4,-4),(-1,-1),(-1,2),(2,4),(4,2)],1,2), ([(-3,-3),(-5,-1)],0,1), ([(3,-3),(5,-1)],2,1)],
"fenice":[([(0,5),(-2,2),(-5,-3),(-2,-5),(0,-1),(2,-5),(5,-3),(2,2),(0,5)],0,2), ([(-2,0),(0,2),(2,0)],1,1)],
"griffin":[([(-5,-3),(-2,-5),(0,-1),(2,-5),(5,-3),(2,1),(0,3),(-2,1)],1,2), ([(-3,2),(0,5),(3,2)],0,2)],
"kraken":[([(0,-5),(-2,-1),(-4,1),(-3,4)],1,2), ([(0,-5),(0,-1),(2,2),(1,5)],2,2), ([(0,-5),(2,-1),(4,1),(3,4)],0,2)],
"chimera":[([(-5,-3),(-3,-5),(-1,-3),(0,-1)],0,2), ([(-1,-1),(1,-5),(3,-3),(5,-1)],2,2), ([(-4,2),(0,5),(4,2)],1,2)],
"cerberus":[([(-5,-3),(-3,-5),(-1,-3)],3,2), ([(-1,-3),(1,-5),(3,-3)],1,2), ([(3,-3),(5,-5),(5,-1)],2,2), ([(-4,3),(0,5),(4,3)],0,2)],
"pegasus":[([(-5,-3),(-3,-5),(0,-1),(3,-5),(5,-3)],1,2), ([(-3,0),(0,4),(3,0)],2,1)],
"titan":[([(-5,-4),(-3,-4),(-3,4),(-5,4)],3,2), ([(3,-4),(5,-4),(5,4),(3,4)],3,2), ([(-2,-2),(0,-4),(2,-2),(0,4)],1,2)],
"oracle":[([(-5,0),(-2,-3),(0,-4),(2,-3),(5,0),(2,3),(0,4),(-2,3),(-5,0)],1,2), ([(-2,0),(0,-2),(2,0),(0,2),(-2,0)],2,1)]
}

def draw_identity_sigil(canvas, identity, palette):
    strokes = ICON_SIGILS.get(identity)
    if not strokes or len(strokes) < 2:
        raise ValueError(f"Missing or incomplete 64px icon sigil for {identity}")
    canvas.circle(32, 32, 7, palette[1], 1)
    for points, color_index, width in strokes:
        if not points or color_index not in range(4) or width < 1:
            raise ValueError(f"Invalid icon sigil stroke for {identity}")
        canvas.poly([(32 + x, 32 + y) for x, y in points], palette[color_index], width)

def icon(kind,seed,pal,identity):
    c=Pixel();a,b,g,d=pal;var=seed[2]%5
    # Distinct icon silhouettes keyed to the mythic artifact's actual weapon form.
    if kind in ("spear","staff","sickle","scythe","trident","vajra","mace","hammer","sword","katana","axe","khopesh","dagger","claw","feather","crystal","tentacle","chain","triple"):
        c.line(32,56,32+(seed[3]%7-3),9,d,7);c.line(32,55,32+(seed[3]%7-3),10,g,3)
    if kind in ("spear","trident","vajra"):
        c.poly([(32,3),(24,19),(28,17),(32,23),(36,17),(40,19)],a,4)
        if kind=="trident":
            c.line(21,5,22,22,b,4);c.line(43,5,42,22,b,4)
        if kind=="vajra":
            c.poly([(23,5),(18,10),(23,15),(28,10)],g,3);c.poly([(41,5),(46,10),(41,15),(36,10)],g,3)
    elif kind in ("sword","katana","dagger","khopesh"):
        c.poly([(32,4),(39,25),(35,39),(32,44),(29,39),(25,25)],a,3)
        c.line(20,42,44,42,g,4)
        if kind=="katana":c.line(28,8,37,27,b,2)
        if kind=="khopesh":c.poly([(34,22),(46,16),(49,26),(38,34)],b,3)
    elif kind in ("axe","hammer","maul","mace"):
        c.poly([(15,10),(28,8),(34,17),(33,29),(21,31),(14,23)],a,4)
        if kind in ("hammer","maul"):c.poly([(17,9),(47,9),(50,25),(18,27)],b,4)
        if kind=="mace":
            for j in range(6):
                q=j*math.pi/3;c.line(32+11*math.cos(q),20+11*math.sin(q),32+18*math.cos(q),20+18*math.sin(q),g,3)
    elif kind=="bow":
        c.poly([(23,5),(14,16),(15,32),(22,48),(32,58)],a,4);c.line(23,5,32,58,b,2);c.line(24,31,48,8,g,3)
    elif kind=="shield":
        c.poly([(12,9),(52,9),(49,39),(32,57),(15,39)],a,4);c.circle(32,29,9,g,3)
    elif kind=="gauntlet":
        c.poly([(15,25),(22,10),(29,16),(34,7),(40,17),(47,12),(50,35),(42,50),(23,50)],a,4)
        for x in (23,30,37,44):c.line(x,18,x+2,34,b,3)
    elif kind=="dual_swords":
        c.line(13,10,39,51,a,5);c.line(51,10,25,51,b,5);c.line(9,44,25,48,g,3);c.line(39,48,55,44,g,3)
    elif kind=="sickle":
        c.poly([(32,55),(31,25),(37,13),(48,7),(52,13),(42,19),(38,31)],a,4)
    elif kind=="scythe":
        c.line(26,58,38,18,d,6);c.poly([(37,22),(43,7),(57,5),(51,18),(42,29)],a,4)
    elif kind=="fan":
        c.poly([(32,49),(9,12),(17,8),(32,39),(47,8),(55,12)],a,4)
        for x in (17,25,32,39,47):c.line(32,49,x,12,b,2)
    elif kind=="staff":
        c.circle(32,15,9,a,4)
        c.circle(32,15,4,g,3)
        c.poly([(24,8),(32,3),(40,8),(40,22),(32,27),(24,22)],b,2)
        c.line(32,25,32,57,d,6)
        c.line(32,31,32,52,g,2)
        c.circle(32,44,4,a,2)
    elif kind in ("feather","claw","tentacle","chain","triple","crystal"):
        if kind=="feather":
            c.poly([(31,58),(20,35),(22,12),(33,4),(43,20),(38,42)],a,3)
            for y in (18,27,36,45):c.line(31,y,22,y-6,b,2);c.line(31,y,40,y-5,g,2)
        elif kind=="claw":
            for x in (18,29,40):c.poly([(x,51),(x-5,25),(x,8),(x+5,26)],a,3)
        elif kind=="tentacle":
            for j in range(4):c.poly([(18+j*8,55),(12+j*9,39),(22+j*7,25),(17+j*8,9)],a if j%2==0 else b,3)
        elif kind=="chain":
            for y in (12,24,36,48):c.circle(32,y,7,a,3)
        elif kind=="triple":
            for x in (18,32,46):c.poly([(x,54),(x-5,23),(x,5),(x+5,23)],a if x!=32 else g,3)
        else:
            c.poly([(32,3),(47,22),(39,48),(32,58),(25,48),(17,22)],a,3);c.line(32,8,32,54,b,2)
    else:
        c.circle(32,32,18,a,3)
    draw_identity_sigil(c,identity,pal)
    # Per-ID material studs remain around the outer rim.
    n=3+seed[4]%5
    for j in range(n):
        q=2*math.pi*j/n+seed[5]/255
        x,y=32+22*math.cos(q),32+22*math.sin(q)
        c.circle(x,y,1.5,b,1)
    return c.p


# Per-identity proportions and structural motifs. These are deliberately authored
# from the design bible rather than derived from a hash or a shared rarity tier.
SILHOUETTE_TUNING = {
"aether":(.86,.98),"atlas":(.98,.86),"helios":(.94,.92),"selene":(.84,.99),"nyx":(.82,.88),
"zephyr":(.98,.94),"gaia":(.99,.86),"poseidon":(.92,.98),"ares":(.98,.89),"athena":(.98,.98),
"hermes":(.84,.92),"artemis":(.82,.99),"hephaestus":(.98,.86),"demeter":(.88,.98),"dionysus":(.92,.99),
"hades":(.98,.92),"persephone":(.90,.99),"thor":(.99,.82),"freya":(.82,.99),"odin":(.84,.99),
"loki":(.88,.90),"fenrir":(.86,.92),"jormungandr":(.98,.86),"valkyrie":(.90,.99),"ra":(.92,.99),
"anubis":(.90,.94),"isis":(.90,.99),"horus":(.82,.92),"set":(.99,.86),"osiris":(.90,.98),
"amaterasu":(.84,.99),"susanoo":(.92,.97),"tsukuyomi":(.99,.90),"izanagi":(.84,.99),"izanami":(.88,.98),
"indra":(.99,.88),"agni":(.86,.99),"varuna":(.98,.86),"vayu":(.82,.99),"kali":(.99,.86),
"shiva":(.92,.99),"ganesha":(.99,.98),"fenice":(.82,.99),"griffin":(.98,.90),"kraken":(.99,.86),
"chimera":(.98,.88),"cerberus":(.99,.84),"pegasus":(.84,.99),"titan":(.99,.82),"oracle":(.90,.99)
}

# [name, from-x, from-y, from-z, to-x, to-y, to-z, material, rotation, rotation-origin]
# All additions are 3D cuboids. They alter each silhouette and carry recognizable
# mythology-specific construction, not just a color or random stud variation.
IDENTITY_PARTS = {
"aether":[
("aether_sky_fin_l",1.2,12.0,5.2,5.8,15.2,10.8,"gem",-22.5,(3.5,13.6,8)),
("aether_sky_fin_r",10.2,12.0,5.2,14.8,15.2,10.8,"gem",22.5,(12.5,13.6,8)),
("aether_airfoil_socket",5.8,10.8,4.8,10.2,12.0,11.2,"accent",0,None)],
"atlas":[
("atlas_load_ring",2.5,3.0,4.8,13.5,5.0,11.2,"accent",0,None),
("atlas_celestial_plate",3.2,10.8,4.6,12.8,14.2,11.4,"gem",0,None),
("atlas_knuckle_bar",2.2,7.0,4.4,13.8,8.4,11.6,"metal",0,None)],
"helios":[
("helios_solar_disc",4.0,11.0,4.2,12.0,15.0,11.8,"gem",0,None),
("helios_ray_left",1.5,12.2,5.2,4.3,14.0,10.8,"accent",-22.5,(2.9,13.1,8)),
("helios_ray_right",11.7,12.2,5.2,14.5,14.0,10.8,"accent",22.5,(13.1,13.1,8))],
"selene":[
("selene_crescent_outer_l",1.0,11.2,5.1,5.0,15.5,10.9,"gem",22.5,(3,13,8)),
("selene_crescent_inner_r",11.0,11.2,5.1,15.0,15.5,10.9,"accent",-22.5,(13,13,8)),
("selene_phase_rivet",6.4,8.5,4.8,9.6,10.5,11.2,"gem",0,None)],
"nyx":[
("nyx_void_guard_l",3.0,8.0,4.5,5.8,10.8,11.5,"edge",-22.5,(4.4,9.4,8)),
("nyx_void_guard_r",10.2,8.0,4.5,13.0,10.8,11.5,"edge",22.5,(11.6,9.4,8)),
("nyx_absence_spine",7.1,11.0,4.6,8.9,15.8,11.4,"gem",0,None)],
"zephyr":[
("zephyr_swept_fin_left",1.0,9.0,5.2,4.8,14.5,10.8,"accent",-22.5,(2.9,11.8,8)),
("zephyr_swept_fin_right",11.2,8.8,5.2,15.0,14.8,10.8,"gem",22.5,(13,11.7,8)),
("zephyr_crossgrip",5.0,5.0,4.8,11.0,6.4,11.2,"edge",0,None)],
"gaia":[
("gaia_strata_upper",2.0,11.5,4.6,14.0,13.5,11.4,"edge",0,None),
("gaia_strata_lower",3.0,13.6,4.8,13.0,15.6,11.2,"gem",0,None),
("gaia_root_brace",4.0,8.8,4.7,12.0,11.0,11.3,"accent",22.5,(8,10,8))],
"poseidon":[
("poseidon_wave_tine_l",1.4,12.0,5.0,5.2,16.0,11.0,"gem",-22.5,(3.3,14,8)),
("poseidon_wave_tine_r",10.8,12.0,5.0,14.6,16.0,11.0,"gem",22.5,(12.7,14,8)),
("poseidon_tidal_socket",4.8,9.2,4.7,11.2,11.5,11.3,"accent",0,None)],
"ares":[
("ares_counterblade_l",0.8,11.0,4.8,4.8,14.8,11.2,"metal",-22.5,(2.8,13,8)),
("ares_counterblade_r",11.2,11.0,4.8,15.2,14.8,11.2,"accent",22.5,(13.2,13,8)),
("ares_bloodgroove",6.2,13.8,4.6,9.8,15.8,11.4,"gem",0,None)],
"athena":[
("athena_owl_wings_l",2.0,8.8,4.6,6.4,12.4,11.4,"accent",-22.5,(4.2,10.6,8)),
("athena_owl_wings_r",9.6,8.8,4.6,14.0,12.4,11.4,"accent",22.5,(11.8,10.6,8)),
("athena_gorgon_boss",6.0,11.8,4.2,10.0,15.0,11.8,"gem",0,None)],
"hermes":[
("hermes_wing_guard_l",1.2,8.8,4.8,6.6,11.0,11.2,"gem",-22.5,(3.9,10,8)),
("hermes_wing_guard_r",9.4,8.8,4.8,14.8,11.0,11.2,"accent",22.5,(12.1,10,8)),
("hermes_serpent_grip",6.4,3.0,4.7,9.6,6.4,11.3,"edge",22.5,(8,4.7,8))],
"artemis":[
("artemis_recurve_l",0.8,9.8,5.0,4.8,15.6,11.0,"gem",-22.5,(2.8,12.7,8)),
("artemis_recurve_r",11.2,9.8,5.0,15.2,15.6,11.0,"gem",22.5,(13.2,12.7,8)),
("artemis_sight_notch",6.8,11.2,4.5,9.2,14.0,11.5,"accent",0,None)],
"hephaestus":[
("hephaestus_anvil_face",1.2,11.2,4.6,14.8,15.6,11.4,"metal",0,None),
("hephaestus_heat_vent_l",2.4,9.8,4.5,4.8,11.0,11.5,"accent",0,None),
("hephaestus_heat_vent_r",11.2,9.8,4.5,13.6,11.0,11.5,"accent",0,None)],
"demeter":[
("demeter_harvest_hook",9.2,11.4,4.8,15.4,15.6,11.2,"gem",22.5,(12.3,13.5,8)),
("demeter_grain_cluster_l",2.0,12.4,4.8,5.0,15.0,11.2,"accent",-22.5,(3.5,13.7,8)),
("demeter_grain_cluster_r",5.0,13.8,4.8,8.0,16.0,11.2,"gem",0,None)],
"dionysus":[
("dionysus_pinecone_tip",5.2,12.8,4.6,10.8,16.0,11.4,"gem",0,None),
("dionysus_vine_left",2.8,7.0,4.7,5.0,12.2,11.3,"accent",22.5,(3.9,9.6,8)),
("dionysus_vine_right",11.0,5.6,4.7,13.2,10.8,11.3,"gem",-22.5,(12.1,8.2,8))],
"hades":[
("hades_obsidian_socket",4.0,11.0,4.4,12.0,14.8,11.6,"edge",0,None),
("hades_chain_link_l",1.6,8.6,4.8,5.2,11.6,11.2,"accent",22.5,(3.4,10.1,8)),
("hades_chain_link_r",10.8,7.4,4.8,14.4,10.4,11.2,"accent",-22.5,(12.6,8.9,8))],
"persephone":[
("persephone_petal_l",1.4,11.0,4.7,5.2,15.0,11.3,"gem",-22.5,(3.3,13,8)),
("persephone_petal_r",10.8,11.0,4.7,14.6,15.0,11.3,"accent",22.5,(12.7,13,8)),
("persephone_bloom_core",6.0,12.6,4.4,10.0,16.0,11.6,"gem",0,None)],
"thor":[
("thor_mjolnir_compact_head",2.0,11.2,4.4,14.0,15.8,11.6,"metal",0,None),
("thor_mjolnir_sidecap_l",0.8,11.8,4.7,2.6,15.2,11.3,"accent",0,None),
("thor_mjolnir_sidecap_r",13.4,11.8,4.7,15.2,15.2,11.3,"gem",0,None)],
"freya":[
("freya_falcon_vane_l",1.0,8.2,4.8,6.0,12.0,11.2,"accent",-22.5,(3.5,10.1,8)),
("freya_falcon_vane_r",10.0,10.0,4.8,15.0,14.0,11.2,"gem",22.5,(12.5,12,8)),
("freya_brisingamen_stud",6.0,12.0,4.4,10.0,15.8,11.6,"accent",0,None)],
"odin":[
("odin_gungnir_needle",6.9,13.8,4.5,9.1,16.0,11.5,"gem",0,None),
("odin_rune_socket_l",4.8,10.8,4.7,6.6,12.8,11.3,"accent",0,None),
("odin_rune_socket_r",9.4,10.8,4.7,11.2,12.8,11.3,"accent",0,None)],
"loki":[
("loki_interlock_l",1.4,10.0,4.7,6.0,13.2,11.3,"edge",22.5,(3.7,11.6,8)),
("loki_interlock_r",10.0,8.4,4.7,14.6,11.6,11.3,"gem",-22.5,(12.3,10,8)),
("loki_split_edge",7.4,12.4,4.4,10.0,16.0,11.6,"accent",22.5,(8.7,14.2,8))],
"fenrir":[
("fenrir_fang_tip",5.8,12.8,4.4,10.2,16.0,11.6,"gem",0,None),
("fenrir_binding_ring_l",2.4,6.0,4.7,5.6,7.8,11.3,"accent",0,None),
("fenrir_binding_ring_r",10.4,6.0,4.7,13.6,7.8,11.3,"accent",0,None)],
"jormungandr":[
("jormungandr_scale_l",1.0,8.0,4.7,5.0,10.4,11.3,"accent",22.5,(3,9.2,8)),
("jormungandr_scale_r",11.0,8.0,4.7,15.0,10.4,11.3,"accent",-22.5,(13,9.2,8)),
("jormungandr_serpent_head",4.8,13.0,4.4,11.2,16.0,11.6,"gem",0,None)],
"valkyrie":[
("valkyrie_wing_socket_l",1.2,10.8,4.7,5.8,14.0,11.3,"accent",-22.5,(3.5,12.4,8)),
("valkyrie_wing_socket_r",10.2,10.8,4.7,14.8,14.0,11.3,"accent",22.5,(12.5,12.4,8)),
("valkyrie_lance_counterweight",6.5,2.2,4.8,9.5,4.8,11.2,"edge",0,None)],
"ra":[
("ra_solar_disk",4.8,11.8,4.2,11.2,16.0,11.8,"gem",0,None),
("ra_uraeus_l",2.6,10.8,4.7,5.4,14.2,11.3,"accent",22.5,(4,12.5,8)),
("ra_uraeus_r",10.6,10.8,4.7,13.4,14.2,11.3,"accent",-22.5,(12,12.5,8))],
"anubis":[
("anubis_maat_feather",2.0,10.8,4.6,5.6,15.6,11.4,"gem",-22.5,(3.8,13.2,8)),
("anubis_khopesh_tip",10.8,11.0,4.6,15.0,15.8,11.4,"edge",22.5,(12.9,13.4,8)),
("anubis_judgement_socket",6.0,10.0,4.4,10.0,13.0,11.6,"accent",0,None)],
"isis":[
("isis_wing_collar_l",1.2,10.2,4.6,6.0,13.6,11.4,"accent",-22.5,(3.6,11.9,8)),
("isis_wing_collar_r",10.0,10.2,4.6,14.8,13.6,11.4,"accent",22.5,(12.4,11.9,8)),
("isis_ankh_crossbar",4.0,8.8,4.4,12.0,10.0,11.6,"gem",0,None)],
"horus":[
("horus_talon_l",0.8,11.2,4.7,4.8,16.0,11.3,"gem",-22.5,(2.8,13.6,8)),
("horus_talon_r",11.2,11.2,4.7,15.2,16.0,11.3,"gem",22.5,(13.2,13.6,8)),
("horus_eye_guard",5.8,8.8,4.4,10.2,11.2,11.6,"accent",0,None)],
"set":[
("set_storm_hook_l",1.0,10.2,4.7,5.4,14.4,11.3,"edge",-22.5,(3.2,12.3,8)),
("set_storm_hook_r",10.6,10.2,4.7,15.0,14.4,11.3,"edge",22.5,(12.8,12.3,8)),
("set_desert_spike",6.0,13.4,4.4,10.0,16.0,11.6,"gem",0,None)],
"osiris":[
("osiris_crook_crossguard",1.2,8.8,4.6,14.8,10.4,11.4,"accent",0,None),
("osiris_flail_weight",11.0,11.0,4.6,15.2,15.2,11.4,"gem",22.5,(13.1,13.1,8)),
("osiris_regrowth_spine",6.8,11.0,4.6,9.2,15.6,11.4,"edge",0,None)],
"amaterasu":[
("amaterasu_mirror_tsuba",4.0,8.8,4.5,12.0,11.6,11.5,"gem",0,None),
("amaterasu_sun_edge",7.0,12.0,4.5,9.0,16.0,11.5,"accent",0,None),
("amaterasu_hilt_wrap",6.0,3.0,4.6,10.0,5.0,11.4,"edge",0,None)],
"susanoo":[
("susanoo_wave_hamon",4.6,12.2,4.5,6.4,15.4,11.5,"gem",22.5,(5.5,13.8,8)),
("susanoo_serpent_scale_l",2.0,9.8,4.7,5.0,11.8,11.3,"accent",0,None),
("susanoo_serpent_scale_r",11.0,9.8,4.7,14.0,11.8,11.3,"accent",0,None)],
"tsukuyomi":[
("tsukuyomi_fan_crescent_l",0.8,11.4,4.6,4.2,15.6,11.4,"gem",-22.5,(2.5,13.5,8)),
("tsukuyomi_fan_crescent_r",11.8,11.4,4.6,15.2,15.6,11.4,"gem",22.5,(13.5,13.5,8)),
("tsukuyomi_moon_rivet",6.2,5.0,4.4,9.8,8.6,11.6,"accent",0,None)],
"izanagi":[
("izanagi_creation_drop",6.0,13.2,4.3,10.0,16.0,11.7,"gem",0,None),
("izanagi_spiral_l",2.0,10.0,4.7,5.4,12.8,11.3,"accent",22.5,(3.7,11.4,8)),
("izanagi_spiral_r",10.6,10.0,4.7,14.0,12.8,11.3,"accent",-22.5,(12.3,11.4,8))],
"izanami":[
("izanami_ash_hook",9.0,11.8,4.6,15.2,15.8,11.4,"edge",22.5,(12.1,13.8,8)),
("izanami_wither_branch_l",2.0,11.4,4.7,5.4,14.6,11.3,"accent",-22.5,(3.7,13,8)),
("izanami_wither_branch_r",6.0,13.8,4.7,9.0,16.0,11.3,"gem",0,None)],
"indra":[
("indra_vajra_prong_l",0.8,11.0,4.5,4.8,15.0,11.5,"gem",-22.5,(2.8,13,8)),
("indra_vajra_prong_r",11.2,11.0,4.5,15.2,15.0,11.5,"gem",22.5,(13.2,13,8)),
("indra_vajra_hub",6.0,10.0,4.2,10.0,12.4,11.8,"accent",0,None)],
"agni":[
("agni_flame_tongue_l",1.4,11.4,4.6,5.2,15.8,11.4,"gem",-22.5,(3.3,13.6,8)),
("agni_flame_tongue_r",10.8,11.4,4.6,14.6,15.8,11.4,"accent",22.5,(12.7,13.6,8)),
("agni_altar_socket",6.0,9.8,4.4,10.0,12.0,11.6,"edge",0,None)],
"varuna":[
("varuna_makara_head",5.0,13.0,4.4,11.0,16.0,11.6,"gem",0,None),
("varuna_noose_l",1.2,8.6,4.7,5.0,11.4,11.3,"accent",22.5,(3.1,10,8)),
("varuna_noose_r",11.0,8.6,4.7,14.8,11.4,11.3,"accent",-22.5,(12.9,10,8))],
"vayu":[
("vayu_wind_streamer_l",0.8,7.8,4.8,3.2,14.8,11.2,"accent",-22.5,(2,11.3,8)),
("vayu_wind_streamer_r",12.8,7.8,4.8,15.2,14.8,11.2,"gem",22.5,(14,11.3,8)),
("vayu_airfoil_grip",6.0,5.0,4.5,10.0,9.0,11.5,"edge",0,None)],
"kali":[
("kali_broad_edge",2.0,11.4,4.5,14.0,16.0,11.5,"edge",22.5,(8,13.7,8)),
("kali_dark_guard",2.0,8.6,4.7,14.0,10.0,11.3,"accent",0,None),
("kali_red_spine",7.2,12.2,4.4,8.8,16.0,11.6,"gem",0,None)],
"shiva":[
("shiva_trishula_center",6.2,12.0,4.3,9.8,16.0,11.7,"gem",0,None),
("shiva_trishula_side_l",1.4,10.4,4.7,5.0,14.6,11.3,"accent",-22.5,(3.2,12.5,8)),
("shiva_damaru",10.8,8.0,4.4,14.0,11.0,11.6,"edge",22.5,(12.4,9.5,8))],
"ganesha":[
("ganesha_trunk_curve_l",1.0,7.8,4.7,5.0,10.8,11.3,"edge",-22.5,(3,9.3,8)),
("ganesha_trunk_curve_r",10.0,9.0,4.7,14.0,12.0,11.3,"edge",22.5,(12,10.5,8)),
("ganesha_lotus_boss",5.8,12.0,4.3,10.2,15.8,11.7,"gem",0,None)],
"fenice":[
("fenice_phoenix_vane_l",1.4,9.0,4.7,6.2,12.2,11.3,"accent",-22.5,(3.8,10.6,8)),
("fenice_phoenix_vane_r",9.8,11.0,4.7,14.6,14.2,11.3,"gem",22.5,(12.2,12.6,8)),
("fenice_ember_tip",6.0,13.8,4.3,10.0,16.0,11.7,"gem",0,None)],
"griffin":[
("griffin_eagle_talon_l",0.8,11.2,4.6,4.6,16.0,11.4,"gem",-22.5,(2.7,13.6,8)),
("griffin_eagle_talon_r",11.4,11.2,4.6,15.2,16.0,11.4,"gem",22.5,(13.3,13.6,8)),
("griffin_lion_cuff",4.8,6.4,4.4,11.2,9.0,11.6,"edge",0,None)],
"kraken":[
("kraken_suction_l",1.6,8.0,4.5,5.0,10.0,11.5,"gem",0,None),
("kraken_suction_r",11.0,8.0,4.5,14.4,10.0,11.5,"gem",0,None),
("kraken_barbed_tip",5.4,13.0,4.5,10.6,16.0,11.5,"edge",22.5,(8,14.5,8))],
"chimera":[
("chimera_lion_fang",0.8,12.0,4.5,4.6,16.0,11.5,"metal",-22.5,(2.7,14,8)),
("chimera_goat_fang",5.8,13.0,4.3,10.2,16.0,11.7,"gem",0,None),
("chimera_serpent_fang",11.4,11.2,4.5,15.2,15.4,11.5,"accent",22.5,(13.3,13.3,8))],
"cerberus":[
("cerberus_head_left",0.8,11.0,4.4,4.8,15.6,11.6,"edge",-22.5,(2.8,13.3,8)),
("cerberus_head_center",5.8,12.0,4.2,10.2,16.0,11.8,"gem",0,None),
("cerberus_head_right",11.2,11.0,4.4,15.2,15.6,11.6,"accent",22.5,(13.2,13.3,8))],
"pegasus":[
("pegasus_wing_l",0.8,9.2,4.7,5.2,14.0,11.3,"gem",-22.5,(3,11.6,8)),
("pegasus_wing_r",10.8,9.2,4.7,15.2,14.0,11.3,"accent",22.5,(13,11.6,8)),
("pegasus_mane_fin",6.0,12.0,4.4,10.0,16.0,11.6,"edge",0,None)],
"titan":[
("titan_tectonic_plate_l",1.2,7.0,4.5,6.0,10.0,11.5,"edge",-22.5,(3.6,8.5,8)),
("titan_tectonic_plate_r",10.0,7.0,4.5,14.8,10.0,11.5,"edge",22.5,(12.4,8.5,8)),
("titan_heavy_knuckle",3.0,11.0,4.3,13.0,15.6,11.7,"metal",0,None)],
"oracle":[
("oracle_sight_ring_l",1.0,10.0,4.6,5.0,14.0,11.4,"accent",-22.5,(3,12,8)),
("oracle_sight_ring_r",11.0,10.0,4.6,15.0,14.0,11.4,"accent",22.5,(13,12,8)),
("oracle_crystal_crown",5.6,12.2,4.2,10.4,16.0,11.8,"gem",0,None)]
}

def apply_identity_silhouette(elements, identity):
    if identity not in SILHOUETTE_TUNING:
        raise ValueError(f"Missing mythic silhouette tuning for {identity}")
    sx, sy = SILHOUETTE_TUNING[identity]
    for element in elements:
        for axis, scale in ((0, sx), (1, sy)):
            for endpoint in ("from", "to"):
                value = element[endpoint][axis]
                element[endpoint][axis] = round(8.0 + (value - 8.0) * scale, 3)
        # Keep rotation pivots attached to their parts as identity proportions change.
        rotation = element.get("rotation")
        if rotation:
            pivot = rotation["origin"]
            pivot[0] = round(8.0 + (pivot[0] - 8.0) * sx, 3)
            pivot[1] = round(8.0 + (pivot[1] - 8.0) * sy, 3)

def add_identity_parts(identity, add):
    if identity not in IDENTITY_PARTS:
        raise ValueError(f"Missing mythology-specific geometry for {identity}")
    for part in IDENTITY_PARTS[identity]:
        add(*part)

def add_category_fittings(kind, add):
    """Add two practical construction details for every weapon form."""
    fittings = {
        "spear": [
            ("spear_butt_cap",6.7,.4,6.2,9.3,1.5,9.8,"metal"),
            ("spear_shaft_socket",6.2,5.3,4.8,9.8,6.2,11.2,"accent"),
        ],
        "gauntlet": [
            ("gauntlet_wrist_bracer",3.4,1.2,4.5,12.6,3.0,11.5,"edge"),
            ("gauntlet_thumb_guard",9.5,6.0,4.4,13.5,9.5,11.6,"metal"),
        ],
        "sword": [
            ("sword_crossguard_pin_left",3.4,6.0,4.7,5.0,7.1,11.3,"accent"),
            ("sword_crossguard_pin_right",11.0,6.0,4.7,12.6,7.1,11.3,"accent"),
        ],
        "bow": [
            ("bow_upper_nock",6.8,13.8,5.0,9.2,15.0,11.0,"accent"),
            ("bow_lower_nock",6.8,.8,5.0,9.2,2.0,11.0,"accent"),
        ],
        "dagger": [
            ("dagger_guard_pin_left",4.5,5.6,4.6,6.1,6.7,11.4,"accent"),
            ("dagger_guard_pin_right",9.9,5.6,4.6,11.5,6.7,11.4,"accent"),
        ],
        "dual_swords": [
            ("dual_blade_fuller_left",3.5,9.0,4.5,4.3,14.5,5.2,"accent"),
            ("dual_blade_fuller_right",11.7,9.0,4.5,12.5,14.5,5.2,"accent"),
        ],
        "maul": [
            ("maul_head_band",2.5,12.0,4.4,13.5,13.2,11.6,"edge"),
            ("maul_haft_collar",6.0,7.2,4.7,10.0,8.4,11.3,"accent"),
        ],
        "trident": [
            ("trident_neck_collar",5.7,8.8,4.6,10.3,9.8,11.4,"accent"),
            ("trident_tine_socket",6.0,13.8,4.7,10.0,14.8,11.3,"edge"),
        ],
        "axe": [
            ("axe_head_socket",5.8,8.4,4.6,10.2,9.6,11.4,"edge"),
            ("axe_poll_cap",10.8,11.0,4.7,13.2,12.2,11.3,"metal"),
        ],
        "shield": [
            ("shield_hand_grip",6.1,6.8,3.9,9.9,8.6,5.4,"edge"),
            ("shield_rivet_band",4.0,11.8,4.7,12.0,12.7,11.3,"accent"),
        ],
        "hammer": [
            ("hammer_neck_socket",6.0,9.2,4.6,10.0,10.4,11.4,"edge"),
            ("hammer_face_rim",2.5,13.8,4.6,13.5,14.8,11.4,"accent"),
        ],
        "sickle": [
            ("sickle_blade_heel",9.8,11.0,4.7,12.0,13.0,11.3,"edge"),
            ("sickle_grip_ring",6.0,3.4,4.7,10.0,4.4,11.3,"accent"),
        ],
        "staff": [
            ("staff_upper_ferrule",6.2,13.0,4.7,9.8,14.2,11.3,"edge"),
            ("staff_lower_ferrule",6.2,1.8,4.7,9.8,3.0,11.3,"accent"),
        ],
        "scythe": [
            ("scythe_blade_socket",8.6,11.0,4.5,11.2,12.4,11.5,"edge"),
            ("scythe_counterweight",6.2,.8,4.7,9.8,2.0,11.3,"metal"),
        ],
        "feather": [
            ("feather_quill_collar",6.1,4.8,4.6,9.9,6.0,11.4,"edge"),
            ("feather_vane_rivet",6.8,12.0,4.7,9.2,13.0,11.3,"accent"),
        ],
        "claw": [
            ("claw_joint_left",3.3,8.9,4.8,5.5,10.2,11.2,"accent"),
            ("claw_joint_right",10.5,8.9,4.8,12.7,10.2,11.2,"accent"),
        ],
        "chain": [
            ("chain_swivel_ring",5.8,6.4,4.4,10.2,7.6,11.6,"edge"),
            ("chain_terminal_clasp",6.2,13.2,4.5,9.8,14.6,11.5,"accent"),
        ],
        "khopesh": [
            ("khopesh_blade_heel",9.0,11.0,4.7,11.4,12.2,11.3,"edge"),
            ("khopesh_grip_wrap",6.0,3.0,4.7,10.0,4.2,11.3,"accent"),
        ],
        "mace": [
            ("mace_head_collar",5.8,11.2,4.5,10.2,12.4,11.5,"edge"),
            ("mace_haft_band",6.0,4.2,4.7,10.0,5.4,11.3,"accent"),
        ],
        "katana": [
            ("katana_tsuba",5.2,6.0,4.5,10.8,7.2,11.5,"edge"),
            ("katana_hilt_wrap",6.0,2.8,4.7,10.0,4.0,11.3,"accent"),
        ],
        "fan": [
            ("fan_hinge_pin",7.0,4.0,4.5,9.0,6.0,11.5,"metal"),
            ("fan_handle_cap",6.3,1.0,4.7,9.7,2.2,11.3,"accent"),
        ],
        "vajra": [
            ("vajra_center_grip",5.6,7.0,4.6,10.4,8.2,11.4,"edge"),
            ("vajra_end_ring",6.0,13.6,4.7,10.0,14.8,11.3,"accent"),
        ],
        "tentacle": [
            ("tentacle_suction_left",2.2,9.2,4.6,4.8,11.8,11.4,"accent"),
            ("tentacle_suction_right",11.2,9.2,4.6,13.8,11.8,11.4,"accent"),
        ],
        "triple": [
            ("triple_fang_mount_left",2.0,7.0,4.8,5.5,8.8,11.2,"edge"),
            ("triple_fang_mount_right",10.5,7.0,4.8,14.0,8.8,11.2,"edge"),
        ],
        "crystal": [
            ("crystal_setting_base",5.2,4.0,4.3,10.8,6.4,11.7,"edge"),
            ("crystal_guard_rail",3.0,10.3,4.6,13.0,11.3,11.4,"accent"),
        ],
    }
    if kind not in fittings:
        raise ValueError(f"Missing category fittings for weapon form {kind}")
    for fitting in fittings[kind]:
        add(*fitting)




def model_elements(kind,seed,identity,pixels,palette):
    # All parts have real depth. Every ID gets independent proportions and a distinct crest.
    d=seed;w=0.75+(d[0]%5)*.12;z0=5.2+(d[1]%4)*.25;elements=[]
    def add(name,x1,y1,z1,x2,y2,z2,mat="metal",angle=0,origin=None,sprite=False):
        x1,y1,z1,x2,y2,z2=map(float,(x1,y1,z1,x2,y2,z2))
        if min(x1,y1,z1)<0 or max(x2,y2,z2)>16 or not(x1<x2 and y1<y2 and z1<z2):return
        pivot=tuple(map(float,origin or ((x1+x2)/2,(y1+y2)/2,(z1+z2)/2)))
        if angle:
            rad=math.radians(float(angle))
            def within_rotated_bounds(ax1,ay1,ax2,ay2):
                for xx in (ax1,ax2):
                    for yy in (ay1,ay2):
                        dx,dy=xx-pivot[0],yy-pivot[1]
                        rx=pivot[0]+dx*math.cos(rad)-dy*math.sin(rad)
                        ry=pivot[1]+dx*math.sin(rad)+dy*math.cos(rad)
                        # Keep a 0.05-block safety margin so 3-decimal model
                        # coordinates remain inside the bounds after serialization.
                        if rx < 0.05 or rx > 15.95 or ry < 0.05 or ry > 15.95:
                            return False
                return True
            if not within_rotated_bounds(x1,y1,x2,y2):
                cx,cy=(x1+x2)/2,(y1+y2)/2
                low,high=0.0,1.0
                for _ in range(32):
                    scale=(low+high)/2
                    sx1,sy1=cx+(x1-cx)*scale,cy+(y1-cy)*scale
                    sx2,sy2=cx+(x2-cx)*scale,cy+(y2-cy)*scale
                    if within_rotated_bounds(sx1,sy1,sx2,sy2):low=scale
                    else:high=scale
                if low < 0.35:
                    raise ValueError(f"{identity}/{name} cannot be fitted inside rotated model bounds")
                x1,y1,x2,y2=cx+(x1-cx)*low,cy+(y1-cy)*low,cx+(x2-cx)*low,cy+(y2-cy)*low
                if not within_rotated_bounds(x1,y1,x2,y2):
                    raise ValueError(f"{identity}/{name} remains outside rotated model bounds")
        el={"name":name,"from":[round(x1,3),round(y1,3),round(z1,3)],"to":[round(x2,3),round(y2,3),round(z2,3)],"faces":bb.cube_faces(mat,sprite=(sprite and name=="weapon_sprite_body"))}
        if angle:el["rotation"]={"angle":angle,"axis":"z","origin":[round(x,3) for x in pivot],"rescale":True}
        elements.append(el)
    # The 64x64 front art is reconstructed from textured row-run cuboids below.
    # Category-specific structural silhouettes.
    if kind in ("shield","gauntlet"):
        add("primary_guard",3,4,5.0,13,14,11.0,"metal",sprite=True)
        add("central_boss",6,7,4.6,10,11,11.4,"gem")
        if kind=="shield":
            add("upper_rim",2.5,13.2,5.0,13.5,14.2,11.0,"accent")
            add("lower_point",6.5,2.5,5.5,9.5,5.5,10.5,"gem")
            add("left_guard_strap",3.5,6,4.8,5.0,11,11.2,"edge")
            add("right_guard_strap",11.0,6,4.8,12.5,11,11.2,"edge")
        else:
            for j in range(4):add(f"finger_plate_{j}",3+j*2.4,11.5,5,5+j*2.4,15.5,11,"accent",22.5,(4+j*2.4,13.5,8))
    elif kind=="bow":
        # Mirrored left/right limbs must each have valid positive-width cuboids.
        # The earlier formula reversed the X bounds on the left side, silently
        # dropping that limb and its tip and leaving only ten model elements.
        add("grip",7,5,5.5,9,11,10.5,"edge")
        add("bow_limb_left",3.5,9,5.5,6.8,15.4,10.5,"metal",-22.5,(5.2,12.1,8))
        add("bow_limb_right",9.2,9,5.5,12.5,15.4,10.5,"metal",22.5,(10.8,12.1,8))
        add("bow_tip_left",2.8,14.1,5.1,5.4,16,10.9,"gem")
        add("bow_tip_right",10.6,14.1,5.1,13.2,16,10.9,"gem")
        add("bow_string",7.75,.6,7.7,8.25,15.4,8.3,"accent")
    elif kind in ("chain","tentacle"):
        add("handle",7.1,.4,5.8,8.9,5,10.2,"edge")
        for j in range(5):
            y=5+j*1.55
            add(f"articulated_link_{j}",6.2+(j%2)*1.1,y,5.4,9.8+(j%2)*1.1,y+1.4,10.6,"accent" if j%2 else "metal",22.5 if j%2 else -22.5,(8,y+.7,8))
        add("terminal_head",5.2,12.5,5.0,11.5,15.8,11.0,"gem")
        for j in range(3):add(f"terminal_barb_{j}",5+j*2,14,4.9,7+j*2,16,11.1,"accent",22.5*((j%2)*2-1),(6+j*2,15,8))
    elif kind=="fan":
        add("fan_hub",6.3,3,5.0,9.7,6,11.0,"gem")
        for j in range(7):
            x=2.5+j*1.8
            add(f"fan_rib_{j}",x,5,5.6,x+1.1,15.5,10.4,"metal",22.5 if j%2 else -22.5,(8,7,8))
        add("fan_guard",3,4,5,13,5,11,"accent")
    elif kind in ("feather","claw","triple","crystal"):
        if kind=="feather":
            add("feather_spine",7.5,.5,6,8.5,15.5,10,"edge",sprite=True)
            for j in range(6):
                y=3+j*1.8
                add(f"vane_left_{j}",4.0,y,5.6,7.8,y+1.3,10.4,"accent",22.5,(6,y+.6,8))
                add(f"vane_right_{j}",8.2,y,5.6,12.0,y+1.3,10.4,"gem",-22.5,(10,y+.6,8))
        elif kind=="claw":
            add("palm_plate",4,5,5,12,10,11,"edge",sprite=True)
            for j in range(3):
                x=3+j*3.7
                add(f"talon_{j}",x,9,5.1,x+2.2,16,10.9,"metal",(-1 if j%2 else 1)*22.5,(x+1,12,8))
            add("wrist_cuff",4,4,5.0,12,6,11.0,"accent")
            add("knuckle_plate",5,7,4.8,11,9,11.2,"gem")
        elif kind=="triple":
            add("triple_socket",5,4,5,11,8,11,"edge",sprite=True)
            for j in range(3):
                x=2.2+j*4.5
                add(f"fang_{j}",x,8,5,x+2.8,15.8,11,"gem" if j==1 else "metal",(-1 if j==0 else 1)*22.5,(x+1.4,12,8))
            add("triple_grip",6.5,1,5.5,9.5,7,10.5,"edge")
            add("triple_crossbar",4,7,5,12,8,11,"accent")
        else:
            add("crystal_cage",4,5,5,12,13,11,"edge",sprite=True)
            add("crystal_core",6,7,4.5,10,12,11.5,"gem",22.5,(8,9.5,8))
            for j in range(4):
                add(f"cage_prong_{j}",3+j*2.6,11,5.1,4+j*2.6,15.5,10.9,"accent",22.5*((j%2)*2-1),(4+j*2.6,13,8))
    elif kind=="dual_swords":
        for side in (-1,1):
            x=8+side*3
            add(f"blade_{side}",x-1,8,5.3,x+1,15.8,10.7,"metal",22.5*side,(x,12,8),sprite=(side<0))
            add(f"guard_{side}",x-2.2,7,5.1,x+2.2,7.8,10.9,"accent")
            add(f"grip_{side}",x-.8,1,5.8,x+.8,6.9,10.2,"edge")
    elif kind=="trident":
        add("central_tine",7,11,5.1,9,16,10.9,"gem",sprite=True)
        add("left_tine",2.5,10.5,5.5,5.2,15,10.5,"metal",22.5,(4,13,8))
        add("right_tine",10.8,10.5,5.5,13.5,15,10.5,"metal",-22.5,(12,13,8))
        add("cross_socket",5,9.5,5,11,11,11,"accent")
        add("shaft",7.2,.4,5.8,8.8,10.2,10.2,"edge")
        add("tine_socket_left",3.8,10.1,5.1,5.5,11.2,10.9,"gem")
        add("tine_socket_right",10.5,10.1,5.1,12.2,11.2,10.9,"gem")
    elif kind=="vajra":
        add("central_grip",6.7,5,5.4,9.3,11,10.6,"edge",sprite=True)
        for y,flip in ((1,1),(11,-1)):
            add(f"vajra_hub_{y}",5.2,y,5.1,10.8,y+3.5,10.9,"accent")
            for j in range(3):
                x=6+j*2
                add(f"vajra_prong_{y}_{j}",x,y+(0 if flip==1 else 2.2),5.0,x+1.1,y+(3.5 if flip==1 else 3.5),11.0,"gem",22.5*((j%2)*2-1),(x+.5,y+1.7,8))
    else:
        # Long haft + ID-specific head. The head category changes the weapon silhouette.
        add("haft",7.15,.4,5.8,8.85,11.2,10.2,"edge",sprite=(kind in ("spear","sword","katana","dagger","sickle","scythe","khopesh")))
        for j in range(4):
            y=1.4+j*2.0
            add(f"grip_wrap_{j}",6.8,y,5.5,9.2,y+.32,10.5,"accent",22.5,(8,y+.16,8))
        if kind in ("spear","staff"):
            add("primary_head",6.1,11,5.1,9.9,15.8,10.9,"gem" if kind=="spear" else "metal",sprite=True)
            add("head_socket",5.5,10.5,5.0,10.5,12.3,11,"accent")
            if kind=="staff":
                add("orbital_left",2.5,12,5.5,5.3,15,10.5,"gem",22.5,(4,13.5,8))
                add("orbital_right",10.7,12,5.5,13.5,15,10.5,"gem",-22.5,(12,13.5,8))
        elif kind in ("sword","katana","dagger","khopesh"):
            add("blade_core",5.8,10.2,5.1,10.2,16,10.9,"metal",sprite=True)
            add("blade_edge",6.1,11,4.9,7.1,15.4,11.1,"gem",22.5,(6.6,13,8))
            add("guard",3.8,9.5,5,12.2,10.4,11,"accent")
            if kind in ("katana","khopesh"):add("signature_curve",9.4,12,5.0,13.5,15.5,11,"gem",22.5,(11,13.5,8))
        elif kind in ("axe","hammer","maul","mace"):
            add("head_block",2.5,11.5,5.1,13.5,15.5,10.9,"metal",sprite=True)
            add("head_face_left",1,11.8,5.0,4.4,14.9,11,"gem",22.5,(2.7,13.3,8))
            add("head_face_right",11.6,11.8,5,15,14.9,11,"accent",-22.5,(13.3,13.3,8))
            if kind=="mace":
                for j in range(4):
                    add(f"mace_spike_{j}",5+j*1.4,14,4.8,6.1+j*1.4,16,11.2,"gem",22.5*((j%2)*2-1),(5.5+j*1.4,15,8))
        elif kind in ("sickle","scythe"):
            for j in range(4):
                y=11+j*1.15
                add(f"curved_blade_segment_{j}",8+j*.7,y,5.0,10+j*.7,y+1.8,11.0,"metal",22.5,(9+j*.7,y+.8,8),sprite=(j==0))
            add("blade_tip",12.2,14.2,5,15.6,16,11,"gem",22.5,(14,15,8))
        else:
            add("signature_head",4,11,5,12,15.8,11,"metal",sprite=True)
    # Replace the old universal full-length haft and square grip rings with profiles
    # sized to each weapon family. The base icon above remains the only sprite-mapped cube.
    obsolete_handles = {"haft","shaft","handle","grip","triple_grip","central_grip","grip_-1","grip_1"}
    elements = [e for e in elements if e["name"] not in obsolete_handles and not re.fullmatch(r"grip_wrap_\d+", e["name"])]

    def add_wrap_set(prefix, x1, x2, y_values, z_front=5.92, z_back=10.08):
        for j, y in enumerate(y_values):
            angle = 22.5 if j % 2 == 0 else -22.5
            material = "accent" if j % 2 == 0 else "gem"
            # Separate front/back straps sit partly inside the grip core so none float.
            add(f"{prefix}_wrap_front_{j}", x1, y, z_front, x2, y + 0.28, z_front + 0.42,
                material, angle, (8, y + 0.14, 8))
            add(f"{prefix}_wrap_back_{j}", x1, y, z_back - 0.42, x2, y + 0.28, z_back,
                material, angle, (8, y + 0.14, 8))

    def add_grip_profile(prefix, x1, x2, y1, y2, z1=6.25, z2=9.75,
                         wrap_count=3, pommel=True, ferrule=True):
        add(f"{prefix}_core", x1, y1, z1, x2, y2, z2, "edge")
        # A narrow metal spine/inlay adds a readable front-facing edge without widening the grip.
        add(f"{prefix}_spine", (x1+x2)/2-0.22, y1+0.45, z1-0.28,
            (x1+x2)/2+0.22, y2-0.45, z1+0.08, "metal")
        if wrap_count > 0 and y2 - y1 > 1.5:
            usable = max(0.4, y2-y1-1.3)
            ys = [y1+0.65 + usable*j/max(1,wrap_count-1) for j in range(wrap_count)]
            add_wrap_set(prefix, x1-0.08, x2+0.08, ys, z_front=z1-0.12, z_back=z2+0.12)
        if pommel:
            add(f"{prefix}_pommel", x1-0.38, y1-0.95, z1-0.38,
                x2+0.38, y1+0.18, z2+0.38, "metal")
            add(f"{prefix}_pommel_gem", (x1+x2)/2-0.34, y1-0.72, z1-0.58,
                (x1+x2)/2+0.34, y1-0.18, z1-0.14, "gem")
        if ferrule:
            add(f"{prefix}_upper_ferrule", x1-0.22, y2-0.32, z1-0.26,
                x2+0.22, y2+0.30, z2+0.26, "accent")

    if kind in ("sword","katana","khopesh"):
        add_grip_profile("hilt",7.18,8.82,2.15,9.45,wrap_count=3)
    elif kind == "dagger":
        add_grip_profile("dagger_hilt",7.2,8.8,4.05,9.45,wrap_count=2)
    elif kind in ("spear","staff","axe","hammer","maul","mace","trident"):
        shaft_top = 10.5 if kind == "trident" else 11.2
        add("pole_shaft",7.38,0.45,6.72,8.62,shaft_top,9.28,"edge")
        add_grip_profile("pole_grip",7.05,8.95,1.9,7.55,wrap_count=3,pommel=True,ferrule=True)
        add("pole_butt_cap",6.9,0.35,6.35,9.1,1.05,9.65,"metal")
    elif kind == "scythe":
        add("scythe_shaft",7.4,0.45,6.7,8.6,11.1,9.3,"edge")
        add_grip_profile("scythe_lower_grip",7.05,8.95,1.65,4.5,wrap_count=2)
        add_grip_profile("scythe_upper_grip",7.05,8.95,7.0,9.4,wrap_count=2,pommel=False)
        add("scythe_butt_cap",6.9,0.35,6.3,9.1,1.1,9.7,"metal")
    elif kind == "sickle":
        add_grip_profile("sickle_hilt",7.2,8.8,4.1,10.25,wrap_count=2)
    elif kind == "bow":
        add_grip_profile("bow_grip",7.18,8.82,5.0,10.9,wrap_count=2)
        add("bow_grip_thumb_rest",6.65,7.0,5.55,7.35,8.25,10.45,"metal")
    elif kind == "dual_swords":
        for side in (-1,1):
            cx = 8 + side*3
            add_grip_profile(f"dual_hilt_{side}",cx-0.72,cx+0.72,1.5,6.95,
                             z1=6.25,z2=9.75,wrap_count=2)
    elif kind in ("chain","tentacle"):
        add_grip_profile("chain_hilt",7.22,8.78,0.55,4.95,wrap_count=2,pommel=False)
        add("chain_hilt_butt_cap",6.85,0.4,6.0,9.15,1.05,10.0,"metal")
    elif kind == "fan":
        add_grip_profile("fan_handle",7.05,8.95,0.45,4.55,wrap_count=1,pommel=False)
        add("fan_handle_butt_cap",6.8,0.35,6.0,9.2,1.0,10.0,"metal")
    elif kind == "vajra":
        add_grip_profile("vajra_grip",6.72,9.28,5.0,10.8,wrap_count=2,
                         pommel=False,ferrule=True)
    elif kind == "feather":
        add_grip_profile("feather_grip",7.25,8.75,0.6,5.0,wrap_count=2,pommel=False)
        add("feather_grip_butt_cap",6.85,0.4,6.0,9.15,1.05,10.0,"metal")
    elif kind == "triple":
        add_grip_profile("triple_hilt",6.8,9.2,1.0,7.0,wrap_count=2)
    elif kind == "crystal":
        add_grip_profile("crystal_hilt",7.2,8.8,0.55,5.3,wrap_count=2,pommel=False)
        add("crystal_hilt_butt_cap",6.85,0.4,6.0,9.15,1.05,10.0,"metal")
    elif kind == "shield":
        # Shield straps are already on the reverse face; add a padded rear grip bridge.
        add("shield_padded_grip",6.0,6.4,3.75,10.0,8.4,5.35,"edge")
        add("shield_grip_buckle",7.1,7.0,3.45,8.9,7.8,4.1,"metal")
    elif kind == "gauntlet":
        add("gauntlet_palm_grip",5.0,4.2,5.0,11.0,7.0,10.8,"edge")
        add("gauntlet_palm_buckle",6.4,5.0,4.7,9.6,6.0,11.1,"gem")
    elif kind == "claw":
        add("claw_wrist_grip",5.0,3.0,5.8,11.0,5.6,10.2,"edge")
        add("claw_wrist_lock",6.4,4.0,5.55,9.6,4.65,10.45,"metal")

    apply_identity_silhouette(elements, identity)
    add_identity_parts(identity, add)
    # The base silhouette already carries the weapon form; avoid a repeated radial ornament ring.
    add_category_fittings(kind, add)
    seal_radius=.65+(d[7]%5)*.12
    add("maker_seal",8-seal_radius,2.2-seal_radius,4.6,8+seal_radius,2.2+seal_radius,11.4,"gem")

    # Minecraft Java item models are cuboid-based. Earlier details used a 5–7 block
    # depth across almost every fitting, which made the 3D silhouettes look like
    # stacked crates. Compress thickness by weapon family while retaining a little
    # extra mass on hammers, axes, shields and gauntlets.
    depth_scale = {
        "sword":0.38, "dagger":0.36, "katana":0.37, "khopesh":0.40,
        "dual_swords":0.36, "spear":0.40, "trident":0.44, "staff":0.40,
        "axe":0.48, "hammer":0.50, "maul":0.50, "mace":0.48,
        "scythe":0.40, "sickle":0.38, "bow":0.34, "fan":0.34,
        "feather":0.34, "chain":0.40, "tentacle":0.40, "vajra":0.40,
        "shield":0.48, "gauntlet":0.48, "claw":0.40, "triple":0.42,
        "crystal":0.40,
    }.get(kind,0.42)
    for element in elements:
        local_scale = 0.72 if element["name"] == "weapon_sprite_body" else depth_scale
        z1, z2 = element["from"][2], element["to"][2]
        element["from"][2] = round(8.0 + (z1 - 8.0) * local_scale, 3)
        element["to"][2] = round(8.0 + (z2 - 8.0) * local_scale, 3)

    # Build the visible weapon face as 32x32 textured voxel runs.
    # Each cell samples 2x2 pixels from the 64x64 icon and becomes a half-block cuboid.
    # Transparent cells are omitted; each front/back face uses only its matching UV slice.
    mask = [[False for _ in range(32)] for _ in range(32)]
    for gy in range(32):
        for gx in range(32):
            alpha = max(
                pixels[gy*2+dy][gx*2+dx][3]
                for dy in range(2) for dx in range(2)
            )
            mask[gy][gx] = alpha >= 32

    components, seen = [], set()
    for gy in range(32):
        for gx in range(32):
            if not mask[gy][gx] or (gx,gy) in seen:
                continue
            stack, component = [(gx,gy)], []
            seen.add((gx,gy))
            while stack:
                px,py=stack.pop()
                component.append((px,py))
                for ny in range(max(0,py-1),min(32,py+2)):
                    for nx in range(max(0,px-1),min(32,px+2)):
                        if mask[ny][nx] and (nx,ny) not in seen:
                            seen.add((nx,ny))
                            stack.append((nx,ny))
            components.append(component)
    if not components:
        raise ValueError(f"{identity} icon has no opaque silhouette pixels")
    largest = max(range(len(components)), key=lambda n:len(components[n]))
    kept = set(components[largest])
    for component in components:
        if len(component) >= 3:
            kept.update(component)

    for gy in range(32):
        gx=0
        run_index=0
        while gx<32:
            if (gx,gy) not in kept:
                gx+=1
                continue
            start=gx
            while gx<32 and (gx,gy) in kept:
                gx+=1
            end=gx
            samples=[
                pixels[gy*2+dy][px*2+dx][:3]
                for px in range(start,end)
                for dy in range(2) for dx in range(2)
                if pixels[gy*2+dy][px*2+dx][3] >= 32
            ]
            avg=tuple(sum(c[k] for c in samples)//max(1,len(samples)) for k in range(3))
            material_colors={"edge":palette[3],"accent":palette[1],"metal":palette[0],"gem":palette[2]}
            material=min(
                material_colors,
                key=lambda key:sum((avg[k]-material_colors[key][k])**2 for k in range(3))
            )
            x1,x2=start*0.5,end*0.5
            y1,y2=16-(gy+1)*0.5,16-gy*0.5
            add(f"icon_voxel_{gy:02d}_{run_index:02d}",x1,y1,3.8,x2,y2,5.0,material)
            element=elements[-1]
            uv=[round(start*0.5,3),round(gy*0.5,3),round(end*0.5,3),round((gy+1)*0.5,3)]
            element["faces"]["north"]={"uv":uv,"texture":"#layer0"}
            element["faces"]["south"]={"uv":uv,"texture":"#layer0"}
            run_index+=1

    if len(elements)<12:raise ValueError(f"{kind} generated too few parts: {len(elements)}")
    return elements

def save_png(path,width,height,pixels):
    rows=[bytearray(channel for px in row for channel in px) for row in pixels]
    bb.png_write_rgba(path,width,height,rows)

def main():
    designs=read_designs();atlas=[[ (0,0,0,0) for _ in range(640)] for _ in range(320)]
    sprite_hashes=set();geometry_hashes=set();element_counts=[]
    for i,row in enumerate(designs):
        wid=row["id"];kind=KINDS[wid];seed=hashlib.sha256((wid+"|"+row["weapon"]+"|"+row["direction"]).encode()).digest();pal=colors(wid)
        pixels=icon(kind,seed,pal,wid);name=f"weapon_{i+1:02d}"
        save_png(TEX/f"{name}.png",64,64,pixels)
        sprite_hashes.add(hashlib.sha256((TEX/f"{name}.png").read_bytes()).hexdigest())
        for y in range(64):
            for x in range(64):atlas[(i//10)*64+y][(i%10)*64+x]=pixels[y][x]
        swatches=[(*pal[3],255),(*pal[1],255),(*pal[0],255),(*pal[2],255)]
        mat=[[swatches[min(3,x//4)] for x in range(16)] for _ in range(16)]
        save_png(TEX/f"{name}_materials.png",16,16,mat)
        elements=model_elements(kind,seed,wid,pixels,pal)
        element_counts.append(len(elements))
        model=bb.model_json(i,elements)
        (MODEL/f"{name}.json").write_text(json.dumps(model,ensure_ascii=False,indent=2)+"\n",encoding="utf-8")
        source=bb.bbmodel_json(i,elements,TEX/f"{name}.png",TEX/f"{name}_materials.png")
        source["name"]=f"CITY AWAKENING {row['figure']} — {row['weapon']} [{wid}]"
        source["model_identifier"]=name
        (SOURCE/f"{name}.bbmodel").write_text(json.dumps(source,ensure_ascii=False,indent=2)+"\n",encoding="utf-8")
        geometry_hashes.add(hashlib.sha256(json.dumps([(e["from"],e["to"],e.get("rotation")) for e in elements],sort_keys=True).encode()).hexdigest())
    save_png(TEX/"weapon_atlas.png",640,320,atlas)
    manifest={"count":len(designs),"weapons":[{"id":r["id"],"figure":r["figure"],"weapon":r["weapon"],"kind":KINDS[r["id"]],"elements":element_counts[j]} for j,r in enumerate(designs)],"unique_icons":len(sprite_hashes),"unique_geometries":len(geometry_hashes)}
    (RP/"mythic-weapon-manifest.json").write_text(json.dumps(manifest,ensure_ascii=False,indent=2)+"\n",encoding="utf-8")
    readme = """# CITY: AWAKENING — Mythic Blockbench weapon sources v0.11.0

This directory contains **50 individually designed mythic weapon projects**. It is not a ten-archetype/five-tier reskin set.

## Files
- `weapon_01.bbmodel` through `weapon_50.bbmodel`: editable Blockbench Java Block/Item projects.
- `../assets/cityawakening/models/item/weapon_01.json` through `weapon_50.json`: exported Minecraft item models.
- `../assets/cityawakening/textures/item/weapon_01.png` through `weapon_50.png`: independent 64×64 inventory icons.
- Matching `*_materials.png` files: 16×16 material swatches embedded in each project.
- `../mythic-weapon-manifest.json`: ability ID, mythic figure, in-game weapon name, weapon form and cuboid count for all 50 entries.
- `../assets/cityawakening/textures/item/weapon_atlas.png`: 10×5 contact atlas for review only.

## Editing
Open a `.bbmodel` file in Blockbench using File → Open Model. The model uses the Java Block/Item format and embeds its two PNG textures. Keep the exported Java model texture paths and the corresponding `iron_sword.json` CustomModelData override in sync when editing.

## Design intent
Each ability ID has its own mythic anchor, weapon name, art-directed four-color palette, silhouette proportions, additional 3D geometry and separately composed 64×64 sigil. Do not replace these with shared rarity tiers or generic ornaments. The in-game weapon item uses CustomModelData 1–50; the ultimate mandala is a separate Nether Star item using CustomModelData 1001–1050.

## Grip and silhouette construction
- The 64×64 icon is reconstructed from 32×32 half-block row-run cuboids. Each visible run carries only its matching front/back UV slice, transparent cells are omitted, and colored material swatches form the 3D side faces. This creates a real segmented voxel silhouette instead of a full rectangular sprite plate. The icon is never stretched across a narrow grip or a small decorative cube.
- Grips are rebuilt by weapon family: compact sword and dagger hilts, long polearm hafts, a two-handed scythe with separated grip zones, paired dagger hilts, a bow riser, and handholds for shields, gauntlets, fans and chain weapons.
- Grip profiles use narrow cores, wrapped bands, metal ferrules and end caps so the handle reads as a deliberate part of the weapon instead of an oversized square stick. Blade, head, bow and ornament depth is compressed by weapon family: light weapons stay slim while hammers, axes and worn shields retain extra mass.
- The visual direction takes broad inspiration from the readable, myth-themed and power-specific identity of Minecraft large-content weapons. It does not reproduce existing Mark Age weapon models or textures.

The mythic figure and cultural motifs are design references. Unless a source explicitly attests an artifact, do not describe an inspired game weapon as a canonical historical weapon.

## Project QA
The generation pipeline checks 50 model files, 50 editable projects, unique geometry and icon data, cuboid/rotation bounds, embedded PNG integrity, model display transforms, ID/name order and all item overrides. Passing these automated checks does not replace inspection inside a Minecraft 1.21.1 client (first person, third person, GUI and dropped-item views).

## Tooling and licensing
- Blockbench: https://github.com/JannisX11/blockbench
- Blockbench BBModel documentation: https://blockbench.net/wiki/docs/bbmodel/
- Blockbench format documentation: https://blockbench.net/wiki/blockbench/formats/

Blockbench is used as an open-source editor and format reference. The weapon geometry, textures and sigils in this folder are original CITY: AWAKENING project assets; this repository does not redistribute the Blockbench application.
"""
    (SOURCE/"README.md").write_text(readme,encoding="utf-8")
    print(f"Generated {len(designs)} individually designed mythic weapons; unique icons={len(sprite_hashes)}, unique 3D geometries={len(geometry_hashes)}")
    if len(sprite_hashes)!=50 or len(geometry_hashes)!=50:raise SystemExit("Mythic weapon uniqueness check failed")
if __name__=="__main__":main()
