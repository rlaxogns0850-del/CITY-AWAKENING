package kr.cityawakening.core;

import org.bukkit.GameMode;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** Preserves player state across match completion, reconnects, and server restarts. */
final class MatchPlayerSnapshot {
    private static final int FORMAT_VERSION = 1;

    private final ItemStack[] storage;
    private final ItemStack[] armor;
    private final ItemStack offhand;
    private final ItemStack cursor;
    private final int heldSlot;
    private final boolean allowFlight;
    private final boolean flying;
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
        this(
            player.getInventory().getStorageContents(),
            player.getInventory().getArmorContents(),
            player.getInventory().getItemInOffHand(),
            player.getItemOnCursor(),
            player.getInventory().getHeldItemSlot(),
            player.getAllowFlight(),
            player.isFlying(),
            player.getGameMode(),
            player.getHealth(),
            player.getFoodLevel(),
            player.getSaturation(),
            player.getLevel(),
            player.getExp(),
            player.getTotalExperience(),
            player.getFireTicks(),
            player.getActivePotionEffects()
        );
    }

    MatchPlayerSnapshot(ItemStack[] storage, ItemStack[] armor, ItemStack offhand, ItemStack cursor,
                        int heldSlot, boolean allowFlight, boolean flying,
                        GameMode gameMode, double health, int food, float saturation,
                        int level, float exp, int totalExp, int fireTicks,
                        Collection<PotionEffect> effects) {
        this.storage = cloneItems(storage);
        this.armor = cloneItems(armor);
        this.offhand = cloneItem(offhand);
        this.cursor = cloneItem(cursor);
        this.heldSlot = Math.max(0, Math.min(8, heldSlot));
        this.allowFlight = allowFlight;
        this.flying = flying && allowFlight;
        this.gameMode = gameMode == null ? GameMode.ADVENTURE : gameMode;
        this.health = health;
        this.food = food;
        this.saturation = saturation;
        this.level = level;
        this.exp = exp;
        this.totalExp = totalExp;
        this.fireTicks = fireTicks;
        this.effects = List.copyOf(effects);
    }

    static MatchPlayerSnapshot capture(Player player) {
        return new MatchPlayerSnapshot(player);
    }

    void saveTo(ConfigurationSection section) {
        section.set("format-version", FORMAT_VERSION);
        section.set("game-mode", gameMode.name());
        section.set("health", health);
        section.set("food", food);
        section.set("saturation", saturation);
        section.set("level", level);
        section.set("exp", exp);
        section.set("total-exp", totalExp);
        section.set("fire-ticks", fireTicks);
        section.set("held-slot", heldSlot);
        section.set("allow-flight", allowFlight);
        section.set("flying", flying);

        section.set("storage-size", storage.length);
        ConfigurationSection storageSection = section.createSection("storage");
        for (int slot = 0; slot < storage.length; slot++) {
            if (storage[slot] != null) storageSection.set(Integer.toString(slot), storage[slot]);
        }

        section.set("armor-size", armor.length);
        ConfigurationSection armorSection = section.createSection("armor");
        for (int slot = 0; slot < armor.length; slot++) {
            if (armor[slot] != null) armorSection.set(Integer.toString(slot), armor[slot]);
        }

        section.set("offhand", offhand);
        section.set("cursor", cursor);
        ConfigurationSection effectSection = section.createSection("effects");
        int index = 0;
        for (PotionEffect effect : effects) {
            ConfigurationSection savedEffect = effectSection.createSection(Integer.toString(index++));
            savedEffect.set("type", effect.getType().getKey().toString());
            savedEffect.set("duration", effect.getDuration());
            savedEffect.set("amplifier", effect.getAmplifier());
            savedEffect.set("ambient", effect.isAmbient());
            savedEffect.set("particles", effect.hasParticles());
            savedEffect.set("icon", effect.hasIcon());
        }
    }

    static MatchPlayerSnapshot loadFrom(ConfigurationSection section) {
        int version = section.getInt("format-version", 1);
        if (version != FORMAT_VERSION) {
            throw new IllegalArgumentException("Unsupported player snapshot format: " + version);
        }

        int storageSize = Math.max(0, Math.min(256, section.getInt("storage-size", 36)));
        int armorSize = Math.max(0, Math.min(16, section.getInt("armor-size", 4)));
        ItemStack[] storage = readItems(section.getConfigurationSection("storage"), storageSize);
        ItemStack[] armor = readItems(section.getConfigurationSection("armor"), armorSize);

        GameMode mode = GameMode.ADVENTURE;
        try {
            mode = GameMode.valueOf(section.getString("game-mode", "ADVENTURE"));
        } catch (IllegalArgumentException ignored) {
            // Invalid stored mode should not prevent inventory recovery.
        }

        List<PotionEffect> restoredEffects = new ArrayList<>();
        ConfigurationSection effectsSection = section.getConfigurationSection("effects");
        if (effectsSection != null) {
            for (String key : effectsSection.getKeys(false)) {
                ConfigurationSection savedEffect = effectsSection.getConfigurationSection(key);
                if (savedEffect == null) continue;
                NamespacedKey effectKey = NamespacedKey.fromString(savedEffect.getString("type", ""));
                if (effectKey == null) continue;
                PotionEffectType effectType = Registry.POTION_EFFECT_TYPE.get(effectKey);
                if (effectType == null) continue;

                int duration = savedEffect.getInt("duration", 0);
                if (duration == 0) continue;
                restoredEffects.add(new PotionEffect(
                    effectType,
                    duration,
                    Math.max(0, savedEffect.getInt("amplifier", 0)),
                    savedEffect.getBoolean("ambient", false),
                    savedEffect.getBoolean("particles", true),
                    savedEffect.getBoolean("icon", true)
                ));
            }
        }

        return new MatchPlayerSnapshot(
            storage,
            armor,
            section.getItemStack("offhand"),
            section.getItemStack("cursor"),
            Math.max(0, Math.min(8, section.getInt("held-slot", 0))),
            section.getBoolean("allow-flight", false),
            section.getBoolean("flying", false),
            mode,
            section.getDouble("health", 20.0),
            section.getInt("food", 20),
            (float) section.getDouble("saturation", 20.0),
            section.getInt("level", 0),
            (float) section.getDouble("exp", 0.0),
            section.getInt("total-exp", 0),
            section.getInt("fire-ticks", 0),
            restoredEffects
        );
    }

    void restore(Player player) {
        player.getInventory().clear();
        player.getInventory().setStorageContents(cloneItems(storage));
        player.getInventory().setArmorContents(cloneItems(armor));
        player.getInventory().setItemInOffHand(cloneItem(offhand));
        player.setItemOnCursor(cloneItem(cursor));
        player.getInventory().setHeldItemSlot(heldSlot);
        player.setGameMode(gameMode);
        player.setAllowFlight(allowFlight);
        player.setFlying(flying && allowFlight);
        player.setFoodLevel(food);
        player.setSaturation(saturation);
        player.setLevel(level);
        player.setExp(exp);
        player.setTotalExperience(totalExp);
        player.setFireTicks(fireTicks);
        for (PotionEffect effect : player.getActivePotionEffects())
            player.removePotionEffect(effect.getType());
        for (PotionEffect effect : effects)
            player.addPotionEffect(effect);
        double safeHealth = Math.max(1.0, Math.min(player.getMaxHealth(), health));
        player.setHealth(safeHealth);
        player.updateInventory();
    }

    private static ItemStack[] readItems(ConfigurationSection section, int size) {
        ItemStack[] items = new ItemStack[size];
        if (section == null) return items;
        for (String key : section.getKeys(false)) {
            try {
                int slot = Integer.parseInt(key);
                if (slot < 0 || slot >= size) continue;
                items[slot] = cloneItem(section.getItemStack(key));
            } catch (NumberFormatException ignored) {
                // Ignore malformed slot names while keeping other saved inventory slots.
            }
        }
        return items;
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
