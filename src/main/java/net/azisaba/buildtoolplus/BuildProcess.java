package net.azisaba.buildtoolplus;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;
import org.bukkit.block.data.Orientable;
import org.bukkit.block.data.Rotatable;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.*;
import java.util.stream.Collectors;

public class BuildProcess {

    private final BuildToolPlus plugin;
    private final HistoryManager historyManager;
    private final SettingsManager settingsManager;
    private final ToolManager toolManager;

    public BuildProcess(BuildToolPlus plugin, HistoryManager historyManager, SettingsManager settingsManager, ToolManager toolManager) {
        this.plugin = plugin;
        this.historyManager = historyManager;
        this.settingsManager = settingsManager;
        this.toolManager = toolManager;
    }

    private void logAction(Player player, String action, String details) {
        plugin.getLogger().info(String.format("[BuildLog] Player: %s | Action: %s | %s", player.getName(), action, details));
    }

    public void executeBuild(Player player, Block clickedBlock, BlockFace face, int amount, BuildMode mode) {
        if (mode == BuildMode.SQUARE) {
            int maxSquareRange = plugin.getMaxSquareRange();
            if (!player.hasPermission("buildtool.bypasslimit") && amount > maxSquareRange) {
                amount = maxSquareRange;
                settingsManager.getPlayerData(player.getUniqueId()).setBuildAmount(amount);
                player.sendMessage(ChatColor.YELLOW + "正方形設置の範囲は最大 " + maxSquareRange + " です。");
            }
        }
        final Material targetMaterial = clickedBlock.getType();
        final GameMode gameMode = player.getGameMode();
        final Location centerLocation = clickedBlock.getLocation();
        final boolean replaceMode = settingsManager.getPlayerData(player.getUniqueId()).isReplaceMode();
        final int placementAmount = amount;

        logAction(player, "Build Request", "Mode: " + mode.name() + ", Amount: " + amount + ", Material: " + targetMaterial + ", At: " + formatLoc(centerLocation) + ", Replace: " + replaceMode);

        final int modX = face.getModX();
        final int modY = face.getModY();
        final int modZ = face.getModZ();

        Vector direction = player.getLocation().getDirection();
        final int dirX = (Math.abs(direction.getX()) > 0.5) ? (direction.getX() > 0 ? 1 : -1) : 0;
        final int dirZ = (Math.abs(direction.getZ()) > 0.5) ? (direction.getZ() > 0 ? 1 : -1) : 0;

        float pitch = player.getLocation().getPitch();
        boolean isLookingDown = pitch > 60.0f;
        final int stepY = isLookingDown ? -1 : 1;

        new BukkitRunnable() {
            @Override
            public void run() {
                List<Location> locationsToBuild = new ArrayList<>();
                if (mode == BuildMode.LINE) {
                    for (int i = 1; i <= placementAmount; i++) {
                        locationsToBuild.add(centerLocation.clone().add(modX * i, modY * i, modZ * i));
                    }
                }
                else if (mode == BuildMode.SQUARE) {
                    int start, end;
                    if (placementAmount % 2 != 0) {
                        int radius = (placementAmount - 1) / 2;
                        start = -radius;
                        end = radius;
                    } else {
                        int half = placementAmount / 2;
                        start = -half;
                        end = half - 1;
                    }
                    Location baseLocation = centerLocation.clone();
                    if (settingsManager.getPlayerData(player.getUniqueId()).isSurfacePlacement()) {
                        baseLocation.add(modX, modY, modZ);
                    }
                    for (int a = start; a <= end; a++) {
                        for (int b = start; b <= end; b++) {
                            Location location = baseLocation.clone();
                            if (modY != 0) location.add(a, 0, b);
                            else if (modX != 0) location.add(0, b, a);
                            else if (modZ != 0) location.add(a, b, 0);
                            locationsToBuild.add(location);
                        }
                    }
                }
                else if (mode == BuildMode.DIAGONAL) {
                    for (int i = 1; i <= placementAmount; i++) {
                        double x = dirX * i;
                        double z = dirZ * i;
                        double y = stepY * i;
                        locationsToBuild.add(centerLocation.clone().add(x, y, z));
                    }
                }
                new BukkitRunnable() {
                    @Override
                    public void run() {
                        startPlacementQueue(player, locationsToBuild, targetMaterial, gameMode, replaceMode);
                    }
                }.runTask(plugin);
            }
        }.runTaskAsynchronously(plugin);
    }

