package fr.nocsy.mcpets.data.livingpets;

import fr.nocsy.mcpets.MCPets;
import fr.nocsy.mcpets.data.Pet;
import fr.nocsy.mcpets.data.PetDespawnReason;
import fr.nocsy.mcpets.data.config.GlobalConfig;
import fr.nocsy.mcpets.data.sql.PlayerData;
import fr.nocsy.mcpets.utils.Utils;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PetEggManager {

    private static final NamespacedKey EGG_KEY = new NamespacedKey("mcpets", "pet_egg_id");

    /**
     * Map default MMOItem IDs to pet IDs
     */
    private static final Map<String, String> MMO_EGG_TO_PET = new HashMap<>();

    static {
        MMO_EGG_TO_PET.put("DOGEHEIM_SLIME_EGG", "dogeheim_slime");
        MMO_EGG_TO_PET.put("DOGEHEIM_BLUE_SLIME_EGG", "dogeheim_blue_slime");
        MMO_EGG_TO_PET.put("DOGEHEIM_WILDBOAR_EGG", "dogeheim_wildboar");
        MMO_EGG_TO_PET.put("DOGEHEIM_BEETLE_EGG", "dogeheim_beetle");
        MMO_EGG_TO_PET.put("DOGEHEIM_DIREWOLF_EGG", "dogeheim_direwolf");
        MMO_EGG_TO_PET.put("DOGEHEIM_GRYFFIN_EGG", "dogeheim_gryffin");
    }

    /**
     * Get a Pet Egg ItemStack for the given pet ID.
     * Prefers MMOItems if loaded and item exists, otherwise creates a styled vanilla item with PDC tag.
     */
    public static ItemStack getEggItem(String petId) {
        if (petId == null) return null;
        Pet pet = Pet.getFromId(petId);
        if (pet == null) return null;

        String mmoType = pet.getEggMmoItemType() != null ? pet.getEggMmoItemType() : GlobalConfig.getInstance().getTamingEggMmoItemType();
        String mmoId = pet.getEggMmoItemId();
        if (mmoId == null || mmoId.isEmpty()) {
            for (Map.Entry<String, String> entry : MMO_EGG_TO_PET.entrySet()) {
                if (entry.getValue().equalsIgnoreCase(petId)) {
                    mmoId = entry.getKey();
                    break;
                }
            }
            if (mmoId == null) {
                mmoId = "DOGEHEIM_" + petId.replace("dogeheim_", "").toUpperCase() + "_EGG";
            }
        }

        if (MCPets.isMMOItemsLoaded()) {
            try {
                ItemStack mmoItem = net.Indyuce.mmoitems.MMOItems.plugin.getItem(mmoType, mmoId);
                if (mmoItem != null && mmoItem.getType() != Material.AIR) {
                    ItemStack clone = mmoItem.clone();
                    ItemMeta meta = clone.getItemMeta();
                    if (meta != null) {
                        meta.getPersistentDataContainer().set(EGG_KEY, PersistentDataType.STRING, petId.toLowerCase().trim());
                        clone.setItemMeta(meta);
                    }
                    return clone;
                }
            } catch (Throwable t) {
                Bukkit.getConsoleSender().sendMessage("§c[MCPets] Failed to fetch MMOItem egg " + mmoType + ":" + mmoId + ": " + t.getMessage());
            }
        }

        // Fallback: Create vanilla item with PDC tag
        ItemStack fallback = new ItemStack(Material.SNIFFER_EGG);
        ItemMeta meta = fallback.getItemMeta();
        if (meta != null) {
            String petName = pet.getIcon() != null && pet.getIcon().hasItemMeta() && pet.getIcon().getItemMeta().hasDisplayName()
                    ? pet.getIcon().getItemMeta().getDisplayName()
                    : pet.getId();
            meta.setDisplayName("§e§lTrứng Thú Cưng: " + petName);
            List<String> lore = new ArrayList<>();
            lore.add("§7Trứng thú cưng ma thuật.");
            lore.add("§7Chuột phải để ấp nở");
            lore.add("§f" + petName + "§7.");
            lore.add("§eChuột phải để mở khóa!");
            meta.setLore(lore);
            meta.getPersistentDataContainer().set(EGG_KEY, PersistentDataType.STRING, petId.toLowerCase().trim());
            fallback.setItemMeta(meta);
        }
        return fallback;
    }

    /**
     * Identify which petId corresponds to this item (or null if not a pet egg).
     */
    public static String getPetIdFromEgg(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) return null;

        // 1. Check PDC
        if (item.hasItemMeta()) {
            String pdcId = item.getItemMeta().getPersistentDataContainer().get(EGG_KEY, PersistentDataType.STRING);
            if (pdcId != null && !pdcId.isEmpty()) {
                return pdcId.toLowerCase().trim();
            }
        }

        // 2. Check MythicLib / MMOItems NBT directly
        try {
            io.lumine.mythic.lib.api.item.NBTItem nbt = io.lumine.mythic.lib.api.item.NBTItem.get(item);
            if (nbt != null) {
                String mmoId = nbt.getString("MMOITEMS_ITEM_ID");
                if (mmoId != null && !mmoId.trim().isEmpty()) {
                    mmoId = mmoId.toUpperCase().trim();
                    // Check registered pets
                    for (Pet p : Pet.getObjectPets()) {
                        if (p.getEggMmoItemId() != null && p.getEggMmoItemId().equalsIgnoreCase(mmoId)) {
                            return p.getId();
                        }
                    }
                    if (MMO_EGG_TO_PET.containsKey(mmoId)) {
                        return MMO_EGG_TO_PET.get(mmoId);
                    }
                    if (mmoId.startsWith("DOGEHEIM_") && mmoId.endsWith("_EGG")) {
                        String petSuffix = mmoId.substring(9, mmoId.length() - 4).toLowerCase();
                        Pet direct = Pet.getFromId("dogeheim_" + petSuffix);
                        if (direct != null) return direct.getId();
                        Pet exact = Pet.getFromId(petSuffix);
                        if (exact != null) return exact.getId();
                    }
                }
            }
        } catch (Throwable ignored) {}

        // 3. Fallback: Check MMOItems class API if loaded
        if (MCPets.isMMOItemsLoaded()) {
            try {
                String mmoId = net.Indyuce.mmoitems.MMOItems.getID(io.lumine.mythic.lib.api.item.NBTItem.get(item));
                if (mmoId != null) {
                    mmoId = mmoId.toUpperCase().trim();
                    if (MMO_EGG_TO_PET.containsKey(mmoId)) {
                        return MMO_EGG_TO_PET.get(mmoId);
                    }
                }
            } catch (Throwable ignored) {}
        }

        return null;
    }

    /**
     * Handle player using a Pet Egg. Returns true if the event should be cancelled / handled.
     */
    public static boolean handleEggUse(Player player, ItemStack item) {
        if (player == null || item == null) return false;

        String petId = getPetIdFromEgg(item);
        if (petId == null) return false;

        Pet pet = Pet.getFromId(petId);
        if (pet == null) {
            player.sendMessage(Utils.toComponentWithPrefix("§cThú cưng tương ứng với trứng này không tồn tại (" + petId + ")."));
            return true;
        }

        String petDisplayName = pet.getIcon() != null && pet.getIcon().hasItemMeta() && pet.getIcon().getItemMeta().hasDisplayName()
                ? pet.getIcon().getItemMeta().getDisplayName()
                : pet.getId();

        PlayerData pd = PlayerData.get(player.getUniqueId());
        if (pd != null && pd.isPetUnlocked(pet.getId())) {
            player.sendMessage(Utils.toComponentWithPrefix("§cBạn đã sở hữu thú cưng " + petDisplayName + "§c rồi! Không thể dùng thêm trứng này."));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return true;
        }

        // Consume 1 egg item properly from player hand
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand != null && hand.getType() != Material.AIR) {
            if (hand.getAmount() > 1) {
                hand.setAmount(hand.getAmount() - 1);
                player.getInventory().setItemInMainHand(hand);
            } else {
                player.getInventory().setItemInMainHand(null);
            }
            player.updateInventory();
        }

        // Unlock the pet
        if (pd != null) {
            pd.unlockPet(pet.getId());
            pd.save();
        }
        Utils.givePermission(player.getUniqueId(), pet.getPermission());

        // Despawn existing active pets if player has one and limit is 1
        List<Pet> existingPets = Pet.getActivePetsForOwner(player.getUniqueId());
        for (Pet existing : new ArrayList<>(existingPets)) {
            if (!existing.isMount()) {
                existing.despawn(PetDespawnReason.REPLACED);
            }
        }

        // Spawn the fresh pet
        Location loc = player.getLocation();
        Pet newPet = pet.copy();
        newPet.setCheckPermission(false);
        newPet.setOwner(player.getUniqueId());
        newPet.setPetStats();
        newPet.spawn(player, loc);

        // Visual and sound effects
        try {
            loc.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, loc.clone().add(0, 1.0, 0), 40, 0.6, 0.6, 0.6, 0.2);
            loc.getWorld().spawnParticle(Particle.HEART, loc.clone().add(0, 1.2, 0), 16, 0.5, 0.5, 0.5, 0.1);
            player.playSound(loc, Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.2f);
            player.playSound(loc, Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
        } catch (Throwable ignored) {}

        player.sendMessage(Utils.toComponentWithPrefix("§aChúc mừng! Bạn đã ấp nở thành công thú cưng " + petDisplayName + "§a!"));
        Bukkit.getConsoleSender().sendMessage("§a[MCPets] Player " + player.getName() + " hatched egg for " + pet.getId() + ". Now unlocked: " + (pd != null && pd.isPetUnlocked(pet.getId())));
        return true;
    }
}
