package kr.cityawakening.core;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Match-scoped weapon awakening. Every registered ability ID receives the same
 * base progression contract; signature profiles provide a stable identity key
 * for future per-ability tuning without silently excluding roster entries.
 */
public final class AbilityProgressionManager {
    public enum Rank {
        DORMANT(0, 1.00, 1.00, 1.00, 1.00),
        AWAKENED_I(1, 1.00, 1.03, 1.00, 1.00),
        AWAKENED_II(3, 1.00, 1.07, 1.00, 1.00),
        AWAKENED_III(5, 1.00, 1.12, 1.00, 1.00),
        AWAKENED_IV(8, 1.00, 1.18, 1.00, 1.00),
        TRANSCENDENT(12, 1.00, 1.25, 1.00, 1.00);

        private final int threshold;
        private final double weaponMultiplier;
        private final double effectMultiplier;
        private final double cooldownMultiplier;
        private final double ultimateCooldownMultiplier;

        Rank(int threshold, double weaponMultiplier, double effectMultiplier, double cooldownMultiplier, double ultimateCooldownMultiplier) {
            this.threshold = threshold;
            this.weaponMultiplier = weaponMultiplier;
            this.effectMultiplier = effectMultiplier;
            this.cooldownMultiplier = cooldownMultiplier;
            this.ultimateCooldownMultiplier = ultimateCooldownMultiplier;
        }
        public int threshold() { return threshold; }
        public double weaponMultiplier() { return weaponMultiplier; }
        public double effectMultiplier() { return effectMultiplier; }
        public double cooldownMultiplier() { return cooldownMultiplier; }
        public double ultimateCooldownMultiplier() { return ultimateCooldownMultiplier; }
    }

    private static final Set<String> ROSTER = Set.of(
        "aether","atlas","helios","selene","nyx","zephyr","gaia","poseidon","ares","athena",
        "hermes","artemis","hephaestus","demeter","dionysus","hades","persephone","thor","freya","odin",
        "loki","fenrir","jormungandr","valkyrie","ra","anubis","isis","horus","set","osiris",
        "amaterasu","susanoo","tsukuyomi","izanagi","izanami","indra","agni","varuna","vayu","kali",
        "shiva","ganesha","fenice","griffin","kraken","chimera","cerberus","pegasus","titan","oracle"
    );

    private final CityAwakeningPlugin plugin;
    private final Map<UUID, Integer> score = new ConcurrentHashMap<>();
    private final Map<UUID, Rank> ranks = new ConcurrentHashMap<>();
    private final Map<UUID, Set<String>> rewardIds = new ConcurrentHashMap<>();

    public AbilityProgressionManager(CityAwakeningPlugin plugin) {
        this.plugin = plugin;
        if (ROSTER.size() != 50) throw new IllegalStateException("Awakening roster must contain exactly 50 IDs");
    }

    public static Rank rankForScore(int value) {
        return value >= 12 ? Rank.TRANSCENDENT : value >= 8 ? Rank.AWAKENED_IV
            : value >= 5 ? Rank.AWAKENED_III : value >= 3 ? Rank.AWAKENED_II
            : value >= 1 ? Rank.AWAKENED_I : Rank.DORMANT;
    }

    public void reset(UUID playerId) {
        score.remove(playerId);
        ranks.remove(playerId);
        rewardIds.remove(playerId);
    }

    public void resetAll() {
        score.clear();
        ranks.clear();
        rewardIds.clear();
    }

    public int score(UUID playerId) { return score.getOrDefault(playerId, 0); }
    public Rank rank(UUID playerId) { return ranks.getOrDefault(playerId, Rank.DORMANT); }
    public boolean supports(String abilityId) { return ROSTER.contains(abilityId); }
    public static Set<String> rosterIds() { return ROSTER; }

    public Rank addScore(Player player, int points, String uniqueRewardId) {
        if (points <= 0 || player == null) return Rank.DORMANT;
        UUID id = player.getUniqueId();
        if (uniqueRewardId != null && !uniqueRewardId.isBlank()) {
            Set<String> seen = rewardIds.computeIfAbsent(id, ignored -> ConcurrentHashMap.newKeySet());
            if (!seen.add(uniqueRewardId)) return rank(id);
        }
        int updated = score.merge(id, points, Integer::sum);
        Rank before = rank(id);
        Rank after = rankForScore(updated);
        ranks.put(id, after);
        if (after.ordinal() > before.ordinal()) {
            String abilityName = plugin.getAbilityManager() == null ? "선택 능력"
                : plugin.getAbilityManager().selectedAbilityName(id);
            player.sendTitle(ChatColor.LIGHT_PURPLE + after.name(),
                ChatColor.YELLOW + abilityName + " 각성! 처치 점수 " + updated, 8, 55, 15);
            player.sendMessage(ChatColor.GOLD + "스킬 각성 단계 상승: " + after.name()
                + ChatColor.GRAY + " (점수 " + updated + ")");
        }
        return after;
    }

    public double weaponMultiplier(UUID playerId) { return 1.0; }
    public double effectMultiplier(UUID playerId) { return rank(playerId).effectMultiplier(); }
    public double cooldownMultiplier(UUID playerId) { return rank(playerId).cooldownMultiplier(); }
    public double ultimateCooldownMultiplier(UUID playerId) { return rank(playerId).ultimateCooldownMultiplier(); }

    public String hudText(UUID playerId) {
        Rank current = rank(playerId);
        int value = score(playerId);
        int next = current == Rank.TRANSCENDENT ? -1 : switch (current) {
            case DORMANT -> 1;
            case AWAKENED_I -> 3;
            case AWAKENED_II -> 5;
            case AWAKENED_III -> 8;
            case AWAKENED_IV -> 12;
            case TRANSCENDENT -> -1;
        };
        return "각성 " + current.name() + " · 처치 점수 " + value
            + (next < 0 ? " · 최대 각성" : " · 다음 " + Math.max(0, next - value));
    }
}
