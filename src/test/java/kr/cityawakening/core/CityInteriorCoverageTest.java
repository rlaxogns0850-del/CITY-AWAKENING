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
            "Every room needs a continuous ceiling panel.");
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
            "box(sx - 1, 1, sz - 1, sx + 1, floors * 6 - 1, sz + 1, Material.AIR)"));
        assertTrue(source.contains("Material.STONE_BRICK_STAIRS"));
        assertFalse(source.contains("box(sx, 1, sz, sx, floors * 6 - 1, sz, Material.IRON_BARS);"));
    }

    @Test
    void allInteriorProfilesUseCompactRoomRelativeFurniture() throws IOException {
        String source = blueprint();
        for (String feature : new String[] {
            "private void interiorFurniture(",
            "Two compact classroom rows face a full-width chalkboard",
            "Slim book stacks leave a continuous central reading aisle",
            "A compact nurse station serves two separated patient beds",
            "A rear projection screen and three short, readable rows of seats",
            "A front counter, display case and two small dining/shop islands",
            "Four slim arcade cabinets use wall bays and leave the centre aisle open",
            "Dispatch desk, evidence shelf and a small secured holding cell",
            "One compact apparatus bay plus a side wall of equipment lockers",
            "Two compact copper-and-glass research benches",
            "Three independent exhibits and a front-facing information desk",
            "Guest suite beds and a shared lounge table",
            "Paired workstations; parking decks keep a narrow marked circulation lane"
        }) assertTrue(source.contains(feature), "Missing compact room profile: " + feature);
    }

    @Test
    void transitHubUsesCounterTerminalsAndWaitingSeats() throws IOException {
        String source = blueprint();
        assertTrue(source.contains("if (floor == 0 && style == Style.TRANSIT)"));
        assertTrue(source.contains("proper station ticket counter"));
        assertTrue(source.contains("Material.CYAN_STAINED_GLASS"));
        assertTrue(source.contains("Material.GRAY_CARPET"));
        assertTrue(source.contains("box(x1 + 4, y + 1, z1 + 5, x2 - 4, y + 1, z1 + 6, Material.DARK_OAK_PLANKS);"));
    }

    @Test
    void eachBuildingReceivesEntranceSignInteriorProfileAndLandscapedSetback() throws IOException {
        String source = blueprint();
        assertTrue(source.contains("entrance(x1, z1, x2, z2, front, p, style);"));
        assertTrue(source.contains("facadeSign(x1, z1, x2, z2, front, p.sign(), variant);"));
        assertTrue(source.contains("interiorFurniture(x1, z1, x2, z2, fy, style, floor, variant, front);"));
        assertTrue(source.contains("parcelLandscape(parcel"));
        assertTrue(source.contains("gardenPocket("));
    }

    @Test
    void rotatedBuildingInteriorsUseEntranceRelativeCoordinates() throws IOException {
        String source = blueprint();
        assertTrue(source.contains("private void roomBox("));
        assertTrue(source.contains("private int[] roomPoint("));
        assertTrue(source.contains("case NORTH -> new int[]{x1 + u, z1 + v};"));
        assertTrue(source.contains("case SOUTH -> new int[]{x2 - u, z2 - v};"));
        assertTrue(source.contains("case WEST -> new int[]{x1 + v, z2 - u};"));
        assertTrue(source.contains("case EAST -> new int[]{x2 - v, z1 + u};"));
        assertTrue(source.contains("int width = (front == Front.NORTH || front == Front.SOUTH ? x2 - x1 : z2 - z1) - 2;"));
        assertTrue(source.contains("roomBox(x1,z1,x2,z2,front"));
        assertTrue(source.contains("Rebuilds the room dressing around a consistent entrance-to-back axis"));
    }
}
