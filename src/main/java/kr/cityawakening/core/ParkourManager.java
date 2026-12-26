package kr.cityawakening.core;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.util.*;

public final class ParkourManager implements Listener {
    public enum PadKind { START, CHECKPOINT, NORMAL, MOVING, DROP, FINISH }
    public record Pad(int x,int y,int z,Material core,PadKind kind,int radius) {}
    private static final List<Pad> COURSE=List.of(
        // 3x3 landing pads separated by exactly one air block; all jumps are cardinal,
        // four blocks centre-to-centre, and height changes are at most one block.
        new Pad(55,100,-8,Material.EMERALD_BLOCK,PadKind.START,1),
        new Pad(59,100,-8,Material.CYAN_CONCRETE,PadKind.NORMAL,1),
        new Pad(63,100,-8,Material.LIGHT_BLUE_CONCRETE,PadKind.NORMAL,1),
        new Pad(67,101,-8,Material.SEA_LANTERN,PadKind.NORMAL,1),
        new Pad(71,101,-8,Material.LIGHT_BLUE_CONCRETE,PadKind.NORMAL,1),
        new Pad(75,101,-8,Material.CYAN_CONCRETE,PadKind.NORMAL,1),
        new Pad(75,101,-4,Material.GOLD_BLOCK,PadKind.CHECKPOINT,1),
        new Pad(71,101,-4,Material.LIGHT_BLUE_CONCRETE,PadKind.NORMAL,1),
        new Pad(67,102,-4,Material.SEA_LANTERN,PadKind.NORMAL,1),
        new Pad(63,102,-4,Material.CYAN_CONCRETE,PadKind.NORMAL,1),
        new Pad(59,102,-4,Material.LIGHT_BLUE_CONCRETE,PadKind.NORMAL,1),
        new Pad(55,102,-4,Material.SEA_LANTERN,PadKind.NORMAL,1),
        new Pad(51,102,-4,Material.AMETHYST_BLOCK,PadKind.MOVING,1),
        new Pad(47,102,-4,Material.CYAN_CONCRETE,PadKind.NORMAL,1),
        new Pad(47,102,0,Material.GOLD_BLOCK,PadKind.CHECKPOINT,1),
        new Pad(51,102,0,Material.LIGHT_BLUE_CONCRETE,PadKind.NORMAL,1),
        new Pad(55,103,0,Material.SEA_LANTERN,PadKind.NORMAL,1),
        new Pad(59,103,0,Material.CYAN_CONCRETE,PadKind.NORMAL,1),
        new Pad(63,103,0,Material.DIAMOND_BLOCK,PadKind.FINISH,1)
    );    private final CityAwakeningPlugin plugin;
    private final LobbyManager lobby;
    private final TitleManager titles;
    private final File recordFile;
    private final Map<UUID,Run> runs=new HashMap<>();
    private final Map<UUID,ParkourRecord> records=new HashMap<>();
    private final Map<Location,Material> collapsingPads=new HashMap<>();
    private BukkitTask boardTask;
    private BukkitTask movingPlatformTask;
    private int movingPlatformZ=-4;
    private int movingPlatformDirection=1;

    public ParkourManager(CityAwakeningPlugin plugin,LobbyManager lobby,TitleManager titles) {
        this.plugin=plugin;
        this.lobby=lobby;
        this.titles=titles;
        this.recordFile=new File(plugin.getDataFolder(),"parkour-records.yml");
        loadRecords();
        restoreDropPads();
        refreshBoard();
        boardTask=Bukkit.getScheduler().runTaskTimer(plugin,this::refreshBoard,20L,20L);
        initializeMovingPlatform();
        movingPlatformTask=Bukkit.getScheduler().runTaskTimer(plugin,this::movePlatform,20L,20L);
    }
    public static List<Pad> coursePads() { return COURSE; }