    public void executeAreaPlacement(Player player, Location pos1, Location pos2) {
        ItemStack mainHandItem = player.getInventory().getItemInMainHand();
        ItemStack offHandItem = player.getInventory().getItemInOffHand();
        ItemStack blockSource;

        if (toolManager.isBuildingTool(mainHandItem)) {
            blockSource = offHandItem;
        } else if (toolManager.isBuildingTool(offHandItem)) {
            blockSource = mainHandItem;
        } else {
            player.sendMessage(ChatColor.RED + "ツールをどちらかの手に持ってください。");
            return;
        }

        if (blockSource == null || blockSource.getType() == Material.AIR || !blockSource.getType().isBlock()) {
            player.sendMessage(ChatColor.RED + "設置するブロックをどちらかの手に持ってください。");
            return;
        }

        final Material targetMaterial = blockSource.getType();
        final GameMode gameMode = player.getGameMode();
        final boolean replaceMode = settingsManager.getPlayerData(player.getUniqueId()).isReplaceMode();
        logAction(player, "Area Placement", "From: " + formatLoc(pos1) + ", To: " + formatLoc(pos2) + ", Material: " + targetMaterial + ", Replace: " + replaceMode);

        new BukkitRunnable() {
            @Override
            public void run() {
                List<Location> locationsToBuild = new ArrayList<>();
                int minX = Math.min(pos1.getBlockX(), pos2.getBlockX());
                int maxX = Math.max(pos1.getBlockX(), pos2.getBlockX());
                int minY = Math.min(pos1.getBlockY(), pos2.getBlockY());
                int maxY = Math.max(pos1.getBlockY(), pos2.getBlockY());
                int minZ = Math.min(pos1.getBlockZ(), pos2.getBlockZ());
                int maxZ = Math.max(pos1.getBlockZ(), pos2.getBlockZ());
                long volume = (long)(maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);

                if (!player.hasPermission("buildtool.bypasslimit") && volume > plugin.getBlockLimit("area_placement")) {
                    player.sendMessage(ChatColor.RED + "範囲が広すぎます！(上限: " + plugin.getBlockLimit("area_placement") + "ブロック)");
                    return;
                }

                for (int x = minX; x <= maxX; x++) {
                    for (int y = minY; y <= maxY; y++) {
                        for (int z = minZ; z <= maxZ; z++) {
                            locationsToBuild.add(new Location(pos1.getWorld(), x, y, z));
                        }
                    }
                }
                new BukkitRunnable() {
                    @Override
                    public void run() {
                        startPlacementQueue(player, locationsToBuild, targetMaterial, gameMode, replaceMode);
                    }
                }.runTask(plugin);
            }
        }.runTaskAsynchronously(plugin);
    }

