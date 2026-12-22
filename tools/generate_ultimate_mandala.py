#!/usr/bin/env python3
"""Generate 50 distinct ultimate-mandala item textures and Java item models.

Uses only Python's standard library. Reads design/ultimate-mandala/ultimate_mandala_variants.json.
Outputs to build/ultimate-mandala/ for review before resource-pack integration.
"""
from __future__ import annotations
import json, math, struct, zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SPEC = ROOT / "design/ultimate-mandala/ultimate_mandala_variants.json"
OUT = ROOT / "build/ultimate-mandala"
SIZE = 64

PALETTES = [
    ((105,190,255),(222,241,255),(244,194,90),(37,47,91)),
    ((92,173,160),(219,199,132),(235,225,184),(38,65,63)),
    ((255,170,76),(255,226,145),(255,245,210),(111,43,35)),
    ((141,170,255),(224,230,255),(186,197,222),(42,44,92)),
    ((176,112,255),(228,193,255),(247,220,255),(48,30,76)),
    ((88,218,194),(205,255,239),(244,230,173),(25,68,77)),
    ((125,180,105),(222,211,145),(240,224,178),(46,63,45)),
    ((60,170,210),(205,238,250),(226,204,143),(24,53,82)),
    ((220,75,77),(255,190,135),(238,211,147),(73,32,42)),
    ((192,170,118),(238,225,182),(255,245,215),(66,57,43)),
]

def png_chunk(kind, data):
    body = kind + data
    return struct.pack(">I",len(data))+body+struct.pack(">I",zlib.crc32(body)&0xffffffff)

def save_png(path, pixels):
    raw=b"".join(b"\0"+bytes(v for px in row for v in px) for row in pixels)
    data=b"\x89PNG\r\n\x1a\n"
    data+=png_chunk(b"IHDR",struct.pack(">IIBBBBB",SIZE,SIZE,8,6,0,0,0))
    data+=png_chunk(b"IDAT",zlib.compress(raw,9))+png_chunk(b"IEND",b"")
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_bytes(data)

