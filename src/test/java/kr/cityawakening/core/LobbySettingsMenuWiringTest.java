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
        assertTrue(menu.contains("match.arena.shrink-duration-seconds"));
        assertTrue(menu.contains("match.supply-interval-seconds"));
        assertTrue(menu.contains("startCountdown()"));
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
    void supplyFrequencyUsesSavedConfigInsteadOfHardCodedInterval() throws Exception {
        String supply = java.nio.file.Files.readString(java.nio.file.Path.of(
            "src/main/java/kr/cityawakening/core/SupplyDropManager.java"));
        assertTrue(supply.contains("match.supply-interval-seconds"));
        assertFalse(supply.contains("1200L, 2400L"));
    }
}
