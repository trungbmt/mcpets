package fr.nocsy.mcpets.data.livingpets;

import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import fr.nocsy.mcpets.MCPets;
import fr.nocsy.mcpets.data.Pet;
import fr.nocsy.mcpets.utils.PetAnnouncement;
import io.lumine.mythic.core.skills.SkillMetadataImpl;
import io.lumine.mythic.core.skills.SkillTriggers;

@Getter
public class PetPhase {

    private final String phaseId;
    private final int phaseIndex;
    private final String name;
    private final int minLevel;
    private final int maxLevel;
    private final int requiredPlayerLevel;

    private final double minHealth;
    private final double maxHealth;
    private final double minRegeneration;
    private final double maxRegeneration;
    private final double minDamageModifier;
    private final double maxDamageModifier;
    private final double minResistanceModifier;
    private final double maxResistanceModifier;
    private final double minPower;
    private final double maxPower;

    private final int respawnCooldown;
    private final int revokeCooldown;
    private final int inventoryExtension;

    private final String announcementText;
    private final PetAnnouncement announcementType;
    private final String evolutionSkill;
    private final double scale;

    public PetPhase(String phaseId,
                    int phaseIndex,
                    String name,
                    int minLevel,
                    int maxLevel,
                    int requiredPlayerLevel,
                    double minHealth,
                    double maxHealth,
                    double minRegeneration,
                    double maxRegeneration,
                    double minDamageModifier,
                    double maxDamageModifier,
                    double minResistanceModifier,
                    double maxResistanceModifier,
                    double minPower,
                    double maxPower,
                    int respawnCooldown,
                    int revokeCooldown,
                    int inventoryExtension,
                    String announcementText,
                    PetAnnouncement announcementType,
                    String evolutionSkill,
                    double scale) {
        this.phaseId = phaseId;
        this.phaseIndex = phaseIndex;
        this.name = name != null ? name : ("Phase " + phaseIndex);
        this.minLevel = minLevel;
        this.maxLevel = maxLevel;
        this.requiredPlayerLevel = requiredPlayerLevel;

        this.minHealth = minHealth;
        this.maxHealth = maxHealth;
        this.minRegeneration = minRegeneration;
        this.maxRegeneration = maxRegeneration;
        this.minDamageModifier = minDamageModifier;
        this.maxDamageModifier = maxDamageModifier;
        this.minResistanceModifier = minResistanceModifier;
        this.maxResistanceModifier = maxResistanceModifier;
        this.minPower = minPower;
        this.maxPower = maxPower;

        this.respawnCooldown = respawnCooldown;
        this.revokeCooldown = revokeCooldown;
        this.inventoryExtension = inventoryExtension;

        this.announcementText = announcementText;
        this.announcementType = announcementType != null ? announcementType : PetAnnouncement.CHAT;
        this.evolutionSkill = evolutionSkill;
        this.scale = scale > 0 ? scale : 1.0;
    }

    public boolean isLevelInRange(int level) {
        return level >= minLevel && level <= maxLevel;
    }

    public double getProgress(int level) {
        if (maxLevel <= minLevel) return 0.0;
        double clamped = Math.clamp(level, minLevel, maxLevel);
        return (clamped - minLevel) / (double) (maxLevel - minLevel);
    }

    public double getScaledHealth(int level) {
        return minHealth + getProgress(level) * (maxHealth - minHealth);
    }

    public double getScaledRegeneration(int level) {
        return minRegeneration + getProgress(level) * (maxRegeneration - minRegeneration);
    }

    public double getScaledDamageModifier(int level) {
        return minDamageModifier + getProgress(level) * (maxDamageModifier - minDamageModifier);
    }

    public double getScaledResistanceModifier(int level) {
        double val = minResistanceModifier + getProgress(level) * (maxResistanceModifier - minResistanceModifier);
        return val == 0 ? 10E-5 : val;
    }

    public double getScaledPower(int level) {
        return minPower + getProgress(level) * (maxPower - minPower);
    }

    public void playEvolution(UUID owner, Pet pet) {
        if (owner == null) return;
        Player p = Bukkit.getPlayer(owner);

        // Send announcement text
        if (p != null && announcementText != null && !announcementText.isEmpty()) {
            announcementType.announce(p, announcementText);
        }

        // Trigger MythicMobs skill if pet entity is active
        if (pet != null && pet.isStillHere() && pet.getActiveMob() != null && evolutionSkill != null && !evolutionSkill.isEmpty()) {
            try {
                MCPets.getMythicMobs().getSkillManager().getSkill(evolutionSkill).ifPresent(skill ->
                        skill.execute(new SkillMetadataImpl(SkillTriggers.CUSTOM, pet.getActiveMob(), pet.getActiveMob().getEntity())));
            } catch (Throwable ignored) {}
        }
    }
}
