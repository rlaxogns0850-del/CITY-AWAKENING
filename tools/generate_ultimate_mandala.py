#!/usr/bin/env python3
"""Generate and integrate 50 deity-specific ultimate mandala assets into the pack."""
from __future__ import annotations
import hashlib, json, math, struct, zlib, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "tools"))
# Reuse the authored 50-symbol library and 50 art-directed palettes so weapon
# and ultimate visuals stay culturally and chromatically consistent.
from generate_mythic_weapon_models import ICON_SIGILS, WEAPON_PALETTES
SPEC = ROOT / "design/ultimate-mandala/ultimate_mandala_variants.json"
RP = ROOT / "resourcepack"
SIZE = 64
TEX = RP / "assets/cityawakening/textures/item/ultimate_mandala"
MODELS = RP / "assets/cityawakening/models/item/ultimate_mandala"
VANILLA = RP / "assets/minecraft/models/item"

def palette(variant, index):
    identity = variant["id"]
    if identity not in WEAPON_PALETTES or identity not in ICON_SIGILS:
        raise ValueError(f"Missing mythology-specific palette or emblem: {identity}")
    values = WEAPON_PALETTES[identity]
    return tuple(tuple(int(values[i][j:j+2], 16) for j in (0, 2, 4)) for i in range(4))

def png_chunk(kind, data):
    body=kind+data
    return struct.pack(">I",len(data))+body+struct.pack(">I",zlib.crc32(body)&0xffffffff)

def save_png(path, pixels):
    height = len(pixels)
    width = len(pixels[0]) if height else 0
    if not width or any(len(row) != width for row in pixels):
        raise ValueError(f"Invalid pixel dimensions for {path}")
    raw=b"".join(b"\0"+bytes(v for px in row for v in px) for row in pixels)
    data=b"\x89PNG\r\n\x1a\n"+png_chunk(b"IHDR",struct.pack(">IIBBBBB",width,height,8,6,0,0,0))
    data+=png_chunk(b"IDAT",zlib.compress(raw,9))+png_chunk(b"IEND",b"")
    path.parent.mkdir(parents=True,exist_ok=True);path.write_bytes(data)

