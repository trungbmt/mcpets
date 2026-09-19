package fr.nocsy.mcpets.data.config;

import java.util.List;
import java.util.ArrayList;

import lombok.Getter;
import lombok.Setter;

import fr.nocsy.mcpets.MCPets;
import fr.nocsy.mcpets.utils.PetAnnouncement;
import org.bukkit.Sound;

public class GlobalConfig extends AbstractConfig {

    public static GlobalConfig instance;

    @Getter
    @Setter
    private boolean worldGuardSupport = true;

    @Getter
    private String prefix;
    @Getter
    private String defaultName;
    @Getter
    private String namePrefix;
    @Getter
    private String nameSuffix;
    @Getter
    private boolean overrideDefaultName;
    @Getter
    private int adaptiveInventory;
    @Getter
    private boolean useDefaultMythicMobNames;
    @Getter
    private boolean nameable;
    @Getter
    private boolean mountable;
    @Getter
    private boolean showNameTag;
    @Getter
    private int distanceTeleport;
    @Getter
    private int maxNameLength;
    @Getter
    private int inventorySize;
    @Getter
    private double percentHealthOnRespawn;
    @Getter
    private boolean activateBackMenuIcon;
    @Getter
    private boolean spawnPetOnReconnect;
    @Getter
    private boolean rightClickToOpen;
    @Getter
    private boolean leftClickToOpen;
    @Getter
    private boolean sneakMode;
    @Getter
    private boolean disableInventoryWhileHoldingSignalStick;
    @Getter
    private boolean dismountOnDamaged;
    @Getter
    private boolean dismountOnDamagedExcludePlayers;
    @Getter
    private boolean enableClickBackToMenu;
    @Getter
    private boolean globalRespawnCooldown;
    @Getter
    private int defaultRespawnCooldown;
    @Getter
    private boolean autoRespawn;
    @Getter
    private int autoSave;
    @Getter
    private int maxActivePets = 1;
    @Getter
    private int maxActiveMounts = 1;

    @Getter
    private int experienceBarSize;
    @Getter
    private String experienceSymbol;
    @Getter
    private String experienceColorDone;
    @Getter
    private String experienceColorLeft;

    @Getter
    private PetAnnouncement tamingAnnouncementType;
    @Getter
    private int tamingBarSize;
    @Getter
    private String tamingSymbol;
    @Getter
    private String tamingColorDone;
    @Getter
    private String tamingColorLeft;
    @Getter
    private double tamingEggDropChance = 0.5;
    @Getter
    private String tamingEggMmoItemType = "PET_EGG";
    @Getter
    private Sound tamingSuccessSound = Sound.ENTITY_PLAYER_LEVELUP;
    @Getter
    private Sound tamingEggSuccessSound = Sound.ENTITY_PLAYER_LEVELUP;
    @Getter
    private Sound tamingEggFailSound = Sound.ENTITY_VILLAGER_NO;

    public enum DatabaseType {
        SQLITE,
        MYSQL,
        YAML
    }

    @Getter
    private DatabaseType databaseType = DatabaseType.YAML;

    @Getter
    private boolean disableMySQL;
    @Getter
    private String MySQL_Prefix;
    @Getter
    private String MySQL_USER;
    @Getter
    private String MySQL_PASSWORD;
    @Getter
    private String MySQL_HOST;
    @Getter
    private String MySQL_PORT;
    @Getter
    private String MySQL_DB;
    @Getter
    private List<String> blackListedWorlds;
    @Getter
    private boolean fastMount;
    @Getter
    private boolean disableFastMountWhileHoldingSignalStick;
    @Getter
    private boolean spawnPetAfterServerRestart;

    @Getter
    @Setter
    private boolean databaseSupport = false;

    @Getter
    private boolean velocityEnabled;
    /** Seconds after quit within which a DB active-pet record is treated as a cross-server switch. */
    @Getter
    private int velocitySwitchWindow;

    @Getter
    private double mmocoreExpShare;

