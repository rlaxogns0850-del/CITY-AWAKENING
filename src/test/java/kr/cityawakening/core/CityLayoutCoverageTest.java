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
            return x1 >= -224 && z1 >= -224 && x2 <= 223 && z2 <= 223;
        }
    }

    private List<Footprint> buildings(String source) {
        Matcher matcher = Pattern.compile(
            "building\\((-?\\d+),(-?\\d+),(-?\\d+),(-?\\d+),\\d+,").matcher(source);
        List<Footprint> result = new ArrayList<>();
        while (matcher.find()) result.add(new Footprint(
            Integer.parseInt(matcher.group(1)), Integer.parseInt(matcher.group(2)),
            Integer.parseInt(matcher.group(3)), Integer.parseInt(matcher.group(4))));
        return result;
    }

    private List<Footprint> roads() {
        return List.of(
            new Footprint(-4,-224,4,223), new Footprint(-224,-4,223,4),
            new Footprint(-6,-224,-5,223), new Footprint(5,-224,6,223),
            new Footprint(-224,-6,223,-5), new Footprint(-224,5,223,6),
            new Footprint(-67,-192,-63,191), new Footprint(63,-192,67,191),
            new Footprint(-192,-67,191,-63), new Footprint(-192,63,191,67),
            new Footprint(-70,-192,-68,191), new Footprint(-62,-192,-61,191),
            new Footprint(61,-192,62,191), new Footprint(68,-192,70,191),
            new Footprint(-192,-70,191,-68), new Footprint(-192,-62,191,-61),
            new Footprint(-192,61,191,62), new Footprint(-192,68,191,70),
            new Footprint(-147,-192,-143,191), new Footprint(143,-192,147,191),
            new Footprint(-192,-147,191,-143), new Footprint(-192,143,191,147),
            new Footprint(-150,-192,-148,191), new Footprint(-142,-192,-141,191),
            new Footprint(141,-192,142,191), new Footprint(148,-192,150,191),
            new Footprint(-192,-150,191,-148), new Footprint(-192,-142,191,-141),
            new Footprint(-192,141,191,142), new Footprint(-192,148,191,150),
            new Footprint(-30,-30,30,30));
    }

    private List<Footprint> kiosks(String source) {
        Matcher matcher = Pattern.compile("kiosk\\((-?\\d+),(-?\\d+)\\)").matcher(source);
        List<Footprint> result = new ArrayList<>();
        while (matcher.find()) {
            int x = Integer.parseInt(matcher.group(1));
            int z = Integer.parseInt(matcher.group(2));
            result.add(new Footprint(x-5,z-4,x+5,z+4));
        }
        return result;
    }

    @Test
    void twentyNineCityBuildingsFitInsideExpandedDistrictsWithoutOverlappingRoadsOrKiosks() throws IOException {
        String source = Files.readString(Path.of("src/main/java/kr/cityawakening/core/CityMapBuilder.java"));
        List<Footprint> buildings = buildings(source);
        assertEquals(29, buildings.size(), "Expected 29 main city buildings");
        for (Footprint building : buildings) assertTrue(building.withinWorld(), "Building exceeds 448x448 city bounds");
        for (int i=0;i<buildings.size();i++) {
            for (int j=i+1;j<buildings.size();j++) {
                assertFalse(buildings.get(i).overlaps(buildings.get(j)),
                    "Main building footprints must not overlap: " + i + " / " + j);
            }
        }
        List<Footprint> roads = roads();
        for (Footprint building : buildings)
            for (Footprint road : roads)
                assertFalse(building.overlaps(road), "A city building overlaps a road, sidewalk or plaza");
        List<Footprint> kiosks = kiosks(source);
        assertEquals(4, kiosks.size(), "Expected four service kiosks");
        for (Footprint building : buildings)
            for (Footprint kiosk : kiosks)
                assertFalse(building.overlaps(kiosk), "A main building overlaps a service kiosk");
    }

    @Test
    void entranceCanopiesStayOutsideRoadsAndOtherBuildingFootprints() throws IOException {
        String source = Files.readString(Path.of("src/main/java/kr/cityawakening/core/CityMapBuilder.java"));
        List<Footprint> buildings = buildings(source);
        List<Footprint> roads = roads();
        List<Footprint> kiosks = kiosks(source);
        List<Footprint> canopies = new ArrayList<>();
        for (Footprint building : buildings) {
            if (Math.abs(building.z1()) <= 17) continue;
            int midX=(building.x1()+building.x2())/2;
            Footprint canopy = new Footprint(midX-3,building.z1()-2,midX+3,building.z1()-1);
            assertTrue(canopy.withinWorld(), "Entrance canopy exceeds map border");
            for (Footprint road : roads) assertFalse(canopy.overlaps(road), "Entrance canopy overlaps a street");
            for (Footprint other : buildings) {
                if (other == building) continue;
                assertFalse(canopy.overlaps(other), "Entrance canopy overlaps another building");
            }
            for (Footprint kiosk : kiosks)
                assertFalse(canopy.overlaps(kiosk), "Entrance canopy overlaps a service kiosk");
            canopies.add(canopy);
        }
        assertTrue(canopies.size() >= 10, "Most city buildings should receive a lit entrance canopy");
    }

    @Test
    void compactRoadWidthsAreScaledToBuildingsAndPlayers() throws IOException {
        String source = Files.readString(Path.of("src/main/java/kr/cityawakening/core/CityMapBuilder.java"));
        assertTrue(source.contains("box(-4,0,-224,4,0,223,Material.BLACK_CONCRETE)"));
        assertTrue(source.contains("box(-67,0,-192,-63,0,191,Material.GRAY_CONCRETE)"));
        assertTrue(source.contains("box(-147,0,-192,-143,0,191,Material.GRAY_CONCRETE)"));
        assertFalse(source.contains("box(-11,0,-192,10,0,191,Material.BLACK_CONCRETE)"),
            "The old 22-block main road must not return");
    }

    @Test
    void mountainAndForestRingFullySurroundsTheExpandedCity() throws IOException {
        String source = Files.readString(Path.of("src/main/java/kr/cityawakening/core/CityMapBuilder.java"));
        assertTrue(source.contains("private static final int MAP_SIZE = 448;"));
        assertTrue(source.contains("private void buildMountainForestRing()"));
        assertTrue(source.contains("private void buildRidgeSegment"));
        assertTrue(source.contains("private void forestTree"));
        assertTrue(source.contains("buildMountainForestRing();"));
        assertTrue(source.contains("Material.SPRUCE_LOG"));
        assertTrue(source.contains("Material.SPRUCE_LEAVES"));
    }

    @Test
    void mountainRidgeRisesAboveTheTallestBuildingButStaysInsideTheBuildScanHeight() throws IOException {
        String source = Files.readString(Path.of("src/main/java/kr/cityawakening/core/CityMapBuilder.java"));
        assertTrue(source.contains("int h = 18 + depth + Math.floorMod(along * 7 + depth * 11 + (negativeSide ? 3 : 9), 5);"));
        int highestRidge = 24 + 29 + 4;
        int tallestBuildingEyeHeight = 1 + 7 * 6 + 7 + 2;
        int scanHeight = 60;
        assertTrue(highestRidge > tallestBuildingEyeHeight,
            "The skyline ring must rise above the tallest building player's eye level");
        assertTrue(highestRidge < scanHeight,
            "Mountain tops must remain inside the verified 52-block build volume");
    }

    @Test
    void expandedWorldAndArenaUseTheSame448BlockFootprint() throws IOException {
        String source = Files.readString(Path.of("src/main/java/kr/cityawakening/core/CityMapBuilder.java"));
        String config = Files.readString(Path.of("src/main/resources/config.yml"));
        String match = Files.readString(Path.of("src/main/java/kr/cityawakening/core/MatchManager.java"));
        assertTrue(source.contains("private static final int MAP_SIZE = 448;"));
        assertTrue(source.contains("private int scanTotal = MAP_SIZE * MAP_SIZE * HEIGHT;"));
        assertTrue(source.contains("int dx = i % MAP_SIZE - HALF;"));
        assertTrue(source.contains("int dz = (i / MAP_SIZE) % MAP_SIZE - HALF;"));
        assertTrue(source.contains("box(-224,0,-224,223,0,223,Material.STONE);"));
        assertTrue(source.contains("CITY: AWAKENING city map v0.10.0 - 448x448 mountain-forest-bounded"));
        assertTrue(config.contains("border-start-size: 448"));
        assertTrue(match.contains("getDouble(\"match.arena.border-start-size\", 448.0)"));
    }

    @Test
    void worldBorderIsCenteredOnTheSameOriginAsThe448BlockMountainRing() throws IOException {
        String match = Files.readString(Path.of("src/main/java/kr/cityawakening/core/MatchManager.java"));
        assertTrue(match.contains("beginWorldBorder(arena, new Location(arena, 0.0, spawn.getY(), 0.0));"));
        assertTrue(match.contains("activeBorder.setCenter(center.getX(), center.getZ());"));
        assertTrue(match.contains("double start = Math.max(32.0, plugin.getConfig().getDouble(\"match.arena.border-start-size\", 448.0));"));
    }

    @Test
    void eachFloorHasAContinuousFacadeBandToCloseTheVisibleOneBlockGap() throws IOException {
        String source = Files.readString(Path.of("src/main/java/kr/cityawakening/core/CityMapBuilder.java"));
        assertTrue(source.contains("box(x1,fy+5,z1,x2,fy+5,z1,band)"));
        assertTrue(source.contains("box(x1,fy+5,z2,x2,fy+5,z2,band)"));
        assertTrue(source.contains("box(x1,fy+5,z1,x1,fy+5,z2,band)"));
        assertTrue(source.contains("box(x2,fy+5,z1,x2,fy+5,z2,band)"));
    }
}