class Canvas:
    def __init__(self): self.p=[[(0,0,0,0) for _ in range(SIZE)] for _ in range(SIZE)]
    def put(self,x,y,c):
        x,y=round(x),round(y)
        if 0<=x<SIZE and 0<=y<SIZE:self.p[y][x]=(*c,255)
    def line(self,x0,y0,x1,y1,c,w=1):
        n=max(1,math.ceil(max(abs(x1-x0),abs(y1-y0))))
        for i in range(n+1):
            x=x0+(x1-x0)*i/n;y=y0+(y1-y0)*i/n
            for ox in range(-(w//2),w//2+1):
                for oy in range(-(w//2),w//2+1):self.put(x+ox,y+oy,c)
    def circle(self,cx,cy,r,c,w=1):
        n=max(48,int(2*math.pi*r*2))
        for i in range(n):
            a=2*math.pi*i/n;b=2*math.pi*(i+1)/n
            self.line(cx+r*math.cos(a),cy+r*math.sin(a),cx+r*math.cos(b),cy+r*math.sin(b),c,w)
    def poly(self,pts,c,w=1):
        for i,a in enumerate(pts):
            b=pts[(i+1)%len(pts)];self.line(*a,*b,c,w)
    def diamond(self,x,y,rx,ry,c,a=0):
        pts=[]
        for k in range(4):
            t=a+k*math.pi/2;pts.append((x+rx*math.cos(t),y+ry*math.sin(t)))
        self.poly(pts,c)
    def star(self,x,y,r1,r2,n,c,a=0):
        pts=[]
        for k in range(n*2):
            t=a+k*math.pi/n-math.pi/2;r=r1 if k%2==0 else r2
            pts.append((x+r*math.cos(t),y+r*math.sin(t)))
        self.poly(pts,c)

def texture(v,index):
    primary,light,metal,dark=palette(v,index)
    d=hashlib.sha256((v["id"]+"|"+v["radial_motif"]+"|"+v["center_emblem"]).encode()).digest()
    c=Canvas();cx=cy=31.5

    # Two/three concentric bands frame the deity's own central emblem.
    ring_count=2+d[0]%2
    for j in range(ring_count):
        r=14+j*7
        c.circle(cx,cy,r,light if j%2==0 else primary,2 if j==0 else 1)
        c.circle(cx,cy,r-1,metal,1)
        if j==1:
            c.circle(cx,cy,r+1,dark,1)

    # A deity-specific number and arrangement of radial anchors.
    rays=6+d[1]%8
    rot=(int.from_bytes(d[2:4],"big")/65535)*math.pi/8
    for k in range(rays):
        a=2*math.pi*k/rays+rot
        r0=15+d[4]%3
        r1=28+d[5]%3
        c.line(cx+r0*math.cos(a),cy+r0*math.sin(a),
               cx+r1*math.cos(a),cy+r1*math.sin(a),light,1+d[6]%2)
        x,y=cx+29*math.cos(a),cy+29*math.sin(a)
        if d[7]%3==0:
            c.diamond(x,y,2.2,3.5,metal,a)
        elif d[7]%3==1:
            c.star(x,y,3.2,1.5,4,metal,a)
        else:
            px,py=-math.sin(a),math.cos(a)
            c.line(x,y,x+px*3.5,y+py*3.5,primary,2)
            c.line(x,y,x-px*3.5,y-py*3.5,primary,2)

    # Render the authored identity sigil at readable scale in the center.
    c.circle(cx,cy,10.5,dark,2)
    c.circle(cx,cy,9.2,metal,1)
    strokes=ICON_SIGILS[v["id"]]
    for points,color_index,width in strokes:
        scaled=[(cx+x*1.48,cy+y*1.48) for x,y in points]
        c.poly(scaled,(primary,light,metal,dark)[color_index],max(1,width))
    c.circle(cx,cy,2.0,primary,1)
    c.circle(cx,cy,1.0,(255,255,255),1)

    # Four quarter anchors vary in orientation and color but retain the same emblem.
    for k in range(4):
        a=math.pi/2*k+rot
        x,y=cx+20.0*math.cos(a),cy+20.0*math.sin(a)
        c.diamond(x,y,2.0,3.0,(metal,light,primary,dark)[k],a)
    return c.p


def material_texture(v,index):
    primary,light,metal,dark=palette(v,index)
    colors=(primary,light,metal,dark)
    pixels=[]
    # Four 8x8 solid swatches in a 16x16 canvas, each with a tiny corner key
    # so faces remain distinct at item-model scale.
    for y in range(16):
        row=[]
        for x in range(16):
            band=(0 if x<8 and y<8 else 1 if x>=8 and y<8 else 2 if x<8 else 3)
            row.append((*colors[band],255))
        pixels.append(row)
    return pixels

def cube(name, a, b, swatch=0, front_texture=False):
    tile_x=(swatch%4)*4
    uv=[tile_x,0,tile_x+4,4]
    faces={side:{"uv":uv,"texture":"#swatches"} for side in ("north","south","east","west","up","down")}
    if front_texture:
        faces["north"]={"uv":[0,0,16,16],"texture":"#layer0"}
        faces["south"]={"uv":[0,0,16,16],"texture":"#layer0"}
    return {"name":name,"from":[round(x,3) for x in a],"to":[round(x,3) for x in b],"faces":faces}

def model(v,index):
    d=hashlib.sha256((v["id"]+"|"+v["radial_motif"]+"|"+v["center_emblem"]).encode()).digest()
    rays=6+d[0]%8
    elements=[
        cube("mandala_core",[5.4,5.4,6.2],[10.6,10.6,9.8],3,True),
        cube("raised_emblem_base",[6.4,6.4,5.7],[9.6,9.6,10.3],2)
    ]

    # Two concentric raised square/ring courses, deliberately built from 3D pieces.
    for ring, radius, count in ((0,3.0,12),(1,5.1,20)):
        for k in range(count):
            a=2*math.pi*k/count+(d[1]%31)*math.pi/496
            x=8+radius*math.cos(a);y=8+radius*math.sin(a)
            half=.34 if ring==0 else .27
            elements.append(cube(
                f"orbit_{ring}_{k:02d}",
                [x-half,y-half,7.0+ring*.12],
                [x+half,y+half,9.0+ring*.12],
                (ring+1)%4
            ))

    # Radial spokes vary by identity while remaining physically raised cuboids.
    for ray in range(rays):
        a=2*math.pi*ray/rays+(d[2]%31)*math.pi/496
        for step in range(3):
            radius=2.5+step*1.55
            x=8+radius*math.cos(a);y=8+radius*math.sin(a)
            half=.26 if step<2 else .36
            elements.append(cube(
                f"radial_{ray:02d}_{step}",
                [x-half,y-half,6.7],
                [x+half,y+half,9.3],
                (ray+step)%4
            ))

    # Build each authored sigil as a small raised mosaic of cuboids. Every deity
    # therefore has a different 3D center emblem, not only a different color.
    strokes=ICON_SIGILS[v["id"]]
    placed=set()
    for stroke_index,(points,color_index,width) in enumerate(strokes):
        for segment_index,(p0,p1) in enumerate(zip(points,points[1:])):
            dx=p1[0]-p0[0];dy=p1[1]-p0[1]
            length=math.hypot(dx,dy)
            samples=max(1,math.ceil(length*1.25))
            half=.20+width*.07
            for sample in range(samples+1):
                t=sample/samples
                x=8+(p0[0]+dx*t)*1.28
                y=8+(p0[1]+dy*t)*1.28
                key=(round(x*4),round(y*4),color_index)
                if key in placed:
                    continue
                placed.add(key)
                if not (half<=x<=16-half and half<=y<=16-half):
                    continue
                z0=5.75+color_index*.08
                z1=10.0+color_index*.08
                elements.append(cube(
                    f"sigil_{stroke_index}_{segment_index}_{sample}",
                    [x-half,y-half,z0],
                    [x+half,y+half,z1],
                    color_index
                ))

    # A small top crest varies by the deity's signed center-emblem identity.
    crest=d[6]%4
    if crest==0:
        elements.append(cube("crest_diamond",[7.0,12.2,5.7],[9.0,14.6,10.3],2))
    elif crest==1:
        elements.append(cube("crest_wing_left",[2.5,10.5,6.0],[7.0,12.0,10.0],1))
    elif crest==2:
        elements.append(cube("crest_eye",[6.2,6.2,5.7],[9.8,9.8,10.3],0))
    else:
        elements.append(cube("crest_spire",[7.2,11.2,5.8],[8.8,15.0,10.2],2))

    return {
        "parent":"minecraft:item/generated",
        "textures":{
            "layer0":f"cityawakening:item/ultimate_mandala/{v['id']}",
            "swatches":f"cityawakening:item/ultimate_mandala/{v['id']}_materials"
        },
        "gui_light":"front",
        "display":{
            "gui":{"rotation":[30,225,0],"translation":[0,0,0],"scale":[1,1,1]},
            "ground":{"translation":[0,2,0],"scale":[.5,.5,.5]},
            "firstperson_righthand":{"rotation":[0,-90,25],"translation":[1.13,3.2,1.13],"scale":[.8,.8,.8]},
            "thirdperson_righthand":{"rotation":[0,-90,55],"translation":[0,4,.5],"scale":[.8,.8,.8]}
        },
        "elements":elements
    }

def main():
    spec=json.loads(SPEC.read_text(encoding="utf-8"));variants=spec["variants"]
    if len(variants)!=50:raise SystemExit(f"Expected 50 mandala variants, got {len(variants)}")
    TEX.mkdir(parents=True,exist_ok=True);MODELS.mkdir(parents=True,exist_ok=True);VANILLA.mkdir(parents=True,exist_ok=True)
    for i,v in enumerate(variants):
        save_png(TEX/(v["id"]+".png"),texture(v,i))
        save_png(TEX/(v["id"]+"_materials.png"),material_texture(v,i))
        (MODELS/(v["id"]+".json")).write_text(json.dumps(model(v,i),ensure_ascii=False,indent=2)+"\n",encoding="utf-8")
    overrides=[{"predicate":{"custom_model_data":1001+i},"model":f"cityawakening:item/ultimate_mandala/{v['id']}"} for i,v in enumerate(variants)]
    (VANILLA/"nether_star.json").write_text(json.dumps({"parent":"minecraft:item/generated","textures":{"layer0":"minecraft:item/nether_star"},"overrides":overrides},ensure_ascii=False,indent=2)+"\n",encoding="utf-8")
    print(f"Integrated {len(variants)} myth-specific mandala textures, material swatches, raised 3D sigils and CustomModelData overrides.")

if __name__=="__main__":main()
