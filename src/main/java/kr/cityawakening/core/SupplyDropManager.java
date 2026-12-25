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
        long interval = Math.max(20L, plugin.getConfig().getLong("match.supply-interval-seconds", 120L) * 20L);
        task = Bukkit.getScheduler().runTaskTimer(plugin, () -> createDrop(world, center), interval, interval);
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
        int roll = ThreadLocalRandom.current().nextInt(100);
        String eventName;
        if (roll < 40) {
            eventName = "의료 보급";
            inventory.addItem(plugin.getCombatSupplyManager().createLootSupply("bandage", 4));
            inventory.addItem(plugin.getCombatSupplyManager().createLootSupply("medkit", 2));
            inventory.addItem(plugin.getCombatSupplyManager().createLootSupply("injector", 1));
            inventory.addItem(new ItemStack(Material.COOKED_BEEF, 6));
        } else if (roll < 85) {
            eventName = "전투 보급";
            inventory.addItem(new ItemStack(Material.GOLDEN_APPLE, 1));
            inventory.addItem(new ItemStack(Material.ENDER_PEARL, 2));
            inventory.addItem(new ItemStack(Material.ARROW, 24));
            inventory.addItem(new ItemStack(Material.SHIELD, 1));
            inventory.addItem(plugin.getCombatSupplyManager().createLootSupply("bandage", 2));
        } else {
            eventName = "특수 전술 보급";
            inventory.addItem(new ItemStack(Material.GOLDEN_APPLE, 2));
            inventory.addItem(new ItemStack(Material.ENDER_PEARL, 3));
            inventory.addItem(plugin.getCombatSupplyManager().createLootSupply("medkit", 2));
            inventory.addItem(plugin.getCombatSupplyManager().createLootSupply("injector", 2));
            inventory.addItem(new ItemStack(Material.DIAMOND, 2));
        }
        Location location = target.getLocation();
        activeDrops.add(location);
        for (Player player : world.getPlayers()) {
            player.sendTitle(ChatColor.GOLD + eventName + " 투하!", ChatColor.YELLOW + "좌표 X " + x + " / Z " + z,
                10, 55, 15);
            player.playSound(player.getLocation(), org.bukkit.Sound.BLOCK_BEACON_ACTIVATE, 0.7f, 1.2f);
        }
        world.spawnParticle(org.bukkit.Particle.END_ROD, location.clone().add(0.5, 1.2, 0.5),
            24, 0.45, 0.7, 0.45, 0.04);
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
