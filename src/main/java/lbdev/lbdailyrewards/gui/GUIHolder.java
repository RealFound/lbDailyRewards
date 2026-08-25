package lbdev.lbdailyrewards.gui;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;

public class GUIHolder implements InventoryHolder {

    private Inventory inventory;
    private final GUIType type;
    private final int page;

    public enum GUIType {
        MAIN_REWARDS
    }

    public GUIHolder(GUIType type, int page) {
        this.type = type;
        this.page = page;
    }

    @Override
    public @NotNull Inventory getInventory() {
        if (inventory == null) throw new IllegalStateException("GUIHolder inventory set edilmedi!");
        return inventory;
    }

    public void setInventory(Inventory inventory) { this.inventory = inventory; }
    public GUIType getType() { return type; }
    public int getPage() { return page; }
}
