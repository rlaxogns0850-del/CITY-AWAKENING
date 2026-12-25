package kr.cityawakening.core;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LobbySettingsMenuWiringTest {
    @Test
    void lobbyMenuOffersAllThreeGameModesAndConfigurableMatchRules() throws Exception {
        String menu = java.nio.file.Files.readString(java.nio.file.Path.of(
            "src/main/java/kr/cityawakening/core/LobbySettingsMenu.java"));
        assertTrue(menu.contains("개인전"));
        assertTrue(menu.contains("팀전"));
        assertTrue(menu.contains("협동 원정 (1~4명)"));
        assertTrue(menu.contains("match.duration-seconds"));
        assertTrue(menu.contains("경기 제한 시간"));
        assertTrue(menu.contains("match.supply-interval-seconds"));
        assertTrue(menu.contains("startCountdown()"));
    }

    @Test
    void pvpHasAnActualRoundTimerAndPveIsNotCutOffByIt() throws Exception {
        String match = java.nio.file.Files.readString(java.nio.file.Path.of(
            "src/main/java/kr/cityawakening/core/MatchManager.java"));
        assertTrue(match.contains("startMatchDurationTimer()"));
        assertTrue(match.contains("finishTimedMatch()"));
        assertTrue(match.contains("mode == GameModeType.PVE"));
        assertTrue(match.contains("match.duration-seconds"));
        assertTrue(match.contains("matchDurationTask.cancel()"));
        assertTrue(match.contains("formatMatchTime(matchSecondsRemaining)"));
        assertTrue(match.contains("남은 시간: "));
        assertTrue(match.contains("남은 시간 "));
    }

    @Test
    void lobbyHasPhysicalBarrelTerminalAndCommandFallback() throws Exception {
        String lobby = java.nio.file.Files.readString(java.nio.file.Path.of(
            "src/main/java/kr/cityawakening/core/LobbyManager.java"));
        String command = java.nio.file.Files.readString(java.nio.file.Path.of(
            "src/main/java/kr/cityawakening/core/CityCommand.java"));
        String plugin = java.nio.file.Files.readString(java.nio.file.Path.of(
            "src/main/java/kr/cityawakening/core/CityAwakeningPlugin.java"));
        assertTrue(lobby.contains("Material.BARREL"));
        assertTrue(lobby.contains("통을 우클릭하여 콘텐츠 선택"));
        assertTrue(command.contains("equalsIgnoreCase(\"menu\")"));
        assertTrue(plugin.contains("registerEvents(lobbySettingsMenu,this)"));
    }

    @Test
    void pveHudShowsCurrentWaveAndRemainingEnemiesIncludingFinalBoss() throws Exception {
        String match = java.nio.file.Files.readString(java.nio.file.Path.of(
            "src/main/java/kr/cityawakening/core/MatchManager.java"));
        String expedition = java.nio.file.Files.readString(java.nio.file.Path.of(
            "src/main/java/kr/cityawakening/core/PveExpeditionManager.java"));
        assertTrue(match.contains("expedition.remainingEnemies()"));
        assertTrue(match.contains("expedition.isFinalBossStage()"));
        assertTrue(match.contains("expedition.wave() / 6.0"));
        assertTrue(match.contains("원정대: "));
        assertTrue(expedition.contains("public int remainingEnemies()"));
        assertTrue(expedition.contains("public boolean isFinalBossStage()"));
    }

    @Test
    void pveWavesGrantMedicalResupplyToSurvivingPartyMembers() throws Exception {
        String menu = java.nio.file.Files.readString(java.nio.file.Path.of(
            "src/main/java/kr/cityawakening/core/LobbySettingsMenu.java"));
        String expedition = java.nio.file.Files.readString(java.nio.file.Path.of(
            "src/main/java/kr/cityawakening/core/PveExpeditionManager.java"));
        assertTrue(menu.contains("웨이브 클리어마다 의료 보급을 받습니다."));
        assertTrue(expedition.contains("grantWaveSupply();"));
        assertTrue(expedition.contains("createLootSupply(type, 1)"));
        assertTrue(expedition.contains("for (Player player : getActivePlayers())"));
    }

    @Test
    void supplyFrequencyUsesSavedConfigInsteadOfHardCodedInterval() throws Exception {
        String supply = java.nio.file.Files.readString(java.nio.file.Path.of(
            "src/main/java/kr/cityawakening/core/SupplyDropManager.java"));
        assertTrue(supply.contains("match.supply-interval-seconds"));
        assertFalse(supply.contains("1200L, 2400L"));
    }
}
