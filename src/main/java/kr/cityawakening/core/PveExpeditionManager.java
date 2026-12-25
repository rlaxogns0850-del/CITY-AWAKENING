package kr.cityawakening.core;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.GameRule;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Shared six-stage expedition: five waves and a party-scaled final Warden. */
public final class PveExpeditionManager implements Listener {
    private final CityAwakeningPlugin plugin;
    private final NamespacedKey runKey;
    private final NamespacedKey rewardKey;
    private final NamespacedKey eliteKey;
    private final Set<UUID> activeMobs = new HashSet<>();
    private final Set<UUID> partyIds = new HashSet<>();
    private String runId;
    private int wave;
    private int partySize;
    private BukkitTask nextWaveTask;
    private boolean running;
    private World expeditionWorld;
    private long previousWorldTime;
    private boolean previousDaylightCycle = true;
    private final Map<UUID, PotionEffect> previousNightVision = new HashMap<>();
    private BukkitTask nightVisionRefreshTask;

    public PveExpeditionManager(CityAwakeningPlugin plugin) {
        this.plugin = plugin;
        this.runKey = new NamespacedKey(plugin, "pve_run");
        this.rewardKey = new NamespacedKey(plugin, "pve_reward");
        this.eliteKey = new NamespacedKey(plugin, "pve_elite");
    }

    public boolean isRunning() { return running; }
    public int wave() { return wave; }
    public int partySize() { return partySize; }
    /** Number of tagged enemies still alive in the current wave or boss stage. */
    public int remainingEnemies() { return activeMobs.size(); }
    public boolean isFinalBossStage() { return running && wave == 6; }
    public Set<UUID> partyMemberIds() { return Set.copyOf(partyIds); }

    public boolean isOwnedMob(org.bukkit.entity.Entity entity) {
        if (entity == null || runId == null) return false;
        String owner = entity.getPersistentDataContainer().get(runKey, PersistentDataType.STRING);
        return runId.equals(owner) && activeMobs.contains(entity.getUniqueId());
    }

    public void start(Player player) {
        start(List.of(player));
    }

