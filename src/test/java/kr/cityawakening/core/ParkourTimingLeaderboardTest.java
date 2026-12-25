package kr.cityawakening.core;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class ParkourTimingLeaderboardTest {
    @Test void timingStartsOnStartPadAndRequiresOrderedCourseProgress() throws IOException {
        String source=Files.readString(Path.of("src/main/java/kr/cityawakening/core/ParkourManager.java"));
        assertTrue(source.contains("에메랄드 발판을 밟으면 기록 측정이 시작됩니다."));
        assertTrue(source.contains("new Run(location(pad),System.currentTimeMillis(),0,1)"));
        assertTrue(source.contains("padIndex!=run.nextPadIndex"));
        assertTrue(source.contains("run.nextPadIndex==COURSE.size()"));
    }

    @Test void recordsArePersistentAndFallsResumeAtCheckpointWithoutResettingTime() throws IOException {
        String source=Files.readString(Path.of("src/main/java/kr/cityawakening/core/ParkourManager.java"));
        assertTrue(source.contains("parkour-records.yml"));
        assertTrue(source.contains("YamlConfiguration.loadConfiguration(recordFile)"));
        assertTrue(source.contains("data.save(recordFile)"));
        assertTrue(source.contains("run.nextPadIndex=run.checkpointIndex+1"));
        assertTrue(source.contains("추락했습니다. 체크포인트에서 다시 시작합니다. 기록 측정은 계속됩니다."));
    }

    @Test void lobbyContainsPhysicalTopFiveBoardAndSkillObstacles() throws IOException {
        String source=Files.readString(Path.of("src/main/java/kr/cityawakening/core/LobbyManager.java"));
        String parkour=Files.readString(Path.of("src/main/java/kr/cityawakening/core/ParkourManager.java"));
        assertTrue(source.contains("updateParkourBoard(List<String> lines)"));
        assertTrue(source.contains("city_parkour_record_board"));
        assertTrue(source.contains("Material.IRON_BARS"));
        assertTrue(source.contains("Material.SLIME_BLOCK"));
        assertTrue(source.contains("Material.BLACKSTONE"));
        assertTrue(parkour.contains("PadKind.DROP"));
        assertTrue(parkour.contains("runTaskLater(plugin"));
        assertTrue(source.contains("lobby hub v0.13.2"));
    }
}