    /** Teleports to the launch deck; the clock begins only when the emerald start pad is touched. */
    public boolean start(Player player) {
        Location start=lobby.getParkourStart();
        if(start==null||!player.isOnline()) return false;
        runs.remove(player.getUniqueId());
        player.teleport(start);
        player.setFallDistance(0);
        player.sendTitle(ChatColor.GREEN+"점프맵 준비",ChatColor.GRAY+"에메랄드 발판을 밟으면 기록 측정이 시작됩니다.",10,55,10);
        ParkourRecord best=records.get(player.getUniqueId());
        player.sendMessage(ChatColor.AQUA+"개인 최고 기록: "+(best==null?ChatColor.GRAY+"미기록":ChatColor.YELLOW+formatTime(best.timeMillis())));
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
        Run run=runs.get(player.getUniqueId());
        if(to.getY()<84) {
            Location back=run==null?lobby.getSpawn():run.checkpoint.clone();
            if(back!=null) {
                if(run!=null) run.nextPadIndex=run.checkpointIndex+1;
                player.teleport(back); player.setFallDistance(0);
                player.playSound(back,Sound.ENTITY_ENDERMAN_TELEPORT,0.7f,1.4f);
                player.sendMessage(ChatColor.YELLOW+(run==null?"대기실로 복귀했습니다.":"추락했습니다. 체크포인트에서 다시 시작합니다. 기록 측정은 계속됩니다."));
            }
            return;
        }
        Block below=to.getBlock().getRelative(BlockFace.DOWN);
        int padIndex=padIndexAt(below.getX(),below.getY(),below.getZ());
        if(padIndex<0) return;
        Pad pad=COURSE.get(padIndex);
        UUID id=player.getUniqueId();
        if(pad.kind()==PadKind.START&&run==null) {
            runs.put(id,new Run(location(pad),System.currentTimeMillis(),0,1));
            player.sendTitle(ChatColor.GREEN+"기록 측정 시작",ChatColor.GRAY+"모든 발판을 순서대로 통과하세요.",5,35,10);
            player.playSound(to,Sound.BLOCK_BEACON_POWER_SELECT,0.7f,1.5f);
            return;
        }
        if(run==null||padIndex!=run.nextPadIndex) return;
        run.nextPadIndex++;
        if(pad.kind()==PadKind.CHECKPOINT) {
            run.checkpoint=location(pad);
            run.checkpointIndex=padIndex;
            player.sendTitle(ChatColor.GOLD+"체크포인트 저장",ChatColor.GRAY+"이제 여기서 다시 시작합니다.",5,35,10);
            player.playSound(to,Sound.BLOCK_BEACON_ACTIVATE,0.6f,1.6f);
        } else if(pad.kind()==PadKind.MOVING) {
            player.sendTitle(ChatColor.LIGHT_PURPLE+"이동 발판!",ChatColor.GRAY+"발판의 움직임에 맞춰 다음 발판으로 점프하세요.",3,30,8);
            player.playSound(to,Sound.BLOCK_AMETHYST_BLOCK_CHIME,0.7f,1.4f);
        } else if(pad.kind()==PadKind.DROP) {
            triggerDropPlatform(pad);
            player.sendTitle(ChatColor.RED+"붕괴 발판!",ChatColor.GRAY+"다음 발판으로 바로 이동하세요.",0,25,5);
            player.playSound(to,Sound.BLOCK_STONE_BREAK,0.7f,1.2f);
        } else if(pad.kind()==PadKind.FINISH&&run.nextPadIndex==COURSE.size()) {
            complete(player,run);
        }
    }

    private void complete(Player player,Run run) {
        runs.remove(player.getUniqueId());
        long elapsed=Math.max(0L,System.currentTimeMillis()-run.startedAt);
        UUID id=player.getUniqueId();
        ParkourRecord previous=records.get(id);
        boolean personalBest=previous==null||elapsed<previous.timeMillis();
        if(personalBest) {
            records.put(id,new ParkourRecord(player.getName(),elapsed,System.currentTimeMillis()));
            saveRecords();
        }
        int rank=0;
        List<Map.Entry<UUID,ParkourRecord>> top=leaderboard();
        for(int i=0;i<top.size();i++) if(top.get(i).getKey().equals(id)) { rank=i+1; break; }
        boolean newTitle=titles.unlock(player,"cloudbreaker");
        String time=formatTime(elapsed);
        player.sendTitle(ChatColor.GOLD+"점프맵 완주!",ChatColor.LIGHT_PURPLE+"구름을 가른 자 · "+time,10,90,20);
        player.playSound(player.getLocation(),Sound.UI_TOAST_CHALLENGE_COMPLETE,0.9f,1);
        player.sendMessage((personalBest?ChatColor.GREEN+"개인 최고 기록 갱신! ":ChatColor.GRAY+"완주 기록: ")+time);
        player.sendMessage(ChatColor.AQUA+"전체 순위: "+(rank>0?"TOP "+rank:"TOP 5 밖"));
        player.sendMessage(newTitle?ChatColor.LIGHT_PURPLE+"이스터에그 발견! 비밀 칭호 [구름을 가른 자]를 획득했습니다."
            :ChatColor.GRAY+"이미 획득한 비밀 칭호입니다.");
        refreshBoard();
    }


    private void restoreDropPads() {
        World world=lobby.getWorld();
        if(world==null) return;
        for(Pad pad:COURSE) if(pad.kind()==PadKind.DROP)
            world.getBlockAt(pad.x(),pad.y(),pad.z()).setType(pad.core(),false);
    }

