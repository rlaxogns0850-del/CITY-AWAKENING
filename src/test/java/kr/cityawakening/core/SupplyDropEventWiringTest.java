package kr.cityawakening.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class SupplyDropEventWiringTest {
    @Test
    void supplyDropsHaveThreeDifferentRewardPools() throws IOException {
        String source = Files.readString(Path.of("src/main/java/kr/cityawakening/core/SupplyDropManager.java"));
        assertTrue(source.contains("if (roll < 40)"));
        assertTrue(source.contains("else if (roll < 85)"));
        assertTrue(source.contains("eventName = \"의료 보급\""));
        assertTrue(source.contains("eventName = \"전투 보급\""));
        assertTrue(source.contains("eventName = \"특수 전술 보급\""));
        assertTrue(source.contains("createLootSupply(\"bandage\", 4)"));
        assertTrue(source.contains("createLootSupply(\"medkit\", 2)"));
        assertTrue(source.contains("createLootSupply(\"injector\", 1)"));
        assertTrue(source.contains("createLootSupply(\"injector\", 2)"));
    }

    @Test
    void tacticalSupplyDoesNotRewardDiamonds() throws IOException {
        String source = Files.readString(Path.of("src/main/java/kr/cityawakening/core/SupplyDropManager.java"));
        assertFalse(source.contains("Material.DIAMOND"), "Supply drops are combat rewards, not a mining economy.");
    }

    @Test
    void supplyDropsAnnounceToAllPlayersAndShowTheDropLocation() throws IOException {
        String source = Files.readString(Path.of("src/main/java/kr/cityawakening/core/SupplyDropManager.java"));
        assertTrue(source.contains("player.sendTitle"));
        assertTrue(source.contains("BLOCK_BEACON_ACTIVATE"));
        assertTrue(source.contains("Particle.END_ROD"));
        assertTrue(source.contains("보급"));
    }
}
