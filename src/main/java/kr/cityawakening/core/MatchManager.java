package kr.cityawakening.core;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class MatchManager {
    private final CityAwakeningPlugin plugin;
    private MatchState state = MatchState.LOBBY;
    private GameModeType mode;
    private BukkitTask countdownTask;
    private int secondsRemaining;

    public MatchManager(CityAwakeningPlugin plugin, GameModeType initialMode) {
        this.plugin = plugin;
        this.mode = initialMode;
    }

    public MatchState getState() { return state; }
    public GameModeType getMode() { return mode; }
    public int getSecondsRemaining() { return secondsRemaining; }

    public boolean setMode(GameModeType newMode) {
        if (state != MatchState.LOBBY) return false;
        mode = newMode;
        plugin.getConfig().set("match.default-mode", newMode.name());
        plugin.saveConfig();
        return true;
    }

    public boolean startCountdown() {
        if (state != MatchState.LOBBY) return false;
        int minimum = Math.max(2, plugin.getConfig().getInt("match.minimum-players", 2));
        if (Bukkit.getOnlinePlayers().size() < minimum) return false;
        state = MatchState.COUNTDOWN;
        secondsRemaining = Math.max(5, plugin.getConfig().getInt("match.countdown-seconds", 15));
        broadcast(ChatColor.GREEN + "경기 시작 준비! 방식: " + mode + " / " + secondsRemaining + "초 후 시작합니다.");
        countdownTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (Bukkit.getOnlinePlayers().size() < minimum) {
                cancelCountdown();
                broadcast(ChatColor.RED + "인원이 부족해 카운트다운이 취소되었습니다.");
                return;
            }
            if (secondsRemaining <= 0) {
                if (countdownTask != null) countdownTask.cancel();
                countdownTask = null;
                beginMatch();
                return;
            }
            if (secondsRemaining <= 5 || secondsRemaining % 5 == 0) broadcast(ChatColor.YELLOW + "경기 시작까지 " + secondsRemaining + "초!");
            secondsRemaining--;
        }, 20L, 20L);
        return true;
    }

    public void cancelCountdown() {
        if (countdownTask != null) countdownTask.cancel();
        countdownTask = null;
        secondsRemaining = 0;
        if (state == MatchState.COUNTDOWN) state = MatchState.LOBBY;
    }

    private void beginMatch() {
        List<Player> players = new ArrayList<>(Bukkit.getOnlinePlayers());
        if (players.size() < 2) { state = MatchState.LOBBY; return; }
        Collections.shuffle(players);
        state = MatchState.ACTIVE;
        if (mode == GameModeType.TEAM) {
            for (int i = 0; i < players.size(); i++) {
                players.get(i).sendMessage(ChatColor.AQUA + "임시 팀 배정: " + (i % 2 == 0 ? "A팀" : "B팀"));
            }
        }
        World arena = Bukkit.getWorld(plugin.getConfig().getString("match.arena-world", "world"));
        if (arena != null) {
            Location spawn = arena.getSpawnLocation();
            int index = 0;
            for (Player player : players) {
                double angle = (Math.PI * 2 * index++) / players.size();
                player.teleport(spawn.clone().add(Math.cos(angle) * 8, 0, Math.sin(angle) * 8));
                player.setHealth(20.0);
                player.setFoodLevel(20);
                player.setFireTicks(0);
            }
        } else plugin.getLogger().warning("경기 월드를 찾지 못했습니다. 플레이어 이동을 생략합니다.");
        broadcast(ChatColor.GOLD + "CITY: AWAKENING 경기가 시작되었습니다! 방식: " + mode);
    }

    public boolean stopMatch() {
        if (state == MatchState.LOBBY) return false;
        cancelCountdown();
        state = MatchState.ENDING;
        broadcast(ChatColor.RED + "경기가 관리자에 의해 종료되었습니다.");
        World lobby = Bukkit.getWorld(plugin.getConfig().getString("match.lobby-world", "world"));
        if (lobby != null) {
            Location spawn = readLobbySpawn(lobby);
            for (Player player : Bukkit.getOnlinePlayers()) player.teleport(spawn);
        }
        state = MatchState.LOBBY;
        return true;
    }

    public Location readLobbySpawn(World world) {
        return new Location(world,
            plugin.getConfig().getDouble("match.lobby-spawn.x", 0.5),
            plugin.getConfig().getDouble("match.lobby-spawn.y", 80.0),
            plugin.getConfig().getDouble("match.lobby-spawn.z", 0.5),
            (float) plugin.getConfig().getDouble("match.lobby-spawn.yaw", 0.0),
            (float) plugin.getConfig().getDouble("match.lobby-spawn.pitch", 0.0));
    }

    private void broadcast(String message) {
        for (Player player : Bukkit.getOnlinePlayers()) player.sendMessage(message);
        plugin.getLogger().info(ChatColor.stripColor(message));
    }
}
