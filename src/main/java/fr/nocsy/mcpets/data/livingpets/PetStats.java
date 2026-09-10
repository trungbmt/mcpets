package fr.nocsy.mcpets.data.livingpets;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.ArrayList;
import java.util.Optional;
import java.util.stream.Collectors;

import lombok.Getter;
import lombok.Setter;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import fr.nocsy.mcpets.MCPets;
import fr.nocsy.mcpets.data.Pet;
import fr.nocsy.mcpets.utils.Utils;
import fr.nocsy.mcpets.utils.PetTimer;
import fr.nocsy.mcpets.data.sql.Databases;
import fr.nocsy.mcpets.data.sql.PlayerData;
import fr.nocsy.mcpets.utils.debug.Debugger;
import fr.nocsy.mcpets.data.config.GlobalConfig;
import fr.nocsy.mcpets.events.PetGainExperienceEvent;
import fr.nocsy.mcpets.data.serializer.PetStatsSerializer;

public class PetStats {

    //------------ Object code -------------//

    @Getter
    @Setter
    // Reference to the actual pet
    private Pet pet;

    @Getter
    // Handles the health of the Pet
    private double currentHealth;
    @Getter
    private PetTimer regenerationTimer;

    @Getter
    // Handles the total cumulative experience of the pet
    private double experience;

    @Getter
    // Handles current numerical level (1 - maxLevel)
    private int level = 1;

    @Getter
    // How long before the pet can be respawned after being dead (in seconds)
    private PetTimer respawnTimer;

    @Getter
    // How long before the pet can be respawned after being revoked (in seconds)
    private PetTimer revokeTimer;

    // Flag to ensure timers are not triggered during initial setup
    private boolean initializingRun = true;

    /**
     * Primary constructor with explicit numerical level
     */
    public PetStats(Pet pet,
                    double experience,
                    double currentHealth,
                    int level) {
        this.pet = pet;
        this.experience = Math.max(0, experience);
        int maxLvl = pet != null ? pet.getMaxLevel() : 100;
        this.level = Math.max(1, Math.min(level, maxLvl));

        updateChangingData();
        if (currentHealth > 0) {
            this.currentHealth = Math.min(currentHealth, getMaxHealth());
        } else {
            this.currentHealth = getMaxHealth();
        }
        launchRegenerationTimer();
    }

    /**
     * Legacy constructor taking PetLevel for backward compatibility
     */
    public PetStats(Pet pet,
                    double experience,
                    double currentHealth,
                    PetLevel currentLevel) {
        this(pet, experience, currentHealth, resolveLevelFromPetLevel(pet, currentLevel, experience));
    }

    private static int resolveLevelFromPetLevel(Pet pet, PetLevel currentLevel, double experience) {
        if (pet == null) return 1;
        if (currentLevel != null && pet.getPetLevels() != null && !pet.getPetLevels().isEmpty()) {
            for (int i = 0; i < pet.getPetLevels().size(); i++) {
                if (pet.getPetLevels().get(i).getLevelId().equalsIgnoreCase(currentLevel.getLevelId())) {
                    return i + 1;
                }
            }
        }
        return PetExpTable.getLevelFromTotalExp(experience, pet.getMaxLevel());
    }

    /**
     * Get the active PetPhase for the current level
     */
    public PetPhase getCurrentPhase() {
        if (pet == null) {
            return new PetPhase("default", 1, "Phase 1", 1, 100, 0, 40, 100, 0.2, 0.5, 1.0, 1.5, 1.0, 1.5, 1.0, 2.0, 15, 0, 0, null, null, null, 1.0);
        }
        return pet.getPhase(level);
    }

    /**
     * Get the 1-based index of the current phase (e.g. 1, 2, 3)
     */
    public int getCurrentPhaseIndex() {
        return getCurrentPhase().getPhaseIndex();
    }

    /**
     * Returns phase index for MythicMobs placeholder compatibility (<pet.level.index>)
     */
    public int getCurrentLevelIndex() {
        return getCurrentPhaseIndex();
    }

