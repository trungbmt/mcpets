package fr.nocsy.mcpets.data.config;

import java.util.*;
import java.io.File;
import javax.annotation.Nullable;

import lombok.Getter;

import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import net.kyori.adventure.text.Component;

import dev.lone.itemsadder.api.CustomStack;

import com.nexomc.nexo.api.NexoItems;
import com.nexomc.nexo.items.ItemBuilder;

import fr.nocsy.mcpets.MCPets;
import fr.nocsy.mcpets.data.Pet;
import fr.nocsy.mcpets.data.Items;
import fr.nocsy.mcpets.PPermission;
import fr.nocsy.mcpets.utils.Utils;
import fr.nocsy.mcpets.data.PetSkin;
import fr.nocsy.mcpets.utils.PDCTag;
import fr.nocsy.mcpets.utils.debug.Debugger;
import fr.nocsy.mcpets.utils.PetAnnouncement;
import fr.nocsy.mcpets.data.livingpets.PetLevel;
import fr.nocsy.mcpets.data.livingpets.PetPhase;
import fr.nocsy.mcpets.data.livingpets.PetExpTable;

public class PetConfig extends AbstractConfig {

    private static Map<String, PetConfig> petConfigMapping = new HashMap<>();

    public static String getFilePath(final String petId) {
        final PetConfig config = getConfig(petId);
        if (config ==  null) return null;
        return getPath() + config.getFolderName() + "/" + config.getFileName();
    }

    public static PetConfig getConfig(final String petId) {
        return petConfigMapping.get(petId);
    }

    @Getter
    private Pet pet = null;

    /**
     * Base constructor of a pet configuration (one to one)
     * It will initialize the variables while loading the data
     */
    public PetConfig(final String folderName, final String fileName) {
        init(folderName, fileName);
        reload();
    }

    public void init(final String folderName, final String fileName) {
        super.init(folderName, fileName);

        if (getConfig().get("Id") == null)
            getConfig().set("Id", fileName.replace(".yml", ""));
        if (getConfig().get("MythicMob") == null)
            getConfig().set("MythicMob", "No MythicMob defined");
        if (getConfig().get("Permission") == null)
            getConfig().set("Permission", PPermission.USE.getPermission());
        if (getConfig().get("Distance") == null)
            getConfig().set("Distance", 6);
        if (getConfig().get("SpawnRange") == null)
            getConfig().set("SpawnRange", 3);
        if (getConfig().get("ComingBackRange") == null)
            getConfig().set("ComingBackRange", 3);
        reorderKeys("Id", "MythicMob", "Permission", "Distance", "SpawnRange", "ComingBackRange",
                "Mountable", "MountType", "MountPermission", "DespawnOnDismount", "AutoRide",
                "Invulnerable", "InventorySize", "UseDefaultMythicMobsName", "ShowNameTag",
                "DespawnSkill", "SpawnSkill", "Taming", "Icon", "Signals", "Levels");
        save();
    }

    /**
     * Load all the existing pets
     *
     * @param folderPath folder where to seek for the pets
     * @param clearPets whether the loaded pets should be cleared (only first call should do that)
     */
    public static void loadPets(final String folderPath, final boolean clearPets) {
        if (clearPets) {
            Bukkit.getConsoleSender().sendMessage("§9Loading pets... ");
            Pet.getObjectPets().clear();
        }

        final File folder = new File(folderPath);
        if (!folder.exists()) folder.mkdirs();

        final File[] files = folder.listFiles();
        if (files == null) return;
        for (final File file : files) {
            if (file.isDirectory()) {
                loadPets(file.getPath().replace("\\", "/"), false);
                continue;
            }

            final PetConfig petConfig = new PetConfig(folder.getPath().replace("\\", "/").replace(AbstractConfig.getPath(), ""), file.getName());

            if (petConfig.getPet() != null) {
                if (Pet.getObjectPets().stream().anyMatch(pet -> pet.getId().equalsIgnoreCase(petConfig.getPet().getId())))
                    Bukkit.getConsoleSender().sendMessage("  §c* " + petConfig.getPet().getId() + " could not be loaded: another pet with the same ID already exists.");
                else {
                    Debugger.send("  §7- " + petConfig.getPet().getId() + " loaded successfully.");
                    Pet.getObjectPets().add(petConfig.getPet());
                }
            }

        }


        Pet.getObjectPets().sort(Comparator.comparing(Pet::getId));

        if (clearPets)
            MCPets.getLog().info(Pet.getObjectPets().size() + " pets registered successfully !");
    }

