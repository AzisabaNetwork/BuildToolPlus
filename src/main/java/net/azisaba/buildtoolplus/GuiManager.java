package net.azisaba.buildtoolplus;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class GuiManager implements Listener {

    private final BuildToolPlus plugin;
    private final SettingsManager settingsManager;
    private final BuildProcess buildProcess;
    private final ToolManager toolManager;
    private final TemplateManager templateManager;

    public GuiManager(BuildToolPlus plugin, SettingsManager settingsManager, BuildProcess buildProcess, ToolManager toolManager, TemplateManager templateManager) {
        this.plugin = plugin;
        this.settingsManager = settingsManager;
        this.buildProcess = buildProcess;
        this.toolManager = toolManager;
        this.templateManager = templateManager;
    }

    public void openGui(Player player) {
        Inventory gui = Bukkit.createInventory(new BuildToolMenuHolder(), 18, "BuildTool Menu");
        SettingsManager.PlayerBuildData data = settingsManager.getPlayerData(player.getUniqueId());
        int maxBuildAmount = data.getMode() == BuildMode.SQUARE ? plugin.getMaxSquareRange() : 64;

        gui.setItem(0, createIcon(Material.RED_WOOL, ChatColor.RED + "Undo", ChatColor.GRAY + "直前の操作を取り消し"));
        gui.setItem(1, createIcon(Material.LIME_WOOL, ChatColor.GREEN + "Redo", ChatColor.GRAY + "Undoを取り消し"));

        Material undoMat = data.isUndoEnabled() ? Material.WRITABLE_BOOK : Material.BOOK;
        String undoStatus = data.isUndoEnabled() ? ChatColor.GREEN + "ON" : ChatColor.RED + "OFF";
        gui.setItem(2, createIcon(undoMat, ChatColor.GOLD + "履歴保存: " + undoStatus, ChatColor.GRAY + "クリックで切替", ChatColor.GREEN + "OFFにするとサーバへの負荷を減らせます"));

        if (data.getMode() == BuildMode.AREA_DELETE) {
            gui.setItem(3, createIcon(Material.TNT, ChatColor.RED + "範囲削除",
                    ChatColor.GRAY + "選択範囲のブロックを削除します",
                    ChatColor.YELLOW + "※確認画面が開きます"));
        } else if (data.getMode() == BuildMode.AREA_SELECT) {
            gui.setItem(3, createIcon(Material.COMPASS, ChatColor.AQUA + "向き整列",
                    ChatColor.GRAY + "選択範囲のブロックの向きを",
                    ChatColor.WHITE + data.peekNextAlignment().name() + ChatColor.GRAY + " に揃えます"));
        } else if (data.getMode() == BuildMode.AREA_PLACEMENT) {
            gui.setItem(3, createIcon(Material.DIAMOND_BLOCK, ChatColor.AQUA + "範囲設置",
                    ChatColor.GRAY + "選択範囲を指定ブロックで満たします"));
        }

        gui.setItem(4, createIcon(Material.LADDER, ChatColor.YELLOW + "設置数/範囲: " + ChatColor.AQUA + data.getBuildAmount(),
                ChatColor.GRAY + "左クリック: " + ChatColor.RED + "-1",
                ChatColor.GRAY + "右クリック: " + ChatColor.GREEN + "+1",
                ChatColor.GRAY + "Shift+左: " + ChatColor.RED + "-10",
                ChatColor.GRAY + "Shift+右: " + ChatColor.GREEN + "+10",
                ChatColor.GRAY + "最大設置数: " + maxBuildAmount));

        Material posMat = data.isSurfacePlacement() ? Material.SCAFFOLDING : Material.STRUCTURE_VOID;
        String posName = data.isSurfacePlacement() ? ChatColor.GREEN + "設置位置: 表面 (Surface)" : ChatColor.AQUA + "設置位置: 中心 (Center)";
        gui.setItem(5, createIcon(posMat, posName,
                ChatColor.GRAY + "クリックで切替",
                ChatColor.DARK_GRAY + "----------------",
                ChatColor.GRAY + "表面: ブロックの面の上に設置します",
                ChatColor.GRAY + "中心: クリックしたブロックの周囲を埋めます"));

        Material offHandMat = data.isOffHandEnabled() ? Material.SHIELD : Material.IRON_DOOR;
        String offHandStatus = data.isOffHandEnabled() ? ChatColor.GREEN + "ON" : ChatColor.RED + "OFF";
        gui.setItem(6, createIcon(offHandMat, ChatColor.GOLD + "オフハンド発動: " + offHandStatus));

        Material replaceMat = data.isReplaceMode() ? Material.DIORITE : Material.GRANITE;
        String replaceStatus = data.isReplaceMode() ? ChatColor.GREEN + "ON" : ChatColor.RED + "OFF";
        gui.setItem(7, createIcon(replaceMat, ChatColor.GOLD + "置き換えモード: " + replaceStatus, ChatColor.GRAY + "クリックで切替", ChatColor.YELLOW + "ON: 全てのブロックを置き換え", ChatColor.YELLOW + "OFF: 空気ブロックのみ設置"));

        ItemStack handItem = player.getInventory().getItemInMainHand();
        ToolLevel level = toolManager.getToolLevel(handItem);
        gui.setItem(8, createIcon(Material.BOOKSHELF, ChatColor.LIGHT_PURPLE + "テンプレート一覧",
                ChatColor.GRAY + "保存済みテンプレートを表示"));

        gui.setItem(17, createIcon(Material.NETHER_STAR,  ChatColor.AQUA + data.getMode().getName() + "モード",
                ChatColor.GRAY + "現在のレベル: " + level.getDisplayName(),
                ChatColor.GRAY + "クリックで切替"));

        player.openInventory(gui);
    }

    public void openConfirmGui(Player player) {
        Inventory confirmGui = Bukkit.createInventory(new BuildToolConfirmHolder(), 9, "最終確認 - BuildTool Menu");
        ItemStack yesItem = createIcon(Material.RED_STAINED_GLASS_PANE, ChatColor.RED + "" + ChatColor.BOLD + "実行する (削除)", ChatColor.GRAY + "元に戻せない場合があります");
        ItemStack noItem = createIcon(Material.LIME_STAINED_GLASS_PANE, ChatColor.GREEN + "" + ChatColor.BOLD + "キャンセル", ChatColor.GRAY + "メニューに戻ります");
        confirmGui.setItem(0, yesItem);
        confirmGui.setItem(8, noItem);
        player.openInventory(confirmGui);
        player.playSound(player.getLocation(), org.bukkit.Sound.BLOCK_NOTE_BLOCK_BELL, 1f, 0.5f);
    }

    public void openTemplateListGui(Player player, int page) {
        List<TemplateSnapshot> templates = new ArrayList<>(templateManager.getTemplates());
        int maxPage = Math.max(1, (int) Math.ceil(templates.size() / 45.0));
        int currentPage = Math.max(1, Math.min(page, maxPage));
        Inventory gui = Bukkit.createInventory(new TemplateListHolder(currentPage), 54,
                "テンプレート一覧 " + currentPage + "/" + maxPage);

        int start = (currentPage - 1) * 45;
        int end = Math.min(start + 45, templates.size());
        for (int i = start; i < end; i++) {
            TemplateSnapshot snapshot = templates.get(i);
            int slot = i - start;
            gui.setItem(slot, createTemplateIcon(snapshot));
        }

        gui.setItem(45, createIcon(Material.ARROW, ChatColor.YELLOW + "前のページ"));
        gui.setItem(49, createIcon(Material.BARRIER, ChatColor.RED + "メニューに戻る"));
        gui.setItem(53, createIcon(Material.ARROW, ChatColor.YELLOW + "次のページ"));
        player.openInventory(gui);
    }

    private ItemStack createIcon(Material mat, String name, String... lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(Arrays.asList(lore));
        item.setItemMeta(meta);
        return item;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof BuildToolMenuHolder)
                && !(event.getInventory().getHolder() instanceof BuildToolConfirmHolder)
                && !(event.getInventory().getHolder() instanceof TemplateListHolder)) return;
        event.setCancelled(true);
        if (event.getCurrentItem() == null || event.getCurrentItem().getType() == Material.AIR) return;
        Player player = (Player) event.getWhoClicked();
        if (event.getInventory().getHolder() instanceof BuildToolMenuHolder) {
            handleMainMenuClick(event, player);
        } else if (event.getInventory().getHolder() instanceof BuildToolConfirmHolder) {
            handleConfirmMenuClick(event, player);
        } else if (event.getInventory().getHolder() instanceof TemplateListHolder) {
            handleTemplateListClick(event, player, (TemplateListHolder) event.getInventory().getHolder());
        }
    }

    private void handleMainMenuClick(InventoryClickEvent event, Player player) {
        SettingsManager.PlayerBuildData data = settingsManager.getPlayerData(player.getUniqueId());
        int slot = event.getSlot();
        if (slot == 0) {
            if (data.isUndoEnabled()) {
                player.closeInventory();
                buildProcess.performUndo(player);
            } else {
                event.setCancelled(true);
            }
        } else if (slot == 1) {
            if (data.isUndoEnabled()) {
                player.closeInventory();
                buildProcess.performRedo(player);
            } else  {
                event.setCancelled(true);
            }
        } else if (slot == 2) {
            data.toggleUndoEnabled();
            plugin.getPreviewSync().sync(player);
            player.playSound(player.getLocation(), org.bukkit.Sound.UI_BUTTON_CLICK, 1f, 1f);
            openGui(player);
        } else if (slot == 3) {
            Location pos1 = settingsManager.getPos1(player.getUniqueId());
            Location pos2 = settingsManager.getPos2(player.getUniqueId());
            if (pos1 == null || pos2 == null || !pos1.getWorld().equals(pos2.getWorld())) {
                player.closeInventory();
                player.sendMessage(ChatColor.RED + "範囲(Pos1/Pos2)が正しく設定されていません。");
                return;
            }
            if (data.getMode() == BuildMode.AREA_DELETE) {
                openConfirmGui(player);
            } else if (data.getMode() == BuildMode.AREA_SELECT) {
                player.closeInventory();
                org.bukkit.block.BlockFace targetFace = data.nextAlignment();
                plugin.getPreviewSync().sync(player);
                player.sendMessage(ChatColor.GREEN + "向きの整列を実行します: " + targetFace);
                buildProcess.executeAlignment(player, pos1, pos2, targetFace);
            } else if (data.getMode() == BuildMode.AREA_PLACEMENT) {
                player.closeInventory();
                buildProcess.executeAreaPlacement(player, pos1, pos2);
            }
        } else if (slot == 4) {
            int change = 0;
            if (event.isRightClick()) change = event.isShiftClick() ? 10 : 1;
            else if (event.isLeftClick()) change = event.isShiftClick() ? -10 : -1;

            int newAmount = data.getBuildAmount() + change;
            int maxBuildAmount = data.getMode() == BuildMode.SQUARE ? plugin.getMaxSquareRange() : 64;
            // Apply the limit
            if (newAmount > maxBuildAmount) {
                newAmount = maxBuildAmount;
            } else if (newAmount < 1) { // Assuming a minimum of 1 for build amount
                newAmount = 1;
            }
            data.setBuildAmount(newAmount);
            plugin.getPreviewSync().sync(player);
            openGui(player);
        }else if (slot == 5) {
            data.toggleSurfacePlacement();
            plugin.getPreviewSync().sync(player);
            player.playSound(player.getLocation(), org.bukkit.Sound.UI_BUTTON_CLICK, 1f, 1f);
            openGui(player);
        } else if (slot == 6) {
            data.toggleOffHandEnabled();
            plugin.getPreviewSync().sync(player);
            player.playSound(player.getLocation(), org.bukkit.Sound.UI_BUTTON_CLICK, 1f, 1f);
            openGui(player);
        } else if (slot == 7) {
            data.toggleReplaceMode();
            plugin.getPreviewSync().sync(player);
            player.playSound(player.getLocation(), org.bukkit.Sound.UI_BUTTON_CLICK, 1f, 1f);
            openGui(player);
        } else if (slot == 8) {
            openTemplateListGui(player, 1);
        } else if (slot == 17) {
            ItemStack handItem = player.getInventory().getItemInMainHand();
            ToolLevel level = toolManager.getToolLevel(handItem);
            data.nextMode(level);
            plugin.getPreviewSync().sync(player);
            player.playSound(player.getLocation(), org.bukkit.Sound.UI_BUTTON_CLICK, 1f, 1f);
            openGui(player);
        }
    }

    private void handleConfirmMenuClick(InventoryClickEvent event, Player player) {
        if (event.getCurrentItem().getType() == Material.RED_STAINED_GLASS_PANE) {
            player.closeInventory();
            Location pos1 = settingsManager.getPos1(player.getUniqueId());
            Location pos2 = settingsManager.getPos2(player.getUniqueId());
            if (pos1 != null && pos2 != null) {
                player.sendMessage(ChatColor.RED + "範囲削除を実行します...");
                buildProcess.executeRegionClear(player, pos1, pos2);
                settingsManager.clearSelection(player.getUniqueId());
                plugin.getPreviewSync().sync(player);
            } else {
                player.sendMessage(ChatColor.RED + "範囲情報が失われました");
            }
        } else if (event.getCurrentItem().getType() == Material.LIME_STAINED_GLASS_PANE) {
            openGui(player);
        }
    }

    private void handleTemplateListClick(InventoryClickEvent event, Player player, TemplateListHolder holder) {
        int slot = event.getSlot();
        if (slot == 45) {
            openTemplateListGui(player, holder.getPage() - 1);
            return;
        }
        if (slot == 49) {
            openGui(player);
            return;
        }
        if (slot == 53) {
            openTemplateListGui(player, holder.getPage() + 1);
            return;
        }

        if (slot < 0 || slot >= 45) {
            return;
        }

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR || !clicked.hasItemMeta()) {
            return;
        }

        String displayName = ChatColor.stripColor(clicked.getItemMeta().getDisplayName());
        if (displayName == null || displayName.isEmpty()) {
            return;
        }

        TemplateSnapshot snapshot = templateManager.getTemplate(displayName);
        if (snapshot == null) {
            player.sendMessage(ChatColor.RED + "テンプレートが見つかりません。再度開き直してください。");
            openTemplateListGui(player, holder.getPage());
            return;
        }

        SettingsManager.PlayerBuildData data = settingsManager.getPlayerData(player.getUniqueId());
        data.beginTemplatePlacement(snapshot.getName());
        player.closeInventory();
        plugin.getPreviewSync().sync(player);
        player.sendMessage(ChatColor.GREEN + "テンプレートを選択しました: " + snapshot.getName());
        player.sendMessage(ChatColor.YELLOW + "設置したい場所のブロックを右クリックすると確定します。Shift+右クリックでキャンセルできます。");
    }

    private ItemStack createTemplateIcon(TemplateSnapshot snapshot) {
        String creatorName = Bukkit.getOfflinePlayer(snapshot.getCreator()).getName();
        if (creatorName == null || creatorName.isEmpty()) {
            creatorName = snapshot.getCreator().toString();
        }
        String created = new SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.JAPAN).format(new Date(snapshot.getCreatedAt()));
        return createIcon(Material.STRUCTURE_BLOCK,
                ChatColor.AQUA + snapshot.getName(),
                ChatColor.GRAY + "サイズ: " + snapshot.getSizeX() + "x" + snapshot.getSizeY() + "x" + snapshot.getSizeZ(),
                ChatColor.GRAY + "ブロック数: " + snapshot.getBlockCount(),
                ChatColor.GRAY + "作成者: " + creatorName,
                ChatColor.GRAY + "作成日時: " + created,
                ChatColor.YELLOW + "クリックで設置待機");
    }
}
