package net.azisaba.buildtoolplus;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class BuildToolCommand implements CommandExecutor {

    private final BuildToolPlus plugin;
    private final ToolManager toolManager;
    private final SettingsManager settingsManager;

    public BuildToolCommand(BuildToolPlus plugin, ToolManager toolManager, SettingsManager settingsManager) {
        this.plugin = plugin;
        this.toolManager = toolManager;
        this.settingsManager = settingsManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("buildtool.admin")) {
            sender.sendMessage(ChatColor.RED + "権限がありません");
            return true;
        }
        if (args.length == 0) {
            sender.sendMessage(ChatColor.AQUA + "/buildtool give <level>");
            sender.sendMessage(ChatColor.AQUA + "/buildtool setlimit <key> <value>");
            sender.sendMessage(ChatColor.AQUA + "/buildtool reload");
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "give":
                if (sender instanceof Player) {
                    Player player = (Player) sender;
                    int level = 1;
                    if (args.length >= 2) {
                        try {
                            level = Integer.parseInt(args[1]);
                        } catch (NumberFormatException ignored) {}
                    }
                    player.getInventory().addItem(toolManager.getBuildingTool(level));
                    player.sendMessage(ChatColor.GREEN + "BuildTool(Level" + level + ")を付与しました");
                } else {
                    sender.sendMessage(ChatColor.RED + "このコマンドはプレイヤーのみ実行可能です");
                }
                break;
            case "setlimit":
                if (args.length == 3) {
                    String key = args[1];
                    try {
                        int value = Integer.parseInt(args[2]);
                        plugin.setBlockLimit(key, value);
                        sender.sendMessage(ChatColor.GREEN + "上限値を設定しました: " + key + " = " + value);
                    } catch (NumberFormatException e) {
                        sender.sendMessage(ChatColor.RED + "数値が無効です。");
                    }
                } else {
                    sender.sendMessage(ChatColor.RED + "使用法: /buildtool setlimit <key> <value>");
                }
                break;
            case "reload":
                plugin.reloadConfig();
                sender.sendMessage(ChatColor.GREEN + "コンフィグをリロードしました。");
                break;
            default:
                sender.sendMessage(ChatColor.RED + "不明なサブコマンドです。");
                break;
        }
        return true;
    }
}