    /**
     * Save the data within the file (unused for a PetConfig)
     */
    @Override
    public void save() {
        super.save();
    }

    /**
     * Load the data from the file to create an associated Pet
     */
    @Override
    public void reload() {
        // Loading the YAMLConfiguration object
        loadConfig();

        // Setting up the data
        final String id = getConfig().getString("Id");
        final String mobType = getConfig().getString("MythicMob");
        final String permission = getConfig().getString("Permission");
        final int distance = getConfig().getInt("Distance");
        final int spawnRange = getConfig().getInt("SpawnRange");
        final int comingBackRange = getConfig().getInt("ComingBackRange");
        final String despawnSkillName = getConfig().getString("DespawnSkill");
        final String tamingSkillName = getConfig().getString("Taming.TamingProgressSkill");
        final String tamingOverSkillName = getConfig().getString("Taming.TamingFinishedSkill");

        final boolean autoRide = getConfig().getBoolean("AutoRide");
        String mountType = getConfig().getString("MountType");
        final String mountPermission = getConfig().getString("MountPermission");
        final boolean despawnOnDismount = getConfig().getBoolean("DespawnOnDismount");
        int inventorySize = Math.max(Math.min(getConfig().getInt("InventorySize"), 54), 0);
        while (inventorySize < 54 && inventorySize % 9 != 0)
            inventorySize++;

        final List<String> signals = getConfig().getStringList("Signals.Values");
        boolean enableSignalStickFromMenu = true;
        if (getConfig().get("Signals.Item.GetFromMenu") != null)
            enableSignalStickFromMenu = getConfig().getBoolean("Signals.Item.GetFromMenu");

        if (id == null) {
            // Warning case on which something essential would be missing
            MCPets.getLog().warning("This pet could not be registered. Please check the configuration file to make sure you didn't miss anything.");
            MCPets.getLog().warning("Information about the registered pet : ");
            MCPets.getLog().warning("id : " + id);
            MCPets.getLog().warning("mobType : " + mobType);
            MCPets.getLog().warning("permission : " + permission);
            return;
        }

        this.pet = new Pet(id);

        petConfigMapping.put(id, this);
        pet.setMythicMobName(mobType);
        pet.setPermission(permission);
        pet.setMountPermission(mountPermission);
        if (getConfig().get("Mountable") == null) {
            pet.setMountable(GlobalConfig.getInstance().isMountable());
        } else {
            pet.setMountable(getConfig().getBoolean("Mountable"));
        }
        pet.setDisableDirectRightClickMount(getConfig().getBoolean("DisableDirectRightClickMount", false));
        if (mountType == null) mountType = "walking";
        pet.setDespawnOnDismount(despawnOnDismount);
        pet.setAutoRide(autoRide);
        if (getConfig().get("UseDefaultMythicMobsName") != null) {
            pet.setUseDefaultMythicMobNames(getConfig().getBoolean("UseDefaultMythicMobsName"));
        }
        if (getConfig().get("ShowNameTag") == null) {
            pet.setShowNameTag(GlobalConfig.getInstance().isShowNameTag());
        } else {
            pet.setShowNameTag(getConfig().getBoolean("ShowNameTag"));
        }
        pet.setDistance(distance);
        pet.setSpawnRange(spawnRange);
        pet.setComingBackRange(comingBackRange);
        pet.setMountType(mountType);
        pet.setDefaultInventorySize(inventorySize);
        pet.setSignals(signals);
        pet.setEnableSignalStickFromMenu(enableSignalStickFromMenu);

        pet.setDespawnSkill(despawnSkillName);
        pet.setTamingProgressSkill(tamingSkillName);
        pet.setTamingOverSkill(tamingOverSkillName);

        pet.setEggMmoItemType(getConfig().getString("EggItem.MMOItemType", "PET_EGG"));
        pet.setEggMmoItemId(getConfig().getString("EggItem.MMOItemId", null));

        if (getConfig().contains("LootItems.Allowed")) {
            pet.setLootAllowed(getConfig().getBoolean("LootItems.Allowed"));
        } else if (getConfig().contains("LootItems.Enabled") || getConfig().contains("LootItems.Radius") || getConfig().contains("LootItems.SpeedMultiplier") || getConfig().contains("LootItems")) {
            pet.setLootAllowed(true);
        } else {
            pet.setLootAllowed(false);
        }

        if (getConfig().contains("LootItems.Enabled")) {
            pet.setLootEnabled(getConfig().getBoolean("LootItems.Enabled"));
        } else {
            pet.setLootEnabled(false);
        }

        if (getConfig().contains("LootItems.Radius")) {
            pet.setLootRadius(getConfig().getDouble("LootItems.Radius"));
        }

        if (getConfig().contains("LootItems.SpeedMultiplier")) {
            pet.setLootSpeedMultiplier(getConfig().getDouble("LootItems.SpeedMultiplier"));
        } else {
            pet.setLootSpeedMultiplier(GlobalConfig.getInstance().getPetLootSpeedMultiplier());
        }

        final ItemStack icon = legacyItemRead(pet.getIcon(), true, pet.toString(), "§cIcon (not set)", "Icon");
        pet.setIcon(icon);

        final ItemStack signalStickItem = legacyItemRead(pet.getSignalStick(), false, Items.buildSignalStickTag(pet), "§cSignal stick (not set)", "Signals.Item");
        pet.setSignalStick(signalStickItem);

        reloadSkins();
        reloadLevels();
    }

