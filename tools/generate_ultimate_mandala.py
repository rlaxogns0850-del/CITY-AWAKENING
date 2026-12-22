#!/usr/bin/env python3
"""Generate and integrate 50 deity-specific ultimate mandala assets into the pack."""
from __future__ import annotations
import colorsys, hashlib, json, math, struct, zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SPEC = ROOT / "design/ultimate-mandala/ultimate_mandala_variants.json"
RP = ROOT / "resourcepack"
SIZE = 64
TEX = RP / "assets/cityawakening/textures/item/ultimate_mandala"
MODELS = RP / "assets/cityawakening/models/item/ultimate_mandala"
VANILLA = RP / "assets/minecraft/models/item"

def rgb(h, s, v):
    return tuple(round(x*255) for x in colorsys.hsv_to_rgb(h % 1.0, max(0,min(1,s)), max(0,min(1,v))))

def palette(variant, index):
    # Each deity receives its own hue, saturation and luminance; no 10-color cycle.
    digest = hashlib.sha256((variant["id"]+"|"+variant["palette"]+"|"+variant["center_emblem"]).encode()).digest()
    hue = (int.from_bytes(digest[:2],"big") / 65535.0 + index*0.013) % 1.0
    return (rgb(hue,.72,.95), rgb(hue+.055,.35,1.0), rgb(hue+.13,.62,.98), rgb(hue+.48,.72,.24))

def png_chunk(kind, data):
    body=kind+data
    return struct.pack(">I",len(data))+body+struct.pack(">I",zlib.crc32(body)&0xffffffff)

def save_png(path, pixels):
    raw=b"".join(b"\0"+bytes(v for px in row for v in px) for row in pixels)
    data=b"\x89PNG\r\n\x1a\n"+png_chunk(b"IHDR",struct.pack(">IIBBBBB",SIZE,SIZE,8,6,0,0,0))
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
    primary,light,metal,dark=palette(v,index);d=hashlib.sha256((v["radial_motif"]+v["center_emblem"]).encode()).digest()
    c=Canvas();cx=cy=31.5
    rings=2+d[0]%3
    for j in range(rings):
        r=10+j*6
        c.circle(cx,cy,r,light if j%2==0 else primary,2 if j==0 else 1)
        c.circle(cx,cy,r-1,metal,1)
    rays=6+d[1]%8;rot=(int.from_bytes(d[2:4],"big")/65535)*math.pi/8
    for k in range(rays):
        a=2*math.pi*k/rays+rot
        r0=12+d[4]%5;r1=25+d[5]%5
        c.line(cx+r0*math.cos(a),cy+r0*math.sin(a),cx+r1*math.cos(a),cy+r1*math.sin(a),light,1+d[6]%2)
        x,y=cx+28*math.cos(a),cy+28*math.sin(a)
        if d[7]%3==0:c.diamond(x,y,2.5,4,metal,a)
        elif d[7]%3==1:c.star(x,y,3.8,1.8,4,metal,a)
        else:
            px,py=-math.sin(a),math.cos(a)
            c.line(x,y,x+px*4,y+py*4,primary,2);c.line(x,y,x-px*4,y-py*4,primary,2)
    # Motif-specific center emblem: hash-derived, but keyed to each deity's authored symbol.
    emblem=(v["center_emblem"]+" "+v["radial_motif"]).lower()
    c.circle(cx,cy,9,metal,2);c.circle(cx,cy,6,light,1)
    if any(k in emblem for k in ("eye","눈","owl","눈동자","예언")):
        c.circle(cx,cy,4,primary,2);c.circle(cx,cy,1.7,metal,2);c.line(20,32,27,32,light,2);c.line(37,32,44,32,light,2)
    elif any(k in emblem for k in ("wing","날개","feather","깃털")):
        for side in (-1,1):
            for q in range(3):
                x=cx+side*(4+q*3);c.line(cx,cy,x,cy-4-q*2,primary,2)
    elif any(k in emblem for k in ("wave","물결","파도","바다","심해")):
        for q in range(3):
            y=26+q*5
            for x in range(21,43,4):c.line(x,y+math.sin((x+q*5)/3)*2,x+3,y+math.sin((x+3+q*5)/3)*2,primary,2)
    elif any(k in emblem for k in ("flower","꽃","연꽃","석류")):
        for q in range(8):
            a=q*math.pi/4+rot;x=cx+4*math.cos(a);y=cy+4*math.sin(a)
            c.diamond(x,y,2.5,4,primary,a)
    elif any(k in emblem for k in ("fang","송곳니","claw","발톱","tooth")):
        for q in range(4):
            a=q*math.pi/2+rot;x=cx+5*math.cos(a);y=cy+5*math.sin(a)
            c.line(x,y,x-4*math.cos(a),y-4*math.sin(a),primary,3)
    elif any(k in emblem for k in ("chain","사슬","매듭","결속","뱀","serpent")):
        for q in range(4):
            a=q*math.pi/2+rot;x=cx+4*math.cos(a);y=cy+4*math.sin(a)
            c.diamond(x,y,2,4,primary,a)
    elif any(k in emblem for k in ("hammer","망치","모루","주먹","fist")):
        c.poly([(25,27),(38,27),(40,34),(35,38),(28,38),(24,34)],primary,2)
        c.line(32,38,32,44,metal,3)
    else:
        n=4+d[8]%5;c.star(cx,cy,6,2.5,n,primary,rot)
        c.diamond(cx,cy,3,3,metal,rot/2)
    c.circle(cx,cy,1.5,(255,255,255),1)
    for k in range(3):
        a=2*math.pi*k/3+rot;c.circle(cx+18*math.cos(a),cy+18*math.sin(a),1.8,metal,1)
    return c.p

