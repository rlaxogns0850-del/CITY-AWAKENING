package kr.cityawakening.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class WeaponModelTextureCoverageTest {
    @Test
    void fiftyWeaponsUseFiftyMythicIdentityProfilesInsteadOfTenArchetypesAndFiveTiers() throws IOException {
        String generator = Files.readString(Path.of("tools/generate_mythic_weapon_models.py"));
        String designBible = Files.readString(Path.of("docs/mythic-weapon-redesign/WEAPON-DESIGN-BIBLE-v0.1.md"));

        assertTrue(generator.contains("KINDS={"));
        assertTrue(generator.contains("WEAPON_PALETTES = {"));
        assertTrue(generator.contains("SILHOUETTE_TUNING = {"));
        assertTrue(generator.contains("IDENTITY_PARTS = {"));
        assertTrue(generator.contains("ICON_SIGILS = {"));
        assertTrue(generator.contains("def add_category_fittings(kind, add):"));
        assertTrue(generator.contains("def apply_identity_silhouette(elements, identity):"));
        assertTrue(generator.contains("add_identity_parts(identity, add)"));
        assertTrue(generator.contains("add_category_fittings(kind, add)"));
        assertFalse(generator.contains("mythic_relief_"),
            "Generic radial ornament rings must not replace myth-specific construction.");

        String kinds = generator.split("KINDS=\\{", 2)[1].split("\\n}", 2)[0];
        long kindCount = kinds.split("\"[a-z0-9_]+\":\"[a-z_]+\"", -1).length - 1;
        assertEquals(50, kindCount, "The model generator must define 50 individual weapon forms.");

        long designRows = designBible.lines()
            .filter(line -> line.matches("\\| [a-z0-9_]+ \\|.*"))
            .count();
        assertEquals(50, designRows, "The design bible must define all 50 mythic identities.");
    }

    @Test
    void weaponSpritesPalettesSigilsAndBlockbenchProjectsAreIndividual() throws IOException {
        String generator = Files.readString(Path.of("tools/generate_mythic_weapon_models.py"));
        String validator = Files.readString(Path.of("tools/validate_blockbench_weapons.py"));

        assertTrue(generator.contains("def colors(identity):"));
        assertTrue(generator.contains("draw_identity_sigil(c,identity,pal)"));
        assertTrue(generator.contains("pixels=icon(kind,seed,pal,wid)"));
        assertTrue(generator.contains("elements=model_elements(kind,seed,wid,pixels,pal)"));
        assertTrue(generator.contains("icon_voxel_"), "The 3D model must include silhouette extrusion cuboids.");
        assertFalse(generator.contains("weapon_sprite_body"), "The 3D model must not use a full rectangular sprite plane.");
        assertTrue(generator.contains("range(32)"), "The 3D silhouette must retain half-block pixel detail.");
        assertTrue(generator.contains("element[\\\"faces\\\"][\\\"north\\\"]"), "The pixel runs must carry local front-face UV slices.");
        assertTrue(validator.contains("unexpected silhouette run count"));
        assertTrue(validator.contains("front and back must use the icon UV slice"));
        assertTrue(generator.contains("depth_scale = {"), "Weapon depth must be tuned by weapon family.");
        assertTrue(generator.contains("(SOURCE/f\"{name}.bbmodel\").write_text"));
        assertTrue(validator.contains("All 50 weapon palettes must be individually unique"));
        assertTrue(validator.contains("All 50 myth-specific icon sigils must have unique geometry"));
        assertTrue(validator.contains("50 individually designed mythic weapon projects"));
        assertTrue(validator.contains("rotated_cube_within_bounds(element, rotation)"));
        assertTrue(validator.contains("add_category_fittings(kind, add)"));
    }

    @Test
    void ultimateMandalaGeneratorBuildsRaisedMythicSigilsAndMaterialSwatches() throws IOException {
        String generator = Files.readString(Path.of("tools/generate_ultimate_mandala.py"));
        String validator = Files.readString(Path.of("tools/validate_ultimate_mandala.py"));

        assertTrue(generator.contains("from generate_mythic_weapon_models import ICON_SIGILS, WEAPON_PALETTES"));
        assertTrue(generator.contains("def draw_outer_glyphs(canvas, identity, palette, digest, center_x, center_y):"));
        assertTrue(generator.contains("orbital_glyph_"));
        assertTrue(validator.contains("outer_glyph_elements"));
        assertTrue(generator.contains("def material_texture(v,index):"));
        assertTrue(generator.contains("strokes=ICON_SIGILS[v[\"id\"]]"));
        assertTrue(generator.contains("uv=[tile_x,0,tile_x+4,16]"));
        assertTrue(generator.contains("save_png(TEX/(v[\"id\"]+\"_materials.png\"),material_texture(v,i))"));
        assertTrue(validator.contains("Mandala material palettes are not all distinct"));
        assertTrue(validator.contains("sigil_elements"));
        assertTrue(validator.contains("Mandala 3D geometries are not all distinct"));
    }

    @Test
    void vanillaIronSwordStillRoutesAllFiftyCustomModelDataValues() throws IOException {
        String model = Files.readString(Path.of("resourcepack/assets/minecraft/models/item/iron_sword.json"));
        assertEquals(50, model.split("\"custom_model_data\"", -1).length - 1);
        for (int index = 1; index <= 50; index++) {
            String id = String.format("%02d", index);
            assertTrue(model.contains("cityawakening:item/weapon_" + id),
                "Missing custom model mapping for weapon " + id);
        }
    }
}
