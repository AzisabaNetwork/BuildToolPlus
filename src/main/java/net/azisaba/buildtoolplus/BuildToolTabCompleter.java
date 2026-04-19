package net.azisaba.buildtoolplus;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.util.StringUtil;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class BuildToolTabCompleter implements TabCompleter {

    private final BuildToolPlus plugin;
    private static final List<String> SUB_COMMANDS = Arrays.asList("give", "setlimit", "reload");

    public BuildToolTabCompleter(BuildToolPlus plugin) {
        this.plugin = plugin;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return StringUtil.copyPartialMatches(args[0], SUB_COMMANDS, new ArrayList<>());
        }

        if (args.length == 2) {
            if (args[0].equalsIgnoreCase("give")) {
                List<String> levels = Arrays.stream(ToolLevel.values())
                        .map(level -> String.valueOf(level.getLevel()))
                        .collect(Collectors.toList());
                return StringUtil.copyPartialMatches(args[1], levels, new ArrayList<>());
            }
            if (args[0].equalsIgnoreCase("setlimit")) {
                List<String> limitKeys = new ArrayList<>(plugin.getConfig().getConfigurationSection("limits").getKeys(false));
                return StringUtil.copyPartialMatches(args[1], limitKeys, new ArrayList<>());
            }
        }

        return Collections.emptyList();
    }
}
