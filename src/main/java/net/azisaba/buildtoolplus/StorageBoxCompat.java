package net.azisaba.buildtoolplus;

import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;
import xyz.acrylicstyle.storageBox.utils.StorageBox;

public final class StorageBoxCompat {
    private static final String STORAGE_BOX_PLUGIN = "StorageBox";

    private StorageBoxCompat() {}

    public static boolean isAvailable() {
        return Bukkit.getPluginManager().getPlugin(STORAGE_BOX_PLUGIN) != null;
    }

    public static ItemStack consumeMatchingItem(ItemStack candidate, ItemStack requiredItem) {
        if (!isAvailable() || candidate == null || requiredItem == null) {
            return null;
        }
        StorageBox storageBox = StorageBox.getStorageBox(candidate);
        if (storageBox == null) {
            return null;
        }
        if (!storageBox.isComponentItemStackSimilar(requiredItem) || storageBox.isEmpty()) {
            return null;
        }
        storageBox.decreaseAmount();
        return storageBox.getItemStack();
    }
}
