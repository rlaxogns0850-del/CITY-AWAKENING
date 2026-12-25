package kr.cityawakening.core;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.block.Action;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

/** In-lobby match setup terminal: modes, round duration, supply frequency and start. */
public final class LobbySettingsMenu implements Listener {
    private static final String TITLE = ChatColor.DARK_AQUA + "CITY 경기 설정";
    private static final int TERMINAL_X=8, TERMINAL_Y=101, TERMINAL_Z=36;
    private final CityAwakeningPlugin plugin;

    public LobbySettingsMenu(CityAwakeningPlugin plugin) { this.plugin=plugin; }

    public void open(Player player) {
        Inventory inv=Bukkit.createInventory(null,27,TITLE);
        GameModeType mode=plugin.getMatchManager().getMode();
        inv.setItem(10,item(mode==GameModeType.SOLO?Material.NETHER_STAR:Material.IRON_SWORD,
            ChatColor.GOLD+"개인전",List.of(ChatColor.GRAY+"최후의 1인 생존",mode==GameModeType.SOLO?ChatColor.GREEN+"현재 선택됨":ChatColor.YELLOW+"클릭하여 선택")));
        inv.setItem(12,item(mode==GameModeType.TEAM?Material.BLUE_BANNER:Material.RED_BANNER,
            ChatColor.AQUA+"팀전",List.of(ChatColor.GRAY+"레드 vs 블루 팀 대전",mode==GameModeType.TEAM?ChatColor.GREEN+"현재 선택됨":ChatColor.YELLOW+"클릭하여 선택")));
        inv.setItem(14,item(mode==GameModeType.PVE?Material.WARDEN_SPAWN_EGG:Material.IRON_GOLEM_SPAWN_EGG,
            ChatColor.LIGHT_PURPLE+"협동 원정 (1~4명)",List.of(ChatColor.GRAY+"혼자 또는 최대 4명이 5개 웨이브와 최종 보스 도전",mode==GameModeType.PVE?ChatColor.GREEN+"현재 선택됨":ChatColor.YELLOW+"클릭하여 선택")));
        int duration=plugin.getConfig().getInt("match.duration-seconds",900);
        inv.setItem(16,item(Material.CLOCK,ChatColor.YELLOW+"경기 제한 시간: "+format(duration),
            List.of(ChatColor.GRAY+"개인전/팀전의 실제 경기 종료 시간",ChatColor.GRAY+"시간 종료 시 생존 인원과 팀 점수로 판정",ChatColor.YELLOW+"클릭하여 변경")));
        int interval=plugin.getConfig().getInt("match.supply-interval-seconds",120);
        inv.setItem(20,item(Material.CHEST,ChatColor.GOLD+"PvP 보급 간격: "+format(interval),
            List.of(ChatColor.GRAY+"개인전/팀전 보급 상자 생성 간격",ChatColor.YELLOW+"클릭하여 변경")));
        inv.setItem(22,item(Material.LIME_CONCRETE,ChatColor.GREEN+"이 설정으로 경기 시작",
            List.of(ChatColor.GRAY+"선택한 콘텐츠와 규칙을 적용합니다.",ChatColor.GRAY+"원정은 혼자서도 시작할 수 있습니다.")));
        inv.setItem(4,item(Material.BOOK,ChatColor.WHITE+"경기 설정 안내",
            List.of(ChatColor.GRAY+"개인전: 최소 2명",ChatColor.GRAY+"팀전: 최소 2명",ChatColor.GRAY+"협동 원정: 1~4명",
                ChatColor.GRAY+"PvP 제한 시간과 보급 간격을 설정합니다.",ChatColor.GRAY+"협동 원정은 5개 웨이브와 최종 보스로 진행됩니다.",ChatColor.GRAY+"웨이브 클리어마다 의료 보급을 받습니다.")));
        player.openInventory(inv);
    }

