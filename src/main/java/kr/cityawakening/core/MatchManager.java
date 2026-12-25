package kr.cityawakening.core;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.boss.BossBar;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.bukkit.WorldCreator;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.nio.file.Files;
import java.io.IOException;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

public final class MatchManager {
    private static final Key HUD_ICON_FONT = Key.key("cityawakening", "hud");
    private final CityAwakeningPlugin plugin;
    private final TeamManager teamManager;
    private final Set<UUID> participants = new LinkedHashSet<>();
    private final Set<UUID> lateJoiners = new LinkedHashSet<>();
    private final Set<UUID> eliminated = new LinkedHashSet<>();
    private final Map<UUID, MatchPlayerSnapshot> playerSnapshots = new HashMap<>();
    private final PlayerSnapshotStore snapshotStore;
    private MatchState state = MatchState.LOBBY;
    private GameModeType mode;
    private BukkitTask countdownTask;
    private int secondsRemaining;
    private WorldBorder activeBorder;
    private double previousBorderSize;
    private Location previousBorderCenter;
    private BossBar matchBossBar;
    private org.bukkit.scheduler.BukkitTask hudTask;
    private BukkitTask matchDurationTask;
    private int matchSecondsRemaining;
    private int redKills;
    private int blueKills;
    private final Map<UUID, Scoreboard> previousScoreboards = new HashMap<>();
    private final Map<UUID, Scoreboard> playerHudBoards = new HashMap<>();
    private final Map<UUID, List<String>> previousHudLines = new HashMap<>();

