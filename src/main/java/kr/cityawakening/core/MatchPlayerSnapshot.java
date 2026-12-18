package kr.cityawakening.core;

import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;

import java.util.Collection;

/** Preserves player state so a match never destroys their pre-game inventory. */
final class MatchPlayerSnapshot {
    private final ItemStack[] storage;
    private final ItemStack[] armor;
    private final ItemStack offhand;
    private final GameMode gameMode;
    private final double health;
    private final int food;
    private final float saturation;
    private final int level;
    private final float exp;
    private final int totalExp;
    private final int fireTicks;
    private final Collection<PotionEffect> effects;

    private MatchPlayerSnapshot(Player player) {
        storage = cloneItems(player.getInventory().getStorageContents());
        armor = cloneItems(player.getInventory().getArmorContents());
        offhand = cloneItem(player.getInventory().getItemInOffHand());
        gameMode = player.getGameMode();
        health = player.getHealth();
        food = player.getFoodLevel();
        saturation = player.getSaturation();
        level = player.getLevel();
        exp = player.getExp();
        totalExp = player.getTotalExperience();
        fireTicks = player.getFireTicks();
        effects = java.util.List.copyOf(player.getActivePotionEffects());
    }

    static MatchPlayerSnapshot capture(Player player) {
        return new MatchPlayerSnapshot(player);
    }

    void restore(Player player) {
        player.getInventory().clear();
        player.getInventory().setStorageContents(cloneItems(storage));
        player.getInventory().setArmorContents(cloneItems(armor));
        player.getInventory().setItemInOffHand(cloneItem(offhand));
        player.setGameMode(gameMode);
        player.setFoodLevel(food);
        player.setSaturation(saturation);
        player.setLevel(level);
        player.setExp(exp);
        player.setTotalExperience(totalExp);
        player.setFireTicks(fireTicks);
        for (PotionEffect effect : player.getActivePotionEffects()) player.removePotionEffect(effect.getType());
        for (PotionEffect effect : effects) player.addPotionEffect(effect);
        double safeHealth = Math.max(1.0, Math.min(player.getMaxHealth(), health));
        player.setHealth(safeHealth);
        player.updateInventory();
    }

    private static ItemStack[] cloneItems(ItemStack[] source) {
        ItemStack[] copy = new ItemStack[source.length];
        for (int i = 0; i < source.length; i++) copy[i] = cloneItem(source[i]);
        return copy;
    }

    private static ItemStack cloneItem(ItemStack item) {
        return item == null ? null : item.clone();
    }
}
