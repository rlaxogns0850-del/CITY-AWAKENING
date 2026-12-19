package kr.cityawakening.core;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Stairs;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;

/**
 * Deterministic coordinate-based voxel city generator.
 * It only builds in a verified air volume and writes blocks in bounded batches.
 */
public final class CityMapBuilder implements Listener {
    private static final int MAP_SIZE = 448;
    private static final int HALF = MAP_SIZE / 2;
    private static final int HEIGHT = 60;
    private static final int BLOCKS_PER_TICK = 1200;

    private final CityAwakeningPlugin plugin;
    private BukkitTask task;
    private UUID owner;
    private CommandSender reporter;
    private World world;
    private Location returnLocation;
    private int ox, oy, oz;
    private int scanIndex;
    private int scanTotal = MAP_SIZE * MAP_SIZE * HEIGHT;
    private final List<Cuboid> jobs = new ArrayList<>();
    private int jobIndex;
    private int x, y, z;
    private long placed;
    private long plannedBlocks;
    private boolean scanning;
    private boolean previousAllowFlight;
    private boolean previousFlying;

    public CityMapBuilder(CityAwakeningPlugin plugin) { this.plugin = plugin; }

    public boolean isRunning() { return task != null; }

    @EventHandler
    public void onOwnerQuit(PlayerQuitEvent event) {
        if (owner != null && owner.equals(event.getPlayer().getUniqueId()))
            cancelBuild("건축 담당자가 로그아웃하여 작업을 중단했습니다.");
    }

    public boolean start(Player player) { return startInternal(player, player); }

    public boolean startFromConsole(CommandSender sender) { return startInternal(null, sender); }

