package net.azisaba.buildtoolplus;

import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

public class BuildListener implements Listener {

    private final BuildToolPlus plugin;
    private final SettingsManager settingsManager;
    private final GuiManager guiManager;
    private final ToolManager toolManager;
    private final BuildProcess buildProcess;

    public BuildListener(BuildToolPlus plugin, SettingsManager settingsManager, GuiManager guiManager, ToolManager toolManager, BuildProcess buildProcess) {
        this.plugin = plugin;
        this.settingsManager = settingsManager;
        this.guiManager = guiManager;
        this.toolManager = toolManager;
        this.buildProcess = buildProcess;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Player player = event.getPlayer();
        ItemStack mainHandItem = player.getInventory().getItemInMainHand();
        ItemStack offhandItem = player.getInventory().getItemInOffHand();
        boolean isMainTool = toolManager.isBuildingTool(mainHandItem);
        boolean isOffTool = toolManager.isBuildingTool(offhandItem);
        boolean canActivate = false;
        ItemStack activeTool = null;

        if (isMainTool) {
            canActivate = true;
            activeTool = mainHandItem;
        } else if (isOffTool && settingsManager.getPlayerData(player.getUniqueId()).isOffHandEnabled()) {
            canActivate = true;
            activeTool = offhandItem;
        }

        if (!canActivate) return;
        Action action = event.getAction();
        event.setCancelled(true);
        SettingsManager.PlayerBuildData data = settingsManager.getPlayerData(player.getUniqueId());
        BuildMode mode = data.getMode();
        ToolLevel level = toolManager.getToolLevel(activeTool);

        if (data.isTemplatePlacementPending()) {
            if (player.isSneaking() && (action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK)) {
                data.clearTemplatePlacement();
                plugin.getPreviewSync().sync(player);
                player.sendMessage(ChatColor.YELLOW + "テンプレート設置待機をキャンセルしました。");
                return;
            }
            if (action == Action.RIGHT_CLICK_BLOCK && event.getClickedBlock() != null) {
                TemplateSnapshot snapshot = plugin.getTemplateManager().getTemplate(data.getSelectedTemplateName());
                if (snapshot == null) {
                    data.clearTemplatePlacement();
                    plugin.getPreviewSync().sync(player);
                    player.sendMessage(ChatColor.RED + "選択中のテンプレートが見つかりません。再選択してください。");
                    return;
                }
                if (buildProcess.executeTemplatePlacement(player, snapshot, event.getClickedBlock(), event.getBlockFace())) {
                    data.clearTemplatePlacement();
                    settingsManager.clearSelection(player.getUniqueId());
                    plugin.getPreviewSync().sync(player);
                }
                return;
            }
            if (action == Action.LEFT_CLICK_AIR || action == Action.LEFT_CLICK_BLOCK || action == Action.RIGHT_CLICK_AIR) {
                player.spigot().sendMessage(ChatMessageType.ACTION_BAR,
                        new TextComponent(ChatColor.AQUA + "テンプレート待機中: " + ChatColor.BOLD + data.getSelectedTemplateName()
                                + ChatColor.YELLOW + " / ブロック右クリックで確定"));
                return;
            }
        }

        if (player.isSneaking()) {
            if (action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK) {
                data.nextMode(level);
                plugin.getPreviewSync().sync(player);
                player.playSound(player.getLocation(), org.bukkit.Sound.UI_BUTTON_CLICK, 0.5f, 1.5f);
                String msg = ChatColor.AQUA + "" + ChatColor.BOLD + data.getMode().getName() + "モードに切り替えました";
                player.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(msg));
                return;
            }
            if (action == Action.LEFT_CLICK_AIR || action == Action.LEFT_CLICK_BLOCK) {
                guiManager.openGui(player);
                return;
            }
        }
        Block clickedBlock = event.getClickedBlock();
        if (action == Action.LEFT_CLICK_AIR) {
            String msg = ChatColor.AQUA + "現在のモード: " + ChatColor.BOLD + mode.getName();
            player.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(msg));
            return;
        }
        if (action == Action.LEFT_CLICK_BLOCK) {
            if (mode == BuildMode.AREA_SELECT || mode == BuildMode.AREA_DELETE || mode == BuildMode.AREA_PLACEMENT) {
                if (clickedBlock != null) {
                    settingsManager.setPos1(player.getUniqueId(), clickedBlock.getLocation());
                    plugin.getPreviewSync().sync(player);
                    player.sendMessage(ChatColor.LIGHT_PURPLE + "始点(Pos1)を設定: " + formatLoc(clickedBlock));
                    plugin.getLogger().info(player.getName() + " set Pos1 at " + formatLoc(clickedBlock));
                }
            }
            return;
        }
        if (action == Action.RIGHT_CLICK_BLOCK || action == Action.RIGHT_CLICK_AIR) {
            if (mode == BuildMode.AREA_SELECT || mode == BuildMode.AREA_DELETE || mode == BuildMode.AREA_PLACEMENT) {
                boolean shouldExecute = false;
                if (action == Action.RIGHT_CLICK_AIR) {
                    if (settingsManager.getPos2(player.getUniqueId()) != null) {
                        shouldExecute = true;
                    } else {
                        player.sendMessage(ChatColor.RED + "先にブロックを右クリックして終点(Pos2)を設定してください。");
                        return;
                    }
                } else if (clickedBlock != null) {
                    Location currentPos2 = settingsManager.getPos2(player.getUniqueId());
                    Location clickedLoc = clickedBlock.getLocation();
                    if (currentPos2 != null && currentPos2.equals(clickedLoc)) {
                        shouldExecute = true;
                    } else {
                        settingsManager.setPos2(player.getUniqueId(), clickedLoc);
                        plugin.getPreviewSync().sync(player);
                        player.sendMessage(ChatColor.LIGHT_PURPLE + "終点(Pos2)を設定: " + formatLoc(clickedBlock));
                        player.spigot().sendMessage(ChatMessageType.ACTION_BAR,
                                new TextComponent(ChatColor.YELLOW + "" + ChatColor.BOLD + "空気を右クリック" + ChatColor.YELLOW + "または" + ChatColor.BOLD + "同じブロックを右クリックして確定"));
                        plugin.getLogger().info(player.getName() + " set Pos2 at " + formatLoc(clickedBlock));
                        return;
                    }
                }
                if (shouldExecute) {
                    Location pos1 = settingsManager.getPos1(player.getUniqueId());
                    Location pos2 = settingsManager.getPos2(player.getUniqueId());
                    if (pos1 == null || pos2 == null || !pos1.getWorld().equals(pos2.getWorld())) {
                        player.sendMessage(ChatColor.RED + "範囲が無効です。始点(Pos1)を確認してください。");
                        return;
                    }
                    if (mode == BuildMode.AREA_SELECT) {
                        org.bukkit.block.BlockFace targetFace = data.nextAlignment();
                        plugin.getPreviewSync().sync(player);
                        player.sendMessage(ChatColor.GREEN + "向きの整列を実行します: " + targetFace);
                        buildProcess.executeAlignment(player, pos1, pos2, targetFace);
                    } else if (mode == BuildMode.AREA_DELETE) {
                        guiManager.openConfirmGui(player);
                    } else if (mode == BuildMode.AREA_PLACEMENT) {
                        buildProcess.executeAreaPlacement(player, pos1, pos2);
                    }
                }
            }
            else if (mode == BuildMode.DEBUG_STICK) {
                if (clickedBlock != null) buildProcess.executeDebugRotate(player, clickedBlock);
            }
            else {
                if (clickedBlock != null) {
                    buildProcess.executeBuild(player, clickedBlock, event.getBlockFace(), data.getBuildAmount(), mode);
                }
            }
        }
    }

    private String formatLoc(Block block) {
        return String.format("[%d, %d, %d]", block.getX(), block.getY(), block.getZ());
    }
}
