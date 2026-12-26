package kr.cityawakening.core;

import org.bukkit.*;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.FaceAttachable;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.block.data.type.Switch;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;
import java.util.ArrayList;
import java.util.List;

public final class LobbyManager implements Listener {
    private static final int Y=100, R=64;
    private static final int MATCH_START_X=9, MATCH_START_Y=101, MATCH_START_Z=36;
    private static final String LOBBY_LAYOUT_VERSION="CITY: AWAKENING lobby hub v0.13.6 parkour-landmarks-safe-clearance";
    private final CityAwakeningPlugin plugin;
    private final String worldName;
    private World world;
    private Location spawn;
    private final List<ArmorStand> parkourBoardLines=new ArrayList<>();

    public LobbyManager(CityAwakeningPlugin plugin) {
        this.plugin=plugin;
        worldName=plugin.getConfig().getString("lobby.world-name","city_lobby");
    }
    public void initialize() {
        world=Bukkit.getWorld(worldName);
        if(world==null) world=Bukkit.createWorld(new WorldCreator(worldName)
            .environment(World.Environment.NORMAL).generateStructures(false)
            .generator(new CityVoidChunkGenerator()));
        if(world==null) throw new IllegalStateException("Could not create "+worldName);
        world.setDifficulty(Difficulty.PEACEFUL);
        world.setTime(6000L); world.setStorm(false); world.setThundering(false);
        world.setGameRule(GameRule.DO_DAYLIGHT_CYCLE,false);
        world.setGameRule(GameRule.DO_WEATHER_CYCLE,false);
        world.setGameRule(GameRule.DO_MOB_SPAWNING,false);
        world.setGameRule(GameRule.KEEP_INVENTORY,true);
        WorldBorder border=world.getWorldBorder();
        border.setCenter(0,0); border.setSize(280); border.setDamageAmount(0); border.setDamageBuffer(0);
        Path marker=world.getWorldFolder().toPath().resolve("CITY-LOBBY-GENERATED");
        FileConfiguration c=plugin.getConfig();
        boolean rebuild=!Files.exists(marker);
        if(Files.exists(marker)) {
            try { rebuild=!Files.readString(marker).contains(LOBBY_LAYOUT_VERSION); }
            catch(IOException ex) { throw new IllegalStateException("Could not read lobby marker",ex); }
        }
        if(rebuild) {
            if(Files.exists(marker)) clearPreviousLobbyLayout();
            build();
            try { Files.writeString(marker,LOBBY_LAYOUT_VERSION+"\n"); }
            catch(IOException ex) { throw new IllegalStateException("Could not write lobby marker",ex); }
            if(!c.getBoolean("lobby.spawn-manual",false)) {
                if(isLegacyDefaultSpawn(c)) {
                    c.set("lobby.spawn.x",-7.5);
                    c.set("lobby.spawn.y",101.0);
                    c.set("lobby.spawn.z",24.5);
                    c.set("lobby.spawn.yaw",0.0);
                    c.set("lobby.spawn.pitch",0.0);
                } else {
                    // Older versions did not persist a manual flag; preserve a non-default spawn.
                    c.set("lobby.spawn-manual",true);
                }
                plugin.saveConfig();
            }
        }
        spawn=new Location(world,c.getDouble("lobby.spawn.x",-7.5),c.getDouble("lobby.spawn.y",101),
            c.getDouble("lobby.spawn.z",24.5),(float)c.getDouble("lobby.spawn.yaw",0),
            (float)c.getDouble("lobby.spawn.pitch",0));
        world.setSpawnLocation(spawn.getBlockX(),spawn.getBlockY(),spawn.getBlockZ());
        if(world.getBlockAt(MATCH_START_X,MATCH_START_Y,MATCH_START_Z).getType()!=Material.LEVER)
            throw new IllegalStateException("Lobby match-start lever was not generated at the configured terminal.");
        for(int x:new int[]{3,4}) for(int y=Y+1;y<=Y+5;y++) for(int z=32;z<=36;z++) {
            if(!world.getBlockAt(x,y,z).isPassable())
                throw new IllegalStateException("Lobby match-start corridor is blocked at "+x+","+y+","+z);
        }
        world.save();
        plugin.getLogger().info("Lobby hub prepared v0.13.5: spawn="+spawn.getBlockX()+","+spawn.getBlockY()+","+spawn.getBlockZ()
            +"; match-start="+MATCH_START_X+","+MATCH_START_Y+","+MATCH_START_Z+"; world="+worldName);
    }
    private boolean isLegacyDefaultSpawn(FileConfiguration c) {
        return Double.compare(c.getDouble("lobby.spawn.x",0.5),0.5)==0
            &&Double.compare(c.getDouble("lobby.spawn.y",101.0),101.0)==0
            &&Double.compare(c.getDouble("lobby.spawn.z",0.5),0.5)==0;
    }
    private void build() {
        // Rounded 129-block floating island with a tapered rocky underside.
        for(int x=-R;x<=R;x++) for(int z=-R;z<=R;z++) {
            if(x*x+z*z>R*R+4) continue;
            Material top=surface(x,z);
            set(x,Y,z,top); set(x,Y-1,z,Material.DIRT); set(x,Y-2,z,Material.STONE);
        }
        for(int d=3;d<=22;d++) {
            int radius=(int)(R*Math.sqrt(1.0-d/23.0));
            Material rock=d<8?Material.STONE:d<15?Material.ANDESITE:Material.DEEPSLATE;
            for(int x=-radius;x<=radius;x++) for(int z=-radius;z<=radius;z++)
                if(x*x+z*z<=radius*radius) set(x,Y-d,z,rock);
        }
        // Central concentric plaza and illuminated approach markers.
        for(int x=-14;x<=14;x++) for(int z=-14;z<=14;z++) {
            int d=x*x+z*z;
            if(d<=13*13) set(x,Y,z,d>=11*11?Material.QUARTZ_BLOCK:
                d>=9*9?Material.CYAN_TERRACOTTA:d>=7*7?Material.LIGHT_BLUE_CONCRETE:Material.POLISHED_ANDESITE);
        }
        // Low integrated plaza lights replace the disconnected oversized columns.
        for(int[] p:new int[][]{{0,-17},{17,0},{0,17},{-17,0}}) {
            set(p[0],Y+1,p[1],Material.POLISHED_DEEPSLATE);
            set(p[0],Y+2,p[1],Material.QUARTZ_PILLAR);
            set(p[0],Y+3,p[1],Material.SEA_LANTERN);
            set(p[0],Y+4,p[1],Material.LIGHT_BLUE_STAINED_GLASS);
        }
        // Arrival arch.
        for(int h=1;h<=12;h++) for(int x:new int[]{-9,-8,8,9}) {
            set(x,Y+h,-27,Material.QUARTZ_PILLAR); set(x,Y+h,-28,Material.CYAN_STAINED_GLASS);
        }
        for(int x=-9;x<=9;x++) set(x,Y+12,-27,Material.SMOOTH_QUARTZ);
        buildWaitingHall();
        buildTitlePavilion();
        buildCourse();
        buildTrees();
        buildClouds();
        buildHorizon();
        hologram(0.5,Y+17,-27.5,ChatColor.AQUA+"CITY: AWAKENING");
        hologram(0.5,Y+15,-27.5,ChatColor.WHITE+"능력자 전투 대기실");
        hologram(-30.5,Y+11,1.5,ChatColor.LIGHT_PURPLE+"칭호 보관소");
        ParkourManager.Pad start=ParkourManager.coursePads().get(0);
        hologram(start.x()+0.5,start.y()+5,start.z()+0.5,ChatColor.GREEN+"점프맵 시작");
        ParkourManager.Pad end=ParkourManager.coursePads().get(ParkourManager.coursePads().size()-1);
        hologram(end.x()+0.5,end.y()+4,end.z()+0.5,ChatColor.GOLD+"비밀 칭호");
    }
    private Material surface(int x,int z) {
        int d=x*x+z*z;
        if(d<13*13) return Material.POLISHED_ANDESITE;
        if(d<16*16) return Material.SMOOTH_QUARTZ;
        if(Math.abs(x)<=2||Math.abs(z)<=2) return Material.GRAY_CONCRETE;
        if((Math.abs(x)<=4&&Math.abs(z)<=28)||(Math.abs(z)<=4&&Math.abs(x)<=28)) return Material.POLISHED_ANDESITE;
        if(d>57*57||(x*17+z*29)%41==0) return Material.MOSS_BLOCK;
        return Material.GRASS_BLOCK;
    }
    private void buildWaitingHall() {
        int minX=-27,maxX=15,minZ=16,maxZ=48;
        // Arrival forecourt and a continuous, dry entrance route.
        for(int x=minX-2;x<=maxX+2;x++) for(int z=11;z<=maxZ+2;z++) {
            boolean edge=x==minX-2||x==maxX+2||z==11||z==maxZ+2;
            Material floor=edge?Material.QUARTZ_BLOCK:
                ((x+z)%7==0?Material.LIGHT_GRAY_CONCRETE:Material.POLISHED_ANDESITE);
            set(x,Y,z,floor);
        }
        // Main building foundation: clear footprint, dark plinth, and two lower side wings.
        for(int x=minX;x<=maxX;x++) for(int z=19;z<=46;z++)
            set(x,Y,z,(x==minX||x==maxX||z==19||z==46)?Material.POLISHED_DEEPSLATE:Material.SMOOTH_STONE);
        buildSideWing(-25,-16,20,45);
        buildSideWing(4,13,20,45);

        // Double-height glass atrium: fewer structural fins, deeper reveals, and a clear front entrance.
        for(int z=21;z<=45;z++) {
            for(int y=Y+1;y<=Y+12;y++) {
                boolean low=y<=Y+2;
                boolean fin=(z==21||z==29||z==37||z==45);
                Material wall=low?Material.LIGHT_GRAY_CONCRETE:
                    fin?Material.QUARTZ_PILLAR:Material.LIGHT_BLUE_STAINED_GLASS;
                set(-15,y,z,wall);
                set(3,y,z,wall);
            }
        }
        for(int x=-15;x<=3;x++) {
            for(int y=Y+1;y<=Y+11;y++) {
                if(x==-15||x==3) continue;
                Material wall=y<=Y+2?Material.POLISHED_DEEPSLATE:
                    (x==-12||x==-3||x==0?Material.QUARTZ_PILLAR:Material.LIGHT_BLUE_STAINED_GLASS);
                // South-facing facade is open only at the wide central doorway.
                if(!(x>=-10&&x<=-4&&y<=Y+6)) set(x,y,20,wall);
                set(x,y,46,y<=Y+2?Material.POLISHED_DEEPSLATE:
                    ((x+15)%6==0?Material.QUARTZ_PILLAR:Material.LIGHT_BLUE_STAINED_GLASS));
            }
        }
        // Heavy entrance frame and a shallow cantilever canopy.
        for(int x:new int[]{-12,-11,-3,-2}) {
            for(int y=Y+1;y<=Y+7;y++) set(x,y,20,Material.QUARTZ_PILLAR);
        }
        for(int x=-14;x<=0;x++) for(int z=16;z<=21;z++) {
            if(z<=18||x==-14||x==0) set(x,Y+8,z,Material.SMOOTH_QUARTZ);
        }
        for(int x:new int[]{-13,-2}) for(int y=Y+1;y<=Y+7;y++)
            set(x,y,17,Material.POLISHED_BASALT);
        // Side fins break up the glass, but deliberately do not repeat at every window bay.
        for(int x:new int[]{-15,-7,3}) {
            for(int y=Y+1;y<=Y+12;y++) set(x,y,21,Material.QUARTZ_PILLAR);
        }

        // Raised central roof with a framed skylight; the wings remain visibly lower.
        for(int x=-17;x<=5;x++) for(int z=19;z<=47;z++) {
            boolean rim=x==-17||x==5||z==19||z==47;
            boolean skylight=x>=-12&&x<=0&&z>=27&&z<=39;
            set(x,Y+13,z,rim?Material.SMOOTH_QUARTZ:
                skylight?Material.LIGHT_BLUE_STAINED_GLASS:Material.GRAY_CONCRETE);
            if(rim&&((x+z)&3)==0) set(x,Y+14,z,Material.QUARTZ_BLOCK);
        }
        for(int x=-17;x<=5;x++) {
            set(x,Y+12,19,Material.CUT_COPPER);
            set(x,Y+12,47,Material.CUT_COPPER);
        }
        // Interior floor and an uncluttered central sightline from the front doors to reception.
        for(int x=-15;x<=3;x++) for(int z=21;z<=45;z++) {
            if((x+z)%9==0) set(x,Y,z,Material.POLISHED_ANDESITE);
        }
        for(int x=-11;x<=-4;x++) for(int z=20;z<=26;z++)
            set(x,Y,z,Material.SMOOTH_QUARTZ);
        for(int x=-11;x<=-4;x++) for(int z=14;z<=19;z++)
            set(x,Y,z,Material.QUARTZ_BLOCK);

        // Reception desk and illuminated information wall at the rear of the atrium.
        for(int x=-12;x<=-5;x++) {
            set(x,Y+1,38,Material.BLACKSTONE);
            set(x,Y+2,38,Material.SMOOTH_QUARTZ_SLAB);
            set(x,Y+3,38,Material.LIGHT_BLUE_STAINED_GLASS);
        }
        for(int x=-4;x<=2;x++) {
            set(x,Y+6,45,Material.POLISHED_DEEPSLATE);
            set(x,Y+7,45,Material.CYAN_STAINED_GLASS);
            set(x,Y+8,45,Material.SEA_LANTERN);
        }
        // Compact benches form two waiting bays while keeping the middle aisle free.
        for(int z:new int[]{28,33}) {
            for(int x:new int[]{-23,-20,7,10}) {
                set(x,Y+1,z,Material.SPRUCE_STAIRS);
                set(x,Y+1,z+1,Material.SPRUCE_STAIRS);
                set(x,Y+2,z,Material.GRAY_CARPET);
                set(x,Y+2,z+1,Material.GRAY_CARPET);
            }
        }
        // Soft ceiling lights are integrated into beams rather than floating in the glass volume.
        for(int x:new int[]{-13,-7,-1}) for(int z:new int[]{25,34,43}) {
            set(x,Y+11,z,Material.SEA_LANTERN);
            set(x,Y+10,z,Material.LIGHT_GRAY_STAINED_GLASS);
        }
        // Title information panel in the left wing.
        for(int x=-24;x<=-18;x++) {
            set(x,Y+4,43,Material.BLACK_CONCRETE);
            set(x,Y+5,43,Material.PURPLE_STAINED_GLASS);
        }
        hologram(-21.5,Y+6,42.5,ChatColor.LIGHT_PURPLE+"칭호 보관함");
        hologram(-21.5,Y+5,42.5,ChatColor.GRAY+"이름표 우클릭으로 열기");

        openSideWingConnections();
        buildMatchStartTerminal();
        hologram(-6.0,Y+16,18.5,ChatColor.AQUA+"CITY: AWAKENING");
        hologram(-6.0,Y+15,18.5,ChatColor.WHITE+"전투 대기실");
    }

