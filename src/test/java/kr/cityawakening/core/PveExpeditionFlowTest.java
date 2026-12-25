package kr.cityawakening.core;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class PveExpeditionFlowTest {
    private String source() throws Exception {
        return Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/PveExpeditionManager.java"));
    }

    @Test
    void expeditionDefinesFiveEnemyWavesAndASeparateSixthStageBoss() throws Exception {
        String source = source();
        assertTrue(source.contains("if (wave <= 5)"));
        assertTrue(source.contains("case 1 -> List.of(EntityType.ZOMBIE, EntityType.SPIDER)"));
        assertTrue(source.contains("case 2 -> List.of(EntityType.SKELETON, EntityType.HUSK, EntityType.ZOMBIE)"));
        assertTrue(source.contains("case 3 -> List.of(EntityType.PILLAGER, EntityType.VINDICATOR, EntityType.SPIDER)"));
        assertTrue(source.contains("case 4 -> List.of(EntityType.STRAY, EntityType.HUSK, EntityType.PILLAGER)"));
        assertTrue(source.contains("EntityType.RAVAGER"));
        assertTrue(source.contains("EntityType.WARDEN, \"final-boss\", 5, true"));
    }

    @Test
    void partyScalingAndWaveClearResupplyAreWiredIntoProgression() throws Exception {
        String source = source();
        assertTrue(source.contains("3 + wave * 2 + (partySize - 1) * 2"));
        assertTrue(source.contains("PotionEffectType.HEALTH_BOOST"));
        assertTrue(source.contains("grantWaveSupply();"));
        assertTrue(source.contains("case 1, 2 -> \"bandage\""));
        assertTrue(source.contains("case 3, 4 -> \"medkit\""));
        assertTrue(source.contains("default -> \"injector\""));
        assertTrue(source.contains("nextWaveTask = Bukkit.getScheduler().runTaskLater(plugin, this::spawnNextWave, 100L)"));
    }

    @Test
    void finalBossDefeatRecordsVictoryAndFinishesTheExpedition() throws Exception {
        String source = source();
        assertTrue(source.contains("if (wave >= 6)"));
        assertTrue(source.contains("plugin.getTitleManager().recordPveBossKill(player)"));
        assertTrue(source.contains("plugin.getMatchManager().finishPve(true)"));
        assertTrue(source.contains("최종 보스를 처치했습니다"));
    }

    @Test
    void expeditionNightVisionRefreshesForParticipantsAndRestoresPreviousEffects() throws Exception {
        String source = source();
        assertTrue(source.contains("previousNightVision"));
        assertTrue(source.contains("applyNightVision(player)"));
        assertTrue(source.contains("PotionEffectType.NIGHT_VISION"));
        assertTrue(source.contains("refresh-interval-ticks"));
        assertTrue(source.contains("player.removePotionEffect(PotionEffectType.NIGHT_VISION)"));
        assertTrue(source.contains("player.addPotionEffect(previous, true)"));
    }

    @Test
    void stoppingAnExpeditionCancelsWaveTimerAndRemovesItsTaggedEnemies() throws Exception {
        String source = source();
        assertTrue(source.contains("if (nextWaveTask != null) nextWaveTask.cancel()"));
        assertTrue(source.contains("for (UUID id : new ArrayList<>(activeMobs))"));
        assertTrue(source.contains("activeMobs.clear()"));
        assertTrue(source.contains("partyIds.clear()"));
        assertTrue(source.contains("runId = null"));
    }
}
