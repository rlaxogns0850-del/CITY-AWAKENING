package kr.cityawakening.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class WeaponModelTextureCoverageTest {
    @Test
    void fiftyWeaponDesignsUseTenDistinctArchetypesAndFiveVisualTiers() throws IOException {
        String generator = Files.readString(Path.of("tools/generate_resourcepack.py"));
        for (String archetype : new String[] {"ARC BLADE", "EMBER CLEAVER", "VOID TRIDENT",
            "ASTRAL STAFF", "TEMPEST BOW", "BLOODFANG", "TITAN HAMMER",
            "GLACIAL REAPER", "RIFT CRESCENTS", "VENOM FLAIL"}) {
            assertTrue(generator.contains("# " + archetype), "Missing weapon archetype: " + archetype);
        }
        assertTrue(generator.contains("shape, tier = index % 10, index // 10"));
        assertTrue(generator.contains("TIER_NAMES = [\"STANDARD\", \"REFINED\", \"ARCANE\", \"LEGENDARY\", \"MYTHIC\"]"));
        assertTrue(generator.contains("draw_tier_aura("));
    }

    @Test
    void everyWeaponHasIndividualArtMaterialSwatchesAndLayeredGeometry() throws IOException {
        String generator = Files.readString(Path.of("tools/generate_resourcepack.py"));
        assertTrue(generator.contains("TEXTURE_DIR / f\"{name}.png\""),
            "Each weapon must keep its own 64x64 sprite.");
        assertTrue(generator.contains("TEXTURE_DIR / f\"{name}_materials.png\""),
            "Every weapon must get its own tier-colored material swatches.");
        assertTrue(generator.contains("def extra_geometry(shape, tier):"),
            "Every weapon archetype must have bespoke 3D parts.");
        assertTrue(generator.contains("elements.extend(extra_geometry(shape,tier))"),
            "The model must use its archetype and tier geometry.");
        assertTrue(generator.contains("\"swatches\": f\"cityawakening:item/{name}_materials\""));
        assertTrue(generator.contains("main[\"faces\"][\"north\"] = face(\"#layer0\""));
        assertTrue(generator.contains("main[\"faces\"][\"south\"] = face(\"#layer0\""));
        assertTrue(generator.contains("part(6.8,8,6,9.2,9.7,10,\"gem\")"));
        assertTrue(generator.contains("CELL*COLS, CELL*ROWS, atlas"));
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
