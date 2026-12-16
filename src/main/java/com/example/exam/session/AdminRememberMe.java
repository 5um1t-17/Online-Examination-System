package com.example.exam.session;

import com.example.exam.util.Database;
import jakarta.servlet.http.*;
import java.sql.*;

/** Revocable, single-browser admin login tokens with a fixed seven-day lifetime. */
public final class AdminRememberMe {
    private static final String COOKIE = "EXAMDESK_ADMIN_REMEMBER";
    private static final int SECONDS = 7 * 24 * 60 * 60;
    static final String DEADLINE = "adminRememberUntil";
    static final String TOKEN_HASH = "adminRememberHash";

    private AdminRememberMe() {}

    public static void issue(HttpServletRequest req, HttpServletResponse res, int adminId) throws SQLException {
        clear(req, res);
        String token = SessionStore.token();
        long expires = System.currentTimeMillis() + SECONDS * 1000L;
        try (Connection c = Database.getConnection()) {
            try (PreparedStatement p = c.prepareStatement("DELETE FROM examdesk_admin_remember WHERE expires_at < ?")) {
                p.setLong(1, System.currentTimeMillis());
                p.executeUpdate();
            }
            try (PreparedStatement p = c.prepareStatement(
                    "INSERT INTO examdesk_admin_remember(token_hash, admin_id, expires_at) VALUES (?, ?, ?)")) {
                p.setString(1, SessionStore.hash(token));
                p.setInt(2, adminId);
                p.setLong(3, expires);
                p.executeUpdate();
            }
        }
        req.getSession().setAttribute(DEADLINE, expires);
        req.getSession().setAttribute(TOKEN_HASH, SessionStore.hash(token));
        cookie(req, res, token, SECONDS);
    }

    public static void clear(HttpServletRequest req, HttpServletResponse res) throws SQLException {
        String token = token(req);
        if (token != null) {
            try (Connection c = Database.getConnection(); PreparedStatement p = c.prepareStatement(
                    "DELETE FROM examdesk_admin_remember WHERE token_hash = ?")) {
                p.setString(1, SessionStore.hash(token));
                p.executeUpdate();
            }
            cookie(req, res, "", 0);
        }
    }

    static void restore(HttpServletRequest req, HttpServletResponse res) throws SQLException {
        String token = token(req);
        if (token == null || req.getSession(false) != null) return;
        try (Connection c = Database.getConnection(); PreparedStatement p = c.prepareStatement(
                "SELECT a.id, a.name, t.expires_at FROM examdesk_admin_remember t "
                        + "JOIN admins a ON a.id = t.admin_id WHERE t.token_hash = ? AND t.expires_at > ?")) {
            p.setString(1, SessionStore.hash(token));
            p.setLong(2, System.currentTimeMillis());
            try (ResultSet r = p.executeQuery()) {
                if (r.next()) {
                    HttpSession session = req.getSession(true);
                    session.setAttribute("userId", r.getInt(1));
                    session.setAttribute("name", r.getString(2));
                    session.setAttribute("role", "admin");
                    session.setAttribute(DEADLINE, r.getLong(3));
                    session.setAttribute(TOKEN_HASH, SessionStore.hash(token));
                    return;
                }
            }
        }
        cookie(req, res, "", 0);
    }

    private static String token(HttpServletRequest req) {
        Cookie[] cookies = req.getCookies();
        if (cookies != null) for (Cookie cookie : cookies) {
            if (COOKIE.equals(cookie.getName()) && cookie.getValue() != null
                    && cookie.getValue().matches("[A-Za-z0-9_-]{43}")) return cookie.getValue();
        }
        return null;
    }

    static boolean present(HttpServletRequest req) { return token(req) != null; }

    static boolean valid(String hash) throws SQLException {
        try (Connection c = Database.getConnection(); PreparedStatement p = c.prepareStatement(
                "SELECT 1 FROM examdesk_admin_remember t JOIN admins a ON a.id = t.admin_id "
                        + "WHERE t.token_hash = ? AND t.expires_at > ?")) {
            p.setString(1, hash);
            p.setLong(2, System.currentTimeMillis());
            try (ResultSet r = p.executeQuery()) { return r.next(); }
        }
    }

    private static void cookie(HttpServletRequest req, HttpServletResponse res, String value, int age) {
        Cookie cookie = new Cookie(COOKIE, value);
        cookie.setHttpOnly(true);
        cookie.setSecure(req.isSecure() || "https".equalsIgnoreCase(req.getHeader("X-Forwarded-Proto")));
        cookie.setPath(req.getContextPath().isEmpty() ? "/" : req.getContextPath());
        cookie.setAttribute("SameSite", "Lax");
        cookie.setMaxAge(age);
        res.addCookie(cookie);
    }
}
