package kr.cityawakening.core;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Six-stage solo expedition: five enemy waves and a final Warden boss. */
public final class PveExpeditionManager implements Listener {
    private final CityAwakeningPlugin plugin;
    private final NamespacedKey runKey;
    private final NamespacedKey rewardKey;
    private final NamespacedKey eliteKey;
    private final Set<UUID> activeMobs = new HashSet<>();
    private UUID playerId;
    private String runId;
    private int wave;
    private BukkitTask nextWaveTask;
    private boolean running;

    public PveExpeditionManager(CityAwakeningPlugin plugin) {
        this.plugin = plugin;
        this.runKey = new NamespacedKey(plugin, "pve_run");
        this.rewardKey = new NamespacedKey(plugin, "pve_reward");
        this.eliteKey = new NamespacedKey(plugin, "pve_elite");
    }

    public boolean isRunning() { return running; }
    public int wave() { return wave; }
    public boolean isOwnedMob(org.bukkit.entity.Entity entity) {
        if (entity == null || runId == null) return false;
        String owner = entity.getPersistentDataContainer().get(runKey, PersistentDataType.STRING);
        return runId.equals(owner) && activeMobs.contains(entity.getUniqueId());
    }

    public void start(Player player) {
        stop();
        playerId = player.getUniqueId();
        runId = UUID.randomUUID().toString();
        wave = 0;
        running = true;
        player.sendMessage(ChatColor.GOLD + "원정 시작! 5개 전투 웨이브와 최종 보스를 돌파하세요.");
        plugin.getLogger().info("PvE expedition started for " + player.getName() + " (run=" + runId + ")");
        spawnNextWave();
    }

    private void spawnNextWave() {
        if (!running) return;
        Player player = playerId == null ? null : Bukkit.getPlayer(playerId);
        if (player == null || !player.isOnline()) {
            plugin.getMatchManager().stopMatch();
            return;
        }
        wave++;
        if (wave <= 5) {
            int count = 3 + wave * 2;
            List<EntityType> types = switch (wave) {
                case 1 -> List.of(EntityType.ZOMBIE, EntityType.SPIDER);
                case 2 -> List.of(EntityType.SKELETON, EntityType.HUSK, EntityType.ZOMBIE);
                case 3 -> List.of(EntityType.PILLAGER, EntityType.VINDICATOR, EntityType.SPIDER);
                case 4 -> List.of(EntityType.STRAY, EntityType.HUSK, EntityType.PILLAGER);
                default -> List.of(EntityType.VINDICATOR, EntityType.PILLAGER, EntityType.RAVAGER);
            };
            for (int i = 0; i < count; i++) {
                EntityType type = types.get(i % types.size());
                spawnTagged(player.getWorld(), player.getLocation(), type, "wave-" + wave + "-" + i,
                    wave >= 5 ? 2 : 1, wave >= 5 && i % 5 == 0);
            }
            player.sendTitle(ChatColor.YELLOW + "WAVE " + wave, ChatColor.WHITE + "적 " + count + "마리", 8, 45, 12);
            plugin.getLogger().info("PvE wave " + wave + " spawned=" + activeMobs.size());
        } else {
            spawnTagged(player.getWorld(), player.getLocation(), EntityType.WARDEN, "final-boss", 5, true);
            player.sendTitle(ChatColor.DARK_RED + "최종 보스", ChatColor.LIGHT_PURPLE + "고대의 감시자가 깨어났습니다", 10, 70, 15);
            player.sendMessage(ChatColor.RED + "최종 보스가 등장했습니다. 공격 패턴을 살피며 싸우세요!");
            plugin.getLogger().info("PvE final boss spawned=" + activeMobs.size());
        }
    }

