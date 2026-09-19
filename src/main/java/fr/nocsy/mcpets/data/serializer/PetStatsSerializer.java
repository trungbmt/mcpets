package fr.nocsy.mcpets.data.serializer;

import com.google.gson.Gson;
import fr.nocsy.mcpets.data.Pet;
import fr.nocsy.mcpets.data.livingpets.PetLevel;
import fr.nocsy.mcpets.data.livingpets.PetStats;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;

import java.util.Base64;
import java.util.UUID;

public class PetStatsSerializer {

    @Getter
    // Reference to the actual pet
    private String petId;
    @Getter
    private UUID petOwner;
    @Getter
    // Handles the health of the Pet
    private double currentHealth;
    @Getter
    // Handles the experience of the pet
    private double experience;
    @Getter
    // Handles the levels
    private String levelId;
    @Getter
    private int level;

    @Getter
    private double healthSpread;
    @Getter
    private double regenSpread;
    @Getter
    private double damageSpread;
    @Getter
    private double resistanceSpread;
    @Getter
    private double powerSpread;

    private PetStatsSerializer(String petId,
                              UUID petOwner,
                              double currentHealth,
                              double experience,
                              String levelId,
                              int level,
                              double healthSpread,
                              double regenSpread,
                              double damageSpread,
                              double resistanceSpread,
                              double powerSpread) {
        this.petId = petId;
        this.petOwner = petOwner;
        this.currentHealth = currentHealth;
        this.experience = experience;
        this.levelId = levelId;
        this.level = level;
        this.healthSpread = healthSpread;
        this.regenSpread = regenSpread;
        this.damageSpread = damageSpread;
        this.resistanceSpread = resistanceSpread;
        this.powerSpread = powerSpread;
    }

    /**
     * Build the serializer from the pet stats instance
     */
    public static PetStatsSerializer build(@NotNull PetStats stats) {
        String lvlId = stats.getCurrentLevel() != null ? stats.getCurrentLevel().getLevelId() : "default";
        String id = (stats.getPet() != null) ? stats.getPet().getId() : "";
        UUID owner = (stats.getPet() != null) ? stats.getPet().getOwner() : null;
        return new PetStatsSerializer(id,
                                    owner,
                                    stats.getCurrentHealth(),
                                    stats.getExperience(),
                                    lvlId,
                                    stats.getLevel(),
                                    stats.getHealthSpread(),
                                    stats.getRegenSpread(),
                                    stats.getDamageSpread(),
                                    stats.getResistanceSpread(),
                                    stats.getPowerSpread());
    }

    /**
     * Rebuild the PetStats from the serialized
     */
    public PetStats buildStats() {
        Pet template = Pet.getFromId(petId);
        if (template == null) {
            fr.nocsy.mcpets.data.config.PetConfig cfg = fr.nocsy.mcpets.data.config.PetConfig.getConfig(petId);
            if (cfg != null && cfg.getPet() != null) {
                template = cfg.getPet();
            }
        }
        if (template == null)
            return null;
        Pet pet = template.copy();

        int resolvedLevel = level;
        if (resolvedLevel <= 0) {
            if (experience > 0) {
                resolvedLevel = fr.nocsy.mcpets.data.livingpets.PetExpTable.getLevelFromTotalExp(experience, pet.getMaxLevel());
            } else if (levelId != null && !levelId.isEmpty() && pet.getPetLevels() != null && !pet.getPetLevels().isEmpty()) {
                for (int i = 0; i < pet.getPetLevels().size(); i++) {
                    if (pet.getPetLevels().get(i).getLevelId().equalsIgnoreCase(levelId)) {
                        resolvedLevel = i + 1;
                        break;
                    }
                }
                if (resolvedLevel <= 0) resolvedLevel = 1;
            } else {
                resolvedLevel = 1;
            }
        }

        PetStats stats = new PetStats(pet, experience, currentHealth, resolvedLevel,
                healthSpread, regenSpread, damageSpread, resistanceSpread, powerSpread);
        pet.setPetStats(stats);
        pet.setOwner(petOwner);
        return stats;
    }

    /**
     * Get the JSON representation of the pet stats
     */
    public String JSONformatted() {
        return new Gson().toJson(this);
    }

    /**
     * Return a string representation of the object
     */
    public String serialize() {
        String jsonStr = JSONformatted();
        jsonStr = Base64.getEncoder().encodeToString(jsonStr.getBytes());
        return jsonStr;
    }

    /**
     * Returns the object unserialized from the given serialized string
     */
    public static PetStatsSerializer unserialize(String serialized) {
        String decoded = new String(Base64.getDecoder().decode(serialized.getBytes()));
        if (decoded.isEmpty())
            return null;
        return new Gson().fromJson(decoded, PetStatsSerializer.class);
    }
}
