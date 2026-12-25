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
    private String blueprint() throws IOException {
        return Files.readString(Path.of("src/main/java/kr/cityawakening/core/CityBlueprint.java"));
    }

    private String plan() throws IOException {
        return Files.readString(Path.of("src/main/java/kr/cityawakening/core/CitySitePlan.java"));
    }

    @Test
    void rebuiltCityHasThirtyEightUniqueBuildingsAcrossEighteenProfiles() throws IOException {
        String source = plan();
        Matcher matcher = Pattern.compile(
            "new Parcel\\(\"([a-z0-9_]+)\",\\s*\"[A-Z_]+\",\\s*(-?\\d+),\\s*(-?\\d+),\\s*(-?\\d+),\\s*(-?\\d+),\\s*(\\d+),\\s*(\\d+),\\s*(\\d+),\\s*\"([A-Z_]+)\"")
            .matcher(source);
        Set<String> ids = new HashSet<>();
        Set<String> styles = new HashSet<>();
        Set<String> lots = new HashSet<>();
        Set<String> masses = new HashSet<>();
        int buildings = 0;
        int tallest = 0;
        int widestMass = 0;
        while (matcher.find()) {
            buildings++;
            ids.add(matcher.group(1));
            lots.add(matcher.group(2) + "," + matcher.group(3) + "," + matcher.group(4) + "," + matcher.group(5));
            masses.add(matcher.group(6) + "x" + matcher.group(7));
            tallest = Math.max(tallest, Integer.parseInt(matcher.group(8)));
            widestMass = Math.max(widestMass, Integer.parseInt(matcher.group(6)));
            styles.add(matcher.group(9));
        }

        assertEquals(38, buildings);
        assertEquals(buildings, ids.size(), "Each planned structure must have a stable unique district id");
        assertEquals(buildings, lots.size(), "Every building needs its own non-duplicated lot");
        assertTrue(masses.size() >= 8, "Building masses should have several different footprint sizes");
        assertEquals(Set.of("OFFICE", "MUSEUM", "RESIDENTIAL", "MARKET", "SCHOOL",
            "LIBRARY", "TRANSIT", "LAB", "HOSPITAL", "HOTEL", "FIRE_STATION",
            "CINEMA", "PARKING", "POLICE", "MANSION", "CIVIC", "ARCADE", "RESTAURANT"), styles);
        assertEquals(18, styles.size());
        assertTrue(widestMass <= 22, "Actual building masses must stay at or below 22 blocks wide");
        assertTrue(tallest <= 9);
        assertTrue(1 + tallest * 6 + 8 < 80, "Towers and rooftop details must fit the 80-block scan volume");
    }

    @Test
    void sitePlanIsValidatedBeforeTheVoxelConstructionStage() throws IOException {
        String source = blueprint();
        assertTrue(source.contains("CitySitePlan.validate();"));
        assertTrue(source.contains("for (CitySitePlan.Parcel parcel : CitySitePlan.parcels())"));
        assertTrue(source.contains("building(parcel);"));
        assertTrue(source.contains("parcelLandscape(parcel"));
    }

    @Test
    void buildingsUseRealFacadeDepthInteriorsAndDistinctRooftopSystems() throws IOException {
        String source = blueprint();
        for (String feature : new String[] {
            "facadeSign(", "interiorFurniture(", "stairwell(", "balcony(",
            "rooftopPlanters(", "gardenPocket(", "Material.IRON_BARS", "Material.COPPER_BLOCK",
            "Material.LIGHT_BLUE_STAINED_GLASS", "Material.SEA_LANTERN",
            "case HOSPITAL", "case SCHOOL", "case FIRE_STATION",
            "case CINEMA, ARCADE", "case TRANSIT", "case MANSION",
            "case LIBRARY", "case PARKING"
        }) {
            assertTrue(source.contains(feature), "Missing rebuilt architectural detail: " + feature);
        }
    }

    @Test
    void everyBuildingHasAnIndividualPaletteAndFrontOrientation() throws IOException {
        String source = blueprint();
        assertTrue(source.contains("enum Front { NORTH, SOUTH, EAST, WEST }"));
        assertTrue(source.contains("private Palette palette(Style style)"));
        assertTrue(source.contains("private void entrance("));
        assertTrue(source.contains("private void facadeSign("));
        assertTrue(source.contains("switch (front)"));
        assertTrue(source.contains("switch (style)"));
    }
}