    private void buildSideWing(int minX,int maxX,int minZ,int maxZ) {
        for(int y=Y+1;y<=Y+8;y++) {
            for(int x=minX;x<=maxX;x++) {
                boolean glass=y>=Y+3&&y<=Y+7&&x>minX&&x<maxX&&((x-minX-1)%5<3);
                Material wall=y<=Y+2||y==Y+8?Material.LIGHT_GRAY_CONCRETE:
                    glass?Material.LIGHT_BLUE_STAINED_GLASS:Material.SMOOTH_QUARTZ;
                set(x,y,minZ,wall);
                set(x,y,maxZ,wall);
            }
            for(int z=minZ;z<=maxZ;z++) {
                boolean glass=y>=Y+3&&y<=Y+7&&z>minZ&&z<maxZ&&((z-minZ-1)%7<4);
                Material wall=y<=Y+2||y==Y+8?Material.LIGHT_GRAY_CONCRETE:
                    glass?Material.LIGHT_BLUE_STAINED_GLASS:Material.SMOOTH_QUARTZ;
                set(minX,y,z,wall);
                set(maxX,y,z,wall);
            }
        }
        for(int x=minX-1;x<=maxX+1;x++) for(int z=minZ-1;z<=maxZ+1;z++) {
            boolean rim=x<=minX+1||x>=maxX-1||z<=minZ+1||z>=maxZ-1;
            set(x,Y+9,z,rim?Material.SMOOTH_QUARTZ:Material.DEEPSLATE_TILES);
        }
        // Small copper bands and corner piers make each wing read as a separate volume.
        for(int x:new int[]{minX,minX+1,maxX-1,maxX}) {
            for(int y=Y+1;y<=Y+8;y++) set(x,y,minZ,Material.QUARTZ_PILLAR);
            set(x,Y+9,minZ,Material.CUT_COPPER);
        }
    }

