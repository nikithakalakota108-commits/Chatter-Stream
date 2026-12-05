package com.chatterstream.database;

import com.chatterstream.exception.DatabaseException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.stream.Collectors;

/**
 * Manages SQLite JDBC connections and schema initialization.
 * Stores the database inside a dedicated application data directory.
 */
public class DatabaseManager {
    private static final String SCHEMA_RESOURCE = "/database/schema.sql";
    private static volatile DatabaseManager instance;

    private final Path databasePath;
    private final String jdbcUrl;

    public DatabaseManager(Path databasePath) {
        this.databasePath = databasePath.toAbsolutePath();
        this.jdbcUrl = "jdbc:sqlite:" + this.databasePath;
        initializeDatabase();
    }

    public static DatabaseManager getInstance() {
        if (instance == null) {
            synchronized (DatabaseManager.class) {
                if (instance == null) {
                    instance = new DatabaseManager(resolveDefaultDatabasePath());
                }
            }
        }
        return instance;
    }

    public static Path resolveDefaultDatabasePath() {
        String os = System.getProperty("os.name", "").toLowerCase();
        Path baseDir;
        if (os.contains("win")) {
            String localAppData = System.getenv("LOCALAPPDATA");
            if (localAppData != null && !localAppData.isBlank()) {
                baseDir = Paths.get(localAppData, "ChatterStream");
            } else {
                baseDir = Paths.get(System.getProperty("user.home"), "AppData", "Local", "ChatterStream");
            }
        } else {
            baseDir = Paths.get(System.getProperty("user.home"), ".chatterstream");
        }
        return baseDir.resolve("chatterstream.db");
    }

    public Path getDatabasePath() {
        return databasePath;
    }

    public Connection getConnection() {
        try {
            Connection conn = DriverManager.getConnection(jdbcUrl);
            try (Statement stmt = conn.createStatement()) {
                stmt.execute("PRAGMA foreign_keys = ON;");
                stmt.execute("PRAGMA busy_timeout = 5000;");
            }
            return conn;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to open SQLite database connection", e);
        }
    }

    public final void initializeDatabase() {
        try {
            Path parent = databasePath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
        } catch (IOException e) {
            throw new DatabaseException("Failed to create application data directory for database", e);
        }

        String schemaSql = loadSchemaSql();
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("PRAGMA journal_mode = WAL;");
            String[] statements = schemaSql.split(";");
            for (String raw : statements) {
                String sql = raw.trim();
                if (!sql.isEmpty()) {
                    stmt.execute(sql);
                }
            }
            migratePostsTableIfNeeded(conn);
        } catch (SQLException e) {
            throw new DatabaseException("Failed to initialize database schema", e);
        }
    }

    private void migratePostsTableIfNeeded(Connection conn) throws SQLException {
        boolean hasImagePath = false;
        boolean hasMediaType = false;
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("PRAGMA table_info(posts);")) {
            while (rs.next()) {
                String col = rs.getString("name");
                if ("image_path".equalsIgnoreCase(col)) {
                    hasImagePath = true;
                } else if ("media_type".equalsIgnoreCase(col)) {
                    hasMediaType = true;
                }
            }
        }
        if (!hasImagePath) {
            conn.setAutoCommit(false);
            try (Statement stmt = conn.createStatement()) {
                stmt.execute("PRAGMA foreign_keys = OFF;");
                stmt.execute("""
                        CREATE TABLE posts_migrated (
                            id INTEGER PRIMARY KEY AUTOINCREMENT,
                            user_id INTEGER NOT NULL,
                            content TEXT NOT NULL DEFAULT '' CHECK(length(content) <= 280),
                            image_path TEXT,
                            media_type TEXT NOT NULL DEFAULT 'NONE',
                            created_at TEXT NOT NULL,
                            updated_at TEXT NOT NULL,
                            is_edited INTEGER NOT NULL DEFAULT 0,
                            CHECK(length(trim(content)) > 0 OR (image_path IS NOT NULL AND length(trim(image_path)) > 0)),
                            FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
                        )
                        """);
                stmt.execute("""
                        INSERT INTO posts_migrated (id, user_id, content, image_path, media_type, created_at, updated_at, is_edited)
                        SELECT id, user_id, content, NULL, 'NONE', created_at, updated_at, is_edited FROM posts
                        """);
                stmt.execute("DROP TABLE posts;");
                stmt.execute("ALTER TABLE posts_migrated RENAME TO posts;");
                stmt.execute("CREATE INDEX IF NOT EXISTS idx_posts_user_id ON posts(user_id);");
                stmt.execute("CREATE INDEX IF NOT EXISTS idx_posts_created_at ON posts(created_at DESC);");
                conn.commit();
                hasMediaType = true;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
                try (Statement stmt = conn.createStatement()) {
                    stmt.execute("PRAGMA foreign_keys = ON;");
                }
            }
        }
        if (!hasMediaType) {
            try (Statement stmt = conn.createStatement()) {
                stmt.execute("ALTER TABLE posts ADD COLUMN media_type TEXT NOT NULL DEFAULT 'NONE';");
                stmt.execute("UPDATE posts SET media_type = 'IMAGE' WHERE image_path IS NOT NULL AND length(trim(image_path)) > 0;");
            }
        }
    }

    private String loadSchemaSql() {
        try (InputStream is = DatabaseManager.class.getResourceAsStream(SCHEMA_RESOURCE)) {
            if (is == null) {
                throw new DatabaseException("Schema resource not found: " + SCHEMA_RESOURCE);
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                return reader.lines().collect(Collectors.joining("\n"));
            }
        } catch (IOException e) {
            throw new DatabaseException("Failed to read database schema resource", e);
        }
    }
}
