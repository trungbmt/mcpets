package fr.nocsy.mcpets.data.sql;

import fr.nocsy.mcpets.data.config.AbstractConfig;
import fr.nocsy.mcpets.data.inventories.PetInventory;
import fr.nocsy.mcpets.data.livingpets.PetEquipment;
import fr.nocsy.mcpets.data.livingpets.PetStats;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PlayerDataNoDatabase extends AbstractConfig {

    @Getter
    private static final ConcurrentHashMap<UUID, PlayerDataNoDatabase> cacheMap = new ConcurrentHashMap<>();
    @Getter
    private final UUID uuid;
    @Getter
    @Setter
    public ConcurrentHashMap<String, String> mapOfRegisteredNames = new ConcurrentHashMap<>();
    @Getter
    @Setter
    public ConcurrentHashMap<String, String> mapOfRegisteredInventories = new ConcurrentHashMap<>();
    @Getter
    @Setter
    private String lastActivePet;
    @Getter
    @Setter
    public Set<String> unlockedPets = ConcurrentHashMap.newKeySet();

    private PlayerDataNoDatabase(UUID uuid) {
        this.uuid = uuid;
        init();
        save();
    }

    public static PlayerDataNoDatabase get(UUID owner) {
        if (cacheMap.containsKey(owner))
            return cacheMap.get(owner);
        else {
            PlayerDataNoDatabase pdn = new PlayerDataNoDatabase(owner);
            cacheMap.put(owner, pdn);
            return pdn;
        }
    }

    public void init() {
        super.init("PlayerData", uuid.toString() + ".yml");

        if (getConfig().get("Names") == null)
            getConfig().set("Names", new ArrayList<String>());
        if (getConfig().get("Inventories") == null)
            getConfig().set("Inventories", new ArrayList<String>());
        if (getConfig().get("PetStats") == null)
            getConfig().set("PetStats", new ArrayList<String>());
        if (getConfig().get("Equipment") == null)
            getConfig().set("Equipment", new ArrayList<String>());
        if (getConfig().get("LastActivePet") == null)
            getConfig().set("LastActivePet", "");
        if (getConfig().get("UnlockedPets") == null)
            getConfig().set("UnlockedPets", new ArrayList<String>());

        reload();
    }

    @Override
    public void save() {

        ArrayList<String> serializedNamesMap = new ArrayList<>();

        for (String id : mapOfRegisteredNames.keySet()) {
            String name = mapOfRegisteredNames.get(id);
            String seria = id + ";" + name;
            serializedNamesMap.add(seria);
        }

        getConfig().set("Names", serializedNamesMap);

        ArrayList<String> serializedInventoriesMap = new ArrayList<>();
        mapOfRegisteredInventories.clear();
        if (PetInventory.getPetInventories().containsKey(uuid)) {
            HashMap<String, PetInventory> inventories = PetInventory.getPetInventories().get(uuid);
            for (String petId : inventories.keySet()) {
                mapOfRegisteredInventories.put(petId, inventories.get(petId).serialize());
                String seriaInv = mapOfRegisteredInventories.get(petId);
                String seria = petId + ";" + seriaInv;
                serializedInventoriesMap.add(seria);
            }
        }

        getConfig().set("Inventories", serializedInventoriesMap);


        ArrayList<String> serializedStatsMap = new ArrayList<>();

        for (PetStats stats : PetStats.getPetStats(uuid)) {
            serializedStatsMap.add(stats.serialize());
        }

        getConfig().set("PetStats", serializedStatsMap);

        ArrayList<String> serializedEquipMap = new ArrayList<>();
        Map<String, PetEquipment> ownerEquip = PetEquipment.getPetEquipmentMap().get(uuid);
        if (ownerEquip != null) {
            for (PetEquipment equip : ownerEquip.values()) {
                serializedEquipMap.add(equip.serialize());
            }
        }

        getConfig().set("Equipment", serializedEquipMap);

        getConfig().set("UnlockedPets", new ArrayList<>(unlockedPets));

        getConfig().set("LastActivePet", lastActivePet);
        super.save();
    }

    private static final Set<UUID> reloadingOwners = ConcurrentHashMap.newKeySet();

    @Override
    public void reload() {
        if (!reloadingOwners.add(uuid)) return;
        try {
            // Unserialize the pet stats first, coz it influences the inventories
            PetStats.remove(uuid);
            for (String seria : getConfig().getStringList("PetStats")) {
                PetStats stats = PetStats.unserialize(seria);
                if (stats == null)
                    continue;
                stats.launchTimers();
                PetStats.register(stats);
            }

            // Unserialize the names
            mapOfRegisteredNames.clear();
            for (String seria : getConfig().getStringList("Names")) {
                String[] table = seria.split(";");
                String id = table[0];
                String name = table[1];

                mapOfRegisteredNames.put(id, name);
            }

            // Unserialize equipment first
            for (String seria : getConfig().getStringList("Equipment")) {
                PetEquipment.unserialize(seria, uuid);
            }

            // Unserialize the inventories
            mapOfRegisteredInventories.clear();
            for (String seria : getConfig().getStringList("Inventories")) {
                String[] table = seria.split(";");
                String id = table[0];
                String seriaInventory = table[1];

                mapOfRegisteredInventories.put(id, seriaInventory);
                PetInventory.unserialize(seria, uuid);
            }

            unlockedPets.clear();
            for (String petId : getConfig().getStringList("UnlockedPets")) {
                if (petId != null && !petId.trim().isEmpty()) {
                    unlockedPets.add(petId.toLowerCase().trim());
                }
            }
            for (PetStats stats : PetStats.getPetStats(uuid)) {
                if (stats != null && stats.getPet() != null && stats.getPet().getId() != null) {
                    unlockedPets.add(stats.getPet().getId().toLowerCase().trim());
                }
            }

            lastActivePet = getConfig().getString("LastActivePet");
        } finally {
            reloadingOwners.remove(uuid);
        }
    }

    public boolean isPetUnlocked(String petId) {
        if (petId == null) return false;
        String cleanId = petId.toLowerCase().trim();
        if (unlockedPets.contains(cleanId)) return true;
        for (PetStats stats : PetStats.getPetStats(uuid)) {
            if (stats != null && stats.getPet() != null && cleanId.equalsIgnoreCase(stats.getPet().getId())) {
                unlockedPets.add(cleanId);
                save();
                return true;
            }
        }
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
        unlockedPets.add(petId.toLowerCase().trim());
        save();
    }

    public void lockPet(String petId) {
        if (petId == null) return;
        String cleanId = petId.toLowerCase().trim();
        unlockedPets.remove(cleanId);
        PetStats.remove(cleanId, uuid);
        mapOfRegisteredNames.remove(cleanId);
        mapOfRegisteredInventories.remove(cleanId);
        if (lastActivePet != null && cleanId.equalsIgnoreCase(PlayerData.decodeActivePetId(lastActivePet))) {
            lastActivePet = "";
        }
        HashMap<String, PetInventory> invMap = PetInventory.getPetInventories().get(uuid);
        if (invMap != null) {
            invMap.remove(cleanId);
        }
        Map<String, PetEquipment> equipMap = PetEquipment.getPetEquipmentMap().get(uuid);
        if (equipMap != null) {
            equipMap.remove(cleanId);
        }
        save();
    }
}
