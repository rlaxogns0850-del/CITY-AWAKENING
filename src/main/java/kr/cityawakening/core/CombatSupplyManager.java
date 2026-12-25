package kr.cityawakening.core;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.List;

/** Starter healing supplies and food used during an active match. */
public final class CombatSupplyManager implements Listener {
    private static final String BANDAGE = "bandage";
    private static final String MEDKIT = "medkit";
    private static final String INJECTOR = "injector";

    private final CityAwakeningPlugin plugin;
    private final NamespacedKey supplyKey;
    private final NamespacedKey rationKey;

    public CombatSupplyManager(CityAwakeningPlugin plugin) {
        this.plugin = plugin;
        this.supplyKey = new NamespacedKey(plugin, "city_combat_supply");
        this.rationKey = new NamespacedKey(plugin, "city_field_ration");
    }

    public void giveStarterKit(Player player) {
        PlayerClassManager.Role role = plugin.getPlayerClassManager().getRole(player.getUniqueId());
        int bandageCount = Math.max(0, plugin.getConfig().getInt("match.starter-kit.bandages", 3))
            + role.extraBandages;
        int medkitCount = Math.max(0, plugin.getConfig().getInt("match.starter-kit.medkits", 1))
            + role.extraMedkits;
        int rationCount = Math.max(0, plugin.getConfig().getInt("match.starter-kit.rations", 3));
        int injectorCount = Math.max(0, plugin.getConfig().getInt("match.starter-kit.injectors", 1));

        if (bandageCount > 0) player.getInventory().addItem(createLootSupply(BANDAGE, bandageCount));
        if (medkitCount > 0) player.getInventory().addItem(createLootSupply(MEDKIT, medkitCount));
        if (injectorCount > 0) player.getInventory().addItem(createLootSupply(INJECTOR, injectorCount));
        if (rationCount > 0) {
            ItemStack ration = new ItemStack(Material.COOKED_BEEF, rationCount);
            ItemMeta meta = ration.getItemMeta();
            meta.setDisplayName(ChatColor.GOLD + "전투 식량");
            meta.setLore(List.of(
                ChatColor.GRAY + "우클릭하여 먹으면 허기와 포만감을 회복합니다.",
                ChatColor.GRAY + "경기 시작 시 지급되는 기본 식량입니다."
            ));
            meta.getPersistentDataContainer().set(rationKey, PersistentDataType.BYTE, (byte) 1);
            ration.setItemMeta(meta);
            player.getInventory().addItem(ration);
        }
        player.updateInventory();
        player.sendMessage(ChatColor.GREEN + "초반 보급품 지급: 붕대 " + bandageCount
            + "개 / 구급 키트 " + medkitCount + "개 / 전투 식량 " + rationCount + "개");
    }

    /** Creates a tagged, skinned medical item for starter kits and supply crates. */
    public ItemStack createLootSupply(String type, int amount) {
        return switch (type) {
            case BANDAGE -> createSupply(Material.PAPER, amount, "응급 붕대", BANDAGE, 501,
                List.of(ChatColor.GRAY + "우클릭 즉시 체력 4 회복 (하트 2칸)",
                    ChatColor.GRAY + "짧은 재사용 대기시간", ChatColor.DARK_GRAY + "응급 처치"));
            case MEDKIT -> createSupply(Material.HONEY_BOTTLE, amount, "전술 구급 키트", MEDKIT, 502,
                List.of(ChatColor.GRAY + "우클릭 즉시 체력 8 회복 (하트 4칸)",
                    ChatColor.GRAY + "회복 효과가 가장 큽니다.", ChatColor.DARK_GRAY + "의료 보급"));
            case INJECTOR -> createSupply(Material.GLASS_BOTTLE, amount, "아드레날린 주사기", INJECTOR, 503,
                List.of(ChatColor.GRAY + "우클릭 즉시 체력 6 회복",
                    ChatColor.GRAY + "짧은 시간 이동 속도 증가", ChatColor.DARK_GRAY + "긴급 전투 보조"));
            default -> throw new IllegalArgumentException("Unknown combat supply type: " + type);
        };
    }

