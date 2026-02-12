package com.chatapp.server.dao;

import com.chatapp.server.Db;

import java.sql.*;
import java.util.*;

public class ContactDao {
    public void add(long userId, long contactId) throws SQLException {
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement("INSERT OR IGNORE INTO contacts(user_id, contact_id) VALUES(?,?)")) {
            ps.setLong(1, userId);
            ps.setLong(2, contactId);
            ps.executeUpdate();
        }
    }

    public void remove(long userId, long contactId) throws SQLException {
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement("DELETE FROM contacts WHERE user_id=? AND contact_id=?")) {
            ps.setLong(1, userId);
            ps.setLong(2, contactId);
            ps.executeUpdate();
        }
    }

    public List<Long> listContactIds(long userId) throws SQLException {
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement("SELECT contact_id FROM contacts WHERE user_id=? ORDER BY contact_id")) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Long> out = new ArrayList<>();
                while (rs.next()) out.add(rs.getLong(1));
                return out;
            }
        }
    }

    public Map<Long, String> listContactsWithUsernames(long userId) throws SQLException {
        String sql = """
            SELECT u.id, u.username
            FROM contacts c
            JOIN users u ON u.id = c.contact_id
            WHERE c.user_id=?
            ORDER BY u.username
        """;
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                Map<Long,String> m = new LinkedHashMap<>();
                while (rs.next()) m.put(rs.getLong(1), rs.getString(2));
                return m;
            }
        }
    }
}
