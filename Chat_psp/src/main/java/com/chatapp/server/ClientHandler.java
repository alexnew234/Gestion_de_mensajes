package com.chatapp.server;

import com.chatapp.common.Protocol;
import com.chatapp.common.Wire;
import com.chatapp.server.dao.UserDao;
import com.chatapp.server.service.*;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class ClientHandler implements Runnable {
    private final Socket socket;
    private final PresenceManager presence;

    private final AuthService auth = new AuthService();
    private final ContactService contacts = new ContactService();
    private final GroupService groups = new GroupService();
    private final ChatService chat = new ChatService();
    private final UserDao userDao = new UserDao();

    private volatile boolean running = true;
    private volatile Long userId = null;

    private BufferedReader in;
    private BufferedWriter out;

    public ClientHandler(Socket socket, PresenceManager presence) {
        this.socket = socket;
        this.presence = presence;
    }

    @Override
    public void run() {
        try (Socket s = socket) {
            in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
            out = new BufferedWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8));

            String line;
            while (running && (line = in.readLine()) != null) {
                var p = Wire.unpack(line);
                System.out.println("IN: " + p.cmd() + " " + p.kv());
                handle(p.cmd(), p.kv());
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (userId != null) presence.setOffline(userId);
        }
    }

    private void handle(String cmd, Map<String,String> kv) throws Exception {
        switch (cmd) {
            case Protocol.PING -> sendOk(Map.of("pong","1"));
            case Protocol.REGISTER -> {
                String u = kv.get("u"); String pw = kv.get("p");
                long id = auth.register(u, pw);
                sendOk(Map.of("id", String.valueOf(id)));
            }
            case Protocol.LOGIN -> {
                String u = kv.get("u"); String pw = kv.get("p");
                long id = auth.login(u, pw);
                this.userId = id;
                presence.setOnline(id, this);
                sendOk(Map.of("id", String.valueOf(id), "u", u));
                pushContacts();
                pushGroups();
            }
            default -> {
                requireLogin();
                switch (cmd) {
                    case Protocol.LOGOUT -> { running = false; sendOk(Map.of()); }

                    case Protocol.ADD_CONTACT -> {
                        contacts.addContact(userId, kv.get("u"));
                        sendOk(Map.of());
                        pushContacts();
                    }
                    case Protocol.REMOVE_CONTACT -> {
                        contacts.removeContact(userId, kv.get("u"));
                        sendOk(Map.of());
                        pushContacts();
                    }
                    case Protocol.LIST_CONTACTS -> { pushContacts(); sendOk(Map.of()); }

                    case Protocol.CREATE_GROUP -> {
                        long gid = groups.create(userId, kv.get("name"));
                        sendOk(Map.of("gid", String.valueOf(gid)));
                        pushGroups();
                    }
                    case Protocol.ADD_TO_GROUP -> {
                        long gid = Long.parseLong(kv.get("gid"));
                        groups.addMember(userId, gid, kv.get("u"));
                        sendOk(Map.of());
                        pushGroups();
                        var u = userDao.findByUsername(kv.get("u"));
                        if (u != null && presence.isOnline(u.id())) presence.getHandler(u.id()).pushGroups();
                    }
                    case Protocol.REMOVE_FROM_GROUP -> {
                        long gid = Long.parseLong(kv.get("gid"));
                        groups.removeMember(userId, gid, kv.get("u"));
                        sendOk(Map.of());
                        pushGroups();
                    }
                    case Protocol.LIST_GROUPS -> { pushGroups(); sendOk(Map.of()); }

                    // --- NUEVO: OBTENER MIEMBROS ---
                    case Protocol.GET_MEMBERS -> {
                        long gid = Long.parseLong(kv.get("gid"));
                        var list = groups.members(gid); // Lista de IDs
                        StringBuilder sb = new StringBuilder();
                        boolean first = true;
                        for(Long uid : list) {
                            if(!first) sb.append(",");
                            first = false;
                            String name = userDao.findNameById(uid);
                            sb.append(uid).append(":").append(name);
                        }
                        // Enviamos MEMBERS|gid=123;items=1:pepe,2:juan
                        sendLine(Wire.pack(Protocol.MEMBERS, Map.of("gid", String.valueOf(gid), "items", sb.toString())));
                        sendOk(Map.of());
                    }
                    // --------------------------------

                    case Protocol.SEND_DM -> {
                        long to = Long.parseLong(kv.get("to"));
                        String body = kv.get("body");
                        chat.saveDm(userId, to, body);
                        sendOk(Map.of());
                        ClientHandler target = presence.getHandler(to);
                        if (target != null) target.sendIncomingDm(userId, body);
                    }
                    case Protocol.SEND_GROUP -> {
                        long gid = Long.parseLong(kv.get("gid"));
                        String body = kv.get("body");
                        chat.saveGroup(userId, gid, body);
                        sendOk(Map.of());
                        for (Long mid : groups.members(gid)) {
                            ClientHandler h = presence.getHandler(mid);
                            if (h != null) h.sendIncomingGroup(gid, userId, body);
                        }
                    }
                    case Protocol.FETCH_DM_HISTORY -> {
                        long other = Long.parseLong(kv.get("with"));
                        var list = chat.dmHistory(userId, other);
                        sendHistory(list);
                        sendOk(Map.of());
                    }
                    case Protocol.FETCH_GROUP_HISTORY -> {
                        long gid = Long.parseLong(kv.get("gid"));
                        var list = chat.groupHistory(gid);
                        sendHistory(list);
                        sendOk(Map.of());
                    }
                    default -> sendErr("comando desconocido");
                }
            }
        }
    }

    private void requireLogin() {
        if (userId == null) throw new IllegalStateException("no autenticado");
    }

    private synchronized void sendLine(String line) throws IOException {
        out.write(line);
        out.write("\n");
        out.flush();
    }

    private void sendOk(Map<String,String> kv) throws IOException {
        sendLine(Wire.pack(Protocol.OK, kv));
    }
    private void sendErr(String msg) throws IOException {
        sendLine(Wire.pack(Protocol.ERR, Map.of("m", msg)));
    }

    public void sendPresence(long whoId, boolean on) {
        try {
            sendLine(Wire.pack(Protocol.PRESENCE, Map.of("id", String.valueOf(whoId), "on", on ? "1":"0")));
        } catch (IOException ignored) {}
    }

    public void sendIncomingDm(long from, String body) {
        try {
            sendLine(Wire.pack(Protocol.MSG, Map.of("kind","DM","from", String.valueOf(from), "body", body)));
        } catch (IOException ignored) {}
    }

    public void sendIncomingGroup(long gid, long from, String body) {
        try {
            sendLine(Wire.pack(Protocol.MSG, Map.of("kind","GROUP","gid", String.valueOf(gid), "from", String.valueOf(from), "body", body)));
        } catch (IOException ignored) {}
    }

    private void pushContacts() throws Exception {
        var map = contacts.list(userId);
        StringBuilder items = new StringBuilder();
        boolean first = true;
        for (var e : map.entrySet()) {
            if (!first) items.append("|");
            first = false;
            long id = e.getKey();
            String username = e.getValue();
            String on = presence.isOnline(id) ? "1" : "0";
            items.append(id).append(",").append(username).append(",").append(on);
        }
        sendLine(Wire.pack(Protocol.CONTACTS, Map.of("items", items.toString())));
    }

    public void pushGroups() {
        try {
            var list = groups.listGroups(userId);
            StringBuilder items = new StringBuilder();
            boolean first = true;
            for (var g : list) {
                if (!first) items.append("|");
                first = false;
                items.append(g.id()).append(",").append(g.name()).append(",").append(g.ownerId());
            }
            sendLine(Wire.pack(Protocol.GROUPS, Map.of("items", items.toString())));
        } catch (Exception ignored) {}
    }

    private void sendHistory(List<com.chatapp.server.dao.MessageDao.MsgRow> list) throws IOException {
        StringBuilder items = new StringBuilder();
        boolean first = true;
        for (var m : list) {
            if (!first) items.append("|");
            first = false;
            String to = (m.toUser() == null) ? "" : String.valueOf(m.toUser());
            String gid = (m.groupId() == null) ? "" : String.valueOf(m.groupId());
            items.append(m.kind()).append(",")
                    .append(m.fromUser()).append(",")
                    .append(to).append(",")
                    .append(gid).append(",")
                    .append(m.ts()).append(",")
                    .append(m.body().replace("|"," ").replace("\n"," "));
        }
        sendLine(Wire.pack(Protocol.HISTORY, Map.of("items", items.toString())));
    }
}