#!/usr/bin/env python3
"""Validate Blockbench source projects and their Minecraft Java item-model exports."""
import base64, hashlib, json, struct, re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RP = ROOT / "resourcepack"
MODEL_DIR = RP / "assets" / "cityawakening" / "models" / "item"
SOURCE_DIR = RP / "blockbench_source"

def png_size(data):
    assert data[:8] == b"\x89PNG\r\n\x1a\n", "Embedded texture is not PNG"
    return struct.unpack(">II", data[16:24])

def rotated_cube_within_bounds(element, rotation, epsilon=1e-3):
    """Check every cuboid corner after applying its model-space rotation."""
    import itertools, math
    origin = rotation["origin"]
    axis = rotation["axis"]
    angle = math.radians(rotation["angle"])
    ca, sa = math.cos(angle), math.sin(angle)
    for x, y, z in itertools.product(*[(element["from"][i], element["to"][i]) for i in range(3)]):
        dx, dy, dz = x-origin[0], y-origin[1], z-origin[2]
        if axis == "x":
            point = (x, origin[1] + dy*ca - dz*sa, origin[2] + dy*sa + dz*ca)
        elif axis == "y":
            point = (origin[0] + dx*ca + dz*sa, y, origin[2] - dx*sa + dz*ca)
        else:
            point = (origin[0] + dx*ca - dy*sa, origin[1] + dx*sa + dy*ca, z)
        assert all(-epsilon <= value <= 16+epsilon for value in point), (element["name"], point, rotation)

