package com.chatapp.server.dao;

import com.chatapp.server.Db;
import java.sql.*;

public class UserDao {

    public record UserRow(long id, String username, String passHash, String salt) {}

    public UserRow findByUsername(String username) throws SQLException {
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement("SELECT id, username, pass_hash, salt FROM users WHERE username=?")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                return new UserRow(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4));
            }
        }
    }

    // --- NUEVO MÉTODO PARA SACAR EL NOMBRE ---
    public String findNameById(long id) throws SQLException {
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement("SELECT username FROM users WHERE id=?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getString(1);
                return "Desconocido";
            }
        }
    }

    public long create(String username, String passHash, String salt) throws SQLException {
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO users(username, pass_hash, salt, created_at) VALUES(?,?,?,?)",
                     Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, username);
            ps.setString(2, passHash);
            ps.setString(3, salt);
            ps.setLong(4, System.currentTimeMillis());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }
}