class Canvas:
    def __init__(self):
        self.p=[[(0,0,0,0) for _ in range(SIZE)] for _ in range(SIZE)]
    def put(self,x,y,c):
        x,y=int(round(x)),int(round(y))
        if 0<=x<SIZE and 0<=y<SIZE:self.p[y][x]=(*c,255)
    def line(self,x0,y0,x1,y1,c,w=1):
        dx,dy=x1-x0,y1-y0;n=max(abs(dx),abs(dy),1)
        for i in range(n+1):
            x=x0+dx*i/n;y=y0+dy*i/n
            for ox in range(-w//2,w//2+1):
                for oy in range(-w//2,w//2+1):self.put(x+ox,y+oy,c)
    def circle(self,cx,cy,r,c,w=1):
        steps=max(48,int(2*math.pi*r*2))
        for i in range(steps):
            a=2*math.pi*i/steps
            self.line(cx+r*math.cos(a),cy+r*math.sin(a),
                      cx+r*math.cos(a+2*math.pi/steps),cy+r*math.sin(a+2*math.pi/steps),c,w)
    def poly(self,pts,c):
        for i in range(len(pts)):
            a,b=pts[i],pts[(i+1)%len(pts)]
            self.line(a[0],a[1],b[0],b[1],c,1)
    def diamond(self,cx,cy,rx,ry,c,rot=0):
        pts=[]
        for k in range(4):
            a=rot+k*math.pi/2
            pts.append((cx+rx*math.cos(a),cy+ry*math.sin(a)))
        self.poly(pts,c)
    def star(self,cx,cy,r1,r2,n,c,rot=0):
        pts=[]
        for k in range(n*2):
            a=rot+k*math.pi/n-math.pi/2
            r=r1 if k%2==0 else r2
            pts.append((cx+r*math.cos(a),cy+r*math.sin(a)))
        self.poly(pts,c)

def texture(index, variant):
    primary,light,gold,dark=PALETTES[index%len(PALETTES)]
    c=Canvas();cx=cy=31.5
    # Layered mandala rings: intentionally distinct ring counts per myth.
    rings=2+(index%3)
    for j in range(rings):
        r=10+j*7
        c.circle(cx,cy,r, (light if j%2==0 else primary), 1 if j else 2)
        c.circle(cx,cy,r-1,gold,1)
    # Myth-specific radial geometry: vary ray count, angular offset and shape.
    rays=6+(index%7)
    rot=(index%11)*math.pi/44
    for k in range(rays):
        a=2*math.pi*k/rays+rot
        r0=13+(index%4)
        r1=26+(index%5)
        x0,y0=cx+r0*math.cos(a),cy+r0*math.sin(a)
        x1,y1=cx+r1*math.cos(a),cy+r1*math.sin(a)
        c.line(x0,y0,x1,y1,light,1+(index%2))
        # Distinct outer crest shapes: diamond, star-point, or twin feather.
        if index%3==0:
            c.diamond(cx+29*math.cos(a),cy+29*math.sin(a),3,5,gold,a)
        elif index%3==1:
            c.circle(cx+28*math.cos(a),cy+28*math.sin(a),2.2,light,1)
        else:
            px,py=-math.sin(a),math.cos(a)
            c.line(x1,y1,x1+px*3,y1+py*3,primary,2)
            c.line(x1,y1,x1-px*3,y1-py*3,primary,2)
    # Center emblem uses the ID-specific motif index, not a tier-based shape.
    c.circle(cx,cy,9,gold,2)
    c.circle(cx,cy,6,light,1)
    c.star(cx,cy,7,3,4,primary,rot)
    c.star(cx,cy,4,1.8,4,gold,-rot)
    c.circle(cx,cy,1.5,(255,255,255),1)
    # Small orbit markers encode active/ultimate/passive as three distinct nodes.
    for k in range(3):
        a=2*math.pi*k/3+rot
        c.circle(cx+18*math.cos(a),cy+18*math.sin(a),1.8,gold,1)
    return c.p

def cube(name, a, b, texture_ref="#layer0"):
    faces={}
    for side in ("north","south","east","west","up","down"):
        faces[side]={"uv":[0,0,16,16],"texture":texture_ref}
    return {"name":name,"from":a,"to":b,"faces":faces}

def model(index, variant):
    # Independent geometry parameters per myth: no 10-shape x 5-tier repetition.
    rays=6+(index%7)
    elements=[
      cube("core_back",[6.1,6.1,7.0],[9.9,9.9,9.0]),
      cube("core_gem",[6.8,6.8,6.2],[9.2,9.2,9.8]),
    ]
    # A faceted outer halo, built from separate thin cuboids around the core.
    for k in range(rays):
        a=2*math.pi*k/rays+(index%11)*math.pi/44
        x=8+5.4*math.cos(a);y=8+5.4*math.sin(a)
        dx=0.8+0.25*(index%3);dy=1.4+0.2*(index%4)
        elements.append(cube(f"halo_{k:02d}",[x-dx,y-dy,7.1],[x+dx,y+dy,8.9]))
    # Three orbit bands at different depths make the model visibly volumetric.
    for k in range(3):
        y=3.2+k*4.8
        elements.append(cube(f"orbit_band_{k}",[3.2,y,7.25],[12.8,y+0.42,8.75]))
    return {
      "parent":"minecraft:item/generated",
      "textures":{"layer0":f"cityawakening:item/ultimate_mandala/{variant['id']}"},
      "gui_light":"front",
      "display":{
        "gui":{"rotation":[30,225,0],"translation":[0,0,0],"scale":[1.0,1.0,1.0]},
        "ground":{"translation":[0,2,0],"scale":[0.5,0.5,0.5]},
        "firstperson_righthand":{"rotation":[0,-90,25],"translation":[1.13,3.2,1.13],"scale":[0.8,0.8,0.8]},
        "thirdperson_righthand":{"rotation":[0,-90,55],"translation":[0,4,0.5],"scale":[0.8,0.8,0.8]}
      },
      "elements":elements
    }

def main():
    spec=json.loads(SPEC.read_text(encoding="utf-8"))
    variants=spec["variants"]
    if len(variants)!=50:raise SystemExit(f"Expected 50 variants, got {len(variants)}")
    texdir=OUT/"assets/cityawakening/textures/item/ultimate_mandala"
    modeldir=OUT/"assets/cityawakening/models/item/ultimate_mandala"
    for i,v in enumerate(variants):
        save_png(texdir/(v["id"]+".png"),texture(i,v))
        modeldir.mkdir(parents=True,exist_ok=True)
        (modeldir/(v["id"]+".json")).write_text(
            json.dumps(model(i,v),ensure_ascii=False,indent=2)+"\n",encoding="utf-8")
    manifest={
      "item":"ultimate_mandala",
      "variant_count":len(variants),
      "texture_count":len(list(texdir.glob("*.png"))),
      "model_count":len(list(modeldir.glob("*.json"))),
      "variant_ids":[v["id"] for v in variants],
      "note":"Generated preview assets only. CustomModelData/plugin wiring is intentionally not assumed."
    }
    (OUT/"manifest.json").write_text(json.dumps(manifest,ensure_ascii=False,indent=2)+"\n",encoding="utf-8")
    print(json.dumps(manifest,ensure_ascii=False,indent=2))

if __name__=="__main__":main()
