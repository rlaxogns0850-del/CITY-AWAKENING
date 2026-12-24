#!/usr/bin/env python3
"""Strict validation for the 50 deity-specific ultimate mandala assets."""
import hashlib,json,struct,re
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
RP=ROOT/"resourcepack"
SPEC=json.loads((ROOT/"design/ultimate-mandala/ultimate_mandala_variants.json").read_text(encoding="utf-8"))
VARIANTS=SPEC["variants"]
TEX=RP/"assets/cityawakening/textures/item/ultimate_mandala"
MODELS=RP/"assets/cityawakening/models/item/ultimate_mandala"
MATERIALS=TEX
def main():
    assert len(VARIANTS)==50
    ids=[v["id"] for v in VARIANTS]
    assert len(set(ids))==50
    textures=[TEX/f"{x}.png" for x in ids]
    materials=[MATERIALS/f"{x}_materials.png" for x in ids]
    models=[MODELS/f"{x}.json" for x in ids]
    assert all(p.is_file() and p.stat().st_size>0 for p in textures+materials+models), "Mandala asset file is missing or empty"
    tex_hashes=set();material_hashes=set();geom_hashes=set()
    for v,tp,matp,mp in zip(VARIANTS,textures,materials,models):
        raw=tp.read_bytes()
        assert raw[:8]==b"\x89PNG\r\n\x1a\n",tp
        w,h=struct.unpack(">II",raw[16:24]);assert (w,h)==(64,64),(tp,w,h)
        tex_hashes.add(hashlib.sha256(raw).hexdigest())
        material_raw=matp.read_bytes()
        assert material_raw[:8]==b"\x89PNG\r\n\x1a\n",matp
        mw,mh=struct.unpack(">II",material_raw[16:24]);assert (mw,mh)==(16,16),(matp,mw,mh)
        material_hashes.add(hashlib.sha256(material_raw).hexdigest())
        doc=json.loads(mp.read_text(encoding="utf-8"))
        assert doc["textures"]["layer0"]==f"cityawakening:item/ultimate_mandala/{v['id']}"
        assert doc["textures"]["swatches"]==f"cityawakening:item/ultimate_mandala/{v['id']}_materials"
        els=doc["elements"];assert len(els)>=35,(mp,len(els))
        sigil_elements=[e for e in els if e["name"].startswith("sigil_")]
        outer_glyph_elements=[e for e in els if e["name"].startswith("orbital_glyph_")]
        assert len(sigil_elements)>=6,(mp,len(sigil_elements))
        assert len(outer_glyph_elements)>=8,(mp,len(outer_glyph_elements))
        for e in els:
            assert len(e["from"])==len(e["to"])==3
            assert all(0<=n<=16 for n in e["from"]+e["to"]),(mp,e["name"])
            assert all(a<b for a,b in zip(e["from"],e["to"])),(mp,e["name"])
            assert set(e["faces"])=={"north","south","east","west","up","down"}
            assert all(face["texture"] in ("#layer0","#swatches") for face in e["faces"].values())
            for face in e["faces"].values():
                if face["texture"]=="#swatches":
                    uv=face["uv"]
                    assert uv[1]==0 and uv[3]==16 and uv[2]-uv[0]==4,(mp,e["name"],uv)
        assert doc["elements"][0]["faces"]["north"]["texture"]=="#layer0"
        assert doc["elements"][0]["faces"]["south"]["texture"]=="#layer0"
        geom_hashes.add(hashlib.sha256(json.dumps(els,sort_keys=True).encode()).hexdigest())
    assert len(tex_hashes)==50,"Mandala textures are not all visually distinct"
    assert len(material_hashes)==50,"Mandala material palettes are not all distinct"
    assert len(geom_hashes)==50,"Mandala 3D geometries are not all distinct"
    star=json.loads((RP/"assets/minecraft/models/item/nether_star.json").read_text(encoding="utf-8"))
    mapping={o["predicate"].get("custom_model_data"):o["model"] for o in star["overrides"]}
    assert len(mapping)==50
    for i,v in enumerate(VARIANTS):
        assert mapping.get(1001+i)==f"cityawakening:item/ultimate_mandala/{v['id']}"
    java=(ROOT/"src/main/java/kr/cityawakening/core/AbilityManager.java").read_text(encoding="utf-8")
    java_ids=re.findall(r'\{"([a-z0-9_]+)","[^"]+","[^"]+"',java)
    assert java_ids==ids, f"Mandala order/IDs do not match the 50 registered abilities: {java_ids}"
    assert "meta.setCustomModelData(1001 + abilities.indexOf(ability));" in java
    assert "playUltimateMandala(player, ability);" in java
    assert "Particle.SOUL_FIRE_FLAME" in java and "Particle.END_ROD" in java
    print("Validated 50 unique mandala PNGs, 50 unique 16x16 material swatches, deity-specific raised 3D center and orbital sigils, 50 item-model overrides and vertical pillar wiring.")
if __name__=="__main__":main()
