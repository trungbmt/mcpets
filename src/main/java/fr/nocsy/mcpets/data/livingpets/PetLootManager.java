package fr.nocsy.mcpets.data.livingpets;

import fr.nocsy.mcpets.MCPets;
import fr.nocsy.mcpets.data.Pet;
import fr.nocsy.mcpets.data.config.GlobalConfig;
import fr.nocsy.mcpets.data.inventories.PetInventory;
import fr.nocsy.mcpets.utils.PathFindingUtils;
import fr.nocsy.mcpets.utils.Utils;
import io.lumine.mythic.api.adapters.AbstractLocation;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PetLootManager {

    // Cooldown map for items that failed pickup (e.g. protected, unreachable, full inventory)
    private static final Map<UUID, Long> failedItemsCooldown = new ConcurrentHashMap<>();

    /**
     * Process physical pet looting during the Pet's AI tick cycle (every 10 ticks = 0.5s).
     * Returns true if the pet is actively fetching/navigating to an item (so normal follow AI should yield).
     * Returns false if normal follow AI should proceed.
     */
    public static boolean processLooting(Pet pet, Player owner, Location petLoc, Location ownerLoc, double ownerDistance) {
        if (!GlobalConfig.getInstance().isPetLootEnabled() || !pet.isLootAllowed() || !pet.isLootEnabled()) {
            return false;
        }

        if (owner == null || !owner.isOnline() || owner.isDead() || owner.getGameMode() == GameMode.SPECTATOR) {
            pet.clearTargetLoot();
            return false;
        }

        if (pet.getActiveMob() == null || pet.getActiveMob().getEntity() == null) {
            pet.clearTargetLoot();
            return false;
        }

        double maxLeash = GlobalConfig.getInstance().getPetLootMaxLeashDistance();
        if (ownerDistance > maxLeash) {
            pet.clearTargetLoot();
            return false;
        }

        // Handle cooldown
        if (pet.getLootCooldownTicks() > 0) {
            pet.setLootCooldownTicks(pet.getLootCooldownTicks() - 1);
        }

        // Clean up expired entries in failedItemsCooldown periodically
        if (System.currentTimeMillis() % 2000 < 50) {
            long now = System.currentTimeMillis();
            failedItemsCooldown.entrySet().removeIf(e -> e.getValue() < now);
        }

        double lootSpeed = pet.getLootSpeedMultiplier() > 0 ? pet.getLootSpeedMultiplier() : GlobalConfig.getInstance().getPetLootSpeedMultiplier();

        // 1. If currently tracking a target item
        UUID targetUUID = pet.getTargetLootItemUUID();
        if (targetUUID != null) {
            Entity ent = Bukkit.getEntity(targetUUID);
            if (!(ent instanceof Item item) || !item.isValid() || item.isDead() || item.getPickupDelay() > 0) {
                pet.clearTargetLoot();
                return false;
            }

            // Check if item drifted or is too far from owner
            if (Utils.distance(ownerLoc, item.getLocation()) > maxLeash) {
                pet.clearTargetLoot();
                return false;
            }

            Location itemLoc = item.getLocation();
            if (isWithinPickupReach(petLoc, itemLoc)) {
                // Pet arrived at the item -> attempt pickup
                boolean success = attemptPickup(pet, owner, item);
                pet.clearTargetLoot();
                pet.setLootCooldownTicks(1); // 0.5s cooldown
                if (!success) {
                    failedItemsCooldown.put(item.getUniqueId(), System.currentTimeMillis() + 5000L);
                }
                return false; // Resume normal follow after pickup attempt
            }

            // Still walking towards item
            pet.setTargetLootTicks(pet.getTargetLootTicks() + 1);
            if (pet.getTargetLootTicks() > GlobalConfig.getInstance().getPetLootTimeoutTicks()) {
                // Timeout (stuck on obstacles)
                failedItemsCooldown.put(item.getUniqueId(), System.currentTimeMillis() + 5000L);
                pet.clearTargetLoot();
                pet.setLootCooldownTicks(2);
                return false;
            }

            // Move pet towards item with loot speed multiplier
            AbstractLocation aloc = new AbstractLocation(pet.getActiveMob().getEntity().getWorld(), itemLoc.getX(), itemLoc.getY(), itemLoc.getZ());
            PathFindingUtils.moveTo(pet.getActiveMob().getEntity(), aloc, lootSpeed);
            return true;
        }

        // 2. If not currently tracking an item and not on cooldown
        if (pet.getLootCooldownTicks() > 0) {
            return false;
        }

        // Check if player inventory (and pet inventory) is full
        if (isInventoryCompletelyFull(pet, owner)) {
            return false;
        }

        // Search for nearest valid item around pet
        World world = petLoc.getWorld();
        if (world == null) return false;

        double radius = pet.getLootRadius() > 0 ? pet.getLootRadius() : GlobalConfig.getInstance().getPetLootSearchRadius();
        Collection<Item> nearby = world.getNearbyEntitiesByType(Item.class, petLoc, radius, it -> isValidLootTarget(pet, owner, it, ownerLoc, petLoc, maxLeash));

        if (nearby.isEmpty()) {
            return false;
        }

        Item closest = null;
        double closestDistSq = Double.MAX_VALUE;
        for (Item it : nearby) {
            double dSq = petLoc.distanceSquared(it.getLocation());
            if (dSq < closestDistSq) {
                closestDistSq = dSq;
                closest = it;
            }
        }

        if (closest == null) {
            return false;
        }

        Location itemLoc = closest.getLocation();

        // If already in reach, pick up immediately
        if (isWithinPickupReach(petLoc, itemLoc)) {
            boolean success = attemptPickup(pet, owner, closest);
            pet.clearTargetLoot();
            pet.setLootCooldownTicks(1);
            if (!success) {
                failedItemsCooldown.put(closest.getUniqueId(), System.currentTimeMillis() + 5000L);
            }
            return false;
        }

        pet.setTargetLootItemUUID(closest.getUniqueId());
        pet.setTargetLootTicks(0);

        AbstractLocation aloc = new AbstractLocation(pet.getActiveMob().getEntity().getWorld(), itemLoc.getX(), itemLoc.getY(), itemLoc.getZ());
        PathFindingUtils.moveTo(pet.getActiveMob().getEntity(), aloc, lootSpeed);
        return true;
    }

    /**
     * Checks if the pet is close enough to pick up the item.
     * Uses horizontal radius of 3.0 blocks and vertical diff of 3.0 blocks to be tolerant of mob hitboxes and terrain steps.
     */
    private static boolean isWithinPickupReach(Location petLoc, Location itemLoc) {
        if (!petLoc.getWorld().equals(itemLoc.getWorld())) return false;
        double dx = petLoc.getX() - itemLoc.getX();
        double dz = petLoc.getZ() - itemLoc.getZ();
        double dy = Math.abs(petLoc.getY() - itemLoc.getY());
        return (dx * dx + dz * dz <= 3.0 * 3.0) && (dy <= 3.0);
    }

    public static boolean isValidLootTarget(Pet pet, Player owner, Item item, Location ownerLoc, Location petLoc, double maxLeash) {
        if (item == null || !item.isValid() || item.isDead()) return false;
        if (item.getPickupDelay() > 0) return false;

        // Check if recently failed
        Long cd = failedItemsCooldown.get(item.getUniqueId());
        if (cd != null && System.currentTimeMillis() < cd) {
            return false;
        }

        ItemStack stack = item.getItemStack();
        if (stack == null || stack.getType() == Material.AIR || stack.getAmount() <= 0) return false;

        // Elevation diff check
        if (Math.abs(item.getLocation().getY() - petLoc.getY()) > 4.0) return false;

        // Distance from owner
        if (Utils.distance(ownerLoc, item.getLocation()) > maxLeash) return false;

        // Paper Native Owner check
        try {
            UUID nativeOwner = item.getOwner();
            if (nativeOwner != null && !nativeOwner.equals(owner.getUniqueId())) {
                return false;
            }
        } catch (Throwable ignored) {}

        // ExcellentCrates / Plugin metadata protection check
        if (item.hasMetadata("crate_owner_uuid")) {
            try {
                String ownerStr = item.getMetadata("crate_owner_uuid").get(0).asString();
                long expire = item.hasMetadata("crate_protect_expire") ? item.getMetadata("crate_protect_expire").get(0).asLong() : 0L;
                if (System.currentTimeMillis() < expire && !owner.getUniqueId().toString().equals(ownerStr)) {
                    return false;
                }
            } catch (Throwable ignored) {}
        }

        return true;
    }

    public static boolean attemptPickup(Pet pet, Player owner, Item item) {
        if (item == null || !item.isValid() || item.isDead() || item.getPickupDelay() > 0) {
            return false;
        }

        ItemStack itemStack = item.getItemStack();
        if (itemStack == null || itemStack.getType() == Material.AIR || itemStack.getAmount() <= 0) {
            return false;
        }

        int originalAmount = itemStack.getAmount();
        ItemStack toAdd = itemStack.clone();
        Location itemLoc = item.getLocation().clone();

        // 1. Check if item is a Dogeheim Money Drop (Gold item dropped from monsters)
        if (handleMoneyDropPickup(owner, item)) {
            try {
                owner.playPickupItemAnimation(item, originalAmount);
            } catch (Throwable ignored) {}
            playPickupEffects(pet, owner, itemLoc);
            MCPets.getLog().info("[PetLoot] " + owner.getName() + " picked up money drop via pet " + pet.getId());
            return true;
        }

        // 2. Clean up ItemVFX if present
        cleanupItemVFX(item);

        // 3. Try adding directly to Player Inventory
        HashMap<Integer, ItemStack> leftover = owner.getInventory().addItem(toAdd);
        owner.updateInventory(); // Force client-side sync!

        boolean routedToPet = false;
        // 4. If leftover and Pet Inventory is enabled
        if (!leftover.isEmpty() && GlobalConfig.getInstance().isPetLootFallbackPetInventory()) {
            try {
                PetInventory petInv = PetInventory.get(pet);
                if (petInv != null && petInv.getInventory() != null) {
                    leftover = petInv.getInventory().addItem(leftover.values().toArray(new ItemStack[0]));
                    petInv.setInventory(petInv.getInventory());
                    routedToPet = true;
                }
            } catch (Throwable ignored) {}
        }

        int remaining = leftover.values().stream().mapToInt(ItemStack::getAmount).sum();
        int collected = originalAmount - remaining;

        if (collected > 0) {
            if (remaining == 0) {
                item.remove();
            } else {
                ItemStack newStack = toAdd.clone();
                newStack.setAmount(remaining);
                item.setItemStack(newStack);
            }

            // Play visual pickup animation (vanilla collect packet)
            try {
                owner.playPickupItemAnimation(item, collected);
            } catch (Throwable ignored) {}

            // Send clear Chat notification using native Component to support MMOItems/ItemsAdder
            Component itemNameComp = getItemDisplayNameComponent(toAdd);
            if (routedToPet && remaining == 0 && !owner.getInventory().contains(toAdd.getType())) {
                owner.sendMessage(LegacyComponentSerializer.legacySection().deserialize("§8[§6Dogeheim Pet§8] » §7Túi đồ đầy! Pet đã chuyển §e" + collected + "x ").append(itemNameComp).append(LegacyComponentSerializer.legacySection().deserialize(" §7vào §fRương Pet§7.")));
            } else {
                owner.sendMessage(LegacyComponentSerializer.legacySection().deserialize("§8[§6Dogeheim Pet§8] » §aPet đã nhặt §e" + collected + "x ").append(itemNameComp).append(LegacyComponentSerializer.legacySection().deserialize(" §acho bạn!")));
            }

            MCPets.getLog().info("[PetLoot] " + owner.getName() + " picked up " + collected + "x " + toAdd.getType() + " via pet " + pet.getId());
            playPickupEffects(pet, owner, itemLoc);
            return true;
        } else {
            return false;
        }
    }

    public static boolean handleMoneyDropPickup(Player owner, Item item) {
        if (item == null) return false;
        try {
            if (Bukkit.getPluginManager().isPluginEnabled("Dogeheim_Core")) {
                dev.dogeheim.core.DogeheimCorePlugin core = dev.dogeheim.core.DogeheimCorePlugin.getInstance();
                if (core != null && core.getMoneyDropManager() != null) {
                    if (core.getMoneyDropManager().isMoneyDrop(item)) {
                        core.getMoneyDropManager().handlePickup(owner, item);
                        return true;
                    }
                }
            }
        } catch (Throwable ignored) {}
        return false;
    }

    public static void cleanupItemVFX(Item item) {
        if (item == null) return;
        try {
            if (Bukkit.getPluginManager().isPluginEnabled("Dogeheim_Core")) {
                dev.dogeheim.core.DogeheimCorePlugin core = dev.dogeheim.core.DogeheimCorePlugin.getInstance();
                if (core != null && core.getItemVFXManager() != null) {
                    core.getItemVFXManager().onItemPickup(new org.bukkit.event.entity.EntityPickupItemEvent(null, item, 0));
                }
            }
        } catch (Throwable ignored) {}
    }

    public static Component getItemDisplayNameComponent(ItemStack stack) {
        if (stack == null) return Component.text("Vật phẩm");
        try {
            if (stack.hasItemMeta()) {
                if (stack.getItemMeta().displayName() != null) {
                    return stack.getItemMeta().displayName();
                }
                if (stack.getItemMeta().hasDisplayName()) {
                    return Utils.toComponent(stack.getItemMeta().getDisplayName());
                }
            }
        } catch (Throwable ignored) {}
        String name = stack.getType().name().replace("_", " ").toLowerCase();
        return Component.text(Character.toUpperCase(name.charAt(0)) + name.substring(1));
    }

    private static boolean isInventoryCompletelyFull(Pet pet, Player owner) {
        if (owner.getInventory().firstEmpty() != -1) {
            return false;
        }
        if (GlobalConfig.getInstance().isPetLootFallbackPetInventory()) {
            try {
                PetInventory petInv = PetInventory.get(pet);
                if (petInv != null && petInv.getInventory() != null && petInv.getInventory().firstEmpty() != -1) {
                    return false;
                }
            } catch (Throwable ignored) {}
        }
        // Player inventory full, but check if there are partial stacks
        for (ItemStack is : owner.getInventory().getStorageContents()) {
            if (is != null && is.getAmount() < is.getMaxStackSize()) {
                return false;
            }
        }
        return true;
    }

    private static void playPickupEffects(Pet pet, Player owner, Location loc) {
        if (loc == null || loc.getWorld() == null) return;

        if (GlobalConfig.getInstance().isPetLootPickupSound()) {
            owner.playSound(owner.getLocation(), Sound.ENTITY_ITEM_PICKUP, 0.6f, 1.4f);
        }

        if (GlobalConfig.getInstance().isPetLootParticle()) {
            loc.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, loc.clone().add(0, 0.2, 0), 5, 0.15, 0.15, 0.15, 0.02);
        }
    }
}