    private ItemStack legacyItemRead(final ItemStack item, final boolean showStats, final String localName, final String defaultName, final String path) {
        ItemStack itemStack = null;
        try {
            itemStack = getConfig().getItemStack(path + ".Raw");
            final ItemMeta meta = itemStack.getItemMeta();
            PDCTag.set(meta, localName);
            itemStack.setItemMeta(meta);
            if (showStats) itemStack = pet.applyStats(itemStack);
            return itemStack;
        } catch (final Exception ignored) {}

        if (itemStack == null) {
            String name = getConfig().getString(path + ".Name");
            if (name == null || name.isEmpty()) {
                name = getConfig().getString(path + ".DisplayName");
            }
            if (name == null) {
                name = defaultName;
            }
            final String mat = getConfig().getString(path + ".Material");
            final String itemsAdder = getConfig().getString(path + ".ItemsAdder", "");
            final int data = getConfig().getInt(path + ".CustomModelData");
            final String textureBase = getConfig().getString(path + ".TextureBase64");
            final String itemModel = getConfig().getString(path + ".ItemModel");
            final String tooltipStyle = getConfig().getString(path + ".TooltipStyle");
            final List<String> description = getConfig().getStringList(path + ".Description");
            itemStack = pet.buildItem(
                    item, showStats, localName,
                    name, description, mat, data, textureBase, itemModel, tooltipStyle
            );
            // ItemsAdder compat
            if (MCPets.isItemsAdderLoaded() && !itemsAdder.isEmpty()) {
                final CustomStack customStack = CustomStack.getInstance(itemsAdder);
                if (customStack != null) {
                    final ItemStack iaItem = customStack.getItemStack();
                    itemStack = pet.buildItem(
                            iaItem,
                            showStats,
                            localName,
                            name,
                            description,
                            iaItem.getType().toString(),
                            iaItem.getItemMeta().getCustomModelData(),
                            textureBase,
                            null, null
                    );
                }
            }

            // Nexo integration — keep the original Nexo ItemStack to preserve item_model and all components
            if (MCPets.checkNexo()) {
                final String itemId = getConfig().getString(path + ".NexoId");
                if (itemId != null && !itemId.isEmpty()) {
                    final ItemBuilder builder = NexoItems.itemFromId(itemId);
                    if (builder != null) {
                        itemStack = builder.build();
                        final ItemMeta meta = itemStack.getItemMeta();
                        PDCTag.set(meta, localName);

                        if (name != null) {
                            String iconName = Utils.applyPlaceholders(pet.getOwner(), name);
                            meta.displayName(Utils.toComponent(iconName));
                        }

                        if (description != null) {
                            List<Component> desc = new ArrayList<>();

                            for (String s : description) {
                                desc.add(Utils.toComponent(Utils.applyPlaceholders(pet.getOwner(), s)));
                            }

                            meta.lore(desc);
                        }

                        itemStack.setItemMeta(meta);
                        if (showStats) itemStack = pet.applyStats(itemStack);

                        return itemStack;
                    }
                }
            }
        }
        return itemStack;
    }