    public void start(List<Player> players) {
        stop();
        if (players == null || players.isEmpty() || players.size() > 4) {
            plugin.getLogger().warning("PvE expedition requires a party of 1-4 players.");
            return;
        }
        partyIds.clear();
        for (Player player : players) {
            if (player != null && player.isOnline()) partyIds.add(player.getUniqueId());
        }
        if (partyIds.isEmpty()) return;
        partySize = partyIds.size();
        runId = UUID.randomUUID().toString();
        wave = 0;
        running = true;
        List<Player> activePlayers = getActivePlayers();
        if (activePlayers.isEmpty()) {
            running = false;
            partyIds.clear();
            runId = null;
            return;
        }
        expeditionWorld = activePlayers.get(0).getWorld();
        previousWorldTime = expeditionWorld.getTime();
        Boolean daylightCycle = expeditionWorld.getGameRuleValue(GameRule.DO_DAYLIGHT_CYCLE);
        previousDaylightCycle = daylightCycle == null || daylightCycle;
        expeditionWorld.setTime(Math.floorMod(
            plugin.getConfig().getLong("pve.expedition.start-time", 18000L), 24000L));
        if (plugin.getConfig().getBoolean("pve.expedition.lock-daylight-cycle", true))
            expeditionWorld.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, false);
        previousNightVision.clear();
        for (Player player : getActivePlayers()) {
            if (plugin.getConfig().getBoolean("pve.night-vision.enabled", true)) {
                PotionEffect previous = player.getPotionEffect(PotionEffectType.NIGHT_VISION);
                if (previous != null) previousNightVision.put(player.getUniqueId(), previous);
                applyNightVision(player);
            }
            player.sendMessage(ChatColor.GOLD + "원정 시작! 파티 " + partySize
                + "명과 함께 5개 웨이브와 최종 보스를 돌파하세요.");
            player.sendMessage(ChatColor.GRAY + "동료가 쓰러져도 남은 대원이 전투를 이어갈 수 있습니다.");
        }
        if (nightVisionRefreshTask != null) nightVisionRefreshTask.cancel();
        if (plugin.getConfig().getBoolean("pve.night-vision.enabled", true)) {
            long refreshTicks = Math.max(100L, plugin.getConfig().getLong(
                "pve.night-vision.refresh-interval-ticks", 300L));
            nightVisionRefreshTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
                if (!running) return;
                for (Player player : getActivePlayers()) applyNightVision(player);
            }, refreshTicks, refreshTicks);
        }
        plugin.getLogger().info("Co-op PvE expedition started party=" + partySize + " world-time=" + expeditionWorld.getTime() + " daylight-cycle=" + expeditionWorld.getGameRuleValue(GameRule.DO_DAYLIGHT_CYCLE) + " run=" + runId);
        spawnNextWave();
    }

    private void applyNightVision(Player player) {
        player.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION,
            20 * 60 * 20, 0, true, false, false), true);
    }

    private List<Player> getActivePlayers() {
        List<Player> result = new ArrayList<>();
        for (UUID id : partyIds) {
            Player player = Bukkit.getPlayer(id);
            if (player != null && player.isOnline() && plugin.getMatchManager().isParticipant(id))
                result.add(player);
        }
        return result;
    }

    private Location partyCentre(List<Player> players) {
        Player first = players.get(0);
        double x = 0, y = 0, z = 0;
        for (Player player : players) {
            x += player.getLocation().getX();
            y += player.getLocation().getY();
            z += player.getLocation().getZ();
        }
        return new Location(first.getWorld(), x / players.size(), y / players.size(), z / players.size());
    }

    private void spawnNextWave() {
        if (!running) return;
        List<Player> players = getActivePlayers();
        if (players.isEmpty()) {
            plugin.getMatchManager().finishPve(false);
            return;
        }
        Location centre = partyCentre(players);
        wave++;
        if (wave <= 5) {
            int count = wave == 5
                ? PveBalancePolicy.waveFiveEnemyCount(players.size(),
                    plugin.getConfig().getInt("pve.wave-five.base-enemies", 8),
                    plugin.getConfig().getInt("pve.wave-five.extra-enemies-per-player", 1))
                : 3 + wave * 2 + (partySize - 1) * 2;
            List<EntityType> types = switch (wave) {
                case 1 -> List.of(EntityType.ZOMBIE, EntityType.SPIDER);
                case 2 -> List.of(EntityType.SKELETON, EntityType.HUSK, EntityType.ZOMBIE);
                case 3 -> List.of(EntityType.PILLAGER, EntityType.VINDICATOR, EntityType.SPIDER);
                case 4 -> List.of(EntityType.STRAY, EntityType.HUSK, EntityType.PILLAGER);
                default -> List.of(EntityType.VINDICATOR, EntityType.PILLAGER, EntityType.RAVAGER);
            };
            for (int i = 0; i < count; i++) {
                EntityType type = wave == 5
                    ? (i == count - 1 ? EntityType.RAVAGER
                        : (i % 2 == 0 ? EntityType.VINDICATOR : EntityType.PILLAGER))
                    : types.get(i % types.size());
                // Wave 5 has one elite captain and one Ravager, rather than several
                // overlapping elite/Ravager threats in the same spawn batch.
                boolean elite = wave == 5 && i == 0;
                spawnTagged(centre.getWorld(), centre, type, "wave-" + wave + "-" + i,
                    wave >= 5 ? 2 : 1, elite);
            }
            for (Player player : players)
                player.sendTitle(ChatColor.YELLOW + "WAVE " + wave, ChatColor.WHITE + "적 " + count + "마리 · 파티 " + partySize + "명", 8, 45, 12);
            plugin.getLogger().info("PvE wave " + wave + " spawned=" + activeMobs.size() + " party=" + partySize);
        } else {
            spawnTagged(centre.getWorld(), centre, EntityType.WARDEN, "final-boss", 5, true);
            for (Player player : players) {
                player.sendTitle(ChatColor.DARK_RED + "최종 보스", ChatColor.LIGHT_PURPLE + "고대의 감시자가 깨어났습니다", 10, 70, 15);
                player.sendMessage(ChatColor.RED + "최종 보스가 등장했습니다. 파티원과 협력해 공격 패턴을 살피세요!");
            }
            plugin.getLogger().info("PvE final boss spawned party=" + partySize);
        }
    }


    /** Gives surviving expedition members one deterministic medical resupply after each cleared wave. */
    private void grantWaveSupply() {
        String type = switch (wave) {
            case 1, 2 -> "bandage";
            case 3, 4 -> "medkit";
            default -> "injector";
        };
        String label = switch (type) {
            case "bandage" -> "응급 붕대";
            case "medkit" -> "전술 구급 키트";
            default -> "아드레날린 주사기";
        };
        var reward = plugin.getCombatSupplyManager().createLootSupply(type, 1);
        for (Player player : getActivePlayers()) {
            for (var leftover : player.getInventory().addItem(reward.clone()).values())
                player.getWorld().dropItemNaturally(player.getLocation(), leftover);
            player.sendMessage(ChatColor.GOLD + "원정 보급 획득: " + label + " 1개");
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
        if (mob instanceof Mob hostile) hostile.setRemoveWhenFarAway(false);
        mob.setCustomName(elite ? ChatColor.DARK_RED + "정예 " + wave + "단계 적" : ChatColor.RED + "원정 적");
        mob.setCustomNameVisible(true);

        int activePartySize = Math.max(1, getActivePlayers().size());
        if (activePartySize > 1) {
            int boostAmplifier = type == EntityType.WARDEN
                ? activePartySize - 1 : activePartySize - 2;
            mob.addPotionEffect(new PotionEffect(PotionEffectType.HEALTH_BOOST,
                20 * 60 * 20, boostAmplifier));
            mob.setHealth(mob.getMaxHealth());
        }
        if (elite) {
            mob.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 20 * 60 * 20, 0));
            mob.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 20 * 60 * 20, 0));
        }
        if (mob instanceof Mob hostile) {
            List<Player> players = getActivePlayers();
            Player target = players.stream().min((a, b) ->
                Double.compare(a.getLocation().distanceSquared(at), b.getLocation().distanceSquared(at))).orElse(null);
            if (target != null) hostile.setTarget(target);
        }
        activeMobs.add(mob.getUniqueId());
    }

    private Location findStreetSpawn(World world, Location centre) {
        int feetY = centre.getBlockY();
        Set<org.bukkit.Material> street = Set.of(
            org.bukkit.Material.BLACK_CONCRETE, org.bukkit.Material.GRAY_CONCRETE,
            org.bukkit.Material.SMOOTH_STONE, org.bukkit.Material.LIGHT_GRAY_CONCRETE,
            org.bukkit.Material.WHITE_CONCRETE);
        for (int attempt = 0; attempt < 120; attempt++) {
            double angle = Math.random() * Math.PI * 2.0;
            double distance = 10.0 + Math.random() * 16.0;
            int x = centre.getBlockX() + (int) Math.round(Math.cos(angle) * distance);
            int z = centre.getBlockZ() + (int) Math.round(Math.sin(angle) * distance);
            var ground = world.getBlockAt(x, feetY - 1, z);
            var feet = world.getBlockAt(x, feetY, z);
            var head = world.getBlockAt(x, feetY + 1, z);
            if (!street.contains(ground.getType()) || !feet.isPassable() || !head.isPassable()) continue;
            return new Location(world, x + 0.5, feetY, z + 0.5);
        }
        return centre.clone();
    }


    /** PvE-only damage tuning: skill and weapon hits are both player-attributed damage. */
    @EventHandler(ignoreCancelled = true)
    public void onExpeditionOutgoingDamage(EntityDamageByEntityEvent event) {
        if (!running || !isOwnedMob(event.getEntity())) return;
        Player attacker = null;
        if (event.getDamager() instanceof Player player) {
            attacker = player;
        } else if (event.getDamager() instanceof Projectile projectile
            && projectile.getShooter() instanceof Player player) {
            attacker = player;
        }
        if (attacker == null || !partyIds.contains(attacker.getUniqueId())
            || !plugin.getMatchManager().isParticipant(attacker.getUniqueId())) return;
        double multiplier = PveBalancePolicy.playerDamageMultiplier(plugin.getConfig().getDouble(
            "pve.combat.player-damage-multiplier", 1.30));
        event.setDamage(event.getDamage() * multiplier);
    }

    /** Reduce only incoming damage to active expedition members; PvP is untouched. */
    @EventHandler(ignoreCancelled = true)
    public void onExpeditionIncomingDamage(EntityDamageEvent event) {
        if (!running || !(event.getEntity() instanceof Player player)
            || !partyIds.contains(player.getUniqueId())
            || !plugin.getMatchManager().isParticipant(player.getUniqueId())) return;
        double multiplier = PveBalancePolicy.playerDamageTakenMultiplier(plugin.getConfig().getDouble(
            "pve.combat.player-damage-taken-multiplier", 0.75));
        event.setDamage(event.getDamage() * multiplier);
    }

    @EventHandler
    public void onTaggedMobDeath(EntityDeathEvent event) {
        var mob = event.getEntity();
        String entityRun = mob.getPersistentDataContainer().get(runKey, PersistentDataType.STRING);
        if (!running || entityRun == null || !entityRun.equals(runId)) return;
        String reward = mob.getPersistentDataContainer().get(rewardKey, PersistentDataType.STRING);
        if (!activeMobs.remove(mob.getUniqueId())) return;
        Player killer = mob.getKiller();
        if (killer != null && partyIds.contains(killer.getUniqueId())) {
            boolean elite = mob.getPersistentDataContainer().getOrDefault(eliteKey, PersistentDataType.BYTE, (byte) 0) == (byte) 1;
            int points = "final-boss".equals(reward) ? 5 : elite ? 2 : 1;
            plugin.getProgressionManager().addScore(killer, points, "pve:" + runId + ":" + reward);
            plugin.getTitleManager().recordPveKill(killer);
        }
        if (activeMobs.isEmpty()) {
            if (wave >= 6) {
                running = false;
                for (UUID id : partyIds) {
                    Player player = Bukkit.getPlayer(id);
                    if (player != null && player.isOnline()) {
                        player.sendTitle(ChatColor.GOLD + "원정 성공!", ChatColor.YELLOW + "최종 보스를 처치했습니다", 10, 80, 20);
                        plugin.getTitleManager().recordPveBossKill(player);
                    }
                }
                plugin.getMatchManager().finishPve(true);
            } else {
                grantWaveSupply();
                for (UUID id : partyIds) {
                    Player player = Bukkit.getPlayer(id);
                    if (player != null && player.isOnline() && wave == 5)
                        plugin.getTitleManager().recordPveWaveFive(player);
                    if (player != null && player.isOnline())
                        player.sendMessage(ChatColor.GREEN + "웨이브 " + wave + " 클리어! 5초 후 다음 웨이브가 시작됩니다.");
                }
                nextWaveTask = Bukkit.getScheduler().runTaskLater(plugin, this::spawnNextWave, 100L);
            }
        }
    }

    public void stop() {
        running = false;
        if (nightVisionRefreshTask != null) nightVisionRefreshTask.cancel();
        nightVisionRefreshTask = null;
        for (UUID id : new HashSet<>(partyIds)) {
            Player player = Bukkit.getPlayer(id);
            if (player == null || !player.isOnline()) continue;
            player.removePotionEffect(PotionEffectType.NIGHT_VISION);
            PotionEffect previous = previousNightVision.get(id);
            if (previous != null && previous.getDuration() > 0) player.addPotionEffect(previous, true);
        }
        previousNightVision.clear();
        if (expeditionWorld != null) {
            expeditionWorld.setTime(previousWorldTime);
            expeditionWorld.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, previousDaylightCycle);
            expeditionWorld = null;
        }
        int removedCount = 0;
        if (nextWaveTask != null) nextWaveTask.cancel();
        nextWaveTask = null;
        for (UUID id : new ArrayList<>(activeMobs)) {
            var entity = Bukkit.getEntity(id);
            if (entity != null) { entity.remove(); removedCount++; }
        }
        activeMobs.clear();
        if (removedCount > 0) plugin.getLogger().info("PvE expedition cleanup removed=" + removedCount);
        partyIds.clear();
        runId = null;
        wave = 0;
        partySize = 0;
    }
}
