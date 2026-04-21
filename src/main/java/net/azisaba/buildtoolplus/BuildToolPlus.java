package net.azisaba.buildtoolplus;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

public final class BuildToolPlus extends JavaPlugin implements Listener {

    private SettingsManager settingsManager;
    private GuiManager guiManager;
    private ToolManager toolManager;
    private HistoryManager historyManager;
    private BuildProcess buildProcess;
    private BuildToolPreviewSync previewSync;

    @Override
    public void onEnable() {
        this.saveDefaultConfig();
        this.reloadConfig();

        if (!this.getConfig().contains("limits.maxSquareRange")) {
            int legacyValue = this.getConfig().getInt("limits.maxSquareBuildAmount", 14);
            this.getConfig().set("limits.maxSquareRange", Math.max(1, Math.min(14, legacyValue)));
            this.saveConfig();
        }

        this.toolManager = new ToolManager(this);
        this.settingsManager = new SettingsManager(this, toolManager);
        this.historyManager = new HistoryManager();
        this.buildProcess = new BuildProcess(this, historyManager, settingsManager, toolManager);
        this.guiManager = new GuiManager(this, settingsManager, buildProcess, toolManager);
        this.previewSync = new BuildToolPreviewSync(this, settingsManager);

        this.getServer().getPluginManager().registerEvents(new BuildListener(this, settingsManager, guiManager, toolManager, buildProcess), this);
        this.getServer().getPluginManager().registerEvents(guiManager, this);
        this.getServer().getPluginManager().registerEvents(previewSync, this);
        this.getServer().getPluginManager().registerEvents(this, this);
        this.getServer().getMessenger().registerIncomingPluginChannel(this, BuildToolPreviewSync.CHANNEL, previewSync);
        this.getServer().getMessenger().registerOutgoingPluginChannel(this, BuildToolPreviewSync.CHANNEL);

        this.getCommand("buildtool").setExecutor(new BuildToolCommand(this, toolManager, settingsManager));
        this.getCommand("buildtool").setTabCompleter(new BuildToolTabCompleter(this));

        this.getLogger().info("BuildTool has been enabled.");
    }

    @Override
    public void onDisable() {
        if (settingsManager != null) {
            settingsManager.saveAll();
        }
        this.getServer().getMessenger().unregisterIncomingPluginChannel(this, BuildToolPreviewSync.CHANNEL, previewSync);
        this.getServer().getMessenger().unregisterOutgoingPluginChannel(this, BuildToolPreviewSync.CHANNEL);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        settingsManager.loadData(event.getPlayer().getUniqueId());
        this.getServer().getScheduler().runTaskLater(this, () -> previewSync.sync(event.getPlayer()), 20L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        settingsManager.saveData(event.getPlayer().getUniqueId());
        historyManager.clearHistory(event.getPlayer().getUniqueId());
        previewSync.clear(event.getPlayer());
    }

    public int getBlockLimit(String key) {
        return this.getConfig().getInt("limits." + key, 10000);
    }

    public int getMaxSquareRange() {
        return this.getConfig().getInt("limits.maxSquareRange", 14);
    }

    public void setBlockLimit(String key, int value) {
        this.getConfig().set("limits." + key, value);
        this.saveConfig();
        this.reloadConfig();
    }

    public BuildToolPreviewSync getPreviewSync() {
        return previewSync;
    }
}