    @EventHandler
    public void onTerminal(PlayerInteractEvent e) {
        if(e.getHand()!=org.bukkit.inventory.EquipmentSlot.HAND || e.getAction()!=Action.RIGHT_CLICK_BLOCK) return;
        if(e.getClickedBlock()==null || !plugin.getLobbyManager().isLobbyWorld(e.getClickedBlock().getWorld())) return;
        var b=e.getClickedBlock();
        if(b.getX()!=TERMINAL_X||b.getY()!=TERMINAL_Y||b.getZ()!=TERMINAL_Z||b.getType()!=Material.BARREL) return;
        e.setCancelled(true);
        if(plugin.getMatchManager().getState()!=MatchState.LOBBY) {
            e.getPlayer().sendMessage(ChatColor.RED+"경기 진행 중에는 설정을 변경할 수 없습니다."); return;
        }
        open(e.getPlayer());
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if(!TITLE.equals(e.getView().getTitle())) return;
        e.setCancelled(true);
        if(!(e.getWhoClicked() instanceof Player player) || e.getRawSlot()<0 || e.getRawSlot()>=e.getView().getTopInventory().getSize()) return;
        if(plugin.getMatchManager().getState()!=MatchState.LOBBY) { player.closeInventory(); player.sendMessage(ChatColor.RED+"경기 중에는 설정을 변경할 수 없습니다."); return; }
        switch(e.getRawSlot()) {
            case 10 -> setMode(player,GameModeType.SOLO);
            case 12 -> setMode(player,GameModeType.TEAM);
            case 14 -> setMode(player,GameModeType.PVE);
            case 16 -> cycle(player,"match.duration-seconds",new int[]{300,600,900,1200,1800});
            case 20 -> cycle(player,"match.supply-interval-seconds",new int[]{60,120,180,300,600});
            case 22 -> {
                player.closeInventory();
                if(plugin.getMatchManager().startCountdown()) {
                    player.sendMessage(ChatColor.GREEN+"선택한 경기 설정으로 카운트다운을 시작합니다.");
                    player.playSound(player.getLocation(),org.bukkit.Sound.BLOCK_BEACON_ACTIVATE,0.8f,1.2f);
                } else {
                    int n=Bukkit.getOnlinePlayers().size();
                    player.sendMessage(ChatColor.RED+"현재 인원("+n+"명)으로 시작할 수 없습니다. 협동 원정은 1~4명, 개인전/팀전은 2~16명입니다.");
                }
                return;
            }
            default -> { return; }
        }
        open(player);
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if(TITLE.equals(e.getView().getTitle())) e.setCancelled(true);
    }

    private void setMode(Player p,GameModeType mode) {
        if(!plugin.getMatchManager().setMode(mode)) { p.sendMessage(ChatColor.RED+"경기 방식을 변경하지 못했습니다."); return; }
        p.sendMessage(ChatColor.GREEN+"콘텐츠 선택: "+label(mode));
    }
    private void cycle(Player p,String path,int[] values) {
        int current=plugin.getConfig().getInt(path,values[0]), next=values[0];
        for(int i=0;i<values.length;i++) if(values[i]==current) { next=values[(i+1)%values.length]; break; }
        plugin.getConfig().set(path,next); plugin.saveConfig();
        p.playSound(p.getLocation(),org.bukkit.Sound.UI_BUTTON_CLICK,0.7f,1.2f);
    }
    private String label(GameModeType m) { return switch(m) { case SOLO->"개인전"; case TEAM->"팀전"; case PVE->"협동 원정"; }; }
    private String format(int seconds) { return seconds%60==0?(seconds/60)+"분":seconds+"초"; }
    private ItemStack item(Material material,String name,List<String> lore) {
        ItemStack stack=new ItemStack(material); ItemMeta meta=stack.getItemMeta();
        meta.setDisplayName(name); meta.setLore(lore); stack.setItemMeta(meta); return stack;
    }
}
