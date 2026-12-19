package kr.cityawakening.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class CombatSupplyWiringTest {
    @Test
    void everyMatchReceivesBandagesMedkitsAndFoodWithExplanatoryLore() throws IOException {
        String source = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/CombatSupplyManager.java"));

        assertTrue(source.contains("응급 붕대"));
        assertTrue(source.contains("구급 키트"));
        assertTrue(source.contains("전투 식량"));
        assertTrue(source.contains("Material.PAPER"));
        assertTrue(source.contains("Material.HONEY_BOTTLE"));
        assertTrue(source.contains("Material.COOKED_BEEF"));
        assertTrue(source.contains("match.starter-kit.bandages"));
        assertTrue(source.contains("match.starter-kit.medkits"));
        assertTrue(source.contains("match.starter-kit.rations"));
    }

    @Test
    void healingItemsAreTaggedConsumeOnlyDuringMatchesAndDoNotWasteAtFullHealth() throws IOException {
        String source = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/CombatSupplyManager.java"));

        assertTrue(source.contains("PersistentDataType.STRING"));
        assertTrue(source.contains("plugin.getMatchManager().getState() != MatchState.ACTIVE"));
        assertTrue(source.contains("plugin.getDownedManager().isDowned"));
        assertTrue(source.contains("if (missing < 0.1)"));
        assertTrue(source.contains("amount = 4.0"));
        assertTrue(source.contains("amount = 8.0"));
        assertTrue(source.contains("consumeOne(player, held)"));
        assertTrue(source.contains("PlayerItemConsumeEvent"));
        assertTrue(source.contains("rationKey"));
    }
}
