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

    @Test void lobbyContainsTextOnlyTopFiveBoardAndClearBeginnerFriendlyCourse() throws IOException {
        String source=Files.readString(Path.of("src/main/java/kr/cityawakening/core/LobbyManager.java"));
        String parkour=Files.readString(Path.of("src/main/java/kr/cityawakening/core/ParkourManager.java"));
        assertTrue(source.contains("updateParkourBoard(List<String> lines)"));
        assertTrue(source.contains("city_parkour_record_board"));
        assertFalse(parkour.contains("PadKind.DROP"), "The beginner course must not contain collapsing platforms.");
        assertFalse(parkour.contains("triggerDropPlatform"), "The course must not schedule disappearing platforms.");
        assertTrue(source.contains("lobby hub v0.13.8 forgiving-3x3-moving-course"));
        String board = source.substring(source.indexOf("private void buildParkourBoard()"), source.indexOf("public void updateParkourBoard(List<String> lines)"));
        assertTrue(board.contains("ArmorStand line="));
        assertFalse(board.contains("Material.QUARTZ_BLOCK"), "Leaderboard must not build a physical frame.");
        assertFalse(board.contains("Material.BLACK_CONCRETE"), "Leaderboard must not build a backing wall.");
        assertFalse(board.contains("set(x"), "Leaderboard must contain text only, not placed blocks.");
        assertTrue(source.contains("new Location(world,49.5,106.0,-15.35)"),"Leaderboard must not overlap the parkour launch deck.");
        assertTrue(source.contains("p.z()-2.5"),"The parkour teleport must land on the approach deck, not inside the leaderboard.");

        assertTrue(source.contains("for(int y=111;y>=102;y--)"),"Board must provide ten text rows.");
    }
    @Test void vortexLandmarkStaysAboveTheJumpClearanceEnvelope() throws IOException {
        String source=Files.readString(Path.of("src/main/java/kr/cityawakening/core/LobbyManager.java"));
        assertTrue(source.contains("v0.13.8 forgiving-3x3-moving-course"));
        assertTrue(source.contains("buildParkourLandmarks();"));
        assertTrue(source.contains("int cx=63, cz=-4, ringY=109;"));
        assertTrue(source.contains("Material.AMETHYST_BLOCK"));
        assertTrue(source.contains("회오리 구간"));
    }
    @Test void everyParkourLandingPadIsBroadAndReachableWithoutExtremeGaps() throws IOException {
        String source=Files.readString(Path.of("src/main/java/kr/cityawakening/core/ParkourManager.java"));
        java.util.regex.Matcher matcher=java.util.regex.Pattern.compile(
            "new Pad\\((-?\\d+),\\s*(-?\\d+),\\s*(-?\\d+),[^,]+,PadKind\\.(START|NORMAL|MOVING|CHECKPOINT|FINISH),\\s*(\\d+)\\)")
            .matcher(source);
        java.util.List<int[]> pads=new java.util.ArrayList<>();
        while(matcher.find()) pads.add(new int[] {
            Integer.parseInt(matcher.group(1)), Integer.parseInt(matcher.group(2)),
            Integer.parseInt(matcher.group(3)), Integer.parseInt(matcher.group(5))
        });
        assertEquals(19,pads.size(),"The full route must have 19 ordered landing platforms.");
        for(int i=0;i<pads.size();i++) assertEquals(1,pads.get(i)[3],"Every landing surface, including the moving platform, must be 3x3.");
        for(int i=1;i<pads.size();i++) {
            int dx=Math.abs(pads.get(i)[0]-pads.get(i-1)[0]);
            int dz=Math.abs(pads.get(i)[2]-pads.get(i-1)[2]);
            int dy=Math.abs(pads.get(i)[1]-pads.get(i-1)[1]);
            assertTrue(dx+dz==4 && (dx==0 || dz==0),"Every jump must remain cardinal with exactly one air block between 3x3 pads at pad "+i);
            assertTrue(dy<=1,"Vertical rise/drop exceeds one block at pad "+i);
        }
        // The post-checkpoint return lane must not touch the 3x3 moving platform's swept area.
        for(int i=14;i<pads.size();i++) {
            int minX=pads.get(i)[0]-1, maxX=pads.get(i)[0]+1;
            int minZ=pads.get(i)[2]-1, maxZ=pads.get(i)[2]+1;
            boolean separated=maxX<49||minX>53||maxZ<-7||minZ>-1;
            assertTrue(separated,"Return-lane pad "+i+" must not connect to the moving platform sweep.");
        }
        int courseStart=source.indexOf("private static final List<Pad> COURSE=List.of(");
        int courseEnd=source.indexOf(");",courseStart);
        assertTrue(courseStart>=0 && courseEnd>courseStart);
        assertFalse(source.substring(courseStart,courseEnd).contains("PadKind.DROP"),"No disappearing platforms in the beginner route.");
        assertTrue(source.contains("PadKind.MOVING"));
        assertTrue(source.contains("movingPlatformTask=Bukkit.getScheduler().runTaskTimer(plugin,this::movePlatform,20L,20L)"));
        assertTrue(source.contains("player.teleport(feet.clone().add(0,0,delta))"),"Players standing on the moving platform must be carried.");
        assertTrue(source.contains("for(int x=50;x<=52;x++) for(int z=centreZ-1;z<=centreZ+1;z++)"),"The moving platform must retain a 3x3 landing surface.");
        assertTrue(source.contains("Math.abs(x-p.x())<=1&&Math.abs(z-movingPlatformZ)<=1"),"The full moving platform must count as a landing area.");
    }

}
