package kr.cityawakening.core;

import org.bukkit.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import java.io.File;
import java.io.IOException;
import java.util.*;

public final class TitleManager implements Listener {
    private record Title(String name, ChatColor color, String description, String requirement, Material icon) {}
    private static final Map<String, Title> TITLES = Map.ofEntries(
        Map.entry("pioneer", new Title("새벽의 개척자", ChatColor.AQUA, "CITY: AWAKENING에 처음 발을 디딘 자", "서버 첫 접속", Material.NAME_TAG)),
        Map.entry("cloudbreaker", new Title("구름을 가른 자", ChatColor.LIGHT_PURPLE, "구름 위 비밀 코스를 정복한 자", "비밀 점프맵 완주", Material.ELYTRA)),
        Map.entry("pve_first_clear", new Title("첫 원정의 귀환자", ChatColor.GREEN, "첫 번째 원정을 무사히 마치고 돌아온 자", "PvE 원정 1회 클리어", Material.EMERALD)),
        Map.entry("pve_wave5", new Title("재앙의 돌파자", ChatColor.GOLD, "가장 위험한 다섯 번째 웨이브를 돌파한 자", "PvE 5번째 웨이브 클리어", Material.TOTEM_OF_UNDYING)),
        Map.entry("pve_boss", new Title("감시자 사냥꾼", ChatColor.DARK_PURPLE, "도시를 위협하던 고대 감시자를 쓰러뜨린 자", "PvE 최종 보스 처치", Material.WARDEN_SPAWN_EGG)),
        Map.entry("pve_veteran", new Title("원정 베테랑", ChatColor.BLUE, "수차례 원정을 성공으로 이끈 노련한 전사", "PvE 원정 5회 클리어", Material.DIAMOND)),
        Map.entry("pve_legend", new Title("도시의 구원자", ChatColor.YELLOW, "열 번의 원정에서 도시를 지켜낸 전설", "PvE 원정 10회 클리어", Material.NETHER_STAR)),
        Map.entry("pve_hunter", new Title("균열 청소부", ChatColor.RED, "수많은 원정 적을 처치한 추적자", "PvE 적 50마리 처치", Material.IRON_SWORD)),
        Map.entry("pve_solo_clear", new Title("고독한 개척자", ChatColor.DARK_AQUA, "혼자서 모든 원정의 시련을 이겨낸 자", "1인 PvE 원정 1회 클리어", Material.ENDER_EYE)),
        Map.entry("pve_duo_clear", new Title("전우의 맹세", ChatColor.BLUE, "단 한 명의 동료와 함께 원정을 완수한 자", "2인 파티 PvE 원정 1회 클리어", Material.SHIELD)),
        Map.entry("pve_trio_clear", new Title("삼인 결사대", ChatColor.GOLD, "세 명의 힘을 모아 원정을 완수한 자", "3인 파티 PvE 원정 1회 클리어", Material.TRIDENT)),
        Map.entry("pve_quad_clear", new Title("사인 공략대", ChatColor.DARK_RED, "네 명의 결속으로 최종 재앙을 돌파한 자", "4인 파티 PvE 원정 1회 클리어", Material.NETHERITE_SWORD)),
        Map.entry("pve_quad_clear", new Title("사인 공략대", ChatColor.DARK_RED, "네 명의 결속으로 최종 재앙을 돌파한 자", "4인 파티 PvE 원정 1회 클리어", Material.NETHERITE_SWORD)),
        Map.entry("pvp_first_win", new Title("첫 승리의 주인공", ChatColor.AQUA, "첫 전투에서 최후의 승자가 된 자", "개인전 또는 팀전 첫 승리", Material.GOLD_INGOT)),
        Map.entry("pvp_slayer", new Title("전장의 포식자", ChatColor.DARK_RED, "수많은 적을 쓰러뜨린 전투의 화신", "PvP 처치 10회", Material.DIAMOND_SWORD)),
        Map.entry("champion", new Title("불멸의 챔피언", ChatColor.LIGHT_PURPLE, "열 번의 승리를 쌓아 올린 최정상 플레이어", "PvP 또는 팀전 누적 승리 10회", Material.GOLDEN_HELMET))
    );
    private static final List<String> TITLE_ORDER = List.of(
        "pioneer", "cloudbreaker", "pve_first_clear", "pve_wave5", "pve_boss",
        "pve_veteran", "pve_legend", "pve_hunter", "pve_solo_clear", "pve_duo_clear",
        "pve_trio_clear", "pve_quad_clear", "pvp_first_win", "pvp_slayer", "champion"
    );
    private static final int[] TITLE_SLOTS = {10, 12, 14, 16, 19, 21, 23, 25, 28, 30, 32, 34, 37, 39};

    private final CityAwakeningPlugin plugin;
    private final NamespacedKey menuKey;
    private final File file;
    private YamlConfiguration data;