    private void spawnTagged(World world, Location centre, EntityType type, String rewardId,
                             int score, boolean elite) {
        Location at = findStreetSpawn(world, centre);
        var entity = world.spawnEntity(at, type);
        if (!(entity instanceof LivingEntity mob)) {
            entity.remove();
            return;
        }
        mob.getPersistentDataContainer().set(runKey, PersistentDataType.STRING, runId);
        mob.getPersistentDataContainer().set(rewardKey, PersistentDataType.STRING, rewardId);
        mob.getPersistentDataContainer().set(eliteKey, PersistentDataType.BYTE, elite ? (byte) 1 : (byte) 0);
        if (mob instanceof org.bukkit.entity.Mob hostile) hostile.setRemoveWhenFarAway(false);
        mob.setCustomName(elite ? ChatColor.DARK_RED + "정예 " + wave + "단계 적" : ChatColor.RED + "원정 적");
        mob.setCustomNameVisible(true);
        if (elite) {
            mob.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 20 * 60 * 20, 0));
            mob.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 20 * 60 * 20, 0));
        }
        activeMobs.add(mob.getUniqueId());
    }

    private Location findStreetSpawn(World world, Location centre) {
        int feetY = centre.getBlockY();
        java.util.Set<org.bukkit.Material> street = java.util.Set.of(
            org.bukkit.Material.BLACK_CONCRETE, org.bukkit.Material.GRAY_CONCRETE,
            org.bukkit.Material.SMOOTH_STONE, org.bukkit.Material.LIGHT_GRAY_CONCRETE,
            org.bukkit.Material.WHITE_CONCRETE);
        for (int attempt = 0; attempt < 100; attempt++) {
            double angle = Math.random() * Math.PI * 2.0;
            double distance = 10.0 + Math.random() * 14.0;
            int x = centre.getBlockX() + (int) Math.round(Math.cos(angle) * distance);
            int z = centre.getBlockZ() + (int) Math.round(Math.sin(angle) * distance);
            var ground = world.getBlockAt(x, feetY - 1, z);
            var feet = world.getBlockAt(x, feetY, z);
            var head = world.getBlockAt(x, feetY + 1, z);
            if (!street.contains(ground.getType()) || !feet.isPassable() || !head.isPassable()) continue;
            return new Location(world, x + 0.5, feetY, z + 0.5);
        }
        // A safe near-player fallback is preferable to spawning enemies on inaccessible rooftops.
        return centre.clone();
    }
    @EventHandler
    public void onTaggedMobDeath(EntityDeathEvent event) {
        var mob = event.getEntity();
        String entityRun = mob.getPersistentDataContainer().get(runKey, PersistentDataType.STRING);
        if (!running || entityRun == null || !entityRun.equals(runId)) return;
        String reward = mob.getPersistentDataContainer().get(rewardKey, PersistentDataType.STRING);
        if (!activeMobs.remove(mob.getUniqueId())) return;
        Player killer = mob.getKiller();
        if (killer != null && playerId != null && playerId.equals(killer.getUniqueId())) {
            boolean elite = mob.getPersistentDataContainer().getOrDefault(eliteKey, PersistentDataType.BYTE, (byte) 0) == (byte) 1;
            int points = "final-boss".equals(reward) ? 5 : elite ? 2 : 1;
            plugin.getProgressionManager().addScore(killer, points, "pve:" + runId + ":" + reward);
            plugin.getTitleManager().recordPveKill(killer);
            if ("final-boss".equals(reward)) plugin.getTitleManager().recordPveBossKill(killer);
        }
        if (activeMobs.isEmpty()) {
            if (wave >= 6) {
                running = false;
                Player player = playerId == null ? null : Bukkit.getPlayer(playerId);
                if (player != null) player.sendTitle(ChatColor.GOLD + "원정 성공!", ChatColor.YELLOW + "최종 보스를 처치했습니다", 10, 80, 20);
                plugin.getMatchManager().finishPve(true);
            } else {
                Player player = playerId == null ? null : Bukkit.getPlayer(playerId);
                if (player != null && wave == 5) plugin.getTitleManager().recordPveWaveFive(player);
                if (player != null) player.sendMessage(ChatColor.GREEN + "웨이브 " + wave + " 클리어! 5초 후 다음 웨이브가 시작됩니다.");
                nextWaveTask = Bukkit.getScheduler().runTaskLater(plugin, this::spawnNextWave, 100L);
            }
        }
    }

    public void stop() {
        running = false;
        int removedCount = 0;
        if (nextWaveTask != null) nextWaveTask.cancel();
        nextWaveTask = null;
        for (UUID id : new ArrayList<>(activeMobs)) {
            var entity = Bukkit.getEntity(id);
            if (entity != null) { entity.remove(); removedCount++; }
        }
        activeMobs.clear();
        if (removedCount > 0) plugin.getLogger().info("PvE expedition cleanup removed=" + removedCount);
        playerId = null;
        runId = null;
        wave = 0;
    }
}
