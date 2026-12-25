package kr.cityawakening.core;

/** Pure PvE tuning rules, kept separate so party scaling can be regression-tested. */
public final class PveBalancePolicy {
    private PveBalancePolicy() {}

    public static int waveFiveEnemyCount(int partySize, int baseEnemies, int extraPerPlayer) {
        int safePartySize = Math.max(1, Math.min(4, partySize));
        int safeBase = Math.max(1, baseEnemies);
        int safeExtra = Math.max(0, extraPerPlayer);
        return safeBase + (safePartySize - 1) * safeExtra;
    }

    public static double playerDamageMultiplier(double configured) {
        return Math.max(1.0, configured);
    }

    public static double playerDamageTakenMultiplier(double configured) {
        return Math.min(1.0, Math.max(0.1, configured));
    }
}
