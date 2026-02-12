package com.chatapp.server;

import java.sql.*;

public final class Schema {
    private Schema(){}

    public static void ensure() {
        try (Connection c = Db.get(); Statement st = c.createStatement()) {

            st.execute("""
                CREATE TABLE IF NOT EXISTS users (
                  id INTEGER PRIMARY KEY AUTOINCREMENT,
                  username TEXT UNIQUE NOT NULL,
                  pass_hash TEXT NOT NULL,
                  salt TEXT NOT NULL,
                  created_at INTEGER NOT NULL
                )
            """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS contacts (
                  user_id INTEGER NOT NULL,
                  contact_id INTEGER NOT NULL,
                  PRIMARY KEY(user_id, contact_id),
                  FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE,
                  FOREIGN KEY(contact_id) REFERENCES users(id) ON DELETE CASCADE
                )
            """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS groups (
                  id INTEGER PRIMARY KEY AUTOINCREMENT,
                  name TEXT NOT NULL,
                  owner_id INTEGER NOT NULL,
                  created_at INTEGER NOT NULL,
                  FOREIGN KEY(owner_id) REFERENCES users(id) ON DELETE CASCADE
                )
            """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS group_members (
                  group_id INTEGER NOT NULL,
                  user_id INTEGER NOT NULL,
                  is_admin INTEGER NOT NULL DEFAULT 0,
                  PRIMARY KEY(group_id, user_id),
                  FOREIGN KEY(group_id) REFERENCES groups(id) ON DELETE CASCADE,
                  FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE
                )
            """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS messages (
                  id INTEGER PRIMARY KEY AUTOINCREMENT,
                  kind TEXT NOT NULL, -- DM or GROUP
                  from_user INTEGER NOT NULL,
                  to_user INTEGER,    -- for DM
                  group_id INTEGER,   -- for GROUP
                  body TEXT NOT NULL,
                  ts INTEGER NOT NULL,
                  FOREIGN KEY(from_user) REFERENCES users(id) ON DELETE CASCADE,
                  FOREIGN KEY(to_user) REFERENCES users(id) ON DELETE CASCADE,
                  FOREIGN KEY(group_id) REFERENCES groups(id) ON DELETE CASCADE
                )
            """);

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
