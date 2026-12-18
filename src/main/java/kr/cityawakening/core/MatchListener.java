package kr.cityawakening.core;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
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

    @EventHandler(ignoreCancelled = true)
    public void onFriendlyFire(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;
        Player attacker = null;
        if (event.getDamager() instanceof Player player) attacker = player;
        else if (event.getDamager() instanceof Projectile projectile
            && projectile.getShooter() instanceof Player player) attacker = player;
        if (attacker == null) return;
        if (!attacker.getUniqueId().equals(victim.getUniqueId())
            && plugin.getTeamManager().isSameTeam(attacker.getUniqueId(), victim.getUniqueId())) {
            event.setCancelled(true);
        }
    }
}
