package com.example.exam.session;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.SQLException;
import java.util.*;

/** Supplies a shared database-backed session on every application instance. */
public class DatabaseSessionFilter implements Filter {
    private static final String COOKIE = "EXAMDESK_SESSION";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;
        SessionRequest wrapped = new SessionRequest(req, res);
        // Static resources do not need to restore a browser login.
        if (AdminRememberMe.present(req) && !req.getRequestURI().contains("/assets/")) {
            try { AdminRememberMe.restore(wrapped, res); }
            catch (SQLException e) { throw new ServletException("Cannot restore admin login", e); }
        }
        chain.doFilter(wrapped, res);
    }

    private static final class SessionRequest extends HttpServletRequestWrapper {
        private final HttpServletResponse response;
        private StoredSession session;
        private boolean checked;

        SessionRequest(HttpServletRequest request, HttpServletResponse response) {
            super(request);
            this.response = response;
        }

        @Override public HttpSession getSession() { return getSession(true); }

        @Override public HttpSession getSession(boolean create) {
            try {
                if (!checked) {
                    checked = true;
                    Cookie[] cookies = super.getCookies();
                    if (cookies != null) for (Cookie cookie : cookies) {
                        if (!COOKIE.equals(cookie.getName())) continue;
                        String token = cookie.getValue();
                        if (token != null && token.matches("[A-Za-z0-9_-]{43}")) {
                            String id = SessionStore.hash(token);
                            Map<String, Object> values = SessionStore.load(id);
                            if (values != null) {
                                session = new StoredSession(this, id, values, false);
                                Object hash = values.get(AdminRememberMe.TOKEN_HASH);
                                if (hash instanceof String h && !AdminRememberMe.valid(h)) session.invalidate();
                            }
                        }
                        break;
                    }
                }
                if (session != null && !session.valid) session = null;
                if (session == null && create) {
                    String token = SessionStore.token();
                    String id = SessionStore.hash(token);
                    SessionStore.create(id);
                    session = new StoredSession(this, id, new HashMap<>(), true);
                    cookie(token, false);
                }
                return session;
            } catch (SQLException e) { throw new IllegalStateException("Session storage unavailable", e); }
        }

        private void cookie(String token, boolean expired) {
            Cookie cookie = new Cookie(COOKIE, token);
            cookie.setHttpOnly(true);
            cookie.setSecure(isSecure() || "https".equalsIgnoreCase(getHeader("X-Forwarded-Proto")));
            cookie.setPath(getContextPath().isEmpty() ? "/" : getContextPath());
            cookie.setAttribute("SameSite", "Lax");
            if (expired) cookie.setMaxAge(0);
            response.addCookie(cookie);
        }

        @Override public String getRequestedSessionId() {
            HttpSession current = getSession(false);
            return current == null ? null : current.getId();
        }

        @Override public boolean isRequestedSessionIdValid() { return getSession(false) != null; }
    }

    private static final class StoredSession implements HttpSession {
        private final SessionRequest request;
        private final String id;
        private final Map<String, Object> values;
        private final long created = System.currentTimeMillis();
        private boolean fresh;
        private boolean valid = true;

        StoredSession(SessionRequest request, String id, Map<String, Object> values, boolean fresh) {
            this.request = request;
            this.id = id;
            this.values = values;
            this.fresh = fresh;
        }

        private void check() { if (!valid) throw new IllegalStateException("Session is invalid"); }
        @Override public long getCreationTime() { check(); return created; }
        @Override public String getId() { return id; }
        @Override public long getLastAccessedTime() { check(); return created; }
        @Override public ServletContext getServletContext() { return request.getServletContext(); }
        @Override public void setMaxInactiveInterval(int interval) {
            if (interval != SessionStore.TIMEOUT_SECONDS) throw new UnsupportedOperationException("Session timeout is fixed");
        }
        @Override public int getMaxInactiveInterval() { return SessionStore.TIMEOUT_SECONDS; }
        @Override public Object getAttribute(String name) { check(); return values.get(name); }
        @Override public Enumeration<String> getAttributeNames() { check(); return Collections.enumeration(values.keySet()); }
        @Override public synchronized void setAttribute(String name, Object value) {
            check();
            if (value == null) { removeAttribute(name); return; }
            try {
                SessionStore.put(id, name, value);
                values.put(name, value);
            } catch (SQLException e) { throw new IllegalStateException("Cannot save session", e); }
        }
        @Override public synchronized void removeAttribute(String name) {
            check();
            try {
                SessionStore.remove(id, name);
                values.remove(name);
            } catch (SQLException e) { throw new IllegalStateException("Cannot update session", e); }
        }
        @Override public synchronized void invalidate() {
            check();
            try { SessionStore.delete(id); }
            catch (SQLException e) { throw new IllegalStateException("Cannot invalidate session", e); }
            valid = false;
            values.clear();
            request.cookie("", true);
        }
        @Override public boolean isNew() { check(); return fresh; }
    }
}
