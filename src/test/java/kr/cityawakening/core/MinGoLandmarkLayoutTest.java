package kr.cityawakening.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class MinGoLandmarkLayoutTest {
    @Test
    void mapHasTheMainMinGoInspiredLandmarksAndPlayableInteriors() throws IOException {
        String source = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/CityMapBuilder.java"));
        for (String feature : new String[] {
            "BuildingStyle.SCHOOL", "schoolFloor(", "schoolCampusDetails()",
            "hospitalFloor(", "ambulanceBay()", "BuildingStyle.CINEMA",
            "cinemaFloor(", "BuildingStyle.MANSION", "mansionFloor(",
            "mansionCompound()", "smallHouse(", "busStop("
        }) {
            assertTrue(source.contains(feature), "Missing city landmark: " + feature);
        }
        assertTrue(source.contains(
            "CITY: AWAKENING city map v0.9.0 - 384x384 mingo-inspired-urban"));
    }

    @Test
    void detachedHomesDoNotOverlapRoadsOrLeaveThe384BlockMap() throws IOException {
        String source = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/CityMapBuilder.java"));
        Pattern pattern = Pattern.compile(
            "smallHouse\\((-?\\d+),(-?\\d+),(-?\\d+),(-?\\d+),");
        Matcher matcher = pattern.matcher(source);
        int count = 0;
        while (matcher.find()) {
            int x1 = Integer.parseInt(matcher.group(1));
            int z1 = Integer.parseInt(matcher.group(2));
            int x2 = Integer.parseInt(matcher.group(3));
            int z2 = Integer.parseInt(matcher.group(4));
            assertTrue(x1 >= -192 && z1 >= -192 && x2 <= 191 && z2 <= 191);
            assertTrue(x1 < x2 && z1 < z2);
            assertFalse(overlaps(x1, z1, x2, z2, -147, -192, -141, 191));
            assertFalse(overlaps(x1, z1, x2, z2, -66, -192, -61, 191));
            assertFalse(overlaps(x1, z1, x2, z2, -11, -192, 10, 191));
            assertFalse(overlaps(x1, z1, x2, z2, 61, -192, 66, 191));
            assertFalse(overlaps(x1, z1, x2, z2, 141, -192, 147, 191));
            assertFalse(overlaps(x1, z1, x2, z2, -192, -147, 191, -141));
            assertFalse(overlaps(x1, z1, x2, z2, -192, -66, 191, -61));
            assertFalse(overlaps(x1, z1, x2, z2, -192, -11, 191, 10));
            assertFalse(overlaps(x1, z1, x2, z2, -192, 61, 191, 66));
            assertFalse(overlaps(x1, z1, x2, z2, -192, 141, 191, 147));
            count++;
        }
        assertEquals(6, count, "Expected six detached homes");
    }

    @Test
    void schoolClassroomFurnitureDoesNotBlockTheRearLeftServiceStairwell() throws IOException {
        String source = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/CityMapBuilder.java"));
        int start = source.indexOf("private void schoolFloor(");
        int end = source.indexOf("private void schoolCampusDetails()", start);
        assertTrue(start >= 0 && end > start);
        String schoolFloor = source.substring(start, end);
        assertTrue(schoolFloor.contains("stairX=x1+5"));
        assertTrue(schoolFloor.contains("box(x1+9,yy,rz,x1+12,yy,rz+1"));
        assertFalse(schoolFloor.contains("box(x1+4,yy,rz,x1+7,yy,rz+1"),
            "Classroom desks must stay clear of the service stairwell shaft");
    }

    @Test
    void busStopsAndAmbulanceBayFitInsideMapAndOutsideMainRoads() throws IOException {
        String source = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/CityMapBuilder.java"));
        Pattern pattern = Pattern.compile("busStop\\((-?\\d+),(-?\\d+)\\)");
        Matcher matcher = pattern.matcher(source);
        int count = 0;
        while (matcher.find()) {
            int x = Integer.parseInt(matcher.group(1));
            int z = Integer.parseInt(matcher.group(2));
            assertTrue(x - 4 >= -192 && x + 4 <= 191);
            assertTrue(z - 3 >= -192 && z + 3 <= 191);
            count++;
        }
        assertEquals(2, count, "Expected two bus stops");
        assertTrue(source.contains("box(-192,0,-54,-185,0,-47,Material.YELLOW_CONCRETE)"),
            "Ambulance bay should remain beside the hospital and away from cross streets");
    }

    private static boolean overlaps(int ax1, int az1, int ax2, int az2,
                                    int bx1, int bz1, int bx2, int bz2) {
        return ax1 <= bx2 && ax2 >= bx1 && az1 <= bz2 && az2 >= bz1;
    }
}
