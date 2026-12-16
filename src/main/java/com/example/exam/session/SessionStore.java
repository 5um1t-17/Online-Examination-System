package com.example.exam.session;

import com.example.exam.util.Database;
import com.example.exam.model.Question;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.*;
import java.util.*;

public final class SessionStore {
    static final int TIMEOUT_SECONDS = 24 * 60 * 60;
    private static final SecureRandom RANDOM = new SecureRandom();

    private SessionStore() {}

    public static void initialize(Connection c) throws SQLException {
        boolean pg = Database.isPostgres(c);
        try (Statement s = c.createStatement()) {
            s.executeUpdate("CREATE TABLE IF NOT EXISTS examdesk_sessions ("
                    + "id VARCHAR(64) PRIMARY KEY, expires_at BIGINT NOT NULL)");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS examdesk_session_values ("
                    + "session_id VARCHAR(64) NOT NULL, name VARCHAR(100) NOT NULL, "
                    + "value_data " + (pg ? "TEXT" : "LONGTEXT") + " NOT NULL, "
                    + "PRIMARY KEY (session_id, name), FOREIGN KEY (session_id) "
                    + "REFERENCES examdesk_sessions(id) ON DELETE CASCADE)");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS examdesk_admin_remember ("
                    + "token_hash VARCHAR(64) PRIMARY KEY, admin_id INT NOT NULL, expires_at BIGINT NOT NULL)");
            if (pg) {
                s.executeUpdate("ALTER TABLE examdesk_sessions ENABLE ROW LEVEL SECURITY");
                s.executeUpdate("ALTER TABLE examdesk_session_values ENABLE ROW LEVEL SECURITY");
                s.executeUpdate("ALTER TABLE examdesk_admin_remember ENABLE ROW LEVEL SECURITY");
            }
        }
    }

    static String token() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) { throw new IllegalStateException(e); }
    }

    static void create(String id) throws SQLException {
        try (Connection c = Database.getConnection()) {
            try (PreparedStatement p = c.prepareStatement("DELETE FROM examdesk_sessions WHERE expires_at < ?")) {
                p.setLong(1, System.currentTimeMillis());
                p.executeUpdate();
            }
            try (PreparedStatement p = c.prepareStatement("INSERT INTO examdesk_sessions(id, expires_at) VALUES (?, ?)")) {
                p.setString(1, id);
                p.setLong(2, expiry());
                p.executeUpdate();
            }
        }
    }

    static Map<String, Object> load(String id) throws SQLException {
        try (Connection c = Database.getConnection()) {
            try (PreparedStatement p = c.prepareStatement(
                    "UPDATE examdesk_sessions SET expires_at = ? WHERE id = ? AND expires_at > ?")) {
                p.setLong(1, expiry());
                p.setString(2, id);
                p.setLong(3, System.currentTimeMillis());
                if (p.executeUpdate() == 0) return null;
            }
            Map<String, Object> values = new HashMap<>();
            try (PreparedStatement p = c.prepareStatement(
                    "SELECT name, value_data FROM examdesk_session_values WHERE session_id = ?")) {
                p.setString(1, id);
                try (ResultSet r = p.executeQuery()) {
                    while (r.next()) values.put(r.getString(1), decode(r.getString(2)));
                }
            }
            return values;
        }
    }

    static void put(String id, String name, Object value) throws SQLException {
        String encoded = encode(value);
        try (Connection c = Database.getConnection()) {
            String conflict = Database.isPostgres(c)
                    ? " ON CONFLICT (session_id, name) DO UPDATE SET value_data = EXCLUDED.value_data"
                    : " ON DUPLICATE KEY UPDATE value_data = VALUES(value_data)";
            try (PreparedStatement p = c.prepareStatement(
                    "INSERT INTO examdesk_session_values(session_id, name, value_data) VALUES (?, ?, ?)" + conflict)) {
                p.setString(1, id);
                p.setString(2, name);
                p.setString(3, encoded);
                p.executeUpdate();
            }
        }
    }

    static void remove(String id, String name) throws SQLException {
        try (Connection c = Database.getConnection(); PreparedStatement p = c.prepareStatement(
                "DELETE FROM examdesk_session_values WHERE session_id = ? AND name = ?")) {
            p.setString(1, id);
            p.setString(2, name);
            p.executeUpdate();
        }
    }

    static void delete(String id) throws SQLException {
        try (Connection c = Database.getConnection(); PreparedStatement p = c.prepareStatement(
                "DELETE FROM examdesk_sessions WHERE id = ?")) {
            p.setString(1, id);
            p.executeUpdate();
        }
    }

    private static long expiry() { return System.currentTimeMillis() + TIMEOUT_SECONDS * 1000L; }

    private static String encode(Object value) {
        // Normalize lists to a known, restricted serializable type.
        if (value instanceof List<?> list) value = new ArrayList<>(list);
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (ObjectOutputStream out = new ObjectOutputStream(bytes)) { out.writeObject(value); }
            return Base64.getEncoder().encodeToString(bytes.toByteArray());
        } catch (IOException e) { throw new IllegalStateException("Cannot save session value", e); }
    }

    private static Object decode(String value) throws SQLException {
        try (ObjectInputStream in = new ObjectInputStream(
                new ByteArrayInputStream(Base64.getDecoder().decode(value)))) {
            in.setObjectInputFilter(info -> {
                if (info.depth() > 12 || info.references() > 100000 || info.arrayLength() > 100000)
                    return ObjectInputFilter.Status.REJECTED;
                Class<?> type = info.serialClass();
                if (type == null) return ObjectInputFilter.Status.UNDECIDED;
                if (type == String.class || type == Integer.class || type == Long.class
                        || type == Number.class || type == ArrayList.class || type == Question.class
                        || type == Object[].class) return ObjectInputFilter.Status.ALLOWED;
                return ObjectInputFilter.Status.REJECTED;
            });
            return in.readObject();
        } catch (IOException | ClassNotFoundException | IllegalArgumentException e) {
            throw new SQLException("Invalid stored session data", e);
        }
    }
}
