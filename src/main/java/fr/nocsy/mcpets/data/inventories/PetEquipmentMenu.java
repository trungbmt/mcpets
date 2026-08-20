package fr.nocsy.mcpets.data.inventories;

import fr.nocsy.mcpets.data.Items;
import fr.nocsy.mcpets.data.Pet;
import fr.nocsy.mcpets.data.config.Language;
import fr.nocsy.mcpets.data.livingpets.PetEquipment;
import fr.nocsy.mcpets.utils.PDCTag;
import fr.nocsy.mcpets.utils.Utils;
import lombok.Getter;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

public class PetEquipmentMenu {

    public static final String RUNE_TAG = "MCPetsEquip;Rune";
    public static final String ARMOR_TAG = "MCPetsEquip;Armor";
    public static final String BAG_TAG = "MCPetsEquip;Bag";

    public static final String CHARM_TAG = ARMOR_TAG;
    public static final String PENDANT_TAG = BAG_TAG;

    @Getter
    private final Inventory inventory;
    @Getter
    private final Pet pet;

    public PetEquipmentMenu(Pet pet, Player player) {
        this.pet = pet;
        String title = Language.PET_EQUIPMENT_TITLE.getMessage();
        this.inventory = new PetInventoryHolder(9, title, PetInventoryHolder.Type.PET_EQUIPMENT_MENU).getInventory();

        PetEquipment equip = PetEquipment.get(player.getUniqueId(), pet.getId());

        ItemStack filler = Items.deco(Material.GRAY_STAINED_GLASS_PANE);

        for (int i = 0; i < 9; i++) {
            inventory.setItem(i, filler);
        }

        // Slot 0: Back to Interaction Menu (Very Left Side)
        inventory.setItem(0, Items.PETMENU.getItem());

        // Slot 3: Rune of Power
        ItemStack rune = equip.getRuneItem();
        if (rune == null || rune.getType().isAir()) {
            ItemStack placeholder = Items.EQUIPMENT_RUNE_SLOT.getItem().clone();
            ItemMeta meta = placeholder.getItemMeta();
            if (meta != null) {
                PDCTag.set(meta, RUNE_TAG);
                placeholder.setItemMeta(meta);
            }
            inventory.setItem(3, placeholder);
        } else {
            inventory.setItem(3, rune);
        }

        // Slot 4: Pet Armor
        ItemStack armor = equip.getArmorItem();
        if (armor == null || armor.getType().isAir()) {
            ItemStack placeholder = Items.EQUIPMENT_ARMOR_SLOT.getItem().clone();
            ItemMeta meta = placeholder.getItemMeta();
            if (meta != null) {
                PDCTag.set(meta, ARMOR_TAG);
                placeholder.setItemMeta(meta);
            }
            inventory.setItem(4, placeholder);
        } else {
            inventory.setItem(4, armor);
        }

        // Slot 5: Pet Bag
        ItemStack bag = equip.getBagItem();
        if (bag == null || bag.getType().isAir()) {
            ItemStack placeholder = Items.EQUIPMENT_BAG_SLOT.getItem().clone();
            ItemMeta meta = placeholder.getItemMeta();
            if (meta != null) {
                PDCTag.set(meta, BAG_TAG);
                placeholder.setItemMeta(meta);
            }
            inventory.setItem(5, placeholder);
        } else {
            inventory.setItem(5, bag);
        }
    }

    private ItemStack buildPlaceholder(Material fallbackMat, String itemModelKey, String name, List<String> lore, String tag) {
        ItemStack item = new ItemStack(Material.GOLD_NUGGET);

        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(Utils.toComponent(name));
            meta.lore(Utils.toComponents(String.join("\n", lore)));
            PDCTag.set(meta, tag);
            item.setItemMeta(meta);
        }
        if (itemModelKey != null && !itemModelKey.isEmpty()) {
            try {
                io.lumine.mythic.lib.gui.util.IconOptions iconOptions = new io.lumine.mythic.lib.gui.util.IconOptions(
                        Material.GOLD_NUGGET,
                        null,
                        itemModelKey,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null
                );
                iconOptions.applyToItemMeta(meta);
                item.setItemMeta(meta);
            } catch (Throwable ignored) {}
        }
        return item;
    }

    public void open(Player player) {
        if (inventory != null) player.openInventory(inventory);
    }
}
