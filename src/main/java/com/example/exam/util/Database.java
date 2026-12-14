package com.example.exam.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class Database {
    private Database() {}
    public static Connection getConnection() throws SQLException {
        String url = System.getenv().getOrDefault("EXAM_DB_URL", "jdbc:mysql://localhost:3306/online_exam?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC");
        String user = System.getenv().getOrDefault("EXAM_DB_USER", "root");
        String password = System.getenv().getOrDefault("EXAM_DB_PASSWORD", "");
        return DriverManager.getConnection(url, user, password);
    }
}
