package kr.cityawakening.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class WeaponModelTextureCoverageTest {
    @Test
    void eachWeaponUsesItsOwnTextureAndOnlyTheBroadFacesShowTheSprite() throws IOException {
        String generator = Files.readString(Path.of("tools/generate_resourcepack.py"));
        int modelStart = generator.indexOf("def make_model(index):");
        int mainStart = generator.indexOf("\ndef main():", modelStart);
        assertTrue(modelStart >= 0 && mainStart > modelStart,
            "Weapon model generator section must exist");
        String model = generator.substring(modelStart, mainStart);

        assertTrue(generator.contains("TEXTURE_DIR / f\"weapon_{index+1:02d}.png\""));
        assertTrue(generator.contains("write_png(texture_path, CELL, CELL, icon.p)"),
            "Every weapon needs a separate square icon texture");
        assertTrue(model.contains("f\"cityawakening:item/{texture_name}\""),
            "Each model must reference its own texture rather than the full atlas");
        assertTrue(model.contains("\"north\": {\"uv\": [0, 0, 16, 16], \"texture\": \"#layer0\"}"));
        assertTrue(model.contains("\"south\": {\"uv\": [0, 0, 16, 16], \"texture\": \"#layer0\"}"));
        assertTrue(model.contains("\"east\": {\"uv\": [0, 0, 16, 16], \"texture\": \"#edge\"}"));
        assertTrue(model.contains("\"west\": {\"uv\": [0, 0, 16, 16], \"texture\": \"#edge\"}"));
        assertFalse(model.contains("weapon_atlas"),
            "Individual models must not sample the atlas directly");
    }
}
