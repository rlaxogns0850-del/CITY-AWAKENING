package kr.cityawakening.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class CombatHudWiringTest {
    @Test
    void actionBarShowsAbilityAndBothCooldownStatesAlongsideExistingHud() throws IOException {
        String source = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/MatchManager.java"));
        assertTrue(source.contains("private void updatePlayerActionBar(Player player)"));
        assertTrue(source.contains("player.sendActionBar(actionBar)"));
        assertTrue(source.contains("NamedTextColor.LIGHT_PURPLE"));
        assertTrue(source.contains("NamedTextColor.GREEN"));
        assertTrue(source.contains("NamedTextColor.RED"));
        assertTrue(source.contains("activeCooldownRemainingSeconds(id)"));
        assertTrue(source.contains("ultimateCooldownRemainingSeconds(id)"));
        assertTrue(source.contains("updatePlayerActionBar(player)"));
        assertTrue(source.contains("DisplaySlot.SIDEBAR"));
        assertTrue(source.contains("HUD_ICON_FONT"));
        assertTrue(source.contains("Key.key(\"cityawakening\", \"hud\")"));
        assertTrue(source.contains("\\uE000"));
        assertTrue(source.contains("\\uE001"));
        assertTrue(source.contains("\\uE002"));
        assertTrue(source.contains("\\uE003"));
        String generator = Files.readString(Path.of("tools/generate_resourcepack.py"));
        assertTrue(generator.contains("def write_hud_font_resources()"));
        assertTrue(generator.contains("cityawakening:font/hud_icons.png"));
        assertTrue(source.contains("Bukkit.createBossBar"));
    }
}