    public boolean executeTemplatePlacement(Player player, TemplateSnapshot snapshot, Block clickedBlock, BlockFace face) {
        if (snapshot == null || clickedBlock == null || face == null) {
            return false;
        }

        final Location anchor = clickedBlock.getLocation().add(face.getModX(), face.getModY(), face.getModZ());
        final GameMode gameMode = player.getGameMode();
        final boolean replaceMode = settingsManager.getPlayerData(player.getUniqueId()).isReplaceMode();
        final int limit = plugin.getBlockLimit("template_placement");

        if (!player.hasPermission("buildtool.bypasslimit") && snapshot.getBlockCount() > limit) {
            player.sendMessage(ChatColor.RED + "テンプレートが大きすぎます！(上限: " + limit + "ブロック)");
            return false;
        }

        List<TemplatePlaceTask> tasks = new ArrayList<>();
        for (TemplateBlock templateBlock : snapshot.getBlocks()) {
            Location target = anchor.clone().add(templateBlock.getOffsetX(), templateBlock.getOffsetY(), templateBlock.getOffsetZ());
            try {
                BlockData blockData = Bukkit.createBlockData(templateBlock.getBlockData());
                tasks.add(new TemplatePlaceTask(target, blockData));
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("無効なBlockDataをスキップ: " + templateBlock.getBlockData());
            }
        }

        if (tasks.isEmpty()) {
            player.sendMessage(ChatColor.RED + "テンプレートのブロックデータが無効です。");
            return false;
        }

        logAction(player, "Template Placement", "Template: " + snapshot.getName() + ", Anchor: " + formatLoc(anchor) + ", Replace: " + replaceMode);
        startTemplatePlacementQueue(player, tasks, gameMode, replaceMode);
        return true;
    }

    public void executeRegionClear(Player player, Location pos1, Location pos2) {
        final GameMode gameMode = player.getGameMode();
        logAction(player, "Region Clear", "From: " + formatLoc(pos1) + ", To: " + formatLoc(pos2));
        new BukkitRunnable() {
            @Override
            public void run() {
                List<Location> locationsToClear = new ArrayList<>();
                int minX = Math.min(pos1.getBlockX(), pos2.getBlockX());
                int maxX = Math.max(pos1.getBlockX(), pos2.getBlockX());
                int minY = Math.min(pos1.getBlockY(), pos2.getBlockY());
                int maxY = Math.max(pos1.getBlockY(), pos2.getBlockY());
                int minZ = Math.min(pos1.getBlockZ(), pos2.getBlockZ());
                int maxZ = Math.max(pos1.getBlockZ(), pos2.getBlockZ());
                long volume = (long)(maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);

                if (!player.hasPermission("buildtool.bypasslimit") && volume > plugin.getBlockLimit("area_delete")) {
                    player.sendMessage(ChatColor.RED + "範囲が広すぎます！(上限: " + plugin.getBlockLimit("area_delete") + "ブロック)");
                    return;
                }

                for (int x = minX; x <= maxX; x++) {
                    for (int y = minY; y <= maxY; y++) {
                        for (int z = minZ; z <= maxZ; z++) {
                            locationsToClear.add(new Location(pos1.getWorld(), x, y, z));
                        }
                    }
                }
                new BukkitRunnable() {
                    @Override
                    public void run() {
                        startPlacementQueue(player, locationsToClear, Material.AIR, gameMode, true);
                    }
                }.runTask(plugin);
            }
        }.runTaskAsynchronously(plugin);
    }

