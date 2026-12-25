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

    private String activeInteriorMethod() throws IOException {
        String source = blueprint();
        int start = source.indexOf("    private void interiorFurniture(");
        int end = source.indexOf("    private void balcony(", start);
        assertTrue(start >= 0 && end > start, "Active interior method boundaries must exist.");
        return source.substring(start, end);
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
    void activeInteriorProfilesUseCompactEntranceRelativeFurnitureForEveryBuildingType() throws IOException {
        String active = activeInteriorMethod();
        for (String profile : new String[] {
            "case SCHOOL ->", "case LIBRARY ->", "case HOSPITAL ->", "case CINEMA ->",
            "case MARKET ->", "case RESTAURANT ->", "case ARCADE ->", "case POLICE ->",
            "case FIRE_STATION ->", "case LAB ->", "case MUSEUM ->", "case CIVIC ->",
            "case HOTEL ->", "case MANSION ->", "case OFFICE ->", "case PARKING ->",
            "case RESIDENTIAL ->", "case TRANSIT ->"
        }) assertTrue(active.contains(profile), "Missing active room profile: " + profile);
        assertTrue(active.contains("roomBox(x1,z1,x2,z2,front"));
        assertFalse(active.contains("interiorFurnitureLegacy"), "Obsolete unrotated interiors must not remain.");
        assertFalse(active.contains("box("), "All active room furnishings must use the entrance-relative transform.");
    }

    @Test
    void transitHubHasTicketCounterTerminalsAndWaitingSeatsInActiveMethod() throws IOException {
        String active = activeInteriorMethod();
        assertTrue(active.contains("case TRANSIT -> {"));
        assertTrue(active.contains("A ticket counter, three terminals and two separated waiting benches."));
        assertTrue(active.contains("for (int terminal : new int[]{mid-4,mid,mid+4})"));
        assertTrue(active.contains("Material.CYAN_CONCRETE"));
        assertTrue(active.contains("Material.GRAY_CARPET"));
    }

    @Test
    void rotatedFireStationEquipmentUsesTheSameEntranceRelativeTransform() throws IOException {
        String active = activeInteriorMethod();
        assertTrue(active.contains("case FIRE_STATION -> {"));
        assertTrue(active.contains("for(int i=0;i<3;i++) roomBox"));
        assertTrue(active.contains("2+i*2,depth-7,3+i*2,depth-7"));
    }


    @Test
    void residentialAndCommercialBuildingsHaveDistinctFurnishedRoomProfiles() throws IOException {
        String active = activeInteriorMethod();
        assertTrue(active.contains("case RESIDENTIAL ->"));
        assertTrue(active.contains("case MARKET ->"));
        assertTrue(active.contains("case RESTAURANT ->"));
        assertTrue(active.contains("case MANSION ->"));
        assertTrue(active.contains("Material.WHITE_WOOL"));
        assertTrue(active.contains("Material.BOOKSHELF"));
        assertTrue(active.contains("Material.ORANGE_STAINED_GLASS"));
        assertTrue(active.contains("Material.MAGMA_BLOCK"));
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