    private void openSideWingConnections() {
        // Join the atrium to both side wings; the match-start terminal sits in the right wing.
        for(int x:new int[]{-16,-15,3,4}) {
            for(int y=Y+1;y<=Y+5;y++)
                for(int z=32;z<=36;z++) set(x,y,z,Material.AIR);
        }
        for(int z:new int[]{31,37}) {
            for(int x:new int[]{-16,-15,3,4})
                for(int y=Y+1;y<=Y+5;y++) set(x,y,z,Material.QUARTZ_PILLAR);
        }
        for(int z=32;z<=36;z++) for(int x:new int[]{-16,-15,3,4})
            set(x,Y+6,z,Material.CUT_COPPER);
    }

    private void buildMatchStartTerminal() {
        set(MATCH_START_X,Y,MATCH_START_Z,Material.GOLD_BLOCK);
        set(MATCH_START_X+1,Y,MATCH_START_Z,Material.POLISHED_BLACKSTONE_BRICKS);
        Block control=world.getBlockAt(MATCH_START_X,MATCH_START_Y,MATCH_START_Z);
        control.setType(Material.LEVER,false);
        Switch lever=(Switch)control.getBlockData();
        lever.setAttachedFace(FaceAttachable.AttachedFace.FLOOR);
        lever.setFacing(BlockFace.NORTH);
        control.setBlockData(lever,false);
        hologram(MATCH_START_X+0.5,Y+6,MATCH_START_Z+0.5,ChatColor.GOLD+"경기 시작");
        hologram(MATCH_START_X+0.5,Y+5,MATCH_START_Z+0.5,ChatColor.WHITE+"레버 우클릭 · 경기 시작");
        Block settings=world.getBlockAt(8,Y+1,MATCH_START_Z);
        settings.setType(Material.BARREL,false);
        hologram(8.5,Y+4,MATCH_START_Z+0.5,ChatColor.AQUA+"경기 설정");
        hologram(8.5,Y+3,MATCH_START_Z+0.5,ChatColor.WHITE+"통을 우클릭하여 콘텐츠 선택");
    }