    private PetPhase.StatConfig getStatConfig(String key, String statName, double defMin, double defMax) {
        double min = defMin;
        double max = defMax;
        double scale = 1.0;
        double spread = 0.0;
        double maxSpread = 0.0;

        if (getConfig().contains(key + "." + statName)) {
            if (getConfig().isConfigurationSection(key + "." + statName)) {
                min = getConfig().getDouble(key + "." + statName + ".Min", defMin);
                max = getConfig().getDouble(key + "." + statName + ".Max", min);
                scale = getConfig().getDouble(key + "." + statName + ".Scale", 1.0);
                spread = getConfig().getDouble(key + "." + statName + ".Spread", 0.05);
                maxSpread = getConfig().getDouble(key + "." + statName + ".MaxSpread", 0.15);
            } else if (getConfig().isDouble(key + "." + statName) || getConfig().isInt(key + "." + statName)) {
                min = getConfig().getDouble(key + "." + statName);
                max = min;
            }
        } else {
            if (getConfig().contains(key + ".Min" + statName)) {
                min = getConfig().getDouble(key + ".Min" + statName, defMin);
            }
            if (getConfig().contains(key + ".Max" + statName)) {
                max = getConfig().getDouble(key + ".Max" + statName, min);
            }
        }
        return new PetPhase.StatConfig(min, max, scale, spread, maxSpread);
    }

    private double getStatMin(String key, String statName, double def) {
        if (getConfig().contains(key + "." + statName + ".Min")) {
            return getConfig().getDouble(key + "." + statName + ".Min");
        }
        if (getConfig().contains(key + ".Min" + statName)) {
            return getConfig().getDouble(key + ".Min" + statName);
        }
        if (getConfig().isDouble(key + "." + statName) || getConfig().isInt(key + "." + statName)) {
            return getConfig().getDouble(key + "." + statName);
        }
        return def;
    }

    private double getStatMax(String key, String statName, double def) {
        if (getConfig().contains(key + "." + statName + ".Max")) {
            return getConfig().getDouble(key + "." + statName + ".Max");
        }
        if (getConfig().contains(key + ".Max" + statName)) {
            return getConfig().getDouble(key + ".Max" + statName);
        }
        if (getConfig().isDouble(key + "." + statName) || getConfig().isInt(key + "." + statName)) {
            return getConfig().getDouble(key + "." + statName);
        }
        return def;
    }

    private void reloadLevels() {
        reloadPhasesAndLevels();
    }

