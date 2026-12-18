package kr.cityawakening.core;

import be.seeseemelk.mockbukkit.MockBukkit;
import be.seeseemelk.mockbukkit.ServerMock;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.io.File;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Simulates server population and team assignment through the Bukkit API. */
class MockBukkitPlayerSimulationTest {
    private ServerMock server;
    private CityAwakeningPlugin plugin;

    @BeforeEach
    void setUp() throws Exception {
        server = MockBukkit.mock();
        File pluginJar = new File("build/libs/CITY-AWAKENING-0.9.8.jar");
        assertTrue(pluginJar.isFile(), "The Gradle plugin JAR must exist before MockBukkit loads it");
        Plugin loaded = MockBukkit.loadJar(pluginJar);
        assertInstanceOf(CityAwakeningPlugin.class, loaded);
        plugin = (CityAwakeningPlugin) loaded;
    }

    @AfterEach
    void tearDown() {
        if (MockBukkit.isMocked()) {
            try {
                MockBukkit.unmock();
            } catch (Throwable failure) {
                System.err.println("CITY: AWAKENING MockBukkit teardown failure:");
                failure.printStackTrace(System.err);
                throw failure;
            }
        }
    }

    @Test
    void pluginBootsAndRegistersAllFiftyAbilities() {
        assertNotNull(plugin.getMatchManager());
        assertEquals(MatchState.LOBBY, plugin.getMatchManager().getState());
        assertEquals(50, plugin.getAbilityManager().abilityCount());
    }

    @Test
    void countdownRejectsTooFewAndTooManyPlayersButAcceptsTwoThroughSixteen() {
        server.addPlayer("SimPlayer01");
        assertEquals(1, server.getOnlinePlayers().size());
        assertFalse(plugin.getMatchManager().startCountdown(),
            "A single connected player must not start the match");

        server.addPlayer("SimPlayer02");
        assertTrue(plugin.getMatchManager().startCountdown(),
            "Two connected players must be sufficient");
        assertEquals(MatchState.COUNTDOWN, plugin.getMatchManager().getState());
        plugin.getMatchManager().cancelCountdown();

        for (int i = 3; i <= 16; i++) server.addPlayer(String.format("SimPlayer%02d", i));
        assertEquals(16, server.getOnlinePlayers().size());
        assertTrue(plugin.getMatchManager().startCountdown(),
            "The configured maximum of sixteen must be accepted");
        plugin.getMatchManager().cancelCountdown();

        server.addPlayer("SimPlayer17");
        assertEquals(17, server.getOnlinePlayers().size());
        assertFalse(plugin.getMatchManager().startCountdown(),
            "Seventeen connected players must exceed the configured maximum");
    }

    @Test
    void teamManagerProducesBalancedAssignmentsForEverySupportedPlayerCount() {
        List<Player> players = new ArrayList<>();
        for (int i = 1; i <= 16; i++)
            players.add(server.addPlayer(String.format("TeamPlayer%02d", i)));

        for (int count = 2; count <= 16; count++) {
            List<Player> matchPlayers = players.subList(0, count);
            plugin.getTeamManager().assignBalanced(matchPlayers);

            long red = matchPlayers.stream()
                .filter(player -> plugin.getTeamManager().getTeam(player.getUniqueId()) == MatchTeam.RED).count();
            long blue = matchPlayers.stream()
                .filter(player -> plugin.getTeamManager().getTeam(player.getUniqueId()) == MatchTeam.BLUE).count();

            assertEquals(count, red + blue, "Every participant must receive exactly one team, count=" + count);
            assertTrue(Math.abs(red - blue) <= 1,
                "RED and BLUE team sizes must differ by at most one, count=" + count);
        }
    }
}