    private void clearPreviousLobbyLayout() {
        for(var entity:world.getEntities()) {
            if(entity instanceof ArmorStand stand) stand.remove();
        }
        // The previous lobby was a generated void world; clear its full build volume before rebuilding.
        for(int x=-130;x<=130;x++) for(int z=-130;z<=130;z++) for(int y=45;y<=150;y++) {
            Block block=world.getBlockAt(x,y,z);
            if(block.getType()!=Material.AIR) block.setType(Material.AIR,false);
        }
    }
    private void buildTitlePavilion() {
        int cx=-31,cz=1;
        for(int x=cx-6;x<=cx+6;x++) for(int z=cz-6;z<=cz+6;z++) set(x,Y,z,Material.SMOOTH_QUARTZ);
        for(int dx:new int[]{-5,5}) for(int dz:new int[]{-5,5}) {
            for(int y=1;y<=7;y++) set(cx+dx,Y+y,cz+dz,Material.QUARTZ_PILLAR);
            set(cx+dx,Y+8,cz+dz,Material.SEA_LANTERN);
        }
        for(int x=cx-6;x<=cx+6;x++) for(int z=cz-6;z<=cz+6;z++)
            if(Math.abs(x-cx)==6||Math.abs(z-cz)==6) set(x,Y+8,z,Material.LIGHT_BLUE_STAINED_GLASS);
        set(cx,Y+1,cz,Material.AMETHYST_BLOCK); set(cx,Y+2,cz,Material.SEA_LANTERN);
    }
    private void buildCourse() {
        var pads=ParkourManager.coursePads();
        // Cut a narrow open-air channel beneath the route so the player cannot walk across the island floor.
        for(int i=0;i<pads.size()-1;i++) {
            ParkourManager.Pad a=pads.get(i), b=pads.get(i+1);
            int steps=Math.max(Math.abs(b.x()-a.x()),Math.abs(b.z()-a.z()));
            for(int s=0;s<=steps;s++) {
                double t=steps==0?0:s/(double)steps;
                int cx=(int)Math.round(a.x()+(b.x()-a.x())*t);
                int cz=(int)Math.round(a.z()+(b.z()-a.z())*t);
                for(int dx=-2;dx<=2;dx++) for(int dz=-2;dz<=2;dz++)
                    if(dx*dx+dz*dz<=6) for(int y=77;y<=100;y++)
                        set(cx+dx,y,cz+dz,Material.AIR);
            }
        }
        for(ParkourManager.Pad pad:pads) {
            for(int dx=-pad.radius();dx<=pad.radius();dx++) for(int dz=-pad.radius();dz<=pad.radius();dz++)
                set(pad.x()+dx,pad.y(),pad.z()+dz,
                    dx==0&&dz==0?pad.core():((dx+dz)&1)==0?Material.LIGHT_BLUE_CONCRETE:Material.QUARTZ_BLOCK);
        }
        // Launch deck: the timer does not start until the player jumps onto the emerald pad.
        for(int x=54;x<=56;x++) for(int z=-13;z<=-11;z++)
            set(x,Y,z,(x==54||x==56||z==-13||z==-11)?Material.POLISHED_DEEPSLATE:Material.SMOOTH_QUARTZ);
        set(55,Y+1,-13,Material.SEA_LANTERN);
        // Explicitly clear a player-sized passage ABOVE every jump segment.
        // Old lobby worlds are not regenerated from scratch, so previous vortex rings,
        // iron bars, walls and scaffolding can otherwise remain and physically block players.
        for(int i=0;i<pads.size()-1;i++) {
            ParkourManager.Pad a=pads.get(i), b=pads.get(i+1);
            int steps=Math.max(Math.abs(b.x()-a.x()),Math.abs(b.z()-a.z()));
            int lowY=Math.min(a.y(),b.y())+1;
            int highY=Math.max(a.y(),b.y())+4;
            for(int s=0;s<=steps;s++) {
                double t=steps==0?0:s/(double)steps;
                int cx=(int)Math.round(a.x()+(b.x()-a.x())*t);
                int cz=(int)Math.round(a.z()+(b.z()-a.z())*t);
                for(int dx=-1;dx<=1;dx++) for(int dz=-1;dz<=1;dz++)
                    for(int y=lowY;y<=highY;y++)
                        set(cx+dx,y,cz+dz,Material.AIR);
            }
        }
        // The jump path remains physically open. The overhead vortex landmark is kept
        // above the validated player-clearance envelope so it cannot recreate the old blocker.
        buildParkourLandmarks();
        buildParkourBoard();
    }

