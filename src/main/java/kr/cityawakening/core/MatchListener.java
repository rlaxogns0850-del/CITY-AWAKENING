package kr.cityawakening.core;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

public final class MatchListener implements Listener {
    private final CityAwakeningPlugin plugin;
    public MatchListener(CityAwakeningPlugin plugin) { this.plugin = plugin; }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        plugin.getMatchManager().handleJoin(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.getMatchManager().handleQuit(event.getPlayer());
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        if (plugin.getMatchManager().getState() == MatchState.ACTIVE
            && plugin.getMatchManager().isParticipant(player.getUniqueId())) {
            event.setKeepInventory(true);
            event.getDrops().clear();
            event.setDroppedExp(0);
        }
        plugin.getMatchManager().handleDeath(player, player.getKiller());
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        plugin.getMatchManager().handleRespawn(event);
    }


    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCombatDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;
        Player attacker = null;
        if (event.getDamager() instanceof Player direct) attacker = direct;
        else if (event.getDamager() instanceof Projectile projectile
            && projectile.getShooter() instanceof Player shooter) attacker = shooter;
        if (attacker == null || attacker.equals(victim) || event.getFinalDamage() <= 0.0) return;

        MatchManager match = plugin.getMatchManager();
        if (match == null || match.getState() != MatchState.ACTIVE
            || match.getMode() == GameModeType.PVE
            || !match.isParticipant(victim.getUniqueId())
            || !match.isParticipant(attacker.getUniqueId())) return;
        if (match.getMode() == GameModeType.TEAM
            && plugin.getTeamManager().isSameTeam(attacker.getUniqueId(), victim.getUniqueId())) return;

        plugin.getMatchStatsManager().recordDamage(attacker.getUniqueId(), victim.getUniqueId(),
            event.getFinalDamage(), System.currentTimeMillis());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void onFriendlyFire(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;
        Player attacker = null;
        if (event.getDamager() instanceof Player player) attacker = player;
        else if (event.getDamager() instanceof Projectile projectile
            && projectile.getShooter() instanceof Player player) attacker = player;
        if (attacker == null) return;

        MatchManager match = plugin.getMatchManager();
        boolean activeMatch = match != null && match.getState() == MatchState.ACTIVE;
        boolean attackerParticipant = activeMatch && match.isParticipant(attacker.getUniqueId());
        boolean victimParticipant = activeMatch && match.isParticipant(victim.getUniqueId());
        boolean bothParticipants = activeMatch
            && match.isParticipant(attacker.getUniqueId())
            && match.isParticipant(victim.getUniqueId());
        // In PvE every participant is a party ally; in team PvP only same-team players are allies.
        boolean friendlyFire = bothParticipants && (match.getMode() == GameModeType.PVE
            || (match.getMode() == GameModeType.TEAM
                && plugin.getTeamManager().isSameTeam(attacker.getUniqueId(), victim.getUniqueId())));
        boolean attackerDowned = plugin.getDownedManager().isDowned(attacker.getUniqueId());
        boolean victimDowned = plugin.getDownedManager().isDowned(victim.getUniqueId());
        boolean selfDamage = attacker.getUniqueId().equals(victim.getUniqueId());

        if (!MatchCombatPolicy.canDamage(activeMatch, attackerParticipant, victimParticipant,
            friendlyFire, attackerDowned, victimDowned, selfDamage)) {
            event.setCancelled(true);
        }
    }
}
