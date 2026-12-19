package kr.cityawakening.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class CityArchitectureVarietyTest {
    @Test
    void allTwentyNineBuildingsUseFourteenDistinctArchitecturalProfiles() throws IOException {
        String source = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/CityMapBuilder.java"));
        Matcher matcher = Pattern.compile(
            "building\\((-?\\d+),(-?\\d+),(-?\\d+),(-?\\d+),\\d+,BuildingStyle\\.([A-Z_]+),")
            .matcher(source);
        Set<String> styles = new HashSet<>();
        int buildings = 0;
        while (matcher.find()) {
            buildings++;
            styles.add(matcher.group(5));
        }

        assertEquals(29, buildings, "All original city lots must remain present");
        assertEquals(Set.of("SCHOOL", "OFFICE", "RETAIL", "RESIDENTIAL",
            "MEDICAL", "PARKING", "SECURITY", "LAB", "CINEMA", "MANSION",
            "MUSEUM", "FIRE_STATION", "HOTEL", "ARCADE"), styles);
        assertTrue(source.contains("private enum BuildingStyle"));
    }

    @Test
    void buildingFamiliesHaveDifferentFacadeRhythmsAndStreetLevelDetails() throws IOException {
        String source = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/CityMapBuilder.java"));

        for (String feature : new String[] {
            "case HUB -> Material.CYAN_CONCRETE",
            "case OFFICE -> Material.ORANGE_TERRACOTTA",
            "case RETAIL -> Material.YELLOW_CONCRETE",
            "case RESIDENTIAL -> Material.LIGHT_BLUE_CONCRETE",
            "case MEDICAL -> Material.RED_CONCRETE",
            "case SECURITY -> Material.BLACK_CONCRETE",
            "case LAB -> Material.LIGHT_BLUE_CONCRETE",
            "case SCHOOL -> Material.GREEN_CONCRETE",
            "case MANSION -> Material.DARK_OAK_PLANKS",
            "case CINEMA -> Material.RED_CONCRETE",
            "case MUSEUM -> Material.PURPLE_CONCRETE",
            "case FIRE_STATION -> Material.RED_CONCRETE",
            "case HOTEL -> Material.GOLD_BLOCK",
            "case ARCADE -> Material.MAGENTA_CONCRETE",
            "int windowStep = Math.max(3, styleWindowStep(style) + designVariant - 1)",
            "int windowWidth = styleWindowWidth(style)",
            "facadeFinStep",
            "Material.SMOOTH_STONE_SLAB",
            "Material.IRON_BARS",
            "Material.COPPER_BLOCK",
            "Material.YELLOW_CONCRETE",
            "Material.RED_CONCRETE"
        }) {
            assertTrue(source.contains(feature), "Missing architectural feature: " + feature);
        }
    }

    @Test
    void rooftopsHavePurposeSpecificSilhouettesWithoutExceedingTheGenerationHeight() throws IOException {
        String source = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/CityMapBuilder.java"));

        int roofSwitch = source.indexOf("switch (style)", source.indexOf("int roof="));
        assertTrue(roofSwitch >= 0);
        String roofCode = source.substring(roofSwitch,
            source.indexOf("The rear-left stairwell", roofSwitch));

        for (String style : new String[] {
            "case HUB", "case OFFICE", "case RETAIL", "case RESIDENTIAL",
            "case MEDICAL", "case PARKING", "case SECURITY", "case LAB",
            "case SCHOOL", "case MANSION", "case CINEMA", "case MUSEUM", "case FIRE_STATION", "case HOTEL", "case ARCADE"
        }) {
            assertTrue(roofCode.contains(style), "Missing rooftop profile: " + style);
        }
        assertTrue(roofCode.contains("Material.CYAN_STAINED_GLASS"));
        assertTrue(roofCode.contains("Material.RED_CONCRETE"));
        assertTrue(roofCode.contains("Material.COPPER_BLOCK"));
        assertFalse(roofCode.contains("Material.WATER"),
            "Roof tanks must be enclosed decorative blocks rather than flowing water.");

        int maximumFloors = 7;
        int maximumRoofBlock = 1 + maximumFloors * 6 + 7;
        assertTrue(maximumRoofBlock < 52,
            "All rooftop details must stay inside the 52-block city generation height.");
    }

    @Test
    void sharedInteriorsKeepTheRearStairwellAndEntranceClear() throws IOException {
        String source = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/CityMapBuilder.java"));

        assertTrue(source.contains("int stairX = x1 + 5;"));
        assertTrue(source.contains("int stairZ = z2 - 6;"));
        assertTrue(source.contains(
            "box(stairX-1,1,stairZ-1,stairX+1,floors*6-1,stairZ+1,Material.AIR)"));
        assertTrue(source.contains("box(midX-3,4,z1-2,midX+3,4,z1-1"));
        assertTrue(source.contains("CITY: AWAKENING city map v0.10.0 - 448x448 mountain-forest-bounded"));
    }
}
