package fr.nocsy.mcpets.listeners;

import fr.nocsy.mcpets.MCPets;
import fr.nocsy.mcpets.data.Pet;
import fr.nocsy.mcpets.data.PetDespawnReason;
import fr.nocsy.mcpets.data.config.FormatArg;
import fr.nocsy.mcpets.data.config.GlobalConfig;
import fr.nocsy.mcpets.data.config.Language;
import fr.nocsy.mcpets.data.livingpets.PetFood;
import fr.nocsy.mcpets.data.livingpets.PetFoodType;
import fr.nocsy.mcpets.data.livingpets.PetStats;
import fr.nocsy.mcpets.events.*;
import fr.nocsy.mcpets.utils.Utils;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import fr.nocsy.mcpets.utils.debug.Debugger;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;

public class LivingPetsListener implements Listener {

    //--------- HANDLERS TO TRIGGER CUSTOM EVENTS ---------//

    @EventHandler(priority = EventPriority.LOWEST)
    // Trigger for the PetDamagedEvent
    public void petDamagedHandler(EntityDamageEvent e) {
        Entity entity = e.getEntity();
        Pet pet = Pet.getFromEntity(entity);
        if (pet != null && pet.getPetStats() != null) {
            PetDamagedEvent event = new PetDamagedEvent(pet, e.getDamage(), true);
            Utils.callEvent(event);
            Debugger.send("§7PetDamagedEvent triggered for pet §6" + pet.getId() + "§7 with original damages §6" + e.getDamage() + "§7 and modified damages §6" + event.getModifiedDamageAmount() + "§7.");
            e.setCancelled(event.isCancelled());
            e.setDamage(event.getModifiedDamageAmount());
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    // Trigger for the PetDamagedEvent
    public void petDamagedHandler(EntityDamageByEntityEvent e) {
        Entity entity = e.getEntity();
        Pet pet = Pet.getFromEntity(entity);
        if (pet != null && pet.getPetStats() != null) {
            PetDamagedByEntityEvent event = new PetDamagedByEntityEvent(pet, e.getDamager(), e.getDamage(), true);
            Utils.callEvent(event);

            e.setCancelled(event.isCancelled());
            e.setDamage(event.getModifiedDamageAmount());
        }
    }

    @EventHandler
    // Trigger the PetDeathEvent
    public void petDeathHandler(EntityDeathEvent e) {
        Entity entity = e.getEntity();
        Pet pet = Pet.getFromEntity(entity);

        if (pet != null && pet.getPetStats() != null) {
            PetDeathEvent event = new PetDeathEvent(pet);
            Utils.callEvent(event);
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    // handles the pet food events
    public void petFoodPlayerEvent(PlayerInteractEntityEvent e) {
        if (e.getHand() != org.bukkit.inventory.EquipmentSlot.HAND) {
            return;
        }

        Player p = e.getPlayer();
        // Check if the player holds pet food
        ItemStack it = p.getInventory().getItemInMainHand();
        PetFood petFood = PetFood.getFromItem(it);
        if (petFood == null) {
            it = p.getInventory().getItemInOffHand();
            petFood = PetFood.getFromItem(it);
        }

        Entity clicked = e.getRightClicked();
        Pet pet = Pet.getFromEntity(clicked);

        String msg1 = "§e[MCPets-Debug] §fPlayer: " + p.getName() + " RightClick: §6" + clicked.getType() + " §7(Name: " + clicked.getName() + " | CustomName: " + clicked.getCustomName() + ")";
        String msg2 = "§e[MCPets-Debug] §fHeldItem: §b" + (it != null ? it.getType() : "AIR") + " §7| PetFood: §a" + (petFood != null ? petFood.getId() + " [Type: " + petFood.getType() + "]" : "NONE");
        String msg3 = "§e[MCPets-Debug] §fHas AlmPet meta: §b" + clicked.hasMetadata("AlmPet") + " §7| Pet: §a" + (pet != null ? pet.getId() + " [Owner: " + pet.getOwner() + ", Prog: " + pet.getTamingProgress() + "]" : "NULL");

        Bukkit.getConsoleSender().sendMessage(msg1);
        Bukkit.getConsoleSender().sendMessage(msg2);
        Bukkit.getConsoleSender().sendMessage(msg3);

        if (p.isOp()) {
            p.sendMessage(msg1);
            p.sendMessage(msg2);
            p.sendMessage(msg3);
        }

        if (petFood != null) {
            // Check if the interacted mob is a pet
            if (pet != null) {
                // Check if the pet food is compatible with that pet
                if (!petFood.isCompatibleWithPet(pet)) {
                    e.setCancelled(true);
                    String msg = "§c[MCPets-Debug] Incompatible food: " + petFood.getId() + " with pet: " + pet.getId() + " (Allowed: " + petFood.getPetIds() + ")";
                    Bukkit.getConsoleSender().sendMessage(msg);
                    if (p.isOp()) p.sendMessage(msg);
                    Language.PET_DOESNT_EAT.sendMessage(p);
                    return;
                }

                // If it's health food then trigger the healing event
                if (petFood.getType().equals(PetFoodType.HEALTH)) {
                    // Cancel the interaction event
                    e.setCancelled(true);
                    PetFedByPlayerEvent event = new PetFedByPlayerEvent(pet, p, petFood);
                    Utils.callEvent(event);
                    return;
                }

                if (petFood.getType().name().contains("BUFF")) {
                    // Cancel the interaction event
                    e.setCancelled(true);
                    if (petFood.apply(pet, p))
                        petFood.consume(p);
                    return;
                }

                if (petFood.getType().equals(PetFoodType.EVOLUTION) &&
                        pet.getOwner() != null &&
                        pet.getOwner().equals(p.getUniqueId())) {
                    // Cancel the interaction event
                    e.setCancelled(true);
                    // This may or may not work actually depending on the permissions of the player
                    // We only withdraw the item if the evolution was allowed
                    if (petFood.apply(pet, p))
                        petFood.consume(p);
                    return;
                }

                if (petFood.getType().equals(PetFoodType.EXP) &&
                        pet.getOwner() != null &&
                        pet.getOwner().equals(p.getUniqueId())) {
                    // Cancel the interaction event
                    e.setCancelled(true);
                    // This will indirectly create a PetGainExperienceEvent
                    if (petFood.apply(pet, p))
                        petFood.consume(p);
                    return;
                }

                // The pet has never been tamed, so let's tame it
                // Or it's being tamed by the same player
                // Make sure as well the pet is not already fully tamed and receptive to the food
                if (petFood.getType().equals(PetFoodType.TAME) &&
                        (pet.getOwner() == null || pet.getOwner().equals(p.getUniqueId())) &&
                        pet.getTamingProgress() < 1) {
                    // Cancel the interaction event
                    e.setCancelled(true);

                    // Set the pet owner to the giver of food
                    pet.setOwner(p.getUniqueId());
                    String msg = "§a[MCPets-Debug] Triggering PetTamedByPlayerEvent for: " + pet.getId();
                    Bukkit.getConsoleSender().sendMessage(msg);
                    if (p.isOp()) p.sendMessage(msg);

                    // Call the pet tamed by player event
                    PetTamedByPlayerEvent event = new PetTamedByPlayerEvent(pet, p, petFood);
                    Utils.callEvent(event);
                    return;
                }

                // The pet has already been tamed, so let's do nothing
                else {
                    String msg = "§c[MCPets-Debug] Already tamed or conditions not met. Owner: " + pet.getOwner() + " | Prog: " + pet.getTamingProgress();
                    Bukkit.getConsoleSender().sendMessage(msg);
                    if (p.isOp()) p.sendMessage(msg);
                    Language.PET_ALREADY_TAMED.sendMessage(p);
                }
            }
        }

    }

    //--------- HANDLERS FOR ACTIONS ---------//

    @EventHandler
    public void damagedByPlayer(EntityDamageByEntityEvent e) {
        Entity ent = e.getEntity();
        Entity damager = e.getDamager();
        if (damager instanceof Player) {
            Player p = ((Player)damager);
            Pet pet = Pet.getFromEntity(ent);
            if (pet != null && pet.getOwner() != null) {
                // If the player is the owner, then it can not damage the pet
                if (pet.getOwner().equals(p.getUniqueId())) {
                    e.setDamage(0);
                    e.setCancelled(true);
                    return;
                }

                // If the PvP is disabled in the world, then one can not damage the pet
                if (!ent.getWorld().getPVP()) {
                    e.setDamage(0);
                    e.setCancelled(true);
                }
            }
        }
    }

    @EventHandler
    // Update health for the pet stats
    public void updateHealth(PetDamagedEvent e) {
        Pet pet = e.getPet();

        if (e.isCancelled())
            return;

        PetStats stats = pet.getPetStats();
        // Must run ASync otherwise it's not updating
        new BukkitRunnable() {
            @Override
            public void run() {
                stats.updateHealth();
            }
        }.runTaskLater(MCPets.getInstance(), 1L);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onOwnerCombatTargeting(EntityDamageByEntityEvent e) {
        Entity damager = e.getDamager();
        Entity victim = e.getEntity();

        // 1. Player attacks a mob
        if (damager instanceof Player player && victim instanceof org.bukkit.entity.LivingEntity target && !(target instanceof Player)) {
            if (Pet.getFromEntity(target) != null) return;

            java.util.List<Pet> pets = Pet.getActivePetsForOwner(player.getUniqueId());
            if (pets != null && !pets.isEmpty()) {
                for (Pet pet : pets) {
                    if (pet != null && pet.isStillHere()) {
                        setPetTarget(pet, target);
                    }
                }
            }
        }

        // 2. Mob attacks Player
        if (victim instanceof Player player && damager instanceof org.bukkit.entity.LivingEntity attacker && !(attacker instanceof Player)) {
            if (Pet.getFromEntity(attacker) != null) return;

            java.util.List<Pet> pets = Pet.getActivePetsForOwner(player.getUniqueId());
            if (pets != null && !pets.isEmpty()) {
                for (Pet pet : pets) {
                    if (pet != null && pet.isStillHere()) {
                        setPetTarget(pet, attacker);
                    }
                }
            }
        }
    }

    private void setPetTarget(Pet pet, org.bukkit.entity.LivingEntity target) {
        if (pet.getActiveMob() == null) return;
        try {
            pet.getActiveMob().setTarget(io.lumine.mythic.bukkit.BukkitAdapter.adapt(target));
        } catch (Throwable ignored) {}

        Entity bukkitEnt = pet.getActiveMob().getEntity().getBukkitEntity();
        if (bukkitEnt instanceof org.bukkit.entity.Mob mob) {
            mob.setTarget(target);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void onPetDealDamage(EntityDamageByEntityEvent e) {
        Entity damager = e.getDamager();
        Pet pet = Pet.getFromEntity(damager);
        if (pet == null && damager instanceof org.bukkit.entity.Projectile proj && proj.getShooter() instanceof Entity shooter) {
            pet = Pet.getFromEntity(shooter);
        }
        if (pet == null && damager != null) {
            for (Map.Entry<UUID, List<Pet>> entry : Pet.getActivePets().entrySet()) {
                for (Pet activePet : entry.getValue()) {
                    if (activePet.getActiveMob() != null && activePet.getActiveMob().getEntity() != null) {
                        if (damager.getUniqueId().equals(activePet.getActiveMob().getEntity().getUniqueId())) {
                            pet = activePet;
                            break;
                        }
                    }
                }
                if (pet != null) break;
            }
        }

        if (pet != null && pet.getOwner() != null) {
            fr.nocsy.mcpets.data.livingpets.PetEquipment equip = fr.nocsy.mcpets.data.livingpets.PetEquipment.get(pet.getOwner(), pet.getId());
            double bonusDmg = equip.getTotalBonusDamage();
            if (bonusDmg > 0) {
                e.setDamage(e.getDamage() + bonusDmg);
            }
        }
    }

    @EventHandler
    // Handles if the pet can be spawned or not according to the timers
    public void attemptToSpawn(PetSpawnEvent e) {
        Pet pet = e.getPet();

        // If the global timer is enabled, make sure no other pet has a running timer
        if (GlobalConfig.getInstance().isGlobalRespawnCooldown()) {
            PetStats stats = PetStats.getPetStatsOnRespawnTimerRunning(pet.getOwner());
            if (stats != null) {
                e.setCancelled(true);
                Debugger.send("§cSpawn of §6" + pet.getId() + "§c cancelled: global respawn timer is running (pet §6" + stats.getPet().getId() + "§c, §6" + stats.getRespawnTimer().getRemainingTime() + "s§c left).");
                PetDespawnEvent petDespawnEvent = new PetDespawnEvent(pet, PetDespawnReason.RESPAWN_TIMER);
                Utils.callEvent(petDespawnEvent);

                Player p = Bukkit.getPlayer(pet.getOwner());

                if (p != null)
                    Language.GLOBAL_RESPAWN_TIMER_RUNNING.sendMessageFormatted(p,
                            new FormatArg("%timeLeft%", Integer.toString(stats.getRespawnTimer().getRemainingTime())),
                            new FormatArg("%cooldown%", Integer.toString(stats.getRespawnTimer().getCooldown())));
            }
        }
        // Check that the pet has no running timer
        else if (pet.getPetStats() != null) {
            PetStats stats = pet.getPetStats();

            if (stats.getRespawnTimer().isRunning()) {
                e.setCancelled(true);
                Debugger.send("§cSpawn of §6" + pet.getId() + "§c cancelled: respawn timer is running (§6" + stats.getRespawnTimer().getRemainingTime() + "s§c left).");
                PetDespawnEvent petDespawnEvent = new PetDespawnEvent(pet, PetDespawnReason.RESPAWN_TIMER);
                Utils.callEvent(petDespawnEvent);

                Player p = Bukkit.getPlayer(pet.getOwner());

                if (p != null)
                    Language.RESPAWN_TIMER_RUNNING.sendMessageFormatted(p,
                        new FormatArg("%timeLeft%", Integer.toString(stats.getRespawnTimer().getRemainingTime())),
                        new FormatArg("%cooldown%", Integer.toString(stats.getRespawnTimer().getCooldown())));
            }
            else if (stats.getRevokeTimer().isRunning()) {
                e.setCancelled(true);
                Debugger.send("§cSpawn of §6" + pet.getId() + "§c cancelled: revoke timer is running (§6" + stats.getRevokeTimer().getRemainingTime() + "s§c left).");
                PetDespawnEvent petDespawnEvent = new PetDespawnEvent(pet, PetDespawnReason.REVOKE_TIMER);
                Utils.callEvent(petDespawnEvent);

                Player p = Bukkit.getPlayer(pet.getOwner());

                if (p != null)
                    Language.REVOKE_TIMER_RUNNING.sendMessageFormatted(p,
                        new FormatArg("%timeLeft%", Integer.toString(stats.getRevokeTimer().getRemainingTime())),
                        new FormatArg("%cooldown%", Integer.toString(stats.getRevokeTimer().getCooldown())));
            }

        }
    }

    @EventHandler
    // Launch the respawn timer on death
    public void respawnCooldownHandler(PetDeathEvent e) {
        Pet pet = e.getPet();
        // Set the pet as dead
        pet.getPetStats().setDead();
        // Start the respawn timer
        pet.getPetStats().launchRespawnTimer();
    }

    @EventHandler
    // Revoke cooldown timer
    public void revokeCooldownHandler(PetDespawnEvent e) {
        Pet pet = e.getPet();
        // make sure it corresponds to a revoke
        if (e.getReason().equals(PetDespawnReason.REVOKE) &&
            pet.getPetStats() != null) {
            // Launch the revoke timer
            pet.getPetStats().launchRevokeTimer();
        }
    }

    @EventHandler
    // Handles respawn Health
    public void respawnHealth(PetSpawnedEvent e) {
        Pet pet = e.getPet();
        if (pet.getPetStats() != null) {
            PetStats stats = pet.getPetStats();
            stats.setPet(e.getPet());

            // Launch the regeneration timer
            stats.launchRegenerationTimer();

            // Refresh the Max Health value depending on the level of the pet
            stats.refreshMaxHealth();

            // Apply equipment stats (health, damage, movement speed) on spawn/respawn
            if (pet.getOwner() != null) {
                fr.nocsy.mcpets.data.livingpets.PetEquipment.get(pet.getOwner(), pet.getId()).applyStatsToPet(pet);
            }

            // Set the pet's health value
            // Either it's just dead and it's a respawn, hence we put the respawn health value
            // Or it's not a respawn but a follow up hence we put the current health value
            if (stats.isDead())
                stats.setHealth(pet.getPetStats().getRespawnHealth());
            else
                stats.setHealth(stats.getCurrentHealth());

        }
    }

    @EventHandler
    // Handles player giving taming food to its pet
    public void taming(PetTamedByPlayerEvent e) {
        Pet pet = e.getPet();
        PetFood petFood = e.getPetFood();

        boolean applied = petFood.apply(pet, e.getPlayer());
        String msg = "§e[MCPets-Debug] taming event: petFood.apply() = " + applied + " | TamingProgress = " + pet.getTamingProgress();
        Bukkit.getConsoleSender().sendMessage(msg);
        if (e.getPlayer() != null && e.getPlayer().isOp()) {
            e.getPlayer().sendMessage(msg);
        }

        // We try to apply the pet food but if it failed we stop there
        if (applied)
            petFood.consume(e.getPlayer());
        else
            return;

        // Announce it to the player
        StringBuilder progressBar = new StringBuilder();
        if (GlobalConfig.getInstance().getTamingBarSize() > 0) {
            // Size of the progress bar in the hovering
            int progressBarSize = GlobalConfig.getInstance().getTamingBarSize();

            double ratio = pet.getTamingProgress();
            int indexProgress = Math.min(progressBarSize, (int)(ratio*progressBarSize + 0.5));

            for (int i = 0; i < progressBarSize; i++) {
                if (i < indexProgress)
                    progressBar.append(GlobalConfig.getInstance().getTamingColorDone() +
                            GlobalConfig.getInstance().getTamingSymbol() +
                            GlobalConfig.getInstance().getTamingColorLeft());
                else
                    progressBar.append(GlobalConfig.getInstance().getTamingColorLeft() +
                            GlobalConfig.getInstance().getTamingSymbol() +
                            GlobalConfig.getInstance().getTamingColorLeft());
            }
        }

        GlobalConfig.getInstance().getTamingAnnouncementType().announce(e.getPlayer(),
                Language.PET_TAMING_PROGRESS.getMessageFormatted(
                        new FormatArg("%progress%", Integer.toString((int)(pet.getTamingProgress()*100))),
                        new FormatArg("%progressbar%", progressBar.toString())));
    }

    @EventHandler
    public void feedPet(PetFedByPlayerEvent e) {
        Pet pet = e.getPet();
        if (pet.getPetStats() != null) {
            // Remove one unit of the item or replace it by void if it was applied
            if (e.getPetFood().apply(pet, e.getPlayer()))
                e.getPetFood().consume(e.getPlayer());
        }
    }

    /**
     * General method to unlock a pet out of the item in the main hand of the player
     */
    public void unlockPet(Player p) {
        ItemStack it = p.getInventory().getItemInMainHand();
        PetFood petFood = PetFood.getFromItem(it);

        // Check the petFood and make sure it's an unlock item
        if (petFood != null &&
                petFood.getType() == PetFoodType.UNLOCK) {
            // Check that the pet associated to the pet food exists
            Pet pet = Pet.getFromId(petFood.getUnlockedPet());
            if (pet == null)
                return;

            // Apply and if it works consume the item
            if (petFood.apply(pet, p))
                petFood.consume(p);
        }
    }

    @EventHandler
    public void unlockPet(PlayerInteractEvent e) {
        if (e.getAction() == Action.LEFT_CLICK_AIR || e.getAction() == Action.LEFT_CLICK_BLOCK)
            return;
        unlockPet(e.getPlayer());
    }
    
    @EventHandler
    public void unlockPet(PlayerInteractAtEntityEvent e) {
        unlockPet(e.getPlayer());
    }
}