    private void buildParkourLandmarks() {
        // Purple overhead vortex ring: visual guidance only, five blocks above the highest pad.
        // It is deliberately not a collision obstacle in the playable jump corridor.
        int cx=63, cz=-4, ringY=109;
        for(int angle=0;angle<360;angle+=10) {
            double radians=Math.toRadians(angle);
            int x=cx+(int)Math.round(Math.cos(radians)*7.0);
            int z=cz+(int)Math.round(Math.sin(radians)*7.0);
            set(x,ringY,z,Material.AMETHYST_BLOCK);
            if(angle%30==0) {
                set(x,ringY+1,z,Material.PURPLE_STAINED_GLASS);
                set(x,ringY+2,z,Material.END_ROD);
            }
        }
        // Four luminous pylons frame the route without narrowing any landing or jump.
        for(int[] point:new int[][]{{52,-10},{74,-10},{52,2},{74,2}}) {
            set(point[0],106,point[1],Material.POLISHED_DEEPSLATE);
            set(point[0],107,point[1],Material.AMETHYST_BLOCK);
            set(point[0],108,point[1],Material.SEA_LANTERN);
        }
        hologram(63.5,114.0,-4.5,ChatColor.LIGHT_PURPLE+"회오리 구간");
        hologram(67.5,108.0,1.5,ChatColor.GOLD+"체크포인트 · 순서대로 점프");
    }