    private void triggerDropPlatform(Pad pad) {
        World world=lobby.getWorld();
        Location key=new Location(world,pad.x(),pad.y(),pad.z());
        Material material=pad.core();
        collapsingPads.put(key,material);
        Bukkit.getScheduler().runTaskLater(plugin,()->{
            Block block=world.getBlockAt(key);
            if(block.getType()==material) block.setType(Material.AIR,false);
        },8L);
        Bukkit.getScheduler().runTaskLater(plugin,()->{
            Block block=world.getBlockAt(key);
            if(block.getType()==Material.AIR) block.setType(material,false);
            collapsingPads.remove(key);
        },60L);
    }

    private void initializeMovingPlatform() {
        World world=lobby.getWorld();
        if(world==null) return;
        // Clear the full swept 3x3 footprint before the platform starts moving.
        for(int x=50;x<=52;x++) for(int z=-6;z<=-2;z++)
            world.getBlockAt(x,102,z).setType(Material.AIR,false);
        placeMovingPlatform(world,movingPlatformZ);
    }

    private void clearMovingPlatform(World world,int centreZ) {
        for(int x=50;x<=52;x++) for(int z=centreZ-1;z<=centreZ+1;z++) {
            Block block=world.getBlockAt(x,102,z);
            if(block.getType()==Material.AMETHYST_BLOCK) block.setType(Material.AIR,false);
        }
    }

    private boolean movingPlatformAreaIsClear(World world,int centreZ) {
        for(int x=50;x<=52;x++) for(int z=centreZ-1;z<=centreZ+1;z++)
            if(!world.getBlockAt(x,102,z).getType().isAir()) return false;
        return true;
    }

    private void placeMovingPlatform(World world,int centreZ) {
        for(int x=50;x<=52;x++) for(int z=centreZ-1;z<=centreZ+1;z++)
            world.getBlockAt(x,102,z).setType(Material.AMETHYST_BLOCK,false);
    }

    /** Moves a forgiving 3x3 platform sideways; players standing anywhere on it are carried. */
    private void movePlatform() {
        World world=lobby.getWorld();
        if(world==null) return;
        int oldZ=movingPlatformZ;
        int nextZ=oldZ+movingPlatformDirection;
        if(nextZ<-5||nextZ>-3) {
            movingPlatformDirection=-movingPlatformDirection;
            nextZ=oldZ+movingPlatformDirection;
        }
        clearMovingPlatform(world,oldZ);
        if(!movingPlatformAreaIsClear(world,nextZ)) {
            movingPlatformDirection=-movingPlatformDirection;
            nextZ=oldZ+movingPlatformDirection;
        }
        if(!movingPlatformAreaIsClear(world,nextZ)) {
            placeMovingPlatform(world,oldZ);
            return;
        }
        placeMovingPlatform(world,nextZ);
        world.spawnParticle(Particle.END_ROD,new Location(world,51.5,103.15,nextZ+0.5),8,0.55,0.08,0.55,0.01);
        int delta=nextZ-oldZ;
        for(Player player:world.getPlayers()) {
            Location feet=player.getLocation();
            if(feet.getBlockX()>=50&&feet.getBlockX()<=52&&feet.getBlockY()==103
                &&Math.abs(feet.getBlockZ()-oldZ)<=1) {
                player.teleport(feet.clone().add(0,0,delta));
                player.setFallDistance(0);
            }
        }
        movingPlatformZ=nextZ;
    }

