package kr.cityawakening.core;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Handles the pre-match class selection and the matching visual armor set. */
public final class PlayerClassManager implements Listener {
    enum Role {
        GUARDIAN(
            "수호자", Material.IRON_CHESTPLATE, Material.LEATHER_HELMET,
            Material.LEATHER_CHESTPLATE, Material.LEATHER_LEGGINGS, Material.LEATHER_BOOTS,
            Color.fromRGB(75, 116, 151), "총 방어력 19 · 방어 강도 2.0의 중장갑입니다.",
            "정면 교전에 강한 방어형 직업입니다.", 0, 0),
        ASSAULT(
            "돌격병", Material.CHAINMAIL_CHESTPLATE, Material.LEATHER_HELMET,
            Material.LEATHER_CHESTPLATE, Material.LEATHER_LEGGINGS, Material.LEATHER_BOOTS,
            Color.fromRGB(155, 57, 42), "총 방어력 14 · 방어 강도 1.0과 이동 속도 I을 얻습니다.",
            "교전 거리를 빠르게 좁히는 공격형 직업입니다.", 0, 0),
        RECON(
            "정찰병", Material.LEATHER_CHESTPLATE, Material.LEATHER_HELMET,
            Material.LEATHER_CHESTPLATE, Material.LEATHER_LEGGINGS, Material.LEATHER_BOOTS,
            Color.fromRGB(35, 190, 190), "총 방어력 12의 경량 갑옷과 이동 속도 II, 야간 투시를 얻습니다.",
            "먼저 이동해 주변을 살피는 기동형 직업입니다.", 0, 0),
        MEDIC(
            "의무병", Material.GOLDEN_CHESTPLATE, Material.LEATHER_HELMET,
            Material.LEATHER_CHESTPLATE, Material.LEATHER_LEGGINGS, Material.LEATHER_BOOTS,
            Color.fromRGB(215, 202, 157), "총 방어력 16 · 방어 강도 0.5와 붕대 2개, 구급 키트 1개를 추가로 받습니다.",
            "전투 중 회복 자원을 오래 유지하는 지원형 직업입니다.", 2, 1);

        final String displayName;
        final Material icon;
        final Material helmet;
        final Material chestplate;
        final Material leggings;
        final Material boots;
        final Color leatherColor;
        final String equipmentDescription;
        final String classDescription;
        final int extraBandages;
        final int extraMedkits;

        Role(String displayName, Material icon, Material helmet, Material chestplate,
             Material leggings, Material boots, Color leatherColor,
             String equipmentDescription, String classDescription,
             int extraBandages, int extraMedkits) {
            this.displayName = displayName;
            this.icon = icon;
            this.helmet = helmet;
            this.chestplate = chestplate;
            this.leggings = leggings;
            this.boots = boots;
            this.leatherColor = leatherColor;
            this.equipmentDescription = equipmentDescription;
            this.classDescription = classDescription;
            this.extraBandages = extraBandages;
            this.extraMedkits = extraMedkits;
        }
    }

    private static final String MENU_TITLE = ChatColor.DARK_GREEN + "CITY 직업 선택";
    private static final int[] MENU_SLOTS = {10, 12, 14, 16};
    private static final Role DEFAULT_ROLE = Role.ASSAULT;

    private final CityAwakeningPlugin plugin;
    private final NamespacedKey armorRoleKey;
    private final Map<UUID, Role> selectedRoles = new HashMap<>();
    private final Set<UUID> pending = new HashSet<>();
    private BukkitTask selectionTask;
    private Runnable onComplete;
    private int secondsRemaining;

    public PlayerClassManager(CityAwakeningPlugin plugin) {
        this.plugin = plugin;
        this.armorRoleKey = new NamespacedKey(plugin, "city_armor_role");
    }

