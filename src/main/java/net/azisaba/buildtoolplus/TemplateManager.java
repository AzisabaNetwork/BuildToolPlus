package net.azisaba.buildtoolplus;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

public class TemplateManager {
    private static final Pattern VALID_NAME = Pattern.compile("[a-zA-Z0-9_-]{1,32}");

    private final BuildToolPlus plugin;
    private final Map<String, TemplateSnapshot> templates = new HashMap<>();

    public TemplateManager(BuildToolPlus plugin) {
        this.plugin = plugin;
    }

    public void loadAll() {
        templates.clear();
        File folder = getTemplateFolder();
        if (!folder.exists() && !folder.mkdirs()) {
            plugin.getLogger().warning("templates フォルダの作成に失敗しました。");
            return;
        }

        File[] files = folder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files == null) {
            return;
        }

        for (File file : files) {
            TemplateSnapshot snapshot = loadFromFile(file);
            if (snapshot != null) {
                templates.put(normalize(snapshot.getName()), snapshot);
            }
        }
    }

    public String validateTemplateName(String name) {
        if (name == null || name.isEmpty()) {
            return "テンプレート名を指定してください。";
        }
        if (!VALID_NAME.matcher(name).matches()) {
            return "テンプレート名は英数字・_・- のみ、32文字以内で指定してください。";
        }
        return null;
    }

    public TemplateSnapshot saveTemplateFromSelection(Player player, String name, Location pos1, Location pos2, int maxBlocks) {
        if (pos1 == null || pos2 == null || pos1.getWorld() == null || pos2.getWorld() == null || !pos1.getWorld().equals(pos2.getWorld())) {
            throw new IllegalArgumentException("範囲選択が無効です。Pos1/Pos2 を同じワールドで設定してください。");
        }

        String error = validateTemplateName(name);
        if (error != null) {
            throw new IllegalArgumentException(error);
        }

        int minX = Math.min(pos1.getBlockX(), pos2.getBlockX());
        int maxX = Math.max(pos1.getBlockX(), pos2.getBlockX());
        int minY = Math.min(pos1.getBlockY(), pos2.getBlockY());
        int maxY = Math.max(pos1.getBlockY(), pos2.getBlockY());
        int minZ = Math.min(pos1.getBlockZ(), pos2.getBlockZ());
        int maxZ = Math.max(pos1.getBlockZ(), pos2.getBlockZ());

        long volume = (long) (maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);
        if (!player.hasPermission("buildtool.bypasslimit") && volume > maxBlocks) {
            throw new IllegalArgumentException("選択範囲が大きすぎます。上限: " + maxBlocks + " ブロック");
        }

        List<TemplateBlock> blocks = new ArrayList<>();
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    Block block = pos1.getWorld().getBlockAt(x, y, z);
                    if (block.getType() == Material.AIR) {
                        continue;
                    }
                    blocks.add(new TemplateBlock(
                            x - minX,
                            y - minY,
                            z - minZ,
                            block.getBlockData().getAsString()
                    ));
                }
            }
        }

        if (blocks.isEmpty()) {
            throw new IllegalArgumentException("空気以外のブロックがありません。テンプレートを保存できません。");
        }

        String normalized = normalize(name);
        TemplateSnapshot snapshot = new TemplateSnapshot(
                name,
                player.getUniqueId(),
                System.currentTimeMillis(),
                maxX - minX + 1,
                maxY - minY + 1,
                maxZ - minZ + 1,
                blocks
        );

        saveToFile(snapshot);
        templates.put(normalized, snapshot);
        return snapshot;
    }

    public TemplateSnapshot getTemplate(String name) {
        if (name == null) {
            return null;
        }
        return templates.get(normalize(name));
    }

    public boolean deleteTemplate(String name) {
        TemplateSnapshot removed = templates.remove(normalize(name));
        if (removed == null) {
            return false;
        }
        File file = getFile(removed.getName());
        if (file.exists() && !file.delete()) {
            plugin.getLogger().warning("テンプレートファイルの削除に失敗しました: " + file.getName());
        }
        return true;
    }

    public Collection<TemplateSnapshot> getTemplates() {
        List<TemplateSnapshot> list = new ArrayList<>(templates.values());
        list.sort(Comparator.comparing(TemplateSnapshot::getCreatedAt).reversed());
        return Collections.unmodifiableList(list);
    }

    public List<String> getTemplateNames() {
        List<String> names = new ArrayList<>();
        for (TemplateSnapshot snapshot : getTemplates()) {
            names.add(snapshot.getName());
        }
        return names;
    }

    private TemplateSnapshot loadFromFile(File file) {
        try {
            YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
            String name = config.getString("name");
            if (name == null) {
                return null;
            }

            UUID creator;
            try {
                String creatorText = config.getString("creator");
                if (creatorText == null || creatorText.trim().isEmpty()) {
                    creator = new UUID(0L, 0L);
                } else {
                    creator = UUID.fromString(creatorText);
                }
            } catch (IllegalArgumentException e) {
                creator = new UUID(0L, 0L);
            }

            int sizeX = Math.max(1, config.getInt("size.x", 1));
            int sizeY = Math.max(1, config.getInt("size.y", 1));
            int sizeZ = Math.max(1, config.getInt("size.z", 1));
            long createdAt = config.getLong("createdAt", 0L);

            List<TemplateBlock> blocks = new ArrayList<>();
            ConfigurationSection section = config.getConfigurationSection("blocks");
            if (section != null) {
                for (String key : section.getKeys(false)) {
                    String data = section.getString(key + ".data");
                    if (data == null || data.trim().isEmpty()) {
                        continue;
                    }
                    int dx = section.getInt(key + ".x");
                    int dy = section.getInt(key + ".y");
                    int dz = section.getInt(key + ".z");
                    // 無効な BlockData 文字列は読み込み時に破棄する。
                    try {
                        Bukkit.createBlockData(data);
                        blocks.add(new TemplateBlock(dx, dy, dz, data));
                    } catch (IllegalArgumentException ignored) {
                    }
                }
            }

            if (blocks.isEmpty()) {
                return null;
            }

            return new TemplateSnapshot(name, creator, createdAt, sizeX, sizeY, sizeZ, blocks);
        } catch (Exception e) {
            plugin.getLogger().warning("テンプレート読み込み失敗: " + file.getName() + " - " + e.getMessage());
            return null;
        }
    }

    private void saveToFile(TemplateSnapshot snapshot) {
        File folder = getTemplateFolder();
        if (!folder.exists() && !folder.mkdirs()) {
            throw new IllegalStateException("templates フォルダの作成に失敗しました。");
        }
        File file = getFile(snapshot.getName());
        YamlConfiguration config = new YamlConfiguration();
        config.set("name", snapshot.getName());
        config.set("creator", snapshot.getCreator().toString());
        config.set("createdAt", snapshot.getCreatedAt());
        config.set("size.x", snapshot.getSizeX());
        config.set("size.y", snapshot.getSizeY());
        config.set("size.z", snapshot.getSizeZ());
        int i = 0;
        for (TemplateBlock block : snapshot.getBlocks()) {
            String base = "blocks." + i;
            config.set(base + ".x", block.getOffsetX());
            config.set(base + ".y", block.getOffsetY());
            config.set(base + ".z", block.getOffsetZ());
            config.set(base + ".data", block.getBlockData());
            i++;
        }

        try {
            config.save(file);
        } catch (IOException e) {
            throw new IllegalStateException("テンプレート保存に失敗しました: " + snapshot.getName(), e);
        }
    }

    private File getTemplateFolder() {
        return new File(plugin.getDataFolder(), "templates");
    }

    private File getFile(String name) {
        return new File(getTemplateFolder(), normalize(name) + ".yml");
    }

    private String normalize(String name) {
        return name.toLowerCase(Locale.ROOT);
    }
}

