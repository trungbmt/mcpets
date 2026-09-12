package fr.nocsy.mcpets.listeners.compat;

import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import fr.nocsy.mcpets.data.Pet;
import fr.nocsy.mcpets.data.config.GlobalConfig;

import io.lumine.mythic.bukkit.events.MythicMobDeathEvent;
import net.Indyuce.mmocore.MMOCore;
import net.Indyuce.mmocore.api.event.PlayerExperienceGainEvent;
import net.Indyuce.mmocore.api.player.PlayerData;
import net.Indyuce.mmocore.api.util.MMOCoreUtils;
import net.Indyuce.mmocore.comp.mythicmobs.load.KillMythicFactionExperienceSource;
import net.Indyuce.mmocore.comp.mythicmobs.load.KillMythicMobExperienceSource;
import net.Indyuce.mmocore.experience.EXPSource;
import net.Indyuce.mmocore.manager.profession.ExperienceSourceManager;

public class MMOCoreListener implements Listener {

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMMOCoreExpGain(PlayerExperienceGainEvent event) {
        double ratio = GlobalConfig.getInstance().getMmocoreExpShare();
        if (ratio <= 0) return;

        // Share EXP for main class exp (!hasProfession) or SOURCE (monster kill / mob exp)
        if (event.hasProfession() && event.getSource() != EXPSource.SOURCE) return;

        double expGained = event.getExperience();
        if (expGained <= 0) return;

        Player player = event.getPlayer();
        if (player == null) return;

        List<Pet> activePets = Pet.getActivePets().get(player.getUniqueId());
        if (activePets == null || activePets.isEmpty()) return;

        double petShareExp = expGained * ratio;
        for (Pet pet : activePets) {
            if (pet != null && pet.isStillHere() && pet.getPetStats() != null) {
                pet.getPetStats().addExperience(petShareExp, false);
            }
        }
    }

    /**
     * When a MythicMob is killed by a player's combat pet, forward the kill credit
     * and MMOCore EXP to the owner using MMOCore's native ExperienceManager and ExperienceSources.
     * This ensures boosters, party exp sharing, action bars, sound effects, and level-ups all trigger natively.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMythicMobDeathByPet(MythicMobDeathEvent event) {
        if (event.getEntity() == null || event.getMobType() == null) return;
        LivingEntity killer = event.getKiller();
        if (killer == null) return;

        // If killer is already a Player, MMOCore handles it natively
        if (killer instanceof Player) return;

        // Check if killer is a Pet
        Pet pet = Pet.getFromEntity(killer);
        if (pet == null || pet.getOwner() == null) return;

        Player owner = Bukkit.getPlayer(pet.getOwner());
        if (owner == null || !owner.isOnline() || owner.isDead()) return;

        // Check world and range (within 64 blocks)
        if (!owner.getWorld().equals(event.getEntity().getWorld()) ||
                owner.getLocation().distanceSquared(event.getEntity().getLocation()) > 64 * 64) {
            return;
        }

        PlayerData playerData = PlayerData.get(owner);
        String mobType = event.getMobType().getInternalName();
        Location loc = MMOCoreUtils.getCenterLocation(event.getEntity());

        // Notify Dogeheim_Core so the EXP hologram spawns at the mob's death location, NOT the player's location
        if (Bukkit.getPluginManager().isPluginEnabled("Dogeheim_Core")) {
            try {
                org.bukkit.plugin.Plugin dogeheimCore = Bukkit.getPluginManager().getPlugin("Dogeheim_Core");
                if (dogeheimCore != null) {
                    java.lang.reflect.Field field = dogeheimCore.getClass().getDeclaredField("expHologramListener");
                    field.setAccessible(true);
                    Object listener = field.get(dogeheimCore);
                    if (listener != null) {
                        java.lang.reflect.Method method = listener.getClass().getMethod("recordExpOrigin", Player.class, Location.class);
                        method.invoke(listener, owner, event.getEntity().getLocation());
                    }
                }
            } catch (Throwable ignored) {}
        }

        // 1. Process MMOCore KillMythicMobExperienceSource
        ExperienceSourceManager<KillMythicMobExperienceSource> mobManager =
                MMOCore.plugin.experience.getManager(KillMythicMobExperienceSource.class);
        if (mobManager != null) {
            for (KillMythicMobExperienceSource source : mobManager.getSources()) {
                if (source.matches(playerData, mobType)) {
                    source.giveExperience(playerData, 1.0, loc);
                }
            }
        }

        // 2. Process MMOCore KillMythicFactionExperienceSource if mob belongs to a faction
        if (event.getMob() != null && event.getMob().hasFaction()) {
            ExperienceSourceManager<KillMythicFactionExperienceSource> factionManager =
                    MMOCore.plugin.experience.getManager(KillMythicFactionExperienceSource.class);
            if (factionManager != null) {
                String faction = event.getMob().getFaction();
                for (KillMythicFactionExperienceSource source : factionManager.getSources()) {
                    if (source.matches(playerData, faction)) {
                        source.giveExperience(playerData, 1.0, loc);
                    }
                }
            }
        }
    }

}