    // Pet Loot Settings
    @Getter
    private boolean petLootEnabled = true;
    @Getter
    private double petLootSearchRadius = 8.0;
    @Getter
    private double petLootMaxLeashDistance = 12.0;
    @Getter
    private int petLootTimeoutTicks = 6;
    @Getter
    private boolean petLootPickupSound = true;
    @Getter
    private boolean petLootParticle = true;
    @Getter
    private boolean petLootFallbackPetInventory = true;
    @Getter
    private double petLootSpeedMultiplier = 2.0;

    public static GlobalConfig getInstance() {
        if (instance == null)
            instance = new GlobalConfig();

        return instance;
    }

    public void init() {
        super.init("", "config.yml");

        if (getConfig().get("Prefix") == null)
            getConfig().set("Prefix", "§8[§6Dogeheim Pet§8] » ");
        if (getConfig().get("DefaultName") == null)
            getConfig().set("DefaultName", "§9Pet of %player%");
        if (getConfig().get("NamePrefix") == null)
            getConfig().set("NamePrefix", "§7[§e%mcpets_pet_level_name%§7] ");
        if (getConfig().get("NameSuffix") == null)
            getConfig().set("NameSuffix", "");
        if (getConfig().get("OverrideDefaultName") == null)
            getConfig().set("OverrideDefaultName", true);
        if (getConfig().get("EnableClickBackToMenu") == null)
            getConfig().set("EnableClickBackToMenu", true);
        if (getConfig().get("UseDefaultMythicMobsNames") == null)
            getConfig().set("UseDefaultMythicMobsNames", false);
        if (getConfig().get("RightClickToOpenMenu") == null)
            getConfig().set("RightClickToOpenMenu", true);
        if (getConfig().get("LeftClickToOpenMenu") == null)
            getConfig().set("LeftClickToOpenMenu", true);
        if (getConfig().get("DisableInventoryWhileHoldingSignalStick") == null)
            getConfig().set("DisableInventoryWhileHoldingSignalStick", true);
        if (getConfig().get("DismountOnDamaged") == null)
            getConfig().set("DismountOnDamaged", true);
        if (getConfig().get("DismountOnDamagedExcludePlayers") == null)
            getConfig().set("DismountOnDamagedExcludePlayers", false);
        if (getConfig().get("SpawnPetOnReconnect") == null)
            getConfig().set("SpawnPetOnReconnect", true);
        if (getConfig().get("SneakMode") == null)
            getConfig().set("SneakMode", false);
        if (getConfig().get("Nameable") == null)
            getConfig().set("Nameable", true);
        if (getConfig().get("Mountable") == null)
            getConfig().set("Mountable", true);
        if (getConfig().get("ShowNameTag") == null)
            getConfig().set("ShowNameTag", true);
        if (getConfig().get("DistanceTeleport") == null)
            getConfig().set("DistanceTeleport", 30);
        if (getConfig().get("MaxNameLength") == null)
            getConfig().set("MaxNameLength", 16);
        if (getConfig().get("InventorySize") == null)
            getConfig().set("InventorySize", -1);
        if (getConfig().get("PercentHealthOnRespawn") == null)
            getConfig().set("PercentHealthOnRespawn", 0.2);
        if (getConfig().get("ActivateBackMenuIcon") == null)
            getConfig().set("ActivateBackMenuIcon", true);
        if (getConfig().get("AutoSaveDelay") == null)
            getConfig().set("AutoSaveDelay", 3600);

        if (getConfig().get("GlobalRespawnCooldown") == null)
            getConfig().set("GlobalRespawnCooldown", false);
        if (getConfig().get("DefaultRespawnCooldown") == null)
            getConfig().set("DefaultRespawnCooldown", 0);
        if (getConfig().get("AutoRespawn") == null)
            getConfig().set("AutoRespawn", false);
        if (getConfig().get("Experience.BarSize") == null)
            getConfig().set("Experience.BarSize", 40);
        if (getConfig().get("Experience.Symbol") == null)
            getConfig().set("Experience.Symbol", "|");
        if (getConfig().get("Experience.ColorDone") == null)
            getConfig().set("Experience.ColorDone", "§a");
        if (getConfig().get("Experience.ColorLeft") == null)
            getConfig().set("Experience.ColorLeft", "§f");

        if (getConfig().get("Taming.AnnouncementType") == null)
            getConfig().set("Taming.AnnouncementType", PetAnnouncement.CHAT.name());
        if (getConfig().get("Taming.BarSize") == null)
            getConfig().set("Taming.BarSize", 40);
        if (getConfig().get("Taming.Symbol") == null)
            getConfig().set("Taming.Symbol", "|");
        if (getConfig().get("Taming.ColorDone") == null)
            getConfig().set("Taming.ColorDone", "§a");
        if (getConfig().get("Taming.ColorLeft") == null)
            getConfig().set("Taming.ColorLeft", "§f");

        if (getConfig().get("MySQL.Prefix") == null)
            getConfig().set("MySQL.Prefix", "");
        if (getConfig().get("MySQL.User") == null)
            getConfig().set("MySQL.User", "user");
        if (getConfig().get("MySQL.Password") == null)
            getConfig().set("MySQL.Password", "password");
        if (getConfig().get("MySQL.Host") == null)
            getConfig().set("MySQL.Host", "localhost");
        if (getConfig().get("MySQL.Port") == null)
            getConfig().set("MySQL.Port", "2560");
        if (getConfig().get("MySQL.Database") == null)
            getConfig().set("MySQL.Database", "mcpets_db");
        if (getConfig().get("BlackListedWorlds") == null)
            getConfig().set("BlackListedWorlds", new ArrayList<String>());
        if (getConfig().get("DisableMySQL") == null)
            getConfig().set("DisableMySQL", false);
        if  (getConfig().get("FastMount") == null)
            getConfig().set("FastMount", false);
        if  (getConfig().get("DisableFastMountWhileHoldingSignalStick") == null)
            getConfig().set("DisableFastMountWhileHoldingSignalStick", false);
        if (getConfig().get("SpawnPetAfterServerRestart") == null)
            getConfig().set("SpawnPetAfterServerRestart", true);
        if (getConfig().get("MaxActivePets") == null)
            getConfig().set("MaxActivePets", 1);
        if (getConfig().get("MaxActiveMounts") == null)
            getConfig().set("MaxActiveMounts", 1);

        if (getConfig().get("Velocity.Enabled") == null)
            getConfig().set("Velocity.Enabled", false);
        if (getConfig().get("Velocity.SwitchWindow") == null)
            getConfig().set("Velocity.SwitchWindow", 60);

        if (getConfig().get("MMOCoreExpShare") == null)
            getConfig().set("MMOCoreExpShare", 0.10);

        if (getConfig().get("PetLoot.Enabled") == null)
            getConfig().set("PetLoot.Enabled", true);
        if (getConfig().get("PetLoot.SearchRadius") == null)
            getConfig().set("PetLoot.SearchRadius", 8.0);
        if (getConfig().get("PetLoot.MaxLeashDistance") == null)
            getConfig().set("PetLoot.MaxLeashDistance", 12.0);
        if (getConfig().get("PetLoot.TimeoutSeconds") == null)
            getConfig().set("PetLoot.TimeoutSeconds", 3.0);
        if (getConfig().get("PetLoot.PickupSound") == null)
            getConfig().set("PetLoot.PickupSound", true);
        if (getConfig().get("PetLoot.Particle") == null)
            getConfig().set("PetLoot.Particle", true);
        if (getConfig().get("PetLoot.FallbackPetInventory") == null)
            getConfig().set("PetLoot.FallbackPetInventory", true);
        if (getConfig().get("PetLoot.SpeedMultiplier") == null)
            getConfig().set("PetLoot.SpeedMultiplier", 2.0);

        save();
        reload();
    }

