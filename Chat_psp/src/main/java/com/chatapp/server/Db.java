package com.chatapp.server;

import java.sql.*;

public final class Db {
    private static String jdbcUrl;

    private Db(){}

    public static void init(String file) {
        jdbcUrl = "jdbc:sqlite:" + file;
    }

    public static Connection get() throws SQLException {
        Connection c = DriverManager.getConnection(jdbcUrl);
        c.setAutoCommit(true);
        try (Statement st = c.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
            st.execute("PRAGMA journal_mode = WAL");
        }
        return c;
    }
}