    /**
     * Dynamically constructs the active PetLevel representation for the current level
     */
    public PetLevel getCurrentLevel() {
        PetPhase phase = getCurrentPhase();
        return new PetLevel(
                pet,
                phase.getPhaseId(),
                null,
                0,
                false,
                phase.getScaledHealth(level),
                phase.getScaledRegeneration(level),
                phase.getScaledResistanceModifier(level),
                phase.getScaledDamageModifier(level),
                phase.getScaledPower(level),
                phase.getRespawnCooldown(),
                phase.getRevokeCooldown(),
                phase.getInventoryExtension(),
                phase.getName() + " (Lv." + level + ")",
                PetExpTable.getTotalExpToReach(level),
                phase.getRequiredPlayerLevel(),
                phase.getAnnouncementText(),
                phase.getAnnouncementType(),
                phase.getEvolutionSkill()
        );
    }

    /**
     * Dynamically constructs the PetLevel representation for the next level
     */
    public PetLevel getNextLevel() {
        int maxLvl = pet != null ? pet.getMaxLevel() : 100;
        if (level >= maxLvl) {
            return getCurrentLevel();
        }
        PetPhase nextPhase = pet.getPhase(level + 1);
        return new PetLevel(
                pet,
                nextPhase.getPhaseId(),
                null,
                0,
                false,
                nextPhase.getScaledHealth(level + 1),
                nextPhase.getScaledRegeneration(level + 1),
                nextPhase.getScaledResistanceModifier(level + 1),
                nextPhase.getScaledDamageModifier(level + 1),
                nextPhase.getScaledPower(level + 1),
                nextPhase.getRespawnCooldown(),
                nextPhase.getRevokeCooldown(),
                nextPhase.getInventoryExtension(),
                nextPhase.getName() + " (Lv." + (level + 1) + ")",
                PetExpTable.getTotalExpToReach(level + 1),
                nextPhase.getRequiredPlayerLevel(),
                nextPhase.getAnnouncementText(),
                nextPhase.getAnnouncementType(),
                nextPhase.getEvolutionSkill()
        );
    }

    /**
     * Update the pet's health for the stats
     */
    public void updateHealth() {
        if (!pet.isStillHere()) return;
        currentHealth = pet.getActiveMob().getEntity().getHealth();
    }

    /**
     * Refresh data that changes with level / phase
     */
    private void updateChangingData() {
        refreshMaxHealth();
        PetPhase phase = getCurrentPhase();
        respawnTimer = new PetTimer(phase.getRespawnCooldown(), 20, () -> {
            if (initializingRun) {
                initializingRun = false;
                return;
            }
            if (GlobalConfig.getInstance().isAutoRespawn()) {
                Player p = Bukkit.getPlayer(pet.getOwner());
                if (p != null && Pet.getActivePets().get(pet.getOwner()) == null) {
                    pet.spawn(p.getLocation(), true);
                    Debugger.send("§aPet §6" + pet.getId() + "§a was autorespawned after death.");
                } else {
                    Debugger.send("§cPet §6" + pet.getId() + "§c was supposed to autorespawn, but the player already has a spawned pet with him, or is disconnected.");
                }
            }
        });
        revokeTimer = new PetTimer(phase.getRevokeCooldown(), 20, null);
    }

    /**
     * Launch the timers that should be triggered initially
     */
    public void launchTimers() {
        launchRespawnTimer();
    }

    /**
     * Launch regeneration timer
     */
    public void launchRegenerationTimer() {
        if (regenerationTimer != null && regenerationTimer.isRunning()) {
            return;
        }

        double baseRegen = getCurrentPhase().getScaledRegeneration(level);
        double bonusRegen = (pet != null && pet.getOwner() != null) ? PetEquipment.get(pet.getOwner(), pet.getId()).getTotalBonusRegen() : 0.0;
        if ((baseRegen + bonusRegen) <= 0) {
            return;
        }

        regenerationTimer = new PetTimer(Integer.MAX_VALUE, 20, null);
        regenerationTimer.launch(() -> {
            if (pet != null && pet.isStillHere()) {
                double bRegen = getCurrentPhase().getScaledRegeneration(level);
                double eRegen = (pet.getOwner() != null) ? PetEquipment.get(pet.getOwner(), pet.getId()).getTotalBonusRegen() : 0.0;
                double totalRegen = bRegen + eRegen;
                if (totalRegen > 0 && currentHealth < getMaxHealth()) {
                    setHealth(Math.min(currentHealth + totalRegen, getMaxHealth()));
                }
            } else {
                if (regenerationTimer != null) {
                    regenerationTimer.stop(null);
                }
            }
        });
    }

