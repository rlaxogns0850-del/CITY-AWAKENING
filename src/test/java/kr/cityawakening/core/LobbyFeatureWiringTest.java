package kr.cityawakening.core;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class LobbyFeatureWiringTest {
    @Test void dedicatedLobbyIsInitializedBeforeMatchFlowAndUsedForReturns() throws IOException {
        String plugin=Files.readString(Path.of("src/main/java/kr/cityawakening/core/CityAwakeningPlugin.java"));
        String match=Files.readString(Path.of("src/main/java/kr/cityawakening/core/MatchManager.java"));
        assertTrue(plugin.indexOf("lobbyManager.initialize()")<plugin.indexOf("new MatchManager"));
        assertTrue(plugin.contains("registerEvents(lobbyManager"));
        assertTrue(match.contains("plugin.getLobbyManager().getSpawn()"));
        assertTrue(match.contains("plugin.getLobbyManager().preparePlayer(player)"));
        assertTrue(match.contains("Location safeLobby = getLobbySpawn()"));
    }
    @Test void lobbyBuilderBuildsCloudCoverAndPersistentWorldMarker() throws IOException {
        String source=Files.readString(Path.of("src/main/java/kr/cityawakening/core/LobbyManager.java"));
        assertTrue(source.contains("CITY-LOBBY-GENERATED"));
        assertTrue(source.contains("buildClouds()"));
        assertTrue(source.contains("buildHorizon()"));
        assertTrue(source.contains("new CityVoidChunkGenerator()"));
        assertTrue(source.contains("border.setSize(280)"));
    }
    @Test void lobbyHubRebuildsTheOldGlassBoxAndAddsAnInBuildingMatchStartControl() throws IOException {
        String lobby=Files.readString(Path.of("src/main/java/kr/cityawakening/core/LobbyManager.java"));
        String config=Files.readString(Path.of("src/main/resources/config.yml"));
        assertTrue(lobby.contains("lobby hub v0.13.6 parkour-landmarks-safe-clearance"));
        assertTrue(lobby.contains("clearPreviousLobbyLayout()"));
        assertTrue(lobby.contains("buildSideWing("));
        assertTrue(lobby.contains("buildMatchStartTerminal()"));
        assertTrue(lobby.contains("openSideWingConnections()"));
        assertTrue(lobby.contains("Lobby match-start corridor is blocked"));
        assertTrue(lobby.contains("PlayerInteractEvent"));
        assertTrue(lobby.contains("startCountdown()"));
        assertTrue(lobby.contains("MATCH_START_X=9, MATCH_START_Y=101, MATCH_START_Z=36"));
        assertTrue(lobby.contains("spawn-manual"));
        assertTrue(lobby.contains("isLegacyDefaultSpawn"));
        assertTrue(lobby.contains("Older versions did not persist a manual flag"));
        assertTrue(config.contains("x: -7.5"));
        assertTrue(config.contains("z: 24.5"));
    }
}
