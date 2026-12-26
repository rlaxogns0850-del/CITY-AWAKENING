#!/usr/bin/env python3
"""Validate all 50 myth-specific 3D models and embedded Blockbench projects."""
import base64
import hashlib
import json
import re
import runpy
import struct
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RP = ROOT / "resourcepack"
MODEL_DIR = RP / "assets" / "cityawakening" / "models" / "item"
TEXTURE_DIR = RP / "assets" / "cityawakening" / "textures" / "item"
SOURCE_DIR = RP / "blockbench_source"


def png_size(data):
    assert data[:8] == b"\x89PNG\r\n\x1a\n", "Texture is not PNG"
    return struct.unpack(">II", data[16:24])



def validate_armor_resources():
    """Verify role-colored worn leather and all inventory CMD routes."""
    roles = ("guardian", "assault", "recon", "medic")
    pieces = ("helmet", "chestplate", "leggings", "boots")
    item_root = RP / "assets" / "cityawakening" / "textures" / "item" / "armor"
    for role in roles:
        for piece in pieces:
            name = f"armor_{role}_{piece}"
            icon = item_root / f"{name}.png"
            assert icon.is_file() and png_size(icon.read_bytes()) == (32, 32), icon
            model = json.loads((RP / "assets/cityawakening/models/item" / f"{name}.json").read_text(encoding="utf-8"))
            assert model["textures"]["layer0"] == f"cityawakening:item/armor/{name}"

    # All four roles share leather material; each vanilla item model must retain
    # four independent CMD overrides, rather than the last role overwriting all.
    for piece_index, piece in enumerate(pieces):
        base_item = f"leather_{piece}"
        vanilla = json.loads((RP / "assets/minecraft/models/item" / f"{base_item}.json").read_text(encoding="utf-8"))
        actual = {
            (entry["predicate"].get("custom_model_data"), entry["model"])
            for entry in vanilla.get("overrides", [])
        }
        expected = {
            (601 + role_index * 4 + piece_index, f"cityawakening:item/armor_{role}_{piece}")
            for role_index, role in enumerate(roles)
        }
        assert len(vanilla.get("overrides", [])) == 4 and actual == expected, (
            f"Missing or duplicate role armor CMD mapping: {base_item}"
        )
        assert vanilla["textures"].get("layer1") == f"minecraft:item/{base_item}_overlay", (
            f"Vanilla leather overlay texture was lost: {base_item}"
        )
    for material in ("iron", "chainmail", "golden"):
        for piece in pieces:
            obsolete = RP / "assets/minecraft/models/item" / f"{material}_{piece}.json"
            assert not obsolete.exists(), f"Obsolete global armor item override remains: {obsolete}"
    print("Validated four role-dyed worn armor appearances, leather overlay, 16 item models, and 16 CMD mappings.")


