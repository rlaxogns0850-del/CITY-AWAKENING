package kr.cityawakening.core;

/** Single source of truth for the lobby population bounds. */
public final class MatchPopulationPolicy {
    private MatchPopulationPolicy() {}

    public static int minimumPlayers(int configuredMinimum) {
        return Math.max(2, configuredMinimum);
    }

    public static int maximumPlayers(int configuredMinimum, int configuredMaximum) {
        return Math.max(minimumPlayers(configuredMinimum), configuredMaximum);
    }

    public static int minimumPlayers(GameModeType mode, int configuredMinimum) {
        return mode == GameModeType.PVE ? 1 : minimumPlayers(configuredMinimum);
    }

    public static int maximumPlayers(GameModeType mode, int configuredMinimum, int configuredMaximum) {
        return mode == GameModeType.PVE ? 3 : maximumPlayers(configuredMinimum, configuredMaximum);
    }

    public static boolean allows(GameModeType mode, int onlinePlayers, int configuredMinimum, int configuredMaximum) {
        if (mode == GameModeType.PVE) return onlinePlayers >= 1 && onlinePlayers <= 3;
        return allows(onlinePlayers, configuredMinimum, configuredMaximum);
    }

    public static boolean allows(int onlinePlayers, int configuredMinimum, int configuredMaximum) {
        int minimum = minimumPlayers(configuredMinimum);
        int maximum = maximumPlayers(configuredMinimum, configuredMaximum);
        return onlinePlayers >= minimum && onlinePlayers <= maximum;
    }
}