    public void startSelection(Collection<Player> players, Runnable completion) {
        cancelSelection(false);
        selectedRoles.clear();
        pending.clear();
        onComplete = completion;

        for (Player player : players) {
            if (player == null || !player.isOnline()) continue;
            pending.add(player.getUniqueId());
            player.openInventory(createSelectionInventory());
            player.sendMessage(ChatColor.GREEN + "직업을 선택하세요. 제한 시간이 지나면 돌격병이 자동 선택됩니다.");
        }

        if (pending.isEmpty()) {
            finishSelection();
            return;
        }

        secondsRemaining = Math.max(5, plugin.getConfig().getInt("match.class-selection-seconds", 12));
        selectionTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            secondsRemaining--;
            if (secondsRemaining > 0) return;

            for (UUID id : new ArrayList<>(pending)) {
                assignDefault(id);
                Player player = Bukkit.getPlayer(id);
                if (player != null && player.isOnline()) {
                    if (MENU_TITLE.equals(player.getOpenInventory().getTitle())) player.closeInventory();
                    player.sendMessage(ChatColor.YELLOW + "시간이 지나 기본 직업인 돌격병이 선택되었습니다.");
                }
            }
            pending.clear();
            finishSelection();
        }, 20L, 20L);
    }

    @EventHandler
    public void onClassMenuClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!MENU_TITLE.equals(event.getView().getTitle())) return;

        event.setCancelled(true);
        if (event.getClickedInventory() == null || event.getClickedInventory() != event.getView().getTopInventory()) return;
        int slot = event.getRawSlot();
        for (int index = 0; index < MENU_SLOTS.length; index++) {
            if (MENU_SLOTS[index] != slot) continue;
            Role role = Role.values()[index];
            choose(player, role);
            return;
        }
    }

    private void choose(Player player, Role role) {
        UUID id = player.getUniqueId();
        if (!pending.remove(id)) return;
        selectedRoles.put(id, role);
        player.closeInventory();
        player.sendMessage(ChatColor.GREEN + "선택한 직업: " + role.displayName);
        player.sendMessage(ChatColor.GRAY + role.equipmentDescription);
        if (pending.isEmpty()) finishSelection();
    }

    private void assignDefault(UUID id) {
        selectedRoles.putIfAbsent(id, DEFAULT_ROLE);
    }

    private void finishSelection() {
        if (selectionTask != null) {
            selectionTask.cancel();
            selectionTask = null;
        }
        Runnable completion = onComplete;
        onComplete = null;
        if (completion != null) completion.run();
    }

    private void cancelSelection(boolean closeMenus) {
        if (selectionTask != null) {
            selectionTask.cancel();
            selectionTask = null;
        }
        if (closeMenus) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (MENU_TITLE.equals(player.getOpenInventory().getTitle())) player.closeInventory();
            }
        }
        pending.clear();
        onComplete = null;
        secondsRemaining = 0;
    }

    public Role getRole(UUID playerId) {
        return selectedRoles.getOrDefault(playerId, DEFAULT_ROLE);
    }

    public String getRoleName(UUID playerId) {
        return getRole(playerId).displayName;
    }

    int extraBandages(UUID playerId) {
        return getRole(playerId).extraBandages;
    }

    int extraMedkits(UUID playerId) {
        return getRole(playerId).extraMedkits;
    }

    public void equip(Player player) {
        Role role = getRole(player.getUniqueId());
        player.getInventory().setHelmet(createArmor(role, role.helmet, "투구"));
        player.getInventory().setChestplate(createArmor(role, role.chestplate, "흉갑"));
        player.getInventory().setLeggings(createArmor(role, role.leggings, "각반"));
        player.getInventory().setBoots(createArmor(role, role.boots, "장화"));

        int duration = 20 * 60 * 20;
        switch (role) {
            case ASSAULT -> player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, duration, 0, false, false, true));
            case RECON -> {
                player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, duration, 1, false, false, true));
                player.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, duration, 0, false, false, true));
            }
            case GUARDIAN, MEDIC -> { }
        }
        player.sendMessage(ChatColor.GOLD + "직업 장비 지급: " + role.displayName);
    }

    private ItemStack createArmor(Role role, Material material, String partName) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta instanceof LeatherArmorMeta leatherMeta && role.leatherColor != null)
            leatherMeta.setColor(role.leatherColor);
        meta.setCustomModelData(armorModelData(role, partName));
        meta.setUnbreakable(true);
        // Leather armor has 7 base defense across four pieces. These bonuses
        // preserve the advertised role totals without changing armor material.
        double armorBonus = switch (role) {
            case GUARDIAN -> 3.00;
            case ASSAULT -> 1.75;
            case RECON -> 1.25;
            case MEDIC -> 2.25;
        };
        double toughnessBonus = switch (role) {
            case GUARDIAN -> 0.50;
            case ASSAULT -> 0.25;
            case RECON -> 0.0;
            case MEDIC -> 0.125;
        };
        String roleKey = role.name().toLowerCase(java.util.Locale.ROOT);
        String pieceKey = armorPieceKey(partName);
        meta.addAttributeModifier(Attribute.GENERIC_ARMOR, new AttributeModifier(
            new NamespacedKey(plugin, "armor_" + roleKey + "_" + pieceKey),
            armorBonus, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.ARMOR));
        if (toughnessBonus > 0.0) meta.addAttributeModifier(Attribute.GENERIC_ARMOR_TOUGHNESS, new AttributeModifier(
            new NamespacedKey(plugin, "toughness_" + roleKey + "_" + pieceKey),
            toughnessBonus, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.ARMOR));
        meta.setDisplayName(ChatColor.GOLD + role.displayName + " " + partName);
        meta.setLore(List.of(
            ChatColor.GRAY + role.classDescription,
            ChatColor.GRAY + role.equipmentDescription,
            ChatColor.GRAY + "내구도: 무제한",
            ChatColor.DARK_GRAY + "CITY: AWAKENING 직업 장비"
        ));
        meta.getPersistentDataContainer().set(armorRoleKey, PersistentDataType.STRING, role.name());
        item.setItemMeta(meta);
        return item;
    }

    private String armorPieceKey(String partName) {
        return switch (partName) {
            case "투구" -> "helmet";
            case "흉갑" -> "chestplate";
            case "각반" -> "leggings";
            case "장화" -> "boots";
            default -> throw new IllegalArgumentException("Unknown armor piece: " + partName);
        };
    }

    private int armorModelData(Role role, String partName) {
        int piece = switch (partName) {
            case "투구" -> 0;
            case "흉갑" -> 1;
            case "각반" -> 2;
            case "장화" -> 3;
            default -> throw new IllegalArgumentException("Unknown armor piece: " + partName);
        };
        return 601 + role.ordinal() * 4 + piece;
    }

    private Inventory createSelectionInventory() {
        Inventory inventory = Bukkit.createInventory(null, 27, MENU_TITLE);
        for (int index = 0; index < Role.values().length; index++) {
            Role role = Role.values()[index];
            ItemStack icon = new ItemStack(role.icon);
            ItemMeta meta = icon.getItemMeta();
            meta.setDisplayName(ChatColor.GOLD + role.displayName);
            meta.setLore(List.of(
                ChatColor.WHITE + role.classDescription,
                ChatColor.GRAY + role.equipmentDescription,
                ChatColor.YELLOW + "클릭하여 직업 선택"
            ));
            icon.setItemMeta(meta);
            inventory.setItem(MENU_SLOTS[index], icon);
        }
        ItemStack info = new ItemStack(Material.BOOK);
        ItemMeta infoMeta = info.getItemMeta();
        infoMeta.setDisplayName(ChatColor.AQUA + "직업 선택 안내");
        infoMeta.setLore(List.of(
            ChatColor.GRAY + "직업을 먼저 선택한 뒤 무기 3종 중 하나를 고릅니다.",
            ChatColor.GRAY + "시간이 끝나면 돌격병이 자동 선택됩니다."
        ));
        info.setItemMeta(infoMeta);
        inventory.setItem(22, info);
        return inventory;
    }

    public void clearAll() {
        cancelSelection(true);
        selectedRoles.clear();
    }
}
