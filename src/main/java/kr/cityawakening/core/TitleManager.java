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
    private record Title(String name,ChatColor color,String description) {}
    private static final Map<String,Title> TITLES=Map.of(
        "pioneer",new Title("새벽의 개척자",ChatColor.AQUA,"CITY: AWAKENING에 처음 발을 디딘 자"),
        "cloudbreaker",new Title("구름을 가른 자",ChatColor.LIGHT_PURPLE,"비밀 점프맵을 완주한 자")
    );
    private final CityAwakeningPlugin plugin;
    private final NamespacedKey menuKey;
    private final File file;
    private YamlConfiguration data;

    public TitleManager(CityAwakeningPlugin plugin) {
        this.plugin=plugin; menuKey=new NamespacedKey(plugin,"title_menu");
        file=new File(plugin.getDataFolder(),"titles.yml"); load();
    }
    private void load() {
        if(!plugin.getDataFolder().exists()) plugin.getDataFolder().mkdirs();
        data=YamlConfiguration.loadConfiguration(file);
    }
    private String base(UUID id) { return "players."+id; }
    private void ensure(UUID id) {
        if(data.contains(base(id)+".unlocked")) return;
        data.set(base(id)+".unlocked",List.of("pioneer"));
        data.set(base(id)+".selected","pioneer"); save();
    }
    public boolean unlock(Player player,String id) {
        if(!TITLES.containsKey(id)) return false;
        ensure(player.getUniqueId());
        String path=base(player.getUniqueId())+".unlocked";
        Set<String> owned=new LinkedHashSet<>(data.getStringList(path));
        if(!owned.add(id)) return false;
        data.set(path,new ArrayList<>(owned)); save();
        Title title=TITLES.get(id);
        player.sendMessage(ChatColor.GOLD+"새 칭호 획득: "+title.color()+title.name());
        player.playSound(player.getLocation(),Sound.UI_TOAST_CHALLENGE_COMPLETE,0.8f,1.25f);
        return true;
    }
    public void apply(Player player) {
        ensure(player.getUniqueId());
        String id=data.getString(base(player.getUniqueId())+".selected","pioneer");
        Title title=TITLES.get(id);
        String name=title==null?player.getName():
            ChatColor.DARK_GRAY+"["+title.color()+title.name()+ChatColor.DARK_GRAY+"] "+ChatColor.RESET+player.getName();
        player.setDisplayName(name); player.setPlayerListName(name);
    }
    public void giveMenuItem(Player player) {
        for(ItemStack item:player.getInventory().getContents()) if(isMenu(item)) return;
        ItemStack item=new ItemStack(Material.NAME_TAG);
        ItemMeta meta=item.getItemMeta();
        meta.setDisplayName(ChatColor.AQUA+"칭호 보관함");
        meta.setLore(List.of(ChatColor.GRAY+"우클릭하여 획득한 칭호를 확인합니다.",ChatColor.DARK_GRAY+"CITY: AWAKENING"));
        meta.getPersistentDataContainer().set(menuKey,PersistentDataType.BYTE,(byte)1);
        item.setItemMeta(meta); player.getInventory().addItem(item);
    }
    private boolean isMenu(ItemStack item) {
        if(item==null||item.getType()!=Material.NAME_TAG||!item.hasItemMeta()) return false;
        Byte value=item.getItemMeta().getPersistentDataContainer().get(menuKey,PersistentDataType.BYTE);
        return value!=null&&value==(byte)1;
    }
    public void openMenu(Player player) {
        ensure(player.getUniqueId());
        TitleHolder holder=new TitleHolder();
        Inventory inv=Bukkit.createInventory(holder,27,ChatColor.DARK_AQUA+"칭호 보관함");
        holder.inventory=inv;
        ItemStack pane=new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta pm=pane.getItemMeta(); pm.setDisplayName(" "); pane.setItemMeta(pm);
        for(int i=0;i<27;i++) inv.setItem(i,pane);
        Set<String> owned=new LinkedHashSet<>(data.getStringList(base(player.getUniqueId())+".unlocked"));
        String selected=data.getString(base(player.getUniqueId())+".selected","pioneer");
        addTitle(inv,holder,11,"pioneer",owned,selected);
        addTitle(inv,holder,15,"cloudbreaker",owned,selected);
        ItemStack clear=new ItemStack(Material.BARRIER);
        ItemMeta cm=clear.getItemMeta(); cm.setDisplayName(ChatColor.RED+"칭호 표시 해제");
        cm.setLore(List.of(ChatColor.GRAY+"이름 앞의 칭호를 숨깁니다.")); clear.setItemMeta(cm);
        inv.setItem(22,clear); holder.actions.put(22,"");
        player.openInventory(inv); player.playSound(player.getLocation(),Sound.UI_BUTTON_CLICK,0.6f,1.2f);
    }
    private void addTitle(Inventory inv,TitleHolder holder,int slot,String id,Set<String> owned,String selected) {
        Title title=TITLES.get(id); boolean unlocked=owned.contains(id);
        ItemStack item=new ItemStack(!unlocked?Material.BARRIER:id.equals("cloudbreaker")?Material.NETHER_STAR:Material.NAME_TAG);
        ItemMeta meta=item.getItemMeta();
        meta.setDisplayName(unlocked?title.color()+title.name():ChatColor.DARK_GRAY+"???");
        List<String> lore=new ArrayList<>();
        lore.add(unlocked?ChatColor.GRAY+title.description():ChatColor.GRAY+"숨겨진 칭호");
        lore.add(unlocked?ChatColor.GRAY+(id.equals(selected)?"현재 장착 중":"클릭하여 장착"):
            ChatColor.DARK_GRAY+"점프맵의 비밀 이스터에그를 찾아보세요.");
        meta.setLore(lore); item.setItemMeta(meta); inv.setItem(slot,item); holder.actions.put(slot,id);
    }
    private void save() {
        try { data.save(file); }
        catch(IOException ex) { plugin.getLogger().severe("Could not save titles.yml: "+ex.getMessage()); }
    }

    @EventHandler public void onJoin(PlayerJoinEvent event) {
        Player player=event.getPlayer(); ensure(player.getUniqueId());
        Bukkit.getScheduler().runTask(plugin,()->{
            if(!player.isOnline()) return;
            apply(player);
            MatchManager match=plugin.getMatchManager();
            if(match==null||match.getState()==MatchState.LOBBY||match.getState()==MatchState.COUNTDOWN)
                giveMenuItem(player);
        });
    }
    @EventHandler(ignoreCancelled=true)
    public void onInteract(PlayerInteractEvent event) {
        if(event.getAction()!=Action.RIGHT_CLICK_AIR&&event.getAction()!=Action.RIGHT_CLICK_BLOCK) return;
        if(!isMenu(event.getItem())) return;
        event.setCancelled(true); openMenu(event.getPlayer());
    }
    @EventHandler(ignoreCancelled=true)
    public void onClick(InventoryClickEvent event) {
        if(!(event.getView().getTopInventory().getHolder() instanceof TitleHolder holder)) return;
        event.setCancelled(true);
        if(!(event.getWhoClicked() instanceof Player player)) return;
        String id=holder.actions.get(event.getRawSlot());
        if(id==null) return;
        ensure(player.getUniqueId());
        String path=base(player.getUniqueId());
        if(id.isEmpty()) {
            data.set(path+".selected",""); save(); apply(player); player.closeInventory();
            player.sendMessage(ChatColor.YELLOW+"칭호 표시를 해제했습니다."); return;
        }
        if(!data.getStringList(path+".unlocked").contains(id)) {
            player.sendMessage(ChatColor.RED+"아직 획득하지 않은 칭호입니다."); return;
        }
        data.set(path+".selected",id); save(); apply(player); player.closeInventory();
        player.sendMessage(ChatColor.GREEN+"칭호를 장착했습니다: "+TITLES.get(id).color()+TITLES.get(id).name());
        player.playSound(player.getLocation(),Sound.UI_TOAST_IN,0.7f,1.3f);
    }
    @EventHandler(ignoreCancelled=true)
    public void onDrag(InventoryDragEvent event) {
        if(event.getView().getTopInventory().getHolder() instanceof TitleHolder
            &&event.getRawSlots().stream().anyMatch(s->s<event.getView().getTopInventory().getSize())) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled=true)
    public void onDrop(PlayerDropItemEvent event) { if(isMenu(event.getItemDrop().getItemStack())) event.setCancelled(true); }

    private static final class TitleHolder implements InventoryHolder {
        private Inventory inventory; private final Map<Integer,String> actions=new HashMap<>();
        @Override public Inventory getInventory() { return inventory; }
    }
}