def main():
    ability_source = (ROOT / "src/main/java/kr/cityawakening/core/AbilityManager.java").read_text(encoding="utf-8")
    ability_rows = re.findall(r'\{"([^"]+)","([^"]+)","([^"]+)"\s*,', ability_source)
    generator_namespace = runpy.run_path(str(ROOT / "tools/generate_blockbench_weapons.py"))
    weapon_rows = [(row[0], row[2]) for row in generator_namespace["WEAPONS"]]
    geometry_shapes = generator_namespace["validate_geometry_shape_coverage"]()
    assert len(geometry_shapes) >= 20, f"Expected 20+ distinct geometry families, got {len(geometry_shapes)}"
    registered_rows = [(row[0], row[2]) for row in ability_rows]
    assert len(registered_rows) == 50, f"Expected 50 Java ability registrations, got {len(registered_rows)}"
    assert weapon_rows == registered_rows, "The 50 model IDs/names must match AbilityManager in the same order."

    models = sorted(MODEL_DIR.glob("weapon_[0-9][0-9].json"))
    sources = sorted(SOURCE_DIR.glob("weapon_[0-9][0-9].bbmodel"))
    textures = sorted(TEXTURE_DIR.glob("weapon_[0-9][0-9].png"))
    swatches = sorted(TEXTURE_DIR.glob("weapon_[0-9][0-9]_materials.png"))
    assert len(models) == len(sources) == len(textures) == len(swatches) == 50

    model_names, source_hashes, geometry_signatures = set(), set(), set()
    material_hashes, texture_hashes = set(), set()
    total_elements = total_rotations = 0
    for index, (model_path, source_path, texture_path, swatch_path) in enumerate(
        zip(models, sources, textures, swatches), 1
    ):
        name = f"weapon_{index:02d}"
        assert model_path.stem == source_path.stem == texture_path.stem == name
        model = json.loads(model_path.read_text(encoding="utf-8"))
        source = json.loads(source_path.read_text(encoding="utf-8"))
        assert source["meta"]["format_version"] == "5.0"
        assert source["meta"]["model_format"] == "java_block"
        assert source["java_block_version"] == "1.9.0"
        assert model["parent"] == "minecraft:item/handheld"
        assert model["textures"]["layer0"] == f"cityawakening:item/{name}"
        assert model["textures"]["swatches"] == f"cityawakening:item/{name}_materials"
        assert set(model["display"]) == {
            "thirdperson_righthand", "thirdperson_lefthand",
            "firstperson_righthand", "firstperson_lefthand",
            "gui", "ground", "fixed",
        }
        assert len(source["name"]) > 10 and "CITY AWAKENING" in source["name"]
        model_names.add(source["name"])

        elements, bb_elements = model["elements"], source["elements"]
        assert len(elements) >= 12 and len(elements) == len(bb_elements), (name, len(elements))
        assert len(source["outliner"]) == len(bb_elements)
        element_ids = {e["uuid"] for e in bb_elements}
        assert len(element_ids) == len(bb_elements) and set(source["outliner"]) == element_ids
        assert len(source["textures"]) == 2

        embedded = []
        for tex in source["textures"]:
            encoded = tex["source"]
            assert encoded.startswith("data:image/png;base64,")
            decoded = base64.b64decode(encoded.split(",", 1)[1], validate=True)
            assert tex.get("mode") == "bitmap"
            expected = (64, 64) if tex["id"] == "layer0" else (16, 16)
            assert png_size(decoded) == expected
            assert (tex["width"], tex["height"]) == expected
            assert (tex["uv_width"], tex["uv_height"]) == (16, 16)
            embedded.append(decoded)
        assert len(set(embedded)) == 2

        texture_bytes = texture_path.read_bytes()
        swatch_bytes = swatch_path.read_bytes()
        assert png_size(texture_bytes) == (64, 64)
        assert png_size(swatch_bytes) == (16, 16)
        texture_hashes.add(hashlib.sha256(texture_bytes).hexdigest())
        material_hashes.add(hashlib.sha256(swatch_bytes).hexdigest())

        assert {e["type"] for e in bb_elements} == {"cube"}
        assert len({e["name"] for e in bb_elements}) == len(bb_elements)
        geometry, rotated = [], 0
        for ei, (element, bb_element) in enumerate(zip(elements, bb_elements)):
            assert len(element["from"]) == len(element["to"]) == 3
            assert all(0 <= v <= 16 for v in element["from"] + element["to"]), (name, ei)
            assert all(a < b for a, b in zip(element["from"], element["to"])), (name, ei)
            spans = [b - a for a, b in zip(element["from"], element["to"])]
            # Long, slender structural parts (e.g. bow strings and shafts) are
            # valid; reject billboard-like slabs that are wide in two axes.
            ordered_spans = sorted(spans)
            if ordered_spans[2] > 12.1:
                assert ordered_spans[1] <= 2.5, (name, ei, "long element is not slender", spans)
            assert spans[2] >= 0.5, (name, ei, "no meaningful depth")
            assert set(element["faces"]) == {"north", "south", "east", "west", "up", "down"}
            for face in element["faces"].values():
                assert face["texture"] in ("#layer0", "#swatches")
                assert len(face["uv"]) == 4 and all(0 <= v <= 16 for v in face["uv"])
            rotation = element.get("rotation")
            expected_rotation, expected_origin = [0, 0, 0], [8, 8, 8]
            if rotation:
                rotated += 1
                assert rotation["axis"] in ("x", "y", "z")
                assert rotation["angle"] in (-45, -22.5, 22.5, 45)
                assert len(rotation["origin"]) == 3
                expected_rotation[("x", "y", "z").index(rotation["axis"])] = rotation["angle"]
                expected_origin = rotation["origin"]
            assert bb_element["from"] == element["from"] and bb_element["to"] == element["to"]
            assert bb_element["name"] == element["name"]
            assert bb_element["rotation"] == expected_rotation
            assert bb_element["origin"] == expected_origin
            for side, face in element["faces"].items():
                bb_face = bb_element["faces"][side]
                assert bb_face["uv"] == face["uv"]
                assert bb_face["texture"] == (0 if face["texture"] == "#layer0" else 1)
            geometry.append((element["from"], element["to"], rotation))

        # The first part is the player's narrow grip core, never a flat billboard.
        grip = elements[0]
        assert grip["name"] == "Grip core"
        grip_span = [b - a for a, b in zip(grip["from"], grip["to"])]
        assert max(grip_span) <= 5.0
        assert grip["faces"]["north"]["texture"] == "#layer0"
        assert grip["faces"]["south"]["texture"] == "#layer0"
        for side in ("east", "west", "up", "down"):
            assert grip["faces"][side]["texture"] == "#swatches"
        assert rotated >= 4, (name, rotated)

        total_rotations += rotated
        total_elements += len(elements)
        geometry_signatures.add(json.dumps(geometry, sort_keys=True))
        source_hashes.add(hashlib.sha256(source_path.read_bytes()).hexdigest())

    assert len(model_names) == 50, "Each mythic weapon must have its own named Blockbench source"
    assert len(source_hashes) == 50
    assert len(geometry_signatures) == 50, "All 50 weapons must have unique geometry"
    assert len(texture_hashes) == 50, "All 50 material atlases must be unique"
    assert len(material_hashes) == 50, "All 50 swatch textures must be unique"
    assert total_rotations >= 200, f"Expected 200+ rotated fittings, got {total_rotations}"

    atlas = (TEXTURE_DIR / "weapon_atlas.png").read_bytes()
    assert png_size(atlas) == (640, 320)
    assert atlas[24] == 8 and atlas[25] == 6

    iron = json.loads((RP / "assets/minecraft/models/item/iron_sword.json").read_text(encoding="utf-8"))
    assert len(iron["overrides"]) == 50
    for index, override in enumerate(iron["overrides"], 1):
        assert override["predicate"].get("custom_model_data") == index
        assert override["model"] == f"cityawakening:item/weapon_{index:02d}"
    assert (SOURCE_DIR / "README.md").is_file()
    validate_armor_resources()
    print(
        f"Validated 50 named mythic weapons, {total_elements} independent cuboids, "
        f"{total_rotations} rotated details, 50 unique geometries and 50 embedded Blockbench projects."
    )


if __name__ == "__main__":
    main()
