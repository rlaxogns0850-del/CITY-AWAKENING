package kr.cityawakening.core;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Set;

/**
 * Ability-specific layer. Every registered ability has a bespoke active and
 * ultimate signature in addition to its base archetype and passive.
 */
public final class UniqueAbilityEngine {
    private static final Set<String> SUPPORTED_IDS = Set.of(
        "aether","atlas","helios","selene","nyx","zephyr","gaia","poseidon","ares","athena",
        "hermes","artemis","hephaestus","demeter","dionysus","hades","persephone","thor","freya","odin",
        "loki","fenrir","jormungandr","valkyrie","ra","anubis","isis","horus","set","osiris",
        "amaterasu","susanoo","tsukuyomi","izanagi","izanami","indra","agni","varuna","vayu","kali",
        "shiva","ganesha","fenice","griffin","kraken","chimera","cerberus","pegasus","titan","oracle"
    );
    private final Map<java.util.UUID, Integer> glowCounts = new HashMap<>();
    private final Map<java.util.UUID, Boolean> previousGlow = new HashMap<>();
    private final CityAwakeningPlugin plugin;

    public static Set<String> supportedIds() {
        return SUPPORTED_IDS;
    }

    public void clearPlayer(java.util.UUID id) {
        glowCounts.remove(id);
        Player player = Bukkit.getPlayer(id);
        Boolean wasGlowing = previousGlow.remove(id);
        if (player != null && wasGlowing != null)
            player.setGlowing(wasGlowing || plugin.getDownedManager().isDowned(id));
    }

