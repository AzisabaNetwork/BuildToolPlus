package net.azisaba.buildtoolplus;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.util.StringUtil;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class BuildToolTabCompleter implements TabCompleter {

    private final BuildToolPlus plugin;
    private final TemplateManager templateManager;
    private static final List<String> SUB_COMMANDS = Arrays.asList("give", "setlimit", "reload", "template");
    private static final List<String> TEMPLATE_SUB_COMMANDS = Arrays.asList("save", "list", "gui", "delete", "cancel");

    public BuildToolTabCompleter(BuildToolPlus plugin, TemplateManager templateManager) {
        this.plugin = plugin;
        this.templateManager = templateManager;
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
                ConfigurationSection section = plugin.getConfig().getConfigurationSection("limits");
                if (section == null) {
                    return Collections.emptyList();
                }
                List<String> limitKeys = new ArrayList<>(section.getKeys(false));
                return StringUtil.copyPartialMatches(args[1], limitKeys, new ArrayList<>());
            }
            if (args[0].equalsIgnoreCase("template")) {
                return StringUtil.copyPartialMatches(args[1], TEMPLATE_SUB_COMMANDS, new ArrayList<>());
            }
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("template")) {
            if (args[1].equalsIgnoreCase("delete")) {
                return StringUtil.copyPartialMatches(args[2], templateManager.getTemplateNames(), new ArrayList<>());
            }
        }

        return Collections.emptyList();
    }
}