    private ItemStack createSupply(Material material, int amount, String name,
                                   String type, int modelData, List<String> lore) {
        ItemStack item = new ItemStack(material, amount);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ChatColor.WHITE + name);
        meta.setLore(lore);
        meta.setCustomModelData(modelData);
        meta.getPersistentDataContainer().set(supplyKey, PersistentDataType.STRING, type);
        item.setItemMeta(meta);
        return item;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void onHealingSupplyUse(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;
        Player player = event.getPlayer();
        EquipmentSlot hand = event.getHand() == EquipmentSlot.OFF_HAND
            ? EquipmentSlot.OFF_HAND : EquipmentSlot.HAND;
        ItemStack held = hand == EquipmentSlot.OFF_HAND
            ? player.getInventory().getItemInOffHand()
            : player.getInventory().getItemInMainHand();
        if (held == null || !held.hasItemMeta()) return;

        String type = held.getItemMeta().getPersistentDataContainer()
            .get(supplyKey, PersistentDataType.STRING);
        if (type == null) return;
        // Handle tagged supplies even if WorldGuard/another listener cancelled the generic interaction.
        event.setCancelled(true);
        event.setUseInteractedBlock(Event.Result.DENY);
        event.setUseItemInHand(Event.Result.DENY);
        if (plugin.getMatchManager() == null
            || plugin.getMatchManager().getState() != MatchState.ACTIVE
            || !plugin.getMatchManager().isParticipant(player.getUniqueId())) {
            player.sendMessage(ChatColor.RED + "회복 보급품은 경기 중에만 사용할 수 있습니다.");
            return;
        }
        if (plugin.getDownedManager().isDowned(player.getUniqueId())) {
            player.sendMessage(ChatColor.RED + "다운 상태에서는 회복 보급품을 사용할 수 없습니다.");
            return;
        }
        if (player.hasCooldown(held.getType())) {
            player.sendMessage(ChatColor.YELLOW + "회복 아이템을 잠시 기다린 뒤 다시 사용하세요.");
            return;
        }

        double amount;
        int cooldownTicks;
        if (BANDAGE.equals(type)) {
            amount = 4.0;
            cooldownTicks = 12;
        } else if (MEDKIT.equals(type)) {
            amount = 8.0;
            cooldownTicks = 24;
        } else if (INJECTOR.equals(type)) {
            amount = 6.0;
            cooldownTicks = 40;
        } else {
            return;
        }

        double missing = player.getMaxHealth() - player.getHealth();
        if (missing < 0.1) {
            player.sendMessage(ChatColor.YELLOW + "체력이 충분하여 회복 아이템을 사용하지 않았습니다.");
            return;
        }

        // setHealth is intentionally immediate: the hearts refill on the same right-click.
        double restored = Math.min(missing, amount);
        player.setHealth(Math.min(player.getMaxHealth(), player.getHealth() + restored));
        if (MEDKIT.equals(type)) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 30, 0, false, true, true));
        } else if (INJECTOR.equals(type)) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 50, 0, false, true, true));
        }
        consumeOne(player, hand, held);
        player.setCooldown(held.getType(), cooldownTicks);
        org.bukkit.Location effect = player.getLocation().add(0.0, 1.0, 0.0);
        player.getWorld().spawnParticle(org.bukkit.Particle.HEART, effect, 8, 0.35, 0.45, 0.35, 0.02);
        player.getWorld().spawnParticle(org.bukkit.Particle.HAPPY_VILLAGER, effect, 5, 0.25, 0.35, 0.25, 0.01);
        player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_PLAYER_LEVELUP, 0.55f, 1.55f);
        String label = BANDAGE.equals(type) ? "응급 붕대" : (MEDKIT.equals(type) ? "전술 구급 키트" : "아드레날린 주사기");
        player.sendMessage(ChatColor.GREEN + label + " 사용! 즉시 체력 "
            + Math.round(restored * 2.0) / 2.0 + " 회복");
    }

    private void consumeOne(Player player, EquipmentSlot hand, ItemStack held) {
        int remaining = held.getAmount() - 1;
        ItemStack updated;
        if (remaining <= 0) {
            updated = null;
        } else {
            held.setAmount(remaining);
            updated = held;
        }
        if (hand == EquipmentSlot.OFF_HAND) player.getInventory().setItemInOffHand(updated);
        else player.getInventory().setItemInMainHand(updated);
        player.updateInventory();
    }

    @EventHandler(ignoreCancelled = true)
    public void onRationConsumed(PlayerItemConsumeEvent event) {
        ItemStack item = event.getItem();
        if (!item.hasItemMeta()) return;
        if (!item.getItemMeta().getPersistentDataContainer().has(rationKey, PersistentDataType.BYTE)) return;
        event.getPlayer().sendMessage(ChatColor.GOLD + "전투 식량을 먹었습니다. 허기와 포만감이 회복됩니다.");
    }
}