    private void reloadPhasesAndLevels() {
        final List<PetPhase> phases = new ArrayList<>();
        final List<PetLevel> levels = new ArrayList<>();

        // 1. Try parsing modern "Phases:" configuration
        List<String> phaseKeys = getConfig().getKeys(true).stream()
                .filter(key -> key.startsWith("Phases.") && key.replace(".", ";").split(";").length == 2)
                .toList();

        if (!phaseKeys.isEmpty()) {
            for (String key : phaseKeys) {
                String phaseId = key.replace(".", ";").split(";")[1];
                int phaseIndex;
                try {
                    phaseIndex = Integer.parseInt(phaseId);
                } catch (Exception e) {
                    phaseIndex = phases.size() + 1;
                }

                String name = getConfig().getString(key + ".Name", "Phase " + phaseIndex);

                int minLevel = 1;
                int maxLevel = 100;
                if (getConfig().contains(key + ".LevelRange")) {
                    String range = getConfig().getString(key + ".LevelRange", "1-100");
                    if (range.contains("-")) {
                        String[] parts = range.split("-");
                        try {
                            minLevel = Integer.parseInt(parts[0].trim());
                            maxLevel = Integer.parseInt(parts[1].trim());
                        } catch (Exception ignored) {}
                    }
                } else {
                    minLevel = getConfig().getInt(key + ".MinLevel", minLevel);
                    maxLevel = getConfig().getInt(key + ".MaxLevel", maxLevel);
                }

                int requiredPlayerLevel = getConfig().getInt(key + ".RequiredPlayerLevel",
                        getConfig().getInt(key + ".RequiredLevel", 0));

                PetPhase.StatConfig healthConfig = getStatConfig(key, "MaxHealth", 10.0, 10.0);
                PetPhase.StatConfig regenConfig = getStatConfig(key, "Regeneration", 0.1, 0.1);
                PetPhase.StatConfig damageConfig = getStatConfig(key, "DamageModifier", 1.0, 1.0);
                PetPhase.StatConfig resistConfig = getStatConfig(key, "ResistanceModifier", 1.0, 1.0);
                PetPhase.StatConfig powerConfig = getStatConfig(key, "Power", 1.0, 1.0);

                int respawnCooldown = getConfig().getInt(key + ".Cooldowns.Respawn",
                        getConfig().getInt(key + ".RespawnCooldown", GlobalConfig.getInstance().getDefaultRespawnCooldown()));
                int revokeCooldown = getConfig().getInt(key + ".Cooldowns.Revoke",
                        getConfig().getInt(key + ".RevokeCooldown", 0));
                int inventoryExtension = getConfig().getInt(key + ".InventoryExtension", 0);

                String announcementText = getConfig().getString(key + ".Announcement.Text", null);
                PetAnnouncement announcementType = PetAnnouncement.CHAT;
                if (getConfig().contains(key + ".Announcement.Type")) {
                    announcementType = Arrays.stream(PetAnnouncement.values())
                            .filter(type -> type.name().equalsIgnoreCase(getConfig().getString(key + ".Announcement.Type")))
                            .findFirst().orElse(PetAnnouncement.CHAT);
                }
                String evolutionSkill = getConfig().getString(key + ".Announcement.Skill", null);
                double scale = getConfig().getDouble(key + ".Scale", 1.0);

                PetPhase phase = new PetPhase(phaseId, phaseIndex, name, minLevel, maxLevel, requiredPlayerLevel,
                        healthConfig, regenConfig, damageConfig, resistConfig, powerConfig,
                        respawnCooldown, revokeCooldown, inventoryExtension,
                        announcementText, announcementType, evolutionSkill, scale);

                phases.add(phase);
            }

            phases.sort(Comparator.comparingInt(PetPhase::getMinLevel));
            pet.setPetPhases(phases);

            int configuredMaxLevel = getConfig().getInt("MaxLevel", 0);
            if (configuredMaxLevel > 0) {
                pet.setMaxLevel(configuredMaxLevel);
            } else if (!phases.isEmpty()) {
                pet.setMaxLevel(phases.get(phases.size() - 1).getMaxLevel());
            }

            // Populate synthetic PetLevel list for legacy compatibility
            for (PetPhase phase : phases) {
                PetLevel syntheticLevel = new PetLevel(pet, phase.getPhaseId(), null, 0, false,
                        phase.getMinHealth(), phase.getMinRegeneration(), phase.getMinResistanceModifier(),
                        phase.getMinDamageModifier(), phase.getMinPower(), phase.getRespawnCooldown(),
                        phase.getRevokeCooldown(), phase.getInventoryExtension(), phase.getName(),
                        PetExpTable.getTotalExpToReach(phase.getMinLevel()), phase.getRequiredPlayerLevel(),
                        phase.getAnnouncementText(), phase.getAnnouncementType(), phase.getEvolutionSkill());
                levels.add(syntheticLevel);
            }
            pet.setPetLevels(levels);
            return;
        }

        // 2. Fallback: Parse legacy "Levels:" configuration
        final List<String> keys = getConfig().getKeys(true).stream()
                .filter(key ->
                        key.contains("Levels") &&
                        key.replace(".", ";").split(";").length == 2)
                .toList();

        for (final String key : keys) {
            final String levelId = key.replace(".", ";").split(";")[1];

            String evolutionId = null;
            int delayBeforeEvolution = 0;
            boolean removePrevious = true;
            final double maxHealth = Optional.of(getConfig().getDouble(key + ".MaxHealth")).orElse(10D);
            final double regeneration = Optional.of(getConfig().getDouble(key + ".Regeneration")).orElse(0.1);
            final double resistanceModifier = Optional.of(getConfig().getDouble(key + ".ResistanceModifier")).orElse(1D);
            final double damageModifier = Optional.of(getConfig().getDouble(key + ".DamageModifier")).orElse(1D);
            final double power = Optional.of(getConfig().getDouble(key + ".Power")).orElse(1D);
            final int respawnCooldown = Optional.of(getConfig().getInt(key + ".Cooldowns.Respawn")).orElse(GlobalConfig.getInstance().getDefaultRespawnCooldown());
            final int revokeCooldown = Optional.of(getConfig().getInt(key + ".Cooldowns.Revoke")).orElse(0);
            final int inventoryExtension = Optional.of(getConfig().getInt(key + ".InventoryExtension")).orElse(0);
            final String levelName = getConfig().getString(key + ".Name");
            final double expThreshold = getConfig().getDouble(key + ".ExperienceThreshold");
            final int requiredPlayerLevel = getConfig().get(key + ".RequiredPlayerLevel") != null
                    ? getConfig().getInt(key + ".RequiredPlayerLevel")
                    : getConfig().getInt(key + ".RequiredLevel", 0);
            String announcement = null;
            PetAnnouncement announcementType = null;
            final String mythicSkill = Optional.ofNullable(getConfig().getString(key + ".Announcement.Skill")).orElse(null);

            if (getConfig().get(key + ".Evolution.PetId") != null) {
                evolutionId = getConfig().getString(key + ".Evolution.PetId");
                delayBeforeEvolution = Optional.of(getConfig().getInt(key + ".Evolution.DelayBeforeEvolution")).orElse(0);
                removePrevious = getConfig().get(key + ".Evolution.RemoveAccess") == null ||
                        getConfig().getBoolean(key + ".Evolution.RemoveAccess");
            }
            if (getConfig().get(key + ".Announcement.Text") != null) {
                announcement = getConfig().getString(key + ".Announcement.Text");
                announcementType = Arrays.stream(PetAnnouncement.values())
                        .filter(type -> type.name().equalsIgnoreCase(getConfig().getString(key + ".Announcement.Type")))
                        .findFirst().orElse(PetAnnouncement.CHAT);
            }

            final PetLevel petLevel = new PetLevel(pet,
                    levelId,
                    evolutionId,
                    delayBeforeEvolution,
                    removePrevious,
                    maxHealth,
                    regeneration,
                    resistanceModifier,
                    damageModifier,
                    power,
                    respawnCooldown,
                    revokeCooldown,
                    inventoryExtension,
                    levelName,
                    expThreshold,
                    requiredPlayerLevel,
                    announcement,
                    announcementType,
                    mythicSkill);

            levels.add(petLevel);
        }

        levels.sort(PetLevel::compareTo);
        pet.setPetLevels(levels);

        // Convert legacy levels to PetPhase list
        if (!levels.isEmpty()) {
            for (int i = 0; i < levels.size(); i++) {
                PetLevel l = levels.get(i);
                int pIndex = i + 1;
                PetPhase phase = new PetPhase(l.getLevelId(), pIndex, l.getLevelName(), pIndex, pIndex,
                        l.getRequiredPlayerLevel(), l.getMaxHealth(), l.getMaxHealth(),
                        l.getRegeneration(), l.getRegeneration(), l.getDamageModifier(), l.getDamageModifier(),
                        l.getResistanceModifier(), l.getResistanceModifier(), l.getPower(), l.getPower(),
                        l.getRespawnCooldown(), l.getRevokeCooldown(), l.getInventoryExtension(),
                        l.getAnnouncement(), l.getAnnouncementType(), l.getMythicSkill(), 1.0);
                phases.add(phase);
            }
            pet.setPetPhases(phases);
            pet.setMaxLevel(phases.size());
        }
    }

