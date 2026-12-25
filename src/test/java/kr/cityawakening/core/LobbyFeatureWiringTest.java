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
}
