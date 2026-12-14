package com.example.exam.util;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.sql.Connection;
import java.sql.PreparedStatement;

@WebListener
public class AdminBootstrap implements ServletContextListener {
    @Override public void contextInitialized(ServletContextEvent event) {
        String password=System.getenv("EXAM_ADMIN_PASSWORD");
        if(password==null||password.isBlank()) { event.getServletContext().log("EXAM_ADMIN_PASSWORD is unset; no admin account was created."); return; }
        String username=System.getenv().getOrDefault("EXAM_ADMIN_USERNAME","admin");
        try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement("INSERT INTO admins(username,password_hash,name) VALUES(?,?,?) ON DUPLICATE KEY UPDATE password_hash=VALUES(password_hash),name=VALUES(name)")) {
            p.setString(1,username);p.setString(2,PasswordUtil.hash(password));p.setString(3,"Administrator");p.executeUpdate();
            event.getServletContext().log("Admin account is ready for username: "+username);
        } catch(Exception e) { event.getServletContext().log("Admin bootstrap failed. Check database setup and connection settings.",e); }
    }
}
