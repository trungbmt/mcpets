package fr.nocsy.mcpets.data.inventories;

import java.util.UUID;

import lombok.Getter;

import org.jetbrains.annotations.NotNull;

import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import fr.nocsy.mcpets.data.Pet;
import fr.nocsy.mcpets.data.Items;
import fr.nocsy.mcpets.data.config.Language;
import fr.nocsy.mcpets.data.config.GlobalConfig;

public class PetInteractionMenu {

    @Getter
    private static final String title = Language.INVENTORY_PETS_MENU_INTERACTIONS.getMessage();

    @Getter
    private final Inventory inventory;

    public PetInteractionMenu(@NotNull final Pet pet, final UUID owner) {
        // If the taming is incomplete then there is no pet menu available
        if (pet.getTamingProgress() < 1) {
            inventory = null;
            return;
        }
        pet.setOwner(owner);
        inventory = new PetInventoryHolder(9, title, PetInventoryHolder.Type.PET_INTERACTION_MENU).getInventory();

        if (GlobalConfig.getInstance().isActivateBackMenuIcon())
            inventory.setItem(0, Items.PETMENU.getItem());
        if (GlobalConfig.getInstance().isPetLootEnabled()) {
            if (pet.isLootAllowed()) {
                inventory.setItem(1, buildAutoLootItem(pet));
            } else {
                inventory.setItem(1, buildLootNotAllowedItem());
            }
        }
        if (pet.hasSkins())
            inventory.setItem(2, Items.SKINS.getItem());
        if (GlobalConfig.getInstance().isNameable())
            inventory.setItem(3, Items.RENAME.getItem());
        inventory.setItem(5, Items.EQUIPMENT.getItem());
        if (GlobalConfig.getInstance().isMountable() && pet.isMountable())
            inventory.setItem(6, Items.MOUNT.getItem());
        else
            inventory.setItem(6, buildUnmountableItem());
        if (pet.getInventorySize() > 0)
            inventory.setItem(7, Items.INVENTORY.getItem());
        else
            inventory.setItem(7, buildEmptyInventoryItem());
        inventory.setItem(4, pet.buildItem(Items.petInfo(pet), true));
    }

    public static final String AUTOLOOT_TAG = "mcpets_autoloot_toggle";
    public static final String AUTOLOOT_DISABLED_TAG = "mcpets_autoloot_disabled";

    private ItemStack buildAutoLootItem(Pet pet) {
        boolean enabled = pet.isLootEnabled();
        ItemStack item = new ItemStack(enabled ? org.bukkit.Material.HOPPER : org.bukkit.Material.MINECART);
        org.bukkit.inventory.meta.ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            double speed = pet.getLootSpeedMultiplier() > 0 ? pet.getLootSpeedMultiplier() : 2.0;
            if (enabled) {
                meta.displayName(fr.nocsy.mcpets.utils.Utils.toComponent("§6§lNhặt Đồ Tự Động §a[BẬT]"));
                meta.lore(fr.nocsy.mcpets.utils.Utils.toComponents(
                    "§7Trạng thái: §a✔ Đang kích hoạt\n" +
                    "§7Linh thú sẽ tự động chạy lại nhặt\n" +
                    "§7vật phẩm rơi xung quanh cho bạn.\n" +
                    "\n" +
                    "§e▶ Tốc độ nhặt: §a" + speed + "x\n" +
                    "\n" +
                    "§e▶ Nhấp chuột để §cTẮT §etính năng này!"
                ));
            } else {
                meta.displayName(fr.nocsy.mcpets.utils.Utils.toComponent("§6§lNhặt Đồ Tự Động §c[TẮT]"));
                meta.lore(fr.nocsy.mcpets.utils.Utils.toComponents(
                    "§7Trạng thái: §c✖ Đang tắt\n" +
                    "§7Linh thú sẽ không nhặt đồ rơi trên sàn.\n" +
                    "\n" +
                    "§e▶ Tốc độ nhặt: §a" + speed + "x\n" +
                    "\n" +
                    "§e▶ Nhấp chuột để §aBẬT §etính năng này!"
                ));
            }
            fr.nocsy.mcpets.utils.PDCTag.set(meta, AUTOLOOT_TAG);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack buildLootNotAllowedItem() {
        ItemStack item = new ItemStack(org.bukkit.Material.MINECART);
        org.bukkit.inventory.meta.ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(fr.nocsy.mcpets.utils.Utils.toComponent("§cNhặt Đồ Tự Động §7(Không hỗ trợ)"));
            meta.lore(fr.nocsy.mcpets.utils.Utils.toComponents(
                "§7Linh thú này §ckhông hỗ trợ §7tính năng tự động nhặt đồ.\n" +
                "§7Chỉ một số loài linh thú đặc biệt mới có khả năng này!"
            ));
            fr.nocsy.mcpets.utils.PDCTag.set(meta, AUTOLOOT_DISABLED_TAG);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack buildUnmountableItem() {
        ItemStack item = Items.MOUNT.getItem().clone();
        org.bukkit.inventory.meta.ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(fr.nocsy.mcpets.utils.Utils.toComponent("§cCưỡi Pet §7(Không thể cưỡi)"));
            meta.lore(fr.nocsy.mcpets.utils.Utils.toComponents(
                "§7Linh thú này §ckhông hỗ trợ cưỡi§7.\n" +
                "§7Chỉ những linh thú có yên cưỡi mới có thể cưỡi được."
            ));
            fr.nocsy.mcpets.utils.PDCTag.set(meta, Items.MOUNT.getLocalizedName());
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack buildEmptyInventoryItem() {
        ItemStack item = Items.INVENTORY.getItem().clone();
        org.bukkit.inventory.meta.ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(fr.nocsy.mcpets.utils.Utils.toComponent("§cRương Linh Thú §7(Chưa có Túi)"));
            meta.lore(fr.nocsy.mcpets.utils.Utils.toComponents(
                "§7Linh thú chưa được trang bị §fTúi Linh Thú (Bag)§7.\n" +
                "§eTrang bị Túi Linh Thú ở menu Trang Bị để mở rương!"
            ));
            fr.nocsy.mcpets.utils.PDCTag.set(meta, Items.INVENTORY.getLocalizedName());
            item.setItemMeta(meta);
        }
        return item;
    }

    public void open(final Player p) {
        if (inventory != null) p.openInventory(inventory);
    }

}
