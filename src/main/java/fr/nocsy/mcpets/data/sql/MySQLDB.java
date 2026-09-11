package fr.nocsy.mcpets.data.sql;

import fr.nocsy.mcpets.MCPets;
import fr.nocsy.mcpets.data.config.GlobalConfig;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.File;
import java.sql.*;
import java.util.logging.Level;

public class MySQLDB {

    private Connection sqlCon;
    private final GlobalConfig.DatabaseType type;
    private String user;
    private String pass;
    private String ip;
    private String port;
    private String db;

    /** Timestamp of the last successful connection validation. */
    private long lastValidationTime = 0;
    /** Minimum interval (ms) between connection validations. */
    private static final long VALIDATION_INTERVAL_MS = 5000;

    /**
     * Constructor for MySQL
     */
    public MySQLDB(String user, String pass, String ip, String port, String db) {
        this.type = GlobalConfig.DatabaseType.MYSQL;
        this.user = user;
        this.pass = pass;
        this.ip = ip;
        this.port = port;
        this.db = db;
    }

    /**
     * Constructor for SQLite
     */
    public MySQLDB(File sqliteFile) {
        this.type = GlobalConfig.DatabaseType.SQLITE;
        this.db = sqliteFile.getAbsolutePath();
    }

    public boolean isSQLite() {
        return type == GlobalConfig.DatabaseType.SQLITE;
    }

    public boolean isMySQL() {
        return type == GlobalConfig.DatabaseType.MYSQL;
    }

    public boolean init() {
        if (isSQLite()) {
            try {
                Class.forName("org.sqlite.JDBC");
                File dbFile = new File(this.db);
                if (!dbFile.getParentFile().exists()) {
                    dbFile.getParentFile().mkdirs();
                }
                this.sqlCon = DriverManager.getConnection("jdbc:sqlite:" + dbFile.getAbsolutePath());
                try (Statement s = this.sqlCon.createStatement()) {
                    s.execute("PRAGMA journal_mode=WAL;");
                    s.execute("PRAGMA busy_timeout=5000;");
                }
                MCPets.getInstance().getLogger().info("[Database] Connected to SQLite database (" + dbFile.getName() + ").");
                return true;
            } catch (Exception e) {
                MCPets.getInstance().getLogger().log(Level.SEVERE, "[Database] Could not connect to SQLite database: " + e.getMessage(), e);
                return false;
            }
        }

        // MySQL
        if (this.user == null || this.pass == null || this.ip == null || this.port == null || this.db == null) {
            MCPets.getInstance().getLogger().severe("Missing SQL parameter.");
            MCPets.getInstance().getLogger().severe("User : " + user);
            MCPets.getInstance().getLogger().severe("Pass : " + pass);
            MCPets.getInstance().getLogger().severe("Host : " + ip);
            MCPets.getInstance().getLogger().severe("Port : " + port);
            MCPets.getInstance().getLogger().severe("DB : " + db);
            return false;
        }
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            String url = urlBuilder();
            this.sqlCon = DriverManager.getConnection(url, this.user, this.pass);
            MCPets.getInstance().getLogger().info("[Database] Connected to MySQL database (" + this.db + ").");
        } catch (Exception e) {
            MCPets.getInstance().getLogger().severe("Could not reach SQL database: " + e.getMessage());
            return false;
        }
        return true;
    }

    public void close() {
        if (!GlobalConfig.getInstance().isDatabaseSupport() || this.sqlCon == null)
            return;
        try {
            this.sqlCon.close();
        } catch (Exception e) {
            MCPets.getInstance().getLogger().log(Level.SEVERE, "Failed to close SQL connection", e);
        }
    }

    public String urlBuilder() {
        return "jdbc:mysql://" + this.ip + ":" + this.port + "/" + this.db + "?useSSL=false&autoReconnect=true&characterEncoding=utf8";
    }

    private void ensureConnection() throws SQLException {
        if (isSQLite()) {
            if (this.sqlCon == null || this.sqlCon.isClosed()) {
                init();
            }
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastValidationTime < VALIDATION_INTERVAL_MS) {
            return;
        }
        if (this.sqlCon == null || this.sqlCon.isClosed() || !this.sqlCon.isValid(1)) {
            if (this.sqlCon != null && !this.sqlCon.isClosed()) {
                try { this.sqlCon.close(); } catch (Exception ignored) {}
            }
            this.init();
        }
        lastValidationTime = now;
    }

    public ResultSet query(String s) {
        if (!GlobalConfig.getInstance().isDatabaseSupport())
            return null;
        try {
            ensureConnection();
        } catch (SQLException e1) {
            MCPets.getInstance().getLogger().log(Level.SEVERE, "Failed to validate SQL connection", e1);
        }
        ResultSet set = null;
        try {
            Statement stat = this.sqlCon.createStatement();
            String lower = s.trim().toLowerCase();
            if (lower.startsWith("select") || lower.startsWith("pragma") || lower.startsWith("show") || lower.startsWith("explain")) {
                set = stat.executeQuery(s);
            } else {
                stat.executeUpdate(s);
                stat.close();
            }
        } catch (SQLException e) {
            MCPets.getInstance().getLogger().log(Level.SEVERE, "SQL query failed: " + s, e);
        }
        return set;
    }

    public ResultSet preparedQuery(String sql, Object... params) {
        if (!GlobalConfig.getInstance().isDatabaseSupport())
            return null;
        try {
            ensureConnection();
        } catch (SQLException e1) {
            MCPets.getInstance().getLogger().log(Level.SEVERE, "Failed to validate SQL connection", e1);
        }
        ResultSet set = null;
        try {
            PreparedStatement pstmt = this.sqlCon.prepareStatement(sql);
            for (int i = 0; i < params.length; i++) {
                pstmt.setObject(i + 1, params[i]);
            }
            String lower = sql.trim().toLowerCase();
            if (lower.startsWith("select") || lower.startsWith("pragma") || lower.startsWith("show") || lower.startsWith("explain")) {
                set = pstmt.executeQuery();
            } else {
                pstmt.executeUpdate();
                pstmt.close();
            }
        } catch (SQLException e) {
            MCPets.getInstance().getLogger().log(Level.SEVERE, "SQL prepared query failed: " + sql, e);
        }
        return set;
    }
}
