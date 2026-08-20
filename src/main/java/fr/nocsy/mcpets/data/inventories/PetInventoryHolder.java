package fr.nocsy.mcpets.data.inventories;

import lombok.Getter;

import org.jetbrains.annotations.NotNull;

import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.InventoryHolder;

import fr.nocsy.mcpets.utils.Utils;

public class PetInventoryHolder implements InventoryHolder {
    private final Inventory inventory;
    @Getter
    private final Type type;

    public PetInventoryHolder(int size, @NotNull final Type type) {
        if (size <= 0) size = 9;
        while (size % 9 != 0 && size < 54) size++;
        size = Math.min(54, Math.max(9, size));
        this.inventory = Bukkit.createInventory(this, size);
        this.type = type;
    }

    public PetInventoryHolder(int size, @NotNull final String title, @NotNull final Type type) {
        if (size <= 0) size = 9;
        while (size % 9 != 0 && size < 54) size++;
        size = Math.min(54, Math.max(9, size));
        this.inventory = Bukkit.createInventory(this, size, Utils.toComponent(title));
        this.type = type;
    }

    public PetInventoryHolder(final InventoryType inventoryType, @NotNull final String title, @NotNull final Type type) {
        this.inventory = Bukkit.createInventory(this, inventoryType, Utils.toComponent(title));
        this.type = type;
    }

    @NotNull
    @Override
    public Inventory getInventory() {
        return this.inventory;
    }

    public enum Type {
        CATEGORIES_MENU,
        CATEGORY_MENU,
        EDITOR_MENU,
        MOUNT_MENU,
        MOUNT_INTERACTION_MENU,
        PET_INTERACTION_MENU,
        PET_INVENTORY_MENU,
        PET_MENU,
        PET_SKINS_MENU,
        PET_EQUIPMENT_MENU,
    }
}
