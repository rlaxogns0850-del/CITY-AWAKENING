package kr.cityawakening.core;

import org.bukkit.*;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

public final class LobbyManager implements Listener {
    private static final int Y=100, R=64;
    private final CityAwakeningPlugin plugin;
    private final String worldName;
    private World world;
    private Location spawn;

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
        if(!Files.exists(marker)) {
            build();
            try { Files.writeString(marker,"CITY: AWAKENING floating lobby v0.11.0\n"); }
            catch(IOException ex) { throw new IllegalStateException("Could not write lobby marker",ex); }
        }
        FileConfiguration c=plugin.getConfig();
        spawn=new Location(world,c.getDouble("lobby.spawn.x",0.5),c.getDouble("lobby.spawn.y",101),
            c.getDouble("lobby.spawn.z",0.5),(float)c.getDouble("lobby.spawn.yaw",180),
            (float)c.getDouble("lobby.spawn.pitch",0));
        world.setSpawnLocation(spawn.getBlockX(),spawn.getBlockY(),spawn.getBlockZ());
        world.save();
        plugin.getLogger().info("Lobby world prepared: "+worldName);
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
        for(int[] p:new int[][]{{0,-17},{17,0},{0,17},{-17,0}}) {
            set(p[0],Y+1,p[1],Material.SEA_LANTERN);
            set(p[0],Y+2,p[1],Material.LIGHT_BLUE_STAINED_GLASS);
        }
        // Arrival arch.
        for(int h=1;h<=12;h++) for(int x:new int[]{-9,-8,8,9}) {
            set(x,Y+h,-27,Material.QUARTZ_PILLAR); set(x,Y+h,-28,Material.CYAN_STAINED_GLASS);
        }
        for(int x=-9;x<=9;x++) set(x,Y+12,-27,Material.SMOOTH_QUARTZ);
        for(int x:new int[]{-19,19}) for(int z:new int[]{-19,19}) {
            for(int h=1;h<=13;h++) set(x,Y+h,z,Material.QUARTZ_PILLAR);
            set(x,Y+14,z,Material.SEA_LANTERN);
        }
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
        int minX=-23,maxX=11,minZ=19,maxZ=43;
        for(int x=minX;x<=maxX;x++) for(int z=minZ;z<=maxZ;z++) {
            boolean edge=x==minX||x==maxX||z==minZ||z==maxZ;
            set(x,Y,z,edge?Material.SMOOTH_QUARTZ:Material.POLISHED_ANDESITE);
            if(edge&&((x+z)&3)==0) set(x,Y+1,z,Material.SEA_LANTERN);
        }
        // Glass walls, white structural ribs, and an open north-facing entry.
        for(int y=Y+1;y<=Y+10;y++) {
            for(int x=minX;x<=maxX;x++) {
                boolean entry=(x>=-10&&x<=-2&&y<=Y+5);
                if(!entry) {
                    Material frontBack=(y>=Y+3&&y<=Y+8)?Material.LIGHT_BLUE_STAINED_GLASS:Material.LIGHT_GRAY_CONCRETE;
                    set(x,y,minZ,(x%6==0)?Material.QUARTZ_PILLAR:frontBack);
                    set(x,y,maxZ,(x%6==0)?Material.QUARTZ_PILLAR:frontBack);
                }
            }
            for(int z=minZ;z<=maxZ;z++) {
                Material side=(y>=Y+3&&y<=Y+8)?Material.CYAN_STAINED_GLASS:Material.LIGHT_GRAY_CONCRETE;
                set(minX,y,z,(z%6==0)?Material.QUARTZ_PILLAR:side);
                set(maxX,y,z,(z%6==0)?Material.QUARTZ_PILLAR:side);
            }
        }
        // Roof ring and recessed skylight.
        for(int x=minX-1;x<=maxX+1;x++) for(int z=minZ-1;z<=maxZ+1;z++) {
            boolean border=x<=minX+1||x>=maxX-1||z<=minZ+1||z>=maxZ-1;
            if(border) set(x,Y+11,z,Material.SMOOTH_QUARTZ);
            else if(x>=-14&&x<=2&&z>=25&&z<=37) set(x,Y+11,z,Material.LIGHT_BLUE_STAINED_GLASS);
            else set(x,Y+11,z,Material.GRAY_CONCRETE);
        }
        // Bright ceiling panels under the roof.
        for(int x=-18;x<=6;x+=6) for(int z=23;z<=41;z+=6) {
            set(x,Y+10,z,Material.SEA_LANTERN);
            set(x+1,Y+10,z,Material.SEA_LANTERN);
        }
        // Reception desk and a back-wall information display.
        for(int x=-10;x<=-2;x++) {
            set(x,Y+1,25,Material.BLACK_CONCRETE);
            set(x,Y+2,25,Material.SMOOTH_QUARTZ_SLAB);
            set(x,Y+3,25,Material.LIGHT_BLUE_STAINED_GLASS);
        }
        for(int x=-5;x<=1;x++) {
            set(x,Y+4,41,Material.BLACK_CONCRETE);
            set(x,Y+5,41,Material.CYAN_STAINED_GLASS);
        }
        set(-2,Y+2,25,Material.SEA_LANTERN);
        // Waiting seats on both sides of the central aisle.
        for(int z:new int[]{30,35,39}) {
            for(int x:new int[]{-18,-14,2,6}) {
                set(x,Y+1,z,Material.BLACKSTONE_STAIRS);
                set(x,Y+1,z+1,Material.BLACKSTONE_STAIRS);
                set(x,Y+2,z,Material.GRAY_CARPET);
                set(x,Y+2,z+1,Material.GRAY_CARPET);
            }
            for(int x:new int[]{-17,-13,3,7}) set(x,Y+1,z+2,Material.SMOOTH_QUARTZ_SLAB);
        }
        // A clear aisle links the entry to the service desk and title/parkour plaza.
        for(int x=-10;x<=-2;x++) for(int z=19;z<=29;z++) set(x,Y,z,Material.POLISHED_ANDESITE);
        for(int x=-7;x<=-5;x++) set(x,Y+1,22,Material.SEA_LANTERN);
        for(int x:new int[]{minX,maxX}) for(int z:new int[]{minZ,maxZ}) {
            for(int y=Y+1;y<=Y+12;y++) set(x,y,z,Material.QUARTZ_PILLAR);
            set(x,Y+12,z,Material.SEA_LANTERN);
        }
        hologram(-5.5,Y+7.0,24.5,ChatColor.AQUA+"안내 데스크");
        hologram(-5.5,Y+6.0,24.5,ChatColor.GRAY+"대기 / 경기 준비");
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
        for(int i=0;i<16;i++) {
            double a=2*Math.PI*i/16.0; int cx=(int)(Math.cos(a)*(103+r.nextInt(13)));
            int cz=(int)(Math.sin(a)*(103+r.nextInt(13)));
            int base=86+r.nextInt(9), height=28+r.nextInt(18), br=8+r.nextInt(7);
            for(int dy=0;dy<=height;dy++) {
                int radius=Math.max(1,(int)(br*(1-dy/(double)(height+4))));
                Material m=dy<7?Material.DEEPSLATE:dy<height*0.6?Material.TUFF:Material.STONE;
                for(int x=-radius;x<=radius;x++) for(int z=-radius;z<=radius;z++)
                    if(x*x+z*z<=radius*radius) set(cx+x,base+dy,cz+z,m);
            }
            tree(cx,base+height,cz,4);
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
        return new Location(world,p.x()+0.5,p.y()+1,p.z()+0.5);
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
        plugin.saveConfig(); world.setSpawnLocation(spawn.getBlockX(),spawn.getBlockY(),spawn.getBlockZ());
        return true;
    }
    public void preparePlayer(Player player) {
        if(player==null||!player.isOnline()) return;
        player.setGameMode(GameMode.ADVENTURE); player.setFallDistance(0); player.setFoodLevel(20); player.setSaturation(20);
        plugin.getTitleManager().giveMenuItem(player); plugin.getTitleManager().apply(player);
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