    public void executeDebugRotate(Player player, Block clickedBlock) {
        if (clickedBlock.getType() == Material.AIR) return;
        final Location loc = clickedBlock.getLocation();
        logAction(player, "Debug Rotate", "Block: " + clickedBlock.getType() + " at " + formatLoc(loc));
        final BlockData originalData = clickedBlock.getBlockData().clone();
        BlockData newData = originalData.clone();
        boolean changed = false;
        try {
            if (newData instanceof Directional) {
                Directional dir = (Directional) newData;
                List<BlockFace> facesToCycle;

                if (newData instanceof org.bukkit.block.data.Bisected) {
                    facesToCycle = Arrays.asList(BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST);
                } else {
                    List<BlockFace> allSupportedFaces = new ArrayList<>(dir.getFaces());
                    allSupportedFaces.sort(Comparator.comparing(Enum::ordinal));
                    facesToCycle = allSupportedFaces;
                }

                BlockFace currentFace = dir.getFacing();
                int currentIndex = facesToCycle.indexOf(currentFace);

                if (currentIndex != -1) {
                    for (int i = 1; i <= facesToCycle.size(); i++) {
                        int nextIndex = (currentIndex + i) % facesToCycle.size();
                        BlockFace nextFace = facesToCycle.get(nextIndex);

                        if (dir.getFaces().contains(nextFace)) {
                            dir.setFacing(nextFace);
                            changed = true;

                            if (newData instanceof org.bukkit.block.data.Bisected && nextIndex < currentIndex) {
                                org.bukkit.block.data.Bisected bisected = (org.bukkit.block.data.Bisected) newData;
                                bisected.setHalf(bisected.getHalf() == org.bukkit.block.data.Bisected.Half.BOTTOM
                                        ? org.bukkit.block.data.Bisected.Half.TOP
                                        : org.bukkit.block.data.Bisected.Half.BOTTOM);
                            }
                            break;
                        }
                    }
                } else {
                    for (BlockFace face : facesToCycle) {
                        if (dir.getFaces().contains(face)) {
                            dir.setFacing(face);
                            changed = true;
                            break;
                        }
                    }
                }
            }
            else if (newData instanceof Orientable) {
                Orientable orientable = (Orientable) newData;
                List<Axis> validAxes = new ArrayList<>(orientable.getAxes());
                validAxes.sort(Comparator.comparing(Enum::ordinal));
                Axis nextAxis = getNextElement(validAxes, orientable.getAxis());
                orientable.setAxis(nextAxis);
                changed = true;
            }
            else if (newData instanceof Rotatable) {
                Rotatable rot = (Rotatable) newData;
                List<BlockFace> allRotations = Arrays.asList(
                        BlockFace.NORTH, BlockFace.NORTH_NORTH_EAST, BlockFace.NORTH_EAST, BlockFace.EAST_NORTH_EAST,
                        BlockFace.EAST, BlockFace.EAST_SOUTH_EAST, BlockFace.SOUTH_EAST, BlockFace.SOUTH_SOUTH_EAST,
                        BlockFace.SOUTH, BlockFace.SOUTH_SOUTH_WEST, BlockFace.SOUTH_WEST, BlockFace.WEST_SOUTH_WEST,
                        BlockFace.WEST, BlockFace.WEST_NORTH_WEST, BlockFace.NORTH_WEST, BlockFace.NORTH_NORTH_WEST
                );
                BlockFace current = rot.getRotation();
                BlockFace nextRotation = allRotations.contains(current)
                        ? getNextElement(allRotations, current)
                        : BlockFace.NORTH;
                rot.setRotation(nextRotation);
                changed = true;
            }
        } catch (Exception e) {
            return;
        }
        if (!changed || newData.matches(originalData)) return;
        List<ModifyTask> tasks = Collections.singletonList(new ModifyTask(loc, newData));
        startModifyQueue(player, tasks);
    }

    private <T> T getNextElement(List<T> list, T current) {
        int index = list.indexOf(current);
        if (index == -1) {
            return list.get(0);
        }
        int nextIndex = (index + 1) % list.size();
        return list.get(nextIndex);
    }