    /**
     * Method used only for the editor to register a clean level to the pet
     */
    public void registerCleanPetLevel(@Nullable String levelId) {
        if (levelId == null) levelId = UUID.randomUUID().toString();

        double defaultExp = 0.0;
        if (!pet.getPetLevels().isEmpty()) {
            defaultExp = pet.getPetLevels().get(pet.getPetLevels().size() - 1).getExpThreshold() + 100;
        }

        getConfig().set("Levels." + levelId + ".Name", levelId);
        getConfig().set("Levels." + levelId + ".ExperienceThreshold", defaultExp);
        save();

        // Then we reload the level cache
        reloadLevels();
    }

    public void deletePetLevel(final String levelId) {

        final PetLevel petLevel = pet.getPetLevels().stream().filter(level -> level.getLevelId().equals(levelId)).findFirst().orElse(null);
        if (petLevel == null) return;

        getConfig().set("Levels." + levelId, null);
        save();

        // Then we reload the cache
        reloadLevels();
    }

    private void reloadSkins() {
        PetSkin.clearList(pet);

        final List<String> keys = getConfig().getKeys(true).stream()
                .filter(key ->
                        key.contains("Skins") &&
                                key.replace(".", ";").split(";").length == 2)
                .toList();

        for (final String key : keys) {
            final String mythicMobId = getConfig().getString(key + ".MythicMob");
            final String skinPerm = getConfig().getString(key + ".Permission");

            final ItemStack skinIcon = legacyItemRead(null, false, "", "§cSkin icon (not set)", key + ".Icon");

            PetSkin.load(key, pet, mythicMobId, skinPerm, skinIcon);
        }
    }

    public void registerCleanPetSkin() {
        final String id = UUID.randomUUID().toString();
        getConfig().set("Skins." + id + ".MythicMob", pet.getMythicMobName());
        getConfig().set("Skins." + id + ".Permission", pet.getPermission());
        save();

        // Then we reload the level cache
        reloadSkins();
    }

    public void deletePetSkin(final String skinPath) {
        getConfig().set(skinPath, null);
        save();

        // Then we reload the cache
        reloadSkins();
    }

    /**
     * Load a fresh Pet Object instance with latest config info (for editor)
     */
    public static Pet loadConfigPet(final String petId) {
        final PetConfig oldConfig = PetConfig.getConfig(petId);
        final PetConfig refreshedConfig = new PetConfig(oldConfig.getFolderName(), oldConfig.getFileName());
        return refreshedConfig.getPet();
    }

}
