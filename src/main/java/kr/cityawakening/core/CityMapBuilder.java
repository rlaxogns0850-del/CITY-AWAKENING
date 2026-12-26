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
import java.io.IOException;

/**
 * Deterministic coordinate-based voxel city generator.
 * It only builds in a verified air volume and writes blocks in bounded batches.
 */
public final class CityMapBuilder implements Listener {
    private static final int MAP_SIZE = 448;
    private static final int HALF = MAP_SIZE / 2;
    private static final int HEIGHT = 80;
    private static final int BLOCKS_PER_TICK = 1200;

    private final CityAwakeningPlugin plugin;
    private BukkitTask task;
    private boolean planning;
    private long buildGeneration;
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

    public boolean isRunning() { return planning || task != null; }

    @EventHandler
    public void onOwnerQuit(PlayerQuitEvent event) {
        if (owner != null && owner.equals(event.getPlayer().getUniqueId()))
            cancelBuild("건축 담당자가 로그아웃하여 작업을 중단했습니다.");
    }

    public boolean start(Player player) { return startInternal(player, player); }

    public boolean startFromConsole() {
        if (isRunning()) return false;
        // Reserve the build immediately, but defer world creation to the next server tick.
        // This lets an RCON command return before expensive world initialization begins.
        planning = true;
        long generation = ++buildGeneration;
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (generation != buildGeneration || !planning) return;
            planning = false;
            startInternal(null, Bukkit.getConsoleSender());
        });
        return true;
    }

    private boolean startInternal(Player player, CommandSender sender) {
        if (isRunning()) return false;
        reporter = player == null ? Bukkit.getConsoleSender() : sender;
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
        plannedBlocks = 0;
        scanning = true;
        jobs.clear();
        planning = true;
        long generation = ++buildGeneration;
        sender.sendMessage(ChatColor.YELLOW + "도시 생성 계획을 비동기로 준비합니다. 448x448x80 공간 검사는 계획 준비 후 시작합니다.");

        // CityBlueprint and CitySitePlan are pure data builders (no Bukkit world access).
        // Generate the cuboid plan off-thread so a long /city build cannot time out RCON
        // or freeze the Paper main thread before the bounded block-placement task begins.
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            final List<Cuboid> plan;
            final long totalBlocks;
            try {
                plan = CityBlueprint.create();
                totalBlocks = plan.stream().mapToLong(c ->
                    (long)(c.x2-c.x1+1)*(c.y2-c.y1+1)*(c.z2-c.z1+1)).sum();
            } catch (RuntimeException ex) {
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (generation != buildGeneration || !planning) return;
                    planning = false;
                    cancelBuild("도시 생성 계획을 만들지 못했습니다: " + ex.getMessage());
                });
                return;
            }
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (generation != buildGeneration || !planning) return;
                jobs.addAll(plan);
                plannedBlocks = totalBlocks;
                planning = false;
                if (!jobs.isEmpty()) resetCursor(jobs.get(0));
                startBuildTask();
            });
        });
        return true;
    }

    private void startBuildTask() {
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
                        notify.sendMessage(ChatColor.GREEN + "새 도시 전체 건축 완료. 배치 블록: " + placed + "개. 인게임 시각 검수는 별도로 필요합니다.");
                    if (p != null) {
                        p.teleport(new Location(world, 0.5, 103.0, 0.5));
                        restoreFlight(p);
                    }
                    world.setSpawnLocation(0, 101, 0);
                    try {
                        Files.writeString(world.getWorldFolder().toPath().resolve("CITY-AWAKENING-GENERATED"), "CITY: AWAKENING city map v0.13.0 - human-scale-parcel-plan-448x448");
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
        buildGeneration++;
        planning = false;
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

    /** Creates every structure from the independent v0.13.0 human-scale parcel-plan city blueprint. */
    private void buildPlan() {
        jobs.addAll(CityBlueprint.create());
    }

    static record Cuboid(int x1,int y1,int z1,int x2,int y2,int z2,Material material) {}
}
