package net.azisaba.buildtoolplus;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public class TemplateListHolder implements InventoryHolder {
    private final int page;

    public TemplateListHolder(int page) {
        this.page = page;
    }

    public int getPage() {
        return page;
    }

    @Override
    public Inventory getInventory() {
        return null;
    }
}

