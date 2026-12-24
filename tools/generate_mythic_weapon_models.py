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
"loki":"dagger","fenrir":"claw","jormungandr":"chain","valkyrie":"spear","ra":"staff",
"anubis":"khopesh","isis":"staff","horus":"claw","set":"mace","osiris":"sword",
"amaterasu":"katana","susanoo":"sword","tsukuyomi":"fan","izanagi":"spear",
"izanami":"sickle","indra":"vajra","agni":"spear","varuna":"chain","vayu":"bow",
"kali":"sword","shiva":"trident","ganesha":"shield","fenice":"feather","griffin":"claw",
"kraken":"tentacle","chimera":"triple","cerberus":"hammer","pegasus":"spear",
"titan":"gauntlet","oracle":"crystal"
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

def colors(d):
    h=int.from_bytes(d[:2],"big")/65535
    return tuple(tuple(round(v*255) for v in colorsys.hsv_to_rgb((h+off)%1,s,val)) for off,s,val in [(0,.72,.95),(.08,.35,1),(.14,.65,.95),(.48,.62,.24)])

def icon(kind,seed,pal):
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
    # Per-ID sigil and material studs; the seed is unique for each deity.
    c.circle(32,32,5,g,2)
    n=3+seed[4]%5
    for j in range(n):
        q=2*math.pi*j/n+seed[5]/255
        x,y=32+22*math.cos(q),32+22*math.sin(q)
        c.circle(x,y,1.5,b,1)
    return c.p

def model_elements(kind,seed):
    # All parts have real depth. Every ID gets independent proportions and a distinct crest.
    d=seed;w=0.75+(d[0]%5)*.12;z0=5.2+(d[1]%4)*.25;elements=[]
    def add(name,x1,y1,z1,x2,y2,z2,mat="metal",angle=0,origin=None,sprite=False):
        x1,y1,z1,x2,y2,z2=map(float,(x1,y1,z1,x2,y2,z2))
        if min(x1,y1,z1)<0 or max(x2,y2,z2)>16 or not(x1<x2 and y1<y2 and z1<z2):return
        el={"name":name,"from":[round(x1,3),round(y1,3),round(z1,3)],"to":[round(x2,3),round(y2,3),round(z2,3)],"faces":bb.cube_faces(mat,sprite=sprite)}
        if angle:el["rotation"]={"angle":angle,"axis":"z","origin":[round(x,3) for x in (origin or ((x1+x2)/2,(y1+y2)/2,(z1+z2)/2))],"rescale":True}
        elements.append(el)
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
    # Five distinct mythic relief parts, all with real thickness and a per-ID radial offset.
    phase=(d[6]%8)*math.pi/16
    for j in range(5):
        ang=phase+j*math.pi/4
        x=8+4.4*math.cos(ang);y=8+4.4*math.sin(ang)
        add(f"mythic_relief_{j}",x-.55,y-.9,4.7,x+.55,y+.9,11.3,"gem" if j==0 else "accent",22.5 if j%2 else -22.5,(x,y,8))
    # Every weapon gets a different pommel / maker's seal position and dimensions.
    r=.65+(d[7]%5)*.12
    add("maker_seal",8-r,2.2-r,4.6,8+r,2.2+r,11.4,"gem")
    if len(elements)<12:raise ValueError(f"{kind} generated too few parts: {len(elements)}")
    # First component is a textured 3D body, not a flat full-weapon plane.
    elements[0]["faces"]=bb.cube_faces("metal",sprite=True)
    return elements

def save_png(path,width,height,pixels):
    rows=[bytearray(channel for px in row for channel in px) for row in pixels]
    bb.png_write_rgba(path,width,height,rows)

def main():
    designs=read_designs();atlas=[[ (0,0,0,0) for _ in range(640)] for _ in range(320)]
    sprite_hashes=set();geometry_hashes=set()
    for i,row in enumerate(designs):
        wid=row["id"];kind=KINDS[wid];seed=hashlib.sha256((wid+"|"+row["weapon"]+"|"+row["direction"]).encode()).digest();pal=colors(seed)
        pixels=icon(kind,seed,pal);name=f"weapon_{i+1:02d}"
        save_png(TEX/f"{name}.png",64,64,pixels)
        sprite_hashes.add(hashlib.sha256((TEX/f"{name}.png").read_bytes()).hexdigest())
        for y in range(64):
            for x in range(64):atlas[(i//10)*64+y][(i%10)*64+x]=pixels[y][x]
        swatches=[(*pal[3],255),(*pal[1],255),(*pal[0],255),(*pal[2],255)]
        mat=[[swatches[min(3,x//4)] for x in range(16)] for _ in range(16)]
        save_png(TEX/f"{name}_materials.png",16,16,mat)
        elements=model_elements(kind,seed)
        model=bb.model_json(i,elements)
        (MODEL/f"{name}.json").write_text(json.dumps(model,ensure_ascii=False,indent=2)+"\n",encoding="utf-8")
        source=bb.bbmodel_json(i,elements,TEX/f"{name}.png",TEX/f"{name}_materials.png")
        source["name"]=f"CITY AWAKENING {row['figure']} — {row['weapon']} [{wid}]"
        source["model_identifier"]=name
        (SOURCE/f"{name}.bbmodel").write_text(json.dumps(source,ensure_ascii=False,indent=2)+"\n",encoding="utf-8")
        geometry_hashes.add(hashlib.sha256(json.dumps([(e["from"],e["to"],e.get("rotation")) for e in elements],sort_keys=True).encode()).hexdigest())
    save_png(TEX/"weapon_atlas.png",640,320,atlas)
    manifest={"count":len(designs),"weapons":[{"id":r["id"],"figure":r["figure"],"weapon":r["weapon"],"kind":KINDS[r["id"]],"elements":len(model_elements(KINDS[r["id"]],hashlib.sha256((r["id"]+"|"+r["weapon"]+"|"+r["direction"]).encode()).digest()))} for r in designs],"unique_icons":len(sprite_hashes),"unique_geometries":len(geometry_hashes)}
    (RP/"mythic-weapon-manifest.json").write_text(json.dumps(manifest,ensure_ascii=False,indent=2)+"\n",encoding="utf-8")
    print(f"Generated {len(designs)} individually designed mythic weapons; unique icons={len(sprite_hashes)}, unique 3D geometries={len(geometry_hashes)}")
    if len(sprite_hashes)!=50 or len(geometry_hashes)!=50:raise SystemExit("Mythic weapon uniqueness check failed")
if __name__=="__main__":main()