    /**
     * Launch the respawn timer
     */
    public void launchRespawnTimer() {
        if (respawnTimer == null) return;
        respawnTimer.launch(() -> {
            if (!isDead()) {
                respawnTimer.stop(null);
            }
        });
    }

    /**
     * Launch the revoke timer
     */
    public void launchRevokeTimer() {
        if (revokeTimer == null) return;
        revokeTimer.launch(null);
    }

    public boolean isDead() {
        return currentHealth <= 0;
    }

    public boolean isRespawnTimerRunning() {
        return respawnTimer != null && respawnTimer.isRunning();
    }

    public boolean isRevokeTimerRunning() {
        return revokeTimer != null && revokeTimer.isRunning();
    }

    /**
     * Reset the Max Health of the pet to the calculated value
     */
    public void refreshMaxHealth() {
        if (!pet.isStillHere()) return;
        double maxHp = getMaxHealth();
        if (currentHealth > maxHp) {
            currentHealth = maxHp;
        }
        syncBukkitHealth(currentHealth);
    }

    /**
     * Calculate maximum health (Base Scaled + MMOItems Equipment Bonus)
     */
    public double getMaxHealth() {
        double base = getCurrentPhase().getScaledHealth(level);
        UUID ownerId = (pet != null && pet.getOwner() != null) ? pet.getOwner() : null;
        if (ownerId == null && pet != null) {
            for (Map.Entry<UUID, List<Pet>> entry : Pet.getActivePets().entrySet()) {
                if (entry.getValue().contains(pet)) {
                    ownerId = entry.getKey();
                    break;
                }
            }
        }
        double bonus = (ownerId != null && pet != null) ? PetEquipment.get(ownerId, pet.getId()).getTotalBonusHealth() : 0.0;
        return base + bonus;
    }

    public void setHealth(double value) {
        double maxHp = getMaxHealth();
        value = Math.min(value, maxHp);
        currentHealth = value;

        if (pet != null && pet.isStillHere()) {
            syncBukkitHealth(value);
        }
    }

    private void syncBukkitHealth(double healthValue) {
        if (pet == null || pet.getActiveMob() == null) return;
        org.bukkit.entity.Entity ent = pet.getActiveMob().getEntity().getBukkitEntity();
        if (ent instanceof org.bukkit.entity.LivingEntity living) {
            double maxHp = getMaxHealth();
            org.bukkit.attribute.AttributeInstance attr = living.getAttribute(org.bukkit.attribute.Attribute.GENERIC_MAX_HEALTH);
            if (attr != null) {
                attr.setBaseValue(maxHp);
            }
            double clamped = Math.min(Math.max(1.0, healthValue), maxHp);
            living.setHealth(clamped);
        }
    }

    public void setDead() {
        setHealth(0);
        currentHealth = 0;
    }

    public double getRespawnHealth() {
        double coef = Math.clamp(GlobalConfig.getInstance().getPercentHealthOnRespawn(), 0.01, 1);
        return coef * getCurrentPhase().getScaledHealth(level);
    }

    /**
     * Returns the buffed applied value using pet food buffs
     */
    private double getBuffedModifier(double originalValue, PetFoodType modifier) {
        double value = originalValue;

        for (PetFoodBuff buff : PetFoodBuff.getBuffs(pet)) {
            if (buff.getType() != modifier) continue;
            value = buff.getOperator().get(value, buff.getPower());
        }
        return value;
    }

    public double getDamageModifier() {
        return getBuffedModifier(getCurrentPhase().getScaledDamageModifier(level), PetFoodType.BUFF_DAMAGE);
    }

    public double getResistanceModifier() {
        double value = getBuffedModifier(getCurrentPhase().getScaledResistanceModifier(level), PetFoodType.BUFF_RESISTANCE);
        if (value == 0) return 10E-5;
        return value;
    }

    public double getPower() {
        return getBuffedModifier(getCurrentPhase().getScaledPower(level), PetFoodType.BUFF_POWER);
    }

    public int getExtendedInventorySize() {
        return Math.min(pet.getDefaultInventorySize() + getCurrentPhase().getInventoryExtension(), 54);
    }

    /**
     * Add experience to the pet
     */
    public boolean addExperience(double value) {
        return addExperience(value, false);
    }

