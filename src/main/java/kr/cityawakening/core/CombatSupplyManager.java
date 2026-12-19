package kr.cityawakening.core;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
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

        if (bandageCount > 0) player.getInventory().addItem(createSupply(
            Material.PAPER, bandageCount, "응급 붕대", BANDAGE,
            List.of(
                ChatColor.GRAY + "우클릭: 체력 4 회복 (하트 2칸)",
                ChatColor.GRAY + "전투 중에만 사용할 수 있습니다."
            )));
        if (medkitCount > 0) player.getInventory().addItem(createSupply(
            Material.HONEY_BOTTLE, medkitCount, "구급 키트", MEDKIT,
            List.of(
                ChatColor.GRAY + "우클릭: 체력 8 회복 (하트 4칸)",
                ChatColor.GRAY + "응급 붕대보다 회복량이 큽니다."
            )));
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

    private ItemStack createSupply(Material material, int amount, String name,
                                   String type, List<String> lore) {
        ItemStack item = new ItemStack(material, amount);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ChatColor.WHITE + name);
        meta.setLore(lore);
        meta.getPersistentDataContainer().set(supplyKey, PersistentDataType.STRING, type);
        item.setItemMeta(meta);
        return item;
    }

    @EventHandler(ignoreCancelled = true)
    public void onHealingSupplyUse(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;
        ItemStack held = event.getItem();
        if (held == null || !held.hasItemMeta()) return;

        String type = held.getItemMeta().getPersistentDataContainer()
            .get(supplyKey, PersistentDataType.STRING);
        if (type == null) return;
        event.setCancelled(true);

        Player player = event.getPlayer();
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
            cooldownTicks = 20;
        } else if (MEDKIT.equals(type)) {
            amount = 8.0;
            cooldownTicks = 40;
        } else {
            return;
        }

        double missing = player.getMaxHealth() - player.getHealth();
        if (missing < 0.1) {
            player.sendMessage(ChatColor.YELLOW + "체력이 충분하여 회복 아이템을 사용하지 않았습니다.");
            return;
        }

        double restored = Math.min(missing, amount);
        player.setHealth(Math.min(player.getMaxHealth(), player.getHealth() + restored));
        player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION,
            BANDAGE.equals(type) ? 40 : 60, 0, false, true, true));
        consumeOne(player, held);
        player.setCooldown(held.getType(), cooldownTicks);
        player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.4f);
        player.sendMessage(ChatColor.GREEN + (BANDAGE.equals(type) ? "응급 붕대" : "구급 키트")
            + " 사용! 체력 " + Math.round(restored * 2.0) / 2.0 + " 회복");
    }

    private void consumeOne(Player player, ItemStack held) {
        int remaining = held.getAmount() - 1;
        player.getInventory().setItemInMainHand(remaining <= 0 ? null : held);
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
