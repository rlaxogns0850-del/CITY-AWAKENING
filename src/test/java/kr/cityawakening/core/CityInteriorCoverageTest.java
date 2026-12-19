package kr.cityawakening.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class CityInteriorCoverageTest {
    @Test
    void floorsUseAContinuousCeilingWithFlushRecessedLighting() throws IOException {
        String source = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/CityMapBuilder.java"));

        assertTrue(source.contains(
            "box(x1+1,fy+5,z1+1,x2-1,fy+5,z2-1,Material.SMOOTH_QUARTZ)"),
            "Each room floor needs a continuous light ceiling panel");
        assertTrue(source.contains(
            "box(lx,fy+5,lz,lx+1,fy+5,lz+1,Material.SEA_LANTERN)"),
            "Ceiling lights must be flush with the ceiling plane");
        assertFalse(source.contains(
            "box(lx,fy+4,lz,lx,fy+4,lz,Material.SEA_LANTERN)"),
            "Old hanging lanterns below the ceiling must not return");
    }

    @Test
    void mainRoomHasNoCentralServicePillarAndUsesARearSideStairwell() throws IOException {
        String source = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/CityMapBuilder.java"));

        assertFalse(source.contains(
            "box((x1+x2)/2-1,fy+1,(z1+z2)/2-1,(x1+x2)/2+1,fy+4,(z1+z2)/2+1,Material.IRON_BLOCK)"),
            "The full-height central iron service pillar must be removed");
        assertTrue(source.contains("int stairX = x1 + 5;"));
        assertTrue(source.contains("int stairZ = z2 - 6;"));
        assertTrue(source.contains(
            "box(stairX-1,1,stairZ-1,stairX+1,floors*6-1,stairZ+1,Material.AIR)"),
            "Stair opening must be at the rear-left side, not in the center");
        assertTrue(source.contains("stairs.setFacing(BlockFace.SOUTH)"));
        assertTrue(source.contains("stairs.setHalf(Bisected.Half.BOTTOM)"));
    }

    @Test
    void officeAndControlRoomDecorDoNotBlockTheRearSideStairwell() throws IOException {
        String source = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/CityMapBuilder.java"));

        assertTrue(source.contains(
            "box(x2-9,yy,z2-5,x2-3,yy,z2-5,Material.SEA_LANTERN)"),
            "Rear accent lighting should be moved to the right of the stairwell");
        assertFalse(source.contains(
            "box(x1+4,yy,z2-5,x2-4,yy,z2-5,Material.SEA_LANTERN)"),
            "Office lighting must not cross the side stair opening");
        assertFalse(source.contains(
            "box(x1+3,yy,z2-5,x2-3,yy,z2-5,Material.SEA_LANTERN)"),
            "Control-room lighting must not cross the side stair opening");
    }

    @Test
    void transitHubUsesOneReceptionDeskAndWaitingSeats() throws IOException {
        String source = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/CityMapBuilder.java"));

        assertTrue(source.contains("int deskX1=x1+13, deskX2=x2-8, deskZ=z1+8;"));
        assertTrue(source.contains("Material.SMOOTH_QUARTZ"),
            "Reception counter should have a clean stone top");
        assertTrue(source.contains("Material.CYAN_STAINED_GLASS"),
            "Reception terminals should have cyan display panels");
        assertTrue(source.contains("Material.GRAY_CARPET"),
            "Waiting benches should have visible seat pads");
    }
}
