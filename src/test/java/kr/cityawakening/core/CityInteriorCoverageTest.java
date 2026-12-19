package kr.cityawakening.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class CityInteriorCoverageTest {
    private String blueprint() throws IOException {
        return Files.readString(Path.of("src/main/java/kr/cityawakening/core/CityBlueprint.java"));
    }

    @Test
    void everyBuildingFloorUsesContinuousCeilingsAndFlushRecessedLighting() throws IOException {
        String source = blueprint();
        assertTrue(source.contains(
            "box(x1 + 1, fy + 5, z1 + 1, x2 - 1, fy + 5, z2 - 1, Material.SMOOTH_QUARTZ)"),
            "Every room floor needs a continuous ceiling panel.");
        assertTrue(source.contains(
            "box(lx, fy + 5, lz, lx + 1, fy + 5, lz + 1, Material.SEA_LANTERN)"),
            "Ceiling lights must be flush with the ceiling plane.");
        assertTrue(source.contains("Bright interior ceiling and recessed light strips"));
    }

    @Test
    void newBuildingsHaveRearSideStairwellsAndAThreeBlockOpenShaft() throws IOException {
        String source = blueprint();
        assertTrue(source.contains("int sx = x1 + 5;"));
        assertTrue(source.contains("int sz = z2 - 5;"));
        assertTrue(source.contains(
            "box(sx - 1, 1, sz - 1, sx + 1, floors * 6 - 1, sz + 1, Material.AIR)"),
            "Stair opening must be at the rear side, not in the centre of the room.");
        assertTrue(source.contains("Material.STONE_BRICK_STAIRS"));
        assertTrue(source.contains("box(sx + 1, 1, sz - 1, sx + 1, floors * 6 - 1, sz + 1, Material.IRON_BARS);"));
        assertFalse(source.contains("box(sx, 1, sz, sx, floors * 6 - 1, sz, Material.IRON_BARS);"),
            "The stair centre line must stay open for movement.");
    }

    @Test
    void officeAndControlInteriorsKeepFurnitureAwayFromTheRearStairwell() throws IOException {
        String source = blueprint();
        assertTrue(source.contains("private void interiorFurniture("));
        assertTrue(source.contains("int midX = (x1 + x2) / 2;"));
        assertTrue(source.contains("int midZ = (z1 + z2) / 2;"));
        assertTrue(source.contains("box(x1 + 8, y + 1, z2 - 10, x1 + 13, y + 1, z2 - 8, Material.DARK_OAK_PLANKS);"));
        assertTrue(source.contains("int sx = x1 + 5;"));
        assertFalse(source.contains("int stairX = x1 + 5;"),
            "The legacy map stairwell code must not remain in the new blueprint.");
    }

    @Test
    void transitHubUsesTicketCounterTerminalsAndWaitingSeats() throws IOException {
        String source = blueprint();
        assertTrue(source.contains("if (floor == 0 && style == Style.TRANSIT)"));
        assertTrue(source.contains("proper station ticket counter"));
        assertTrue(source.contains("Material.CYAN_STAINED_GLASS"));
        assertTrue(source.contains("Material.GRAY_CARPET"));
        assertTrue(source.contains("box(x1 + 5, y + 1, z1 + 7, x2 - 5, y + 1, z1 + 8, Material.DARK_OAK_PLANKS);"));
    }

    @Test
    void landmarkInteriorsAreFurnishedForTheirActualPurpose() throws IOException {
        String source = blueprint();
        for (String feature : new String[] {
            "case SCHOOL ->", "Classroom rows, teacher's desk and a full-width chalkboard",
            "case LIBRARY ->", "Tall book stacks leave a clear central reading aisle",
            "case HOSPITAL ->", "Nurse station and separated patient beds",
            "case CINEMA ->", "Projection screen and multiple rows of red theatre seats",
            "case RESTAURANT, MARKET ->", "Counter, food display cases and small dining tables",
            "case ARCADE ->", "Arcade cabinets with alternating bright screens",
            "case POLICE ->", "Dispatch desk, evidence shelves and a guarded holding bay",
            "case FIRE_STATION ->", "Equipment lockers and a wide apparatus bay",
            "case LAB ->", "Lab benches with copper equipment and glass sample cabinets",
            "case MUSEUM, CIVIC ->", "Display pedestals, sculpture plinths and a central information desk",
            "case HOTEL, MANSION ->", "Guest suites and lounge seating"
        }) {
            assertTrue(source.contains(feature), "Missing purpose-built interior: " + feature);
        }
    }

    @Test
    void eachBuildingReceivesAnEntranceSignAndIndividualInteriorProfile() throws IOException {
        String source = blueprint();
        assertTrue(source.contains("entrance(x1, z1, x2, z2, front, p, style);"));
        assertTrue(source.contains("facadeSign(x1, z1, x2, z2, front, p.sign(), variant);"));
        assertTrue(source.contains("interiorFurniture(x1, z1, x2, z2, fy, style, floor, variant);"));
        assertTrue(source.contains("balcony("));
        assertTrue(source.contains("rooftopPlanters("));
    }
}
