package kr.cityawakening.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class CityLayoutCoverageTest {
    private record Footprint(int x1, int z1, int x2, int z2) {
        boolean overlaps(Footprint other) {
            return x1 <= other.x2 && x2 >= other.x1 && z1 <= other.z2 && z2 >= other.z1;
        }
        boolean withinWorld() {
            return x1 >= -128 && z1 >= -128 && x2 <= 127 && z2 <= 127;
        }
    }

    @Test
    void seventeenCityBuildingsFitInsideDistrictsWithoutOverlappingRoadsOrKiosks() throws IOException {
        String source = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/CityMapBuilder.java"));
        Matcher buildingMatcher = Pattern.compile(
            "building\\((-?\\d+),(-?\\d+),(-?\\d+),(-?\\d+),\\d+,").matcher(source);
        List<Footprint> buildings = new ArrayList<>();
        while (buildingMatcher.find()) {
            buildings.add(new Footprint(
                Integer.parseInt(buildingMatcher.group(1)),
                Integer.parseInt(buildingMatcher.group(2)),
                Integer.parseInt(buildingMatcher.group(3)),
                Integer.parseInt(buildingMatcher.group(4))));
        }

        assertEquals(17, buildings.size(), "Expected 17 main city buildings");
        for (Footprint building : buildings) assertTrue(building.withinWorld(), "Building exceeds 256x256 city bounds");
        for (int i = 0; i < buildings.size(); i++) {
            for (int j = i + 1; j < buildings.size(); j++) {
                assertFalse(buildings.get(i).overlaps(buildings.get(j)),
                    "Main building footprints must not overlap: " + i + " / " + j);
            }
        }

        List<Footprint> roads = List.of(
            new Footprint(-11, -128, 10, 127),
            new Footprint(-128, -11, 127, 10),
            new Footprint(-66, -128, -61, 127),
            new Footprint(61, -128, 66, 127),
            new Footprint(-128, -66, 127, -61),
            new Footprint(-128, 61, 127, 66),
            new Footprint(-15, -128, -12, 127),
            new Footprint(11, -128, 14, 127),
            new Footprint(-128, -15, 127, -12),
            new Footprint(-128, 11, 127, 14),
            new Footprint(-30, -30, 30, 30)
        );
        for (Footprint building : buildings) {
            for (Footprint road : roads) {
                assertFalse(building.overlaps(road), "A city building overlaps a road, sidewalk or central plaza");
            }
        }

        Matcher kioskMatcher = Pattern.compile("kiosk\\((-?\\d+),(-?\\d+)\\)").matcher(source);
        List<Footprint> kiosks = new ArrayList<>();
        while (kioskMatcher.find()) {
            int x = Integer.parseInt(kioskMatcher.group(1));
            int z = Integer.parseInt(kioskMatcher.group(2));
            kiosks.add(new Footprint(x - 5, z - 4, x + 5, z + 4));
        }
        assertEquals(4, kiosks.size(), "Expected four corner service kiosks");
        for (Footprint building : buildings)
            for (Footprint kiosk : kiosks)
                assertFalse(building.overlaps(kiosk), "A main building overlaps a service kiosk");
    }

    @Test
    void eachBuildingGetsFacadeAndRooftopDetailsWithinTheGeneratorHeightBudget() throws IOException {
        String source = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/CityMapBuilder.java"));
        assertTrue(source.contains("Material.CYAN_CONCRETE"), "Facade fins should be part of building construction");
        assertTrue(source.contains("Material.LIGHT_GRAY_CONCRETE"), "Horizontal facade bands should be part of building construction");
        assertTrue(source.contains("Material.CYAN_STAINED_GLASS"), "Roof skylight and entrance canopy should be present");
        assertTrue(source.contains("box(midX,roof+6,midZ,midX,roof+6,midZ,Material.SEA_LANTERN)"),
            "The illuminated rooftop antenna should be present");

        Matcher floorsMatcher = Pattern.compile(
            "building\\((-?\\d+),(-?\\d+),(-?\\d+),(-?\\d+),(\\d+),").matcher(source);
        int maximumFloors = 0;
        while (floorsMatcher.find()) maximumFloors = Math.max(maximumFloors, Integer.parseInt(floorsMatcher.group(5)));
        int maximumRoofIndex = 1 + maximumFloors * 6 + 6;
        assertTrue(maximumRoofIndex < 52, "Roof antenna must stay inside the 52-block generation height");
    }

    @Test
    void entranceCanopiesStayOutsideRoadsAndOtherBuildingFootprints() throws IOException {
        String source = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/CityMapBuilder.java"));
        Matcher buildingMatcher = Pattern.compile(
            "building\\((-?\\d+),(-?\\d+),(-?\\d+),(-?\\d+),\\d+,").matcher(source);
        List<Footprint> buildings = new ArrayList<>();
        while (buildingMatcher.find()) {
            buildings.add(new Footprint(
                Integer.parseInt(buildingMatcher.group(1)), Integer.parseInt(buildingMatcher.group(2)),
                Integer.parseInt(buildingMatcher.group(3)), Integer.parseInt(buildingMatcher.group(4))));
        }
        List<Footprint> roads = List.of(
            new Footprint(-11,-128,10,127), new Footprint(-128,-11,127,10),
            new Footprint(-66,-128,-61,127), new Footprint(61,-128,66,127),
            new Footprint(-128,-66,127,-61), new Footprint(-128,61,127,66),
            new Footprint(-15,-128,-12,127), new Footprint(11,-128,14,127),
            new Footprint(-128,-15,127,-12), new Footprint(-128,11,127,14),
            new Footprint(-30,-30,30,30));
        Matcher kioskMatcher = Pattern.compile("kiosk\\((-?\\d+),(-?\\d+)\\)").matcher(source);
        List<Footprint> kiosks = new ArrayList<>();
        while (kioskMatcher.find()) {
            int x = Integer.parseInt(kioskMatcher.group(1));
            int z = Integer.parseInt(kioskMatcher.group(2));
            kiosks.add(new Footprint(x - 5, z - 4, x + 5, z + 4));
        }
        assertEquals(4, kiosks.size(), "Expected four corner service kiosks");
        List<Footprint> canopies = new ArrayList<>();
        for (Footprint b : buildings) {
            if (Math.abs(b.z1()) <= 17) continue;
            int midX=(b.x1()+b.x2())/2;
            Footprint canopy = new Footprint(midX-3,b.z1()-2,midX+3,b.z1()-1);
            assertTrue(canopy.withinWorld(), "Entrance canopy exceeds map border");
            for (Footprint road : roads) assertFalse(canopy.overlaps(road), "Entrance canopy overlaps a street or sidewalk");
            for (Footprint other : buildings) {
                if (other == b) continue;
                assertFalse(canopy.overlaps(other), "Entrance canopy overlaps another building");
            }
            for (Footprint kiosk : kiosks)
                assertFalse(canopy.overlaps(kiosk), "Entrance canopy overlaps a service kiosk");
            canopies.add(canopy);
        }
        assertTrue(canopies.size() >= 10, "Most city buildings should receive a lit entrance canopy");
    }

}