    public TitleManager(CityAwakeningPlugin plugin) {
        this.plugin = plugin;
        menuKey = new NamespacedKey(plugin, "title_menu");
        file = new File(plugin.getDataFolder(), "titles.yml");
        load();
    }

    private void load() {
        if (!plugin.getDataFolder().exists()) plugin.getDataFolder().mkdirs();
        data = YamlConfiguration.loadConfiguration(file);
    }

    private String base(UUID id) { return "players." + id; }

    private void ensure(UUID id) {
        if (data.contains(base(id) + ".unlocked")) return;
        data.set(base(id) + ".unlocked", List.of("pioneer"));
        data.set(base(id) + ".selected", "pioneer");
        save();
    }

    public boolean unlock(Player player, String id) {
        if (!TITLES.containsKey(id)) return false;
        ensure(player.getUniqueId());
        String path = base(player.getUniqueId()) + ".unlocked";
        Set<String> owned = new LinkedHashSet<>(data.getStringList(path));
        if (!owned.add(id)) return false;
        data.set(path, new ArrayList<>(owned));
        save();
        Title title = TITLES.get(id);
        player.sendMessage(ChatColor.GOLD + "새 칭호 획득: " + title.color() + title.name());
        player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.25f);
        return true;
    }

    public void recordPveKill(Player player) {
        ensure(player.getUniqueId());
        String path = base(player.getUniqueId()) + ".pve_kills";
        int kills = data.getInt(path) + 1;
        data.set(path, kills);
        save();
        if (kills >= 50) unlock(player, "pve_hunter");
    }

    public void recordPveWaveFive(Player player) {
        unlock(player, "pve_wave5");
    }

    public void recordPveBossKill(Player player) {
        unlock(player, "pve_boss");
    }

    public void recordPveVictory(Player player, int partySize) {
        ensure(player.getUniqueId());
        String path = base(player.getUniqueId()) + ".pve_wins";
        int wins = data.getInt(path) + 1;
        data.set(path, wins);
        save();
        unlock(player, "pve_first_clear");
        if (partySize == 1) unlock(player, "pve_solo_clear");
        else if (partySize == 2) unlock(player, "pve_duo_clear");
        else if (partySize == 3) unlock(player, "pve_trio_clear");
        else if (partySize == 4) unlock(player, "pve_quad_clear");
        if (wins >= 5) unlock(player, "pve_veteran");
        if (wins >= 10) unlock(player, "pve_legend");
    }

    public void recordPvpKill(Player player) {
        ensure(player.getUniqueId());
        String path = base(player.getUniqueId()) + ".pvp_kills";
        int kills = data.getInt(path) + 1;
        data.set(path, kills);
        save();
        if (kills >= 10) unlock(player, "pvp_slayer");
    }

    public void recordPvpWin(Player player) {
        ensure(player.getUniqueId());
        String path = base(player.getUniqueId()) + ".pvp_wins";
        int wins = data.getInt(path) + 1;
        data.set(path, wins);
        save();
        unlock(player, "pvp_first_win");
        if (wins >= 10) unlock(player, "champion");
    }

    public void apply(Player player) {
        ensure(player.getUniqueId());
        String id = data.getString(base(player.getUniqueId()) + ".selected", "pioneer");
        Title title = TITLES.get(id);
        String name = title == null ? player.getName()
            : ChatColor.DARK_GRAY + "[" + title.color() + title.name() + ChatColor.DARK_GRAY + "] "
                + ChatColor.RESET + player.getName();
        player.setDisplayName(name);
        player.setPlayerListName(name);
    }

    public void giveMenuItem(Player player) {
        for (ItemStack item : player.getInventory().getContents()) if (isMenu(item)) return;
        ItemStack item = new ItemStack(Material.NAME_TAG);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ChatColor.AQUA + "칭호 보관함");
        meta.setLore(List.of(ChatColor.GRAY + "우클릭하여 획득한 칭호와 도전 과제를 확인합니다.",
            ChatColor.DARK_GRAY + "CITY: AWAKENING"));
        meta.getPersistentDataContainer().set(menuKey, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        player.getInventory().addItem(item);
    }

    private boolean isMenu(ItemStack item) {
        if (item == null || item.getType() != Material.NAME_TAG || !item.hasItemMeta()) return false;
        Byte value = item.getItemMeta().getPersistentDataContainer().get(menuKey, PersistentDataType.BYTE);
        return value != null && value == (byte) 1;
    }

    public void openMenu(Player player) {
        ensure(player.getUniqueId());
        TitleHolder holder = new TitleHolder();
        Inventory inv = Bukkit.createInventory(holder, 54, ChatColor.DARK_AQUA + "칭호 보관함 · 도전 기록");
        holder.inventory = inv;
        ItemStack pane = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta pm = pane.getItemMeta();
        pm.setDisplayName(" ");
        pane.setItemMeta(pm);
        for (int i = 0; i < 54; i++) inv.setItem(i, pane);
        Set<String> owned = new LinkedHashSet<>(data.getStringList(base(player.getUniqueId()) + ".unlocked"));
        String selected = data.getString(base(player.getUniqueId()) + ".selected", "pioneer");
        for (int i = 0; i < TITLE_ORDER.size(); i++)
            addTitle(inv, holder, TITLE_SLOTS[i], TITLE_ORDER.get(i), owned, selected, player.getUniqueId());

        ItemStack clear = new ItemStack(Material.BARRIER);
        ItemMeta cm = clear.getItemMeta();
        cm.setDisplayName(ChatColor.RED + "칭호 표시 해제");
        cm.setLore(List.of(ChatColor.GRAY + "이름 앞의 칭호를 숨깁니다."));
        clear.setItemMeta(cm);
        inv.setItem(49, clear);
        holder.actions.put(49, "");
        player.openInventory(inv);
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
    }

    private void addTitle(Inventory inv, TitleHolder holder, int slot, String id,
                          Set<String> owned, String selected, UUID playerId) {
        Title title = TITLES.get(id);
        boolean unlocked = owned.contains(id);
        ItemStack item = new ItemStack(unlocked ? title.icon() : Material.BARRIER);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(unlocked ? title.color() + title.name() : ChatColor.DARK_GRAY + "???");
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + title.description());
        lore.add(ChatColor.DARK_GRAY + "달성 조건: " + title.requirement());
        if (unlocked) lore.add(ChatColor.GREEN + (id.equals(selected) ? "현재 장착 중" : "클릭하여 장착"));
        else lore.add(ChatColor.RED + "아직 획득하지 못했습니다.");
        if (id.equals("pve_hunter"))
            lore.add(ChatColor.GRAY + "진행도: " + Math.min(50, data.getInt(base(playerId) + ".pve_kills")) + "/50");
        else if (id.equals("pve_veteran"))
            lore.add(ChatColor.GRAY + "진행도: " + Math.min(5, data.getInt(base(playerId) + ".pve_wins")) + "/5");
        else if (id.equals("pve_legend"))
            lore.add(ChatColor.GRAY + "진행도: " + Math.min(10, data.getInt(base(playerId) + ".pve_wins")) + "/10");
        else if (id.equals("pvp_slayer"))
            lore.add(ChatColor.GRAY + "진행도: " + Math.min(10, data.getInt(base(playerId) + ".pvp_kills")) + "/10");
        else if (id.equals("champion"))
            lore.add(ChatColor.GRAY + "진행도: " + Math.min(10, data.getInt(base(playerId) + ".pvp_wins")) + "/10");
        meta.setLore(lore);
        item.setItemMeta(meta);
        inv.setItem(slot, item);
        holder.actions.put(slot, id);
    }

    private void save() {
        try { data.save(file); }
        catch (IOException ex) { plugin.getLogger().severe("Could not save titles.yml: " + ex.getMessage()); }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        ensure(player.getUniqueId());
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!player.isOnline()) return;
            apply(player);
            MatchManager match = plugin.getMatchManager();
            if (match == null || match.getState() == MatchState.LOBBY || match.getState() == MatchState.COUNTDOWN)
                giveMenuItem(player);
        });
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (!isMenu(event.getItem())) return;
        event.setCancelled(true);
        openMenu(event.getPlayer());
    }

    @EventHandler(ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof TitleHolder holder)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;
        String id = holder.actions.get(event.getRawSlot());
        if (id == null) return;
        ensure(player.getUniqueId());
        String path = base(player.getUniqueId());
        if (id.isEmpty()) {
            data.set(path + ".selected", "");
            save();
            apply(player);
            player.closeInventory();
            player.sendMessage(ChatColor.YELLOW + "칭호 표시를 해제했습니다.");
            return;
        }
        if (!data.getStringList(path + ".unlocked").contains(id)) {
            player.sendMessage(ChatColor.RED + "아직 획득하지 않은 칭호입니다.");
            return;
        }
        data.set(path + ".selected", id);
        save();
        apply(player);
        player.closeInventory();
        player.sendMessage(ChatColor.GREEN + "칭호를 장착했습니다: " + TITLES.get(id).color() + TITLES.get(id).name());
        player.playSound(player.getLocation(), Sound.UI_TOAST_IN, 0.7f, 1.3f);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof TitleHolder
            && event.getRawSlots().stream().anyMatch(s -> s < event.getView().getTopInventory().getSize()))
            event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        if (isMenu(event.getItemDrop().getItemStack())) event.setCancelled(true);
    }

    private static final class TitleHolder implements InventoryHolder {
        private Inventory inventory;
        private final Map<Integer, String> actions = new HashMap<>();
        @Override public Inventory getInventory() { return inventory; }
    }
}
