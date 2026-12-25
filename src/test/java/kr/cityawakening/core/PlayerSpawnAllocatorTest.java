package kr.cityawakening.core;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class PlayerSpawnAllocatorTest {
    @Test
    void sixteenPlayersReceiveUniqueWellSeparatedPositions() {
        List<PlayerSpawnAllocator.Point> candidates = new ArrayList<>();
        for (int x = -160; x <= 160; x += 16) {
            for (int z = -160; z <= 160; z += 16) {
                candidates.add(new PlayerSpawnAllocator.Point(x, 100, z));
            }
        }

        List<PlayerSpawnAllocator.Point> selected =
            PlayerSpawnAllocator.select(candidates, 16, 56, new Random(917));

        assertEquals(16, selected.size());
        assertEquals(16, selected.stream().distinct().count());
        for (int i = 0; i < selected.size(); i++) {
            for (int j = i + 1; j < selected.size(); j++) {
                long dx = (long) selected.get(i).x() - selected.get(j).x();
                long dz = (long) selected.get(i).z() - selected.get(j).z();
                assertTrue(dx * dx + dz * dz >= 56L * 56L,
                    "Spawn points must be separated by the configured minimum distance");
            }
        }
    }

    @Test
    void allocatorRefusesToDuplicatePositionsWhenThereIsNotEnoughSpace() {
        List<PlayerSpawnAllocator.Point> candidates = List.of(
            new PlayerSpawnAllocator.Point(0, 100, 0),
            new PlayerSpawnAllocator.Point(8, 100, 0)
        );

        assertTrue(PlayerSpawnAllocator.select(candidates, 3, 56, new Random(1)).isEmpty());
    }
    @Test
    void cooperativePartySpawnsAsACompactGroupInsteadOfBeingSpreadAcrossTheCity() {
        List<PlayerSpawnAllocator.Point> candidates = List.of(
            new PlayerSpawnAllocator.Point(0, 100, 0),
            new PlayerSpawnAllocator.Point(8, 100, 0),
            new PlayerSpawnAllocator.Point(0, 100, 8),
            new PlayerSpawnAllocator.Point(8, 100, 8),
            new PlayerSpawnAllocator.Point(120, 100, 120),
            new PlayerSpawnAllocator.Point(-120, 100, -120)
        );

        List<PlayerSpawnAllocator.Point> selected =
            PlayerSpawnAllocator.selectClustered(candidates, 4, 32, new Random(3));

        assertEquals(4, selected.size());
        PlayerSpawnAllocator.Point anchor = selected.get(0);
        for (PlayerSpawnAllocator.Point point : selected) {
            long dx = (long) point.x() - anchor.x();
            long dz = (long) point.z() - anchor.z();
            assertTrue(dx * dx + dz * dz <= 32L * 32L,
                "All expedition members must begin inside the same 32-block combat area");
        }
        for (int i = 0; i < selected.size(); i++) {
            for (int j = i + 1; j < selected.size(); j++) {
                long dx = (long) selected.get(i).x() - selected.get(j).x();
                long dz = (long) selected.get(i).z() - selected.get(j).z();
                assertTrue(dx * dx + dz * dz >= 36L,
                    "Co-op spawn points must remain distinct and safely spaced");
            }
        }
    }

    @Test
    void everyCityModeOnlyUsesPavedInnerCitySpawnSurfaces() throws Exception {
        String match = java.nio.file.Files.readString(java.nio.file.Path.of(
            "src/main/java/kr/cityawakening/core/MatchManager.java"));
        assertTrue(match.contains("cityWorld && !isCitySpawnSurface"));
        assertTrue(match.contains("Math.min(cityWorld ? 180 : 208"));
        assertTrue(match.contains("cityWorld ? 4 : 8"));
        assertTrue(match.contains("PlayerSpawnAllocator.selectClustered(candidates, requested, 32, random)"));
        assertTrue(MatchManager.isCitySpawnSurface(org.bukkit.Material.BLACK_CONCRETE));
        assertTrue(MatchManager.isCitySpawnSurface(org.bukkit.Material.GRAY_CONCRETE));
        assertFalse(MatchManager.isCitySpawnSurface(org.bukkit.Material.GRASS_BLOCK));
        assertFalse(MatchManager.isCitySpawnSurface(org.bukkit.Material.DIRT));
        assertFalse(MatchManager.isCitySpawnSurface(org.bukkit.Material.SPRUCE_LEAVES));
        assertFalse(MatchManager.isCitySpawnSurface(org.bukkit.Material.OAK_LOG));
    }
}
