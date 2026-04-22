package net.azisaba.buildtoolplus;

import org.bukkit.Location;
import org.bukkit.block.BlockFace;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Set;

public class SettingsManager {

    private final BuildToolPlus plugin;
    private final Map<UUID, PlayerBuildData> playerBuildData = new HashMap<>();
    private final Map<UUID, PlayerBuildData> playerDataMap = new HashMap<>();
    private final Map<UUID, Location> pos1Map = new HashMap<>();
    private final Map<UUID, Location> pos2Map = new HashMap<>();
    private final ToolManager toolManager;

    public SettingsManager(BuildToolPlus plugin, ToolManager toolManager) {
        this.plugin = plugin;
        this.toolManager = toolManager;
    }

    public void loadData(UUID uuid) {
        File folder = new File(plugin.getDataFolder(), "playerdata");
        if (!folder.exists()) folder.mkdirs();
        File file = new File(folder, uuid.toString() + ".yml");
        if (!file.exists()) return;
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        PlayerBuildData data = getPlayerData(uuid);
        data.setBuildAmount(config.getInt("amount", 1));
        String modeName = config.getString("mode", "LINE");
        try {
            data.setMode(BuildMode.valueOf(modeName));
        } catch (IllegalArgumentException e) {
            data.setMode(BuildMode.LINE);
        }
        data.setUndoEnabled(config.getBoolean("undoEnabled", true));
        data.setOffHandEnabled(config.getBoolean("offHandEnabled", true));
        data.setReplaceMode(config.getBoolean("replaceMode", false));
    }

    public void saveData(UUID uuid) {
        if (!playerDataMap.containsKey(uuid)) return;
        File folder = new File(plugin.getDataFolder(), "playerdata");
        if (!folder.exists()) folder.mkdirs();
        File file = new File(folder, uuid.toString() + ".yml");
        YamlConfiguration config = new YamlConfiguration();
        PlayerBuildData data = getPlayerData(uuid);
        config.set("amount", data.getBuildAmount());
        config.set("mode", data.getMode().name());
        config.set("undoEnabled", data.isUndoEnabled());
        config.set("offHandEnabled", data.isOffHandEnabled());
        config.set("replaceMode", data.isReplaceMode());
        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("プレイヤーデータの保存に失敗しました: " + uuid);
            e.printStackTrace();
        }
    }

    public void saveAll() {
        for (UUID uuid : playerDataMap.keySet()) {
            saveData(uuid);
        }
    }

    public PlayerBuildData getPlayerData(UUID uuid) {
        return playerDataMap.computeIfAbsent(uuid, k -> new PlayerBuildData(toolManager));
    }

    public void setPos1(UUID uuid, Location loc) {
        pos1Map.put(uuid, loc);
    }

    public Location getPos1(UUID uuid) {
        return pos1Map.get(uuid);
    }

    public void setPos2(UUID uuid, Location loc) {
        pos2Map.put(uuid, loc);
    }

    public Location getPos2(UUID uuid) {
        return pos2Map.get(uuid);
    }

    public void clearSelection(UUID uuid) {
        pos1Map.remove(uuid);
        pos2Map.remove(uuid);
    }

    public static class PlayerBuildData {
        private int buildAmount = 1;
        private BuildMode mode = BuildMode.LINE;
        private int alignmentIndex = 0;
        private boolean undoEnabled = true;
        private boolean offHandEnabled = true;
        private boolean surfacePlacement = true;
        private boolean replaceMode = false;
        private String selectedTemplateName;
        private boolean templatePlacementPending = false;
        private final ToolManager toolManager;

        public PlayerBuildData(ToolManager toolManager) {
            this.toolManager = toolManager;
        }

        public int getBuildAmount() { return buildAmount; }
        public void setBuildAmount(int amount) {
            this.buildAmount = Math.max(1, Math.min(64, amount));
        }

        public BuildMode getMode() { return mode; }
        public void setMode(BuildMode mode) { this.mode = mode; }

        public void nextMode(ToolLevel currentLevel) {
            BuildMode[] allModes = BuildMode.values();
            int currentOrd = this.mode.ordinal();
            for (int i = 1; i <= allModes.length; i++) {
                int nextIndex = (currentOrd + i) % allModes.length;
                BuildMode nextMode = allModes[nextIndex];
                if (toolManager.isModeAllowed(currentLevel, nextMode)) {
                    this.mode = nextMode;
                    return;
                }
            }
            this.mode = BuildMode.LINE;
        }
        public BlockFace nextAlignment() {
            alignmentIndex = (alignmentIndex + 1) % getAlignmentFaces().length;
            return getAlignmentFaces()[alignmentIndex];
        }

        public BlockFace peekNextAlignment() {
            BlockFace[] faces = getAlignmentFaces();
            return faces[(alignmentIndex + 1) % faces.length];
        }

        private BlockFace[] getAlignmentFaces() {
            return new BlockFace[] {
                    BlockFace.NORTH,
                    BlockFace.EAST,
                    BlockFace.SOUTH,
                    BlockFace.WEST,
                    BlockFace.DOWN,
                    BlockFace.UP
            };
        }

        public boolean isUndoEnabled() {
            return undoEnabled;
        }

        public boolean isSurfacePlacement() {
            return surfacePlacement;
        }

        public void setUndoEnabled(boolean enabled) {
            this.undoEnabled = enabled;
        }

        public void toggleUndoEnabled() {
            this.undoEnabled = !this.undoEnabled;
        }

        public boolean isOffHandEnabled() {
            return offHandEnabled;
        }

        public void setOffHandEnabled(boolean enabled) {
            this.offHandEnabled = enabled;
        }

        public void toggleOffHandEnabled() {
            this.offHandEnabled = !this.offHandEnabled;
        }

        public void toggleSurfacePlacement() {
            this.surfacePlacement = !this.surfacePlacement;
        }

        public boolean isReplaceMode() { return replaceMode; }

        public void setReplaceMode(boolean replaceMode) { this.replaceMode = replaceMode; }

        public void toggleReplaceMode() { this.replaceMode = !this.replaceMode; }

        public String getSelectedTemplateName() {
            return selectedTemplateName;
        }

        public boolean isTemplatePlacementPending() {
            return templatePlacementPending;
        }

        public void beginTemplatePlacement(String templateName) {
            this.selectedTemplateName = templateName;
            this.templatePlacementPending = true;
        }

        public void clearTemplatePlacement() {
            this.selectedTemplateName = null;
            this.templatePlacementPending = false;
        }
    }
}
