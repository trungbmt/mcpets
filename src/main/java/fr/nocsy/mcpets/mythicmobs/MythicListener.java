package fr.nocsy.mcpets.mythicmobs;

import org.bukkit.Bukkit;
import org.bukkit.event.Listener;
import org.bukkit.event.EventHandler;

import fr.nocsy.mcpets.MCPets;
import fr.nocsy.mcpets.data.Pet;
import fr.nocsy.mcpets.data.livingpets.PetEquipment;

import io.lumine.mythic.bukkit.events.MythicReloadedEvent;
import io.lumine.mythic.core.skills.CustomComponentRegistry;

import java.util.List;

public class MythicListener implements Listener {

    public static final String PLACEHOLDER_PACKAGE = "fr.nocsy.mcpets.mythicmobs.placeholders";
    public static final String CONDITION_PACKAGE = "fr.nocsy.mcpets.mythicmobs.conditions";
    public static final String TARGETER_PACKAGE = "fr.nocsy.mcpets.mythicmobs.targeters";
    public static final String MECHANIC_PACKAGE = "fr.nocsy.mcpets.mythicmobs.mechanics";

    @EventHandler
    public void onMythicReload(MythicReloadedEvent e) {
        Bukkit.getScheduler().runTask(MCPets.getInstance(), () -> {
            MCPets.getComponentRegistry()
                .registerCustomComponent(CustomComponentRegistry.MythicComponentType.PLACEHOLDER, PLACEHOLDER_PACKAGE)
                .registerCustomComponent(CustomComponentRegistry.MythicComponentType.CONDITION, CONDITION_PACKAGE)
                .registerCustomComponent(CustomComponentRegistry.MythicComponentType.TARGETER, TARGETER_PACKAGE)
                .registerCustomComponent(CustomComponentRegistry.MythicComponentType.MECHANIC, MECHANIC_PACKAGE);

            for (List<Pet> pets : Pet.getActivePets().values()) {
                for (Pet pet : pets) {
                    if (pet != null && pet.isStillHere()) {
                        pet.setDisplayName(pet.getCurrentName(), false);
                        if (pet.getOwner() != null) {
                            PetEquipment.get(pet.getOwner(), pet.getId()).applyStatsToPet(pet);
                        }
                    }
                }
            }
        });
    }

    @EventHandler
    public void onMythicMechanicLoad(io.lumine.mythic.bukkit.events.MythicMechanicLoadEvent event) {
        String name = event.getMechanicName();
        if (name == null) return;

        String cleanName = name.toLowerCase();
        if (cleanName.startsWith("mcpets:")) {
            cleanName = cleanName.substring("mcpets:".length());
        }

        switch (cleanName) {
            case "setlivingpet":
            case "set_living_pet":
            case "livingpet":
                event.register(new fr.nocsy.mcpets.mythicmobs.mechanics.SetLivingPetMechanic(event));
                Bukkit.getConsoleSender().sendMessage("§a[MCPets] Registered Mythic mechanic: " + name);
                break;
            case "setpet":
                event.register(new fr.nocsy.mcpets.mythicmobs.mechanics.SetPetMechanic(event));
                break;
            case "petfollow":
                event.register(new fr.nocsy.mcpets.mythicmobs.mechanics.PetFollowMechanic(event));
                break;
            case "petbuff":
                event.register(new fr.nocsy.mcpets.mythicmobs.mechanics.PetBuffMechanic(event));
                break;
            case "petdamage":
                event.register(new fr.nocsy.mcpets.mythicmobs.mechanics.PetDamageMechanic(event));
                break;
            case "petdespawn":
                event.register(new fr.nocsy.mcpets.mythicmobs.mechanics.PetDespawnMechanic(event));
                break;
            case "petexperience":
            case "petexp":
                event.register(new fr.nocsy.mcpets.mythicmobs.mechanics.PetExperienceMechanic(event));
                break;
            case "petname":
                event.register(new fr.nocsy.mcpets.mythicmobs.mechanics.PetNameMechanic(event));
                break;
            case "givepet":
                event.register(new fr.nocsy.mcpets.mythicmobs.mechanics.GivePetMechanic(event));
                break;
            case "droppetinventory":
                event.register(new fr.nocsy.mcpets.mythicmobs.mechanics.DropPetInventoryMechanic(event));
                break;
            case "droppetitem":
                event.register(new fr.nocsy.mcpets.mythicmobs.mechanics.DropPetItemMechanic(event));
                break;
            case "evolvepet":
                event.register(new fr.nocsy.mcpets.mythicmobs.mechanics.EvolvePetMechanic(event));
                break;
        }
    }

    @EventHandler
    public void onMythicConditionLoad(io.lumine.mythic.bukkit.events.MythicConditionLoadEvent event) {
        String name = event.getConditionName();
        if (name == null) return;

        String cleanName = name.toLowerCase();
        if (cleanName.startsWith("mcpets:")) {
            cleanName = cleanName.substring("mcpets:".length());
        }

        switch (cleanName) {
            case "petexperience":
            case "petexp":
                event.register(new fr.nocsy.mcpets.mythicmobs.conditions.PetExperienceCondition(event));
                break;
            case "pettaming":
            case "taming":
                event.register(new fr.nocsy.mcpets.mythicmobs.conditions.PetTamingCondition(event));
                break;
        }
    }

    @EventHandler
    public void onMythicTargeterLoad(io.lumine.mythic.bukkit.events.MythicTargeterLoadEvent event) {
        String name = event.getTargeterName();
        if (name == null) return;

        String cleanName = name.toLowerCase();
        if (cleanName.startsWith("mcpets:")) {
            cleanName = cleanName.substring("mcpets:".length());
        }

        switch (cleanName) {
            case "petowner":
            case "pet_owner":
                event.register(new fr.nocsy.mcpets.mythicmobs.targeters.TargeterPetOwner(event));
                break;
            case "petfromowner":
            case "pet_from_owner":
                event.register(new fr.nocsy.mcpets.mythicmobs.targeters.TargeterPetFromOwner(event));
                break;
        }
    }
}

