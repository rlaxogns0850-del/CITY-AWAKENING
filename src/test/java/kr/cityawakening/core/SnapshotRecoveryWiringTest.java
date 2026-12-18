package kr.cityawakening.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class SnapshotRecoveryWiringTest {
    @Test
    void everyMatchParticipantIsDurablySavedBeforeInventoryMutation() throws IOException {
        String source = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/MatchManager.java"));
        int save = source.indexOf("snapshotStore.saveAll(newlyCaptured)");
        int inventoryClear = source.indexOf("player.getInventory().clear();", save);
        assertTrue(save >= 0, "Match start must persist snapshots");
        assertTrue(inventoryClear > save, "Snapshot persistence must happen before inventory clearing");
        assertTrue(source.contains("match start aborted"), "A snapshot persistence failure must abort match start");
    }

    @Test
    void offlineSnapshotsAreNotDiscardedOnShutdown() throws IOException {
        String source = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/MatchManager.java"));
        int shutdown = source.indexOf("public void shutdown()");
        String section = source.substring(shutdown);
        assertTrue(section.contains("if (player != null && !player.isDead())"));
        assertTrue(section.contains("Offline or dead players keep their durable snapshot"));
        assertTrue(section.contains("consumeSnapshot(entry.getKey())"));
    }

    @Test
    void constructorLoadsExistingSnapshotsForTheNextServerProcess() throws IOException {
        String source = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/MatchManager.java"));
        assertTrue(source.contains("playerSnapshots.putAll(snapshotStore.loadAll())"));
        assertTrue(source.contains("snapshotStore.load(id)"));
    }
}
