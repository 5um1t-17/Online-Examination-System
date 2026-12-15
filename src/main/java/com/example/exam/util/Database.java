package com.example.exam.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class Database {
    private Database() {}
    public static Connection getConnection() throws SQLException {
        String url = System.getenv().getOrDefault("EXAM_DB_URL", "jdbc:mysql://localhost:3306/online_exam?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC");
        boolean postgres = url.startsWith("jdbc:postgresql:");
        if (!postgres && !url.startsWith("jdbc:mysql:")) {
            throw new SQLException("EXAM_DB_URL must be a MySQL or PostgreSQL JDBC URL");
        }
        try { Class.forName(postgres ? "org.postgresql.Driver" : "com.mysql.cj.jdbc.Driver"); }
        catch (ClassNotFoundException e) { throw new SQLException("The selected JDBC driver is missing from the application", e); }
        String user = System.getenv().getOrDefault("EXAM_DB_USER", postgres ? "postgres" : "root");
        String password = System.getenv().getOrDefault("EXAM_DB_PASSWORD", "");
        return DriverManager.getConnection(url, user, password);
    }

    public static boolean isPostgres(Connection connection) throws SQLException {
        return "PostgreSQL".equals(connection.getMetaData().getDatabaseProductName());
    }
}
