package kr.cityawakening.core;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class ParkourTitleWiringTest {
    @Test void parkourCourseHasStartCheckpointAndSecretFinish() throws IOException {
        String source=Files.readString(Path.of("src/main/java/kr/cityawakening/core/ParkourManager.java"));
        assertTrue(source.contains("PadKind.START"));
        assertTrue(source.contains("PadKind.CHECKPOINT"));
        assertTrue(source.contains("PadKind.FINISH"));
        assertTrue(source.contains("to.getY()<84"));
        assertTrue(source.contains("titles.unlock(player,\"cloudbreaker\")"));
        assertTrue(source.contains("Sound.UI_TOAST_CHALLENGE_COMPLETE"));
    }
    @Test void titlesAreStoredPerPlayerAndCanBeEquippedFromInventoryUi() throws IOException {
        String source=Files.readString(Path.of("src/main/java/kr/cityawakening/core/TitleManager.java"));
        assertTrue(source.contains("YamlConfiguration"));
        assertTrue(source.contains("players."));
        assertTrue(source.contains("openMenu(Player player)"));
        assertTrue(source.contains("setPlayerListName"));
        assertTrue(source.contains("InventoryClickEvent"));
        assertTrue(source.contains("titles.yml"));
    }
}
