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
            return x1 >= -192 && z1 >= -192 && x2 <= 191 && z2 <= 191;
        }
    }

    @Test
    void twentyNineCityBuildingsFitInsideExpandedDistrictsWithoutOverlappingRoadsOrKiosks() throws IOException {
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

        assertEquals(29, buildings.size(), "Expected 29 main city buildings");
        for (Footprint building : buildings) assertTrue(building.withinWorld(), "Building exceeds 384x384 city bounds");
        for (int i = 0; i < buildings.size(); i++) {
            for (int j = i + 1; j < buildings.size(); j++) {
                assertFalse(buildings.get(i).overlaps(buildings.get(j)),
                    "Main building footprints must not overlap: " + i + " / " + j);
            }
        }

        List<Footprint> roads = List.of(
            new Footprint(-11, -192, 10, 191),
            new Footprint(-192, -11, 191, 10),
            new Footprint(-66, -192, -61, 191),
            new Footprint(61, -192, 66, 191),
            new Footprint(-192, -66, 191, -61),
            new Footprint(-192, 61, 191, 66),
            new Footprint(-15, -192, -12, 191),
            new Footprint(11, -192, 14, 191),
            new Footprint(-192, -15, 191, -12),
            new Footprint(-192, 11, 191, 14),
            new Footprint(-147, -192, -141, 191),
            new Footprint(141, -192, 147, 191),
            new Footprint(-192, -147, 191, -141),
            new Footprint(-192, 141, 191, 147),
            new Footprint(-150, -192, -148, 191),
            new Footprint(148, -192, 150, 191),
            new Footprint(-192, -150, 191, -148),
            new Footprint(-192, 148, 191, 150),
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
            new Footprint(-11,-192,10,191), new Footprint(-192,-11,191,10),
            new Footprint(-66,-192,-61,191), new Footprint(61,-192,66,191),
            new Footprint(-192,-66,191,-61), new Footprint(-192,61,191,66),
            new Footprint(-15,-192,-12,191), new Footprint(11,-192,14,191),
            new Footprint(-192,-15,191,-12), new Footprint(-192,11,191,14),
            new Footprint(-147,-192,-141,191), new Footprint(141,-192,147,191),
            new Footprint(-192,-147,191,-141), new Footprint(-192,141,191,147),
            new Footprint(-150,-192,-148,191), new Footprint(148,-192,150,191),
            new Footprint(-192,-150,191,-148), new Footprint(-192,148,191,150),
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


    @Test
    void expandedWorldAndArenaUseTheSame384BlockFootprint() throws IOException {
        String source = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/CityMapBuilder.java"));
        String config = Files.readString(Path.of("src/main/resources/config.yml"));
        String match = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/MatchManager.java"));

        assertTrue(source.contains("private static final int MAP_SIZE = 384;"));
        assertTrue(source.contains("private int scanTotal = MAP_SIZE * MAP_SIZE * HEIGHT;"));
        assertTrue(source.contains("int dx = i % MAP_SIZE - HALF;"));
        assertTrue(source.contains("int dz = (i / MAP_SIZE) % MAP_SIZE - HALF;"));
        assertTrue(source.contains("box(-192,0,-192,191,0,191,Material.STONE);"));
        assertTrue(source.contains("CITY: AWAKENING city map v0.6.0 - 384x384"));
        assertTrue(config.contains("border-start-size: 384"));
        assertTrue(match.contains("getDouble(\"match.arena.border-start-size\", 384.0)"));
    }

    @Test
    void eachFloorHasAContinuousFacadeBandToCloseTheVisibleOneBlockGap() throws IOException {
        String source = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/CityMapBuilder.java"));
        assertTrue(source.contains("box(x1-1,fy+5,z1-1,x2+1,fy+5,z1-1,Material.LIGHT_GRAY_CONCRETE)"));
        assertTrue(source.contains("box(x1-1,fy+5,z2+1,x2+1,fy+5,z2+1,Material.LIGHT_GRAY_CONCRETE)"));
        assertTrue(source.contains("box(x1-1,fy+5,z1,x1-1,fy+5,z2,Material.LIGHT_GRAY_CONCRETE)"));
        assertTrue(source.contains("box(x2+1,fy+5,z1,x2+1,fy+5,z2,Material.LIGHT_GRAY_CONCRETE)"));
    }

}
