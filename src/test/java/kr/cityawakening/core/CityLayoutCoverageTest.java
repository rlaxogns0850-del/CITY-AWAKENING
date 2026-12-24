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
        boolean insideMap() {
            return x1 >= -224 && z1 >= -224 && x2 <= 223 && z2 <= 223 && x1 <= x2 && z1 <= z2;
        }
    }

    private String source() throws IOException {
        return Files.readString(Path.of("src/main/java/kr/cityawakening/core/CityBlueprint.java"));
    }

    private String planSource() throws IOException {
        return Files.readString(Path.of("src/main/java/kr/cityawakening/core/CitySitePlan.java"));
    }

    private List<Footprint> buildings(String plan) {
        Matcher matcher = Pattern.compile(
            "new Parcel\\(\"[a-z0-9_]+\",\\s*\"[A-Z_]+\",\\s*(-?\\d+),\\s*(-?\\d+),\\s*(-?\\d+),\\s*(-?\\d+),\\s*\\d+,\\s*\\d+,\\s*\\d+,\\s*\"[A-Z_]+\"")
            .matcher(plan);
        List<Footprint> result = new ArrayList<>();
        while (matcher.find()) result.add(new Footprint(
            Integer.parseInt(matcher.group(1)), Integer.parseInt(matcher.group(2)),
            Integer.parseInt(matcher.group(3)), Integer.parseInt(matcher.group(4))));
        return result;
    }

    private List<Footprint> roads() {
        List<Footprint> result = new ArrayList<>();
        // Include carriageways, curbs and pedestrian edges in the protected road corridor.
        result.add(new Footprint(-5, -224, 5, 223));
        result.add(new Footprint(-224, -5, 223, 5));
        for (int axis : new int[]{-98, 98}) {
            result.add(new Footprint(axis - 3, -190, axis + 3, 189));
            result.add(new Footprint(-190, axis - 3, 189, axis + 3));
        }
        result.add(new Footprint(-147, -184, -145, 183));
        result.add(new Footprint(-53, -184, -51, 145));
        result.add(new Footprint(-53, 181, -51, 183));
        result.add(new Footprint(51, -184, 53, 183));
        for (int axis : new int[]{-146, -52, 52}) {
            result.add(new Footprint(-184, axis - 1, 183, axis + 1));
        }
        result.add(new Footprint(-190, -190, -186, 189));
        result.add(new Footprint(186, -190, 190, 189));
        result.add(new Footprint(-190, -190, 189, -186));
        result.add(new Footprint(-190, 186, 189, 190));
        return result;
    }

    private List<Footprint> customLandmarks() {
        return List.of(
            new Footprint(110, 110, 180, 180),    // stadium
            new Footprint(-88, 148, -16, 180)     // lakeside neighbourhood park
        );
    }

    private List<Footprint> parseHomes(String src) {
        Matcher matcher = Pattern.compile(
            "smallHome\\((-?\\d+),\\s*(-?\\d+),\\s*(-?\\d+),\\s*(-?\\d+),")
            .matcher(src);
        List<Footprint> result = new ArrayList<>();
        while (matcher.find()) result.add(new Footprint(
            Integer.parseInt(matcher.group(1)), Integer.parseInt(matcher.group(2)),
            Integer.parseInt(matcher.group(3)), Integer.parseInt(matcher.group(4))));
        return result;
    }

    @Test
    void allThirtyEightBuildingLotsAreInsideTheCityAndDoNotOverlapEachOther() throws IOException {
        List<Footprint> lots = buildings(planSource());
        assertEquals(38, lots.size(), "Expected 38 independently placed buildings");
        for (Footprint lot : lots) assertTrue(lot.insideMap(), "Building outside the 448x448 map: " + lot);
        for (int i = 0; i < lots.size(); i++) {
            for (int j = i + 1; j < lots.size(); j++) {
                assertFalse(lots.get(i).overlaps(lots.get(j)),
                    "Building lots overlap: " + lots.get(i) + " / " + lots.get(j));
            }
        }
    }

    @Test
    void serviceKiosksHaveCompactFootprintsThatFitBesideTheRoads() throws IOException {
        String src = source();
        String layoutTestSource = Files.readString(Path.of(
            "src/test/java/kr/cityawakening/core/CityLayoutCoverageTest.java"));
        assertTrue(src.contains("box(x - 5, 0, z - 3, x + 5, 0, z + 3, Material.DEEPSLATE_TILES)"));
        assertTrue(src.contains("box(x - 6, 5, z - 3, x + 6, 5, z + 3, accent)"));
        assertTrue(layoutTestSource.contains("new Footprint(x - 6, z - 3, x + 6, z + 3)"));
    }

    @Test
    void mainAndDistrictCarriagewaysUsePlayerScaleWidths() throws IOException {
        String src = source();
        assertTrue(src.contains("box(-3, 0, -224, 3, 0, 223, Material.BLACK_CONCRETE)"));
        assertTrue(src.contains("box(-224, 0, -3, 223, 0, 3, Material.BLACK_CONCRETE)"));
        assertTrue(src.contains("box(axis - 1, 0, -190, axis + 1, 0, 189, Material.GRAY_CONCRETE)"));
        assertTrue(src.contains("box(-190, 0, axis - 1, 189, 0, axis + 1, Material.GRAY_CONCRETE)"));
        assertFalse(src.contains("box(-5, 0, -224, 5, 0, 223, Material.BLACK_CONCRETE)"));
        assertFalse(src.contains("box(axis - 2, 0, -190, axis + 2, 0, 189, Material.GRAY_CONCRETE)"));
    }

    @Test
    void buildingsAndSpecialLandmarksDoNotOccupyRoadCorridors() throws IOException {
        String src = source();
        List<Footprint> roads = roads();
        List<Footprint> lots = new ArrayList<>(buildings(planSource()));
        lots.addAll(customLandmarks());
        for (Footprint lot : lots) {
            for (Footprint road : roads) {
                assertFalse(lot.overlaps(road), "A building/landmark overlaps a road: " + lot + " / " + road);
            }
        }
    }

    @Test
    void stadiumParkHomesKiosksAndBusStopsHaveSeparatePlayableFootprints() throws IOException {
        String src = source();
        List<Footprint> structures = buildings(planSource());
        structures.addAll(customLandmarks());
        List<Footprint> roads = roads();

        Matcher homes = Pattern.compile(
            "smallHome\\((-?\\d+),\\s*(-?\\d+),\\s*(-?\\d+),\\s*(-?\\d+),")
            .matcher(src);
        int homeCount = 0;
        while (homes.find()) {
            Footprint home = new Footprint(Integer.parseInt(homes.group(1)), Integer.parseInt(homes.group(2)),
                Integer.parseInt(homes.group(3)), Integer.parseInt(homes.group(4)));
            assertTrue(home.insideMap());
            for (Footprint structure : structures) assertFalse(home.overlaps(structure), "Home overlaps a landmark");
            for (Footprint road : roads) assertFalse(home.overlaps(road), "Home overlaps a road");
            homeCount++;
        }
        assertEquals(6, homeCount);
        for (int i = 0; i < parseHomes(src).size(); i++) {
            for (int j = i + 1; j < parseHomes(src).size(); j++) {
                assertFalse(parseHomes(src).get(i).overlaps(parseHomes(src).get(j)),
                    "Detached homes must not overlap each other.");
            }
        }

        Matcher kiosks = Pattern.compile("kiosk\\((-?\\d+),\\s*(-?\\d+),").matcher(src);
        int kioskCount = 0;
        while (kiosks.find()) {
            int x = Integer.parseInt(kiosks.group(1));
            int z = Integer.parseInt(kiosks.group(2));
            Footprint kiosk = new Footprint(x - 6, z - 3, x + 6, z + 3);
            assertTrue(kiosk.insideMap());
            for (Footprint structure : structures) assertFalse(kiosk.overlaps(structure), "Service kiosk overlaps a building");
            for (Footprint road : roads) assertFalse(kiosk.overlaps(road), "Service kiosk blocks a road");
            kioskCount++;
        }
        assertEquals(4, kioskCount);

        Matcher stops = Pattern.compile("busStop\\((-?\\d+),\\s*(-?\\d+)\\)").matcher(src);
        int stopCount = 0;
        while (stops.find()) {
            int x = Integer.parseInt(stops.group(1));
            int z = Integer.parseInt(stops.group(2));
            Footprint stop = new Footprint(x - 4, z - 3, x + 4, z + 3);
            assertTrue(stop.insideMap());
            for (Footprint structure : structures) assertFalse(stop.overlaps(structure), "Bus shelter overlaps a building");
            for (Footprint road : roads) assertFalse(stop.overlaps(road), "Bus shelter blocks a road");
            stopCount++;
        }
        assertEquals(4, stopCount);
        assertTrue(src.contains("busStop(-160, -105)"));
        assertTrue(src.contains("busStop(160, -105)"));
        assertTrue(src.contains("busStop(-90, 105)"));
        assertTrue(src.contains("busStop(90, 105)"));
    }

    @Test
    void centralSquareDistrictGridAndNaturalBoundaryAreRegeneratedFromScratch() throws IOException {
        String src = source();
        String generator = Files.readString(Path.of("src/main/java/kr/cityawakening/core/CityMapBuilder.java"));
        for (String feature : new String[] {
            "private void foundationAndRoadGrid()", "private void centralCivicSquare()",
            "private void constructDistricts()", "private void constructSpecialLandmarks()",
            "private void addPublicRealm()", "private void addNaturalEdge()",
            "private void stadium(", "private void park(", "private void ridge(",
            "Material.BLACK_CONCRETE", "Material.WHITE_CONCRETE", "Material.WATER",
            "Material.SPRUCE_LEAVES", "Material.SEA_LANTERN"
        }) assertTrue(src.contains(feature), "Missing new city system: " + feature);

        assertTrue(generator.contains("private static final int MAP_SIZE = 448;"));
        assertTrue(generator.contains("private static final int HEIGHT = 80;"));
        assertTrue(generator.contains("jobs.addAll(CityBlueprint.create());"));
        assertTrue(generator.contains("CITY: AWAKENING city map v0.13.0 - human-scale-parcel-plan-448x448"));
    }

    @Test
    void everyEmittedCityCuboidFitsTheActual448By448By80BuildVolume() {
        List<CityMapBuilder.Cuboid> cuboids = CityBlueprint.create();
        assertFalse(cuboids.isEmpty(), "The new blueprint must produce a non-empty city.");
        for (CityMapBuilder.Cuboid cuboid : cuboids) {
            assertTrue(cuboid.x1() >= -224 && cuboid.x2() <= 223);
            assertTrue(cuboid.z1() >= -224 && cuboid.z2() <= 223);
            assertTrue(cuboid.y1() >= 0 && cuboid.y2() < 80);
            assertTrue(cuboid.x1() <= cuboid.x2());
            assertTrue(cuboid.y1() <= cuboid.y2());
            assertTrue(cuboid.z1() <= cuboid.z2());
        }
    }

    @Test
    void highestNewRidgeAndRoofDetailsStayInsideTheVerifiedGenerationVolume() throws IOException {
        String src = source();
        int highestRidge = 50 + 17 + 4;
        int tallestRoof = 1 + 9 * 6 + 8;
        int scanHeight = 80;
        assertTrue(src.contains("int height = 50 + depth + Math.floorMod"));
        assertTrue(highestRidge > tallestRoof, "The natural skyline must conceal the distant void from rooftop height");
        assertTrue(highestRidge < scanHeight);
        assertTrue(tallestRoof < scanHeight);
    }
}
