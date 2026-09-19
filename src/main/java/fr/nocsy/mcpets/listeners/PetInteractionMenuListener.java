package fr.nocsy.mcpets.listeners;

import java.util.UUID;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

import lombok.Getter;

import org.jetbrains.annotations.NotNull;

import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.inventory.InventoryClickEvent;

import fr.nocsy.mcpets.MCPets;
import fr.nocsy.mcpets.data.Pet;
import fr.nocsy.mcpets.data.Items;
import fr.nocsy.mcpets.PPermission;
import fr.nocsy.mcpets.utils.Utils;
import fr.nocsy.mcpets.utils.PDCTag;
import fr.nocsy.mcpets.data.PetSkin;
import fr.nocsy.mcpets.data.config.Language;
import fr.nocsy.mcpets.data.config.GlobalConfig;
import fr.nocsy.mcpets.data.PetDespawnReason;
import fr.nocsy.mcpets.data.config.FormatArg;
import fr.nocsy.mcpets.data.inventories.PetMenu;
import fr.nocsy.mcpets.data.inventories.PetInventory;
import fr.nocsy.mcpets.data.inventories.PetInventoryHolder;
import fr.nocsy.mcpets.data.inventories.PetInteractionMenu;

public class PetInteractionMenuListener implements Listener {

    @Getter
    private static final List<UUID> waitingForAnswer = new CopyOnWriteArrayList<>();

    public static void changeName(@NotNull final Player p) {
        if (!waitingForAnswer.contains(p.getUniqueId())) {
            waitingForAnswer.add(p.getUniqueId());
        }
        Language.TYPE_NAME_IN_CHAT.sendMessage(p);
        Language.IF_WISH_TO_REMOVE_NAME.sendMessageFormatted(p, new FormatArg("%tag%", Language.TAG_TO_REMOVE_NAME.getMessage()));
    }

    @Getter
    private static final List<UUID> mountingViaMenu = new CopyOnWriteArrayList<>();

