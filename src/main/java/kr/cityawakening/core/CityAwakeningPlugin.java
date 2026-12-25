package kr.cityawakening.core;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
public final class CityAwakeningPlugin extends JavaPlugin {
    private MatchManager matchManager;
    private TeamManager teamManager;
    private CityMapBuilder cityMapBuilder;
    private AbilityManager abilityManager;
    private AbilityProgressionManager progressionManager;
    private PveExpeditionManager pveExpeditionManager;
    private DownedManager downedManager;
    private SupplyDropManager supplyDropManager;
    private MatchStatsManager matchStatsManager;
    private PlayerClassManager playerClassManager;
    private CombatSupplyManager combatSupplyManager;
    private LobbyManager lobbyManager;
    private LobbySettingsMenu lobbySettingsMenu;
    private ParkourManager parkourManager;
    private TitleManager titleManager;
    @Override
    public void onEnable() {
        saveDefaultConfig();
        GameModeType initialMode=parseMode(getConfig().getString("match.default-mode","SOLO"));
        teamManager=new TeamManager();
        progressionManager=new AbilityProgressionManager(this);
        pveExpeditionManager=new PveExpeditionManager(this);
        cityMapBuilder=new CityMapBuilder(this);
        abilityManager=new AbilityManager(this);
        downedManager=new DownedManager(this);
        supplyDropManager=new SupplyDropManager(this);
        matchStatsManager=new MatchStatsManager(this);
        playerClassManager=new PlayerClassManager(this);
        combatSupplyManager=new CombatSupplyManager(this);
        titleManager=new TitleManager(this);
        lobbyManager=new LobbyManager(this);
        lobbySettingsMenu=new LobbySettingsMenu(this);
        lobbyManager.initialize();
        parkourManager=new ParkourManager(this,lobbyManager,titleManager);
        getServer().getPluginManager().registerEvents(cityMapBuilder,this);
        getServer().getPluginManager().registerEvents(abilityManager,this);
        getServer().getPluginManager().registerEvents(downedManager,this);
        getServer().getPluginManager().registerEvents(playerClassManager,this);
        getServer().getPluginManager().registerEvents(combatSupplyManager,this);
        getServer().getPluginManager().registerEvents(lobbyManager,this);
        getServer().getPluginManager().registerEvents(lobbySettingsMenu,this);
        getServer().getPluginManager().registerEvents(parkourManager,this);
        getServer().getPluginManager().registerEvents(titleManager,this);
        getServer().getPluginManager().registerEvents(pveExpeditionManager,this);
        matchManager=new MatchManager(this,initialMode,teamManager);
        getServer().getPluginManager().registerEvents(new MatchListener(this),this);
        if(Boolean.getBoolean("city.snapshot.selftest")) PlayerSnapshotPersistenceVerifier.verify(this);
        if(Boolean.getBoolean("city.ability.usage.selftest")) AbilityUsagePersistenceVerifier.verify(this);
        PluginCommand command=getCommand("city");
        if(command==null) {
            getLogger().severe("Command 'city' is missing from plugin.yml. Disabling plugin.");
            getServer().getPluginManager().disablePlugin(this); return;
        }
        CityCommand executor=new CityCommand(this);
        command.setExecutor(executor); command.setTabCompleter(executor);
        getLogger().info("CITY: AWAKENING enabled. State=LOBBY, mode="+matchManager.getMode()
            +", abilities="+abilityManager.abilityCount()+", lobby="+lobbyManager.getWorldName());
    }
    @Override public void onDisable() {
        if(matchManager!=null) matchManager.shutdown();
        if(parkourManager!=null) parkourManager.shutdown();
        if(abilityManager!=null) abilityManager.clearAll();
        if(progressionManager!=null) progressionManager.resetAll();
        if(pveExpeditionManager!=null) pveExpeditionManager.stop();
        if(playerClassManager!=null) playerClassManager.clearAll();
        if(downedManager!=null) downedManager.clearAll();
        if(supplyDropManager!=null) supplyDropManager.stop();
        if(cityMapBuilder!=null&&cityMapBuilder.isRunning()) cityMapBuilder.cancelBuild("플러그인이 종료되어 도시 건축을 중단했습니다.");
    }
    public MatchManager getMatchManager(){return matchManager;}
    public TeamManager getTeamManager(){return teamManager;}
    public CityMapBuilder getCityMapBuilder(){return cityMapBuilder;}
    public AbilityManager getAbilityManager(){return abilityManager;}
    public AbilityProgressionManager getProgressionManager(){return progressionManager;}
    public PveExpeditionManager getPveExpeditionManager(){return pveExpeditionManager;}
    public DownedManager getDownedManager(){return downedManager;}
    public SupplyDropManager getSupplyDropManager(){return supplyDropManager;}
    public MatchStatsManager getMatchStatsManager(){return matchStatsManager;}
    public PlayerClassManager getPlayerClassManager(){return playerClassManager;}
    public CombatSupplyManager getCombatSupplyManager(){return combatSupplyManager;}
    public LobbyManager getLobbyManager(){return lobbyManager;}
    public LobbySettingsMenu getLobbySettingsMenu(){return lobbySettingsMenu;}
    public ParkourManager getParkourManager(){return parkourManager;}
    public TitleManager getTitleManager(){return titleManager;}
    public void reloadSettings() {
        reloadConfig();
        if(matchManager!=null&&matchManager.getState()==MatchState.LOBBY)
            matchManager.setMode(parseMode(getConfig().getString("match.default-mode","SOLO")));
    }
    private GameModeType parseMode(String value) {
        try{return GameModeType.valueOf(value==null?"SOLO":value.toUpperCase());}
        catch(IllegalArgumentException ex){getLogger().warning("Invalid match.default-mode; using SOLO.");return GameModeType.SOLO;}
    }
}
