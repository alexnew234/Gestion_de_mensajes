package com.chatapp.server.dao;

import com.chatapp.server.Db;

import java.sql.*;
import java.util.*;

public class GroupDao {

    public record GroupRow(long id, String name, long ownerId) {}

    public long createGroup(String name, long ownerId) throws SQLException {
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO groups(name, owner_id, created_at) VALUES(?,?,?)",
                     Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setLong(2, ownerId);
            ps.setLong(3, System.currentTimeMillis());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                long gid = rs.getLong(1);
                addMember(gid, ownerId, true); // owner admin
                return gid;
            }
        }
    }

    public void addMember(long groupId, long userId, boolean admin) throws SQLException {
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT OR IGNORE INTO group_members(group_id, user_id, is_admin) VALUES(?,?,?)")) {
            ps.setLong(1, groupId);
            ps.setLong(2, userId);
            ps.setInt(3, admin ? 1 : 0);
            ps.executeUpdate();
        }
    }

    public void removeMember(long groupId, long userId) throws SQLException {
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement("DELETE FROM group_members WHERE group_id=? AND user_id=?")) {
            ps.setLong(1, groupId);
            ps.setLong(2, userId);
            ps.executeUpdate();
        }
    }

    public boolean isAdmin(long groupId, long userId) throws SQLException {
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT is_admin FROM group_members WHERE group_id=? AND user_id=?")) {
            ps.setLong(1, groupId);
            ps.setLong(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return false;
                return rs.getInt(1) == 1;
            }
        }
    }

    public List<Long> listMemberIds(long groupId) throws SQLException {
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement("SELECT user_id FROM group_members WHERE group_id=? ORDER BY user_id")) {
            ps.setLong(1, groupId);
            ps.setLong(2, groupId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Long> out = new ArrayList<>();
                while (rs.next()) out.add(rs.getLong(1));
                return out;
            }
        }
    }

    public List<GroupRow> listGroupsForUser(long userId) throws SQLException {
        String sql = """
            SELECT g.id, g.name, g.owner_id
            FROM group_members gm
            JOIN groups g ON g.id = gm.group_id
            WHERE gm.user_id=?
            ORDER BY g.name
        """;
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                List<GroupRow> out = new ArrayList<>();
                while (rs.next()) out.add(new GroupRow(rs.getLong(1), rs.getString(2), rs.getLong(3)));
                return out;
            }
        }
    }

    public int countMembers(long groupId) throws SQLException {
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM group_members WHERE group_id=?")) {
            ps.setLong(1, groupId);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getInt(1); }
        }
    }
}
