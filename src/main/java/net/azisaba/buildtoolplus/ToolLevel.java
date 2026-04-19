package net.azisaba.buildtoolplus;

import org.bukkit.ChatColor;
import java.util.Arrays;

public enum ToolLevel {

    LEVEL_1(1, "&eBuild&bTool"),
    LEVEL_2(2, "&eBuild&bTool&6+"),
    LEVEL_3(3, "&eBuild&bTool&6++"),
    LEVEL_4(4, "&e&lBuild&b&lTool"),
    LEVEL_5(5, "&e&lBuild&b&lTool&6&l+"),
    LEVEL_6(6, "&e&lBuild&b&lTool&6&l++"),
    LEVEL_7(7, "&c&lB&6&lu&e&li&a&ll&b&ld&d&lT&c&lo&6&lo&e&ll");

    private final int level;
    private final String displayName;

    ToolLevel(int level, String displayName) {
        this.level = level;
        this.displayName = displayName;
    }

    public int getLevel() {
        return level;
    }

    public String getDisplayName() {
        return ChatColor.translateAlternateColorCodes('&', displayName);
    }

    public static ToolLevel getByLevel(int level) {
        return Arrays.stream(values())
                .filter(t -> t.level == level)
                .findFirst()
                .orElse(LEVEL_1);
    }
}