    private void buildParkourBoard() {
        parkourBoardLines.clear();
        Location boardCentre=new Location(world,49.5,106.0,-15.35);
        world.getChunkAt(boardCentre).load();
        for(var entity:world.getNearbyEntities(boardCentre,9.0,7.0,3.0))
            if(entity.getScoreboardTags().contains("city_parkour_record_board")) entity.remove();
        // Landscape-format high-contrast board: bright quartz frame, dark navy face.
        for(int x=44;x<=55;x++) for(int y=100;y<=112;y++) {
            boolean frame=x==44||x==55||y==100||y==112;
            set(x,y,-16,frame?Material.QUARTZ_BLOCK:Material.BLACK_CONCRETE);
        }
        for(int x=45;x<=54;x++) {
            set(x,109,-15,Material.SEA_LANTERN);
            set(x,102,-15,Material.CYAN_TERRACOTTA);
        }
        for(int y=111;y>=102;y--) {
            ArmorStand line=(ArmorStand)world.spawnEntity(new Location(world,49.5,y+0.15,-15.15),EntityType.ARMOR_STAND);
            line.setInvisible(true); line.setMarker(true); line.setGravity(false);
            line.setCustomNameVisible(true); line.setCustomName(ChatColor.WHITE+"기록을 불러오는 중...");
            line.setGlowing(true);
            line.setInvulnerable(true); line.setSilent(true);
            line.addScoreboardTag("city_parkour_record_board");
            parkourBoardLines.add(line);
        }
    }

