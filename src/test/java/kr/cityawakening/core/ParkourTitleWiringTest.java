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
        assertEquals(19,pads.size());
        assertEquals(1,pads.stream().filter(p->p.kind()==ParkourManager.PadKind.START).count());
        assertEquals(2,pads.stream().filter(p->p.kind()==ParkourManager.PadKind.CHECKPOINT).count());
        assertEquals(1,pads.stream().filter(p->p.kind()==ParkourManager.PadKind.FINISH).count());
        for(int i=1;i<pads.size();i++) {
            var a=pads.get(i-1); var b=pads.get(i);
            int dx=Math.abs(b.x()-a.x()), dz=Math.abs(b.z()-a.z());
            double distance=Math.hypot(dx,dz);
            assertEquals((a.kind()==ParkourManager.PadKind.MOVING||b.kind()==ParkourManager.PadKind.MOVING)?2.0:4.0,distance,1.0E-9,"Jump spacing must match the moving platform segment at pad "+i);
            assertEquals((a.kind()==ParkourManager.PadKind.MOVING||b.kind()==ParkourManager.PadKind.MOVING)?2:4,dx+dz,"Jumps must stay cardinal at pad "+i);
            assertTrue(dx==0||dz==0,"Diagonal jumps are not part of the beginner route at pad "+i);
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
