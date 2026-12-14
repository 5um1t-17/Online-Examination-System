package com.example.exam.dao;

import com.example.exam.util.Database;
import java.sql.*;

public class UserDao {
    public boolean register(String name, String email, String passwordHash) throws SQLException {
        String sql = "INSERT INTO students(name,email,password_hash) VALUES(?,?,?)";
        try (Connection c=Database.getConnection(); PreparedStatement p=c.prepareStatement(sql)) {p.setString(1,name);p.setString(2,email);p.setString(3,passwordHash);return p.executeUpdate()==1;}
    }
    public User findStudent(String email) throws SQLException {return find("students",email);}
    public User findAdmin(String username) throws SQLException {return find("admins",username);}
    private User find(String table, String login) throws SQLException {
        String field=table.equals("admins")?"username":"email";
        try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement("SELECT id,"+field+" AS login,password_hash,name FROM "+table+" WHERE "+field+"=?")) {
            p.setString(1,login);try(ResultSet r=p.executeQuery()){if(!r.next())return null;return new User(r.getInt("id"),r.getString("login"),r.getString("password_hash"),r.getString("name"));}
        }
    }
    public boolean emailExists(String email) throws SQLException {try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement("SELECT 1 FROM students WHERE email=?")){p.setString(1,email);try(ResultSet r=p.executeQuery()){return r.next();}}}
    public record User(int id,String login,String passwordHash,String name) {}
}
