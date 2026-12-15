package com.example.exam.util;

import jakarta.servlet.ServletContext;
import java.sql.Connection;
import java.sql.PreparedStatement;

public final class AdminBootstrap {
    private AdminBootstrap() {}
    public static void initialize(ServletContext context) {
        String password=System.getenv("EXAM_ADMIN_PASSWORD");
        if(password==null||password.isBlank()) { context.log("EXAM_ADMIN_PASSWORD is unset; no admin account was created."); return; }
        String username=System.getenv().getOrDefault("EXAM_ADMIN_USERNAME","admin");
        try(Connection c=Database.getConnection()) {
            String conflict=Database.isPostgres(c)
                    ? " ON CONFLICT (username) DO UPDATE SET password_hash=EXCLUDED.password_hash,name=EXCLUDED.name"
                    : " ON DUPLICATE KEY UPDATE password_hash=VALUES(password_hash),name=VALUES(name)";
            try(PreparedStatement p=c.prepareStatement("INSERT INTO admins(username,password_hash,name) VALUES(?,?,?)"+conflict)) {
                p.setString(1,username);p.setString(2,PasswordUtil.hash(password));p.setString(3,"Administrator");p.executeUpdate();
            }
            context.log("Admin account is ready for username: "+username);
        } catch(Exception e) { context.log("Admin bootstrap failed. Check database setup and connection settings.",e); }
    }
}