    public void updateParkourBoard(List<String> lines) {
        if(world==null) return;
        if(parkourBoardLines.isEmpty()) buildParkourBoard();
        for(int i=0;i<parkourBoardLines.size();i++) {
            String value=i<lines.size()?lines.get(i):"";
            parkourBoardLines.get(i).setCustomName(value);
            parkourBoardLines.get(i).setCustomNameVisible(!value.isEmpty());
            parkourBoardLines.get(i).setGlowing(true);
        }
    }
    private void buildTrees() {
        int[][] positions={{-48,-28},{-48,25},{-39,43},{-20,49},{16,49},{43,37},{48,18},{48,-35},{23,-48},{-24,-47}};
        for(int[] p:positions) tree(p[0],Y+1,p[1],4);
    }
    private void tree(int x,int base,int z,int height) {
        for(int y=0;y<height;y++) set(x,base+y,z,Material.SPRUCE_LOG);
        BlockData data=Material.SPRUCE_LEAVES.createBlockData();
        if(data instanceof Leaves leaves) leaves.setPersistent(true);
        for(int y=height-2;y<=height+1;y++) {
            int radius=y==height+1?1:2;
            for(int dx=-radius;dx<=radius;dx++) for(int dz=-radius;dz<=radius;dz++)
                if(dx*dx+dz*dz<=radius*radius+1) world.getBlockAt(x+dx,base+y,z+dz).setBlockData(data,false);
        }
    }
    private void buildClouds() {
        Random r=new Random(0x434954594C4F4242L);
        for(int i=0;i<40;i++) {
            double a=2*Math.PI*i/40.0;
            int radius=78+r.nextInt(40),cx=(int)(Math.cos(a)*radius),cz=(int)(Math.sin(a)*radius);
            cloud(cx,66+r.nextInt(9),cz,6+r.nextInt(6),3,7+r.nextInt(6),r);
        }
        for(int i=0;i<22;i++) {
            double a=2*Math.PI*i/22.0;
            int radius=77+r.nextInt(35),cx=(int)(Math.cos(a)*radius),cz=(int)(Math.sin(a)*radius);
            cloud(cx,56+r.nextInt(6),cz,8,3,9,r);
        }
    }
    private void cloud(int cx,int cy,int cz,int rx,int ry,int rz,Random r) {
        for(int x=-rx;x<=rx;x++) for(int y=-ry;y<=ry;y++) for(int z=-rz;z<=rz;z++) {
            double n=x*x/(double)(rx*rx)+y*y/(double)(ry*ry)+z*z/(double)(rz*rz);
            if(n<=1&&r.nextDouble()>0.12) set(cx+x,cy+y,cz+z,r.nextInt(4)==0?Material.CALCITE:Material.WHITE_WOOL);
        }
    }
    private void buildHorizon() {
        Random r=new Random(0x4D4F554E5441494EL);
        // Overlapping broad ridges create a continuous mountain-and-forest horizon instead of isolated spikes.
        for(int i=0;i<52;i++) {
            double a=2*Math.PI*i/52.0;
            int radius=107+r.nextInt(5);
            int cx=(int)Math.round(Math.cos(a)*radius);
            int cz=(int)Math.round(Math.sin(a)*radius);
            int base=84+r.nextInt(6), height=29+r.nextInt(18), br=16+r.nextInt(4);
            for(int dy=0;dy<=height;dy++) {
                double taper=Math.sqrt(Math.max(0.03,1-dy/(double)(height+5)));
                int rx=Math.max(2,(int)(br*taper));
                int rz=Math.max(2,(int)((br+3)*taper));
                Material m=dy<6?Material.DEEPSLATE_TILES:dy<height*0.55?Material.TUFF:Material.STONE;
                for(int dx=-rx;dx<=rx;dx++) for(int dz=-rz;dz<=rz;dz++) {
                    double shape=dx*dx/(double)(rx*rx)+dz*dz/(double)(rz*rz);
                    if(shape<=1) set(cx+dx,base+dy,cz+dz,m);
                }
            }
            if((i&1)==0) {
                int treeRadius=radius-9;
                int tx=(int)Math.round(Math.cos(a)*treeRadius);
                int tz=(int)Math.round(Math.sin(a)*treeRadius);
                tree(tx,base+30,tz,5+r.nextInt(3));
            }
        }
    }
    private void hologram(double x,double y,double z,String text) {
        ArmorStand stand=(ArmorStand)world.spawnEntity(new Location(world,x,y,z),EntityType.ARMOR_STAND);
        stand.setInvisible(true); stand.setMarker(true); stand.setGravity(false);
        stand.setCustomNameVisible(true); stand.setCustomName(text); stand.setInvulnerable(true);
    }
    private void set(int x,int y,int z,Material material) { world.getBlockAt(x,y,z).setType(material,false); }

