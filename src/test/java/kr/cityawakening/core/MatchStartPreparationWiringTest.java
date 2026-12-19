package kr.cityawakening.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class MatchStartPreparationWiringTest {
    @Test
    void matchFlowOffersClassSelectionBeforeWeaponDraft() throws IOException {
        String source = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/MatchManager.java"));

        int classSelection = source.indexOf("plugin.getPlayerClassManager().startSelection");
        int weaponDraft = source.indexOf("plugin.getAbilityManager().startDraft");
        assertTrue(classSelection >= 0);
        assertTrue(weaponDraft > classSelection,
            "Class selection must happen before the 3-choice weapon draft");
    }

    @Test
    void matchStartEquipsClassArmorAndStarterSuppliesAfterSnapshotSave() throws IOException {
        String source = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/MatchManager.java"));

        int snapshotSave = source.indexOf("snapshotStore.saveAll(newlyCaptured)");
        int armorGive = source.indexOf("plugin.getPlayerClassManager().equip(player)");
        int supplyGive = source.indexOf("plugin.getCombatSupplyManager().giveStarterKit(player)");
        int inventoryClear = source.indexOf("player.getInventory().clear();");
        assertTrue(snapshotSave >= 0);
        assertTrue(inventoryClear > snapshotSave);
        assertTrue(armorGive > inventoryClear);
        assertTrue(supplyGive > armorGive);
    }

    @Test
    void startSpawnsAreScannedForAThreeByThreeClearLandingAndAssignedIndividually() throws IOException {
        String source = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/MatchManager.java"));

        assertTrue(source.contains("findSafeSpawnPoints(arena, players.size())"));
        assertTrue(source.contains("hasSafeThreeByThreeLanding"));
        assertTrue(source.contains("!feet.isPassable() || !head.isPassable()"));
        assertTrue(source.contains("startPoints.get(index)"));
        assertFalse(source.contains("Math.cos(angle) * 10"));
        assertTrue(source.contains("match.spawn.minimum-distance"));
    }
}