    @Override
    public void save() {
        super.save();
    }

    @Override
    public void reload() {
        loadConfig();

        prefix = getConfig().getString("Prefix");
        defaultName = getConfig().getString("DefaultName");
        namePrefix = getConfig().getString("NamePrefix", "");
        nameSuffix = getConfig().getString("NameSuffix", "");
        overrideDefaultName = getConfig().getBoolean("OverrideDefaultName");
        useDefaultMythicMobNames = getConfig().getBoolean("UseDefaultMythicMobsNames");
        rightClickToOpen = getConfig().getBoolean("RightClickToOpenMenu");
        leftClickToOpen = getConfig().getBoolean("LeftClickToOpenMenu");
        disableInventoryWhileHoldingSignalStick = getConfig().getBoolean("DisableInventoryWhileHoldingSignalStick");
        sneakMode = getConfig().getBoolean("SneakMode");
        nameable = getConfig().getBoolean("Nameable");
        mountable = getConfig().getBoolean("Mountable");
        showNameTag = getConfig().getBoolean("ShowNameTag");
        dismountOnDamaged = getConfig().getBoolean("DismountOnDamaged");
        spawnPetOnReconnect = getConfig().getBoolean("SpawnPetOnReconnect");
        distanceTeleport = getConfig().getInt("DistanceTeleport");
        maxNameLength = getConfig().getInt("MaxNameLength");
        enableClickBackToMenu = getConfig().getBoolean("EnableClickBackToMenu");
        activateBackMenuIcon = getConfig().getBoolean("ActivateBackMenuIcon");
        adaptiveInventory = getConfig().getInt("InventorySize");
        percentHealthOnRespawn = getConfig().getDouble("PercentHealthOnRespawn");
        autoRespawn = getConfig().getBoolean("AutoRespawn");
        defaultRespawnCooldown = Math.max(0, getConfig().getInt("DefaultRespawnCooldown"));
        globalRespawnCooldown = getConfig().getBoolean("GlobalRespawnCooldown");
        // Says it'll be an adaptive inventory
        if (adaptiveInventory <= 0)
            adaptiveInventory = -1;
        // Inventory can't grow over 54
        if (adaptiveInventory > 54)
            adaptiveInventory = 54;
        // Get the size of the inventory to place
        while (adaptiveInventory > 0 && adaptiveInventory % 9 != 0 && adaptiveInventory < 54)
            adaptiveInventory++;

        autoSave = getConfig().getInt("AutoSaveDelay");

        experienceBarSize = getConfig().getInt("Experience.BarSize");
        experienceSymbol = getConfig().getString("Experience.Symbol");
        experienceColorDone = getConfig().getString("Experience.ColorDone");
        experienceColorLeft = getConfig().getString("Experience.ColorLeft");

        double expBase = getConfig().getDouble("Experience.Formula.BaseExp", 50.0);
        double expExponent = getConfig().getDouble("Experience.Formula.Exponent", 1.45);
        double expLinear = getConfig().getDouble("Experience.Formula.LinearModifier", 25.0);
        fr.nocsy.mcpets.data.livingpets.PetExpTable.configure(expBase, expExponent, expLinear);

        tamingAnnouncementType = PetAnnouncement.get(getConfig().getString("Taming.AnnouncementType"));
        tamingBarSize = getConfig().getInt("Taming.BarSize");
        tamingSymbol = getConfig().getString("Taming.Symbol");
        tamingColorDone = getConfig().getString("Taming.ColorDone");
        tamingColorLeft = getConfig().getString("Taming.ColorLeft");
        tamingEggDropChance = getConfig().getDouble("Taming.EggDropChanceIfAlreadyOwned", 0.5);
        tamingEggMmoItemType = getConfig().getString("Taming.EggMMOItemType", "PET_EGG");
        tamingSuccessSound = parseSound(getConfig().getString("Taming.SuccessSound"), Sound.ENTITY_PLAYER_LEVELUP);
        tamingEggSuccessSound = parseSound(getConfig().getString("Taming.EggSuccessSound"), Sound.ENTITY_PLAYER_LEVELUP);
        tamingEggFailSound = parseSound(getConfig().getString("Taming.EggFailSound"), Sound.ENTITY_VILLAGER_NO);

        String dbTypeStr = getConfig().getString("Database.Type");
        if (dbTypeStr == null || dbTypeStr.trim().isEmpty()) {
            boolean disMySQL = getConfig().getBoolean("DisableMySQL", true);
            databaseType = disMySQL ? DatabaseType.YAML : DatabaseType.MYSQL;
        } else {
            try {
                databaseType = DatabaseType.valueOf(dbTypeStr.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                MCPets.getLog().warning("[MCPets] Unknown Database.Type: '" + dbTypeStr + "'. Defaulting to YAML.");
                databaseType = DatabaseType.YAML;
            }
        }
        databaseSupport = (databaseType == DatabaseType.SQLITE || databaseType == DatabaseType.MYSQL);
        disableMySQL = (databaseType == DatabaseType.YAML);

        MySQL_Prefix = getConfig().getString("Database.Prefix", getConfig().getString("MySQL.Prefix", ""));
        MySQL_USER = getConfig().getString("Database.User", getConfig().getString("MySQL.User", "user"));
        MySQL_PASSWORD = getConfig().getString("Database.Password", getConfig().getString("MySQL.Password", "password"));
        MySQL_HOST = getConfig().getString("Database.Host", getConfig().getString("MySQL.Host", "localhost"));
        MySQL_PORT = getConfig().getString("Database.Port", getConfig().getString("MySQL.Port", "3306"));
        MySQL_DB = getConfig().getString("Database.Database", getConfig().getString("MySQL.Database", "mcpets_db"));
        blackListedWorlds = getConfig().getStringList("BlackListedWorlds");

        fastMount = getConfig().getBoolean("FastMount");
        disableFastMountWhileHoldingSignalStick = getConfig().getBoolean("DisableFastMountWhileHoldingSignalStick");

        velocityEnabled = getConfig().getBoolean("Velocity.Enabled");
        velocitySwitchWindow = Math.max(5, Math.min(300, getConfig().getInt("Velocity.SwitchWindow")));
        if (velocityEnabled && !databaseSupport) {
            MCPets.getLog().warning("[MCPets] : Velocity is enabled but DatabaseSupport is disabled. Cross-server pet sync requires database support.");
        }

        spawnPetAfterServerRestart = getConfig().getBoolean("SpawnPetAfterServerRestart");
        maxActivePets = getConfig().getInt("MaxActivePets");
        maxActiveMounts = getConfig().getInt("MaxActiveMounts");
        mmocoreExpShare = getConfig().getDouble("MMOCoreExpShare", 0.10);

        petLootEnabled = getConfig().getBoolean("PetLoot.Enabled", true);
        petLootSearchRadius = getConfig().getDouble("PetLoot.SearchRadius", 8.0);
        petLootMaxLeashDistance = getConfig().getDouble("PetLoot.MaxLeashDistance", 12.0);
        double timeoutSec = getConfig().getDouble("PetLoot.TimeoutSeconds", 3.0);
        petLootTimeoutTicks = Math.max(1, (int) Math.round(timeoutSec * 2));
        petLootPickupSound = getConfig().getBoolean("PetLoot.PickupSound", true);
        petLootParticle = getConfig().getBoolean("PetLoot.Particle", true);
        petLootFallbackPetInventory = getConfig().getBoolean("PetLoot.FallbackPetInventory", true);
        petLootSpeedMultiplier = getConfig().getDouble("PetLoot.SpeedMultiplier", 2.0);
    }

    public boolean hasBlackListedWorld(String worldName) {
        return blackListedWorlds.contains(worldName);
    }

    public boolean getBooleanField(String path) {
        return getConfig().getBoolean(path);
    }

    public String getStringField(String path) {
        return getConfig().getString(path);
    }

    private Sound parseSound(String soundName, Sound defaultSound) {
        if (soundName == null || soundName.trim().isEmpty()) return defaultSound;
        try {
            return Sound.valueOf(soundName.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return defaultSound;
        }
    }
}
