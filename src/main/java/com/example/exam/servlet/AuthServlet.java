package com.example.exam.servlet;

import com.example.exam.dao.UserDao;
import com.example.exam.session.AdminRememberMe;
import com.example.exam.util.PasswordUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

@WebServlet(urlPatterns = {"/login", "/register", "/admin-login", "/logout"})
public class AuthServlet extends HttpServlet {
    private final UserDao users = new UserDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        preventCaching(res);
        String path = req.getServletPath();
        if (path.equals("/logout")) {
            try { AdminRememberMe.clear(req, res); }
            catch (java.sql.SQLException e) { throw new ServletException("Cannot revoke remembered login", e); }
            HttpSession session = req.getSession(false);
            if (session != null) session.invalidate();
            res.sendRedirect(req.getContextPath() + "/login");
            return;
        }
        HttpSession session = req.getSession(false);
        if (session != null) {
            String role = (String) session.getAttribute("role");
            if ("admin".equals(role)) {
                res.sendRedirect(req.getContextPath() + "/admin/dashboard");
                return;
            }
            if ("student".equals(role)) {
                res.sendRedirect(req.getContextPath() + "/student/dashboard");
                return;
            }
        }
        if (session != null && path.equals(session.getAttribute("authErrorPath"))) {
            req.setAttribute("error", session.getAttribute("authError"));
            session.removeAttribute("authError");
            session.removeAttribute("authErrorPath");
        }
        req.getRequestDispatcher(viewFor(path, false)).forward(req, res);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        preventCaching(res);
        req.setCharacterEncoding("UTF-8");
        String path = req.getServletPath();
        try {
            if (path.equals("/register")) {
                registerStudent(req, res);
                return;
            }

            boolean admin = path.equals("/admin-login");
            String login = value(req, admin ? "username" : "email");
            UserDao.User user = admin ? users.findAdmin(login) : users.findStudent(login.toLowerCase());
            String password = req.getParameter("password");
            if (user == null || password == null || !PasswordUtil.verify(password, user.passwordHash())) {
                redirectWithError(req, res, path, "Invalid username or password.");
                return;
            }

            signIn(req, user, admin ? "admin" : "student");
            if (admin && "on".equals(req.getParameter("remember"))) {
                AdminRememberMe.issue(req, res, user.id());
            } else {
                AdminRememberMe.clear(req, res);
            }
            res.sendRedirect(req.getContextPath() + (admin ? "/admin/dashboard" : "/student/dashboard"));
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }

    private void registerStudent(HttpServletRequest req, HttpServletResponse res) throws Exception {
        String name = value(req, "name");
        String email = value(req, "email").toLowerCase();
        String password = req.getParameter("password");
        if (name.length() < 2 || email.isBlank() || password == null || password.length() < 8) {
            redirectWithError(req, res, "/register", "Enter your name, email, and a password of at least 8 characters.");
            return;
        }
        if (users.emailExists(email)) {
            redirectWithError(req, res, "/register", "An account with that email already exists.");
            return;
        }
        if (!users.register(name, email, PasswordUtil.hash(password))) {
            throw new ServletException("The student account could not be created.");
        }

        UserDao.User student = users.findStudent(email);
        if (student == null) throw new ServletException("The new student account could not be loaded.");
        signIn(req, student, "student");
        res.sendRedirect(req.getContextPath() + "/student/dashboard");
    }

    private void signIn(HttpServletRequest req, UserDao.User user, String role) {
        HttpSession previous = req.getSession(false);
        if (previous != null) previous.invalidate();
        HttpSession session = req.getSession(true);
        session.setAttribute("userId", user.id());
        session.setAttribute("name", user.name());
        session.setAttribute("role", role);
    }

    private void redirectWithError(HttpServletRequest req, HttpServletResponse res, String path, String error) throws IOException {
        HttpSession session = req.getSession();
        session.setAttribute("authError", error);
        session.setAttribute("authErrorPath", path);
        res.sendRedirect(req.getContextPath() + path);
    }

    private String viewFor(String path, boolean admin) {
        if (path.equals("/admin-login") || admin) return "/WEB-INF/views/admin/login.jsp";
        if (path.equals("/register")) return "/WEB-INF/views/student/register.jsp";
        return "/WEB-INF/views/student/login.jsp";
    }

    private String value(HttpServletRequest req, String key) {
        String value = req.getParameter(key);
        return value == null ? "" : value.trim();
    }

    private void preventCaching(HttpServletResponse res) {
        res.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
        res.setHeader("Pragma", "no-cache");
        res.setDateHeader("Expires", 0);
    }
}
