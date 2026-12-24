package kr.cityawakening.core;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.NamespacedKey;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class AbilityManager implements Listener {
    private enum Skill { DASH, BLAST, HEAL, SHIELD, HASTE, FLAME, PULL, SMOKE, SCAN, LEAP }
    private record Ability(String id, String name, String weapon, Material icon, Skill skill, int signature, double power, double radius, double weaponDamageBonus, int cooldown) {}

    private static final String DRAFT_TITLE = ChatColor.DARK_AQUA + "CITY 능력 드래프트";
    private final CityAwakeningPlugin plugin;
    private final UniqueAbilityEngine uniqueAbilityEngine;
    private final NamespacedKey abilityKey;
    private final NamespacedKey ultimateKey;
    private final NamespacedKey testWeaponKey;
    private final NamespacedKey testDropKey;
    private final NamespacedKey testMandalaKey;
    private final NamespacedKey testMandalaDropKey;
    private final Map<UUID, List<Ability>> offers = new HashMap<>();
    private final Map<UUID, Ability> selected = new HashMap<>();
    private final Map<UUID, Map<String, Long>> cooldowns = new HashMap<>();
    private final Map<UUID, Long> ultimateCooldowns = new HashMap<>();
    private final List<Ability> abilities = new ArrayList<>();

    public AbilityManager(CityAwakeningPlugin plugin) {
        this.plugin = plugin;
        this.uniqueAbilityEngine = new UniqueAbilityEngine(plugin);
        this.abilityKey = new NamespacedKey(plugin, "city_ability");
        this.ultimateKey = new NamespacedKey(plugin, "city_ultimate");
        this.testWeaponKey = new NamespacedKey(plugin, "city_weapon_test");
        this.testDropKey = new NamespacedKey(plugin, "city_weapon_test_drop");
        this.testMandalaKey = new NamespacedKey(plugin, "city_mandala_test");
        this.testMandalaDropKey = new NamespacedKey(plugin, "city_mandala_test_drop");
        registerAbilities();
        Bukkit.getScheduler().runTaskTimer(plugin, this::applyPassives, 20L, 20L);
    }

    public int abilityCount() { return abilities.size(); }
    public int selectedCount() { return selected.size(); }


    public String selectedAbilityName(UUID playerId) {
        Ability ability = selected.get(playerId);
        return ability == null ? "선택 없음" : ability.name;
    }

    public long activeCooldownRemainingSeconds(UUID playerId) {
        Ability ability = selected.get(playerId);
        if (ability == null) return 0L;
        long readyAt = cooldowns.getOrDefault(playerId, Map.of()).getOrDefault(ability.id, 0L);
        return remainingSeconds(readyAt);
    }

    public long ultimateCooldownRemainingSeconds(UUID playerId) {
        return remainingSeconds(ultimateCooldowns.getOrDefault(playerId, 0L));
    }

    private long remainingSeconds(long readyAtMillis) {
        long remaining = readyAtMillis - System.currentTimeMillis();
        return remaining <= 0L ? 0L : (remaining + 999L) / 1000L;
    }

    private void registerAbilities() {
        String[][] rows = {
            {"aether","아이테르","성운의 창", "TRIDENT","DASH","12"},
            {"atlas","아틀라스","천축 건틀릿","IRON_AXE","SHIELD","18"},
            {"helios","헬리오스","태양광 검","GOLDEN_SWORD","FLAME","16"},
            {"selene","셀레네","월광 활","BOW","SCAN","14"},
            {"nyx","닉스","암야 단검","NETHERITE_SWORD","SMOKE","15"},
            {"zephyr","제피로스","질풍 쌍검","DIAMOND_SWORD","DASH","10"},
            {"gaia","가이아","대지 분쇄기","DIAMOND_AXE","BLAST","18"},
            {"poseidon","포세이돈","해일 삼지창","TRIDENT","PULL","17"},
            {"ares","아레스","전쟁 도끼","NETHERITE_AXE","BLAST","14"},
            {"athena","아테나","현자의 방패","SHIELD","SHIELD","20"},
            {"hermes","헤르메스","전령의 단검","GOLDEN_SWORD","DASH","9"},
            {"artemis","아르테미스","월식 장궁","CROSSBOW","SCAN","15"},
            {"hephaestus","헤파이스토스","용광로 망치","MACE","FLAME","20"},
            {"demeter","데메테르","생명의 낫","IRON_HOE","HEAL","20"},
            {"dionysus","디오니소스","환희의 지팡이","BLAZE_ROD","SMOKE","18"},
            {"hades","하데스","명계의 낫","NETHERITE_HOE","PULL","20"},
            {"persephone","페르세포네","회생의 꽃검","IRON_SWORD","HEAL","22"},
            {"thor","토르","천둥 망치","MACE","BLAST","16"},
            {"freya","프레이야","여신의 깃털","FEATHER","LEAP","14"},
            {"odin","오딘","현자의 창","TRIDENT","SCAN","18"},
            {"loki","로키","변화의 단검","GOLDEN_SWORD","SMOKE","13"},
            {"fenrir","펜리르","늑대 송곳니","IRON_SWORD","DASH","12"},
            {"jormungandr","요르문간드","세계뱀의 사슬","CHAIN","PULL","20"},
            {"valkyrie","발키리","선봉의 창","TRIDENT","LEAP","16"},
            {"ra","라","새벽의 홀","BLAZE_ROD","FLAME","18"},
            {"anubis","아누비스","심판의 낫","GOLDEN_HOE","SCAN","18"},
            {"isis","이시스","부활의 지팡이","AMETHYST_SHARD","HEAL","22"},
            {"horus","호루스","매의 발톱","IRON_SWORD","DASH","11"},
            {"set","세트","폭풍의 철퇴","IRON_AXE","BLAST","17"},
            {"osiris","오시리스","재생의 검","DIAMOND_SWORD","SHIELD","20"},
            {"amaterasu","아마테라스","천조의 칼날","GOLDEN_SWORD","FLAME","16"},
            {"susanoo","스사노오","폭풍검","DIAMOND_SWORD","PULL","17"},
            {"tsukuyomi","츠쿠요미","월영의 부채","PHANTOM_MEMBRANE","SMOKE","16"},
            {"izanagi","이자나기","창세의 창","TRIDENT","HEAL","22"},
            {"izanami","이자나미","황천의 낫","NETHERITE_HOE","BLAST","19"},
            {"indra","인드라","바즈라","LIGHTNING_ROD","BLAST","15"},
            {"agni","아그니","화염의 창","BLAZE_ROD","FLAME","14"},
            {"varuna","바루나","심해의 사슬","HEART_OF_THE_SEA","PULL","18"},
            {"vayu","바유","질풍의 활","BOW","HASTE","10"},
            {"kali","칼리","종말의 칼날","NETHERITE_SWORD","BLAST","20"},
            {"shiva","시바","윤회의 삼지창","TRIDENT","SHIELD","20"},
            {"ganesha","가네샤","수호의 방패","SHIELD","HEAL","20"},
            {"fenice","피닉스","불사조의 깃","FEATHER","LEAP","14"},
            {"griffin","그리핀","천공의 발톱","IRON_AXE","SCAN","15"},
            {"kraken","크라켄","심연의 촉수","FISHING_ROD","PULL","18"},
            {"chimera","키메라","삼중의 송곳니","GOLDEN_SWORD","FLAME","17"},
            {"cerberus","케르베로스","삼두의 파쇄기","IRON_AXE","BLAST","18"},
            {"pegasus","페가수스","비상의 창","TRIDENT","LEAP","12"},
            {"titan","티탄","거신의 주먹","IRON_BLOCK","SHIELD","22"},
            {"oracle","오라클","예지의 수정","AMETHYST_SHARD","SCAN","18"}
        };
        for (String[] row : rows) {
            if (!UniqueAbilityEngine.supportedIds().contains(row[0]))
                throw new IllegalStateException("Missing unique active/ultimate implementation for " + row[0]);
            Material icon = Material.matchMaterial(row[3]);
            if (icon == null) icon = Material.BLAZE_ROD;
            int index = abilities.size();
            double power = 1.0 + (index % 5) * 0.15;
            double radius = 4.0 + (index % 4) * 1.5;
            double weaponDamageBonus = 0.5 + (index % 6) * 0.25;
            abilities.add(new Ability(row[0], row[1], row[2], icon, Skill.valueOf(row[4]), index,
                power, radius, weaponDamageBonus, Integer.parseInt(row[5])));
        }
        if (abilities.size() != 50) throw new IllegalStateException("Expected 50 abilities, got " + abilities.size());
    }

    public void startDraft(Collection<Player> players, Runnable onComplete) {
        offers.clear();
        selected.clear();
        List<Player> pending = new ArrayList<>(players);
        for (Player player : pending) {
            List<Ability> choices = new ArrayList<>(abilities);
            Collections.shuffle(choices);
            choices = new ArrayList<>(choices.subList(0, 3));
            offers.put(player.getUniqueId(), choices);
            openDraft(player, choices);
        }
        if (pending.isEmpty()) { onComplete.run(); return; }
        final int[] seconds = {Math.max(10, plugin.getConfig().getInt("match.draft.seconds-per-pick", 20))};
        final org.bukkit.scheduler.BukkitTask[] task = new org.bukkit.scheduler.BukkitTask[1];
        task[0] = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            seconds[0]--;
            if (offers.isEmpty() || seconds[0] <= 0) {
                for (Player player : pending) {
                    if (!selected.containsKey(player.getUniqueId())) {
                        List<Ability> choices = offers.get(player.getUniqueId());
                        if (choices != null && !choices.isEmpty()) choose(player, choices.get(0));
                    }
                }
                task[0].cancel();
                onComplete.run();
            }
        }, 20L, 20L);
    }

    private void openDraft(Player player, List<Ability> choices) {
        Inventory inventory = Bukkit.createInventory(null, 9, DRAFT_TITLE);
        int[] slots = {2, 4, 6};
        for (int i = 0; i < choices.size(); i++) inventory.setItem(slots[i], createAbilityItem(choices.get(i), true));
        player.openInventory(inventory);
        player.sendMessage(ChatColor.AQUA + "능력 3개 중 하나를 선택하세요. 제한 시간이 지나면 첫 번째 능력이 자동 선택됩니다.");
    }

    @EventHandler
    public void onDraftClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!DRAFT_TITLE.equals(event.getView().getTitle())) return;
        event.setCancelled(true);
        List<Ability> choices = offers.get(player.getUniqueId());
        if (choices == null) return;
        int index = switch (event.getRawSlot()) { case 2 -> 0; case 4 -> 1; case 6 -> 2; default -> -1; };
        if (index < 0 || index >= choices.size()) return;
        choose(player, choices.get(index));
    }

    private void choose(Player player, Ability ability) {
        UUID playerId = player.getUniqueId();
        if (selected.containsKey(playerId)) return;
        offers.remove(playerId);
        if (!player.isOnline()) return;
        selected.put(playerId, ability);
        player.closeInventory();
        player.sendMessage(ChatColor.GREEN + "선택한 능력: " + ability.name + " / 무기: " + ability.weapon);
        player.sendMessage(ChatColor.LIGHT_PURPLE + "우클릭: 액티브 / 궁극기 아이템 우클릭: 궁극기 (90초 재사용 대기시간)");
        player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.2f);
    }

    public void giveLoadout(Player player) {
        Ability ability = selected.get(player.getUniqueId());
        if (ability == null) {
            player.sendMessage(ChatColor.RED + "선택된 능력이 없어 기본 무기만 지급됩니다.");
            return;
        }
        player.getInventory().addItem(createAbilityItem(ability, false));
        player.getInventory().addItem(createUltimateItem(ability));
    }

    /**
     * Gives the player all 50 custom-model weapon items for visual testing.
     * Repeated calls replace the previous test batch. Overflow is dropped next
     * to the player and tagged so it can also be cleaned up on the next call.
     */
    public void giveAllWeaponsForTesting(Player player) {
        removePreviousTestWeapons(player);

        List<ItemStack> testWeapons = new ArrayList<>(abilities.size());
        for (Ability ability : abilities) {
            ItemStack weapon = createAbilityItem(ability, false);
            ItemMeta meta = weapon.getItemMeta();
            meta.getPersistentDataContainer().set(testWeaponKey, PersistentDataType.BYTE, (byte) 1);
            weapon.setItemMeta(meta);
            testWeapons.add(weapon);
        }

        Map<Integer, ItemStack> overflow = player.getInventory().addItem(testWeapons.toArray(ItemStack[]::new));
        int droppedCount = 0;
        for (ItemStack itemStack : overflow.values()) {
            Item dropped = player.getWorld().dropItemNaturally(player.getLocation(), itemStack);
            dropped.getPersistentDataContainer().set(testDropKey, PersistentDataType.BYTE, (byte) 1);
            dropped.setPickupDelay(20);
            droppedCount += itemStack.getAmount();
        }

        player.updateInventory();
        player.sendMessage(ChatColor.GREEN + "CITY 무기 50종을 모두 소환했습니다. 인벤토리 지급: "
            + (testWeapons.size() - droppedCount) + "개 / 바닥 지급: " + droppedCount + "개");
        player.sendMessage(ChatColor.GRAY + "리소스팩을 켜면 1~50번 무기 모델을 확인할 수 있습니다. 다시 실행하면 이전 테스트 무기 묶음을 교체합니다.");
    }

    /**
     * Gives all 50 deity-specific ultimate mandala items for visual testing.
     * Repeated calls replace the previous batch; overflow is dropped and tagged safely.
     */
    public void giveAllMandalaItemsForTesting(Player player) {
        removePreviousTestMandalaItems(player);
        List<ItemStack> testItems = new ArrayList<>(abilities.size());
        for (Ability ability : abilities) {
            ItemStack item = createUltimateItem(ability);
            ItemMeta meta = item.getItemMeta();
            meta.getPersistentDataContainer().set(testMandalaKey, PersistentDataType.BYTE, (byte) 1);
            item.setItemMeta(meta);
            testItems.add(item);
        }

        Map<Integer, ItemStack> overflow = player.getInventory().addItem(testItems.toArray(ItemStack[]::new));
        int droppedCount = 0;
        for (ItemStack itemStack : overflow.values()) {
            Item dropped = player.getWorld().dropItemNaturally(player.getLocation(), itemStack);
            dropped.getPersistentDataContainer().set(testMandalaDropKey, PersistentDataType.BYTE, (byte) 1);
            dropped.setPickupDelay(20);
            droppedCount += itemStack.getAmount();
        }
        player.updateInventory();
        player.sendMessage(ChatColor.LIGHT_PURPLE + "궁극기 만다라 50종을 모두 소환했습니다. 인벤토리 지급: "
            + (testItems.size() - droppedCount) + "개 / 바닥 지급: " + droppedCount + "개");
        player.sendMessage(ChatColor.GRAY + "네더의 별 CMD 1001~1050을 확인하세요. 다시 실행하면 이전 테스트 묶음을 교체합니다.");
    }

    private void removePreviousTestMandalaItems(Player player) {
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            ItemStack existing = inventory.getItem(slot);
            if (existing == null || !existing.hasItemMeta()) continue;
            if (existing.getItemMeta().getPersistentDataContainer().has(testMandalaKey, PersistentDataType.BYTE)) {
                inventory.setItem(slot, null);
            }
        }
        ItemStack offhand = player.getInventory().getItemInOffHand();
        if (offhand.hasItemMeta()
            && offhand.getItemMeta().getPersistentDataContainer().has(testMandalaKey, PersistentDataType.BYTE)) {
            player.getInventory().setItemInOffHand(null);
        }
        for (var nearby : player.getNearbyEntities(8.0, 8.0, 8.0)) {
            if (nearby instanceof Item dropped
                && dropped.getPersistentDataContainer().has(testMandalaDropKey, PersistentDataType.BYTE)) {
                dropped.remove();
            }
        }
    }

    private void removePreviousTestWeapons(Player player) {
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            ItemStack existing = inventory.getItem(slot);
            if (existing == null || !existing.hasItemMeta()) continue;
            if (existing.getItemMeta().getPersistentDataContainer().has(testWeaponKey, PersistentDataType.BYTE)) {
                inventory.setItem(slot, null);
            }
        }
        ItemStack offhand = inventory.getItemInOffHand();
        if (offhand.hasItemMeta()
            && offhand.getItemMeta().getPersistentDataContainer().has(testWeaponKey, PersistentDataType.BYTE)) {
            inventory.setItemInOffHand(null);
        }
        for (var nearby : player.getNearbyEntities(8.0, 8.0, 8.0)) {
            if (nearby instanceof Item dropped
                && dropped.getPersistentDataContainer().has(testDropKey, PersistentDataType.BYTE)) {
                dropped.remove();
            }
        }
    }

    private ItemStack createAbilityItem(Ability ability, boolean draft) {
        ItemStack item = new ItemStack(Material.IRON_SWORD);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ChatColor.GOLD + ability.name + (draft ? ChatColor.YELLOW + " — 선택" : ChatColor.GRAY + " — " + ability.weapon));
        meta.setCustomModelData(abilities.indexOf(ability) + 1);
        meta.setLore(List.of(
            ChatColor.GRAY + "무기: " + ability.weapon,
            ChatColor.YELLOW + "액티브 (우클릭)",
            ChatColor.WHITE + UniqueAbilityEngine.activeDescription(ability.id),
            ChatColor.LIGHT_PURPLE + "궁극기 (별 아이템 우클릭)",
            ChatColor.WHITE + UniqueAbilityEngine.ultimateDescription(ability.id),
            ChatColor.GRAY + "근접 추가 피해: +" + String.format(Locale.US, "%.2f", ability.weaponDamageBonus),
            ChatColor.GRAY + "능력 위력: " + String.format(Locale.US, "%.2f", ability.power),
            ChatColor.GRAY + "재사용 대기시간: " + ability.cooldown + "초"));
        if (!draft) meta.getPersistentDataContainer().set(abilityKey, PersistentDataType.STRING, ability.id);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createUltimateItem(Ability ability) {
        ItemStack item = new ItemStack(Material.NETHER_STAR);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ChatColor.LIGHT_PURPLE + ability.name + " — 궁극기");
        // CustomModelData 1001..1050 selects the deity-specific mandala item model.
        meta.setCustomModelData(1001 + abilities.indexOf(ability));
        meta.setLore(List.of(
            ChatColor.LIGHT_PURPLE + "궁극기 효과",
            ChatColor.WHITE + UniqueAbilityEngine.ultimateDescription(ability.id),
            ChatColor.GRAY + "우클릭: 궁극기 발동",
            ChatColor.GRAY + "재사용 대기시간: 90초",
            ChatColor.DARK_PURPLE + "능력: " + ability.name));
        meta.getPersistentDataContainer().set(ultimateKey, PersistentDataType.STRING, ability.id);
        item.setItemMeta(meta);
        return item;
    }

    @EventHandler(ignoreCancelled = true)
    public void onWeaponHit(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) return;
        MatchManager match = plugin.getMatchManager();
        if (match == null || match.getState() != MatchState.ACTIVE || !match.isParticipant(player.getUniqueId())) return;
        ItemStack held = player.getInventory().getItemInMainHand();
        if (!held.hasItemMeta()) return;
        String id = held.getItemMeta().getPersistentDataContainer().get(abilityKey, PersistentDataType.STRING);
        Ability ability = selected.get(player.getUniqueId());
        if (id != null && ability != null && ability.id.equals(id))
            event.setDamage(event.getDamage() + ability.weaponDamageBonus);
    }

    @EventHandler
    public void onAbilityUse(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;
        ItemStack item = event.getItem();
        if (item == null || !item.hasItemMeta()) return;
        var data = item.getItemMeta().getPersistentDataContainer();
        String id = data.get(abilityKey, PersistentDataType.STRING);
        boolean ultimate = false;
        if (id == null) {
            id = data.get(ultimateKey, PersistentDataType.STRING);
            ultimate = id != null;
        }
        if (id == null) return;
        event.setCancelled(true);
        Player player = event.getPlayer();
        if (plugin.getMatchManager() == null || plugin.getMatchManager().getState() != MatchState.ACTIVE
            || !plugin.getMatchManager().isParticipant(player.getUniqueId())) return;
        if (plugin.getDownedManager().isDowned(player.getUniqueId())) {
            player.sendMessage(ChatColor.RED + "쓰러진 상태에서는 능력을 사용할 수 없습니다.");
            return;
        }
        Ability ability = selected.get(player.getUniqueId());
        if (ability == null || !ability.id.equals(id)) return;
        long now = System.currentTimeMillis();
        if (ultimate) {
            long ready = ultimateCooldowns.getOrDefault(player.getUniqueId(), 0L);
            if (ready > now) {
                player.sendMessage(ChatColor.RED + "궁극기 재사용 대기: " + Math.max(1, (ready - now + 999) / 1000) + "초");
                return;
            }
            activateUltimate(player, ability);
            ultimateCooldowns.put(player.getUniqueId(), now + 90_000L);
            return;
        }
        long ready = cooldowns.getOrDefault(player.getUniqueId(), Map.of()).getOrDefault(id, 0L);
        if (ready > now) {
            player.sendMessage(ChatColor.RED + "재사용 대기: " + Math.max(1, (ready - now + 999) / 1000) + "초");
            return;
        }
        activate(player, ability);
        player.sendMessage(ChatColor.GREEN + "능력 발동: " + ability.name);
        cooldowns.computeIfAbsent(player.getUniqueId(), k -> new HashMap<>()).put(id, now + ability.cooldown * 1000L);
    }

    private void activateUltimate(Player player, Ability ability) {
        var world = player.getWorld();
        playUltimateMandala(player, ability);
        switch (ability.skill) {
            case DASH -> {
                player.setVelocity(player.getLocation().getDirection().multiply(2.0 + ability.power).setY(0.6 + ability.power * 0.2));
                damageNearby(player, ability.radius, 3.0, ability.radius, 5.0 * ability.power);
            }
            case BLAST -> {
                world.spawnParticle(Particle.EXPLOSION, player.getLocation(), 5, 1.5, 0.5, 1.5, 0.1);
                world.playSound(player.getLocation(), Sound.ENTITY_GENERIC_EXPLODE, 1.5f, 0.8f);
                damageNearby(player, ability.radius + 5.0, 5.0, ability.radius + 5.0, 8.0 * ability.power);
            }
            case HEAL -> {
                player.setHealth(Math.min(player.getMaxHealth(), player.getHealth() + 8.0 * ability.power));
                player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 120 + ability.cooldown * 2, 1));
                if (plugin.getMatchManager().getMode() == GameModeType.TEAM) {
                    for (var entity : player.getNearbyEntities(ability.radius + 3, 5, ability.radius + 3)) {
                        if (entity instanceof Player ally && ally != player
                            && plugin.getTeamManager().isSameTeam(player.getUniqueId(), ally.getUniqueId())) {
                            ally.setHealth(Math.min(ally.getMaxHealth(), ally.getHealth() + 6.0));
                            ally.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 100, 0));
                        }
                    }
                }
            }
            case SHIELD -> {
                player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 160 + ability.cooldown * 2, 2));
                player.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 160 + ability.cooldown * 2, 2));
            }
            case HASTE, LEAP -> {
                player.setVelocity(player.getLocation().getDirection().multiply(1.4 + ability.power * 0.5).setY(1.2 + ability.power * 0.3));
                player.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 100, 0));
                player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 120 + ability.cooldown * 3, 1));
            }
            case FLAME -> {
                player.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 240, 0));
                for (var entity : player.getNearbyEntities(ability.radius + 2.0, 4, ability.radius + 2.0)) {
                    if (entity instanceof LivingEntity target && isEnemyTarget(player, target)) {
                        target.setFireTicks((int)(60 + ability.power * 60));
                        target.damage(4.0 * ability.power, player);
                    }
                }
                world.spawnParticle(Particle.FLAME, player.getLocation(), 100, 3, 1, 3, 0.08);
            }
            case PULL -> {
                for (var entity : player.getNearbyEntities(ability.radius + 6.0, 7, ability.radius + 6.0)) {
                    if (entity instanceof LivingEntity target && isEnemyTarget(player, target)) {
                        Vector pull = player.getLocation().toVector().subtract(target.getLocation().toVector())
                            .normalize().multiply(0.8 + ability.power * 0.5).setY(0.25 + ability.power * 0.1);
                        target.setVelocity(pull);
                        target.damage(3.0 * ability.power, player);
                    }
                }
                world.spawnParticle(Particle.PORTAL, player.getLocation(), 100, 4, 2, 4, 0.2);
            }
            case SMOKE -> {
                world.spawnParticle(Particle.CLOUD, player.getLocation(), 180, 4, 2, 4, 0.12);
                player.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 100 + ability.cooldown * 3, 0));
                for (var entity : player.getNearbyEntities(7, 4, 7)) {
                    if (entity instanceof Player enemy && isEnemyTarget(player, enemy))
                        enemy.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 60, 0));
                }
            }
            case SCAN -> revealEnemies(player, ability.radius + 18.0, 160L + ability.cooldown * 3L);
        }
        uniqueAbilityEngine.cast(player, ability.id, true);
        applySignatureEffects(player, ability, true);
        world.spawnParticle(Particle.TOTEM_OF_UNDYING, player.getLocation().add(0, 1, 0), 50, 1, 1, 1, 0.1);
        world.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 0.7f);
        player.sendMessage(ChatColor.LIGHT_PURPLE + "궁극기 발동: " + ability.name);
    }

    /**
     * Expands a deity-specific mandala on the ground before the ultimate effect.
     * The petal count and angular offset are stable per ability ID, so the 50
     * ultimate items have distinct visual signatures without changing combat balance.
     */
    private void playUltimateMandala(Player player, Ability ability) {
        final int index = Math.max(0, abilities.indexOf(ability));
        final int petals = 6 + (index % 7);
        final double offset = (index % 11) * Math.PI / 44.0;
        final org.bukkit.Location origin = player.getLocation().clone();
        final org.bukkit.scheduler.BukkitTask[] task = new org.bukkit.scheduler.BukkitTask[1];
        final int[] frame = {0};
        task[0] = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!player.isOnline() || frame[0] >= 14) {
                task[0].cancel();
                return;
            }
            double progress = (frame[0] + 1) / 14.0;
            double radius = 0.65 + progress * 3.4;
            double y = 0.12 + (frame[0] % 3) * 0.025;
            for (int ring = 0; ring < 3; ring++) {
                double ringRadius = radius * (0.42 + ring * 0.29);
                int points = 12 + ring * 6;
                for (int point = 0; point < points; point++) {
                    double angle = (Math.PI * 2.0 * point / points)
                        + offset + (frame[0] * (ring % 2 == 0 ? 0.035 : -0.025));
                    double x = Math.cos(angle) * ringRadius;
                    double z = Math.sin(angle) * ringRadius;
                    origin.getWorld().spawnParticle(
                        ring == 1 ? Particle.ENCHANT : Particle.END_ROD,
                        origin.clone().add(x, y, z), 1, 0, 0, 0, 0);
                }
            }
            for (int ray = 0; ray < petals; ray++) {
                double angle = Math.PI * 2.0 * ray / petals + offset;
                double r = radius * (0.78 + 0.12 * Math.sin(frame[0] * 0.25 + ray));
                origin.getWorld().spawnParticle(Particle.END_ROD,
                    origin.clone().add(Math.cos(angle) * r, y + 0.08, Math.sin(angle) * r),
                    1, 0, 0, 0, 0);
            }

            // A restrained vertical pillar rises from the mandala center.
            // Eight paired particle points per frame keep the effect bounded
            // even when all 16 players trigger their ultimates together.
            for (int level = 0; level < 8; level++) {
                double beamY = 0.35 + level * 0.62 + progress * 0.35;
                org.bukkit.Location beamPoint = origin.clone().add(0, beamY, 0);
                origin.getWorld().spawnParticle(Particle.END_ROD, beamPoint, 1, 0, 0, 0, 0);
                origin.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME,
                    beamPoint, 1, 0.025, 0.025, 0.025, 0);
            }
            frame[0]++;
        }, 0L, 2L);
        player.getWorld().playSound(origin, Sound.BLOCK_BEACON_POWER_SELECT, 0.8f, 1.35f);
    }

    private boolean isEnemyTarget(Player source, LivingEntity target) {
        if (target.equals(source)) return false;
        MatchManager match = plugin.getMatchManager();
        if (target instanceof Player player) {
            if (match == null || !match.isParticipant(player.getUniqueId())) return false;
            if (match.getMode() == GameModeType.TEAM
                && plugin.getTeamManager().isSameTeam(source.getUniqueId(), player.getUniqueId())) return false;
        }
        return true;
    }

    private void damageNearby(Player source, double x, double y, double z, double damage) {
        for (var entity : source.getNearbyEntities(x, y, z))
            if (entity instanceof LivingEntity target && isEnemyTarget(source, target))
                target.damage(damage, source);
    }

    private void revealEnemies(Player scanner, double radius, long durationTicks) {
        uniqueAbilityEngine.reveal(scanner, radius, durationTicks);
    }

    private void activate(Player player, Ability ability) {
        switch (ability.skill) {
            case DASH -> player.setVelocity(player.getLocation().getDirection().multiply(1.15 + ability.power * 0.45).setY(0.3 + ability.power * 0.15));
            case BLAST -> {
                player.getWorld().spawnParticle(Particle.EXPLOSION, player.getLocation(), 1);
                for (var entity : player.getNearbyEntities(ability.radius, 3, ability.radius))
                    if (entity instanceof LivingEntity target && isEnemyTarget(player, target)) target.damage(3.0 + ability.power * 2.0, player);
            }
            case HEAL -> {
                player.setHealth(Math.min(player.getMaxHealth(), player.getHealth() + 4.0 + ability.power * 2.0));
                player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 100, 1));
            }
            case SHIELD -> player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 80 + ability.cooldown * 3, 1));
            case HASTE -> player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 80 + ability.cooldown * 3, 1));
            case FLAME -> {
                player.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 160, 0));
                for (var entity : player.getNearbyEntities(ability.radius, 3, ability.radius))
                    if (entity instanceof LivingEntity target && isEnemyTarget(player, target)) target.setFireTicks((int)(40 + ability.power * 40));
            }
            case PULL -> {
                for (var entity : player.getNearbyEntities(8, 5, 8))
                    if (entity instanceof LivingEntity target && isEnemyTarget(player, target)) {
                        Vector pull = player.getLocation().toVector().subtract(target.getLocation().toVector()).normalize().multiply(0.4 + ability.power * 0.35);
                        target.setVelocity(pull);
                    }
            }
            case SMOKE -> {
                player.getWorld().spawnParticle(Particle.CLOUD, player.getLocation(), 80, 2, 1, 2, 0.08);
                player.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 40 + ability.cooldown * 2, 0));
            }
            case SCAN -> {
                player.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, 200, 0));
                revealEnemies(player, ability.radius + 10.0, 60L + ability.cooldown * 3L);
            }
            case LEAP -> player.setVelocity(player.getLocation().getDirection().multiply(0.9 + ability.power * 0.4).setY(0.9 + ability.power * 0.25));
        }
        uniqueAbilityEngine.cast(player, ability.id, false);
        applySignatureEffects(player, ability, false);
        player.getWorld().spawnParticle(Particle.END_ROD, player.getLocation().add(0, 1, 0), 24, 0.5, 0.5, 0.5, 0.04);
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, 0.8f, 1.5f);
    }


    /**
     * Each roster entry has a stable signature index. Its archetype and one of
     * five signature modifiers alter buffs or enemy control on both cast types.
     */
    private void applySignatureEffects(Player player, Ability ability, boolean ultimate) {
        int style = Math.floorMod(ability.signature, 5);
        int duration = ultimate ? 180 : 80;
        int amplifier = ultimate ? 1 : 0;
        switch (ability.skill) {
            case DASH -> {
                PotionEffectType[] effects = {PotionEffectType.STRENGTH, PotionEffectType.ABSORPTION,
                    PotionEffectType.JUMP_BOOST, PotionEffectType.SLOW_FALLING, PotionEffectType.REGENERATION};
                player.addPotionEffect(new PotionEffect(effects[style], duration, amplifier));
            }
            case BLAST -> {
                PotionEffectType[] effects = {PotionEffectType.SLOWNESS, PotionEffectType.WEAKNESS,
                    PotionEffectType.GLOWING, PotionEffectType.BLINDNESS, PotionEffectType.LEVITATION};
                debuffNearbyEnemies(player, effects[style], ultimate ? 100 : 50, 0, ability.radius + 2.0);
            }
            case HEAL -> {
                switch (style) {
                    case 0 -> {
                        player.setFireTicks(0);
                        player.removePotionEffect(PotionEffectType.POISON);
                        player.removePotionEffect(PotionEffectType.WITHER);
                        player.removePotionEffect(PotionEffectType.SLOWNESS);
                    }
                    case 1 -> player.setFoodLevel(Math.min(20, player.getFoodLevel() + (ultimate ? 8 : 4)));
                    case 2 -> player.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, duration, amplifier));
                    case 3 -> player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, duration, 0));
                    default -> player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, duration, 0));
                }
            }
            case SHIELD -> {
                PotionEffectType[] effects = {PotionEffectType.ABSORPTION, PotionEffectType.REGENERATION,
                    PotionEffectType.SPEED, PotionEffectType.FIRE_RESISTANCE, PotionEffectType.STRENGTH};
                player.addPotionEffect(new PotionEffect(effects[style], duration, amplifier));
            }
            case HASTE -> {
                PotionEffectType[] effects = {PotionEffectType.STRENGTH, PotionEffectType.JUMP_BOOST,
                    PotionEffectType.SLOW_FALLING, PotionEffectType.RESISTANCE, PotionEffectType.REGENERATION};
                player.addPotionEffect(new PotionEffect(effects[style], duration, amplifier));
            }
            case FLAME -> {
                PotionEffectType[] effects = {PotionEffectType.SLOWNESS, PotionEffectType.WEAKNESS,
                    PotionEffectType.POISON, PotionEffectType.GLOWING, PotionEffectType.BLINDNESS};
                debuffNearbyEnemies(player, effects[style], ultimate ? 100 : 50, 0, ability.radius + 2.0);
            }
            case PULL -> {
                PotionEffectType[] effects = {PotionEffectType.SLOWNESS, PotionEffectType.WEAKNESS,
                    PotionEffectType.POISON, PotionEffectType.BLINDNESS, PotionEffectType.GLOWING};
                debuffNearbyEnemies(player, effects[style], ultimate ? 100 : 50, 0, ability.radius + 4.0);
            }
            case SMOKE -> {
                PotionEffectType[] effects = {PotionEffectType.SPEED, PotionEffectType.RESISTANCE,
                    PotionEffectType.JUMP_BOOST, PotionEffectType.NIGHT_VISION, PotionEffectType.ABSORPTION};
                player.addPotionEffect(new PotionEffect(effects[style], duration, amplifier));
            }
            case SCAN -> {
                PotionEffectType[] effects = {PotionEffectType.SLOWNESS, PotionEffectType.WEAKNESS,
                    PotionEffectType.GLOWING, PotionEffectType.BLINDNESS, PotionEffectType.POISON};
                debuffNearbyEnemies(player, effects[style], ultimate ? 100 : 50, 0, ability.radius + 8.0);
            }
            case LEAP -> {
                PotionEffectType[] effects = {PotionEffectType.SLOW_FALLING, PotionEffectType.SPEED,
                    PotionEffectType.JUMP_BOOST, PotionEffectType.ABSORPTION, PotionEffectType.RESISTANCE};
                player.addPotionEffect(new PotionEffect(effects[style], duration, amplifier));
            }
        }
    }

    private void debuffNearbyEnemies(Player source, PotionEffectType effect, int duration,
                                     int amplifier, double radius) {
        MatchManager match = plugin.getMatchManager();
        if (match == null) return;
        for (var entity : source.getNearbyEntities(radius, Math.max(4.0, radius / 2.0), radius)) {
            if (!(entity instanceof Player target) || target.equals(source)) continue;
            if (!match.isParticipant(target.getUniqueId())) continue;
            if (match.getMode() == GameModeType.TEAM
                && plugin.getTeamManager().isSameTeam(source.getUniqueId(), target.getUniqueId())) continue;
            target.addPotionEffect(new PotionEffect(effect, duration, amplifier));
        }
    }

    private void applyPassives() {
        if (plugin.getMatchManager() == null || plugin.getMatchManager().getState() != MatchState.ACTIVE) return;
        for (Map.Entry<UUID, Ability> entry : selected.entrySet()) {
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player == null || !player.isOnline()
                || plugin.getDownedManager().isDowned(player.getUniqueId())) continue;
            uniqueAbilityEngine.tickPassive(player, entry.getValue().id);
        }
    }

    private void removeAbilityItems(Player player) {
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            ItemStack item = inventory.getItem(slot);
            if (item == null || !item.hasItemMeta()) continue;
            var data = item.getItemMeta().getPersistentDataContainer();
            if (data.has(abilityKey, PersistentDataType.STRING) || data.has(ultimateKey, PersistentDataType.STRING))
                inventory.setItem(slot, null);
        }
    }

    public void clearPlayer(UUID id) {
        offers.remove(id);
        selected.remove(id);
        cooldowns.remove(id);
        ultimateCooldowns.remove(id);
        uniqueAbilityEngine.clearPlayer(id);
        Player player = Bukkit.getPlayer(id);
        if (player != null) removeAbilityItems(player);
    }

    public void clearAll() {
        uniqueAbilityEngine.clearAll();
        for (Player player : Bukkit.getOnlinePlayers()) removeAbilityItems(player);
        offers.clear();
        selected.clear();
        cooldowns.clear();
        ultimateCooldowns.clear();
    }
}