    public static void mount(@NotNull final Player p, final Pet pet) {
        if (!pet.isMountable() || !GlobalConfig.getInstance().isMountable()) {
            Language.NOT_MOUNTABLE.sendMessage(p);
            p.playSound(p.getLocation(), org.bukkit.Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
        }
        if (p.isInsideVehicle()) {
            Language.ALREADY_INSIDE_VEHICULE.sendMessage(p);
        } else {
            mountingViaMenu.add(p.getUniqueId());
            try {
                if (!pet.setMount(p)) {
                    Language.NOT_MOUNTABLE.sendMessage(p);
                    p.playSound(p.getLocation(), org.bukkit.Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                }
            } finally {
                org.bukkit.Bukkit.getScheduler().runTaskLater(MCPets.getInstance(), () -> mountingViaMenu.remove(p.getUniqueId()), 10L);
            }
        }
    }

    public static void inventory(final Player p, final Pet pet) {
        if (pet == null) return;
        if (pet.getInventorySize() <= 0) {
            Language.PET_BAG_REQUIRED_FOR_INVENTORY.sendMessage(p);
            return;
        }
        final PetInventory inventory = PetInventory.get(pet);
        if (inventory != null) inventory.open(p);
    }

    public static void skins(final Player p, final Pet pet) {
        new BukkitRunnable() {
            @Override
            public void run() {
                PetSkin.openInventory(p, pet);
            }
        }.runTaskLater(MCPets.getInstance(), 2L);
    }

    public static void equipment(final Player p, final Pet pet) {
        new BukkitRunnable() {
            @Override
            public void run() {
                new fr.nocsy.mcpets.data.inventories.PetEquipmentMenu(pet, p).open(p);
            }
        }.runTaskLater(MCPets.getInstance(), 2L);
    }

    public static void revoke(final Player p, @NotNull final Pet pet) {
        pet.despawn(PetDespawnReason.REVOKE);
        p.removeMetadata("AlmPetInteracted", MCPets.getInstance());
        p.removeMetadata("AlmPetOp", MCPets.getInstance());
        Language.REVOKED.sendMessage(p);
    }

    @EventHandler
    public void click(final InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof final PetInventoryHolder holder)) {
            return;
        }

        final boolean isPetMenu = holder.getType() == PetInventoryHolder.Type.PET_INTERACTION_MENU;
        final boolean isMountMenu = holder.getType() == PetInventoryHolder.Type.MOUNT_INTERACTION_MENU;

        if (isPetMenu || isMountMenu) {
            e.setCancelled(true);

            if (!(e.getWhoClicked() instanceof final Player p)) {
                return;
            }

            if (e.getClickedInventory() == null) {
                return;
            }

            final Pet pet = Optional.ofNullable(Pet.getFromLastInteractedWith(p)).orElse(Pet.getFromLastOpInteractedWith(p));
            if (pet == null || !pet.isStillHere()) {
                p.closeInventory();
                Language.REVOKED_BEFORE_CHANGES.sendMessage(p);
                return;
            }

            if (e.getSlot() == 4) {
                revoke(p, pet);
                p.closeInventory();
                return;
            }

            final ItemStack it = e.getCurrentItem();
            if (it != null && it.hasItemMeta() && it.getItemMeta().hasDisplayName()) {

                final String localizedName = PDCTag.get(it.getItemMeta());
                if (localizedName == null) return;

                if (localizedName.equals(Items.PETMENU.getLocalizedName())) {
                    openBackPetMenu(p);
                    return;
                }

                if (localizedName.equals(Items.MOUNTMENU.getLocalizedName())) {
                    openBackMountMenu(p);
                    return;
                }

                if (localizedName.equals(Items.MOUNT.getLocalizedName())) {
                    mount(p, pet);
                } else if (localizedName.equals(PetInteractionMenu.AUTOLOOT_TAG)) {
                    toggleLoot(p, pet);
                    return;
                } else if (localizedName.equals(PetInteractionMenu.AUTOLOOT_DISABLED_TAG)) {
                    p.playSound(p.getLocation(), org.bukkit.Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                    p.sendMessage(GlobalConfig.getInstance().getPrefix() + "§cLinh thú này không hỗ trợ tính năng tự động nhặt đồ!");
                    return;
                } else if (localizedName.equals(Items.RENAME.getLocalizedName())) {
                    changeName(p);
                } else if (localizedName.equals(Items.INVENTORY.getLocalizedName())) {
                    inventory(p, pet);
                } else if (pet.getSignalStick() != null && it.isSimilar(pet.getSignalStick())) {
                    pet.giveStickSignals(p);
                } else if (localizedName.equals(Items.SKINS.getLocalizedName())) {
                    skins(p, pet);
                } else if (localizedName.equals(Items.EQUIPMENT.getLocalizedName())) {
                    equipment(p, pet);
                    return;
                }
                p.closeInventory();
            }
        }
    }

    public static void toggleLoot(final Player p, final Pet pet) {
        if (pet == null) return;
        if (!pet.isLootAllowed()) {
            p.playSound(p.getLocation(), org.bukkit.Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            p.sendMessage(GlobalConfig.getInstance().getPrefix() + "§cLinh thú này không hỗ trợ tính năng tự động nhặt đồ!");
            return;
        }
        boolean newState = !pet.isLootEnabled();
        pet.setLootEnabled(newState);
        if (!newState) {
            pet.clearTargetLoot();
        }

        if (newState) {
            p.playSound(p.getLocation(), org.bukkit.Sound.BLOCK_NOTE_BLOCK_BELL, 1.0f, 1.5f);
            p.sendMessage(GlobalConfig.getInstance().getPrefix() + "§aĐã BẬT tính năng tự động nhặt đồ cho Pet của bạn!");
        } else {
            p.playSound(p.getLocation(), org.bukkit.Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 0.8f);
            p.sendMessage(GlobalConfig.getInstance().getPrefix() + "§cĐã TẮT tính năng tự động nhặt đồ cho Pet của bạn!");
        }

        new BukkitRunnable() {
            @Override
            public void run() {
                new PetInteractionMenu(pet, p.getUniqueId()).open(p);
            }
        }.runTaskLater(MCPets.getInstance(), 1L);
    }

    private static final java.util.Set<UUID> processedThisTick = java.util.Collections.newSetFromMap(new java.util.concurrent.ConcurrentHashMap<>());

    @EventHandler(priority = EventPriority.LOWEST)
    public void chat(final AsyncPlayerChatEvent e) {
        final Player p = e.getPlayer();

        if (waitingForAnswer.contains(p.getUniqueId())) {
            e.setCancelled(true);
            if (!processedThisTick.add(p.getUniqueId())) {
                return;
            }

            new BukkitRunnable() {
                @Override
                public void run() {
                    waitingForAnswer.remove(p.getUniqueId());
                    processedThisTick.remove(p.getUniqueId());
                }
            }.runTaskLater(MCPets.getInstance(), 1L);

            String name = e.getMessage().replace("'", "");
            name = name.replace(";;", ";").replace(";;;", ";");

            final String blackListedWord = Utils.isInBlackList(name);
            if (blackListedWord != null) {
                Language.BLACKLISTED_WORD.sendMessageFormatted(p, new FormatArg("%word%", blackListedWord));
                return;
            }

            final Pet pet = Optional.ofNullable(Pet.getFromLastInteractedWith(p)).orElse(Pet.getFromLastOpInteractedWith(p));

            if (pet != null && pet.isStillHere()) {
                boolean stripColor = !p.hasPermission(PPermission.COLOR.getPermission());

                if (name.isEmpty()) {
                    Language.NICKNAME_NOT_CHANGED.sendMessage(p);
                    return;
                }
                pet.setDisplayName(name, true, stripColor);

                Language.NICKNAME_CHANGED_SUCCESSFULY.sendMessage(p);
            } else {
                Language.REVOKED_BEFORE_CHANGES.sendMessage(p);
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void paperChat(final io.papermc.paper.event.player.AsyncChatEvent e) {
        final Player p = e.getPlayer();

        if (waitingForAnswer.contains(p.getUniqueId())) {
            e.setCancelled(true);
            if (!processedThisTick.add(p.getUniqueId())) {
                return;
            }

            new BukkitRunnable() {
                @Override
                public void run() {
                    waitingForAnswer.remove(p.getUniqueId());
                    processedThisTick.remove(p.getUniqueId());
                }
            }.runTaskLater(MCPets.getInstance(), 1L);

            String name = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(e.message());
            name = name.replace("'", "").replace(";;", ";").replace(";;;", ";");

            final String blackListedWord = Utils.isInBlackList(name);
            if (blackListedWord != null) {
                Language.BLACKLISTED_WORD.sendMessageFormatted(p, new FormatArg("%word%", blackListedWord));
                return;
            }

            final Pet pet = Optional.ofNullable(Pet.getFromLastInteractedWith(p)).orElse(Pet.getFromLastOpInteractedWith(p));

            if (pet != null && pet.isStillHere()) {
                boolean stripColor = !p.hasPermission(PPermission.COLOR.getPermission());

                if (name.isEmpty()) {
                    Language.NICKNAME_NOT_CHANGED.sendMessage(p);
                    return;
                }
                pet.setDisplayName(name, true, stripColor);

                Language.NICKNAME_CHANGED_SUCCESSFULY.sendMessage(p);
            } else {
                Language.REVOKED_BEFORE_CHANGES.sendMessage(p);
            }
        }
    }

    private void openBackPetMenu(final Player p) {
        final PetMenu menu = new PetMenu(p, 0);
        menu.open(p);
    }

    private void openBackMountMenu(final Player p) {
        final fr.nocsy.mcpets.data.inventories.MountMenu menu = new fr.nocsy.mcpets.data.inventories.MountMenu(p, 0);
        menu.open(p);
    }
}
