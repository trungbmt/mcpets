package fr.nocsy.mcpets.compat;

import org.jetbrains.annotations.NotNull;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import fr.nocsy.mcpets.data.Pet;
import fr.nocsy.mcpets.api.MCPetsAPI;
import fr.nocsy.mcpets.data.livingpets.PetStats;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;

public class PlaceholderAPICompat extends PlaceholderExpansion {

    @Override
    public String onPlaceholderRequest(Player player, @NotNull String identifier){
        String defaultOutput = "";
        
        if (player == null) return defaultOutput;
        
        Pet pet = MCPetsAPI.getActivePet(player.getUniqueId());
        if (pet == null) return defaultOutput;

        PetStats stats = pet.getPetStats();

        return switch(identifier.toUpperCase()){
            case "PET_NAME" -> pet.getCurrentName() != null ? pet.getCurrentName() : pet.getId();
            case "PET_FORMATTED_NAME", "PET_DISPLAY_NAME" -> pet.getFormattedName(pet.getCurrentName());
            case "PET_ID" -> pet.getId();
            case "PET_DISTANCE" -> String.valueOf(pet.getDistance());
            case "PET_HEALTH" -> String.valueOf(Math.round(stats != null
                    ? stats.getCurrentHealth() : pet.getActiveMob().getEntity().getHealth()
            ));
            case "PET_MAX_HEALTH" -> String.valueOf(Math.round(stats != null
                    ? stats.getMaxHealth() : pet.getActiveMob().getEntity().getMaxHealth()
            ));
            case "PET_ICON_NAME" -> pet.getIcon() != null
                    ? pet.getIcon().getItemMeta().getDisplayName()
                    : "No icon name found.";
            case "PET_LEVEL" -> stats != null
                    ? String.valueOf(stats.getLevel())
                    : "1";
            case "PET_MAX_LEVEL" -> String.valueOf(pet.getMaxLevel());
            case "PET_PHASE", "PET_PHASE_INDEX" -> stats != null
                    ? String.valueOf(stats.getCurrentPhaseIndex())
                    : "1";
            case "PET_PHASE_NAME" -> stats != null
                    ? stats.getCurrentPhase().getName()
                    : "Phase 1";
            case "PET_LEVEL_NAME" -> stats != null
                    ? stats.getCurrentLevel().getLevelName()
                    : "Level not found: Pet is not a living pet.";
            case "PET_LEVEL_INDEX" -> stats != null
                    ? String.valueOf(stats.getCurrentLevelIndex())
                    : "Level not found: Pet is not a living pet.";
            case "PET_EXP" -> stats != null
                    ? String.valueOf(Math.round(stats.getExperience()))
                    : "Exp not found: Pet is not a living pet.";
            case "PET_EXP_REQ", "PET_EXP_REQUIRED" -> stats != null
                    ? String.valueOf(Math.round(fr.nocsy.mcpets.data.livingpets.PetExpTable.getExpForNextLevel(stats.getLevel())))
                    : "0";
            case "PET_EXP_PERCENT" -> {
                if (stats == null) yield "0%";
                if (stats.getLevel() >= pet.getMaxLevel()) yield "100%";
                double curBase = fr.nocsy.mcpets.data.livingpets.PetExpTable.getTotalExpToReach(stats.getLevel());
                double nextBase = fr.nocsy.mcpets.data.livingpets.PetExpTable.getTotalExpToReach(stats.getLevel() + 1);
                double ratio = (stats.getExperience() - curBase) / Math.max(1.0, nextBase - curBase);
                int pct = Math.clamp((int)(ratio * 100), 0, 100);
                yield pct + "%";
            }
            case "PET_OWNER_NAME" -> Bukkit.getPlayer(pet.getOwner()) != null ? Bukkit.getPlayer(pet.getOwner()).getName() : "";
            case "PET_OWNER_UUID" -> pet.getOwner() != null ? pet.getOwner().toString() : "";
            case "PET_POWER" -> stats != null
                    ? String.valueOf(Math.round(stats.getPower()))
                    : "Power not found: Pet is not a living pet.";
            case "PET_DAMAGE_MODIFIER" -> stats != null
                    ? String.valueOf(Math.round(stats.getDamageModifier()))
                    : "Damage modifier not found: Pet is not a living pet.";
            case "PET_RESISTANCE_MODIFIER" -> stats != null
                    ? String.valueOf(Math.round(stats.getResistanceModifier()))
                    : "Resistance modifier not found: Pet is not a living pet.";
            case "PET_REGEN", "PET_REGENERATION" -> stats != null
                    ? fr.nocsy.mcpets.utils.Utils.formatDouble(stats.getBaseRegeneration() + (pet.getOwner() != null ? fr.nocsy.mcpets.data.livingpets.PetEquipment.get(pet.getOwner(), pet.getId()).getTotalBonusRegen() : 0.0))
                    : "0";
            case "PET_BASE_MAX_HEALTH", "PET_BASE_HEALTH" -> stats != null ? String.valueOf(Math.round(stats.getBaseMaxHealth())) : "0";
            case "PET_BASE_REGEN", "PET_BASE_REGENERATION" -> stats != null ? fr.nocsy.mcpets.utils.Utils.formatDouble(stats.getBaseRegeneration()) : "0";
            case "PET_BASE_DAMAGE_MODIFIER" -> stats != null ? String.valueOf(Math.round(stats.getBaseDamageModifier())) : "0";
            case "PET_BASE_RESISTANCE_MODIFIER" -> stats != null ? String.valueOf(Math.round(stats.getBaseResistanceModifier())) : "0";
            case "PET_BASE_POWER" -> stats != null ? String.valueOf(Math.round(stats.getBasePower())) : "0";
            case "PET_EQUIPMENT_DAMAGE" -> String.valueOf(pet.getOwner() != null ? fr.nocsy.mcpets.data.livingpets.PetEquipment.get(pet.getOwner(), pet.getId()).getTotalBonusDamage() : 0.0);
            case "PET_EQUIPMENT_HEALTH" -> String.valueOf(pet.getOwner() != null ? fr.nocsy.mcpets.data.livingpets.PetEquipment.get(pet.getOwner(), pet.getId()).getTotalBonusHealth() : 0.0);
            case "PET_RATING", "PET_OVERALL_RATING" -> stats != null ? stats.getOverallRating() : "§7Chưa đánh giá";
            case "PET_SCORE", "PET_OVERALL_SCORE" -> stats != null ? (stats.getOverallScorePercent() + "%") : "0%";
            case "PET_HEALTH_RATING" -> stats != null ? stats.getHealthRating() : "";
            case "PET_REGEN_RATING", "PET_REGENERATION_RATING" -> stats != null ? stats.getRegenerationRating() : "";
            case "PET_DAMAGE_RATING" -> stats != null ? stats.getDamageRating() : "";
            case "PET_RESISTANCE_RATING" -> stats != null ? stats.getResistanceRating() : "";
            case "PET_POWER_RATING" -> stats != null ? stats.getPowerRating() : "";
            default -> defaultOutput;
        };
    }

    @NotNull
    @Override
    public String getIdentifier() {
        return "mcpets";
    }

    @NotNull
    @Override
    public String getAuthor() {
        return "MCPets";
    }

    @NotNull
    @Override
    public String getVersion() {
        return "1.0.0";
    }

}