    public void executeAlignment(Player player, Location pos1, Location pos2, BlockFace targetFace) {
        final World world = pos1.getWorld();
        logAction(player, "Alignment", "From: " + formatLoc(pos1) + ", To: " + formatLoc(pos2) + ", Face: " + targetFace);
        new BukkitRunnable() {
            @Override
            public void run() {
                List<Location> locations = new ArrayList<>();
                int minX = Math.min(pos1.getBlockX(), pos2.getBlockX());
                int maxX = Math.max(pos1.getBlockX(), pos2.getBlockX());
                int minY = Math.min(pos1.getBlockY(), pos2.getBlockY());
                int maxY = Math.max(pos1.getBlockY(), pos2.getBlockY());
                int minZ = Math.min(pos1.getBlockZ(), pos2.getBlockZ());
                int maxZ = Math.max(pos1.getBlockZ(), pos2.getBlockZ());
                long volume = (long)(maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);

                if (!player.hasPermission("buildtool.bypasslimit") && volume > plugin.getBlockLimit("area_select")) {
                    player.sendMessage(ChatColor.RED + "指定範囲が広すぎます (上限" + plugin.getBlockLimit("area_select") + "ブロック)");
                    return;
                }

                for (int x = minX; x <= maxX; x++) {
                    for (int y = minY; y <= maxY; y++) {
                        for (int z = minZ; z <= maxZ; z++) {
                            locations.add(new Location(world, x, y, z));
                        }
                    }
                }
                new BukkitRunnable() {
                    @Override
                    public void run() {
                        startAlignmentQueue(player, locations, targetFace);
                    }
                }.runTask(plugin);
            }
        }.runTaskAsynchronously(plugin);
    }

    private static class ModifyTask {
        Location loc;
        BlockData newData;
        public ModifyTask(Location loc, BlockData newData) { this.loc = loc; this.newData = newData; }
    }

    private static class TemplatePlaceTask {
        Location loc;
        BlockData data;

        TemplatePlaceTask(Location loc, BlockData data) {
            this.loc = loc;
            this.data = data;
        }
    }

