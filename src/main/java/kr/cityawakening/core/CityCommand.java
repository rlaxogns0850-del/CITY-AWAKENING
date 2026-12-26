package kr.cityawakening.core;
import org.bukkit.ChatColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import java.util.List;
import java.util.Locale;
public final class CityCommand implements CommandExecutor, TabCompleter {
    private final CityAwakeningPlugin plugin;
    public CityCommand(CityAwakeningPlugin plugin) { this.plugin = plugin; }
    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("stats")) {
            if (args.length > 1 && args[1].equalsIgnoreCase("top")) {
                sender.sendMessage(ChatColor.GOLD + "=== CITY 전적 TOP 10 (승리 > 처치 > 어시스트) ===");
                int rank = 1;
                for (MatchStatsManager.PlayerStats stats : plugin.getMatchStatsManager().top(10)) {
                    sender.sendMessage(ChatColor.YELLOW + "" + rank++ + ". " + stats.name()
                        + ChatColor.GRAY + " | 승리 " + stats.wins() + " | 처치 " + stats.kills()
                        + " | 어시 " + stats.assists() + " | 경기 " + stats.matches());
                }
                if (rank == 1) sender.sendMessage(ChatColor.GRAY + "아직 기록이 없습니다.");
                return true;
            }
            if (args.length > 2) {
                sender.sendMessage(ChatColor.YELLOW + "사용법: /city stats [플레이어|top]");
                return true;
            }
            java.util.UUID targetId;
            String targetName;
            if (args.length == 2) {
                var offline = Bukkit.getOfflinePlayer(args[1]);
                targetId = offline.getUniqueId();
                targetName = offline.getName() == null ? args[1] : offline.getName();
            } else if (sender instanceof Player player) {
                targetId = player.getUniqueId();
                targetName = player.getName();
            } else {
                sender.sendMessage(ChatColor.YELLOW + "콘솔에서는 /city stats <플레이어> 또는 /city stats top을 사용하세요.");
                return true;
            }
            MatchStatsManager.PlayerStats stats = plugin.getMatchStatsManager().get(targetId);
            sender.sendMessage(ChatColor.GOLD + "=== " + targetName + " 전적 ===");
            sender.sendMessage(ChatColor.GRAY + "경기 참가: " + stats.matches());
            sender.sendMessage(ChatColor.GRAY + "승리: " + stats.wins());
            sender.sendMessage(ChatColor.GRAY + "처치: " + stats.kills());
            sender.sendMessage(ChatColor.GRAY + "어시스트: " + stats.assists());
            sender.sendMessage(ChatColor.GRAY + "데스: " + stats.deaths());
            sender.sendMessage(ChatColor.GRAY + "구조: " + stats.revives());
            sender.sendMessage(ChatColor.GRAY + "누적 피해량: " + String.format(Locale.US, "%.1f", stats.damage()));
            return true;
        }
        if (args.length > 0 && args[0].equalsIgnoreCase("visit")) {
            if (!sender.hasPermission("cityawakening.visit")) {
                sender.sendMessage(ChatColor.RED + "도시 방문 권한이 없습니다.");
                return true;
            }
            if (!(sender instanceof Player player)) {
                sender.sendMessage("게임 내에서만 사용할 수 있습니다.");
                return true;
            }
            if (plugin.getCityMapBuilder().visit(player))
                sender.sendMessage(ChatColor.GREEN + "도시 월드로 이동했습니다.");
            return true;
        }
        if (args.length > 0 && args[0].equalsIgnoreCase("menu")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("게임 안에서 플레이어가 직접 실행해야 합니다.");
                return true;
            }
            if (plugin.getMatchManager().getState() != MatchState.LOBBY) {
                player.sendMessage(ChatColor.RED + "경기 중에는 설정 메뉴를 열 수 없습니다.");
                return true;
            }
            plugin.getLobbySettingsMenu().open(player);
            return true;
        }
        if (args.length > 0 && (args[0].equalsIgnoreCase("titles")
            || args[0].equalsIgnoreCase("parkour") || args[0].equalsIgnoreCase("lobby"))) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("게임 안에서 플레이어가 직접 실행해야 합니다.");
                return true;
            }
            MatchState current = plugin.getMatchManager().getState();
            if (current == MatchState.ACTIVE || current == MatchState.DRAFT || current == MatchState.ENDING) {
                player.sendMessage(ChatColor.RED + "경기 중에는 대기실 기능을 사용할 수 없습니다.");
                return true;
            }
            switch (args[0].toLowerCase(Locale.ROOT)) {
                case "titles" -> plugin.getTitleManager().openMenu(player);
                case "parkour" -> {
                    if (plugin.getParkourManager().start(player))
                        player.sendMessage(ChatColor.GREEN + "점프맵 시작 지점으로 이동했습니다.");
                    else player.sendMessage(ChatColor.RED + "점프맵을 불러오지 못했습니다.");
                }
                case "lobby" -> {
                    plugin.getParkourManager().stop(player);
                    var lobby = plugin.getLobbyManager().getSpawn();
                    if (lobby == null) player.sendMessage(ChatColor.RED + "대기실 월드를 찾지 못했습니다.");
                    else {
                        player.teleport(lobby);
                        plugin.getLobbyManager().preparePlayer(player);
                        player.sendMessage(ChatColor.GREEN + "대기실로 돌아왔습니다.");
                    }
                }
            }
            return true;
        }
        // The local console and authenticated RCON console are trusted administrators.
        // Player senders must still hold the explicit admin permission.
        if (!(sender instanceof org.bukkit.command.ConsoleCommandSender)
            && !sender.hasPermission("cityawakening.admin")) {
            sender.sendMessage(ChatColor.RED + "권한이 없습니다.");
            return true;
        }
        MatchManager manager = plugin.getMatchManager();
        if (args.length == 0 || args[0].equalsIgnoreCase("status")) {
            sender.sendMessage(ChatColor.AQUA + "[CITY: AWAKENING]");
            sender.sendMessage(ChatColor.GRAY + "상태: " + ChatColor.WHITE + manager.getState());
            sender.sendMessage(ChatColor.GRAY + "경기 방식: " + ChatColor.WHITE + manager.getMode());
            sender.sendMessage(ChatColor.GRAY + "접속 인원: " + ChatColor.WHITE + plugin.getServer().getOnlinePlayers().size());
            sender.sendMessage(ChatColor.GRAY + "경기 참가자: " + ChatColor.WHITE + manager.getParticipantCount());
            if (manager.getState() == MatchState.COUNTDOWN)
                sender.sendMessage(ChatColor.GRAY + "시작까지: " + ChatColor.WHITE + manager.getSecondsRemaining() + "초");
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "weapons" -> {
                if (args.length != 2 || !args[1].equalsIgnoreCase("all")) {
                    sender.sendMessage(ChatColor.YELLOW + "사용법: /city weapons all");
                    return true;
                }
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(ChatColor.RED + "게임 안에서 플레이어가 직접 실행해야 합니다.");
                    return true;
                }
                if (manager.getState() != MatchState.LOBBY) {
                    sender.sendMessage(ChatColor.RED + "무기 테스트 소환은 경기가 진행 중이지 않을 때만 사용할 수 있습니다.");
                    return true;
                }
                plugin.getAbilityManager().giveAllWeaponsForTesting(player);
            }
            case "abilitystats" -> {
                if (args.length > 2 || (args.length == 2
                    && !args[1].equalsIgnoreCase("top") && !args[1].equalsIgnoreCase("all"))) {
                    sender.sendMessage(ChatColor.YELLOW + "사용법: /city abilitystats [top|all]");
                    return true;
                }
                int limit = args.length == 2 && args[1].equalsIgnoreCase("all") ? 50 : 10;
                List<AbilityUsageTracker.AbilityUsage> usage = plugin.getAbilityManager().topUsage(limit);
                sender.sendMessage(ChatColor.GOLD + "=== 능력 사용 통계 TOP " + limit + " ===");
                if (usage.stream().noneMatch(row -> row.selections() > 0L || row.totalUses() > 0L)) {
                    sender.sendMessage(ChatColor.GRAY + "아직 능력 사용 기록이 없습니다. 실제 경기를 진행한 뒤 다시 확인하세요.");
                } else {
                    int rank = 1;
                    for (AbilityUsageTracker.AbilityUsage row : usage) {
                        sender.sendMessage(ChatColor.YELLOW + "" + rank++ + ". " + row.name()
                            + ChatColor.GRAY + " | 선택 " + row.selections()
                            + " | 액티브 " + row.activeUses()
                            + " | 궁극기 " + row.ultimateUses()
                            + " | 총 발동 " + row.totalUses());
                    }
                }
                sender.sendMessage(ChatColor.DARK_GRAY + "원본 데이터: plugins/CityAwakening/ability-usage.yml");
            }
            case "mode" -> {
                if (args.length != 2) { sender.sendMessage(ChatColor.YELLOW + "사용법: /city mode <solo|team|pve>"); return true; }
                GameModeType mode;
                try { mode = GameModeType.valueOf(args[1].toUpperCase(Locale.ROOT)); }
                catch (IllegalArgumentException ex) { sender.sendMessage(ChatColor.RED + "모드는 solo, team 또는 pve입니다."); return true; }
                if (!manager.setMode(mode)) sender.sendMessage(ChatColor.RED + "경기 진행 중에는 방식을 변경할 수 없습니다.");
                else sender.sendMessage(ChatColor.GREEN + "경기 방식이 " + mode + "로 설정되었습니다.");
            }
            case "start" -> {
                if (manager.startCountdown()) sender.sendMessage(ChatColor.GREEN + "경기 카운트다운을 시작했습니다.");
                else sender.sendMessage(ChatColor.RED + "시작할 수 없습니다. 최소/최대 인원과 대기실 상태를 확인하세요.");
            }
            case "cancel" -> {
                if (manager.getState() != MatchState.COUNTDOWN) sender.sendMessage(ChatColor.RED + "취소할 카운트다운이 없습니다.");
                else { manager.cancelCountdown(); sender.sendMessage(ChatColor.YELLOW + "카운트다운을 취소했습니다."); }
            }
            case "stop" -> {
                if (!manager.stopMatch()) sender.sendMessage(ChatColor.RED + "진행 중인 경기가 없습니다.");
                else sender.sendMessage(ChatColor.GREEN + "경기를 종료하고 온라인 참가자와 관전자를 대기실로 복귀시켰습니다.");
            }
            case "setlobby" -> {
                if (!(sender instanceof Player player)) { sender.sendMessage("게임 내에서만 사용할 수 있습니다."); return true; }
                if (!plugin.getLobbyManager().setSpawn(player.getLocation())) {
                    sender.sendMessage(ChatColor.RED + "전용 대기실 월드 안에서만 스폰을 지정할 수 있습니다.");
                    return true;
                }
                sender.sendMessage(ChatColor.GREEN + "현재 위치를 전용 대기실 스폰으로 저장했습니다.");
            }
            case "build" -> {
                boolean started = sender instanceof Player player
                    ? plugin.getCityMapBuilder().start(player)
                    : plugin.getCityMapBuilder().startFromConsole(sender);
                if (started)
                    sender.sendMessage(ChatColor.YELLOW + "도시 생성 요청을 접수했습니다. 빈 공간 검사 후 자동 건축합니다.");
                else sender.sendMessage(ChatColor.RED + "도시 생성기를 시작하지 못했습니다. 이미 실행 중인지 확인하세요.");
            }
            case "buildcancel" -> {
                if (!plugin.getCityMapBuilder().isRunning()) sender.sendMessage(ChatColor.RED + "진행 중인 도시 건축이 없습니다.");
                else { plugin.getCityMapBuilder().cancelBuild("관리자가 도시 건축을 취소했습니다."); sender.sendMessage(ChatColor.YELLOW + "도시 건축을 취소했습니다."); }
            }
            case "reload" -> { plugin.reloadSettings(); sender.sendMessage(ChatColor.GREEN + "설정을 다시 불러왔습니다."); }
            default -> sender.sendMessage(ChatColor.YELLOW + "사용법: /city <status|lobby|parkour|titles|stats|abilitystats [top|all]|weapons all|mode <solo|team|pve>|start|cancel|stop|setlobby|build|buildcancel|visit|reload>");
        }
        return true;
    }
    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) return List.of("status", "menu", "lobby", "parkour", "titles", "stats", "abilitystats", "weapons", "mode", "start", "cancel", "stop", "setlobby", "build", "buildcancel", "visit", "reload")
            .stream().filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
        if (args.length == 2 && args[0].equalsIgnoreCase("abilitystats"))
            return List.of("top", "all").stream().filter(s -> s.startsWith(args[1].toLowerCase(Locale.ROOT))).toList();
        if (args.length == 2 && args[0].equalsIgnoreCase("mode"))
            return List.of("solo", "team", "pve").stream().filter(s -> s.startsWith(args[1].toLowerCase(Locale.ROOT))).toList();
        if (args.length == 2 && args[0].equalsIgnoreCase("weapons"))
            return List.of("all").stream().filter(s -> s.startsWith(args[1].toLowerCase(Locale.ROOT))).toList();
        return List.of();
    }
}