def main():
    models = sorted(MODEL_DIR.glob("weapon_[0-9][0-9].json"))
    sources = sorted(SOURCE_DIR.glob("weapon_[0-9][0-9].bbmodel"))
    assert len(models) == 50, f"Expected 50 Java item models, got {len(models)}"
    assert len(sources) == 50, f"Expected 50 Blockbench source projects, got {len(sources)}"
    source_hashes, geometry_signatures, archetypes = set(), set(), set()
    total_elements = total_rotations = 0
    for model_path, source_path in zip(models, sources):
        name = model_path.stem
        assert source_path.stem == name
        model = json.loads(model_path.read_text(encoding="utf-8"))
        source = json.loads(source_path.read_text(encoding="utf-8"))
        assert source["meta"]["format_version"] == "5.0"
        assert source["meta"]["model_format"] == "java_block"
        assert source["java_block_version"] == "1.9.0"
        assert model["parent"] == "minecraft:item/handheld"
        assert model["textures"]["layer0"] == f"cityawakening:item/{name}"
        assert model["textures"]["swatches"] == f"cityawakening:item/{name}_materials"
        assert set(model["display"]) == {"thirdperson_righthand", "thirdperson_lefthand", "firstperson_righthand", "firstperson_lefthand", "gui", "ground", "fixed"}
        elements, bb_elements = model["elements"], source["elements"]
        assert not any(element["name"] == "weapon_sprite_body" for element in elements), model_path
        # The 2D icon must be reconstructed from many textured half-block runs,
        # not stretched over one large rectangular plane.
        voxel_parts = [element for element in elements if element["name"].startswith("icon_voxel_")]
        assert 30 <= len(voxel_parts) <= 96, (model_path, f"unexpected silhouette run count: {len(voxel_parts)}")
        layer_elements = [
            element for element in elements
            if any(face["texture"] == "#layer0" for face in element["faces"].values())
        ]
        assert len(layer_elements) == len(voxel_parts), (model_path, len(layer_elements), len(voxel_parts))
        for element in voxel_parts:
            faces = element["faces"]
            assert faces["north"]["texture"] == "#layer0" and faces["south"]["texture"] == "#layer0", (
                model_path, element["name"], "front and back must use the icon UV slice"
            )
            assert all(
                faces[side]["texture"] == "#swatches"
                for side in ("east","west","up","down")
            ), (model_path, element["name"], "voxel side faces must use palette materials")
            uv = faces["north"]["uv"]
            width = element["to"][0] - element["from"][0]
            height = element["to"][1] - element["from"][1]
            assert abs((uv[2]-uv[0])-width) < 0.002, (model_path, element["name"], uv, width)
            assert abs((uv[3]-uv[1])-height) < 0.002, (model_path, element["name"], uv, height)
            assert all(abs(v*2-round(v*2)) < 0.002 for v in element["from"][:2]+element["to"][:2])
            assert abs(element["from"][2]-3.8) < 0.002 and abs(element["to"][2]-5.0) < 0.002
        assert all(
            all(face["texture"] == "#swatches" for face in element["faces"].values())
            for element in elements if not element["name"].startswith("icon_voxel_")
        ), f"Only silhouette runs may carry the icon texture: {model_path}"
        # Handheld weapons use grips/hilts; worn and strapped forms use
        # palm, wrist, finger, cuff and strap assemblies instead.
        grip_elements = [
            element for element in elements
            if any(
                term in element["name"]
                for term in ("grip","hilt","handle","handhold","wrist","palm","thumb","finger_plate","cuff","strap")
            )
        ]
        assert len(grip_elements) >= 3, (
            f"Weapon must have a multi-part shaped handhold: {model_path}",
            [element["name"] for element in grip_elements]
        )
        assert all(
            all(face["texture"] == "#swatches" for face in element["faces"].values())
            for element in grip_elements
        ), f"Full weapon sprite must not be stretched over a handle: {model_path}"
        assert len(elements) >= 12 and len(elements) == len(bb_elements)
        assert len(source["outliner"]) == len(bb_elements)
        element_ids = {e["uuid"] for e in bb_elements}
        assert len(element_ids) == len(bb_elements) and set(source["outliner"]) == element_ids
        assert len(source["textures"]) == 2
        texture_bytes = []
        for texture in source["textures"]:
            encoded = texture["source"]
            assert encoded.startswith("data:image/png;base64,")
            decoded = base64.b64decode(encoded.split(",", 1)[1], validate=True)
            assert texture.get("mode") == "bitmap"
            actual_size = png_size(decoded)
            expected_size = (64, 64) if texture["id"] == "layer0" else (16, 16)
            assert actual_size == expected_size, (source_path, texture["id"], actual_size)
            assert (texture["width"], texture["height"]) == expected_size
            assert (texture["uv_width"], texture["uv_height"]) == (16, 16)
            texture_bytes.append(decoded)
        assert len(set(texture_bytes)) == 2
        assert {e["type"] for e in bb_elements} == {"cube"}
        assert len({e["name"] for e in bb_elements}) > 6
        geometry, rotated_this_model = [], 0
        for ei, (element, bb_element) in enumerate(zip(elements, bb_elements)):
            assert len(element["from"]) == len(element["to"]) == 3
            assert all(0 <= v <= 16 for v in element["from"] + element["to"]), (model_path, ei)
            assert all(a < b for a, b in zip(element["from"], element["to"])), (model_path, ei)
            thickness = element["to"][2] - element["from"][2]
            assert thickness <= 3.85, (model_path, element["name"], thickness)
            assert set(element["faces"]) == {"north", "south", "east", "west", "up", "down"}
            for face in element["faces"].values():
                assert face["texture"] in ("#layer0", "#swatches")
                assert len(face["uv"]) == 4 and all(0 <= v <= 16 for v in face["uv"])
            rotation = element.get("rotation")
            expected_rotation = [0, 0, 0]
            expected_origin = [8, 8, 8]
            if rotation:
                rotated_this_model += 1
                assert rotation["axis"] in ("x", "y", "z")
                assert rotation["angle"] in (-45, -22.5, 22.5, 45)
                assert len(rotation["origin"]) == 3
                expected_rotation[("x", "y", "z").index(rotation["axis"])] = rotation["angle"]
                expected_origin = rotation["origin"]
                rotated_cube_within_bounds(element, rotation)
            assert bb_element["from"] == element["from"] and bb_element["to"] == element["to"]
            assert bb_element["name"] == element["name"]
            assert bb_element["rotation"] == expected_rotation and bb_element["origin"] == expected_origin
            for side, face in element["faces"].items():
                bb_face = bb_element["faces"][side]
                assert bb_face["uv"] == face["uv"]
                assert bb_face["texture"] == (0 if face["texture"] == "#layer0" else 1)
            geometry.append((element["from"], element["to"], rotation))
        total_rotations += rotated_this_model
        total_elements += len(elements)
        geometry_signatures.add(json.dumps(geometry, sort_keys=True))
        source_hashes.add(hashlib.sha256(source_path.read_bytes()).hexdigest())
        archetypes.add(source["model_identifier"])
    assert len(geometry_signatures) == 50, "Weapon models must have 50 unique geometries"
    assert total_rotations >= 200, f"Expected 200+ rotated parts, got {total_rotations}"
    assert len(source_hashes) == 50, "Blockbench source projects must be unique"
    assert len(archetypes) == 50, f"Expected 50 individual mythic weapon identities, got {len(archetypes)}"
    manifest = json.loads((RP / "mythic-weapon-manifest.json").read_text(encoding="utf-8"))
    assert manifest["count"] == 50 and len(manifest["weapons"]) == 50
    manifest_ids = [weapon["id"] for weapon in manifest["weapons"]]
    assert len(set(manifest_ids)) == 50
    java = (ROOT / "src/main/java/kr/cityawakening/core/AbilityManager.java").read_text(encoding="utf-8")
    java_ids = re.findall(r'\{"([a-z0-9_]+)","[^"]+","[^"]+"', java)
    assert manifest_ids == java_ids, "Weapon manifest order/IDs do not match Java CustomModelData registration order"
    assert manifest["unique_icons"] == 50 and manifest["unique_geometries"] == 50
    java_names = dict(re.findall(r'\{"([a-z0-9_]+)","[^"]+","([^"]+)"\s*,', java))
    assert len(java_names) == 50
    for weapon in manifest["weapons"]:
        assert java_names.get(weapon["id"]) == weapon["weapon"], (
            weapon["id"], weapon["weapon"], java_names.get(weapon["id"]))
    assert "new ItemStack(Material.IRON_SWORD)" in java
    assert "meta.setCustomModelData(abilities.indexOf(ability) + 1);" in java
    iron = json.loads((RP / "assets/minecraft/models/item/iron_sword.json").read_text(encoding="utf-8"))
    assert len(iron["overrides"]) == 50
    for index, override in enumerate(iron["overrides"], 1):
        assert override["predicate"].get("custom_model_data") == index, (index, override)
        assert override["model"] == f"cityawakening:item/weapon_{index:02d}", (index, override)
    generator = (ROOT / "tools/generate_mythic_weapon_models.py").read_text(encoding="utf-8")
    palette_block = generator.split("WEAPON_PALETTES = {", 1)[1].split("\n}", 1)[0]
    palette_entries = re.findall(r'"([a-z0-9_]+)":\(("([0-9A-Fa-f]{6})","([0-9A-Fa-f]{6})","([0-9A-Fa-f]{6})","([0-9A-Fa-f]{6})")\)', palette_block)
    palette_ids = [entry[0] for entry in palette_entries]
    palette_values = [entry[1] for entry in palette_entries]
    assert palette_ids == manifest_ids, "Art-directed palette IDs/order mismatch"
    assert len(set(palette_values)) == 50, "All 50 weapon palettes must be individually unique"
    assert all(len(color) == 6 for entry in palette_entries for color in entry[2:]), "Palette colors must be 6-digit RGB hex"
    tuning_block = generator.split("SILHOUETTE_TUNING = {", 1)[1].split("\n}", 1)[0]
    tuning_ids = re.findall(r'"([a-z0-9_]+)":\(', tuning_block)
    assert tuning_ids == manifest_ids, "Identity silhouette tuning order/IDs mismatch"
    motif_block = generator.split("IDENTITY_PARTS = {", 1)[1].split("\n}\n\ndef apply_identity_silhouette", 1)[0]
    motif_counts, current_id = {}, None
    for line in motif_block.splitlines():
        match = re.match(r'"([a-z0-9_]+)":\[', line)
        if match:
            current_id = match.group(1)
            motif_counts[current_id] = 0
        elif current_id and line.strip().startswith('("'):
            motif_counts[current_id] += 1
    assert list(motif_counts) == manifest_ids, "Myth-specific structural motif IDs/order mismatch"
    assert all(count == 3 for count in motif_counts.values()), motif_counts
    icon_block = generator.split("ICON_SIGILS = {", 1)[1].split("\n}\n\ndef draw_identity_sigil", 1)[0]
    icon_entries = [line.strip().split(":", 1)[1] for line in icon_block.splitlines() if re.match(r'"[a-z0-9_]+":', line)]
    icon_ids = re.findall(r'"([a-z0-9_]+)":\[', icon_block)
    assert icon_ids == manifest_ids, "Myth-specific icon sigil IDs/order mismatch"
    assert len(set(icon_entries)) == 50, "All 50 myth-specific icon sigils must have unique geometry"
    icon_stroke_counts = [len(re.findall(r'\(\[', line)) for line in icon_block.splitlines() if re.match(r'"[a-z0-9_]+":', line)]
    assert len(icon_stroke_counts) == 50 and min(icon_stroke_counts) >= 2, "Every icon sigil must contain at least two strokes"
    assert "def draw_identity_sigil(canvas, identity, palette):" in generator
    assert "draw_identity_sigil(c,identity,pal)" in generator
    assert "pixels=icon(kind,seed,pal,wid)" in generator
    assert "apply_identity_silhouette(elements, identity)" in generator
    assert "add_category_fittings(kind, add)" in generator
    assert "mythic_relief_" not in generator, "Generic radial ornament ring must not return"
    kinds_block = generator.split("KINDS={", 1)[1].split("\n}", 1)[0]
    weapon_forms = set(re.findall(r'"[a-z0-9_]+":"([a-z_]+)"', kinds_block))
    assert len(weapon_forms) == 25, f"Expected 25 weapon forms, found {len(weapon_forms)}"

    fittings_function = generator.split("def add_category_fittings(kind, add):", 1)[1]
    fittings_block = fittings_function.split("\n    }", 1)[0]
    fitting_counts, current_form = {}, None
    for line in fittings_block.splitlines():
        form_match = re.match(r'\s*"([a-z_]+)":\s*\[', line)
        if form_match:
            current_form = form_match.group(1)
            fitting_counts[current_form] = 0
        elif current_form and line.strip().startswith('("'):
            fitting_counts[current_form] += 1
    assert set(fitting_counts) == weapon_forms, (
        "Every weapon form must have category fittings",
        sorted(weapon_forms - set(fitting_counts)),
        sorted(set(fitting_counts) - weapon_forms)
    )
    assert all(count == 2 for count in fitting_counts.values()), fitting_counts

    assert "add_identity_parts(identity, add)" in generator
    source_readme = (SOURCE_DIR / "README.md").read_text(encoding="utf-8")
    assert "50 individually designed mythic weapon projects" in source_readme
    assert "ten-archetype/five-tier" in source_readme
    assert "CustomModelData 1–50" in source_readme
    assert "CustomModelData 1001–1050" in source_readme
    assert "10 archetypes × 5 tiers" not in source_readme
    print(f"Validated 50 Blockbench source projects, 50 unique Java models, {total_elements} cuboids, {total_rotations} rotated parts, 50 individual mythic weapon identities, 50 CustomModelData mappings, and {len(weapon_forms)} forms with two unique structural fittings each.")

if __name__ == "__main__":
    main()
