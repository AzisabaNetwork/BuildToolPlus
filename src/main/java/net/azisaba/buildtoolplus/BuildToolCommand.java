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
    private final GuiManager guiManager;
    private final TemplateManager templateManager;

    public BuildToolCommand(BuildToolPlus plugin, ToolManager toolManager, SettingsManager settingsManager,
                            GuiManager guiManager, TemplateManager templateManager) {
        this.plugin = plugin;
        this.toolManager = toolManager;
        this.settingsManager = settingsManager;
        this.guiManager = guiManager;
        this.templateManager = templateManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(ChatColor.AQUA + "/buildtool give <level>");
            sender.sendMessage(ChatColor.AQUA + "/buildtool setlimit <key> <value>");
            sender.sendMessage(ChatColor.AQUA + "/buildtool reload");
            sender.sendMessage(ChatColor.AQUA + "/buildtool template save <name>");
            sender.sendMessage(ChatColor.AQUA + "/buildtool template list");
            sender.sendMessage(ChatColor.AQUA + "/buildtool template gui");
            sender.sendMessage(ChatColor.AQUA + "/buildtool template delete <name>");
            sender.sendMessage(ChatColor.AQUA + "/buildtool template cancel");
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "give":
                if (!sender.hasPermission("buildtool.admin")) {
                    sender.sendMessage(ChatColor.RED + "権限がありません");
                    break;
                }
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
                if (!sender.hasPermission("buildtool.admin")) {
                    sender.sendMessage(ChatColor.RED + "権限がありません");
                    break;
                }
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
                if (!sender.hasPermission("buildtool.admin")) {
                    sender.sendMessage(ChatColor.RED + "権限がありません");
                    break;
                }
                plugin.reloadAllSettings();
                sender.sendMessage(ChatColor.GREEN + "コンフィグをリロードしました。");
                break;
            case "template":
                if (!sender.hasPermission("buildtool.template")) {
                    sender.sendMessage(ChatColor.RED + "テンプレート機能の権限がありません");
                    break;
                }
                handleTemplateCommand(sender, args);
                break;
            default:
                sender.sendMessage(ChatColor.RED + "不明なサブコマンドです。");
                break;
        }
        return true;
    }

    private void handleTemplateCommand(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "このコマンドはプレイヤーのみ実行可能です");
            return;
        }

        Player player = (Player) sender;
        if (args.length < 2) {
            sender.sendMessage(ChatColor.AQUA + "/buildtool template save <name>");
            sender.sendMessage(ChatColor.AQUA + "/buildtool template list");
            sender.sendMessage(ChatColor.AQUA + "/buildtool template gui");
            sender.sendMessage(ChatColor.AQUA + "/buildtool template delete <name>");
            sender.sendMessage(ChatColor.AQUA + "/buildtool template cancel");
            return;
        }

        String action = args[1].toLowerCase();
        if (action.equals("save")) {
            if (args.length < 3) {
                sender.sendMessage(ChatColor.RED + "使用法: /buildtool template save <name>");
                return;
            }
            String name = args[2];
            try {
                TemplateSnapshot snapshot = templateManager.saveTemplateFromSelection(
                        player,
                        name,
                        settingsManager.getPos1(player.getUniqueId()),
                        settingsManager.getPos2(player.getUniqueId()),
                        plugin.getBlockLimit("template_save")
                );
                sender.sendMessage(ChatColor.GREEN + "テンプレートを保存しました: " + snapshot.getName()
                        + ChatColor.GRAY + " (" + snapshot.getSizeX() + "x" + snapshot.getSizeY() + "x" + snapshot.getSizeZ() + ", "
                        + snapshot.getBlockCount() + " ブロック)");
                plugin.getPreviewSync().sync(player);
            } catch (IllegalArgumentException e) {
                sender.sendMessage(ChatColor.RED + e.getMessage());
            } catch (IllegalStateException e) {
                sender.sendMessage(ChatColor.RED + "保存に失敗しました: " + e.getMessage());
            }
            return;
        }

        if (action.equals("list")) {
            if (templateManager.getTemplates().isEmpty()) {
                sender.sendMessage(ChatColor.YELLOW + "保存済みテンプレートはありません。");
                return;
            }
            sender.sendMessage(ChatColor.AQUA + "テンプレート一覧:");
            for (TemplateSnapshot snapshot : templateManager.getTemplates()) {
                sender.sendMessage(ChatColor.GRAY + "- " + ChatColor.WHITE + snapshot.getName()
                        + ChatColor.DARK_GRAY + " (" + snapshot.getSizeX() + "x" + snapshot.getSizeY() + "x" + snapshot.getSizeZ()
                        + ", " + snapshot.getBlockCount() + " blocks)");
            }
            return;
        }

        if (action.equals("gui")) {
            guiManager.openTemplateListGui(player, 1);
            return;
        }

        if (action.equals("delete")) {
            if (!sender.hasPermission("buildtool.admin")) {
                sender.sendMessage(ChatColor.RED + "テンプレート削除の権限がありません");
                return;
            }
            if (args.length < 3) {
                sender.sendMessage(ChatColor.RED + "使用法: /buildtool template delete <name>");
                return;
            }
            boolean deleted = templateManager.deleteTemplate(args[2]);
            if (deleted) {
                sender.sendMessage(ChatColor.GREEN + "テンプレートを削除しました: " + args[2]);
            } else {
                sender.sendMessage(ChatColor.RED + "テンプレートが見つかりません: " + args[2]);
            }
            return;
        }

        if (action.equals("cancel")) {
            SettingsManager.PlayerBuildData data = settingsManager.getPlayerData(player.getUniqueId());
            if (!data.isTemplatePlacementPending()) {
                sender.sendMessage(ChatColor.YELLOW + "テンプレート設置待機中ではありません。");
                return;
            }
            data.clearTemplatePlacement();
            plugin.getPreviewSync().sync(player);
            sender.sendMessage(ChatColor.GREEN + "テンプレート設置待機をキャンセルしました。");
            return;
        }

        sender.sendMessage(ChatColor.RED + "不明な template サブコマンドです。");
    }
}