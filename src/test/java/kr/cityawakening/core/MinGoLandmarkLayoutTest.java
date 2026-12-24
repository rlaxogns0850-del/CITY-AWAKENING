package kr.cityawakening.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class MinGoLandmarkLayoutTest {
    @Test
    void newCityContainsDistinctCivicMedicalTransitAndEntertainmentLandmarks() throws IOException {
        String src = Files.readString(Path.of("src/main/java/kr/cityawakening/core/CityBlueprint.java"));
        String plan = Files.readString(Path.of("src/main/java/kr/cityawakening/core/CitySitePlan.java"));
        for (String feature : new String[] {
            "north_university", "north_library", "north_transit_exchange",
            "ne_medical_tower", "west_cinema", "east_police_hq",
            "sw_mansion", "south_civic_hall", "south_shopping_arcade"
        }) assertTrue(plan.contains(feature), "Missing new city parcel landmark: " + feature);
        for (String feature : new String[] {
            "stadium(110, 110, 180, 180)", "park(-88, 148, -16, 180)",
            "smallHome(", "centralCivicSquare()"
        }) assertTrue(src.contains(feature), "Missing constructed city landmark: " + feature);
    }

    @Test
    void parkCourtAndPerimeterForestHaveClearVisibleFootprints() throws IOException {
        String src = Files.readString(Path.of("src/main/java/kr/cityawakening/core/CityBlueprint.java"));
        assertTrue(src.contains("x <= x2 - 30"));
        assertFalse(src.contains("streetTree(x2 - 6, z, 8)"),
            "The eastern tree row must not cover the park half-court.");
        assertTrue(src.contains("tree(p, -196"));
        assertTrue(src.contains("tree(p, 196"));
        assertTrue(src.contains("tree(-196, p"));
        assertTrue(src.contains("tree(196, p"));
        assertFalse(src.contains("tree(p, -202"));
        assertFalse(src.contains("tree(202, p"));
    }

    @Test
    void interiorsHaveEntrancesStairwellsFurnitureAndRecessedLighting() throws IOException {
        String src = Files.readString(Path.of("src/main/java/kr/cityawakening/core/CityBlueprint.java"));
        assertTrue(src.contains("private void entrance("));
        assertTrue(src.contains("private void stairwell("));
        assertTrue(src.contains("private void interiorFurniture("));
        assertTrue(src.contains("private void facadeSign("));
        assertTrue(src.contains("Material.SEA_LANTERN"));
        assertTrue(src.contains("Material.STONE_BRICK_STAIRS"));
        assertTrue(src.contains("Material.SMOOTH_QUARTZ"));
        assertTrue(src.contains("Raised prismarine basin walls keep flowing water inside the fountain."));
        assertTrue(src.contains("box(-6, 1, -6, 6, 2, -6, Material.PRISMARINE_BRICKS);"));
        assertTrue(src.contains("box(6, 1, -5, 6, 2, 5, Material.PRISMARINE_BRICKS);"));
        int rim = src.indexOf("box(pondX - 10, 0, pondZ - 9, pondX + 10, 0, pondZ + 9, Material.STONE_BRICKS);");
        int water = src.indexOf("box(pondX - 8, 0, pondZ - 7, pondX + 8, 0, pondZ + 7, Material.WATER);");
        assertTrue(rim >= 0 && water > rim, "Park pond must be enclosed before water is placed.");
        assertTrue(src.contains("Two low footbridges keep routes open across the pond."));
        assertTrue(src.contains("box(pondX - 2, 1, pondZ - 7, pondX + 2, 1, pondZ + 7, Material.SMOOTH_STONE);"));
    }

    @Test
    void noInteriorStairwellIsCutOffByTheNewGenerationVolume() throws IOException {
        String src = Files.readString(Path.of("src/main/java/kr/cityawakening/core/CityBlueprint.java"));
        String generator = Files.readString(Path.of("src/main/java/kr/cityawakening/core/CityMapBuilder.java"));
        assertTrue(src.contains("box(sx - 1, 1, sz - 1, sx + 1, floors * 6 - 1, sz + 1, Material.AIR)"));
        assertTrue(generator.contains("HEIGHT = 80"));
        assertTrue(src.contains("int height = 50 + depth + Math.floorMod"));
    }
}