    private boolean startInternal(Player player, CommandSender sender) {
        if (isRunning()) return false;
        reporter = sender;
        returnLocation = player == null ? null : player.getLocation();
        world = Bukkit.getWorld("city_build");
        if (world == null) {
            world = Bukkit.createWorld(new WorldCreator("city_build").generator(new CityVoidChunkGenerator()));
            if (world == null) {
                sender.sendMessage(ChatColor.RED + "전용 도시 월드(city_build)를 생성하지 못했습니다.");
                reporter = null;
                return false;
            }
        }
        if (Files.exists(world.getWorldFolder().toPath().resolve("CITY-AWAKENING-GENERATED"))) {
            sender.sendMessage(ChatColor.YELLOW + "도시는 이미 생성되어 있습니다. /city visit 으로 이동하세요.");
            reporter = null;
            return false;
        }
        if (player != null) {
            Location target = new Location(world, 0.5, 100.0, 0.5);
            if (!player.teleport(target)) {
                sender.sendMessage(ChatColor.RED + "도시 월드로 이동하지 못했습니다.");
                reporter = null;
                return false;
            }
        }
        world.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, false);
        world.setGameRule(GameRule.DO_WEATHER_CYCLE, false);
        world.setGameRule(GameRule.DO_MOB_SPAWNING, false);
        world.setTime(6000L);
        world.setStorm(false);
        world.setThundering(false);
        ox = 0;
        oz = 0;
        oy = 100;
        if (oy < world.getMinHeight() || oy + HEIGHT >= world.getMaxHeight()) {
            sender.sendMessage(ChatColor.RED + "현재 높이에서는 도시를 생성할 수 없습니다.");
            reporter = null;
            return false;
        }
        owner = player == null ? null : player.getUniqueId();
        if (player != null) {
            previousAllowFlight = player.getAllowFlight();
            previousFlying = player.isFlying();
            player.setAllowFlight(true);
            player.setFlying(true);
        }
        scanIndex = 0;
        jobIndex = 0;
        placed = 0;
        scanning = true;
        jobs.clear();
        buildPlan();
        plannedBlocks = jobs.stream().mapToLong(j ->
            (long)(j.x2-j.x1+1)*(j.y2-j.y1+1)*(j.z2-j.z1+1)).sum();
        sender.sendMessage(ChatColor.YELLOW + "도시 생성 전 448x448x60 공간을 검사합니다. 전체가 비어 있어야 진행됩니다.");
        task = new BukkitRunnable() {
            @Override public void run() {
                Player p = owner == null ? null : Bukkit.getPlayer(owner);
                if (owner != null && (p == null || !p.isOnline())) {
                    cancelBuild("실행한 관리자가 접속을 종료해 작업을 중단했습니다.");
                    return;
                }
                CommandSender notify = p != null ? p : reporter;
                if (scanning) {
                    int checked = 0;
                    while (scanIndex < scanTotal && checked < 8000) {
                        int i = scanIndex++;
                        int dx = i % MAP_SIZE - HALF;
                        int dz = (i / MAP_SIZE) % MAP_SIZE - HALF;
                        int dy = i / (MAP_SIZE * MAP_SIZE);
                        if (!world.getBlockAt(ox + dx, oy + dy, oz + dz).getType().isAir()) {
                            cancelBuild("건축 영역에 기존 블록이 있어 중단했습니다. 기존 도시 월드인지 확인하세요.");
                            return;
                        }
                        checked++;
                    }
                    if (scanIndex >= scanTotal) {
                        scanning = false;
                        if (!jobs.isEmpty()) resetCursor(jobs.get(0));
                        if (notify != null) notify.sendMessage(ChatColor.GREEN + "공간 검사 완료. 좌표 기반 도시 건축을 시작합니다.");
                    }
                    return;
                }
                int budget = BLOCKS_PER_TICK;
                while (budget > 0 && jobIndex < jobs.size()) {
                    Cuboid cuboid = jobs.get(jobIndex);
                    if (y > cuboid.y2) {
                        jobIndex++;
                        if (jobIndex < jobs.size()) resetCursor(jobs.get(jobIndex));
                        continue;
                    }
                    Block placedBlock = world.getBlockAt(ox + x, oy + y, oz + z);
                    placedBlock.setType(cuboid.material, false);
                    if (cuboid.material == Material.STONE_BRICK_STAIRS) {
                        BlockData stairData = placedBlock.getBlockData();
                        if (stairData instanceof Stairs stairs) {
                            stairs.setFacing(BlockFace.SOUTH);
                            stairs.setHalf(Bisected.Half.BOTTOM);
                            placedBlock.setBlockData(stairs, false);
                        }
                    }
                    placed++;
                    if (placed % 50000 == 0 && notify != null)
                        notify.sendMessage(ChatColor.GRAY + "도시 건축 진행: " + placed + " / " + plannedBlocks + " 블록");
                    budget--;
                    advance(cuboid);
                }
                if (jobIndex >= jobs.size()) {
                    cancel();
                    task = null;
                    if (notify != null)
                        notify.sendMessage(ChatColor.GREEN + "도시 1차 건축 완료. 배치 블록: " + placed + "개. 인게임 시각 검수는 별도로 필요합니다.");
                    if (p != null) {
                        p.teleport(new Location(world, 0.5, 103.0, 0.5));
                        restoreFlight(p);
                    }
                    world.setSpawnLocation(0, 101, 0);
                    try {
                        Files.writeString(world.getWorldFolder().toPath().resolve("CITY-AWAKENING-GENERATED"), "CITY: AWAKENING city map v0.10.0 - 448x448 mountain-forest-bounded");
                    } catch (IOException ex) {
                        plugin.getLogger().warning("Could not write city generation marker: " + ex.getMessage());
                    }
                    reporter = null;
                    owner = null;
                    returnLocation = null;
                    plugin.getLogger().info("City build completed in " + world.getName() + " at " + ox + "," + oy + "," + oz + "; map=448x448; blocks=" + placed);
                }
            }
        }.runTaskTimer(plugin, 1L, 1L);
        return true;
    }

    public boolean visit(Player player) {
        World city = Bukkit.getWorld("city_build");
        if (city == null) city = Bukkit.createWorld(new WorldCreator("city_build").generator(new CityVoidChunkGenerator()));
        if (city == null || !Files.exists(city.getWorldFolder().toPath().resolve("CITY-AWAKENING-GENERATED"))) {
            player.sendMessage(ChatColor.RED + "완성된 도시 월드를 찾지 못했습니다.");
            return false;
        }
        Location spawn = city.getSpawnLocation();
        return player.teleport(new Location(city, spawn.getX() + 0.5, Math.max(101, spawn.getY()), spawn.getZ() + 0.5));
    }

    public void cancelBuild(String reason) {
        if (task != null) { task.cancel(); task = null; }
        Player p = owner == null ? null : Bukkit.getPlayer(owner);
        if (p != null) {
            if (returnLocation != null && p.getWorld().equals(world)) p.teleport(returnLocation);
            restoreFlight(p);
        }
        if (reporter != null) reporter.sendMessage(ChatColor.RED + reason);
        reporter = null;
        owner = null;
        returnLocation = null;
        plugin.getLogger().warning("City build stopped: " + reason);
    }

    private void restoreFlight(Player p) {
        p.setFlying(previousFlying && previousAllowFlight);
        p.setAllowFlight(previousAllowFlight);
    }

    private void resetCursor(Cuboid c) { x = c.x1; y = c.y1; z = c.z1; }

    private void advance(Cuboid c) {
        x++;
        if (x > c.x2) { x = c.x1; z++; }
        if (z > c.z2) { z = c.z1; y++; }
    }

    private void box(int x1, int y1, int z1, int x2, int y2, int z2, Material m) {
        jobs.add(new Cuboid(x1, y1, z1, x2, y2, z2, m));
    }

    private void buildPlan() {
        // Compact, player-scaled city streets: 9-block main carriageway,
        // 5-block district streets and 5-block perimeter avenues with narrow sidewalks.
        box(-224,0,-224,223,0,223,Material.STONE);
        box(-4,0,-224,4,0,223,Material.BLACK_CONCRETE);
        box(-224,0,-4,223,0,4,Material.BLACK_CONCRETE);
        box(-6,0,-224,-5,0,223,Material.LIGHT_GRAY_CONCRETE);
        box(5,0,-224,6,0,223,Material.LIGHT_GRAY_CONCRETE);
        box(-224,0,-6,223,0,-5,Material.LIGHT_GRAY_CONCRETE);
        box(-224,0,5,223,0,6,Material.LIGHT_GRAY_CONCRETE);
        // Secondary district streets: 5 blocks of road and 2-block pavements.
        box(-67,0,-192,-63,0,191,Material.GRAY_CONCRETE);
        box(63,0,-192,67,0,191,Material.GRAY_CONCRETE);
        box(-192,0,-67,191,0,-63,Material.GRAY_CONCRETE);
        box(-192,0,63,191,0,67,Material.GRAY_CONCRETE);
        box(-70,0,-192,-68,0,191,Material.LIGHT_GRAY_CONCRETE);
        box(-62,0,-192,-61,0,191,Material.LIGHT_GRAY_CONCRETE);
        box(61,0,-192,62,0,191,Material.LIGHT_GRAY_CONCRETE);
        box(68,0,-192,70,0,191,Material.LIGHT_GRAY_CONCRETE);
        box(-192,0,-70,191,0,-68,Material.LIGHT_GRAY_CONCRETE);
        box(-192,0,-62,191,0,-61,Material.LIGHT_GRAY_CONCRETE);
        box(-192,0,61,191,0,62,Material.LIGHT_GRAY_CONCRETE);
        box(-192,0,68,191,0,70,Material.LIGHT_GRAY_CONCRETE);
        // A compact civic plaza remains the central landmark and meeting point.
        box(-30,0,-30,30,0,30,Material.SMOOTH_STONE);
        box(-28,0,-28,28,0,28,Material.POLISHED_ANDESITE);
        // Perimeter avenues are only 5 blocks wide; two-block pavements frame them.
        box(-147,0,-192,-143,0,191,Material.GRAY_CONCRETE);
        box(143,0,-192,147,0,191,Material.GRAY_CONCRETE);
        box(-192,0,-147,191,0,-143,Material.GRAY_CONCRETE);
        box(-192,0,143,191,0,147,Material.GRAY_CONCRETE);
        box(-150,0,-192,-148,0,191,Material.LIGHT_GRAY_CONCRETE);
        box(-142,0,-192,-141,0,191,Material.LIGHT_GRAY_CONCRETE);
        box(141,0,-192,142,0,191,Material.LIGHT_GRAY_CONCRETE);
        box(148,0,-192,150,0,191,Material.LIGHT_GRAY_CONCRETE);
        box(-192,0,-150,191,0,-148,Material.LIGHT_GRAY_CONCRETE);
        box(-192,0,-142,191,0,-141,Material.LIGHT_GRAY_CONCRETE);
        box(-192,0,141,191,0,142,Material.LIGHT_GRAY_CONCRETE);
        box(-192,0,148,191,0,150,Material.LIGHT_GRAY_CONCRETE);
        for (int i=-184;i<=184;i+=10) {
            box(-146,0,i,-144,0,i+2,Material.WHITE_CONCRETE);
            box(144,0,i,146,0,i+2,Material.WHITE_CONCRETE);
            box(i,0,-146,i+2,0,-144,Material.WHITE_CONCRETE);
            box(i,0,144,i+2,0,146,Material.WHITE_CONCRETE);
        }
        for (int i=-216;i<=216;i+=12) {
            box(-1,0,i,-1,0,i+2,Material.WHITE_CONCRETE);
            box(1,0,i,1,0,i+2,Material.WHITE_CONCRETE);
            box(i,0,-1,i+2,0,-1,Material.WHITE_CONCRETE);
            box(i,0,1,i+2,0,1,Material.WHITE_CONCRETE);
        }
        // The central landmark is now a recognizable three-floor high school,
        // inspired by the classic MinGo urban map rather than a generic office hub.
        building(-60,-58,-24,-37,3,BuildingStyle.SCHOOL,Material.SMOOTH_QUARTZ,Material.WHITE_STAINED_GLASS,Material.LIGHT_GRAY_CONCRETE);
        for (int f=1;f<=3;f++) schoolFloor(-57,-55,-27,-40,f);
        schoolCampusDetails();
        // NW office tower: 7 floors.
        building(-105,-105,-78,-78,7,BuildingStyle.OFFICE,Material.GRAY_CONCRETE,Material.LIGHT_BLUE_STAINED_GLASS,Material.SMOOTH_STONE);
        for (int f=1;f<=7;f++) officeFloor(-102,-102,-81,-81,f);
        // NE shopping and food hall: 2 floors.
        building(78,-105,113,-80,2,BuildingStyle.RETAIL,Material.WHITE_CONCRETE,Material.CYAN_STAINED_GLASS,Material.SMOOTH_STONE);
        shopFloor(81,-102,110,-83,1);
        shopFloor(81,-102,110,-83,2);
        // SW residential block: 5 floors.
        building(-112,78,-83,103,5,BuildingStyle.RESIDENTIAL,Material.LIGHT_GRAY_CONCRETE,Material.LIGHT_BLUE_STAINED_GLASS,Material.SMOOTH_STONE);
        for (int f=1;f<=5;f++) apartmentFloor(-109,81,-86,100,f);
        // SE research / medical center: 4 floors.
        building(78,78,109,105,4,BuildingStyle.MEDICAL,Material.QUARTZ_BLOCK,Material.TINTED_GLASS,Material.SMOOTH_STONE);
        for (int f=1;f<=4;f++) labFloor(81,81,106,102,f);
        // West parking garage: 3 levels.
        building(-116,-35,-82,-18,3,BuildingStyle.PARKING,Material.GRAY_CONCRETE,Material.BLACK_STAINED_GLASS,Material.STONE);
        for (int f=1;f<=3;f++) garageFloor(-113,-32,-85,-18,f);
        // East security / utilities.
        building(82,15,109,39,3,BuildingStyle.SECURITY,Material.DEEPSLATE_TILES,Material.CYAN_STAINED_GLASS,Material.SMOOTH_STONE);
        for (int f=1;f<=3;f++) controlFloor(85,18,106,36,f);
        // Existing central district and compact streets remain inside the expanded 448x448 arena.
        // Inner north-west office and north-east residential towers.
        building(-56,-112,-27,-84,4,BuildingStyle.OFFICE,Material.WHITE_CONCRETE,Material.CYAN_STAINED_GLASS,Material.SMOOTH_STONE);
        for (int f=1;f<=4;f++) officeFloor(-53,-109,-30,-87,f);
        building(23,-112,54,-84,5,BuildingStyle.RESIDENTIAL,Material.LIGHT_GRAY_CONCRETE,Material.LIGHT_BLUE_STAINED_GLASS,Material.SMOOTH_STONE);
        for (int f=1;f<=5;f++) apartmentFloor(26,-109,51,-87,f);

        // Outer north-west shopping block and north-east utility building.
        building(-119,-58,-88,-39,3,BuildingStyle.RETAIL,Material.WHITE_CONCRETE,Material.CYAN_STAINED_GLASS,Material.SMOOTH_STONE);
        for (int f=1;f<=3;f++) shopFloor(-116,-55,-91,-42,f);
        building(78,-56,109,-28,4,BuildingStyle.SECURITY,Material.DEEPSLATE_TILES,Material.TINTED_GLASS,Material.SMOOTH_STONE);
        for (int f=1;f<=4;f++) controlFloor(81,-53,106,-31,f);

        // Outer south-west market, south-east apartment tower and inner south blocks.
        building(-119,23,-88,54,3,BuildingStyle.RETAIL,Material.WHITE_CONCRETE,Material.CYAN_STAINED_GLASS,Material.SMOOTH_STONE);
        for (int f=1;f<=3;f++) shopFloor(-116,26,-91,51,f);
        building(23,76,54,108,5,BuildingStyle.RESIDENTIAL,Material.LIGHT_GRAY_CONCRETE,Material.LIGHT_BLUE_STAINED_GLASS,Material.SMOOTH_STONE);
        for (int f=1;f<=5;f++) apartmentFloor(26,79,51,105,f);
        building(-56,23,-31,44,4,BuildingStyle.OFFICE,Material.GRAY_CONCRETE,Material.LIGHT_BLUE_STAINED_GLASS,Material.SMOOTH_STONE);
        for (int f=1;f<=4;f++) officeFloor(-53,26,-34,41,f);
        building(31,23,56,44,4,BuildingStyle.LAB,Material.QUARTZ_BLOCK,Material.TINTED_GLASS,Material.SMOOTH_STONE);
        for (int f=1;f<=4;f++) labFloor(34,26,53,41,f);
        building(-56,76,-27,108,3,BuildingStyle.RESIDENTIAL,Material.QUARTZ_BLOCK,Material.CYAN_STAINED_GLASS,Material.SMOOTH_STONE);
        for (int f=1;f<=3;f++) apartmentFloor(-53,79,-30,105,f);

        // East-side commercial frontage completes the lower avenue block.
        building(78,45,109,58,2,BuildingStyle.RETAIL,Material.WHITE_CONCRETE,Material.CYAN_STAINED_GLASS,Material.SMOOTH_STONE);
        shopFloor(81,48,106,55,1);
        shopFloor(81,48,106,55,2);

        // New outer district buildings: a continuous playable ring, not an empty border expansion.
        // North outer district.
        building(-184,-184,-154,-154,4,BuildingStyle.MUSEUM,Material.SMOOTH_QUARTZ,Material.LIGHT_BLUE_STAINED_GLASS,Material.SMOOTH_STONE);
        for (int f=1;f<=4;f++) museumFloor(-181,-181,-157,-157,f);
        // Four-floor cinema landmark with a red marquee and a dark auditorium.
        building(23,-184,54,-154,4,BuildingStyle.CINEMA,Material.BLACK_CONCRETE,Material.BLACK_STAINED_GLASS,Material.SMOOTH_STONE);
        for (int f=1;f<=4;f++) cinemaFloor(26,-181,51,-157,f);
        building(154,-184,184,-154,7,BuildingStyle.RESIDENTIAL,Material.LIGHT_GRAY_CONCRETE,Material.LIGHT_BLUE_STAINED_GLASS,Material.SMOOTH_STONE);
        for (int f=1;f<=7;f++) apartmentFloor(157,-181,181,-157,f);
        building(108,-184,133,-157,3,BuildingStyle.SECURITY,Material.DEEPSLATE_TILES,Material.TINTED_GLASS,Material.SMOOTH_STONE);
        for (int f=1;f<=3;f++) controlFloor(111,-181,130,-160,f);

        // West and east outer district landmarks.
        // The west-side medical landmark has hospital wards and an ambulance drop-off.
        building(-184,-58,-154,-28,4,BuildingStyle.MEDICAL,Material.QUARTZ_BLOCK,Material.CYAN_STAINED_GLASS,Material.SMOOTH_STONE);
        for (int f=1;f<=4;f++) hospitalFloor(-181,-55,-157,-31,f);
        ambulanceBay();
        building(154,-58,184,-28,5,BuildingStyle.HOTEL,Material.SMOOTH_QUARTZ,Material.CYAN_STAINED_GLASS,Material.SMOOTH_STONE);
        for (int f=1;f<=5;f++) hotelFloor(157,-55,181,-31,f);
        building(-140,-58,-121,-28,3,BuildingStyle.ARCADE,Material.PURPLE_CONCRETE,Material.MAGENTA_STAINED_GLASS,Material.SMOOTH_STONE);
        for (int f=1;f<=3;f++) arcadeFloor(-137,-55,-124,-31,f);
        building(118,-58,138,-28,4,BuildingStyle.OFFICE,Material.GRAY_CONCRETE,Material.LIGHT_BLUE_STAINED_GLASS,Material.SMOOTH_STONE);
        for (int f=1;f<=4;f++) officeFloor(121,-55,135,-31,f);

        // South outer district.
        // A gated two-floor mansion replaces another repetitive apartment block.
        building(-181,158,-157,181,2,BuildingStyle.MANSION,Material.SANDSTONE,Material.WHITE_STAINED_GLASS,Material.SMOOTH_SANDSTONE);
        for (int f=1;f<=2;f++) mansionFloor(-178,161,-160,178,f);
        mansionCompound();
        building(23,154,54,184,4,BuildingStyle.MEDICAL,Material.QUARTZ_BLOCK,Material.TINTED_GLASS,Material.SMOOTH_STONE);
        for (int f=1;f<=4;f++) labFloor(26,157,51,181,f);
        building(154,154,184,184,3,BuildingStyle.FIRE_STATION,Material.RED_CONCRETE,Material.TINTED_GLASS,Material.SMOOTH_STONE);
        for (int f=1;f<=3;f++) fireStationFloor(157,157,181,181,f);
        building(108,157,133,184,6,BuildingStyle.OFFICE,Material.GRAY_CONCRETE,Material.LIGHT_BLUE_STAINED_GLASS,Material.SMOOTH_STONE);
        for (int f=1;f<=6;f++) officeFloor(111,160,130,181,f);

        // Small detached homes create the recognizable low-rise residential lanes
        // found around the school, apartments and civic landmarks in MinGo-style cities.
        smallHouse(-139,-181,-128,-168,Material.WHITE_CONCRETE,Material.RED_TERRACOTTA,Material.DARK_OAK_PLANKS);
        smallHouse(-125,-181,-114,-168,Material.LIGHT_BLUE_CONCRETE,Material.SPRUCE_PLANKS,Material.SMOOTH_STONE);
        smallHouse(-111,-181,-100,-168,Material.YELLOW_CONCRETE,Material.BRICKS,Material.OAK_PLANKS);
        smallHouse(-139,168,-128,181,Material.LIGHT_GRAY_CONCRETE,Material.DARK_OAK_PLANKS,Material.SMOOTH_STONE);
        smallHouse(-125,168,-114,181,Material.PINK_CONCRETE,Material.BRICKS,Material.OAK_PLANKS);
        smallHouse(-111,168,-100,181,Material.WHITE_CONCRETE,Material.SPRUCE_PLANKS,Material.DARK_OAK_PLANKS);

        // Two sheltered bus stops turn the avenues into believable public streets.
        busStop(-75,-28);
        busStop(75,28);

        // Outer ring street lighting, kept clear of the building footprints.
        for (int q=-176;q<=176;q+=32) {
            lamp(-153,q); lamp(153,q); lamp(q,-153); lamp(q,153);
        }

        // Alley service kiosks.
        kiosk(-52,-74); kiosk(52,-52); kiosk(-52,52); kiosk(52,52);
        // Street lights: poles with bright heads; no flowers or foliage.
        for (int q=-112;q<=112;q+=32) {
            if (Math.abs(q)<32) continue;
            lamp(-18,q); lamp(18,q); lamp(q,-18); lamp(q,18);
        }
        buildMountainForestRing();
    }

    /**
     * A natural, continuous skyline closes every side of the 448x448 arena.
     * The 29-building district ends at |x/z|=184; the tree belt starts outside it,
     * and stepped ridges rise behind the trees without blocking the playable city.
     */
    private void buildMountainForestRing() {
        box(-224,0,-224,223,0,-185,Material.GRASS_BLOCK);
        box(-224,0,185,223,0,223,Material.GRASS_BLOCK);
        box(-224,0,-184,-185,0,184,Material.GRASS_BLOCK);
        box(185,0,-184,223,0,184,Material.GRASS_BLOCK);
        for (int along=-224; along<=218; along+=6) {
            buildRidgeSegment(along, true, true);
            buildRidgeSegment(along, true, false);
            buildRidgeSegment(along, false, true);
            buildRidgeSegment(along, false, false);
        }
        for (int along=-214; along<=210; along+=12) {
            int height = 9 + Math.floorMod(along * 13 + 41, 5);
            forestTree(along, -188, height);
            forestTree(along, 188, height + 1);
            forestTree(-188, along, height + 2);
            forestTree(188, along, height);
        }
        // A second staggered tree line breaks up the slope and blocks distant void views.
        for (int along=-208; along<=204; along+=18) {
            forestTree(along + 3, -196, 11 + Math.floorMod(along, 4));
            forestTree(along - 2, 196, 10 + Math.floorMod(along * 3, 5));
            forestTree(-196, along + 2, 12 + Math.floorMod(along * 5, 4));
            forestTree(196, along - 3, 10 + Math.floorMod(along * 7, 5));
        }
    }

    /** north/south or west/east stepped mountain rows, built in deterministic six-block segments. */
    private void buildRidgeSegment(int along, boolean northSouth, boolean negativeSide) {
        int end = Math.min(223, along + 5);
        for (int depth=0; depth<=29; depth++) {
            int h = 24 + depth + Math.floorMod(along * 7 + depth * 11 + (negativeSide ? 3 : 9), 5);
            int a1, a2, b1, b2;
            if (northSouth) {
                a1 = along; a2 = end;
                int z = negativeSide ? -194 - depth : 194 + depth;
                b1 = z; b2 = z;
            } else {
                b1 = along; b2 = end;
                int x = negativeSide ? -194 - depth : 194 + depth;
                a1 = x; a2 = x;
            }
            Material rock = (depth % 7 == 0) ? Material.ANDESITE
                : (depth % 5 == 0 ? Material.COBBLESTONE : Material.STONE);
            if (h > 3) box(a1,1,b1,a2,h-3,b2,rock);
            box(a1,h-2,b1,a2,h-1,b2,Material.DIRT);
            box(a1,h,b1,a2,h,b2,Material.GRASS_BLOCK);
        }
    }

    private void forestTree(int x, int z, int height) {
        box(x,1,z,x,height,z,Material.SPRUCE_LOG);
        for (int layer=0; layer<5; layer++) {
            int y = height - 4 + layer;
            int radius = Math.max(1, 3 - layer / 2);
            box(x-radius,y,z-radius,x+radius,y+1,z+radius,Material.SPRUCE_LEAVES);
        }
        box(x,height+1,z,x,height+2,z,Material.SPRUCE_LEAVES);
    }

    private enum BuildingStyle {
        HUB, OFFICE, RETAIL, RESIDENTIAL, MEDICAL, PARKING, SECURITY, LAB,
        SCHOOL, MANSION, CINEMA, MUSEUM, FIRE_STATION, HOTEL, ARCADE
    }

    private Material styleAccent(BuildingStyle style) {
        return switch (style) {
            case HUB -> Material.CYAN_CONCRETE;
            case OFFICE -> Material.ORANGE_TERRACOTTA;
            case RETAIL -> Material.YELLOW_CONCRETE;
            case RESIDENTIAL -> Material.LIGHT_BLUE_CONCRETE;
            case MEDICAL -> Material.RED_CONCRETE;
            case PARKING -> Material.YELLOW_CONCRETE;
            case SECURITY -> Material.BLACK_CONCRETE;
            case LAB -> Material.LIGHT_BLUE_CONCRETE;
            case SCHOOL -> Material.GREEN_CONCRETE;
            case MANSION -> Material.DARK_OAK_PLANKS;
            case CINEMA -> Material.RED_CONCRETE;
            case MUSEUM -> Material.PURPLE_CONCRETE;
            case FIRE_STATION -> Material.RED_CONCRETE;
            case HOTEL -> Material.GOLD_BLOCK;
            case ARCADE -> Material.MAGENTA_CONCRETE;
        };
    }

    private Material styleBand(BuildingStyle style) {
        return switch (style) {
            case HUB -> Material.LIGHT_GRAY_CONCRETE;
            case OFFICE -> Material.POLISHED_DEEPSLATE;
            case RETAIL -> Material.WHITE_CONCRETE;
            case RESIDENTIAL -> Material.SMOOTH_QUARTZ;
            case MEDICAL -> Material.WHITE_CONCRETE;
            case PARKING -> Material.GRAY_CONCRETE;
            case SECURITY -> Material.DEEPSLATE_TILES;
            case LAB -> Material.QUARTZ_BLOCK;
            case SCHOOL -> Material.SMOOTH_QUARTZ;
            case MANSION -> Material.DARK_OAK_PLANKS;
            case CINEMA -> Material.BLACK_CONCRETE;
            case MUSEUM -> Material.POLISHED_ANDESITE;
            case FIRE_STATION -> Material.RED_NETHER_BRICKS;
            case HOTEL -> Material.SMOOTH_QUARTZ;
            case ARCADE -> Material.PURPLE_CONCRETE;
        };
    }

    private int styleWindowStep(BuildingStyle style) {
        return switch (style) {
            case HUB, MEDICAL -> 4;
            case OFFICE, RESIDENTIAL -> 5;
            case RETAIL, SECURITY -> 7;
            case PARKING -> 6;
            case LAB -> 3;
            case SCHOOL -> 4;
            case MANSION -> 6;
            case CINEMA -> 5;
            case MUSEUM -> 6;
            case FIRE_STATION -> 5;
            case HOTEL -> 4;
            case ARCADE -> 4;
        };
    }

    private int styleWindowWidth(BuildingStyle style) {
        return switch (style) {
            case HUB, MEDICAL -> 2;
            case OFFICE, LAB -> 2;
            case RETAIL, RESIDENTIAL, PARKING -> 3;
            case SECURITY -> 1;
            case SCHOOL, MANSION -> 2;
            case CINEMA -> 3;
            case MUSEUM -> 2;
            case FIRE_STATION -> 3;
            case HOTEL -> 2;
            case ARCADE -> 2;
        };
    }

    private void building(int x1,int z1,int x2,int z2,int floors,BuildingStyle style,
                          Material wall,Material glass,Material floor) {
        Material accent = styleAccent(style);
        Material band = styleBand(style);
        int designVariant = Math.floorMod(x1 * 31 + z1 * 17 + floors * 13, 4);
        int windowStep = Math.max(3, styleWindowStep(style) + designVariant - 1);
        int windowWidth = styleWindowWidth(style);
        int facadeFinStep = switch (style) {
            case HUB -> 8;
            case OFFICE -> 5;
            case RETAIL -> 10;
            case RESIDENTIAL -> 7;
            case MEDICAL -> 6;
            case PARKING -> 9;
            case SECURITY -> 5;
            case LAB -> 4;
            case SCHOOL -> 6;
            case MANSION -> 8;
            case CINEMA -> 7;
            case MUSEUM -> 6;
            case FIRE_STATION -> 5;
            case HOTEL -> 6;
            case ARCADE -> 4;
        };
        facadeFinStep += designVariant;

        box(x1,0,z1,x2,0,z2,Material.DEEPSLATE_TILES);
        for(int f=0;f<floors;f++) {
            int fy=1+f*6;
            box(x1,fy,z1,x2,fy,z2,floor);
            box(x1,fy+1,z1,x2,fy+4,z1,wall);
            box(x1,fy+1,z2,x2,fy+4,z2,wall);
            box(x1,fy+1,z1,x1,fy+4,z2,wall);
            box(x2,fy+1,z1,x2,fy+4,z2,wall);

            // Each building family has its own window rhythm and glazing width.
            for(int wx=x1+2;wx+windowWidth<x2-1;wx+=windowStep) {
                box(wx,fy+2,z1,wx+windowWidth,fy+3,z1,glass);
                box(wx,fy+2,z2,wx+windowWidth,fy+3,z2,glass);
            }
            for(int wz=z1+2;wz+windowWidth<z2-1;wz+=windowStep) {
                box(x1,fy+2,wz,x1,fy+3,wz+windowWidth,glass);
                box(x2,fy+2,wz,x2,fy+3,wz+windowWidth,glass);
            }

            // Deep corner piers, family-specific floor bands and vertical fins make
            // the silhouettes legible from street level instead of repeating one shell.
            box(x1+1,fy+1,z1,x1+1,fy+4,z1,accent);
            box(x2-1,fy+1,z1,x2-1,fy+4,z1,accent);
            box(x1+1,fy+1,z2,x1+1,fy+4,z2,accent);
            box(x2-1,fy+1,z2,x2-1,fy+4,z2,accent);
            box(x1+1,fy+4,z1,x2-1,fy+4,z1,band);
            box(x1+1,fy+4,z2,x2-1,fy+4,z2,band);
            box(x1,fy+4,z1+1,x1,fy+4,z2-1,band);
            box(x2,fy+4,z1+1,x2,fy+4,z2-1,band);
            for(int finX=x1+4;finX<x2-2;finX+=facadeFinStep)
                box(finX,fy+1,z1,finX,fy+4,z1,accent);
            for(int finX=x1+4;finX<x2-2;finX+=facadeFinStep)
                box(finX,fy+1,z2,finX,fy+4,z2,accent);

            // Continuous facade fascia closes the one-block void between floors.
            box(x1,fy+5,z1,x2,fy+5,z1,band);
            box(x1,fy+5,z2,x2,fy+5,z2,band);
            box(x1,fy+5,z1,x1,fy+5,z2,band);
            box(x2,fy+5,z1,x2,fy+5,z2,band);

            // Continuous bright ceiling and flush recessed lighting preserve
            // the clean walkable interior from the previous city revision.
            box(x1+1,fy+5,z1+1,x2-1,fy+5,z2-1,Material.SMOOTH_QUARTZ);
            for(int lx=x1+3;lx<x2-2;lx+=6)
                for(int lz=z1+3;lz<z2-2;lz+=6)
                    box(lx,fy+5,lz,lx+1,fy+5,lz+1,Material.SEA_LANTERN);

            // Distinct street-facing details by building purpose.
            switch (style) {
                case HUB -> {
                    if (f == 0) {
                        box(x1+3,fy+4,z1-2,x2-3,fy+4,z1-1,Material.CYAN_STAINED_GLASS);
                        box(x1+4,fy+1,z1-1,x1+4,fy+4,z1-1,Material.IRON_BLOCK);
                        box(x2-4,fy+1,z1-1,x2-4,fy+4,z1-1,Material.IRON_BLOCK);
                    }
                }
                case OFFICE -> {
                    for (int fx=x1+5;fx<x2-3;fx+=8)
                        box(fx,fy+1,z1-1,fx,fy+4,z1-1,Material.POLISHED_DEEPSLATE);
                }
                case RETAIL -> {
                    if (f == 0) {
                        box(x1+2,fy+4,z1-2,x2-2,fy+4,z1-1,Material.YELLOW_CONCRETE);
                        box(x1+3,fy+1,z1-1,x1+3,fy+3,z1-1,Material.IRON_BARS);
                        box(x2-3,fy+1,z1-1,x2-3,fy+3,z1-1,Material.IRON_BARS);
                        int signX=(x1+x2)/2;
                        box(signX-3,fy+2,z1-1,signX+3,fy+3,z1-1,Material.BLACK_CONCRETE);
                        box(signX-1,fy+2,z1-1,signX+1,fy+2,z1-1,Material.YELLOW_CONCRETE);
                    }
                }
                case RESIDENTIAL -> {
                    if (f % 2 == 0) {
                        int balconyLeft=x1+3;
                        int balconyRight=x2-7;
                        box(balconyLeft,fy+1,z1-2,balconyLeft+3,fy+1,z1,Material.SMOOTH_STONE_SLAB);
                        box(balconyLeft,fy+2,z1-2,balconyLeft+3,fy+2,z1-2,Material.IRON_BARS);
                        box(balconyLeft,fy+2,z1-2,balconyLeft,fy+2,z1,Material.IRON_BARS);
                        box(balconyLeft+3,fy+2,z1-2,balconyLeft+3,fy+2,z1,Material.IRON_BARS);
                        box(balconyRight,fy+1,z1-2,balconyRight+3,fy+1,z1,Material.SMOOTH_STONE_SLAB);
                        box(balconyRight,fy+2,z1-2,balconyRight+3,fy+2,z1-2,Material.IRON_BARS);
                        box(balconyRight,fy+2,z1-2,balconyRight,fy+2,z1,Material.IRON_BARS);
                        box(balconyRight+3,fy+2,z1-2,balconyRight+3,fy+2,z1,Material.IRON_BARS);
                    }
                }
                case MEDICAL -> {
                    box(x1+2,fy+1,z2-1,x2-2,fy+1,z2-1,Material.WHITE_CONCRETE);
                    if (f == 0) {
                        int signX=(x1+x2)/2;
                        box(signX-2,fy+2,z1-1,signX+2,fy+4,z1-1,Material.WHITE_CONCRETE);
                        box(signX,fy+2,z1-1,signX,fy+4,z1-1,Material.RED_CONCRETE);
                        box(signX-2,fy+3,z1-1,signX+2,fy+3,z1-1,Material.RED_CONCRETE);
                    }
                }
                case PARKING -> {
                    box(x1+2,fy+1,z1,x2-2,fy+1,z1,Material.YELLOW_CONCRETE);
                    for(int fx=x1+4;fx<x2-2;fx+=6)
                        box(fx,fy+1,z2,fx,fy+3,z2,Material.IRON_BARS);
                }
                case SECURITY -> {
                    box(x1+2,fy+1,z1,x1+2,fy+4,z1,Material.BLACK_CONCRETE);
                    box(x2-2,fy+1,z1,x2-2,fy+4,z1,Material.BLACK_CONCRETE);
                    box(x1+2,fy+1,z2,x1+2,fy+4,z2,Material.BLACK_CONCRETE);
                    box(x2-2,fy+1,z2,x2-2,fy+4,z2,Material.BLACK_CONCRETE);
                }
                case LAB -> {
                    box(x1+2,fy+1,z1-1,x1+2,fy+4,z1-1,Material.COPPER_BLOCK);
                    box(x2-2,fy+1,z1-1,x2-2,fy+4,z1-1,Material.COPPER_BLOCK);
                    box(x1+2,fy+1,z2,x1+2,fy+4,z2,Material.COPPER_BLOCK);
                    box(x2-2,fy+1,z2,x2-2,fy+4,z2,Material.COPPER_BLOCK);
                }
                case SCHOOL -> {
                    if (f == 0) {
                        int signX=(x1+x2)/2;
                        box(signX-6,fy+3,z1-1,signX+6,fy+4,z1-1,Material.GREEN_CONCRETE);
                        box(signX-4,fy+2,z1-1,signX+4,fy+2,z1-1,Material.WHITE_CONCRETE);
                        box(signX,fy+1,z1-1,signX,fy+2,z1-1,Material.WHITE_CONCRETE);
                    }
                    for (int fx=x1+5;fx<x2-3;fx+=10)
                        box(fx,fy+1,z2,fx,fy+4,z2,Material.SMOOTH_QUARTZ);
                }
                case MANSION -> {
                    if (f == 0) {
                        for (int fx=x1+4;fx<x2-2;fx+=8)
                            box(fx,fy+1,z1-1,fx,fy+4,z1-1,Material.DARK_OAK_LOG);
                        box(x1+3,fy+4,z1-1,x2-3,fy+4,z1-1,Material.DARK_OAK_PLANKS);
                    } else {
                        box(x1+3,fy+1,z1-2,x2-3,fy+1,z1-1,Material.SMOOTH_STONE_SLAB);
                        box(x1+3,fy+2,z1-2,x2-3,fy+2,z1-2,Material.IRON_BARS);
                    }
                }
                case CINEMA -> {
                    if (f == 0) {
                        int signX=(x1+x2)/2;
                        box(signX-7,fy+2,z1-1,signX+7,fy+4,z1-1,Material.BLACK_CONCRETE);
                        box(signX-6,fy+3,z1-1,signX+6,fy+3,z1-1,Material.RED_CONCRETE);
                        box(signX-4,fy+2,z1-1,signX+4,fy+2,z1-1,Material.WHITE_CONCRETE);
                    } else {
                        box(x1+3,fy+1,z1-1,x2-3,fy+3,z1-1,Material.BLACK_CONCRETE);
                        box(x1+5,fy+2,z1-1,x2-5,fy+2,z1-1,Material.RED_CONCRETE);
                    }
                }
                case MUSEUM -> {
                    for (int fx=x1+5;fx<x2-3;fx+=8) {
                        box(fx,fy+1,z1-1,fx,fy+4,z1-1,Material.POLISHED_ANDESITE);
                        box(fx-1,fy+4,z1-1,fx+1,fy+4,z1-1,Material.GOLD_BLOCK);
                    }
                    if (f == 0) box(x1+3,fy+1,z1-1,x2-3,fy+1,z1-1,Material.PURPLE_CONCRETE);
                }
                case FIRE_STATION -> {
                    box(x1+3,fy+1,z1-1,x2-3,fy+3,z1-1,Material.TINTED_GLASS);
                    if (f == 0) {
                        int sx=(x1+x2)/2;
                        box(sx-2,fy+2,z1-1,sx+2,fy+4,z1-1,Material.WHITE_CONCRETE);
                        box(sx,fy+2,z1-1,sx,fy+4,z1-1,Material.RED_CONCRETE);
                        box(sx-2,fy+3,z1-1,sx+2,fy+3,z1-1,Material.RED_CONCRETE);
                    }
                }
                case HOTEL -> {
                    for (int fx=x1+4;fx<x2-3;fx+=8) {
                        box(fx,fy+1,z1-1,fx,fy+4,z1-1,Material.GOLD_BLOCK);
                        box(fx-1,fy+4,z1-1,fx+1,fy+4,z1-1,Material.SEA_LANTERN);
                    }
                    if (f % 2 == 1) box(x1+3,fy+1,z1-2,x2-3,fy+1,z1-1,Material.SMOOTH_STONE_SLAB);
                }
                case ARCADE -> {
                    if (f == 0) {
                        int sx=(x1+x2)/2;
                        box(sx-6,fy+2,z1-1,sx+6,fy+4,z1-1,Material.BLACK_CONCRETE);
                        box(sx-5,fy+3,z1-1,sx+5,fy+3,z1-1,Material.MAGENTA_CONCRETE);
                        box(sx-3,fy+2,z1-1,sx+3,fy+2,z1-1,Material.YELLOW_CONCRETE);
                    }
                    for (int fx=x1+4;fx<x2-2;fx+=6)
                        box(fx,fy+1,z1-1,fx,fy+3,z1-1,Material.CYAN_CONCRETE);
                }
            }
        }

        int roof=1+floors*6;
        int midX=(x1+x2)/2, midZ=(z1+z2)/2;
        box(x1,roof,z1,x2,roof,z2,Material.SMOOTH_STONE);
        box(x1,roof+1,z1,x2,roof+1,z1,band);
        box(x1,roof+1,z2,x2,roof+1,z2,band);
        box(x1,roof+1,z1,x1,roof+1,z2,band);
        box(x2,roof+1,z1,x2,roof+1,z2,band);

        // Rooftops are deliberately different, so the skyline identifies each building
        // family even from the taller combat spawns.
        switch (style) {
            case HUB -> {
                box(midX-5,roof+1,midZ-5,midX+5,roof+3,midZ+5,Material.SMOOTH_QUARTZ);
                box(midX-4,roof+4,midZ-4,midX+4,roof+5,midZ+4,Material.CYAN_STAINED_GLASS);
                box(x1+3,roof+1,z1+3,x1+7,roof+3,z1+7,Material.QUARTZ_BLOCK);
                box(x2-7,roof+1,z2-7,x2-3,roof+3,z2-3,Material.QUARTZ_BLOCK);
            }
            case OFFICE -> {
                box(x1+3,roof+1,z1+3,x2-3,roof+1,z2-3,Material.POLISHED_DEEPSLATE);
                box(midX-3,roof+2,midZ-3,midX+3,roof+4,midZ+3,Material.GRAY_CONCRETE);
                box(midX-2,roof+5,midZ-2,midX+2,roof+5,midZ+2,Material.ORANGE_TERRACOTTA);
                box(midX,roof+6,midZ,midX,roof+7,midZ,Material.SEA_LANTERN);
            }
            case RETAIL -> {
                box(midX-5,roof+1,z1+2,midX+5,roof+4,z1+2,Material.BLACK_CONCRETE);
                box(midX-3,roof+2,z1+2,midX+3,roof+3,z1+2,Material.YELLOW_CONCRETE);
                box(x1+3,roof+1,z2-5,x2-3,roof+1,z2-4,Material.WHITE_CONCRETE);
                box(x1+3,roof+2,z2-5,x2-3,roof+2,z2-5,Material.CYAN_STAINED_GLASS);
            }
            case RESIDENTIAL -> {
                box(x1+4,roof+1,z2-8,x1+9,roof+3,z2-3,Material.WHITE_CONCRETE);
                box(x1+5,roof+4,z2-7,x1+8,roof+4,z2-4,Material.CYAN_STAINED_GLASS);
                box(x2-9,roof+1,z1+4,x2-4,roof+2,z1+9,Material.SMOOTH_QUARTZ);
                box(x2-8,roof+3,z1+5,x2-5,roof+3,z1+8,Material.CYAN_STAINED_GLASS);
            }
            case MEDICAL -> {
                box(midX-6,roof+1,midZ-6,midX+6,roof+1,midZ+6,Material.WHITE_CONCRETE);
                box(midX-1,roof+2,midZ-4,midX+1,roof+2,midZ+4,Material.RED_CONCRETE);
                box(midX-4,roof+2,midZ-1,midX+4,roof+2,midZ+1,Material.RED_CONCRETE);
                box(midX,roof+3,midZ,midX,roof+5,midZ,Material.SEA_LANTERN);
            }
            case PARKING -> {
                for(int lane=x1+3;lane<x2-2;lane+=5)
                    box(lane,roof+1,z1+3,lane,roof+1,z2-3,Material.YELLOW_CONCRETE);
                box(x1+3,roof+1,z1+3,x1+6,roof+2,z1+7,Material.IRON_BLOCK);
                box(x2-7,roof+1,z2-7,x2-3,roof+2,z2-3,Material.IRON_BLOCK);
            }
            case SECURITY -> {
                for(int cx : new int[]{x1+3,x2-3}) {
                    for(int cz : new int[]{z1+3,z2-3}) {
                        box(cx-1,roof+1,cz-1,cx+1,roof+4,cz+1,Material.BLACK_CONCRETE);
                        box(cx,roof+5,cz,cx,roof+5,cz,Material.SEA_LANTERN);
                    }
                }
                box(midX,roof+1,midZ,midX,roof+6,midZ,Material.IRON_BARS);
                box(midX-2,roof+3,midZ-2,midX+2,roof+3,midZ+2,Material.CYAN_STAINED_GLASS);
            }
            case LAB -> {
                box(x1+4,roof+1,z1+4,x1+9,roof+3,z1+9,Material.IRON_BLOCK);
                box(x1+5,roof+4,z1+5,x1+8,roof+4,z1+8,Material.COPPER_BLOCK);
                box(x2-10,roof+1,z2-8,x2-4,roof+2,z2-3,Material.IRON_BLOCK);
                box(x2-9,roof+3,z2-7,x2-5,roof+3,z2-4,Material.CYAN_STAINED_GLASS);
                box(midX-2,roof+1,midZ-2,midX+2,roof+2,midZ+2,Material.SEA_LANTERN);
            }
            case SCHOOL -> {
                // Clock tower and green roof make the high school identifiable from afar.
                box(x1+3,roof+1,z1+3,x2-3,roof+1,z2-3,Material.GREEN_CONCRETE);
                box(midX-4,roof+2,midZ-4,midX+4,roof+6,midZ+4,Material.SMOOTH_QUARTZ);
                box(midX-3,roof+3,z1+2,midX+3,roof+5,z1+2,Material.GREEN_CONCRETE);
                box(midX-2,roof+4,z1+2,midX+2,roof+4,z1+2,Material.WHITE_CONCRETE);
                box(midX,roof+7,midZ,midX,roof+7,midZ,Material.GOLD_BLOCK);
            }
            case MANSION -> {
                // Stepped dark roof, broad eaves and chimney distinguish the villa.
                for (int inset=0;inset<=4;inset++)
                    box(x1+inset,roof+1+inset,z1+inset,x2-inset,roof+1+inset,z2-inset,Material.DARK_OAK_PLANKS);
                box(x2-4,roof+4,z2-5,x2-2,roof+7,z2-3,Material.BRICKS);
                box(x1+3,roof+1,z1+3,x2-3,roof+1,z1+3,Material.SPRUCE_PLANKS);
            }
            case CINEMA -> {
                // A bright marquee and rooftop screen advertise the cinema landmark.
                box(midX-7,roof+1,z1+2,midX+7,roof+4,z1+2,Material.BLACK_CONCRETE);
                box(midX-6,roof+2,z1+2,midX+6,roof+3,z1+2,Material.RED_CONCRETE);
                box(x1+4,roof+1,z2-5,x2-4,roof+5,z2-5,Material.WHITE_CONCRETE);
                box(x1+5,roof+2,z2-5,x2-5,roof+4,z2-5,Material.RED_CONCRETE);
            }
            case MUSEUM -> {
                box(midX-6,roof+1,midZ-6,midX+6,roof+1,midZ+6,Material.POLISHED_ANDESITE);
                box(midX-4,roof+2,midZ-4,midX+4,roof+4,midZ+4,Material.QUARTZ_BLOCK);
                box(midX-3,roof+5,midZ-3,midX+3,roof+5,midZ+3,Material.LIGHT_BLUE_STAINED_GLASS);
                box(midX,roof+6,midZ,midX,roof+7,midZ,Material.GOLD_BLOCK);
            }
            case FIRE_STATION -> {
                box(midX-4,roof+1,midZ-4,midX+4,roof+2,midZ+4,Material.RED_CONCRETE);
                box(midX-2,roof+3,midZ-2,midX+2,roof+4,midZ+2,Material.WHITE_CONCRETE);
                box(midX,roof+5,midZ,midX,roof+6,midZ,Material.REDSTONE_LAMP);
                box(x1+3,roof+1,z1+3,x1+7,roof+2,z1+7,Material.IRON_BLOCK);
            }
            case HOTEL -> {
                box(x1+4,roof+1,z1+4,x2-4,roof+1,z2-4,Material.CYAN_CONCRETE);
                box(x1+3,roof+2,z1+3,x2-3,roof+2,z2-3,Material.LIGHT_BLUE_STAINED_GLASS);
                box(midX-5,roof+3,midZ-2,midX+5,roof+4,midZ+2,Material.GOLD_BLOCK);
                box(midX-3,roof+5,midZ-1,midX+3,roof+5,midZ+1,Material.SEA_LANTERN);
            }
            case ARCADE -> {
                box(midX-7,roof+1,z1+2,midX+7,roof+4,z1+2,Material.BLACK_CONCRETE);
                box(midX-6,roof+2,z1+2,midX+6,roof+3,z1+2,Material.MAGENTA_CONCRETE);
                box(x1+4,roof+1,z2-5,x2-4,roof+3,z2-5,Material.CYAN_CONCRETE);
                box(midX-1,roof+5,midZ-1,midX+1,roof+5,midZ+1,Material.SEA_LANTERN);
            }
        }
        // Every building receives a different secondary roof silhouette and color rhythm.
        switch (designVariant) {
            case 0 -> box(x1+4,roof+1,z2-9,x1+8,roof+2,z2-5,Material.COPPER_BLOCK);
            case 1 -> box(x2-9,roof+1,z1+4,x2-5,roof+3,z1+8,Material.CYAN_STAINED_GLASS);
            case 2 -> box(midX-2,roof+1,z2-4,midX+2,roof+2,z2-2,Material.SEA_LANTERN);
            default -> box(x1+4,roof+1,z1+4,x1+7,roof+3,z1+7,Material.SMOOTH_QUARTZ);
        }

        // Entry identity canopy and lit pillars are kept inside the building's frontage
        // so they do not invade the road or a neighboring lot.
        box(midX-2,1,z1-1,midX-2,3,z1-1,accent);
        box(midX+2,1,z1-1,midX+2,3,z1-1,accent);
        Material canopyMaterial = switch (style) {
            case RETAIL -> Material.YELLOW_CONCRETE;
            case MEDICAL -> Material.WHITE_CONCRETE;
            case SCHOOL -> Material.GREEN_CONCRETE;
            case MANSION -> Material.DARK_OAK_PLANKS;
            case CINEMA -> Material.RED_CONCRETE;
            case MUSEUM -> Material.PURPLE_CONCRETE;
            case FIRE_STATION -> Material.RED_CONCRETE;
            case HOTEL -> Material.GOLD_BLOCK;
            case ARCADE -> Material.MAGENTA_CONCRETE;
            default -> glass;
        };
        box(midX-3,4,z1-2,midX+3,4,z1-1,canopyMaterial);
        // Every major landmark has a real three-block entry opening so the interiors
        // can be used for cover and close-range routes during a match.
        box(midX-1,1,z1,midX+1,3,z1,Material.AIR);

        // The rear-left stairwell and opening remain clear of decorative geometry.
        int stairX = x1 + 5;
        int stairZ = z2 - 6;
        box(stairX-1,roof,stairZ-1,stairX+1,roof,stairZ+1,Material.AIR);
        box(stairX-1,1,stairZ-1,stairX+1,floors*6-1,stairZ+1,Material.AIR);
        for(int f=0;f<floors-1;f++) {
            int sy=2+f*6;
            for(int step=0;step<6;step++) {
                int stepZ=stairZ-6+step;
                box(stairX-1,sy+step,stepZ,stairX+1,sy+step,stepZ,Material.STONE_BRICK_STAIRS);
            }
        }
    }

    private void schoolFloor(int x1,int z1,int x2,int z2,int floor) {
        int yy=2+(floor-1)*6;
        int middle=(x1+x2)/2;
        // A bright central corridor divides classrooms without blocking the stairwell.
        box(middle-1,yy,z1+2,middle+1,yy,z2-2,Material.LIGHT_GRAY_CARPET);
        for(int row=0;row<3;row++) {
            int rz=z1+5+row*4;
            // Keep the rear-left service stairwell clear (stairX=x1+5).
            // Left-side desks sit farther into the classroom, not across the shaft.
            box(x1+9,yy,rz,x1+12,yy,rz+1,Material.OAK_PLANKS);
            box(x1+10,yy+1,rz,x1+11,yy+1,rz,Material.BOOKSHELF);
            box(middle+4,yy,rz,x2-4,yy,rz+1,Material.OAK_PLANKS);
            box(middle+5,yy+1,rz,middle+6,yy+1,rz,Material.BOOKSHELF);
        }
        box(x1+4,yy+1,z2-4,x1+9,yy+3,z2-4,Material.BLACK_CONCRETE);
        box(x2-9,yy+1,z2-4,x2-4,yy+3,z2-4,Material.GREEN_CONCRETE);
        box(middle-3,yy,z1+3,middle+3,yy,z1+4,Material.SPRUCE_PLANKS);
    }

    private void schoolCampusDetails() {
        int middle=-42;
        // Entrance steps, paired flagpoles and a school crest are placed in the
        // small setback between the front facade and the north avenue.
        box(middle-7,0,-60,middle+7,0,-60,Material.POLISHED_ANDESITE);
        for(int dx : new int[]{-13,13}) {
            box(middle+dx,1,-60,middle+dx,6,-60,Material.IRON_BARS);
            box(middle+dx-1,7,-60,middle+dx+1,7,-60,Material.WHITE_WOOL);
            box(middle+dx,8,-60,middle+dx,8,-60,Material.GREEN_WOOL);
        }
        box(middle-7,0,-60,middle+7,0,-60,Material.SMOOTH_STONE);
        // The school crest is mounted on the front facade by building(); the
        // approach pavement remains open for a playable entrance route.
    }

    private void hospitalFloor(int x1,int z1,int x2,int z2,int floor) {
        int yy=2+(floor-1)*6;
        int center=(x1+x2)/2;
        // Waiting / triage counter and separated patient bays.
        box(x1+4,yy,z1+5,x1+11,yy,z1+6,Material.SMOOTH_QUARTZ);
        box(x1+6,yy+1,z1+5,x1+9,yy+2,z1+5,Material.RED_CONCRETE);
        for(int bay=0;bay<3;bay++) {
            int bx=x1+6+bay*7;
            box(bx,yy,z2-10,bx+3,yy,z2-7,Material.WHITE_WOOL);
            box(bx,yy+1,z2-10,bx+3,yy+1,z2-10,Material.LIGHT_BLUE_WOOL);
            box(bx+1,yy+2,z2-9,bx+2,yy+2,z2-8,Material.WHITE_CARPET);
        }
        box(center-1,yy,z1+9,center+1,yy,z2-12,Material.LIGHT_GRAY_CARPET);
    }

    private void cinemaFloor(int x1,int z1,int x2,int z2,int floor) {
        int yy=2+(floor-1)*6;
        int center=(x1+x2)/2;
        // The first floor is a ticket lobby; upper floors are dark auditoriums.
        if(floor==1) {
            box(x1+4,yy,z1+5,x2-4,yy,z1+7,Material.RED_CARPET);
            box(x1+5,yy+1,z1+4,x1+10,yy+1,z1+5,Material.SPRUCE_PLANKS);
            box(x2-10,yy+1,z1+4,x2-5,yy+1,z1+5,Material.SPRUCE_PLANKS);
        } else {
            box(x1+4,yy+1,z2-5,x2-4,yy+3,z2-5,Material.WHITE_CONCRETE);
            box(x1+5,yy,z1+6,x2-5,yy,z1+6,Material.RED_CARPET);
            for(int row=0;row<3;row++) {
                int rz=z1+9+row*4;
                for(int seat=x1+5;seat<x2-4;seat+=4)
                    box(seat,yy,rz,seat+1,yy,rz+1,Material.RED_WOOL);
            }
            box(center-1,yy,z1+3,center+1,yy,z1+4,Material.SMOOTH_STONE);
        }
    }

    private void mansionFloor(int x1,int z1,int x2,int z2,int floor) {
        int yy=2+(floor-1)*6;
        if(floor==1) {
            box(x1+3,yy,z1+5,x1+8,yy,z1+8,Material.DARK_OAK_PLANKS);
            box(x2-9,yy,z1+5,x2-4,yy,z1+8,Material.SPRUCE_PLANKS);
            box(x1+5,yy+1,z2-6,x2-5,yy+1,z2-5,Material.SMOOTH_QUARTZ);
        } else {
            box(x1+4,yy,z1+5,x1+8,yy,z1+8,Material.WHITE_WOOL);
            box(x2-8,yy,z1+5,x2-4,yy,z1+8,Material.WHITE_WOOL);
            box(x1+5,yy+1,z2-6,x2-5,yy+1,z2-5,Material.BOOKSHELF);
        }
    }

    private void mansionCompound() {
        // Low perimeter wall, formal entry gate, stone driveway and a compact reflecting pool.
        box(-184,1,154,-184,2,184,Material.STONE_BRICKS);
        box(-154,1,154,-154,2,184,Material.STONE_BRICKS);
        box(-184,1,184,-154,2,184,Material.STONE_BRICKS);
        box(-184,1,154,-176,2,154,Material.STONE_BRICKS);
        box(-162,1,154,-154,2,154,Material.STONE_BRICKS);
        for(int gx : new int[]{-176,-162}) {
            box(gx,1,154,gx,4,154,Material.POLISHED_ANDESITE);
            box(gx-1,5,154,gx+1,5,154,Material.SEA_LANTERN);
        }
        box(-175,0,155,-163,0,157,Material.SMOOTH_STONE);
        box(-183,0,162,-182,0,166,Material.QUARTZ_BLOCK);
        box(-183,1,163,-182,1,165,Material.CYAN_STAINED_GLASS);
        for(int px : new int[]{-181,-157}) {
            box(px,1,157,px,5,157,Material.DARK_OAK_LOG);
            box(px-1,6,156,px+1,6,158,Material.SEA_LANTERN);
        }
    }

    private void museumFloor(int x1,int z1,int x2,int z2,int f) {
        int yy=2+(f-1)*6;
        for(int x=x1+5;x<x2-4;x+=7) {
            box(x,yy,z1+7,x+2,yy+1,z1+9,Material.POLISHED_ANDESITE);
            box(x,yy+2,z1+7,x+2,yy+3,z1+9,f%2==0?Material.AMETHYST_BLOCK:Material.GOLD_BLOCK);
        }
        box(x1+4,yy,z2-7,x2-4,yy,z2-6,Material.PURPLE_CARPET);
        box(x1+4,yy+1,z2-7,x2-4,yy+2,z2-7,Material.GLASS);
    }

    private void fireStationFloor(int x1,int z1,int x2,int z2,int f) {
        int yy=2+(f-1)*6;
        if(f==1) {
            for(int bay=0;bay<2;bay++) {
                int bx=x1+4+bay*9;
                box(bx,yy,z1+6,bx+6,yy,z1+11,Material.RED_CONCRETE);
                box(bx+1,yy+1,z1+7,bx+5,yy+3,z1+10,Material.RED_WOOL);
                box(bx+2,yy+4,z1+7,bx+4,yy+4,z1+10,Material.WHITE_CONCRETE);
            }
        } else {
            box(x1+4,yy,z1+6,x2-4,yy,z1+8,Material.SMOOTH_STONE);
            for(int x=x1+5;x<x2-4;x+=6)
                box(x,yy+1,z2-8,x+2,yy+2,z2-7,Material.RED_CONCRETE);
        }
    }

    private void hotelFloor(int x1,int z1,int x2,int z2,int f) {
        int yy=2+(f-1)*6;
        int mid=(x1+x2)/2;
        box(mid-1,yy,z1+3,mid+1,yy,z2-3,Material.RED_CARPET);
        for(int room=0;room<2;room++) {
            int rx=room==0?x1+4:mid+2;
            int end=room==0?mid-2:x2-4;
            box(rx,yy,z1+7,end,yy,z1+10,Material.SPRUCE_PLANKS);
            box(rx+1,yy+1,z1+8,rx+3,yy+1,z1+9,Material.WHITE_WOOL);
            box(rx+2,yy+2,z1+8,rx+2,yy+2,z1+9,Material.LIGHT_BLUE_STAINED_GLASS);
        }
    }

    private void arcadeFloor(int x1,int z1,int x2,int z2,int f) {
        int yy=2+(f-1)*6;
        for(int x=x1+3;x<x2-5;x+=6) {
            box(x,yy,z1+5,x+2,yy+2,z1+7,Material.BLACK_CONCRETE);
            box(x,yy+2,z1+5,x+2,yy+2,z1+7,f%2==0?Material.CYAN_CONCRETE:Material.MAGENTA_CONCRETE);
            box(x+1,yy+1,z1+4,x+1,yy+1,z1+4,Material.GOLD_BLOCK);
        }
        box(x1+4,yy,z2-7,x2-4,yy,z2-6,Material.PURPLE_CARPET);
    }

    private void smallHouse(int x1,int z1,int x2,int z2,Material wall,Material roof,Material trim) {
        int mid=(x1+x2)/2;
        box(x1,0,z1,x2,0,z2,Material.SMOOTH_STONE);
        box(x1+1,1,z1+1,x2-1,1,z2-1,Material.SPRUCE_PLANKS);
        // A compact one-storey cottage with a stepped pitched roof.
        box(x1+1,2,z1+1,x2-1,5,z1+1,wall);
        box(x1+1,2,z2-1,x2-1,5,z2-1,wall);
        box(x1+1,2,z1+1,x1+1,5,z2-1,wall);
        box(x2-1,2,z1+1,x2-1,5,z2-1,wall);
        for(int wx : new int[]{x1+3,x2-4}) {
            box(wx,3,z1+1,wx+1,4,z1+1,Material.GLASS);
            box(wx,3,z2-1,wx+1,4,z2-1,Material.GLASS);
        }
        box(mid-1,2,z1+1,mid+1,4,z1+1,Material.AIR);
        for(int inset=0;inset<=4;inset++)
            box(x1+inset,6+inset,z1+inset,x2-inset,6+inset,z2-inset,roof);
        box(x2-2,7,z2-2,x2-2,9,z2-2,trim);
        box(mid-2,1,z1-2,mid+2,1,z1-1,Material.SMOOTH_STONE_SLAB);
        box(x1+2,1,z2-3,x1+4,1,z2-2,Material.DARK_OAK_PLANKS);
        box(x2-4,1,z1+3,x2-2,1,z1+5,Material.OAK_LEAVES);
    }

    private void ambulanceBay() {
        box(-192,0,-54,-185,0,-47,Material.YELLOW_CONCRETE);
        box(-191,1,-53,-186,1,-48,Material.WHITE_CONCRETE);
        box(-191,2,-52,-186,3,-49,Material.WHITE_CONCRETE);
        box(-190,2,-52,-187,3,-52,Material.RED_CONCRETE);
        box(-190,2,-49,-187,3,-49,Material.RED_CONCRETE);
        box(-190,1,-52,-190,2,-49,Material.BLACK_CONCRETE);
        box(-187,1,-52,-187,2,-49,Material.BLACK_CONCRETE);
        box(-189,4,-52,-189,4,-49,Material.RED_CONCRETE);
    }

    private void busStop(int cx,int cz) {
        box(cx-4,0,cz-3,cx+4,0,cz+3,Material.SMOOTH_STONE);
        for(int px : new int[]{cx-3,cx+3}) {
            box(px,1,cz-2,px,4,cz-2,Material.IRON_BARS);
            box(px,1,cz+2,px,4,cz+2,Material.IRON_BARS);
        }
        box(cx-4,5,cz-3,cx+4,5,cz+3,Material.LIGHT_BLUE_CONCRETE);
        box(cx-3,1,cz,cx+2,1,cz+1,Material.DARK_OAK_PLANKS);
        box(cx+3,2,cz-1,cx+3,4,cz+1,Material.CYAN_STAINED_GLASS);
        box(cx+3,5,cz-1,cx+3,5,cz+1,Material.YELLOW_CONCRETE);
    }

    private void roomFurniture(int x1,int z1,int x2,int z2,int floor) {
        int yy=2+(floor-1)*6;
        int deskX1=x1+13, deskX2=x2-8, deskZ=z1+8;

        // One continuous reception desk with a dark plinth, light stone counter and three terminals.
        box(deskX1,yy,deskZ,deskX2,yy,deskZ+1,Material.DARK_OAK_PLANKS);
        box(deskX1,yy+1,deskZ,deskX2,yy+1,deskZ+1,Material.SMOOTH_QUARTZ);
        for(int x=deskX1+2;x<deskX2-1;x+=4) {
            box(x,yy+2,deskZ,x+1,yy+3,deskZ,Material.BLACK_CONCRETE);
            box(x,yy+2,deskZ+1,x+1,yy+2,deskZ+1,Material.CYAN_STAINED_GLASS);
        }

        // Waiting benches are set against the right wall, away from the entrance and stairwell.
        box(x2-9,yy,z1+4,x2-4,yy,z1+5,Material.DARK_OAK_PLANKS);
        box(x2-9,yy+1,z1+4,x2-4,yy+1,z1+5,Material.GRAY_CARPET);
        box(x2-9,yy,z1+10,x2-4,yy,z1+11,Material.DARK_OAK_PLANKS);
        box(x2-9,yy+1,z1+10,x2-4,yy+1,z1+11,Material.GRAY_CARPET);

        // Floor guidance strip leads from the entrance to reception without a central obstruction.
        int centerX=(x1+x2)/2;
        box(centerX-1,yy,z1+3,centerX+1,yy,z1+5,Material.LIGHT_GRAY_CONCRETE);
        box(centerX,yy,z1+6,centerX,yy,z1+7,Material.CYAN_CONCRETE);
    }

    private void officeFloor(int x1,int z1,int x2,int z2,int f) {
        int yy=2+(f-1)*6;
        box(x1+3,yy,z1+5,x2-3,yy,z1+5,Material.GLASS);
        box(x1+4,yy,z1+8,x1+8,yy,z1+9,Material.DARK_OAK_PLANKS);
        box(x2-8,yy,z2-9,x2-4,yy,z2-8,Material.DARK_OAK_PLANKS);
        // Move the rear light strip away from the rear-left stairwell entrance.
        box(x2-9,yy,z2-5,x2-3,yy,z2-5,Material.SEA_LANTERN);
    }
    private void shopFloor(int x1,int z1,int x2,int z2,int f) {
        int yy=2+(f-1)*6;
        for(int x=x1+2;x<x2-3;x+=7) {
            box(x,yy,z1+3,x+4,yy,z1+5,Material.SPRUCE_PLANKS);
            box(x+1,yy+1,z1+4,x+3,yy+1,z1+4,Material.IRON_BLOCK);
        }
        // Keep the rear-left stairwell footprint clear.
        box(x2-9,yy,z2-5,x2-3,yy,z2-5,Material.SEA_LANTERN);
        box(x1+3,yy,z1+9,x2-3,yy,z1+9,Material.SMOOTH_QUARTZ);
    }
    private void apartmentFloor(int x1,int z1,int x2,int z2,int f) {
        int yy=2+(f-1)*6;
        int mid=(x1+x2)/2;
        box(mid,yy+1,z1+2,mid,yy+4,z2-2,Material.WHITE_CONCRETE);
        for(int side=0;side<2;side++) {
            int ax=side==0?x1+3:mid+2, bx=side==0?mid-2:x2-3;
            box(ax,yy,z1+4,bx,yy,z1+6,Material.DARK_OAK_PLANKS);
            int backStart = side == 0 ? x1+9 : ax;
            box(backStart,yy,z2-7,bx,yy,z2-5,Material.SMOOTH_QUARTZ);
            box(ax+1,yy+1,z1+9,ax+2,yy+1,z1+10,Material.SEA_LANTERN);
        }
    }
    private void labFloor(int x1,int z1,int x2,int z2,int f) {
        int yy=2+(f-1)*6;
        for(int z=z1+4;z<z2-3;z+=7) {
            box(x1+9,yy,z,x2-4,yy,z+2,Material.IRON_BLOCK);
            box(x1+11,yy+1,z,x1+12,yy+1,z+1,Material.SEA_LANTERN);
        }
        box(x1+4,yy,z1+4,x1+7,yy,z1+7,Material.GLASS);
    }
    private void garageFloor(int x1,int z1,int x2,int z2,int f) {
        int yy=2+(f-1)*6;
        // Parking dividers are shifted to the right to preserve the rear-left stairwell.
        for(int x=x1+9;x<x2-2;x+=8) {
            box(x,yy,z1+3,x+1,yy+3,z1+4,Material.IRON_BLOCK);
            box(x,yy,z2-4,x+1,yy+3,z2-3,Material.IRON_BLOCK);
            box(x+2,yy,z1+8,x+5,yy,z1+12,Material.YELLOW_CONCRETE);
        }
    }
    private void controlFloor(int x1,int z1,int x2,int z2,int f) {
        int yy=2+(f-1)*6;
        box(x1+3,yy,z1+3,x2-3,yy,z1+5,Material.BLACK_CONCRETE);
        box(x1+5,yy+1,z1+3,x2-5,yy+1,z1+3,Material.CYAN_CONCRETE);
        // Keep the stair shaft open by moving rear lighting to the far-right wall.
        box(x2-9,yy,z2-5,x2-3,yy,z2-5,Material.SEA_LANTERN);
    }
    private void kiosk(int cx,int cz) {
        box(cx-5,0,cz-4,cx+5,0,cz+4,Material.DEEPSLATE_TILES);
        box(cx-5,1,cz-4,cx+5,4,cz-4,Material.GRAY_CONCRETE);
        box(cx-5,1,cz+4,cx+5,4,cz+4,Material.GRAY_CONCRETE);
        box(cx-5,1,cz-4,cx-5,4,cz+4,Material.GRAY_CONCRETE);
        box(cx+5,1,cz-4,cx+5,4,cz+4,Material.GRAY_CONCRETE);
        box(cx-4,2,cz-4,cx+4,3,cz-4,Material.CYAN_STAINED_GLASS);
        box(cx-6,5,cz-5,cx+6,5,cz+5,Material.IRON_BLOCK);
        box(cx-2,1,cz-1,cx+2,1,cz+1,Material.SPRUCE_PLANKS);
    }
    private void lamp(int px,int pz) {
        box(px,1,pz,px,5,pz,Material.IRON_BARS);
        box(px-1,6,pz-1,px+1,6,pz+1,Material.SEA_LANTERN);
        box(px,7,pz,px,7,pz,Material.CYAN_STAINED_GLASS);
    }

    private record Cuboid(int x1,int y1,int z1,int x2,int y2,int z2,Material material) {}
}