    public boolean isLobbyWorld(World other) { return world!=null&&other!=null&&world.getUID().equals(other.getUID()); }
    public boolean isReady() { return world!=null; }
    public World getWorld() { return world; }
    public String getWorldName() { return worldName; }
    public Location getSpawn() { return spawn==null?null:spawn.clone(); }
    public Location getParkourStart() {
        if(world==null) return null;
        ParkourManager.Pad p=ParkourManager.coursePads().get(0);
        return new Location(world,p.x()+0.5,p.y()+1,p.z()-2.5);
    }
    public boolean setSpawn(Location location) {
        if(location==null||!isLobbyWorld(location.getWorld())) return false;
        var feet=world.getBlockAt(location.getBlockX(),location.getBlockY(),location.getBlockZ());
        var head=world.getBlockAt(location.getBlockX(),location.getBlockY()+1,location.getBlockZ());
        var floor=world.getBlockAt(location.getBlockX(),location.getBlockY()-1,location.getBlockZ());
        if(!feet.isPassable()||!head.isPassable()||!floor.getType().isSolid()) return false;
        spawn=location.clone();
        var c=plugin.getConfig();
        c.set("lobby.spawn.x",spawn.getX()); c.set("lobby.spawn.y",spawn.getY()); c.set("lobby.spawn.z",spawn.getZ());
        c.set("lobby.spawn.yaw",spawn.getYaw()); c.set("lobby.spawn.pitch",spawn.getPitch());
        c.set("lobby.spawn-manual",true);
        plugin.saveConfig(); world.setSpawnLocation(spawn.getBlockX(),spawn.getBlockY(),spawn.getBlockZ());
        return true;
    }
    public void preparePlayer(Player player) {
        if(player==null||!player.isOnline()) return;
        player.setGameMode(GameMode.ADVENTURE); player.setFallDistance(0); player.setFoodLevel(20); player.setSaturation(20);
        plugin.getTitleManager().giveMenuItem(player); plugin.getTitleManager().apply(player);
    }
    @EventHandler(ignoreCancelled=true)
    public void onMatchStartControl(PlayerInteractEvent event) {
        if(event.getHand()!=EquipmentSlot.HAND||event.getAction()!=Action.RIGHT_CLICK_BLOCK) return;
        Block clicked=event.getClickedBlock();
        if(clicked==null||!isMatchStartControl(clicked)) return;
        event.setCancelled(true);
        Player player=event.getPlayer();
        if(plugin.getMatchManager().startCountdown()) {
            player.sendMessage(ChatColor.GREEN+"경기 카운트다운을 시작했습니다.");
            player.playSound(player.getLocation(),Sound.BLOCK_BEACON_ACTIVATE,0.8f,1.2f);
            return;
        }
        MatchState state=plugin.getMatchManager().getState();
        if(state==MatchState.COUNTDOWN) player.sendMessage(ChatColor.YELLOW+"이미 경기 카운트다운이 진행 중입니다.");
        else if(state!=MatchState.LOBBY) player.sendMessage(ChatColor.RED+"현재 경기가 진행 중이어서 시작할 수 없습니다.");
        else {
            int minimum=plugin.getConfig().getInt("match.minimum-players",2);
            player.sendMessage(ChatColor.RED+"경기 시작에는 최소 "+minimum+"명이 필요합니다. 플레이어가 모이면 다시 눌러 주세요.");
        }
    }
    private boolean isMatchStartControl(Block block) {
        return isLobbyWorld(block.getWorld())&&block.getType()==Material.LEVER
            &&block.getX()==MATCH_START_X&&block.getY()==MATCH_START_Y&&block.getZ()==MATCH_START_Z;
    }
    @EventHandler(ignoreCancelled=true)
    public void onDamage(EntityDamageEvent e) {
        if(e.getEntity() instanceof Player p&&isLobbyWorld(p.getWorld())) { e.setCancelled(true); p.setFallDistance(0); }
    }
    @EventHandler(ignoreCancelled=true)
    public void onFood(FoodLevelChangeEvent e) {
        if(e.getEntity() instanceof Player p&&isLobbyWorld(p.getWorld())) { e.setCancelled(true); p.setFoodLevel(20); }
    }
    @EventHandler(ignoreCancelled=true)
    public void onBreak(BlockBreakEvent e) { if(isLobbyWorld(e.getBlock().getWorld())) e.setCancelled(true); }
    @EventHandler(ignoreCancelled=true)
    public void onPlace(BlockPlaceEvent e) { if(isLobbyWorld(e.getBlock().getWorld())) e.setCancelled(true); }
}