    public boolean addExperience(double value, boolean isManualFeed) {
        int maxLvl = pet != null ? pet.getMaxLevel() : 100;
        if (level >= maxLvl) {
            return false;
        }

        if (pet.getOwner() == null) return false;

        Player ownerPlayer = Bukkit.getPlayer(pet.getOwner());

        PetGainExperienceEvent event = new PetGainExperienceEvent(pet, value);
        Utils.callEvent(event);
        if (event.isCancelled()) return false;

        // Check if player level requirement is satisfied for next level
        if (level < maxLvl) {
            int playerLevel = Utils.getPlayerLevel(ownerPlayer);
            int reqPlayerLevel = pet.getPhase(level + 1).getRequiredPlayerLevel();
            double nextLevelExp = PetExpTable.getTotalExpToReach(level + 1);
            if (reqPlayerLevel > 0 && playerLevel < reqPlayerLevel) {
                if (experience >= nextLevelExp) {
                    experience = nextLevelExp;
                    if (isManualFeed && ownerPlayer != null) {
                        fr.nocsy.mcpets.data.config.Language.PET_REQUIRED_PLAYER_LEVEL.sendMessageFormatted(ownerPlayer,
                                new fr.nocsy.mcpets.data.config.FormatArg("%req_level%", Integer.toString(reqPlayerLevel)),
                                new fr.nocsy.mcpets.data.config.FormatArg("%next_level%", pet.getPhase(level + 1).getName()));
                    }
                    return true;
                }
                if (experience + event.getExperience() >= nextLevelExp) {
                    experience = nextLevelExp;
                    if (isManualFeed && ownerPlayer != null) {
                        fr.nocsy.mcpets.data.config.Language.PET_REQUIRED_PLAYER_LEVEL.sendMessageFormatted(ownerPlayer,
                                new fr.nocsy.mcpets.data.config.FormatArg("%req_level%", Integer.toString(reqPlayerLevel)),
                                new fr.nocsy.mcpets.data.config.FormatArg("%next_level%", pet.getPhase(level + 1).getName()));
                    }
                    return true;
                }
            }
        }

        // Add experience
        experience += event.getExperience();
        Debugger.send("§7adding " + event.getExperience() + "xp to pet " + pet.getId() + " (total: " + experience + ")");

        boolean levelUp = false;
        int oldPhaseIndex = getCurrentPhaseIndex();

        while (level < maxLvl) {
            double nextLevelExp = PetExpTable.getTotalExpToReach(level + 1);
            if (experience < nextLevelExp) {
                break;
            }

            int reqPlayerLevel = pet.getPhase(level + 1).getRequiredPlayerLevel();
            int playerLevel = Utils.getPlayerLevel(ownerPlayer);
            if (reqPlayerLevel > 0 && playerLevel < reqPlayerLevel) {
                experience = nextLevelExp;
                break;
            }

            level++;
            levelUp = true;
            Debugger.send("§aPet §7" + pet.getId() + "§a leveled up to §6Lv." + level);

            int newPhaseIndex = getCurrentPhaseIndex();
            if (newPhaseIndex != oldPhaseIndex) {
                Debugger.send("§aPet §7" + pet.getId() + "§a evolved to Phase §6" + newPhaseIndex + " (" + getCurrentPhase().getName() + ")");
                getCurrentPhase().playEvolution(pet.getOwner(), pet);
                oldPhaseIndex = newPhaseIndex;
            }
        }

        if (levelUp) {
            updateChangingData();
            if (pet.isStillHere() && pet.getActiveMob() != null) {
                org.bukkit.Location loc = pet.getActiveMob().getEntity().getBukkitEntity().getLocation().clone();
                pet.despawn(fr.nocsy.mcpets.data.PetDespawnReason.RELOAD);
                pet.spawn(loc, false);
            }
        }

        double maxTotalExp = PetExpTable.getTotalExpToReach(maxLvl);
        if (level >= maxLvl && experience > maxTotalExp) {
            experience = maxTotalExp;
        }

        save();
        return true;
    }

