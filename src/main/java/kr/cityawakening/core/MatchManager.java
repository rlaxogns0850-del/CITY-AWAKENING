package kr.cityawakening.core;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
public final class MatchManager {
    private final CityAwakeningPlugin plugin;
    private final TeamManager teamManager;
    private final Set<UUID> participants = new LinkedHashSet<>();
    private final Set<UUID> lateJoiners = new LinkedHashSet<>();
    private MatchState state = MatchState.LOBBY;
    private GameModeType mode;
    private BukkitTask countdownTask;
    private int secondsRemaining;
    public MatchManager(CityAwakeningPlugin plugin, GameModeType initialMode, TeamManager teamManager) {
        this.plugin = plugin;
        this.mode = initialMode;
        this.teamManager = teamManager;
    }
    public MatchState getState() { return state; }
    public GameModeType getMode() { return mode; }
    public int getSecondsRemaining() { return secondsRemaining; }
    public int getParticipantCount() { return participants.size(); }
    public boolean isParticipant(UUID playerId) { return participants.contains(playerId); }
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
        int maximum = Math.max(minimum, plugin.getConfig().getInt("match.maximum-players", 16));
        int online = Bukkit.getOnlinePlayers().size();
        if (online < minimum || online > maximum) return false;
        state = MatchState.COUNTDOWN;
        secondsRemaining = Math.max(5, plugin.getConfig().getInt("match.countdown-seconds", 15));
        broadcast(ChatColor.GREEN + "경기 시작 준비! 방식: " + mode + " / " + secondsRemaining + "초 후 시작합니다.");
        countdownTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            int currentOnline = Bukkit.getOnlinePlayers().size();
            if (currentOnline < minimum || currentOnline > maximum) {
                cancelCountdown();
                broadcast(ChatColor.RED + "참가 인원이 허용 범위를 벗어나 카운트다운이 취소되었습니다.");
                return;
            }
            if (secondsRemaining <= 0) {
                if (countdownTask != null) countdownTask.cancel();
                countdownTask = null;
                beginMatch(minimum, maximum);
                return;
            }
            if (secondsRemaining <= 5 || secondsRemaining % 5 == 0)
                broadcast(ChatColor.YELLOW + "경기 시작까지 " + secondsRemaining + "초!");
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
    private void beginMatch(int minimum, int maximum) {
        List<Player> players = new ArrayList<>(Bukkit.getOnlinePlayers());
        if (players.size() < minimum || players.size() > maximum) {
            state = MatchState.LOBBY;
            broadcast(ChatColor.RED + "참가 인원이 조건에 맞지 않아 경기를 시작하지 못했습니다.");
            return;
        }
        World arena = Bukkit.getWorld(plugin.getConfig().getString("match.arena-world", "world"));
        if (arena == null) {
            state = MatchState.LOBBY;
            broadcast(ChatColor.RED + "경기 월드를 찾지 못했습니다. match.arena-world 설정을 확인하세요.");
            plugin.getLogger().severe("Arena world is not loaded; match start aborted.");
            return;
        }
        Collections.shuffle(players);
        participants.clear();
        for (Player player : players) participants.add(player.getUniqueId());
        if (mode == GameModeType.TEAM) teamManager.assignBalanced(players);
        else teamManager.clearAssignments();
        state = MatchState.ACTIVE;
        Location spawn = arena.getSpawnLocation();
        for (int index = 0; index < players.size(); index++) {
            Player player = players.get(index);
            double angle = (Math.PI * 2 * index) / players.size();
            Location target = spawn.clone().add(Math.cos(angle) * 10, 0, Math.sin(angle) * 10);
            player.teleport(target);
            player.setGameMode(GameMode.ADVENTURE);
            player.setHealth(player.getMaxHealth());
            player.setFoodLevel(20);
            player.setSaturation(20.0f);
            player.setFireTicks(0);
            player.setFallDistance(0.0f);
        }
        broadcast(ChatColor.GOLD + "CITY: AWAKENING 경기가 시작되었습니다! 방식: " + mode
            + " / 참가자: " + participants.size() + "명");
    }
    public boolean stopMatch() {
        if (state == MatchState.LOBBY) return false;
        cancelCountdown();
        state = MatchState.ENDING;
        broadcast(ChatColor.RED + "경기가 관리자에 의해 종료되었습니다.");
        Location lobby = getLobbySpawn();
        if (lobby != null) {
            Set<UUID> returning = new LinkedHashSet<>(participants);
            returning.addAll(lateJoiners);
            for (UUID id : returning) {
                Player player = Bukkit.getPlayer(id);
                if (player != null) {
                    player.teleport(lobby);
                    player.setGameMode(GameMode.ADVENTURE);
                }
            }
        }
        participants.clear();
        lateJoiners.clear();
        teamManager.clearAssignments();
        state = MatchState.LOBBY;
        return true;
    }
    public Location getLobbySpawn() {
        World world = Bukkit.getWorld(plugin.getConfig().getString("match.lobby-world", "world"));
        if (world == null) return null;
        if (!plugin.getConfig().getBoolean("match.lobby-spawn-set", false)) return world.getSpawnLocation();
        return new Location(world,
            plugin.getConfig().getDouble("match.lobby-spawn.x", 0.5),
            plugin.getConfig().getDouble("match.lobby-spawn.y", 80.0),
            plugin.getConfig().getDouble("match.lobby-spawn.z", 0.5),
            (float) plugin.getConfig().getDouble("match.lobby-spawn.yaw", 0.0),
            (float) plugin.getConfig().getDouble("match.lobby-spawn.pitch", 0.0));
    }
    public void handleQuit(Player player) {
        participants.remove(player.getUniqueId());
        lateJoiners.remove(player.getUniqueId());
        teamManager.remove(player);
        Bukkit.getScheduler().runTask(plugin, this::checkCountdownPopulation);
    }
    public void handleJoin(Player player) {
        if (state == MatchState.ACTIVE || state == MatchState.ENDING) {
            lateJoiners.add(player.getUniqueId());
            player.setGameMode(GameMode.SPECTATOR);
            player.sendMessage(ChatColor.YELLOW + "경기 진행 중입니다. 다음 경기를 기다려 주세요.");
            return;
        }
        Location lobby = getLobbySpawn();
        if (lobby != null) Bukkit.getScheduler().runTask(plugin, () -> player.teleport(lobby));
    }
    private void checkCountdownPopulation() {
        if (state != MatchState.COUNTDOWN) return;
        int minimum = Math.max(2, plugin.getConfig().getInt("match.minimum-players", 2));
        int maximum = Math.max(minimum, plugin.getConfig().getInt("match.maximum-players", 16));
        int online = Bukkit.getOnlinePlayers().size();
        if (online < minimum || online > maximum) {
            cancelCountdown();
            broadcast(ChatColor.RED + "참가 인원 변동으로 카운트다운이 취소되었습니다.");
        }
    }
    public void shutdown() {
        cancelCountdown();
        participants.clear();
        lateJoiners.clear();
        teamManager.shutdown();
    }
    private void broadcast(String message) {
        for (Player player : Bukkit.getOnlinePlayers()) player.sendMessage(message);
        plugin.getLogger().info(ChatColor.stripColor(message));
    }
}
