package fr.nocsy.mcpets.data.sql;

import fr.nocsy.mcpets.data.config.GlobalConfig;
import fr.nocsy.mcpets.data.inventories.PetInventory;
import lombok.Getter;
import lombok.Setter;

import java.util.HashMap;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PlayerData {

    @Getter
    private static final ConcurrentHashMap<UUID, PlayerData> registeredData = new ConcurrentHashMap<>();

    @Getter
    @Setter
    private ConcurrentHashMap<String, String> mapOfRegisteredNames = new ConcurrentHashMap<>();
    @Getter
    @Setter
    private ConcurrentHashMap<String, String> mapOfRegisteredInventories = new ConcurrentHashMap<>();
    @Getter
    @Setter
    private ConcurrentHashMap<String, String> mapOfRegisteredPetStats = new ConcurrentHashMap<>();

    @Getter
    @Setter
    private String lastActivePet;
    @Getter
    @Setter
    private java.util.Set<String> unlockedPets = ConcurrentHashMap.newKeySet();

    @Setter
    @Getter
    private UUID uuid;

    private static final String ACTIVE_PET_SKIN_DELIMITER = ":";

    private PlayerData(UUID uuid) {
        this.uuid = uuid;
    }

    private PlayerData() {
    }

    public static boolean isRegistered(UUID player) {
        return registeredData.containsKey(player);
    }

    public static PlayerData get(UUID owner) {
        if (owner == null) return null;

        if (registeredData.containsKey(owner)) {
            return registeredData.get(owner);
        }
        else {
            if (!GlobalConfig.getInstance().isDatabaseSupport()) {
                PlayerData data = new PlayerData();
                data.setUuid(owner);
                PlayerDataNoDatabase pdn = PlayerDataNoDatabase.get(owner);
                data.setMapOfRegisteredNames(pdn.mapOfRegisteredNames);
                data.setMapOfRegisteredInventories(pdn.mapOfRegisteredInventories);
                data.setLastActivePet(pdn.getLastActivePet());
                data.setUnlockedPets(pdn.getUnlockedPets());
                registeredData.put(owner, data);

                return data;
            }

            // Database support is enabled:
            // 1. Try loading from database
            if (Databases.loadData(owner) && registeredData.containsKey(owner)) {
                return registeredData.get(owner);
            }

            // 2. Fallback: check if YAML file exists to migrate
            PlayerData data = new PlayerData(owner);
            java.io.File yamlFile = new java.io.File(new java.io.File(fr.nocsy.mcpets.MCPets.getInstance().getDataFolder(), "PlayerData"), owner.toString() + ".yml");
            if (yamlFile.exists()) {
                PlayerDataNoDatabase pdn = PlayerDataNoDatabase.get(owner);
                if (pdn != null) {
                    data.setMapOfRegisteredNames(pdn.mapOfRegisteredNames);
                    data.setMapOfRegisteredInventories(pdn.mapOfRegisteredInventories);
                    data.setLastActivePet(pdn.getLastActivePet());
                    data.setUnlockedPets(pdn.getUnlockedPets());
                }
            }
            registeredData.put(owner, data);
            return data;
        }
    }

    public static PlayerData getEmpty(UUID owner) {
        PlayerData data = new PlayerData();
        data.setUuid(owner);
        return data;
    }

    public static String encodeActivePet(String petId, String skinPathId) {
        if (petId == null)
            petId = "";
        return (skinPathId == null || skinPathId.isEmpty())
                ? petId
                : petId + ACTIVE_PET_SKIN_DELIMITER + skinPathId;
    }

    public static String decodeActivePetId(String value) {
        if (value == null)
            return null;
        int idx = value.indexOf(ACTIVE_PET_SKIN_DELIMITER);
        return idx < 0 ? value : value.substring(0, idx);
    }

    public static String decodeActiveSkinId(String value) {
        if (value == null)
            return null;
        int idx = value.indexOf(ACTIVE_PET_SKIN_DELIMITER);
        return idx < 0 ? null : value.substring(idx + ACTIVE_PET_SKIN_DELIMITER.length());
    }

    public static void saveDB() {
        if(GlobalConfig.getInstance().isDatabaseSupport())
            Databases.saveData();
        else {
            PlayerDataNoDatabase.getCacheMap().values().forEach(PlayerDataNoDatabase::save);
        }
    }

    public static void reloadAllPlayerData() {
        Databases.loadData();
    }

    /**
     * Register the Pet inventory for future save
     */
    public void setPetInventory(PetInventory petInventory) {
        mapOfRegisteredInventories.put(petInventory.getPetId(), petInventory.serialize());
    }

    public void save() {
        if (GlobalConfig.getInstance().isDatabaseSupport())
            Databases.savePlayerData(uuid);
        else {
            PlayerDataNoDatabase pdn = PlayerDataNoDatabase.get(uuid);
            pdn.setMapOfRegisteredNames(mapOfRegisteredNames);
            pdn.setLastActivePet(lastActivePet);
            pdn.setUnlockedPets(unlockedPets);

            mapOfRegisteredInventories.clear();
            HashMap<String, PetInventory> inventories = PetInventory.getPetInventories().get(this.getUuid());
            if (inventories != null) {
                for (String petId : inventories.keySet()) {
                    mapOfRegisteredInventories.put(petId, inventories.get(petId).serialize());
                }
            }

            pdn.setMapOfRegisteredInventories(mapOfRegisteredInventories);
            pdn.save();
        }
    }

    public static void initAll() {
        if (GlobalConfig.getInstance().isDatabaseSupport()) {
            Databases.loadData();
        }
        else {
            PlayerDataNoDatabase.getCacheMap().values().forEach(PlayerDataNoDatabase::reload);
        }
    }

    public static void remove(UUID uuid) {
        registeredData.remove(uuid);
        PlayerDataNoDatabase.getCacheMap().remove(uuid);
    }

    public static void reloadAll(UUID uuid) {
        if (GlobalConfig.getInstance().isDatabaseSupport()) {
            Databases.loadData(uuid);
        }
        else {
            PlayerDataNoDatabase.get(uuid).reload();
        }
    }

    public void reload() {
        if (!Databases.loadData()) {
            PlayerDataNoDatabase.get(uuid).reload();
        }
    }

    public boolean isPetUnlocked(String petId) {
        if (petId == null) return false;
        String cleanId = petId.toLowerCase().trim();
        if (!GlobalConfig.getInstance().isDatabaseSupport()) {
            return PlayerDataNoDatabase.get(uuid).isPetUnlocked(cleanId);
        }
        if (unlockedPets.contains(cleanId)) {
            return true;
        }
        // Self-healing: check PetStats
        for (fr.nocsy.mcpets.data.livingpets.PetStats stats : fr.nocsy.mcpets.data.livingpets.PetStats.getPetStats(uuid)) {
            if (stats != null && stats.getPet() != null && cleanId.equalsIgnoreCase(stats.getPet().getId())) {
                unlockedPets.add(cleanId);
                save();
                return true;
            }
        }
        // Self-healing: check permissions
        fr.nocsy.mcpets.data.Pet pet = fr.nocsy.mcpets.data.Pet.getFromId(cleanId);
        if (pet != null && fr.nocsy.mcpets.utils.Utils.hasPermission(uuid, pet.getPermission())) {
            unlockedPets.add(cleanId);
            save();
            return true;
        }
        return false;
    }

    public void unlockPet(String petId) {
        if (petId == null) return;
        String cleanId = petId.toLowerCase().trim();
        unlockedPets.add(cleanId);
        if (!GlobalConfig.getInstance().isDatabaseSupport()) {
            PlayerDataNoDatabase.get(uuid).unlockPet(cleanId);
        }
        save();
    }

    public void lockPet(String petId) {
        if (petId == null) return;
        String cleanId = petId.toLowerCase().trim();
        unlockedPets.remove(cleanId);
        fr.nocsy.mcpets.data.livingpets.PetStats.remove(cleanId, uuid);
        mapOfRegisteredNames.remove(cleanId);
        mapOfRegisteredInventories.remove(cleanId);
        if (lastActivePet != null && cleanId.equalsIgnoreCase(decodeActivePetId(lastActivePet))) {
            lastActivePet = "";
        }
        java.util.HashMap<String, fr.nocsy.mcpets.data.inventories.PetInventory> invMap = fr.nocsy.mcpets.data.inventories.PetInventory.getPetInventories().get(uuid);
        if (invMap != null) {
            invMap.remove(cleanId);
        }
        java.util.Map<String, fr.nocsy.mcpets.data.livingpets.PetEquipment> equipMap = fr.nocsy.mcpets.data.livingpets.PetEquipment.getPetEquipmentMap().get(uuid);
        if (equipMap != null) {
            equipMap.remove(cleanId);
        }
        if (!GlobalConfig.getInstance().isDatabaseSupport()) {
            PlayerDataNoDatabase.get(uuid).lockPet(cleanId);
        }
        save();
    }
}