    private void startModifyQueue(Player player, List<ModifyTask> tasks) {
        HistoryManager.EditSession session = new HistoryManager.EditSession();
        boolean undoOn = settingsManager.getPlayerData(player.getUniqueId()).isUndoEnabled();
        for (ModifyTask task : tasks) {
            Block block = task.loc.getBlock();
            if (undoOn) session.oldStates.put(task.loc, block.getBlockData().clone());
            block.setBlockData(task.newData);
            if (undoOn) session.newStates.put(task.loc, block.getBlockData().clone());
        }
        if (undoOn) historyManager.saveHistory(player.getUniqueId(), session);
        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 0.5f, 2.0f);
    }

    private void startAlignmentQueue(Player player, List<Location> locations, BlockFace targetFace) {
        final int BLOCKS_PER_TICK = 150;
        final HistoryManager.EditSession session = new HistoryManager.EditSession();
        final Queue<Location> queue = new ArrayDeque<>(locations);
        final boolean undoOn = settingsManager.getPlayerData(player.getUniqueId()).isUndoEnabled();
        new BukkitRunnable() {
            @Override
            public void run() {
                if (!player.isOnline()) { this.cancel(); return; }
                int processed = 0;
                while (!queue.isEmpty() && processed < BLOCKS_PER_TICK) {
                    Location loc = queue.poll();
                    Block block = loc.getBlock();
                    BlockData data = block.getBlockData();
                    boolean changed = false;

                    if (data instanceof Directional) {
                        Directional dir = (Directional) data;
                        if (dir.getFaces().contains(targetFace) && dir.getFacing() != targetFace) {
                            dir.setFacing(targetFace); changed = true;
                        }
                    } else if (data instanceof Orientable) {
                        Orientable orientable = (Orientable) data;
                        Axis targetAxis = convertFaceToAxis(targetFace);
                        if (orientable.getAxes().contains(targetAxis) && orientable.getAxis() != targetAxis) {
                            orientable.setAxis(targetAxis); changed = true;
                        }
                    } else if (data instanceof Rotatable) {
                        Rotatable rot = (Rotatable) data;
                        if (rot.getRotation() != targetFace) {
                            rot.setRotation(targetFace); changed = true;
                        }
                    }

                    if (changed) {
                        if (undoOn) session.oldStates.put(loc, block.getBlockData().clone());
                        block.setBlockData(data);
                        if (undoOn) session.newStates.put(loc, data.clone());
                    }
                    processed++;
                }

                if (queue.isEmpty()) {
                    if (undoOn && !session.oldStates.isEmpty()) {
                        historyManager.saveHistory(player.getUniqueId(), session);
                    }
                    if (!session.oldStates.isEmpty() || !undoOn) {
                         player.sendMessage(ChatColor.GREEN + "整列が完了しました: " + targetFace.name());
                    } else {
                        player.sendMessage(ChatColor.YELLOW + "変更可能なブロックがありませんでした。");
                    }
                    this.cancel();
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    private Axis convertFaceToAxis(BlockFace face) {
        switch (face) {
            case NORTH:
            case SOUTH:
                return Axis.Z;
            case EAST:
            case WEST:
                return Axis.X;
            case UP:
            case DOWN:
                return Axis.Y;
            default:
                return Axis.Y;
        }
    }

    private void startPlacementQueue(Player player, List<Location> locations, Material material, GameMode gameMode, boolean replace) {
        final int BLOCKS_PER_TICK = 100;
        final HistoryManager.EditSession session = new HistoryManager.EditSession();
        final Queue<Location> queue = new ArrayDeque<>(locations);
        final boolean undoOn = settingsManager.getPlayerData(player.getUniqueId()).isUndoEnabled();
        new BukkitRunnable() {
            @Override
            public void run() {
                if (!player.isOnline()) { this.cancel(); return; }
                int processed = 0;
                while (!queue.isEmpty() && processed < BLOCKS_PER_TICK) {
                    Location loc = queue.poll();
                    Block block = loc.getBlock();

                    if (!replace && block.getType() != Material.AIR && !block.isLiquid()) {
                        continue;
                    }
                    if (block.getType() == material) {
                        continue;
                    }

                    if (material != Material.AIR && gameMode != GameMode.CREATIVE) {
                        if (!removeItem(player, material)) {
                            player.sendMessage(ChatColor.RED + "設置できるブロックがありません！");
                            if (undoOn && !session.oldStates.isEmpty()) historyManager.saveHistory(player.getUniqueId(), session);
                            this.cancel();
                            return;
                        }
                    }
                    if (undoOn) session.oldStates.put(loc, block.getBlockData().clone());
                    block.setType(material, false);
                    if (undoOn) session.newStates.put(loc, block.getBlockData().clone());
                    processed++;
                }
                if (queue.isEmpty()) {
                    if (undoOn && !session.oldStates.isEmpty()) {
                        historyManager.saveHistory(player.getUniqueId(), session);
                    }
                    if (!session.oldStates.isEmpty() || !undoOn) {
                        String msg = (material == Material.AIR) ? "削除が完了しました" : "設置が完了しました";
                        player.sendMessage(ChatColor.GREEN + msg + ": " + session.newStates.size() + "ブロック");
                        player.playSound(player.getLocation(), Sound.BLOCK_STONE_PLACE, 1f, 1f);
                    } else {
                        player.sendMessage(ChatColor.YELLOW + "設置可能な場所がありませんでした。");
                    }
                    this.cancel();
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    private void startTemplatePlacementQueue(Player player, List<TemplatePlaceTask> tasks, GameMode gameMode, boolean replace) {
        final int BLOCKS_PER_TICK = 100;
        final HistoryManager.EditSession session = new HistoryManager.EditSession();
        final Queue<TemplatePlaceTask> queue = new ArrayDeque<>(tasks);
        final boolean undoOn = settingsManager.getPlayerData(player.getUniqueId()).isUndoEnabled();

        new BukkitRunnable() {
            @Override
            public void run() {
                if (!player.isOnline()) {
                    this.cancel();
                    return;
                }

                int processed = 0;
                while (!queue.isEmpty() && processed < BLOCKS_PER_TICK) {
                    TemplatePlaceTask task = queue.poll();
                    Block block = task.loc.getBlock();
                    Material targetMaterial = task.data.getMaterial();

                    if (!replace && block.getType() != Material.AIR && !block.isLiquid()) {
                        continue;
                    }

                    if (block.getBlockData().matches(task.data)) {
                        continue;
                    }

                    if (gameMode != GameMode.CREATIVE && targetMaterial != Material.AIR) {
                        if (!removeItem(player, targetMaterial)) {
                            player.sendMessage(ChatColor.RED + "設置できるブロックが不足しています！");
                            if (undoOn && !session.oldStates.isEmpty()) {
                                historyManager.saveHistory(player.getUniqueId(), session);
                            }
                            this.cancel();
                            return;
                        }
                    }

                    if (undoOn) {
                        session.oldStates.put(task.loc, block.getBlockData().clone());
                    }
                    block.setBlockData(task.data, false);
                    if (undoOn) {
                        session.newStates.put(task.loc, block.getBlockData().clone());
                    }
                    processed++;
                }

                if (queue.isEmpty()) {
                    if (undoOn && !session.oldStates.isEmpty()) {
                        historyManager.saveHistory(player.getUniqueId(), session);
                    }
                    if (!session.oldStates.isEmpty() || !undoOn) {
                        player.sendMessage(ChatColor.GREEN + "テンプレート設置が完了しました: " + session.newStates.size() + "ブロック");
                        player.playSound(player.getLocation(), Sound.BLOCK_STONE_PLACE, 1f, 1f);
                    } else {
                        player.sendMessage(ChatColor.YELLOW + "設置可能な場所がありませんでした。");
                    }
                    this.cancel();
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    public void performUndo(Player player) {
        HistoryManager.EditSession session = historyManager.undo(player.getUniqueId());
        if (session == null) {
            player.sendMessage(ChatColor.RED + "Undoできる履歴がありません。");
            return;
        }
        logAction(player, "Undo", "Reverting " + session.oldStates.size() + " block changes.");
        restoreBlocks(player, session.oldStates, ChatColor.GREEN + "Undo操作が完了しました。");
    }

    public void performRedo(Player player) {
        HistoryManager.EditSession session = historyManager.redo(player.getUniqueId());
        if (session == null) {
            player.sendMessage(ChatColor.RED + "Redoできる履歴がありません");
            return;
        }
        logAction(player, "Redo", "Re-applying " + session.newStates.size() + " block changes.");
        restoreBlocks(player, session.newStates, ChatColor.GREEN + "Redo操作が完了しました。");
    }

    private void restoreBlocks(Player player, Map<Location, BlockData> states, String completionMessage) {
        final int BLOCKS_PER_TICK = 100;
        final Iterator<Map.Entry<Location, BlockData>> iterator = states.entrySet().iterator();

        new BukkitRunnable() {
            @Override
            public void run() {
                int processed = 0;
                while (iterator.hasNext() && processed < BLOCKS_PER_TICK) {
                    Map.Entry<Location, BlockData> entry = iterator.next();
                    entry.getKey().getBlock().setBlockData(entry.getValue());
                    processed++;
                }

                if (!iterator.hasNext()) {
                    player.sendMessage(completionMessage);
                    player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 0.5f, 2f);
                    this.cancel();
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    private boolean removeItem(Player player, Material mat) {
        ItemStack[] contents = player.getInventory().getContents();
        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack is = contents[slot];
            if (is == null) {
                continue;
            }
            ItemStack updatedStorageBox = StorageBoxCompat.consumeMatchingItem(is, new ItemStack(mat));
            if (updatedStorageBox != null) {
                player.getInventory().setItem(slot, updatedStorageBox);
                return true;
            }
            if (is.getType() == mat && is.getAmount() > 0) {
                is.setAmount(is.getAmount() - 1);
                return true;
            }
        }
        return false;
    }

    private String formatLoc(Location loc) {
        return String.format("[%s: %d, %d, %d]", loc.getWorld().getName(), loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
    }
}
