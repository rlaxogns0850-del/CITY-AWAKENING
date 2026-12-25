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
    @Test void physicalCourseHasOneStartCheckpointFinishAndReachableJumpSpacing() {
        var pads=ParkourManager.coursePads();
        assertEquals(18,pads.size());
        assertEquals(1,pads.stream().filter(p->p.kind()==ParkourManager.PadKind.START).count());
        assertEquals(1,pads.stream().filter(p->p.kind()==ParkourManager.PadKind.CHECKPOINT).count());
        assertEquals(1,pads.stream().filter(p->p.kind()==ParkourManager.PadKind.FINISH).count());
        for(int i=1;i<pads.size();i++) {
            var a=pads.get(i-1); var b=pads.get(i);
            double distance=Math.hypot(b.x()-a.x(),b.z()-a.z());
            assertTrue(distance<=3.8,"Jump gap is too large at pad "+i+": "+distance);
            assertTrue(Math.abs(b.y()-a.y())<=1,"Unexpected vertical jump at pad "+i);
        }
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
