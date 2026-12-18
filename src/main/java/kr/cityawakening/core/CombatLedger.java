package kr.cityawakening.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Tracks time-bounded player damage so elimination assists are awarded consistently. */
final class CombatLedger {
    private final Map<UUID, Map<UUID, Contribution>> byVictim = new HashMap<>();

    void record(UUID victim, UUID attacker, double damage, long nowMillis) {
        if (victim == null || attacker == null || victim.equals(attacker)
            || !Double.isFinite(damage) || damage <= 0.0) return;
        Map<UUID, Contribution> contributors = byVictim.computeIfAbsent(victim, ignored -> new HashMap<>());
        long cutoff = nowMillis - 45_000L;
        for (Contribution old : contributors.values())
            old.hits.removeIf(hit -> hit.atMillis < cutoff);
        contributors.computeIfAbsent(attacker, ignored -> new Contribution())
            .hits.add(new Hit(damage, nowMillis));
    }

    Resolution resolve(UUID victim, UUID reportedKiller, long nowMillis,
                       long windowMillis, double minimumAssistDamage) {
        Map<UUID, Contribution> all = byVictim.remove(victim);
        if (all == null || all.isEmpty()) return new Resolution(reportedKiller, List.of(), Map.of());

        Map<UUID, Double> recentDamage = new LinkedHashMap<>();
        Map<UUID, Long> lastHitMillis = new HashMap<>();
        for (Map.Entry<UUID, Contribution> entry : all.entrySet()) {
            double total = 0.0;
            long latest = Long.MIN_VALUE;
            for (Hit hit : entry.getValue().hits) {
                if (nowMillis < hit.atMillis || nowMillis - hit.atMillis > windowMillis) continue;
                total += hit.damage;
                latest = Math.max(latest, hit.atMillis);
            }
            if (total > 0.0) {
                recentDamage.put(entry.getKey(), total);
                lastHitMillis.put(entry.getKey(), latest);
            }
        }

        List<Map.Entry<UUID, Double>> ordered = new ArrayList<>(recentDamage.entrySet());
        ordered.sort(Comparator.comparingLong(entry -> lastHitMillis.get(entry.getKey())));
        Map<UUID, Double> sortedDamage = new LinkedHashMap<>();
        for (Map.Entry<UUID, Double> entry : ordered) sortedDamage.put(entry.getKey(), entry.getValue());

        UUID killer = reportedKiller;
        if (killer == null && !ordered.isEmpty()) killer = ordered.get(ordered.size() - 1).getKey();

        double totalRecentDamage = recentDamage.values().stream().mapToDouble(Double::doubleValue).sum();
        double threshold = Math.max(minimumAssistDamage, totalRecentDamage * 0.20);
        UUID creditedKiller = killer;
        List<UUID> assists = ordered.stream()
            .filter(entry -> !entry.getKey().equals(creditedKiller) && entry.getValue() >= threshold)
            .map(Map.Entry::getKey).toList();
        return new Resolution(creditedKiller, assists, Map.copyOf(sortedDamage));
    }

    void clearVictim(UUID victim) { byVictim.remove(victim); }

    void clear() { byVictim.clear(); }

    private static final class Contribution {
        private final List<Hit> hits = new ArrayList<>();
    }

    private record Hit(double damage, long atMillis) {}
    record Resolution(UUID killer, List<UUID> assists, Map<UUID, Double> recentDamage) {}
}
