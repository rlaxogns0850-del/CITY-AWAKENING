package kr.cityawakening.core;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Barrel;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

public final class SupplyDropManager {
    private final CityAwakeningPlugin plugin;
    private final Set<Location> activeDrops = new HashSet<>();
    private BukkitTask task;

    public SupplyDropManager(CityAwakeningPlugin plugin) { this.plugin = plugin; }

    public void start(World world, Location center) {
        stop();
        task = Bukkit.getScheduler().runTaskTimer(plugin, () -> createDrop(world, center), 1200L, 2400L);
    }

    private void createDrop(World world, Location center) {
        if (plugin.getMatchManager() == null || plugin.getMatchManager().getState() != MatchState.ACTIVE) return;
        double radius = Math.max(8.0, Math.min(55.0, world.getWorldBorder().getSize() / 2.0 - 8.0));
        int x = center.getBlockX() + ThreadLocalRandom.current().nextInt((int)-radius, (int)radius + 1);
        int z = center.getBlockZ() + ThreadLocalRandom.current().nextInt((int)-radius, (int)radius + 1);
        Block ground = world.getHighestBlockAt(x, z);
        Block target = ground.getRelative(0, 1, 0);
        if (!ground.getType().isSolid() || !target.getType().isAir()) return;
        target.setType(Material.BARREL, false);
        if (!(target.getState() instanceof Barrel barrel)) {
            target.setType(Material.AIR, false);
            return;
        }
        Inventory inventory = barrel.getInventory();
        inventory.addItem(new ItemStack(Material.GOLDEN_APPLE, 2));
        inventory.addItem(new ItemStack(Material.ENDER_PEARL, 2));
        inventory.addItem(new ItemStack(Material.COOKED_BEEF, 12));
        inventory.addItem(new ItemStack(Material.ARROW, 24));
        inventory.addItem(new ItemStack(Material.SHIELD, 1));
        inventory.addItem(new ItemStack(Material.DIAMOND, 3));
        Location location = target.getLocation();
        activeDrops.add(location);
        for (Player player : world.getPlayers())
            player.sendMessage(ChatColor.GOLD + "보급품이 투하되었습니다: X " + x + " / Z " + z);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (target.getType() == Material.BARREL) target.setType(Material.AIR, false);
            activeDrops.remove(location);
        }, 1800L);
        plugin.getLogger().info("Supply drop created at " + world.getName() + " " + x + ", " + target.getY() + ", " + z);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        for (Location location : new HashSet<>(activeDrops)) {
            if (location.getBlock().getType() == Material.BARREL)
                location.getBlock().setType(Material.AIR, false);
        }
        activeDrops.clear();
    }
}
