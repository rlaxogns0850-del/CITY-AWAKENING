package kr.cityawakening.core;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class TitleAchievementWiringTest {
    @Test
    void titleCollectionContainsPveAndPvpAchievements() throws IOException {
        String source = Files.readString(Path.of("src/main/java/kr/cityawakening/core/TitleManager.java"));
        for (String id : new String[] {
            "pve_first_clear", "pve_wave5", "pve_boss", "pve_veteran", "pve_legend",
            "pve_hunter", "pve_solo_clear", "pve_duo_clear", "pve_trio_clear", "pve_quad_clear", "pvp_first_win", "pvp_slayer", "champion"
        }) assertTrue(source.contains("\"" + id + "\""), "Missing title: " + id);
        assertTrue(source.contains("TITLE_ORDER = List.of("));
        assertTrue(source.contains("else if (partySize == 4) unlock(player, \"pve_quad_clear\")"));
        assertTrue(source.contains("TITLE_SLOTS = {10, 12, 14, 16, 19, 21, 23, 25, 28, 30, 32, 34, 37, 39, 41}"));
        assertTrue(source.contains("Bukkit.createInventory(holder, 54"));
    }

    @Test
    void pveMilestonesAreConnectedToRealMatchEvents() throws IOException {
        String pve = Files.readString(Path.of("src/main/java/kr/cityawakening/core/PveExpeditionManager.java"));
        String match = Files.readString(Path.of("src/main/java/kr/cityawakening/core/MatchManager.java"));
        assertTrue(pve.contains("recordPveKill(killer)"));
        assertTrue(pve.contains("recordPveBossKill(player)"));
        assertTrue(pve.contains("recordPveWaveFive(player)"));
        assertTrue(match.contains("recordPveVictory(player, winningPartySize)"));
    }

    @Test
    void pvpMilestonesAreConnectedToKillsAndWins() throws IOException {
        String match = Files.readString(Path.of("src/main/java/kr/cityawakening/core/MatchManager.java"));
        assertTrue(match.contains("recordPvpKill(creditedPlayer)"));
        assertTrue(match.contains("recordPvpWin(winnerPlayer)"));
    }
}
