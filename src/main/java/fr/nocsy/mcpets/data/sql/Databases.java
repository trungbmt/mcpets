package fr.nocsy.mcpets.data.sql;

import fr.nocsy.mcpets.MCPets;
import fr.nocsy.mcpets.data.config.GlobalConfig;
import fr.nocsy.mcpets.data.inventories.PetInventory;
import fr.nocsy.mcpets.data.livingpets.PetEquipment;
import fr.nocsy.mcpets.data.livingpets.PetStats;
import lombok.Getter;
import lombok.Setter;

import java.io.File;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public class Databases {

    @Getter
    @Setter
    public static MySQLDB mySQL;

    private static String table = GlobalConfig.getInstance().getMySQL_Prefix() + "mcpets_player_data";
    private static String activeTable = GlobalConfig.getInstance().getMySQL_Prefix() + "mcpets_active_pet";
    private static ConcurrentHashMap<UUID, Object> playerLocks = new ConcurrentHashMap<>();

    // -------------------------------------------------------------------------
    // Active-pet record: remembers the pet a player had active when they quit,
    // used to restore it on the destination server after a Velocity cross-server
    // switch via the dedicated mcpets_active_pet table.
    // -------------------------------------------------------------------------

    private static final String PET_ID_DELIMITER = ",";

    private static final String SKIN_DELIMITER = ":";

    public static class ActivePetRecord {
        private final List<String> petIds;
        private final Map<String, String> skinIds;
        private final long updatedAt;

        public ActivePetRecord(List<String> petIds, Map<String, String> skinIds, long updatedAt) {
            this.petIds = petIds;
            this.skinIds = skinIds;
            this.updatedAt = updatedAt;
        }

        /** All active pet IDs stored in this record (may be multiple). */
        public List<String> getPetIds()  { return petIds; }
        /** Stable skin path id for a given pet ID, or null if the pet had no skin active. */
        public String getSkinId(String petId) { return skinIds.get(petId); }
        public long   getUpdatedAt() { return updatedAt; }
    }

    public static boolean init() {
        GlobalConfig.DatabaseType dbType = GlobalConfig.getInstance().getDatabaseType();
        if (dbType == GlobalConfig.DatabaseType.YAML) {
            MCPets.getInstance().getLogger().info("[Database] Using YAML flat-file storage.");
            GlobalConfig.getInstance().setDatabaseSupport(false);
            return false;
        }

        if (dbType == GlobalConfig.DatabaseType.SQLITE) {
            File sqliteFile = new java.io.File(MCPets.getInstance().getDataFolder(), "database.db");
            Databases.setMySQL(new MySQLDB(sqliteFile));
        } else {
            Databases.setMySQL(new MySQLDB(
                    GlobalConfig.getInstance().getMySQL_USER(),
                    GlobalConfig.getInstance().getMySQL_PASSWORD(),
                    GlobalConfig.getInstance().getMySQL_HOST(),
                    GlobalConfig.getInstance().getMySQL_PORT(),
                    GlobalConfig.getInstance().getMySQL_DB()));
        }

        if (!Databases.getMySQL().init()) {
            MCPets.getInstance().getLogger().warning("[Database] Could not connect to " + dbType + " database. Falling back to YAML storage.");
            GlobalConfig.getInstance().setDatabaseSupport(false);
            return false;
        }

        GlobalConfig.getInstance().setDatabaseSupport(true);
        createSQLTables();
        return true;
    }

    public static void createSQLTables() {
        if (!GlobalConfig.getInstance().isDatabaseSupport() || getMySQL() == null)
            return;

        if (getMySQL().isSQLite()) {
            getMySQL().query("CREATE TABLE IF NOT EXISTS " + table + " ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "uuid TEXT UNIQUE, "
                    + "names TEXT, "
                    + "inventories TEXT, "
                    + "data TEXT, "
                    + "lastActivePet TEXT, "
                    + "unlockedPets TEXT, "
                    + "equipment TEXT);");

            addColumnIfNotExists(table, "lastActivePet", "TEXT");
            addColumnIfNotExists(table, "unlockedPets", "TEXT");
            addColumnIfNotExists(table, "equipment", "TEXT");

            getMySQL().query("CREATE TABLE IF NOT EXISTS " + activeTable + " ("
                    + "uuid TEXT NOT NULL PRIMARY KEY, "
                    + "pet_id TEXT NOT NULL, "
                    + "updated_at INTEGER NOT NULL);");
        } else {
            getMySQL().query("CREATE TABLE IF NOT EXISTS " + table + " ("
                    + "id INT NOT NULL AUTO_INCREMENT, "
                    + "uuid VARCHAR(36) UNIQUE, "
                    + "names TEXT, "
                    + "inventories LONGTEXT, "
                    + "data LONGTEXT, "
                    + "lastActivePet TEXT, "
                    + "unlockedPets TEXT, "
                    + "equipment LONGTEXT, "
                    + "PRIMARY KEY (id));");

            getMySQL().query("ALTER TABLE " + table + " MODIFY inventories LONGTEXT, MODIFY data LONGTEXT;");

            addColumnIfNotExistsMySQL(table, "lastActivePet", "TEXT");
            addColumnIfNotExistsMySQL(table, "unlockedPets", "TEXT");
            addColumnIfNotExistsMySQL(table, "equipment", "LONGTEXT");

            getMySQL().query("CREATE TABLE IF NOT EXISTS " + activeTable + " ("
                    + "uuid VARCHAR(36) NOT NULL, "
                    + "pet_id VARCHAR(255) NOT NULL, "
                    + "updated_at BIGINT NOT NULL, "
                    + "PRIMARY KEY (uuid));");
        }
    }

    private static void addColumnIfNotExists(String tableName, String columnName, String columnType) {
        try {
            ResultSet rs = getMySQL().query("PRAGMA table_info(" + tableName + ");");
            if (rs != null) {
                while (rs.next()) {
                    if (columnName.equalsIgnoreCase(rs.getString("name"))) {
                        rs.close();
                        return;
                    }
                }
                rs.close();
            }
            getMySQL().query("ALTER TABLE " + tableName + " ADD COLUMN " + columnName + " " + columnType + ";");
        } catch (Throwable ignored) {}
    }

    private static void addColumnIfNotExistsMySQL(String tableName, String columnName, String columnType) {
        try {
            ResultSet rs = getMySQL().preparedQuery("SELECT count(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = ? AND TABLE_NAME = ? AND COLUMN_NAME = ?",
                    GlobalConfig.getInstance().getMySQL_DB(), tableName, columnName);
            if (rs != null && rs.next() && rs.getInt(1) == 0) {
                getMySQL().query("ALTER TABLE " + tableName + " ADD " + columnName + " " + columnType + ";");
            }
        } catch (Throwable ignored) {}
    }

    public static boolean loadData() {
        if (!GlobalConfig.getInstance().isDatabaseSupport() || getMySQL() == null)
            return false;

        ResultSet playerData = getMySQL().query("SELECT * FROM " + table + ";");
        if (playerData == null)
            return true;

        try {
            while (playerData.next()) {
                String uuidStr = playerData.getString("uuid");
                if (uuidStr == null || uuidStr.trim().isEmpty()) continue;
                UUID uuid = UUID.fromString(uuidStr);
                populatePlayerData(playerData, uuid);
            }
            playerData.close();
        } catch (SQLException e1) {
            MCPets.getInstance().getLogger().log(Level.SEVERE, "Failed to load player data from database", e1);
            return false;
        }

        return true;
    }

    private static final java.util.Set<UUID> loadingPlayers = ConcurrentHashMap.newKeySet();

    private static Object getLockForPlayer(UUID playerUUID) {
        return playerLocks.computeIfAbsent(playerUUID, k -> new Object());
    }

    public static boolean isLoading(UUID uuid) {
        return uuid != null && loadingPlayers.contains(uuid);
    }

    public static boolean loadData(UUID playerUUID) {
        if (!GlobalConfig.getInstance().isDatabaseSupport() || getMySQL() == null || playerUUID == null)
            return false;

        if (!loadingPlayers.add(playerUUID)) {
            return false;
        }

        try {
            ResultSet playerData = getMySQL().preparedQuery("SELECT * FROM " + table + " WHERE uuid=?", playerUUID.toString());
            if (playerData == null)
                return false;

            boolean found = false;
            try {
                while (playerData.next()) {
                    populatePlayerData(playerData, playerUUID);
                    found = true;
                }
                playerData.close();
            } catch (SQLException e1) {
                MCPets.getInstance().getLogger().log(Level.SEVERE, "Failed to load player data for " + playerUUID, e1);
                return false;
            }
            return found;
        } finally {
            loadingPlayers.remove(playerUUID);
        }
    }

    private static void populatePlayerData(ResultSet playerData, UUID uuid) throws SQLException {
        synchronized (getLockForPlayer(uuid)) {
            PlayerData pd = PlayerData.getEmpty(uuid);
            PlayerData.getRegisteredData().put(uuid, pd);

            PetStats.remove(uuid);
            String dataStr = playerData.getString("data");
            if (dataStr != null && !dataStr.isEmpty()) {
                for (String seria : dataStr.split(";;;")) {
                    PetStats stats = PetStats.unserialize(seria);
                    if (stats != null) {
                        stats.launchTimers();
                        PetStats.register(stats);
                    }
                }
            }

            ConcurrentHashMap<String, String> names = unserializeData(playerData, "names");
            names.remove("__active__");
            pd.setMapOfRegisteredNames(names);

            pd.setMapOfRegisteredInventories(unserializeData(playerData, "inventories"));
            for (String petId : pd.getMapOfRegisteredInventories().keySet()) {
                String seriaInv = pd.getMapOfRegisteredInventories().get(petId);
                PetInventory.unserialize(petId + ";" + seriaInv, pd.getUuid());
            }

            try {
                pd.setLastActivePet(playerData.getString("lastActivePet"));
            } catch (SQLException ignored) {}

            try {
                String unlocked = playerData.getString("unlockedPets");
                java.util.Set<String> set = ConcurrentHashMap.newKeySet();
                if (unlocked != null && !unlocked.isEmpty()) {
                    for (String pId : unlocked.split(";;;")) {
                        if (!pId.trim().isEmpty()) set.add(pId.trim().toLowerCase());
                    }
                }
                // Self-healing: ensure any pet that has PetStats is in unlockedPets
                for (PetStats stats : PetStats.getPetStats(uuid)) {
                    if (stats != null && stats.getPet() != null && stats.getPet().getId() != null) {
                        set.add(stats.getPet().getId().toLowerCase().trim());
                    }
                }
                // Also merge YAML UnlockedPets if YAML file exists
                File yamlFile = new File(new File(MCPets.getInstance().getDataFolder(), "PlayerData"), uuid.toString() + ".yml");
                if (yamlFile.exists()) {
                    PlayerDataNoDatabase pdn = PlayerDataNoDatabase.get(uuid);
                    if (pdn != null && pdn.getUnlockedPets() != null) {
                        set.addAll(pdn.getUnlockedPets());
                    }
                }
                pd.setUnlockedPets(set);
            } catch (SQLException ignored) {}

            try {
                String equipStr = playerData.getString("equipment");
                if (equipStr != null && !equipStr.isEmpty()) {
                    for (String seria : equipStr.split(";;;")) {
                        if (!seria.trim().isEmpty()) {
                            PetEquipment.unserialize(seria.trim(), uuid);
                        }
                    }
                }
            } catch (SQLException ignored) {}

            PlayerData.getRegisteredData().put(uuid, pd);
        }
    }

    public static void saveData() {
        if (!GlobalConfig.getInstance().isDatabaseSupport() || getMySQL() == null)
            return;

        java.util.Set<UUID> uuidsToSave = new java.util.HashSet<>(PlayerData.getRegisteredData().keySet());
        for (org.bukkit.entity.Player p : org.bukkit.Bukkit.getOnlinePlayers()) {
            uuidsToSave.add(p.getUniqueId());
        }
        for (PetStats stats : PetStats.getPetStatsList()) {
            if (stats != null && stats.getPet() != null && stats.getPet().getOwner() != null) {
                uuidsToSave.add(stats.getPet().getOwner());
            }
        }
        for (UUID owner : fr.nocsy.mcpets.data.Pet.getActivePets().keySet()) {
            if (owner != null) {
                uuidsToSave.add(owner);
            }
        }

        for (UUID uuid : uuidsToSave) {
            savePlayerData(uuid);
        }
    }

    public static void savePlayerData(UUID playerUUID) {
        if (!GlobalConfig.getInstance().isDatabaseSupport() || getMySQL() == null || playerUUID == null)
            return;

        synchronized (getLockForPlayer(playerUUID)) {
            PlayerData pd = PlayerData.get(playerUUID);
            if (pd == null) return;

            for (PetStats stats : PetStats.getPetStats(playerUUID)) {
                if (stats != null && stats.getPet() != null && stats.getPet().getId() != null) {
                    pd.getUnlockedPets().add(stats.getPet().getId().toLowerCase().trim());
                }
            }

            String names = buildStringSerialized(pd.getMapOfRegisteredNames());
            String inventories = buildStringSerialized(pd.getMapOfRegisteredInventories());
            String lastActivePet = pd.getLastActivePet() != null ? pd.getLastActivePet() : "";
            String unlockedPets = pd.getUnlockedPets() != null ? String.join(";;;", pd.getUnlockedPets()) : "";

            StringBuilder data = new StringBuilder();
            for (PetStats stats : PetStats.getPetStats(playerUUID)) {
                data.append(stats.serialize()).append(";;;");
            }
            if (data.length() > 0)
                data = new StringBuilder(data.substring(0, data.length() - 3));

            StringBuilder equipment = new StringBuilder();
            Map<String, PetEquipment> ownerEquip = PetEquipment.getPetEquipmentMap().get(playerUUID);
            if (ownerEquip != null) {
                for (PetEquipment equip : ownerEquip.values()) {
                    if (equip != null) {
                        equipment.append(equip.serialize()).append(";;;");
                    }
                }
            }
            if (equipment.length() > 0)
                equipment = new StringBuilder(equipment.substring(0, equipment.length() - 3));

            getMySQL().preparedQuery("DELETE FROM " + table + " WHERE uuid=?", playerUUID.toString());
            getMySQL().preparedQuery("INSERT INTO " + table + " (uuid, names, inventories, data, lastActivePet, unlockedPets, equipment) VALUES (?, ?, ?, ?, ?, ?, ?)",
                    playerUUID.toString(), names, inventories, data.toString(), lastActivePet, unlockedPets, equipment.toString());
        }
    }

    // -------------------------------------------------------------------------
    // Active-pet persistence for Velocity cross-server switching
    // -------------------------------------------------------------------------

    /**
     * Upsert the active pets for a player into the dedicated table.
     * Each entry is stored as "petId:skinPathId" (or just "petId" if no skin),
     * comma-delimited in the pet_id column.
     */
    public static void saveActivePet(UUID uuid, List<String> petIds, Map<String, String> skinIds) {
        if (!GlobalConfig.getInstance().isDatabaseSupport() || getMySQL() == null) return;
        final List<String> entries = new ArrayList<>();
        for (String petId : petIds) {
            String skinId = skinIds != null ? skinIds.get(petId) : null;
            entries.add(skinId != null ? petId + SKIN_DELIMITER + skinId : petId);
        }
        String joined = String.join(PET_ID_DELIMITER, entries);
        long now = System.currentTimeMillis();

        if (getMySQL().isSQLite()) {
            getMySQL().preparedQuery(
                    "INSERT OR REPLACE INTO " + activeTable + " (uuid, pet_id, updated_at) VALUES (?, ?, ?)",
                    uuid.toString(), joined, now);
        } else {
            getMySQL().preparedQuery(
                    "INSERT INTO " + activeTable + " (uuid, pet_id, updated_at) VALUES (?, ?, ?) "
                    + "ON DUPLICATE KEY UPDATE pet_id=?, updated_at=?",
                    uuid.toString(), joined, now, joined, now);
        }
    }

    /**
     * Load the active-pet record for a player, or null if none exists.
     * Called on join to check whether the player arrived via a cross-server switch.
     */
    public static ActivePetRecord loadActivePet(UUID uuid) {
        if (!GlobalConfig.getInstance().isDatabaseSupport() || getMySQL() == null) return null;
        ResultSet rs = getMySQL().preparedQuery(
                "SELECT pet_id, updated_at FROM " + activeTable + " WHERE uuid=?",
                uuid.toString());
        if (rs == null) return null;
        try {
            if (rs.next()) {
                String raw = rs.getString("pet_id");
                if (raw == null) return null;
                List<String> ids = new ArrayList<>();
                Map<String, String> skinIds = new HashMap<>();
                for (String entry : raw.split(PET_ID_DELIMITER)) {
                    entry = entry.trim();
                    if (entry.isEmpty()) continue;
                    if (entry.contains(SKIN_DELIMITER)) {
                        String[] parts = entry.split(SKIN_DELIMITER, 2);
                        ids.add(parts[0]);
                        skinIds.put(parts[0], parts[1]);
                    } else {
                        ids.add(entry);
                    }
                }
                return new ActivePetRecord(ids, skinIds, rs.getLong("updated_at"));
            }
        } catch (SQLException e) {
            MCPets.getInstance().getLogger().log(Level.SEVERE, "Failed to load active pet record for " + uuid, e);
        }
        return null;
    }

    /**
     * Delete the active-pet record for a player once it has been consumed
     * (pet spawned on destination) or when it is no longer needed.
     */
    public static void clearActivePet(UUID uuid) {
        if (!GlobalConfig.getInstance().isDatabaseSupport() || getMySQL() == null) return;
        getMySQL().preparedQuery("DELETE FROM " + activeTable + " WHERE uuid=?", uuid.toString());
    }

    public static void closeConnection() {
        if (!GlobalConfig.getInstance().isDatabaseSupport() || getMySQL() == null)
            return;

        mySQL.close();
    }

    private static String buildStringSerialized(Map<String,String> map) {
        String builder = "";
        for (String id : map.keySet()) {
            String seria = map.get(id);
            String seriaId = id + ";;" + seria;
            if (builder.isBlank())
                builder = seriaId;
            else
                builder = builder + ";;;" + seriaId;
        }
        return builder;
    }

    public static ConcurrentHashMap<String, String> unserializeData(ResultSet resultSet, String targetedColumn) throws SQLException {
        String targetedResults = resultSet.getString(targetedColumn);
        ConcurrentHashMap<String, String> outputMap = new ConcurrentHashMap<>();

        String[] seriaTable = targetedResults.split(";;;");

        for (String seriaContents : seriaTable) {
            // treats the case in which input is empty or wrongly formatted
            if (seriaContents == null || !seriaContents.contains(";;"))
                continue;

            String[] seriaData = seriaContents.split(";;");
            try {
                String pet_id = seriaData[0];
                String content = seriaData[1];
                outputMap.put(pet_id, content);
            }
            catch (IndexOutOfBoundsException ex) {
                MCPets.getInstance().getLogger().log(Level.SEVERE, "[Database] Index out of bound for deserialization: " + seriaContents, ex);
            }
        }

        return outputMap;
    }
}