    public void setLevel(int targetLevel) {
        int maxLvl = pet != null ? pet.getMaxLevel() : 100;
        int oldPhaseIndex = getCurrentPhaseIndex();
        this.level = Math.max(1, Math.min(targetLevel, maxLvl));
        this.experience = PetExpTable.getTotalExpToReach(this.level);
        updateChangingData();
        int newPhaseIndex = getCurrentPhaseIndex();
        if (newPhaseIndex != oldPhaseIndex) {
            getCurrentPhase().playEvolution(pet.getOwner(), pet);
        }
        save();
    }

    public double getModifiedAttackDamages(double value) {
        return value * getDamageModifier();
    }

    public double getModifiedResistanceDamages(double value) {
        if (getResistanceModifier() == 0) return Integer.MAX_VALUE;
        return value / getResistanceModifier();
    }

    public String serialize() {
        PetStatsSerializer serializer = PetStatsSerializer.build(this);
        return serializer.serialize();
    }

    public static PetStats unserialize(String base64Str) {
        PetStatsSerializer serializer = PetStatsSerializer.unserialize(base64Str);
        if (serializer == null) return null;
        return serializer.buildStats();
    }

    public void save() {
        if (GlobalConfig.getInstance().isDatabaseSupport()) {
            PlayerData.saveDB();
            return;
        }

        PlayerData pd = PlayerData.get(pet.getOwner());
        if (pd != null) pd.save();
    }

    //------------ Static code -------------//

    private static List<PetStats> petStatsList = new ArrayList<>();

    public static List<PetStats> getPetStats(UUID owner) {
        return petStatsList.stream()
                .filter(petStats -> petStats.getPet().getOwner().equals(owner))
                .collect(Collectors.toList());
    }

    public static void remove(String petId) {
        petStatsList.removeIf(petStats -> petStats.getPet().getId().equals(petId));
    }

    public static void remove(UUID owner) {
        petStatsList.removeIf(stat -> stat.getPet().getOwner().equals(owner));
    }

    public static void remove(String petId, UUID owner) {
        petStatsList.removeIf(stat ->
                stat.getPet().getOwner().equals(owner)
                        && stat.getPet().getId().equals(petId));
    }

    public static void saveAll() {
        if (GlobalConfig.getInstance().isDatabaseSupport()) {
            PlayerData.saveDB();
            return;
        }

        new ArrayList<>(petStatsList).forEach(PetStats::save);
    }

    public static void saveStats() {
        long delay = (long) GlobalConfig.getInstance().getAutoSave() * 20;
        if (delay <= 0) return;

        if (GlobalConfig.getInstance().isDatabaseSupport()) {
            Bukkit.getScheduler().runTaskTimerAsynchronously(MCPets.getInstance(), () -> {
                for (Player p : Bukkit.getOnlinePlayers()) {
                    Databases.savePlayerData(p.getUniqueId());
                }
            }, delay, delay);
            return;
        }

        Bukkit.getScheduler().runTaskTimer(MCPets.getInstance(), () ->
                new ArrayList<>(petStatsList).forEach(PetStats::save), delay, delay);
    }

    public static PetStats get(String petId, UUID owner) {
        return petStatsList.stream()
                .filter(stat -> stat.getPet().getId().equals(petId) &&
                        stat.getPet().getOwner().equals(owner))
                .findFirst().orElse(null);
    }

    public static boolean register(PetStats petStats) {
        if (petStats.getPet() == null || petStats.getPet().getOwner() == null) {
            return false;
        }

        if (get(petStats.getPet().getId(), petStats.getPet().getOwner()) != null) {
            petStatsList.remove(get(petStats.getPet().getId(), petStats.getPet().getOwner()));
        }

        petStatsList.add(petStats);
        return true;
    }

    public static PetStats getPetStatsOnRespawnTimerRunning(UUID uuid) {
        return petStatsList.stream().filter(petStats ->
                petStats.getPet().getOwner().equals(uuid)
                        && petStats.isRespawnTimerRunning()).findFirst().orElse(null);
    }

    public void setStats(double experience, double currentHealth, int targetLevel) {
        int maxLvl = pet != null ? pet.getMaxLevel() : 100;
        this.experience = experience;
        this.level = Math.max(1, Math.min(targetLevel, maxLvl));
        this.currentHealth = currentHealth;

        updateChangingData();
        launchRegenerationTimer();
    }

    public void setStats(double experience, double currentHealth, PetLevel currentLevel) {
        setStats(experience, currentHealth, resolveLevelFromPetLevel(pet, currentLevel, experience));
    }

}
