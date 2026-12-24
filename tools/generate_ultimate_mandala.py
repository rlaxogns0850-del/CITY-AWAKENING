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

def draw_outer_glyphs(canvas, identity, palette, digest, center_x, center_y):
    """Repeat identity-specific sigil fragments around the outer mandala ring."""
    strokes=ICON_SIGILS[identity]
    primary,light,metal,dark=palette
    count=4+digest[0]%5
    radius=20.2+(digest[1]%3)*.65
    rotation=(int.from_bytes(digest[2:4],"big")/65535)*math.pi/16
    for sector in range(count):
        angle=2*math.pi*sector/count+rotation
        glyph_center_x=center_x+radius*math.cos(angle)
        glyph_center_y=center_y+radius*math.sin(angle)
        stroke_index=(sector+digest[4])%len(strokes)
        points,color_index,width=strokes[stroke_index]
        scale=.58+(sector%3)*.06
        color=(primary,light,metal,dark)[color_index]
        local=[]
        ca,sa=math.cos(angle),math.sin(angle)
        for px,py in points:
            lx,ly=px*scale,py*scale
            local.append((
                glyph_center_x+lx*ca-ly*sa,
                glyph_center_y+lx*sa+ly*ca
            ))
        for p0,p1 in zip(local,local[1:]):
            canvas.line(*p0,*p1,color,max(1,width))
        # The small node makes each repeated emblem legible at inventory size.
        if sector%2==0:
            canvas.diamond(glyph_center_x,glyph_center_y,1.7,2.7,metal,angle)
        else:
            canvas.star(glyph_center_x,glyph_center_y,2.2,1.1,4,light,angle)


def texture(v,index):
    primary,light,metal,dark=palette(v,index)
    d=hashlib.sha256((v["id"]+"|"+v["radial_motif"]+"|"+v["center_emblem"]).encode()).digest()
    c=Canvas();cx=cy=31.5

    # The rings are a neutral mandala frame; the outer pattern is built from
    # repeated fragments of each deity's own sigil, not generic radial spokes.
    ring_count=2+d[0]%2
    for j in range(ring_count):
        r=13+j*7
        c.circle(cx,cy,r,light if j%2==0 else primary,2 if j==0 else 1)
        c.circle(cx,cy,r-1,metal,1)
        if j==1:
            c.circle(cx,cy,r+1,dark,1)

    draw_outer_glyphs(c,v["id"],(primary,light,metal,dark),d,cx,cy)

    # Render the authored identity sigil as the center of the design.
    c.circle(cx,cy,10.5,dark,2)
    c.circle(cx,cy,9.2,metal,1)
    strokes=ICON_SIGILS[v["id"]]
    for points,color_index,width in strokes:
        scaled=[(cx+x*1.48,cy+y*1.48) for x,y in points]
        c.poly(scaled,(primary,light,metal,dark)[color_index],max(1,width))
    c.circle(cx,cy,2.0,primary,1)
    c.circle(cx,cy,1.0,(255,255,255),1)
    return c.p



def material_texture(v,index):
    primary,light,metal,dark=palette(v,index)
    colors=(primary,light,metal,dark)
    pixels=[]
    # Four 4x16 vertical swatches. The model UVs select one full-height
    # 4-pixel strip per palette index, so all four materials remain distinct.
    for y in range(16):
        row=[]
        for x in range(16):
            band=min(3,x//4)
            row.append((*colors[band],255))
        pixels.append(row)
    return pixels

def cube(name, a, b, swatch=0, front_texture=False):
    tile_x=(swatch%4)*4
    uv=[tile_x,0,tile_x+4,16]
    faces={side:{"uv":uv,"texture":"#swatches"} for side in ("north","south","east","west","up","down")}
    if front_texture:
        faces["north"]={"uv":[0,0,16,16],"texture":"#layer0"}
        faces["south"]={"uv":[0,0,16,16],"texture":"#layer0"}
    return {"name":name,"from":[round(x,3) for x in a],"to":[round(x,3) for x in b],"faces":faces}

def model(v,index):
    d=hashlib.sha256((v["id"]+"|"+v["radial_motif"]+"|"+v["center_emblem"]).encode()).digest()
    strokes=ICON_SIGILS[v["id"]]
    elements=[
        cube("mandala_core",[5.4,5.4,6.2],[10.6,10.6,9.8],3,True),
        cube("raised_emblem_base",[6.4,6.4,5.7],[9.6,9.6,10.3],2)
    ]

    # The two raised orbital courses vary in segment count and orientation by ID.
    for ring, radius, count in ((0,3.0,10+d[0]%5),(1,5.1,16+d[1]%7)):
        for k in range(count):
            a=2*math.pi*k/count+(d[2]%31)*math.pi/496
            x=8+radius*math.cos(a);y=8+radius*math.sin(a)
            half=.34 if ring==0 else .27
            elements.append(cube(
                f"orbit_{ring}_{k:02d}",
                [x-half,y-half,7.0+ring*.12],
                [x+half,y+half,9.0+ring*.12],
                (ring+1)%4
            ))

    # Build the authored deity sigil as a raised central cuboid mosaic.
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

    # Repeat pieces of the same identity sigil around the outside as real 3D
    # glyph fittings. This replaces the previous shared spokes with deity-specific
    # orbital ornaments that remain visible from GUI and hand-held item views.
    outer_count=4+d[3]%5
    outer_rotation=(int.from_bytes(d[4:6],"big")/65535)*math.pi/16
    outer_placed=set()
    for orbital in range(outer_count):
        angle=2*math.pi*orbital/outer_count+outer_rotation
        glyph_x=8+5.65*math.cos(angle)
        glyph_y=8+5.65*math.sin(angle)
        stroke_index=(orbital+d[6])%len(strokes)
        points,color_index,width=strokes[stroke_index]
        scale=.19+(orbital%3)*.025
        ca,sa=math.cos(angle),math.sin(angle)
        local=[]
        for px,py in points:
            lx,ly=px*scale,py*scale
            local.append((glyph_x+lx*ca-ly*sa,glyph_y+lx*sa+ly*ca))
        half=.15+width*.035
        for segment_index,(p0,p1) in enumerate(zip(local,local[1:])):
            dx=p1[0]-p0[0];dy=p1[1]-p0[1]
            samples=max(1,math.ceil(math.hypot(dx,dy)*.85))
            for sample in range(samples+1):
                t=sample/samples
                x=p0[0]+dx*t;y=p0[1]+dy*t
                key=(round(x*5),round(y*5),color_index)
                if key in outer_placed:
                    continue
                outer_placed.add(key)
                if not (half<=x<=16-half and half<=y<=16-half):
                    continue
                z0=6.15+color_index*.10
                z1=9.65+color_index*.10
                elements.append(cube(
                    f"orbital_glyph_{orbital}_{stroke_index}_{segment_index}_{sample}",
                    [x-half,y-half,z0],
                    [x+half,y+half,z1],
                    color_index
                ))
        node_half=.24
        elements.append(cube(
            f"orbital_glyph_node_{orbital}",
            [glyph_x-node_half,glyph_y-node_half,6.8],
            [glyph_x+node_half,glyph_y+node_half,9.2],
            color_index
        ))

    # A small top crest varies by the deity's signed center-emblem identity.
    crest=d[7]%4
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
