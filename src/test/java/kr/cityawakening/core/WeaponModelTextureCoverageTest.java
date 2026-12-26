package kr.cityawakening.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class WeaponModelTextureCoverageTest {
    @Test
    void fiftyMythicWeaponsHaveIndividualNamesAndMythSpecificForms() throws IOException {
        String generator = Files.readString(Path.of("tools/generate_blockbench_weapons.py"));
        for (String identity : new String[] {
            "성운의 창", "천축 건틀릿", "태양광 검", "월광 활", "현자의 방패",
            "현자의 창", "세계뱀의 사슬", "월영의 부채", "바즈라", "예지의 수정"
        }) {
            assertTrue(generator.contains(identity), "Missing mythic weapon identity: " + identity);
        }
        assertTrue(generator.contains("WEAPONS = ["));
        assertTrue(generator.contains("assert len(WEAPONS) == 50"));
        assertTrue(generator.contains("len({row[2] for row in WEAPONS}) == 50"));
        assertFalse(generator.contains("shape, tier = index % 10, index // 10"),
            "The old ten-archetype/five-tier repetition must not return.");
    }

    @Test
    void modelsUseIndependentCuboidsAndARealNarrowGripInsteadOfASpriteBillboard() throws IOException {
        String generator = Files.readString(Path.of("tools/generate_blockbench_weapons.py"));
        assertTrue(generator.contains("def build_elements(index: int):"));
        assertTrue(generator.contains("add(\"Grip core\""));
        assertTrue(generator.contains("def material_tile_atlas(spec):"));
        assertTrue(generator.contains("def bbmodel_json("));
        assertFalse(generator.contains("Weapon silhouette inlay"),
            "A full-size flat sprite behind the 3D geometry is not allowed.");
    }


    @Test
    void weaponGeometryValidatorAllowsThinBowStringsButRejectsBillboardSlabs() throws IOException {
        String validator = Files.readString(Path.of("tools/validate_blockbench_weapons.py"));
        assertTrue(validator.contains("ordered_spans[2] > 12.1"));
        assertTrue(validator.contains("ordered_spans[1] <= 2.5"));
        assertTrue(validator.contains("long element is not slender"));
    }

    @Test
    void everyRegisteredGeometryFamilyHasARealPrimaryCuboidDispatch() throws IOException {
        String generator = Files.readString(Path.of("tools/generate_blockbench_weapons.py"));
        assertTrue(generator.contains("def validate_geometry_shape_coverage()"));
        assertTrue(generator.contains("covered_shapes = validate_geometry_shape_coverage()"));
        assertTrue(generator.contains("Missing primary 3D geometry branches for weapon shapes:"));
        assertTrue(generator.contains("elif kind == \"staff\":"));
        assertTrue(generator.contains("add(\"Staff crown socket\""));
        assertTrue(generator.contains("used_element_names = set()"));
        assertTrue(generator.contains("while name in used_element_names"));
    }

    @Test
    void roleArmorHasWornTexturesAndSixteenCustomInventoryModels() throws IOException {
        String generator = Files.readString(Path.of("tools/generate_resourcepack.py"));
        String validator = Files.readString(Path.of("tools/validate_blockbench_weapons.py"));
        String classes = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/PlayerClassManager.java"));
        assertTrue(generator.contains("def write_armor_resources()"));
        assertTrue(generator.contains("armor_item_icon"));
        assertTrue(generator.contains("Vanilla worn-armor layer textures"));
        assertFalse(generator.contains("write_png(armor_textures / f\"{material}_layer_{layer}.png\""),
            "The generator must never overwrite vanilla worn-armor UV textures.");
        assertTrue(validator.contains("validate_armor_resources()"));
        assertTrue(classes.contains("meta.setCustomModelData(armorModelData(role, partName))"));
        assertTrue(classes.contains("return 601 + role.ordinal() * 4 + piece"));
    }

    @Test
    void vanillaIronSwordStillRoutesAllFiftyCustomModelDataValues() throws IOException {
        String model = Files.readString(Path.of(
            "resourcepack/assets/minecraft/models/item/iron_sword.json"));
        assertEquals(50, model.split("\"custom_model_data\"", -1).length - 1);
        for (int index = 1; index <= 50; index++) {
            String id = String.format("%02d", index);
            assertTrue(model.contains("cityawakening:item/weapon_" + id),
                "Missing custom model mapping for weapon " + id);
        }
    }
}
