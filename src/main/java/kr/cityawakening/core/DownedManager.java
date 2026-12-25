package kr.cityawakening.core;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.entity.Projectile;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class DownedManager implements Listener {
    private static final int DOWNED_SECONDS = 30;
    private static final int REVIVE_SECONDS = 5;
    private final CityAwakeningPlugin plugin;
    private final Set<UUID> downed = new HashSet<>();
    private final Map<UUID, Float> previousWalkSpeeds = new HashMap<>();
    private final Map<UUID, BukkitTask> expiryTasks = new HashMap<>();
    private final Map<UUID, BukkitTask> reviveTasks = new HashMap<>();

    public DownedManager(CityAwakeningPlugin plugin) { this.plugin = plugin; }

    public boolean isDowned(UUID id) { return downed.contains(id); }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onLethalDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (downed.contains(player.getUniqueId())) {
            event.setCancelled(true);
            return;
        }
        MatchManager match = plugin.getMatchManager();
        if (match == null || match.getState() != MatchState.ACTIVE
            || match.getMode() != GameModeType.TEAM || !match.isParticipant(player.getUniqueId())) return;
        if (event instanceof EntityDamageByEntityEvent byEntity) {
            Player attacker = null;
            if (byEntity.getDamager() instanceof Player direct) attacker = direct;
            else if (byEntity.getDamager() instanceof Projectile projectile
                && projectile.getShooter() instanceof Player shooter) attacker = shooter;
            if (attacker != null && match.isParticipant(attacker.getUniqueId())
                && plugin.getTeamManager().isSameTeam(attacker.getUniqueId(), player.getUniqueId())) {
                event.setCancelled(true);
                return;
            }
        }
        if (player.getHealth() - event.getFinalDamage() > 0.0) return;
        recordLethalPlayerHit(event, player);
        event.setCancelled(true);
        putDown(player);
    }


    private void recordLethalPlayerHit(EntityDamageEvent event, Player victim) {
        if (!(event instanceof EntityDamageByEntityEvent byEntity)) return;
        Player attacker = null;
        if (byEntity.getDamager() instanceof Player direct) attacker = direct;
        else if (byEntity.getDamager() instanceof Projectile projectile
            && projectile.getShooter() instanceof Player shooter) attacker = shooter;
        if (attacker == null || attacker.equals(victim)) return;

        MatchManager match = plugin.getMatchManager();
        if (match == null || match.getState() != MatchState.ACTIVE
            || !match.isParticipant(victim.getUniqueId())
            || !match.isParticipant(attacker.getUniqueId())
            || plugin.getTeamManager().isSameTeam(attacker.getUniqueId(), victim.getUniqueId())) return;

        plugin.getMatchStatsManager().recordDamage(attacker.getUniqueId(), victim.getUniqueId(),
            event.getFinalDamage(), System.currentTimeMillis());
    }

    private void putDown(Player player) {
        UUID id = player.getUniqueId();
        if (!downed.add(id)) return;
        previousWalkSpeeds.put(id, player.getWalkSpeed());
        player.setHealth(1.0);
        player.setWalkSpeed(0.0f);
        player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, DOWNED_SECONDS * 20, 10, true, false, false));
        player.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, DOWNED_SECONDS * 20, 5, true, false, false));
        player.setGlowing(true);
        player.sendMessage(ChatColor.RED + "쓰러졌습니다! 팀원이 5초 동안 웅크리고 우클릭하면 구조할 수 있습니다. 30초 후 탈락합니다.");
        for (Player online : Bukkit.getOnlinePlayers())
            if (!online.equals(player)) online.sendMessage(ChatColor.YELLOW + player.getName() + " 플레이어가 쓰러졌습니다.");
        BukkitTask expiry = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!downed.contains(id)) return;
            Player current = Bukkit.getPlayer(id);
            if (current != null && current.isOnline()) current.setHealth(0.0);
            clearPlayer(id);
        }, DOWNED_SECONDS * 20L);
        expiryTasks.put(id, expiry);
    }

    @EventHandler(ignoreCancelled = true)
    public void onReviveInteract(PlayerInteractEntityEvent event) {
        if (!(event.getRightClicked() instanceof Player target)) return;
        Player reviver = event.getPlayer();
        UUID targetId = target.getUniqueId();
        if (!downed.contains(targetId) || !reviver.isSneaking()) return;
        MatchManager match = plugin.getMatchManager();
        if (match == null || match.getState() != MatchState.ACTIVE
            || !match.isParticipant(reviver.getUniqueId())
            || downed.contains(reviver.getUniqueId())
            || !plugin.getTeamManager().isSameTeam(reviver.getUniqueId(), targetId)) return;
        event.setCancelled(true);
        if (reviveTasks.containsKey(targetId)) {
            reviver.sendMessage(ChatColor.YELLOW + "이미 구조가 진행 중입니다.");
            return;
        }
        reviver.sendMessage(ChatColor.GREEN + "구조 중입니다. 5초 동안 대상 근처에서 웅크린 상태를 유지하세요.");
        final int[] elapsed = {0};
        BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!downed.contains(targetId)) {
                cancelRevive(targetId);
                return;
            }
            Player rescuer = Bukkit.getPlayer(reviver.getUniqueId());
            Player patient = Bukkit.getPlayer(targetId);
            if (rescuer == null || patient == null || !rescuer.isOnline() || !patient.isOnline()
                || !rescuer.isSneaking() || rescuer.getWorld() != patient.getWorld()
                || rescuer.getLocation().distanceSquared(patient.getLocation()) > 9.0
                || !plugin.getTeamManager().isSameTeam(rescuer.getUniqueId(), patient.getUniqueId())) {
                if (rescuer != null) rescuer.sendMessage(ChatColor.RED + "구조가 중단되었습니다.");
                cancelRevive(targetId);
                return;
            }
            elapsed[0]++;
            if (elapsed[0] >= REVIVE_SECONDS) {
                revive(patient, rescuer);
                cancelRevive(targetId);
            }
        }, 20L, 20L);
        reviveTasks.put(targetId, task);
    }

    private void revive(Player target, Player reviver) {
        UUID id = target.getUniqueId();
        if (!downed.remove(id)) return;
        BukkitTask expiry = expiryTasks.remove(id);
        if (expiry != null) expiry.cancel();
        target.setWalkSpeed(previousWalkSpeeds.getOrDefault(id, 0.2f));
        previousWalkSpeeds.remove(id);
        target.removePotionEffect(PotionEffectType.SLOWNESS);
        target.removePotionEffect(PotionEffectType.WEAKNESS);
        target.setGlowing(false);
        target.setHealth(Math.min(target.getMaxHealth(), 8.0));
        target.setFoodLevel(Math.max(target.getFoodLevel(), 8));
        target.setGameMode(GameMode.ADVENTURE);
        plugin.getMatchStatsManager().clearCombatHistory(id);
        target.sendMessage(ChatColor.GREEN + "구조되었습니다! 다시 전투에 참여할 수 있습니다.");
        plugin.getMatchStatsManager().recordRevive(reviver.getUniqueId());
        reviver.sendMessage(ChatColor.GREEN + target.getName() + " 플레이어를 구조했습니다.");
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) { clearPlayer(event.getEntity().getUniqueId()); }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) { clearPlayer(event.getPlayer().getUniqueId()); }

    private void cancelRevive(UUID id) {
        BukkitTask task = reviveTasks.remove(id);
        if (task != null) task.cancel();
    }

    public void clearPlayer(UUID id) {
        downed.remove(id);
        BukkitTask expiry = expiryTasks.remove(id);
        if (expiry != null) expiry.cancel();
        cancelRevive(id);
        Player player = Bukkit.getPlayer(id);
        Float speed = previousWalkSpeeds.remove(id);
        if (player != null && speed != null) {
            player.setWalkSpeed(speed);
            player.removePotionEffect(PotionEffectType.SLOWNESS);
            player.removePotionEffect(PotionEffectType.WEAKNESS);
            player.setGlowing(false);
        }
    }

    public void clearAll() {
        for (UUID id : new HashSet<>(downed)) clearPlayer(id);
        for (BukkitTask task : expiryTasks.values()) task.cancel();
        for (BukkitTask task : reviveTasks.values()) task.cancel();
        expiryTasks.clear();
        reviveTasks.clear();
        downed.clear();
        previousWalkSpeeds.clear();
    }
}