    private int padIndexAt(int x,int y,int z) {
        for(int i=0;i<COURSE.size();i++) {
            Pad p=COURSE.get(i);
            if(p.kind()==PadKind.MOVING) {
                if(y==p.y()&&Math.abs(x-p.x())<=1&&Math.abs(z-movingPlatformZ)<=1) return i;
            } else if(y==p.y()&&Math.abs(x-p.x())<=p.radius()&&Math.abs(z-p.z())<=p.radius()) return i;
        }
        return -1;
    }
    private Location location(Pad p) { return new Location(lobby.getWorld(),p.x()+0.5,p.y()+1,p.z()+0.5); }
    private void loadRecords() {
        if(!recordFile.exists()) return;
        YamlConfiguration data=YamlConfiguration.loadConfiguration(recordFile);
        ConfigurationSection section=data.getConfigurationSection("records");
        if(section==null) return;
        for(String key:section.getKeys(false)) {
            try {
                UUID id=UUID.fromString(key);
                String name=section.getString(key+".name","Unknown");
                long time=section.getLong(key+".time-ms",Long.MAX_VALUE);
                long achieved=section.getLong(key+".achieved-at",0L);
                if(time>0&&time<Long.MAX_VALUE) records.put(id,new ParkourRecord(name,time,achieved));
            } catch(IllegalArgumentException ignored) {
                plugin.getLogger().warning("Ignoring invalid parkour record UUID: "+key);
            }
        }
    }
    private void saveRecords() {
        YamlConfiguration data=new YamlConfiguration();
        for(var entry:records.entrySet()) {
            String key="records."+entry.getKey();
            data.set(key+".name",entry.getValue().name());
            data.set(key+".time-ms",entry.getValue().timeMillis());
            data.set(key+".achieved-at",entry.getValue().achievedAt());
        }
        try {
            File parent=recordFile.getParentFile();
            if(parent!=null&&!parent.exists()&&!parent.mkdirs()) throw new IOException("Could not create plugin data folder");
            data.save(recordFile);
        } catch(IOException ex) {
            plugin.getLogger().severe("Could not save parkour records: "+ex.getMessage());
        }
    }
    private List<Map.Entry<UUID,ParkourRecord>> leaderboard() {
        return records.entrySet().stream()
            .sorted(Comparator.comparingLong((Map.Entry<UUID,ParkourRecord> e)->e.getValue().timeMillis())
                .thenComparingLong(e->e.getValue().achievedAt()))
            .limit(5).toList();
    }
    private void refreshBoard() {
        List<String> lines=new ArrayList<>();
        lines.add(ChatColor.AQUA.toString()+ChatColor.BOLD+"PARKOUR RECORD");
        lines.add(ChatColor.GRAY+"━━━━━━━━━━━━━━━━━━━━");
        List<Map.Entry<UUID,ParkourRecord>> top=leaderboard();
        if(top.isEmpty()) lines.add(ChatColor.GRAY+"아직 기록이 없습니다");
        else {
            String[] medals={ChatColor.GOLD+"1",ChatColor.WHITE+"2",ChatColor.RED+"3"};
            for(int i=0;i<top.size();i++) {
                var row=top.get(i);
                String medal=i<3?medals[i]:ChatColor.AQUA+String.valueOf(i+1);
                lines.add(medal+ChatColor.BOLD+" "+ChatColor.WHITE+shortName(row.getValue().name())+" "+ChatColor.GOLD+formatTime(row.getValue().timeMillis()));
            }
        }
        lines.add(ChatColor.GRAY+"━━━━━━━━━━━━━━━━━━━━");
        lines.add(ChatColor.AQUA+"완주 기록 자동 저장");
        lines.add(ChatColor.YELLOW+"추락 시 체크포인트 복귀");
        lobby.updateParkourBoard(lines);
    }
    private String shortName(String name) {
        if(name==null) return "Unknown";
        return name.length()>10?name.substring(0,9)+"…":name;
    }
    private String formatTime(long millis) {
        long minutes=millis/60000L;
        double seconds=(millis%60000L)/1000.0;
        return String.format(Locale.US,"%d:%05.2f",minutes,seconds);
    }
    @EventHandler public void onQuit(PlayerQuitEvent event) { runs.remove(event.getPlayer().getUniqueId()); }
    @EventHandler public void onWorldChange(PlayerChangedWorldEvent event) {
        if(!lobby.isLobbyWorld(event.getPlayer().getWorld())) runs.remove(event.getPlayer().getUniqueId());
    }
    public void shutdown() {
        if(boardTask!=null) boardTask.cancel();
        if(movingPlatformTask!=null) movingPlatformTask.cancel();
        boardTask=null; movingPlatformTask=null;
        for(var entry:collapsingPads.entrySet())
            entry.getKey().getBlock().setType(entry.getValue(),false);
        collapsingPads.clear();
        restoreDropPads();
        World world=lobby.getWorld();
        if(world!=null) for(int z=-5;z<=-3;z++) {
            Block block=world.getBlockAt(53,102,z);
            if(block.getType()==Material.AMETHYST_BLOCK) block.setType(Material.AIR,false);
        }
        for(UUID id:new ArrayList<>(runs.keySet())) runs.remove(id);
    }

    private record ParkourRecord(String name,long timeMillis,long achievedAt) {}
    private static final class Run {
        private Location checkpoint;
        private final long startedAt;
        private int checkpointIndex;
        private int nextPadIndex;
        private Run(Location checkpoint,long startedAt,int checkpointIndex,int nextPadIndex) {
            this.checkpoint=checkpoint; this.startedAt=startedAt;
            this.checkpointIndex=checkpointIndex; this.nextPadIndex=nextPadIndex;
        }
    }
}
