package com.chatapp.server.dao;

import com.chatapp.server.Db;

import java.sql.*;
import java.util.*;

public class MessageDao {

    public record MsgRow(String kind, long fromUser, Long toUser, Long groupId, String body, long ts) {}

    public void saveDm(long fromUser, long toUser, String body) throws SQLException {
        save("DM", fromUser, toUser, null, body);
    }

    public void saveGroup(long fromUser, long groupId, String body) throws SQLException {
        save("GROUP", fromUser, null, groupId, body);
    }

    private void save(String kind, long fromUser, Long toUser, Long groupId, String body) throws SQLException {
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO messages(kind, from_user, to_user, group_id, body, ts) VALUES(?,?,?,?,?,?)")) {
            ps.setString(1, kind);
            ps.setLong(2, fromUser);
            if (toUser == null) ps.setNull(3, Types.INTEGER); else ps.setLong(3, toUser);
            if (groupId == null) ps.setNull(4, Types.INTEGER); else ps.setLong(4, groupId);
            ps.setString(5, body);
            ps.setLong(6, System.currentTimeMillis());
            ps.executeUpdate();
        }
    }

    public List<MsgRow> fetchDmHistory(long a, long b, int limit) throws SQLException {
        String sql = """
            SELECT kind, from_user, to_user, group_id, body, ts
            FROM messages
            WHERE kind='DM' AND ((from_user=? AND to_user=?) OR (from_user=? AND to_user=?))
            ORDER BY ts ASC
            LIMIT ?
        """;
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, a); ps.setLong(2, b);
            ps.setLong(3, b); ps.setLong(4, a);
            ps.setInt(5, limit);
            try (ResultSet rs = ps.executeQuery()) {
                List<MsgRow> out = new ArrayList<>();
                while (rs.next()) {
                    // CORRECCIÓN AQUÍ: Lectura segura de Long que puede ser nulo
                    long toUserVal = rs.getLong(3);
                    Long toUser = rs.wasNull() ? null : toUserVal;

                    long groupIdVal = rs.getLong(4);
                    Long groupId = rs.wasNull() ? null : groupIdVal;

                    out.add(new MsgRow(
                            rs.getString(1),
                            rs.getLong(2),
                            toUser,   // Usamos la variable segura
                            groupId,  // Usamos la variable segura
                            rs.getString(5),
                            rs.getLong(6)
                    ));
                }
                return out;
            }
        }
    }

    public List<MsgRow> fetchGroupHistory(long groupId, int limit) throws SQLException {
        String sql = """
            SELECT kind, from_user, to_user, group_id, body, ts
            FROM messages
            WHERE kind='GROUP' AND group_id=?
            ORDER BY ts ASC
            LIMIT ?
        """;
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, groupId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                List<MsgRow> out = new ArrayList<>();
                while (rs.next()) {
                    // CORRECCIÓN AQUÍ TAMBIÉN
                    long toUserVal = rs.getLong(3);
                    Long toUser = rs.wasNull() ? null : toUserVal;

                    long groupIdVal = rs.getLong(4);
                    Long grpId = rs.wasNull() ? null : groupIdVal;

                    out.add(new MsgRow(
                            rs.getString(1),
                            rs.getLong(2),
                            toUser,
                            grpId,
                            rs.getString(5),
                            rs.getLong(6)
                    ));
                }
                return out;
            }
        }
    }
}