    public MatchManager(CityAwakeningPlugin plugin, GameModeType initialMode, TeamManager teamManager) {
        this.plugin = plugin;
        this.mode = initialMode;
        this.teamManager = teamManager;
        this.snapshotStore = new PlayerSnapshotStore(plugin.getDataFolder(), plugin.getLogger());
        this.playerSnapshots.putAll(snapshotStore.loadAll());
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
        int configuredMinimum = plugin.getConfig().getInt("match.minimum-players", 2);
        int configuredMaximum = plugin.getConfig().getInt("match.maximum-players", 16);
        int minimum = MatchPopulationPolicy.minimumPlayers(mode, configuredMinimum);
        int maximum = MatchPopulationPolicy.maximumPlayers(mode, configuredMinimum, configuredMaximum);
        int online = Bukkit.getOnlinePlayers().size();
        if (!allowsPopulation(online, minimum, maximum)) return false;
        state = MatchState.COUNTDOWN;
        secondsRemaining = Math.max(5, plugin.getConfig().getInt("match.countdown-seconds", 15));
        broadcast(ChatColor.GREEN + "경기 시작 준비! 방식: " + mode + " / " + secondsRemaining + "초 후 시작합니다.");
        countdownTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            int currentOnline = Bukkit.getOnlinePlayers().size();
            if (!allowsPopulation(currentOnline, minimum, maximum)) {
                cancelCountdown();
                broadcast(ChatColor.RED + "참가 인원이 허용 범위를 벗어나 카운트다운이 취소되었습니다.");
                return;
            }
            if (secondsRemaining <= 0) {
                if (countdownTask != null) countdownTask.cancel();
                countdownTask = null;
                beginDraft(minimum, maximum);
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

    private void beginDraft(int minimum, int maximum) {
        List<Player> players = new ArrayList<>(Bukkit.getOnlinePlayers());
        if (players.size() < minimum || players.size() > maximum) {
            state = MatchState.LOBBY;
            broadcast(ChatColor.RED + "참가 인원이 조건에 맞지 않아 드래프트를 시작하지 못했습니다.");
            return;
        }
        Collections.shuffle(players);
        redKills = 0;
        blueKills = 0;
        plugin.getProgressionManager().resetAll();
        participants.clear();
        eliminated.clear();
        for (Player player : players) participants.add(player.getUniqueId());
        if (mode == GameModeType.TEAM) teamManager.assignBalanced(players);
        else teamManager.clearAssignments();
        state = MatchState.DRAFT;
        broadcast(ChatColor.GREEN + "직업 선택 시작! 각 플레이어는 전투 직업과 전용 갑옷을 선택합니다.");
        plugin.getPlayerClassManager().startSelection(players, () -> {
            if (state != MatchState.DRAFT) return;
            List<Player> connected = players.stream()
                .filter(Player::isOnline)
                .filter(player -> participants.contains(player.getUniqueId()))
                .toList();
            if (connected.size() < minimum || connected.size() > maximum) {
                broadcast(ChatColor.RED + "직업 선택 중 참가 인원이 변경되어 경기를 취소했습니다.");
                stopMatch();
                return;
            }
            broadcast(ChatColor.AQUA + "무기 드래프트 시작! 각 플레이어는 제시된 3개 중 하나를 선택합니다.");
            plugin.getAbilityManager().startDraft(connected, () -> activateMatch(minimum, maximum));
        });
    }

    private void activateMatch(int minimum, int maximum) {
        if (state != MatchState.DRAFT) return;
        List<Player> players = new ArrayList<>();
        for (UUID id : participants) {
            Player player = Bukkit.getPlayer(id);
            if (player != null && player.isOnline()) players.add(player);
        }
        if (players.size() < minimum || players.size() > maximum) {
            broadcast(ChatColor.RED + "드래프트 중 인원이 변경되어 경기를 취소했습니다.");
            stopMatch();
            return;
        }
        String arenaName = plugin.getConfig().getString("match.arena-world", "city_build");
        World arena = Bukkit.getWorld(arenaName);
        if (arena == null) {
            arena = Bukkit.createWorld(new WorldCreator(arenaName).generator(new CityVoidChunkGenerator()));
        }
        if (arena == null) {
            state = MatchState.LOBBY;
            broadcast(ChatColor.RED + "경기 월드를 찾지 못했습니다. match.arena-world 설정을 확인하세요.");
            plugin.getLogger().severe("Arena world is not loaded; match start aborted.");
            participants.clear();
            teamManager.clearAssignments();
            plugin.getAbilityManager().clearAll();
            return;
        }
        if ("city_build".equalsIgnoreCase(arenaName)
            && !Files.exists(arena.getWorldFolder().toPath().resolve("CITY-AWAKENING-GENERATED"))) {
            broadcast(ChatColor.RED + "도시 전장이 아직 생성되지 않았습니다. 관리자에게 /city build 실행을 요청하세요.");
            stopMatch();
            return;
        }
        List<PlayerSpawnAllocator.Point> startPoints = findSafeSpawnPoints(arena, players.size());
        if (startPoints.size() < players.size()) {
            abortDraftBeforeInventoryMutation("안전한 시작 위치를 충분히 찾지 못해 경기를 취소했습니다. 경기 월드의 바닥과 스폰 공간을 확인하세요.");
            return;
        }

        Map<UUID, MatchPlayerSnapshot> newlyCaptured = new HashMap<>();
        for (Player player : players) {
            UUID id = player.getUniqueId();
            if (!playerSnapshots.containsKey(id)) {
                MatchPlayerSnapshot snapshot = MatchPlayerSnapshot.capture(player);
                playerSnapshots.put(id, snapshot);
                newlyCaptured.put(id, snapshot);
            }
        }
        try {
            snapshotStore.saveAll(newlyCaptured);
        } catch (IOException ex) {
            for (UUID id : newlyCaptured.keySet()) playerSnapshots.remove(id);
            plugin.getLogger().severe("Could not durably save pre-match player snapshots; match start aborted. " + ex.getMessage());
            broadcast(ChatColor.RED + "플레이어 인벤토리 복구 데이터를 저장하지 못해 경기를 시작하지 않았습니다. 인벤토리는 변경되지 않았습니다.");
            participants.clear();
            teamManager.clearAssignments();
            plugin.getAbilityManager().clearAll();
            state = MatchState.LOBBY;
            return;
        }

        state = MatchState.ACTIVE;
        plugin.getMatchStatsManager().recordMatchStarted(participants);
        Location spawn = arena.getSpawnLocation();
        for (int index = 0; index < players.size(); index++) {
            Player player = players.get(index);
            player.getInventory().clear();
            player.getInventory().setArmorContents(new org.bukkit.inventory.ItemStack[4]);
            player.getInventory().setItemInOffHand(null);
            // The vanilla XP bar is not a CITY resource meter; clear stale personal XP during matches.
            player.setExp(0.0f);
            player.setLevel(0);
            player.setTotalExperience(0);
            for (org.bukkit.potion.PotionEffect effect : player.getActivePotionEffects())
                player.removePotionEffect(effect.getType());

            plugin.getPlayerClassManager().equip(player);
            plugin.getAbilityManager().giveLoadout(player);
            plugin.getCombatSupplyManager().giveStarterKit(player);

            PlayerSpawnAllocator.Point point = startPoints.get(index);
            Location target = new Location(arena, point.x() + 0.5, point.y() + 1.0, point.z() + 0.5);
            target.setDirection(spawn.toVector().subtract(target.toVector()));
            player.teleport(target);
            player.setGameMode(GameMode.ADVENTURE);
            player.setHealth(player.getMaxHealth());
            player.setFoodLevel(20);
            player.setSaturation(20.0f);
            player.setFireTicks(0);
            player.setFallDistance(0.0f);
            player.sendMessage(ChatColor.AQUA + "시작 위치가 분산 배정되었습니다. 주변을 살피고 전투를 준비하세요.");
        }
        // Keep the shrinking arena aligned with the city origin and its mountain/forest rim.
        if (mode != GameModeType.PVE) {
            beginWorldBorder(arena, new Location(arena, 0.0, spawn.getY(), 0.0));
            plugin.getSupplyDropManager().start(arena, spawn);
        }
        startMatchHud();
        startMatchDurationTimer();
        if (mode == GameModeType.PVE)
            plugin.getPveExpeditionManager().start(players);
        broadcast(ChatColor.GOLD + "CITY: AWAKENING 경기가 시작되었습니다! 방식: " + mode
            + " / 참가자: " + participants.size() + "명");
    }

    private List<PlayerSpawnAllocator.Point> findSafeSpawnPoints(World arena, int requested) {
        double configuredBorder = Math.max(64.0,
            plugin.getConfig().getDouble("match.arena.border-start-size", 448.0));
        boolean cityWorld = "city_build".equalsIgnoreCase(arena.getName());
        // Keep random starts inside the designed city grid, away from the ring-road forest perimeter.
        int limit = Math.min(cityWorld ? 180 : 208,
            (int) Math.floor(configuredBorder / 2.0) - (cityWorld ? 24 : 16));
        int step = Math.max(4, plugin.getConfig().getInt("match.spawn.scan-step", cityWorld ? 4 : 8));
        List<PlayerSpawnAllocator.Point> candidates = new ArrayList<>();

        for (int x = -limit + 4; x <= limit - 4; x += step) {
            for (int z = -limit + 4; z <= limit - 4; z += step) {
                int groundY = cityWorld ? 100 : arena.getHighestBlockYAt(x, z);
                if (groundY < arena.getMinHeight() || groundY + 2 >= arena.getMaxHeight()) continue;
                if (cityWorld && !isCitySpawnSurface(arena.getBlockAt(x, groundY, z).getType()))
                    continue;
                if (hasSafeThreeByThreeLanding(arena, x, groundY, z)) {
                    candidates.add(new PlayerSpawnAllocator.Point(x, groundY, z));
                }
            }
        }

        java.util.Random random = new java.util.Random();
        if (mode == GameModeType.PVE)
            return PlayerSpawnAllocator.selectClustered(candidates, requested, 32, random);
        int minimumDistance = Math.max(24,
            plugin.getConfig().getInt("match.spawn.minimum-distance", 56));
        return PlayerSpawnAllocator.select(candidates, requested, minimumDistance, random);
    }

    static boolean isCitySpawnSurface(Material surface) {
        return surface == Material.BLACK_CONCRETE
            || surface == Material.GRAY_CONCRETE
            || surface == Material.SMOOTH_STONE
            || surface == Material.LIGHT_GRAY_CONCRETE
            || surface == Material.WHITE_CONCRETE;
    }

    private boolean hasSafeThreeByThreeLanding(World world, int x, int groundY, int z) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                Block ground = world.getBlockAt(x + dx, groundY, z + dz);
                Block feet = world.getBlockAt(x + dx, groundY + 1, z + dz);
                Block head = world.getBlockAt(x + dx, groundY + 2, z + dz);
                if (!ground.getType().isSolid() || ground.isLiquid()) return false;
                if (!feet.isPassable() || !head.isPassable()) return false;
            }
        }
        return true;
    }

    private void abortDraftBeforeInventoryMutation(String reason) {
        broadcast(ChatColor.RED + reason);
        participants.clear();
        eliminated.clear();
        teamManager.clearAssignments();
        plugin.getAbilityManager().clearAll();
        plugin.getProgressionManager().resetAll();
        plugin.getPlayerClassManager().clearAll();
        state = MatchState.LOBBY;
    }

    private void startMatchHud() {
        clearMatchHud();
        matchBossBar = Bukkit.createBossBar(ChatColor.LIGHT_PURPLE + "CITY: AWAKENING",
            BarColor.PURPLE, BarStyle.SEGMENTED_10);
        matchBossBar.setVisible(true);
        for (UUID id : participants) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) matchBossBar.addPlayer(player);
        }
        hudTask = Bukkit.getScheduler().runTaskTimer(plugin, this::updateMatchHud, 0L, 20L);
    }

    private void updateMatchHud() {
        if (matchBossBar == null || state != MatchState.ACTIVE) return;
        int alive = participants.size();
        int total = alive + eliminated.size();
        World arena = Bukkit.getWorld(plugin.getConfig().getString("match.arena-world", "city_build"));
        double borderSize = arena == null ? 0.0 : arena.getWorldBorder().getSize();
        double startSize = Math.max(1.0, plugin.getConfig().getDouble("match.arena.border-start-size", 448.0));
        PveExpeditionManager expedition = plugin.getPveExpeditionManager();
        double progress = mode == GameModeType.PVE
            ? expedition.wave() / 6.0 : borderSize / startSize;
        matchBossBar.setProgress(Math.max(0.0, Math.min(1.0, progress)));
        String title;
        if (mode == GameModeType.PVE) {
            String stage = expedition.isFinalBossStage() ? "최종 보스" : "남은 적 " + expedition.remainingEnemies() + "마리";
            title = ChatColor.GOLD + "원정 WAVE " + expedition.wave() + "/6"
                + ChatColor.WHITE + " | " + stage;
        } else if (mode == GameModeType.TEAM) {
            long red = participants.stream().filter(id -> teamManager.getTeam(id) == MatchTeam.RED).count();
            long blue = participants.stream().filter(id -> teamManager.getTeam(id) == MatchTeam.BLUE).count();
            title = ChatColor.RED + "R " + redKills + " (" + red + ")" + ChatColor.GRAY + " : "
                + ChatColor.BLUE + "B " + blueKills + " (" + blue + ")" + ChatColor.WHITE
                + " | 생존 " + alive + " | 자기장 " + Math.round(borderSize) + "m"
                + " | 남은 시간 " + formatMatchTime(matchSecondsRemaining);
        } else {
            title = ChatColor.LIGHT_PURPLE + "CITY: AWAKENING" + ChatColor.WHITE
                + "  | 생존 " + alive + "/" + total + "  | 자기장 " + Math.round(borderSize) + "m"
                + "  | 남은 시간 " + formatMatchTime(matchSecondsRemaining);
        }
        matchBossBar.setTitle(title);
        Set<UUID> viewers = new LinkedHashSet<>(participants);
        viewers.addAll(lateJoiners);
        viewers.addAll(eliminated);
        for (Player viewer : matchBossBar.getPlayers())
            if (!viewers.contains(viewer.getUniqueId())) matchBossBar.removePlayer(viewer);
        for (UUID id : viewers) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) {
                if (!matchBossBar.getPlayers().contains(player)) matchBossBar.addPlayer(player);
                updatePlayerSidebar(player, borderSize);
            }
        }
    }


    private void updatePlayerSidebar(Player player, double borderSize) {
        UUID id = player.getUniqueId();
        Scoreboard board = playerHudBoards.get(id);
        if (board == null) {
            var manager = Bukkit.getScoreboardManager();
            if (manager == null) return;
            previousScoreboards.putIfAbsent(id, player.getScoreboard());
            board = manager.getNewScoreboard();
            Objective objective = board.registerNewObjective("cityhud", "dummy",
                ChatColor.DARK_PURPLE + "CITY: AWAKENING");
            objective.setDisplaySlot(DisplaySlot.SIDEBAR);

            Team red = board.registerNewTeam("cityred");
            red.setColor(ChatColor.RED);
            red.setPrefix(ChatColor.RED + "[RED] ");
            red.setAllowFriendlyFire(false);
            Team blue = board.registerNewTeam("cityblue");
            blue.setColor(ChatColor.AQUA);
            blue.setPrefix(ChatColor.AQUA + "[BLUE] ");
            blue.setAllowFriendlyFire(false);
            for (UUID memberId : participants) {
                Player member = Bukkit.getPlayer(memberId);
                if (member == null) continue;
                MatchTeam team = teamManager.getTeam(memberId);
                if (team == MatchTeam.RED) red.addEntry(member.getName());
                else if (team == MatchTeam.BLUE) blue.addEntry(member.getName());
            }
            playerHudBoards.put(id, board);
        }
        if (player.getScoreboard() != board) player.setScoreboard(board);

        Objective objective = board.getObjective("cityhud");
        if (objective == null) return;
        for (String oldLine : previousHudLines.getOrDefault(id, List.of())) board.resetScores(oldLine);

        List<String> lines = new ArrayList<>();
        lines.add(ChatColor.DARK_AQUA + "방식: " + ChatColor.WHITE + mode.name());
        lines.add(ChatColor.GOLD + "직업: " + ChatColor.WHITE + plugin.getPlayerClassManager().getRoleName(id));
        lines.add(ChatColor.LIGHT_PURPLE + "각성: " + ChatColor.WHITE + plugin.getProgressionManager().hudText(id));
        lines.add(ChatColor.GREEN + "생존: " + ChatColor.WHITE + participants.size() + "/" +
            (participants.size() + eliminated.size()));
        if (mode == GameModeType.TEAM) {
            lines.add(ChatColor.RED + "RED 킬: " + ChatColor.WHITE + redKills);
            lines.add(ChatColor.AQUA + "BLUE 킬: " + ChatColor.WHITE + blueKills);
            lines.add(ChatColor.GOLD + "남은 시간: " + ChatColor.WHITE + formatMatchTime(matchSecondsRemaining));
        } else {
            if (mode == GameModeType.PVE) {
                PveExpeditionManager expedition = plugin.getPveExpeditionManager();
                lines.add(ChatColor.RED + "웨이브: " + ChatColor.WHITE + expedition.wave() + "/6");
                lines.add((expedition.isFinalBossStage() ? ChatColor.DARK_RED + "최종 보스: " : ChatColor.YELLOW + "남은 적: ")
                    + ChatColor.WHITE + expedition.remainingEnemies());
            } else {
                lines.add(ChatColor.GOLD + "탈락: " + ChatColor.WHITE + eliminated.size());
                lines.add(ChatColor.GOLD + "남은 시간: " + ChatColor.WHITE + formatMatchTime(matchSecondsRemaining));
            }
        }
        if (mode == GameModeType.PVE) {
            PveExpeditionManager expedition = plugin.getPveExpeditionManager();
            lines.add(ChatColor.AQUA + "원정대: " + ChatColor.WHITE + participants.size() + "/" + expedition.partySize());
        } else {
            lines.add(ChatColor.YELLOW + "자기장: " + ChatColor.WHITE + Math.round(borderSize) + "m");
        }
        String abilityName = plugin.getAbilityManager().selectedAbilityName(id);
        lines.add(ChatColor.LIGHT_PURPLE + "능력: " + ChatColor.WHITE + abilityName);
        long active = plugin.getAbilityManager().activeCooldownRemainingSeconds(id);
        long ultimate = plugin.getAbilityManager().ultimateCooldownRemainingSeconds(id);
        long mobility = plugin.getAbilityManager().mobilityCooldownRemainingSeconds(id);
        lines.add(ChatColor.GREEN + "액티브: " + ChatColor.WHITE + (active == 0 ? "준비" : active + "초"));
        lines.add(ChatColor.DARK_PURPLE + "궁극기: " + ChatColor.WHITE + (ultimate == 0 ? "준비" : ultimate + "초"));
        lines.add(ChatColor.AQUA + "기동: " + ChatColor.WHITE + (mobility == 0 ? "준비" : mobility + "초"));
        lines.add(ChatColor.GRAY + "CITY: AWAKENING");

        int score = lines.size();
        for (String line : lines) objective.getScore(line).setScore(score--);
        previousHudLines.put(id, lines);
        updatePlayerActionBar(player);
    }

    private void updatePlayerActionBar(Player player) {
        UUID id = player.getUniqueId();
        String abilityName = plugin.getAbilityManager().selectedAbilityName(id);
        long active = plugin.getAbilityManager().activeCooldownRemainingSeconds(id);
        long ultimate = plugin.getAbilityManager().ultimateCooldownRemainingSeconds(id);
        long mobility = plugin.getAbilityManager().mobilityCooldownRemainingSeconds(id);

        Component actionBar = Component.text("\uE000", NamedTextColor.LIGHT_PURPLE).font(HUD_ICON_FONT)
            .append(Component.text(" " + abilityName + "  |  ", NamedTextColor.WHITE))
            .append(Component.text(active == 0L ? "\uE003" : "\uE001",
                active == 0L ? NamedTextColor.GREEN : NamedTextColor.GOLD).font(HUD_ICON_FONT))
            .append(Component.text(" " + (active == 0L ? "준비" : active + "초") + "  |  ",
                active == 0L ? NamedTextColor.GREEN : NamedTextColor.RED))
            .append(Component.text(ultimate == 0L ? "\uE003" : "\uE002",
                ultimate == 0L ? NamedTextColor.GREEN : NamedTextColor.LIGHT_PURPLE).font(HUD_ICON_FONT))
            .append(Component.text(" " + (ultimate == 0L ? "준비" : ultimate + "초") + "  |  ",
                ultimate == 0L ? NamedTextColor.GREEN : NamedTextColor.RED))
            .append(Component.text("↗ 기동 ", NamedTextColor.AQUA))
            .append(Component.text(mobility == 0L ? "준비" : mobility + "초",
                mobility == 0L ? NamedTextColor.GREEN : NamedTextColor.GOLD));
        actionBar = actionBar.append(Component.text("  |  " + plugin.getProgressionManager().hudText(id), NamedTextColor.LIGHT_PURPLE));
        player.sendActionBar(actionBar);
    }

    private void clearMatchHud() {
        if (hudTask != null) {
            hudTask.cancel();
            hudTask = null;
        }
        if (matchBossBar != null) {
            matchBossBar.removeAll();
            matchBossBar.setVisible(false);
            matchBossBar = null;
        }
        for (Map.Entry<UUID, Scoreboard> entry : previousScoreboards.entrySet()) {
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player != null) player.setScoreboard(entry.getValue());
        }
        previousScoreboards.clear();
        playerHudBoards.clear();
        previousHudLines.clear();
    }

    private void startMatchDurationTimer() {
        if (mode == GameModeType.PVE) { matchSecondsRemaining = 0; return; }
        if (matchDurationTask != null) matchDurationTask.cancel();
        matchSecondsRemaining = Math.max(60, plugin.getConfig().getInt("match.duration-seconds", 900));
        matchDurationTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (state != MatchState.ACTIVE) {
                if (matchDurationTask != null) matchDurationTask.cancel();
                matchDurationTask = null;
                return;
            }
            if (matchSecondsRemaining <= 0) {
                if (matchDurationTask != null) matchDurationTask.cancel();
                matchDurationTask = null;
                finishTimedMatch();
                return;
            }
            if (matchSecondsRemaining <= 10 || matchSecondsRemaining % 60 == 0)
                broadcast(ChatColor.YELLOW + "경기 종료까지 " + formatMatchTime(matchSecondsRemaining) + " 남았습니다.");
            matchSecondsRemaining--;
        }, 20L, 20L);
    }

    private String formatMatchTime(int seconds) {
        return seconds <= 0 ? "00:00" : String.format("%02d:%02d", seconds / 60, seconds % 60);
    }

    private void finishTimedMatch() {
        if (state != MatchState.ACTIVE || mode == GameModeType.PVE) return;
        Set<UUID> winners = new LinkedHashSet<>();
        String result;
        if (mode == GameModeType.SOLO) {
            winners.addAll(participants);
            result = winners.isEmpty() ? "승자 없음" : "생존자 공동 승리 (" + winners.size() + "명)";
        } else {
            long redAlive = participants.stream().filter(id -> teamManager.getTeam(id) == MatchTeam.RED).count();
            long blueAlive = participants.stream().filter(id -> teamManager.getTeam(id) == MatchTeam.BLUE).count();
            MatchTeam winningTeam = redAlive > blueAlive ? MatchTeam.RED
                : blueAlive > redAlive ? MatchTeam.BLUE
                : redKills > blueKills ? MatchTeam.RED
                : blueKills > redKills ? MatchTeam.BLUE : null;
            if (winningTeam != null)
                for (UUID id : participants) if (teamManager.getTeam(id) == winningTeam) winners.add(id);
            result = winningTeam == MatchTeam.RED ? "RED 팀 승리"
                : winningTeam == MatchTeam.BLUE ? "BLUE 팀 승리" : "무승부";
        }
        if (!winners.isEmpty()) {
            plugin.getMatchStatsManager().recordWins(winners);
            for (UUID id : winners) {
                Player winner = Bukkit.getPlayer(id);
                if (winner != null) plugin.getTitleManager().recordPvpWin(winner);
            }
        }
        broadcast(ChatColor.GOLD + "경기 시간 종료! 결과: " + result);
        stopMatch();
    }

    private void beginWorldBorder(World arena, Location center) {
        activeBorder = arena.getWorldBorder();
        previousBorderSize = activeBorder.getSize();
        previousBorderCenter = activeBorder.getCenter().clone();
        activeBorder.setCenter(center.getX(), center.getZ());
        double start = Math.max(32.0, plugin.getConfig().getDouble("match.arena.border-start-size", 448.0));
        double end = Math.max(16.0, Math.min(start, plugin.getConfig().getDouble("match.arena.border-final-size", 24.0)));
        long duration = Math.max(60L, plugin.getConfig().getLong("match.arena.shrink-duration-seconds", 600L));
        activeBorder.setSize(start);
        activeBorder.setSize(end, duration);
        broadcast(ChatColor.YELLOW + "자기장이 " + (int)start + "블록에서 " + (int)end + "블록까지 " + duration + "초 동안 축소됩니다.");
    }

    public void handleDeath(Player player, Player killer) {
        UUID id = player.getUniqueId();
        if (state != MatchState.ACTIVE || !participants.remove(id)) return;
        if (mode == GameModeType.PVE) {
            eliminated.add(id);
            plugin.getDownedManager().clearPlayer(id);
            plugin.getAbilityManager().clearPlayer(id);
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (player.isOnline()) player.setGameMode(GameMode.SPECTATOR);
                if (participants.isEmpty()) {
                    broadcast(ChatColor.RED + "원정 실패! 모든 원정대원이 쓰러졌습니다.");
                    finishPve(false);
                } else {
                    broadcast(ChatColor.YELLOW + player.getName() + "님이 쓰러졌습니다. 남은 원정대원 " + participants.size() + "명이 전투를 이어갑니다.");
                }
            });
            return;
        }
        MatchTeam eliminatedTeam = teamManager.getTeam(id);
        UUID reportedKiller = killer != null && participants.contains(killer.getUniqueId())
            ? killer.getUniqueId() : null;
        UUID creditedKiller = plugin.getMatchStatsManager().recordElimination(reportedKiller, id);
        if (creditedKiller != null && !creditedKiller.equals(id)) {
            Player creditedPlayer = Bukkit.getPlayer(creditedKiller);
            if (creditedPlayer != null && creditedPlayer.isOnline()) {
                plugin.getProgressionManager().addScore(creditedPlayer, 1, "pvp:" + id);
                plugin.getTitleManager().recordPvpKill(creditedPlayer);
            }
        }
        if (creditedKiller != null && !creditedKiller.equals(id) && mode == GameModeType.TEAM) {
            MatchTeam killerTeam = teamManager.getTeam(creditedKiller);
            if (killerTeam == MatchTeam.RED && eliminatedTeam != MatchTeam.RED) redKills++;
            else if (killerTeam == MatchTeam.BLUE && eliminatedTeam != MatchTeam.BLUE) blueKills++;
        }
        teamManager.remove(player);
        plugin.getDownedManager().clearPlayer(id);
        eliminated.add(id);
        plugin.getAbilityManager().clearPlayer(id);
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) player.setGameMode(GameMode.SPECTATOR);
            checkWinner(eliminatedTeam);
        });
    }

    private void checkWinner(MatchTeam eliminatedTeam) {
        if (state != MatchState.ACTIVE || mode == GameModeType.PVE) return;
        if (mode == GameModeType.SOLO) {
            if (participants.size() <= 1) {
                String winner = participants.isEmpty() ? "승자 없음" : Bukkit.getOfflinePlayer(participants.iterator().next()).getName();
                if (!participants.isEmpty()) {
                    plugin.getMatchStatsManager().recordWins(participants);
                    Player winnerPlayer = Bukkit.getPlayer(participants.iterator().next());
                    if (winnerPlayer != null) plugin.getTitleManager().recordPvpWin(winnerPlayer);
                }
                broadcast(ChatColor.GOLD + "경기 종료! 최후의 생존자: " + (winner == null ? "알 수 없음" : winner));
                stopMatch();
            }
            return;
        }
        boolean redAlive = false, blueAlive = false;
        for (UUID id : participants) {
            MatchTeam team = teamManager.getTeam(id);
            if (team == MatchTeam.RED) redAlive = true;
            if (team == MatchTeam.BLUE) blueAlive = true;
        }
        if (!redAlive || !blueAlive) {
            MatchTeam winningTeam = redAlive ? MatchTeam.RED : blueAlive ? MatchTeam.BLUE : null;
            String winner = winningTeam == MatchTeam.RED ? "RED 팀" : winningTeam == MatchTeam.BLUE ? "BLUE 팀" : "무승부";
            if (winningTeam != null) {
                List<UUID> winners = participants.stream()
                    .filter(id -> teamManager.getTeam(id) == winningTeam).toList();
                plugin.getMatchStatsManager().recordWins(winners);
                for (UUID winnerId : winners) {
                    Player winnerPlayer = Bukkit.getPlayer(winnerId);
                    if (winnerPlayer != null) plugin.getTitleManager().recordPvpWin(winnerPlayer);
                }
            }
            broadcast(ChatColor.GOLD + "경기 종료! 승리: " + winner);
            stopMatch();
        }
    }

    public boolean stopMatch() {
        if (state == MatchState.LOBBY) return false;
        if (plugin.getPveExpeditionManager() != null) plugin.getPveExpeditionManager().stop();
        cancelCountdown();
        if (matchDurationTask != null) matchDurationTask.cancel();
        matchDurationTask = null;
        matchSecondsRemaining = 0;
        state = MatchState.ENDING;
        plugin.getSupplyDropManager().stop();
        plugin.getMatchStatsManager().finishSession();
        plugin.getDownedManager().clearAll();
        broadcast(ChatColor.RED + "경기가 종료되었습니다.");
        if (activeBorder != null) {
            activeBorder.setSize(previousBorderSize);
            if (previousBorderCenter != null)
                activeBorder.setCenter(previousBorderCenter.getX(), previousBorderCenter.getZ());
            activeBorder = null;
            previousBorderCenter = null;
        }
        Location lobby = getLobbySpawn();
        Set<UUID> returning = new LinkedHashSet<>(participants);
        returning.addAll(lateJoiners);
        returning.addAll(eliminated);
        for (UUID id : returning) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) {
                if (lobby != null) player.teleport(lobby);
                MatchPlayerSnapshot snapshot = playerSnapshots.get(id);
                if (!player.isDead() && snapshot != null) {
                    snapshot.restore(player);
                    consumeSnapshot(id);
                } else if (!player.isDead()) {
                    player.setGameMode(GameMode.ADVENTURE);
                    player.setHealth(player.getMaxHealth());
                    player.setFoodLevel(20);
                    player.setSaturation(20.0f);
                    player.setFireTicks(0);
                }
                if (!player.isDead() && lobby != null) player.teleport(lobby);
                if (!player.isDead() && plugin.getLobbyManager() != null)
                    plugin.getLobbyManager().preparePlayer(player);
            }
        }
        participants.clear();
        lateJoiners.clear();
        eliminated.clear();
        teamManager.clearAssignments();
        plugin.getAbilityManager().clearAll();
        plugin.getPlayerClassManager().clearAll();
        clearMatchHud();
        state = MatchState.LOBBY;
        return true;
    }


    private void consumeSnapshot(UUID id) {
        playerSnapshots.remove(id);
        try {
            snapshotStore.remove(id);
        } catch (IOException ex) {
            plugin.getLogger().severe("Player state was restored but its recovery snapshot could not be removed for "
                + id + ". A later restart may retry recovery. " + ex.getMessage());
        }
    }

    public Location getLobbySpawn() {
        if (plugin.getLobbyManager() != null && plugin.getLobbyManager().isReady()) {
            return plugin.getLobbyManager().getSpawn();
        }
        World world = Bukkit.getWorld(plugin.getConfig().getString("match.lobby-world", "world"));
        return world == null ? null : world.getSpawnLocation();
    }

    public void handleQuit(Player player) {
        UUID id = player.getUniqueId();
        if (matchBossBar != null) matchBossBar.removePlayer(player);
        boolean wasParticipant = participants.remove(id);
        lateJoiners.remove(id);
        for (Scoreboard board : playerHudBoards.values()) {
            Team red = board.getTeam("cityred");
            Team blue = board.getTeam("cityblue");
            if (red != null) red.removeEntry(player.getName());
            if (blue != null) blue.removeEntry(player.getName());
        }
        teamManager.remove(player);
        plugin.getAbilityManager().clearPlayer(id);
        plugin.getDownedManager().clearPlayer(id);
        if (state == MatchState.DRAFT && wasParticipant) {
            // A disconnected drafter is removed; the draft timer completes the remaining picks.
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (participants.isEmpty()) stopMatch();
            });
        } else if (state == MatchState.ACTIVE && wasParticipant) {
            if (mode == GameModeType.PVE) Bukkit.getScheduler().runTask(plugin, () -> {
                if (participants.isEmpty()) finishPve(false);
                else broadcast(ChatColor.YELLOW + player.getName() + "님이 원정에서 이탈했습니다. 남은 인원: " + participants.size());
            });
            else Bukkit.getScheduler().runTask(plugin, () -> checkWinner(null));
        }
        Bukkit.getScheduler().runTask(plugin, this::checkCountdownPopulation);
    }

    public void handleRespawn(org.bukkit.event.player.PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        if (state == MatchState.ACTIVE && eliminated.contains(player.getUniqueId())) {
            World arena = Bukkit.getWorld(plugin.getConfig().getString("match.arena-world", "city_build"));
            if (arena != null) event.setRespawnLocation(arena.getSpawnLocation());
            Bukkit.getScheduler().runTask(plugin, () -> player.setGameMode(GameMode.SPECTATOR));
        } else if (state == MatchState.LOBBY) {
            Location lobby = getLobbySpawn();
            if (lobby != null) event.setRespawnLocation(lobby);
            Bukkit.getScheduler().runTask(plugin, () -> {
                UUID id = player.getUniqueId();
                MatchPlayerSnapshot snapshot = playerSnapshots.get(id);
                if (snapshot == null) snapshot = snapshotStore.load(id);
                if (snapshot != null) {
                    snapshot.restore(player);
                    consumeSnapshot(id);
                } else {
                    player.setGameMode(GameMode.ADVENTURE);
                    player.setHealth(player.getMaxHealth());
                    player.setFoodLevel(20);
                    player.setSaturation(20.0f);
                }
                Location safeLobby = getLobbySpawn();
                if (safeLobby != null) player.teleport(safeLobby);
                if (plugin.getLobbyManager() != null) plugin.getLobbyManager().preparePlayer(player);
            });
        }
    }

    public void handleJoin(Player player) {
        plugin.getAbilityManager().clearPlayer(player.getUniqueId());
        if (matchBossBar != null && state == MatchState.ACTIVE) matchBossBar.addPlayer(player);
        if (state == MatchState.ACTIVE || state == MatchState.DRAFT || state == MatchState.ENDING) {
            lateJoiners.add(player.getUniqueId());
            player.setGameMode(GameMode.SPECTATOR);
            Location waitingLobby = getLobbySpawn();
            if (waitingLobby != null) player.teleport(waitingLobby);
            player.sendMessage(ChatColor.YELLOW + "경기 진행 중입니다. 대기실에서 다음 경기를 기다려 주세요.");
            return;
        }
        UUID id = player.getUniqueId();
        MatchPlayerSnapshot snapshot = playerSnapshots.get(id);
        if (snapshot == null) snapshot = snapshotStore.load(id);
        if (snapshot != null && !player.isDead()) {
            snapshot.restore(player);
            consumeSnapshot(id);
        }
        final boolean recoveredSnapshot = snapshot != null;
        Location lobby = getLobbySpawn();
        if (lobby != null) Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline() && !player.isDead()) {
                player.teleport(lobby);
                if (!recoveredSnapshot) player.setGameMode(GameMode.ADVENTURE);
                if (plugin.getLobbyManager() != null) plugin.getLobbyManager().preparePlayer(player);
            }
        });
    }

    private boolean allowsPopulation(int online, int minimum, int maximum) {
        return MatchPopulationPolicy.allows(mode, online, minimum, maximum);
    }

    public void finishPve(boolean victory) {
        if (mode != GameModeType.PVE || state != MatchState.ACTIVE) return;
        if (victory) {
            Set<UUID> winners = plugin.getPveExpeditionManager().partyMemberIds();
            int winningPartySize = plugin.getPveExpeditionManager().partySize();
            plugin.getMatchStatsManager().recordWins(winners);
            for (UUID playerId : winners) {
                Player player = Bukkit.getPlayer(playerId);
                if (player != null && player.isOnline()) plugin.getTitleManager().recordPveVictory(player, winningPartySize);
            }
            broadcast(ChatColor.GOLD + "원정 성공! 모든 웨이브와 최종 보스를 처치했습니다.");
        } else broadcast(ChatColor.RED + "원정이 종료되었습니다.");
        stopMatch();
    }

    private void checkCountdownPopulation() {
        if (state != MatchState.COUNTDOWN) return;
        int configuredMinimum = plugin.getConfig().getInt("match.minimum-players", 2);
        int configuredMaximum = plugin.getConfig().getInt("match.maximum-players", 16);
        int minimum = MatchPopulationPolicy.minimumPlayers(mode, configuredMinimum);
        int maximum = MatchPopulationPolicy.maximumPlayers(mode, configuredMinimum, configuredMaximum);
        int online = Bukkit.getOnlinePlayers().size();
        if (!allowsPopulation(online, minimum, maximum)) {
            cancelCountdown();
            broadcast(ChatColor.RED + "참가 인원 변동으로 카운트다운이 취소되었습니다.");
        }
    }

    public void shutdown() {
        cancelCountdown();
        clearMatchHud();
        for (Map.Entry<UUID, MatchPlayerSnapshot> entry : new HashMap<>(playerSnapshots).entrySet()) {
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player != null && !player.isDead()) {
                entry.getValue().restore(player);
                consumeSnapshot(entry.getKey());
            }
            // Offline or dead players keep their durable snapshot for the next join/respawn.
        }
        if (activeBorder != null) {
            activeBorder.setSize(previousBorderSize);
            if (previousBorderCenter != null)
                activeBorder.setCenter(previousBorderCenter.getX(), previousBorderCenter.getZ());
        }
        plugin.getMatchStatsManager().finishSession();
        participants.clear();
        lateJoiners.clear();
        playerSnapshots.clear();
        teamManager.shutdown();
        if (plugin.getAbilityManager() != null) plugin.getAbilityManager().clearAll();
        if (plugin.getPlayerClassManager() != null) plugin.getPlayerClassManager().clearAll();
        if (plugin.getDownedManager() != null) plugin.getDownedManager().clearAll();
        if (plugin.getSupplyDropManager() != null) plugin.getSupplyDropManager().stop();
    }

    private void broadcast(String message) {
        for (Player player : Bukkit.getOnlinePlayers()) player.sendMessage(message);
        plugin.getLogger().info(ChatColor.stripColor(message));
    }
}