    public void clearAll() {
        for (Map.Entry<java.util.UUID, Boolean> entry : previousGlow.entrySet()) {
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player != null) player.setGlowing(Boolean.TRUE.equals(entry.getValue())
                || plugin.getDownedManager().isDowned(entry.getKey()));
        }
        previousGlow.clear();
        glowCounts.clear();
    }

    public UniqueAbilityEngine(CityAwakeningPlugin plugin) {
        this.plugin = plugin;
    }

    public void cast(Player player, String id, boolean ultimate) {
        double m = ultimate ? 1.7 : 1.0;
        int ticks = ultimate ? 180 : 80;
        switch (id) {
            case "aether" -> { line(player, ultimate ? 16 : 9, 2.2, 3.0*m, 0.5); if (ultimate) pulse(player, 5, 2*m, 0.3, PotionEffectType.LEVITATION, 30); }
            case "atlas" -> { guard(player, ticks, ultimate ? 3 : 1); if (ultimate) pulse(player, 7, 2*m, 0.8, PotionEffectType.SLOWNESS, 50); }
            case "helios" -> fire(player, ultimate ? 13 : 7, 2.5*m, ultimate ? 110 : 55, PotionEffectType.BLINDNESS);
            case "selene" -> { reveal(player, ultimate ? 48 : 26, ticks + 50); mark(player, ultimate ? 18 : 10, ticks, PotionEffectType.SLOWNESS); }
            case "nyx" -> { player.addPotionEffect(effect(PotionEffectType.INVISIBILITY, ticks + 30, 0)); player.setVelocity(player.getLocation().getDirection().multiply(ultimate ? 1.8 : -0.8)); if (ultimate) pulse(player, 6, 2*m, 0.15, PotionEffectType.BLINDNESS, 45); }
            case "zephyr" -> { dash(player, ultimate ? 2.8 : 1.7, 0.35); player.addPotionEffect(effect(PotionEffectType.SPEED, ticks, ultimate ? 2 : 1)); if (ultimate) line(player, 12, 2.5, 3*m, 0.6); }
            case "gaia" -> pulse(player, ultimate ? 12 : 7, 3*m, 0.8, PotionEffectType.SLOWNESS, ultimate ? 100 : 55);
            case "poseidon" -> pull(player, ultimate ? 15 : 9, 2*m, PotionEffectType.SLOWNESS, ultimate ? 110 : 55);
            case "ares" -> { player.addPotionEffect(effect(PotionEffectType.STRENGTH, ticks, ultimate ? 2 : 1)); player.addPotionEffect(effect(PotionEffectType.SPEED, ticks, 0)); if (ultimate) pulse(player, 7, 3*m, 0.7, PotionEffectType.WEAKNESS, 55); }
            case "athena" -> { guard(player, ticks, ultimate ? 2 : 1); healAllies(player, ultimate ? 12 : 7, ultimate ? 5 : 2); }
            case "hermes" -> { dash(player, ultimate ? 3.2 : 2.0, 0.25); player.addPotionEffect(effect(PotionEffectType.SPEED, ticks, ultimate ? 3 : 1)); if (ultimate) line(player, 10, 2, 3*m, 0.4); }
            case "artemis" -> { mark(player, ultimate ? 24 : 14, ticks, PotionEffectType.WEAKNESS); reveal(player, ultimate ? 40 : 22, ticks); if (ultimate) line(player, 18, 2.2, 4*m, 0.2); }
            case "hephaestus" -> { fire(player, ultimate ? 13 : 8, 3*m, ticks + 30, PotionEffectType.WEAKNESS); player.addPotionEffect(effect(PotionEffectType.FIRE_RESISTANCE, ticks, 0)); }
            case "demeter" -> healAllies(player, ultimate ? 16 : 9, ultimate ? 8 : 4);
            case "dionysus" -> pulse(player, ultimate ? 11 : 6, 1.2*m, 0.15, PotionEffectType.WEAKNESS, ultimate ? 100 : 50);
            case "hades" -> drain(player, ultimate ? 13 : 7, 2.5*m);
            case "persephone" -> { healAllies(player, ultimate ? 14 : 8, ultimate ? 9 : 4); player.addPotionEffect(effect(PotionEffectType.REGENERATION, ticks + 30, ultimate ? 1 : 0)); }
            case "thor" -> lightning(player, ultimate ? 18 : 10, 3.5*m);
            case "freya" -> { leap(player, ultimate ? 1.6 : 0.9); player.addPotionEffect(effect(PotionEffectType.SLOW_FALLING, ticks + 30, 0)); player.addPotionEffect(effect(PotionEffectType.REGENERATION, ticks, 0)); }
            case "odin" -> { reveal(player, ultimate ? 55 : 30, ticks + 60); player.addPotionEffect(effect(PotionEffectType.RESISTANCE, ticks, ultimate ? 1 : 0)); if (ultimate) mark(player, 28, ticks, PotionEffectType.WEAKNESS); }
            case "loki" -> { player.addPotionEffect(effect(PotionEffectType.INVISIBILITY, ticks + 30, 0)); dash(player, ultimate ? 2.0 : 1.0, 0.2); if (ultimate) pulse(player, 7, 2*m, 0.1, PotionEffectType.BLINDNESS, 60); }
            case "fenrir" -> { leap(player, ultimate ? 1.0 : 0.5); line(player, ultimate ? 13 : 7, 2, 3*m, 0.6); pulse(player, 5, 0, 0, PotionEffectType.POISON, ticks); }
            case "jormungandr" -> pull(player, ultimate ? 18 : 11, 2.3*m, PotionEffectType.POISON, ticks + 50);
            case "valkyrie" -> { guard(player, ticks, ultimate ? 2 : 0); dash(player, ultimate ? 2.9 : 1.7, 0.65); line(player, ultimate ? 15 : 8, 2.5, 3*m, 0.8); }
            case "ra" -> fire(player, ultimate ? 17 : 9, 3*m, ticks + 40, PotionEffectType.BLINDNESS);
            case "anubis" -> mark(player, ultimate ? 20 : 11, ticks + 30, PotionEffectType.WITHER);
            case "isis" -> healAllies(player, ultimate ? 18 : 10, ultimate ? 10 : 5);
            case "horus" -> { leap(player, ultimate ? 1.5 : 0.85); reveal(player, ultimate ? 38 : 20, ticks + 40); }
            case "set" -> pull(player, ultimate ? 16 : 8, 1.8*m, PotionEffectType.LEVITATION, 45);
            case "osiris" -> { guard(player, ticks, ultimate ? 3 : 1); player.addPotionEffect(effect(PotionEffectType.REGENERATION, ticks, 0)); if (ultimate) pulse(player, 8, 2*m, 0.8, PotionEffectType.SLOWNESS, 60); }
            case "amaterasu" -> { line(player, ultimate ? 22 : 13, ultimate ? 4 : 2.5, 4*m, 0.25); fire(player, ultimate ? 9 : 5, 0, ticks + 40, null); }
            case "susanoo" -> pulse(player, ultimate ? 15 : 8, 3*m, ultimate ? 1.3 : 0.7, PotionEffectType.SLOWNESS, ticks);
            case "tsukuyomi" -> { pulse(player, ultimate ? 13 : 7, 0, 0, PotionEffectType.BLINDNESS, ticks + 30); mark(player, 14, ticks, PotionEffectType.SLOWNESS); }
            case "izanagi" -> { healAllies(player, ultimate ? 16 : 9, ultimate ? 8 : 4); player.addPotionEffect(effect(PotionEffectType.ABSORPTION, ticks, ultimate ? 1 : 0)); }
            case "izanami" -> pulse(player, ultimate ? 13 : 7, 3*m, 0.2, PotionEffectType.WITHER, ticks + 40);
            case "indra" -> lightning(player, ultimate ? 21 : 12, 4*m);
            case "agni" -> fire(player, ultimate ? 18 : 9, 3*m, ticks + 60, PotionEffectType.SLOWNESS);
            case "varuna" -> pull(player, ultimate ? 19 : 10, 2.2*m, PotionEffectType.SLOWNESS, ticks + 50);
            case "vayu" -> { dash(player, ultimate ? 3.0 : 1.85, 0.4); player.addPotionEffect(effect(PotionEffectType.SPEED, ticks, ultimate ? 3 : 1)); player.addPotionEffect(effect(PotionEffectType.SLOW_FALLING, 80, 0)); }
            case "kali" -> { pulse(player, ultimate ? 12 : 6, 4*m, 0.9, PotionEffectType.WEAKNESS, ticks); player.addPotionEffect(effect(PotionEffectType.STRENGTH, ticks, ultimate ? 2 : 1)); }
            case "shiva" -> { guard(player, ticks, ultimate ? 3 : 1); pulse(player, ultimate ? 14 : 7, 3*m, 1.2, PotionEffectType.SLOWNESS, ticks); }
            case "ganesha" -> { healAllies(player, ultimate ? 15 : 8, ultimate ? 8 : 4); player.addPotionEffect(effect(PotionEffectType.ABSORPTION, ticks, ultimate ? 2 : 0)); }
            case "fenice" -> { leap(player, ultimate ? 1.8 : 1.0); player.addPotionEffect(effect(PotionEffectType.SLOW_FALLING, ticks + 80, 0)); player.addPotionEffect(effect(PotionEffectType.REGENERATION, ticks, 0)); }
            case "griffin" -> { leap(player, ultimate ? 1.1 : 0.6); line(player, ultimate ? 15 : 8, 2.5, 3.2*m, 0.75); }
            case "kraken" -> pull(player, ultimate ? 17 : 9, 1.8*m, PotionEffectType.SLOWNESS, ticks + 70);
            case "chimera" -> { fire(player, ultimate ? 12 : 7, 2.4*m, ticks + 40, PotionEffectType.POISON); pulse(player, 8, ultimate ? 2*m : 0, 0.3, PotionEffectType.WEAKNESS, ticks); }
            case "cerberus" -> { pulse(player, ultimate ? 14 : 8, 4.5*m, 1.0, PotionEffectType.WITHER, ticks); player.addPotionEffect(effect(PotionEffectType.STRENGTH, ticks, ultimate ? 2 : 0)); }
            case "pegasus" -> { leap(player, ultimate ? 1.9 : 1.1); player.addPotionEffect(effect(PotionEffectType.SLOW_FALLING, ticks + 100, 0)); player.addPotionEffect(effect(PotionEffectType.SPEED, ticks, ultimate ? 2 : 0)); }
            case "titan" -> { guard(player, ticks, ultimate ? 3 : 2); player.addPotionEffect(effect(PotionEffectType.STRENGTH, ticks, ultimate ? 2 : 1)); if (ultimate) pulse(player, 11, 5*m, 1.4, PotionEffectType.SLOWNESS, 80); }
            case "oracle" -> { reveal(player, ultimate ? 62 : 34, ticks + 80); player.addPotionEffect(effect(PotionEffectType.NIGHT_VISION, ticks, 0)); if (ultimate) mark(player, 28, ticks, PotionEffectType.WEAKNESS); }
            default -> throw new IllegalArgumentException("Unregistered unique ability: " + id);
        }
    }

    public void tickPassive(Player player, String id) {
        switch (id) {
            case "aether" -> { if (!player.isOnGround()) buff(player, PotionEffectType.SLOW_FALLING, 30, 0); }
            case "atlas" -> { if (player.getHealth() <= player.getMaxHealth() * 0.45) buff(player, PotionEffectType.RESISTANCE, 25, 0); }
            case "helios" -> buff(player, PotionEffectType.FIRE_RESISTANCE, 30, 0);
            case "selene" -> buff(player, PotionEffectType.NIGHT_VISION, 260, 0);
            case "nyx" -> { if (player.getLocation().getBlock().getLightLevel() <= 7) buff(player, PotionEffectType.SPEED, 30, 0); }
            case "zephyr" -> buff(player, PotionEffectType.SPEED, 30, 0);
            case "gaia" -> { if (player.isOnGround()) buff(player, PotionEffectType.RESISTANCE, 25, 0); }
            case "poseidon" -> { if (player.getLocation().getBlock().getType() == Material.WATER) buff(player, PotionEffectType.WATER_BREATHING, 35, 0); }
            case "ares" -> { if (player.getHealth() <= player.getMaxHealth() * 0.65) buff(player, PotionEffectType.STRENGTH, 25, 0); }
            case "athena" -> { if (player.getHealth() >= player.getMaxHealth() * 0.8) buff(player, PotionEffectType.RESISTANCE, 25, 0); }
            case "hermes" -> { if (player.isSprinting()) buff(player, PotionEffectType.SPEED, 30, 1); }
            case "artemis" -> buff(player, PotionEffectType.NIGHT_VISION, 260, 0);
            case "hephaestus" -> { buff(player, PotionEffectType.FIRE_RESISTANCE, 30, 0); if (player.getFireTicks() > 0) player.setFireTicks(0); }
            case "demeter" -> { if (player.getHealth() < player.getMaxHealth()) buff(player, PotionEffectType.REGENERATION, 35, 0); }
            case "dionysus" -> { if (player.getFoodLevel() >= 16) buff(player, PotionEffectType.JUMP_BOOST, 25, 0); }
            case "hades" -> { if (player.getHealth() <= player.getMaxHealth() * 0.5) buff(player, PotionEffectType.RESISTANCE, 25, 0); }
            case "persephone" -> { if (player.getHealth() <= player.getMaxHealth() * 0.7) buff(player, PotionEffectType.REGENERATION, 30, 0); }
            case "thor" -> { if (player.getWorld().isThundering()) buff(player, PotionEffectType.STRENGTH, 30, 0); }
            case "freya" -> { if (!player.isOnGround()) buff(player, PotionEffectType.SLOW_FALLING, 35, 0); }
            case "odin" -> buff(player, PotionEffectType.NIGHT_VISION, 260, 0);
            case "loki" -> { if (player.getLocation().getBlock().getLightLevel() <= 6) buff(player, PotionEffectType.INVISIBILITY, 25, 0); }
            case "fenrir" -> { if (player.getHealth() <= player.getMaxHealth() * 0.55) buff(player, PotionEffectType.STRENGTH, 25, 0); }
            case "jormungandr" -> { if (player.getLocation().getBlock().getType() == Material.WATER) buff(player, PotionEffectType.RESISTANCE, 30, 0); }
            case "valkyrie" -> { if (!player.isOnGround()) buff(player, PotionEffectType.STRENGTH, 25, 0); }
            case "ra" -> buff(player, PotionEffectType.FIRE_RESISTANCE, 30, 0);
            case "anubis" -> { if (player.getLocation().getBlock().getLightLevel() <= 7) buff(player, PotionEffectType.NIGHT_VISION, 260, 0); }
            case "isis" -> { if (!allies(player, 10).isEmpty()) buff(player, PotionEffectType.REGENERATION, 30, 0); }
            case "horus" -> { if (!player.isOnGround()) buff(player, PotionEffectType.SLOW_FALLING, 35, 0); }
            case "set" -> { if (player.getLocation().getBlock().getLightLevel() <= 5) buff(player, PotionEffectType.SPEED, 25, 0); }
            case "osiris" -> { if (player.getHealth() <= player.getMaxHealth() * 0.6) buff(player, PotionEffectType.REGENERATION, 30, 0); }
            case "amaterasu" -> { buff(player, PotionEffectType.FIRE_RESISTANCE, 30, 0); if (player.isSprinting()) buff(player, PotionEffectType.STRENGTH, 25, 0); }
            case "susanoo" -> { if (player.isSprinting()) buff(player, PotionEffectType.RESISTANCE, 25, 0); }
            case "tsukuyomi" -> { if (player.getWorld().getTime() >= 13000L) buff(player, PotionEffectType.SPEED, 30, 0); else buff(player, PotionEffectType.NIGHT_VISION, 260, 0); }
            case "izanagi" -> { if (player.getHealth() <= player.getMaxHealth() * 0.7) buff(player, PotionEffectType.ABSORPTION, 35, 0); }
            case "izanami" -> { if (player.getHealth() <= player.getMaxHealth() * 0.5) buff(player, PotionEffectType.RESISTANCE, 30, 0); }
            case "indra" -> { if (player.getWorld().isThundering()) buff(player, PotionEffectType.SPEED, 30, 1); }
            case "agni" -> { buff(player, PotionEffectType.FIRE_RESISTANCE, 30, 0); if (player.getFireTicks() > 0) player.setFireTicks(0); }
            case "varuna" -> { if (player.getLocation().getBlock().getType() == Material.WATER) { buff(player, PotionEffectType.WATER_BREATHING, 35, 0); buff(player, PotionEffectType.SPEED, 30, 0); } }
            case "vayu" -> { if (player.isSprinting()) buff(player, PotionEffectType.SPEED, 30, 1); }
            case "kali" -> { if (player.getHealth() <= player.getMaxHealth() * 0.4) buff(player, PotionEffectType.STRENGTH, 25, 1); }
            case "shiva" -> { if (player.getHealth() <= player.getMaxHealth() * 0.65) buff(player, PotionEffectType.RESISTANCE, 30, 1); }
            case "ganesha" -> { if (!allies(player, 8).isEmpty()) buff(player, PotionEffectType.ABSORPTION, 30, 0); }
            case "fenice" -> { if (player.getHealth() <= player.getMaxHealth() * 0.6) buff(player, PotionEffectType.REGENERATION, 30, 0); if (!player.isOnGround()) buff(player, PotionEffectType.SLOW_FALLING, 35, 0); }
            case "griffin" -> { if (player.isOnGround()) buff(player, PotionEffectType.JUMP_BOOST, 30, 0); }
            case "kraken" -> { if (player.getLocation().getBlock().getType() == Material.WATER) { buff(player, PotionEffectType.WATER_BREATHING, 35, 0); buff(player, PotionEffectType.RESISTANCE, 25, 0); } }
            case "chimera" -> { buff(player, PotionEffectType.FIRE_RESISTANCE, 30, 0); player.removePotionEffect(PotionEffectType.POISON); }
            case "cerberus" -> { if (player.getHealth() <= player.getMaxHealth() * 0.75) buff(player, PotionEffectType.RESISTANCE, 30, 0); }
            case "pegasus" -> { if (!player.isOnGround()) { buff(player, PotionEffectType.SLOW_FALLING, 35, 0); buff(player, PotionEffectType.SPEED, 30, 0); } }
            case "titan" -> { buff(player, PotionEffectType.HASTE, 30, 0); if (player.isOnGround()) buff(player, PotionEffectType.RESISTANCE, 25, 0); }
            case "oracle" -> { buff(player, PotionEffectType.NIGHT_VISION, 260, 0); if (player.getHealth() <= player.getMaxHealth() * 0.6) buff(player, PotionEffectType.RESISTANCE, 25, 0); }
            default -> throw new IllegalArgumentException("Missing passive for " + id);
        }
    }

    private void buff(Player player, PotionEffectType type, int duration, int amplifier) {
        player.addPotionEffect(effect(type, duration, amplifier));
    }

    private PotionEffect effect(PotionEffectType type, int duration, int amplifier) {
        return new PotionEffect(type, Math.max(1, duration), Math.max(0, amplifier));
    }

    private List<Player> enemies(Player source, double radius, double yRadius) {
        List<Player> result = new ArrayList<>();
        for (var entity : source.getNearbyEntities(radius, yRadius, radius)) {
            if (!(entity instanceof Player target) || target.equals(source)) continue;
            if (!plugin.getMatchManager().isParticipant(target.getUniqueId())) continue;
            if (plugin.getTeamManager().isSameTeam(source.getUniqueId(), target.getUniqueId())) continue;
            result.add(target);
        }
        return result;
    }

    private List<Player> allies(Player source, double radius) {
        List<Player> result = new ArrayList<>();
        for (var entity : source.getNearbyEntities(radius, 5, radius)) {
            if (entity instanceof Player target && !target.equals(source)
                && plugin.getMatchManager().isParticipant(target.getUniqueId())
                && plugin.getTeamManager().isSameTeam(source.getUniqueId(), target.getUniqueId())) result.add(target);
        }
        return result;
    }

    private void line(Player source, double range, double width, double damage, double force) {
        Vector direction = source.getLocation().getDirection().normalize();
        for (Player target : enemies(source, range, Math.max(3, range / 2))) {
            Vector offset = target.getLocation().toVector().subtract(source.getLocation().toVector());
            double forward = offset.dot(direction);
            if (forward < 0 || forward > range) continue;
            double side = Math.max(0, offset.lengthSquared() - forward * forward);
            if (side > width * width) continue;
            if (damage > 0) target.damage(damage, source);
            target.setVelocity(target.getVelocity().add(direction.clone().multiply(force).setY(0.12)));
        }
        source.getWorld().spawnParticle(Particle.SWEEP_ATTACK, source.getLocation(), 18, width/2, 0.4, width/2, 0.02);
    }

    private void pulse(Player source, double radius, double damage, double force,
                       PotionEffectType debuff, int duration) {
        for (Player target : enemies(source, radius, Math.max(3, radius/2))) {
            Vector away = target.getLocation().toVector().subtract(source.getLocation().toVector());
            if (away.lengthSquared() < 0.01) away = new Vector(0,0,1);
            if (force > 0) target.setVelocity(target.getVelocity().add(away.normalize().multiply(force).setY(0.2)));
            if (damage > 0) target.damage(damage, source);
            if (debuff != null) target.addPotionEffect(effect(debuff, duration, 0));
        }
        source.getWorld().spawnParticle(Particle.CLOUD, source.getLocation(), 65, radius/3, 0.5, radius/3, 0.05);
    }

    private void pull(Player source, double radius, double damage, PotionEffectType debuff, int duration) {
        for (Player target : enemies(source, radius, Math.max(4, radius/2))) {
            Vector direction = source.getLocation().toVector().subtract(target.getLocation().toVector());
            if (direction.lengthSquared() < 0.01) continue;
            target.setVelocity(target.getVelocity().add(direction.normalize().multiply(0.72).setY(0.2)));
            if (damage > 0) target.damage(damage, source);
            if (debuff != null) target.addPotionEffect(effect(debuff, duration, 0));
        }
        source.getWorld().spawnParticle(Particle.PORTAL, source.getLocation(), 75, radius/3, 1, radius/3, 0.12);
    }

    private void fire(Player source, double radius, double damage, int fireTicks, PotionEffectType debuff) {
        for (Player target : enemies(source, radius, Math.max(3, radius/2))) {
            target.setFireTicks(Math.max(target.getFireTicks(), fireTicks));
            if (damage > 0) target.damage(damage, source);
            if (debuff != null) target.addPotionEffect(effect(debuff, 45, 0));
        }
        source.getWorld().spawnParticle(Particle.FLAME, source.getLocation(), 85, radius/3, 0.7, radius/3, 0.04);
    }

    private void mark(Player source, double radius, int duration, PotionEffectType debuff) {
        for (Player target : enemies(source, radius, Math.max(4, radius/2))) {
            java.util.UUID id = target.getUniqueId();
            previousGlow.putIfAbsent(id, target.isGlowing() && !plugin.getDownedManager().isDowned(id));
            glowCounts.merge(id, 1, Integer::sum);
            target.setGlowing(true);
            if (debuff != null) target.addPotionEffect(effect(debuff, duration, 0));
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                int count = glowCounts.getOrDefault(id, 1) - 1;
                if (count <= 0) {
                    glowCounts.remove(id);
                    Boolean wasGlowing = previousGlow.remove(id);
                    if (target.isOnline() && wasGlowing != null)
                        target.setGlowing(wasGlowing || plugin.getDownedManager().isDowned(id));
                } else {
                    glowCounts.put(id, count);
                }
            }, duration);
        }
        source.getWorld().spawnParticle(Particle.END_ROD, source.getLocation(), 35, radius/3, 1, radius/3, 0.03);
    }

    private void healAllies(Player source, double radius, double amount) {
        source.setHealth(Math.min(source.getMaxHealth(), source.getHealth() + amount));
        for (Player ally : allies(source, radius)) {
            ally.setHealth(Math.min(ally.getMaxHealth(), ally.getHealth() + amount * 0.75));
            ally.setFireTicks(0);
            ally.removePotionEffect(PotionEffectType.POISON);
            ally.removePotionEffect(PotionEffectType.WITHER);
            ally.addPotionEffect(effect(PotionEffectType.REGENERATION, 100, 0));
        }
        source.getWorld().spawnParticle(Particle.HEART, source.getLocation(), 12, radius/4, 1, radius/4, 0.02);
    }

    private void guard(Player source, int duration, int amplifier) {
        source.addPotionEffect(effect(PotionEffectType.RESISTANCE, duration, amplifier));
        source.addPotionEffect(effect(PotionEffectType.ABSORPTION, duration, amplifier));
    }

    private void dash(Player source, double speed, double y) {
        source.setVelocity(source.getLocation().getDirection().multiply(speed).setY(y));
    }

    private void leap(Player source, double lift) {
        source.setVelocity(source.getLocation().getDirection().multiply(1.1).setY(lift));
        source.addPotionEffect(effect(PotionEffectType.SLOW_FALLING, 100, 0));
    }

    private void reveal(Player source, double radius, int duration) {
        mark(source, radius, duration, null);
    }

    private void drain(Player source, double radius, double damage) {
        double total = 0;
        for (Player target : enemies(source, radius, radius/2)) {
            target.damage(damage, source);
            total += damage;
            target.addPotionEffect(effect(PotionEffectType.WITHER, 45, 0));
        }
        source.setHealth(Math.min(source.getMaxHealth(), source.getHealth() + total * 0.4));
        source.getWorld().spawnParticle(Particle.SOUL, source.getLocation(), 45, radius/3, 1, radius/3, 0.06);
    }

    private void lightning(Player source, double radius, double damage) {
        for (Player target : enemies(source, radius, radius/2)) {
            source.getWorld().strikeLightningEffect(target.getLocation());
            target.damage(damage, source);
            target.addPotionEffect(effect(PotionEffectType.WEAKNESS, 55, 0));
        }
    }
}
