package kr.cityawakening.core;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import java.util.*;

public final class ParkourManager implements Listener {
    public enum PadKind { START, CHECKPOINT, NORMAL, FINISH }
    public record Pad(int x,int y,int z,Material core,PadKind kind,int radius) {}
    private static final List<Pad> COURSE=List.of(
        new Pad(55,100,-8,Material.EMERALD_BLOCK,PadKind.START,2),
        new Pad(59,101,-8,Material.CYAN_CONCRETE,PadKind.NORMAL,1),
        new Pad(63,102,-8,Material.LIGHT_BLUE_CONCRETE,PadKind.NORMAL,0),
        new Pad(67,103,-7,Material.SEA_LANTERN,PadKind.NORMAL,1),
        new Pad(71,104,-6,Material.LIGHT_BLUE_CONCRETE,PadKind.NORMAL,0),
        new Pad(75,105,-5,Material.CYAN_CONCRETE,PadKind.NORMAL,1),
        new Pad(78,106,-2),Material.LIGHT_BLUE_CONCRETE,PadKind.NORMAL,0),
        new Pad(81,107,1),Material.SEA_LANTERN,PadKind.NORMAL,1),
        new Pad(83,108,5),Material.LIGHT_BLUE_CONCRETE,PadKind.NORMAL,0),
        new Pad(84,108,9),Material.GOLD_BLOCK,PadKind.CHECKPOINT,2),
        new Pad(83,109,13),Material.LIGHT_BLUE_CONCRETE,PadKind.NORMAL,1),
        new Pad(80,110,16),Material.SEA_LANTERN,PadKind.NORMAL,0),
        new Pad(76,111,18),Material.CYAN_CONCRETE,PadKind.NORMAL,1),
        new Pad(72,112,20),Material.LIGHT_BLUE_CONCRETE,PadKind.NORMAL,0),
        new Pad(68,113,22),Material.SEA_LANTERN,PadKind.NORMAL,1),
        new Pad(64,114,24),Material.CYAN_CONCRETE,PadKind.NORMAL,0),
        new Pad(60,115,26),Material.LIGHT_BLUE_CONCRETE,PadKind.NORMAL,1),
        new Pad(57,116,29),Material.DIAMOND_BLOCK,PadKind.FINISH,2)
    );
    private final LobbyManager lobby;
    private final TitleManager titles;
    private final Map<UUID,Run> runs=new HashMap<>();

    public ParkourManager(CityAwakeningPlugin plugin,LobbyManager lobby,TitleManager titles) {
        this.lobby=lobby; this.titles=titles;
    }
    public static List<Pad> coursePads() { return COURSE; }

    public boolean start(Player player) {
        Location start=lobby.getParkourStart();
        if(start==null||!player.isOnline()) return false;
        Pad p=COURSE.get(0);
        runs.put(player.getUniqueId(),new Run(location(p),System.currentTimeMillis()));
        player.teleport(start); player.setFallDistance(0);
        player.sendTitle(ChatColor.GREEN+"점프맵 시작!",ChatColor.GRAY+"발판을 따라 비밀 장소까지 도달하세요.",10,50,10);
        player.playSound(start,Sound.BLOCK_NOTE_BLOCK_PLING,0.8f,1.5f);
        return true;
    }
    public void stop(Player player) { runs.remove(player.getUniqueId()); }

    @EventHandler(ignoreCancelled=true)
    public void onMove(PlayerMoveEvent event) {
        Player player=event.getPlayer(); Location to=event.getTo();
        if(to==null||!lobby.isLobbyWorld(to.getWorld())) return;
        Location from=event.getFrom();
        if(from.getBlockX()==to.getBlockX()&&from.getBlockY()==to.getBlockY()&&from.getBlockZ()==to.getBlockZ()) return;
        if(to.getY()<84) {
            Run run=runs.get(player.getUniqueId());
            Location back=run==null?lobby.getSpawn():run.checkpoint.clone();
            if(back!=null) {
                player.teleport(back); player.setFallDistance(0);
                player.playSound(back,Sound.ENTITY_ENDERMAN_TELEPORT,0.7f,1.4f);
                player.sendMessage(ChatColor.YELLOW+(run==null?"대기실로 복귀했습니다.":"떨어졌습니다. 체크포인트에서 다시 시작합니다."));
            }
            return;
        }
        Block below=to.getBlock().getRelative(BlockFace.DOWN);
        Pad pad=padAt(below.getX(),below.getY(),below.getZ());
        if(pad==null) return;
        UUID id=player.getUniqueId(); Run run=runs.get(id);
        if(pad.kind()==PadKind.START&&run==null) {
            runs.put(id,new Run(location(pad),System.currentTimeMillis()));
            player.sendTitle(ChatColor.GREEN+"도전 시작",ChatColor.GRAY+"체크포인트를 향해 이동하세요.",5,35,10);
        } else if(pad.kind()==PadKind.CHECKPOINT&&run!=null&&!sameBlock(run.checkpoint,location(pad))) {
            run.checkpoint=location(pad);
            player.sendTitle(ChatColor.GOLD+"체크포인트 저장",ChatColor.GRAY+"이제 여기서 다시 시작합니다.",5,35,10);
            player.playSound(to,Sound.BLOCK_BEACON_ACTIVATE,0.6f,1.6f);
        } else if(pad.kind()==PadKind.FINISH&&run!=null) complete(player,run);
    }

    private void complete(Player player,Run run) {
        runs.remove(player.getUniqueId());
        String time=String.format(Locale.US,"%.1f초",Math.max(0,System.currentTimeMillis()-run.startedAt)/1000.0);
        boolean newTitle=titles.unlock(player,"cloudbreaker");
        player.sendTitle(ChatColor.GOLD+"점프맵 완주!",ChatColor.LIGHT_PURPLE+"구름을 가른 자 · "+time,10,90,20);
        player.playSound(player.getLocation(),Sound.UI_TOAST_CHALLENGE_COMPLETE,0.9f,1);
        player.sendMessage(newTitle?ChatColor.LIGHT_PURPLE+"이스터에그 발견! 비밀 칭호 [구름을 가른 자]를 획득했습니다."
            :ChatColor.GRAY+"이미 획득한 비밀 칭호입니다. 기록: "+time);
    }
    private Pad padAt(int x,int y,int z) {
        for(Pad p:COURSE) if(y==p.y()&&Math.abs(x-p.x())<=p.radius()&&Math.abs(z-p.z())<=p.radius()) return p;
        return null;
    }
    private Location location(Pad p) { return new Location(lobby.getWorld(),p.x()+0.5,p.y()+1,p.z()+0.5); }
    private boolean sameBlock(Location a,Location b) {
        return a.getBlockX()==b.getBlockX()&&a.getBlockY()==b.getBlockY()&&a.getBlockZ()==b.getBlockZ();
    }
    @EventHandler public void onQuit(PlayerQuitEvent event) { runs.remove(event.getPlayer().getUniqueId()); }
    @EventHandler public void onWorldChange(PlayerChangedWorldEvent event) {
        if(!lobby.isLobbyWorld(event.getPlayer().getWorld())) runs.remove(event.getPlayer().getUniqueId());
    }

    private static final class Run {
        private Location checkpoint; private final long startedAt;
        private Run(Location checkpoint,long startedAt) { this.checkpoint=checkpoint; this.startedAt=startedAt; }
    }
}
