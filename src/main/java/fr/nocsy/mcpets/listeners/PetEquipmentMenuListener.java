package fr.nocsy.mcpets.listeners;

import fr.nocsy.mcpets.data.Pet;
import fr.nocsy.mcpets.data.config.FormatArg;
import fr.nocsy.mcpets.data.config.Language;
import fr.nocsy.mcpets.data.inventories.PetEquipmentMenu;
import fr.nocsy.mcpets.data.inventories.PetInteractionMenu;
import fr.nocsy.mcpets.data.inventories.PetInventoryHolder;
import fr.nocsy.mcpets.data.livingpets.PetEquipment;
import fr.nocsy.mcpets.utils.PDCTag;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.Optional;

public class PetEquipmentMenuListener implements Listener {

    @EventHandler
    public void onInventoryClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player player)) return;
        Inventory topInv = e.getView().getTopInventory();
        if (!(topInv.getHolder() instanceof PetInventoryHolder holder)) return;
        if (holder.getType() != PetInventoryHolder.Type.PET_EQUIPMENT_MENU) return;

        // Block special click types that cause item duplication or hotbar bypasses
        if (e.isShiftClick() || e.getClick().name().contains("DOUBLE") || e.getClick().name().contains("NUMBER") || e.getClick().name().contains("SWAP")) {
            e.setCancelled(true);
            return;
        }

        int rawSlot = e.getRawSlot();

        // 1. Clicked outside top inventory
        if (rawSlot >= 9 || rawSlot < 0) {
            return;
        }

        // 2. Clicked inside the 9-slot top Equipment GUI
        // Always cancel default Bukkit event to prevent vanilla item placement/duplication
        e.setCancelled(true);

        // Slot 0: Back button
        if (rawSlot == 0) {
            Pet pet = Optional.ofNullable(Pet.getFromLastInteractedWith(player)).orElse(Pet.getFromLastOpInteractedWith(player));
            if (pet != null) {
                saveEquipmentFromInventory(topInv, player, pet);
                new PetInteractionMenu(pet, player.getUniqueId()).open(player);
            }
            return;
        }

        // Decorative background slots (1, 2, 6, 7, 8)
        if (rawSlot != 3 && rawSlot != 4 && rawSlot != 5) {
            return;
        }

        // Equipment slots: 3 (Rune), 4 (Charm), 5 (Pendant/Bag)
        ItemStack currentItem = topInv.getItem(rawSlot);
        ItemStack cursorItem = e.getCursor();

        boolean currentIsPlaceholder = isPlaceholder(currentItem);

        Pet pet = Optional.ofNullable(Pet.getFromLastInteractedWith(player)).orElse(Pet.getFromLastOpInteractedWith(player));

        // Safety Check for Bag slot (rawSlot == 5): Prevent unequipping/swapping if pet inventory contains items
        if (rawSlot == 5 && !currentIsPlaceholder) {
            if (!isPetInventoryEmpty(pet)) {
                Language.PET_BAG_HAS_ITEMS.sendMessage(player);
                return;
            }
        }

        // Case A: Player clicks with EMPTY cursor (Taking out equipped item or clicking placeholder)
        if (cursorItem == null || cursorItem.getType().isAir()) {
            if (currentIsPlaceholder) {
                return;
            }

            // Player is taking out their equipped item!
            e.setCursor(currentItem.clone());

            if (pet != null) {
                PetEquipment equip = PetEquipment.get(player.getUniqueId(), pet.getId());
                if (rawSlot == 3) equip.setRuneItem(null);
                else if (rawSlot == 4) equip.setCharmItem(null);
                else if (rawSlot == 5) equip.setPendantItem(null);

                equip.applyStatsToPet(pet);
                fr.nocsy.mcpets.data.sql.PlayerDataNoDatabase.get(player.getUniqueId()).save();

                PetEquipmentMenu menu = new PetEquipmentMenu(pet, player);
                topInv.setItem(rawSlot, menu.getInventory().getItem(rawSlot));
            } else {
                topInv.setItem(rawSlot, null);
            }
            return;
        }

        // Case B: Player clicks with AN ITEM on cursor (Equipping or Swapping)
        String mmoType = fr.nocsy.mcpets.compat.MMOItemsStatExtractor.getType(cursorItem);
        String expectedType = (rawSlot == 3) ? "PET_RUNE" : (rawSlot == 4) ? "PET_ARMOR" : "PET_BAG";

        boolean valid = false;
        if (mmoType != null) {
            if (rawSlot == 3 && (mmoType.equalsIgnoreCase("PET_RUNE") || mmoType.equalsIgnoreCase("RUNE"))) valid = true;
            if (rawSlot == 4 && (mmoType.equalsIgnoreCase("PET_ARMOR") || mmoType.equalsIgnoreCase("ARMOR") || mmoType.equalsIgnoreCase("PET_CHARM") || mmoType.equalsIgnoreCase("CHARM"))) valid = true;
            if (rawSlot == 5 && (mmoType.equalsIgnoreCase("PET_BAG") || mmoType.equalsIgnoreCase("BAG") || mmoType.equalsIgnoreCase("PET_PENDANT") || mmoType.equalsIgnoreCase("PENDANT"))) valid = true;
        }

        if (!valid) {
            Language.INVALID_EQUIPMENT_TYPE.sendMessageFormatted(player, new FormatArg("%type%", expectedType));
            return;
        }

        double reqLevel = fr.nocsy.mcpets.compat.MMOItemsStatExtractor.getRequiredLevel(cursorItem);
        if (reqLevel > 0) {
            int petLevel = (pet != null && pet.getPetStats() != null) ? pet.getPetStats().getCurrentLevelIndex() : 1;
            if (petLevel < reqLevel) {
                Language.INVALID_EQUIPMENT_LEVEL.sendMessageFormatted(player, new FormatArg("%level%", Integer.toString((int)reqLevel)));
                return;
            }
        }

        // Prepare single item to equip
        ItemStack itemToEquip = cursorItem.clone();
        itemToEquip.setAmount(1);

        // Adjust cursor
        if (cursorItem.getAmount() > 1) {
            cursorItem.setAmount(cursorItem.getAmount() - 1);
            e.setCursor(cursorItem);
        } else {
            if (currentIsPlaceholder) {
                e.setCursor(null);
            } else {
                e.setCursor(currentItem.clone());
            }
        }

        // Place into topInv
        topInv.setItem(rawSlot, itemToEquip);

        // Save equipment & update stats
        if (pet != null) {
            saveEquipmentFromInventory(topInv, player, pet);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent e) {
        if (!(e.getPlayer() instanceof Player player)) return;
        Inventory topInv = e.getInventory();
        if (!(topInv.getHolder() instanceof PetInventoryHolder holder)) return;
        if (holder.getType() != PetInventoryHolder.Type.PET_EQUIPMENT_MENU) return;

        Pet pet = Optional.ofNullable(Pet.getFromLastInteractedWith(player)).orElse(Pet.getFromLastOpInteractedWith(player));
        if (pet == null) return;

        saveEquipmentFromInventory(topInv, player, pet);
    }

    private void saveEquipmentFromInventory(Inventory topInv, Player player, Pet pet) {
        PetEquipment equip = PetEquipment.get(player.getUniqueId(), pet.getId());

        ItemStack rune = getItemOrNull(topInv.getItem(3), PetEquipmentMenu.RUNE_TAG);
        ItemStack charm = getItemOrNull(topInv.getItem(4), PetEquipmentMenu.CHARM_TAG);
        ItemStack pendant = getItemOrNull(topInv.getItem(5), PetEquipmentMenu.PENDANT_TAG);

        equip.setRuneItem(rune);
        equip.setCharmItem(charm);
        equip.setPendantItem(pendant);

        equip.applyStatsToPet(pet);
        fr.nocsy.mcpets.data.sql.PlayerDataNoDatabase.get(player.getUniqueId()).save();
    }

    private boolean isPlaceholder(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return false;
        String tag = PDCTag.get(item.getItemMeta());
        return tag != null && tag.startsWith("MCPetsEquip;");
    }

    private ItemStack getItemOrNull(ItemStack item, String placeholderTag) {
        if (item == null || item.getType().isAir()) return null;
        if (item.hasItemMeta()) {
            String tag = PDCTag.get(item.getItemMeta());
            if (placeholderTag.equals(tag)) return null;
        }
        return item;
    }

    private boolean isPetInventoryEmpty(Pet pet) {
        if (pet == null || pet.getOwner() == null) return true;
        fr.nocsy.mcpets.data.inventories.PetInventory inv = fr.nocsy.mcpets.data.inventories.PetInventory.get(pet);
        if (inv == null || inv.getInventory() == null) return true;
        for (ItemStack item : inv.getInventory().getContents()) {
            if (item != null && !item.getType().isAir()) {
                return false;
            }
        }
        return true;
    }
}
