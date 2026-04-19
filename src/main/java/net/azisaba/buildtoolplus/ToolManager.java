package net.azisaba.buildtoolplus;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class ToolManager {

    private final BuildToolPlus plugin;
    private final NamespacedKey toolKey;
    private final NamespacedKey levelKey;
    private final List<Set<BuildMode>> levelModes = new ArrayList<>();

    public ToolManager(BuildToolPlus plugin) {
        this.plugin = plugin;
        this.toolKey = new NamespacedKey(plugin, "building_wand");
        this.levelKey = new NamespacedKey(plugin, "tool_level");
        loadLevelModes();
    }

    public void loadLevelModes() {
        levelModes.clear();
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("tool_levels");
        if (section == null) {
            plugin.getLogger().warning("`tool_levels` section not found in config.yml. Using defaults.");
            // Add empty sets for each level to prevent errors
            for (int i = 0; i < ToolLevel.values().length; i++) {
                levelModes.add(EnumSet.noneOf(BuildMode.class));
            }
            return;
        }
        for (int i = 1; i <= ToolLevel.values().length; i++) {
            List<String> modeNames = section.getStringList(String.valueOf(i));
            int finalI = i;
            Set<BuildMode> modes = modeNames.stream()
                    .map(name -> {
                        try {
                            return BuildMode.valueOf(name.toUpperCase());
                        } catch (IllegalArgumentException e) {
                            plugin.getLogger().warning("Invalid mode '" + name + "' for level " + finalI);
                            return null;
                        }
                    })
                    .filter(java.util.Objects::nonNull)
                    .collect(Collectors.toCollection(() -> EnumSet.noneOf(BuildMode.class)));
            levelModes.add(modes);
        }
    }

    public ItemStack getBuildingTool(int level) {
        ToolLevel toolLevel = ToolLevel.getByLevel(level);
        ItemStack tool = new ItemStack(Material.BLAZE_ROD);
        ItemMeta meta = tool.getItemMeta();
        meta.setDisplayName(toolLevel.getDisplayName());
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GOLD + "使用可能モード");
        for (BuildMode mode : getAllowedModes(toolLevel)) {
            lore.add(ChatColor.GRAY + "- " + mode.getName());
        }
        lore.add("");
        lore.add(ChatColor.GOLD + "操作方法");
        lore.add(ChatColor.GRAY + "左クリック: 始点設定 / メニュー");
        lore.add(ChatColor.GRAY + "右クリック: 終点設定 / 設置");
        lore.add(ChatColor.GRAY + "Shift+右: モード切替");
        lore.add(ChatColor.GRAY + "Shift+左: メニュー(Undo等)");
        meta.setLore(lore);
        PersistentDataContainer container = meta.getPersistentDataContainer();
        container.set(toolKey, PersistentDataType.BYTE, (byte) 1);
        container.set(levelKey, PersistentDataType.INTEGER, toolLevel.getLevel());
        tool.setItemMeta(meta);
        return tool;
    }

    public boolean isBuildingTool(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) return false;
        if (!item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(toolKey, PersistentDataType.BYTE);
    }

    public ToolLevel getToolLevel(ItemStack item) {
        if (!isBuildingTool(item)) return ToolLevel.LEVEL_1;
        PersistentDataContainer container = item.getItemMeta().getPersistentDataContainer();
        if (container.has(levelKey, PersistentDataType.INTEGER)) {
            int level = container.get(levelKey, PersistentDataType.INTEGER);
            return ToolLevel.getByLevel(level);
        }
        return ToolLevel.LEVEL_1;
    }

    public Set<BuildMode> getAllowedModes(ToolLevel level) {
        int index = level.getLevel() - 1;
        if (index >= 0 && index < levelModes.size()) {
            return levelModes.get(index);
        }
        return EnumSet.noneOf(BuildMode.class);
    }

    public boolean isModeAllowed(ToolLevel level, BuildMode mode) {
        return getAllowedModes(level).contains(mode);
    }
}