def cube(name, a, b, material="#layer0", rotation=None):
    faces={side:{"uv":[0,0,16,16],"texture":material} for side in ("north","south","east","west","up","down")}
    d={"name":name,"from":[round(x,3) for x in a],"to":[round(x,3) for x in b],"faces":faces}
    if rotation:d["rotation"]=rotation
    return d

def model(v,index):
    d=hashlib.sha256((v["id"]+v["radial_motif"]+v["center_emblem"]).encode()).digest()
    rays=6+d[0]%8;elements=[cube("mandala_core",[5.6,5.6,7.0],[10.4,10.4,9.0]),cube("raised_emblem",[6.7,6.7,6.2],[9.3,9.3,9.8])]
    # Faceted ring: independent cuboids around the core with deity-specific angular spacing.
    rot=int.from_bytes(d[1:3],"big")/65535*math.pi/8
    for k in range(rays):
        a=2*math.pi*k/rays+rot
        r=5.4+(d[3]%8)/10
        x=8+r*math.cos(a);y=8+r*math.sin(a)
        w=.55+(d[4]%4)*.08;h=1.0+(d[5]%6)*.12
        elements.append(cube(f"sigil_ray_{k:02d}",[x-w,y-h,7.1],[x+w,y+h,8.9]))
    for ring in range(3):
        y=3.0+ring*4.8
        z=7.15+ring*.25
        elements.append(cube(f"orbit_band_{ring}",[3.0,y,z],[13.0,y+.32,z+.55]))
    # Add a unique raised crest derived from the deity's central emblem signature.
    crest=d[6]%4
    if crest==0:elements.append(cube("crest_diamond",[7.0,12.2,6.0],[9.0,14.6,10.0]))
    elif crest==1:elements.append(cube("crest_wing_left",[2.5,10.5,6.4],[7.0,12.0,9.6]))
    elif crest==2:elements.append(cube("crest_eye",[6.2,6.2,5.8],[9.8,9.8,10.2]))
    else:elements.append(cube("crest_spire",[7.2,11.2,6.0],[8.8,15.0,10.0]))
    return {"parent":"minecraft:item/generated","textures":{"layer0":f"cityawakening:item/ultimate_mandala/{v['id']}"},"gui_light":"front","display":{"gui":{"rotation":[30,225,0],"translation":[0,0,0],"scale":[1,1,1]},"ground":{"translation":[0,2,0],"scale":[.5,.5,.5]},"firstperson_righthand":{"rotation":[0,-90,25],"translation":[1.13,3.2,1.13],"scale":[.8,.8,.8]},"thirdperson_righthand":{"rotation":[0,-90,55],"translation":[0,4,.5],"scale":[.8,.8,.8]}},"elements":elements}

def main():
    spec=json.loads(SPEC.read_text(encoding="utf-8"));variants=spec["variants"]
    if len(variants)!=50:raise SystemExit(f"Expected 50 mandala variants, got {len(variants)}")
    TEX.mkdir(parents=True,exist_ok=True);MODELS.mkdir(parents=True,exist_ok=True);VANILLA.mkdir(parents=True,exist_ok=True)
    for i,v in enumerate(variants):
        save_png(TEX/(v["id"]+".png"),texture(v,i))
        (MODELS/(v["id"]+".json")).write_text(json.dumps(model(v,i),ensure_ascii=False,indent=2)+"\n",encoding="utf-8")
    overrides=[{"predicate":{"custom_model_data":1001+i},"model":f"cityawakening:item/ultimate_mandala/{v['id']}"} for i,v in enumerate(variants)]
    (VANILLA/"nether_star.json").write_text(json.dumps({"parent":"minecraft:item/generated","textures":{"layer0":"minecraft:item/nether_star"},"overrides":overrides},ensure_ascii=False,indent=2)+"\n",encoding="utf-8")
    print(f"Integrated {len(variants)} deity-specific mandala textures, 3D models and CustomModelData overrides.")

if __name__=="__main__":main()
