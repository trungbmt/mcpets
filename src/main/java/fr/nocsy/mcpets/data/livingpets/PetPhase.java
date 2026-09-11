package fr.nocsy.mcpets.data.livingpets;

import java.util.Random;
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

    @Getter
    public static class StatConfig {
        private final double min;
        private final double max;
        private final double scale;
        private final double spread;
        private final double maxSpread;

        public StatConfig(double min, double max, double scale, double spread, double maxSpread) {
            this.min = min;
            this.max = max;
            this.scale = scale > 0 ? scale : 1.0;
            this.spread = Math.max(0.0, spread);
            this.maxSpread = Math.max(0.0, maxSpread);
        }

        public StatConfig(double min, double max) {
            this(min, max, 1.0, 0.0, 0.0);
        }

        public double calculateBase(int level, int minLevel) {
            int levels = Math.max(0, level - minLevel);
            double val = min + levels * scale;
            return Math.clamp(val, min, Math.max(min, max));
        }

        public double calculateWithSpread(int level, int minLevel, double rolledSpread) {
            int levels = Math.max(0, level - minLevel);
            double gain = levels * scale * (1.0 + rolledSpread);
            double val = min + gain;
            return Math.clamp(val, min, Math.max(min, max));
        }

        public double calculateBase(double progress) {
            return min + progress * (max - min);
        }

        public double rollSpread(Random random) {
            double limit = maxSpread > 0 ? maxSpread : (spread > 0 ? spread : 0.15);
            return (random.nextDouble() * 2.0 - 1.0) * limit;
        }
    }

    private final String phaseId;
    private final int phaseIndex;
    private final String name;
    private final int minLevel;
    private final int maxLevel;
    private final int requiredPlayerLevel;

    private final StatConfig healthConfig;
    private final StatConfig regenConfig;
    private final StatConfig damageConfig;
    private final StatConfig resistanceConfig;
    private final StatConfig powerConfig;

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
                    StatConfig healthConfig,
                    StatConfig regenConfig,
                    StatConfig damageConfig,
                    StatConfig resistanceConfig,
                    StatConfig powerConfig,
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

        this.healthConfig = healthConfig != null ? healthConfig : new StatConfig(10.0, 10.0);
        this.regenConfig = regenConfig != null ? regenConfig : new StatConfig(0.1, 0.1);
        this.damageConfig = damageConfig != null ? damageConfig : new StatConfig(1.0, 1.0);
        this.resistanceConfig = resistanceConfig != null ? resistanceConfig : new StatConfig(1.0, 1.0);
        this.powerConfig = powerConfig != null ? powerConfig : new StatConfig(1.0, 1.0);

        this.respawnCooldown = respawnCooldown;
        this.revokeCooldown = revokeCooldown;
        this.inventoryExtension = inventoryExtension;

        this.announcementText = announcementText;
        this.announcementType = announcementType != null ? announcementType : PetAnnouncement.CHAT;
        this.evolutionSkill = evolutionSkill;
        this.scale = scale > 0 ? scale : 1.0;
    }

    // Legacy constructor compatibility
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
        this(phaseId, phaseIndex, name, minLevel, maxLevel, requiredPlayerLevel,
                new StatConfig(minHealth, maxHealth),
                new StatConfig(minRegeneration, maxRegeneration),
                new StatConfig(minDamageModifier, maxDamageModifier),
                new StatConfig(minResistanceModifier, maxResistanceModifier),
                new StatConfig(minPower, maxPower),
                respawnCooldown, revokeCooldown, inventoryExtension,
                announcementText, announcementType, evolutionSkill, scale);
    }

    public double getMinHealth() { return healthConfig.getMin(); }
    public double getMaxHealth() { return healthConfig.getMax(); }
    public double getMinRegeneration() { return regenConfig.getMin(); }
    public double getMaxRegeneration() { return regenConfig.getMax(); }
    public double getMinDamageModifier() { return damageConfig.getMin(); }
    public double getMaxDamageModifier() { return damageConfig.getMax(); }
    public double getMinResistanceModifier() { return resistanceConfig.getMin(); }
    public double getMaxResistanceModifier() { return resistanceConfig.getMax(); }
    public double getMinPower() { return powerConfig.getMin(); }
    public double getMaxPower() { return powerConfig.getMax(); }

    public boolean isLevelInRange(int level) {
        return level >= minLevel && level <= maxLevel;
    }

    public double getProgress(int level) {
        if (maxLevel <= minLevel) return 0.0;
        double clamped = Math.clamp(level, minLevel, maxLevel);
        return (clamped - minLevel) / (double) (maxLevel - minLevel);
    }

    public double getScaledHealth(int level) {
        return healthConfig.calculateBase(level, minLevel);
    }

    public double getScaledRegeneration(int level) {
        return regenConfig.calculateBase(level, minLevel);
    }

    public double getScaledDamageModifier(int level) {
        return damageConfig.calculateBase(level, minLevel);
    }

    public double getScaledResistanceModifier(int level) {
        double val = resistanceConfig.calculateBase(level, minLevel);
        return val == 0 ? 10E-5 : val;
    }

    public double getScaledPower(int level) {
        return powerConfig.calculateBase(level, minLevel);
    }

    public double getScaledHealthWithSpread(int level, double spread) {
        return healthConfig.calculateWithSpread(level, minLevel, spread);
    }

    public double getScaledRegenWithSpread(int level, double spread) {
        return regenConfig.calculateWithSpread(level, minLevel, spread);
    }

    public double getScaledDamageWithSpread(int level, double spread) {
        return damageConfig.calculateWithSpread(level, minLevel, spread);
    }

    public double getScaledResistanceWithSpread(int level, double spread) {
        double val = resistanceConfig.calculateWithSpread(level, minLevel, spread);
        return val == 0 ? 10E-5 : val;
    }

    public double getScaledPowerWithSpread(int level, double spread) {
        return powerConfig.calculateWithSpread(level, minLevel, spread);
    }

    public void playEvolution(UUID owner, Pet pet) {
        if (owner == null) return;
        Player p = Bukkit.getPlayer(owner);

        // Send announcement text
        if (p != null && announcementText != null && !announcementText.isEmpty()) {
            org.bukkit.Material icon = (pet != null && pet.getIcon() != null)
                    ? pet.getIcon().getType()
                    : org.bukkit.Material.BONE;
            announcementType.announce(p, announcementText, icon);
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
