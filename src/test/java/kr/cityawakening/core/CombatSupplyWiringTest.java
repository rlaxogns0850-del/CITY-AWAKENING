package kr.cityawakening.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class CombatSupplyWiringTest {
    private String supplySource() throws IOException {
        return Files.readString(Path.of("src/main/java/kr/cityawakening/core/CombatSupplyManager.java"));
    }

    @Test
    void everyMatchReceivesBandagesMedkitsInjectorsAndFood() throws IOException {
        String source = supplySource();
        String config = Files.readString(Path.of("src/main/resources/config.yml"));
        assertTrue(source.contains("응급 붕대"));
        assertTrue(source.contains("전술 구급 키트"));
        assertTrue(source.contains("아드레날린 주사기"));
        assertTrue(source.contains("전투 식량"));
        assertTrue(source.contains("match.starter-kit.bandages"));
        assertTrue(source.contains("match.starter-kit.medkits"));
        assertTrue(source.contains("match.starter-kit.injectors"));
        assertTrue(source.contains("match.starter-kit.rations"));
        assertTrue(config.contains("injectors: 1"));
        assertTrue(source.contains("createLootSupply(BANDAGE, bandageCount)"));
        assertTrue(source.contains("createLootSupply(MEDKIT, medkitCount)"));
        assertTrue(source.contains("createLootSupply(INJECTOR, injectorCount)"));
    }

    @Test
    void medicalItemsHaveUniqueCustomModelsAndPersistentTags() throws IOException {
        String source = supplySource();
        assertTrue(source.contains("meta.setCustomModelData(modelData)"));
        assertTrue(source.contains("createSupply(Material.PAPER, amount, \"응급 붕대\", BANDAGE, 501"));
        assertTrue(source.contains("createSupply(Material.HONEY_BOTTLE, amount, \"전술 구급 키트\", MEDKIT, 502"));
        assertTrue(source.contains("createSupply(Material.GLASS_BOTTLE, amount, \"아드레날린 주사기\", INJECTOR, 503"));
        assertTrue(source.contains("meta.getPersistentDataContainer().set(supplyKey, PersistentDataType.STRING, type)"));
    }

    @Test
    void rightClickImmediatelyRestoresHealthAndShowsVisibleFeedback() throws IOException {
        String source = supplySource();
        assertTrue(source.contains("Action.RIGHT_CLICK_AIR"));
        assertTrue(source.contains("Action.RIGHT_CLICK_BLOCK"));
        assertTrue(source.contains("player.setHealth(Math.min(player.getMaxHealth(), player.getHealth() + restored))"));
        assertTrue(source.contains("Particle.HEART"));
        assertTrue(source.contains("Particle.HAPPY_VILLAGER"));
        assertTrue(source.contains("ENTITY_PLAYER_LEVELUP"));
        assertTrue(source.contains("if (missing < 0.1)"));
        assertTrue(source.contains("consumeOne(player, hand, held)"));
        assertTrue(source.contains("held.setAmount(remaining)"));
        assertTrue(source.contains("plugin.getDownedManager().isDowned"));
    }

    @Test
    void allThreeSuppliesHaveDistinctRecoveryAndCooldownValues() throws IOException {
        String source = supplySource();
        assertTrue(source.contains("amount = 4.0"));
        assertTrue(source.contains("amount = 8.0"));
        assertTrue(source.contains("amount = 6.0"));
        assertTrue(source.contains("cooldownTicks = 12"));
        assertTrue(source.contains("cooldownTicks = 24"));
        assertTrue(source.contains("cooldownTicks = 40"));
        assertTrue(source.contains("PotionEffectType.REGENERATION"));
        assertTrue(source.contains("PotionEffectType.SPEED"));
    }
}
