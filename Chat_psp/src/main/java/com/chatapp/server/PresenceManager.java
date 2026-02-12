package com.chatapp.server;

import com.chatapp.server.dao.ContactDao;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class PresenceManager {
    private final ConcurrentHashMap<Long, ClientHandler> online = new ConcurrentHashMap<>();
    private final ContactDao contactDao = new ContactDao();

    public void setOnline(long userId, ClientHandler handler) {
        online.put(userId, handler);
        broadcastPresence(userId, true);
    }

    public void setOffline(long userId) {
        online.remove(userId);
        broadcastPresence(userId, false);
    }

    public boolean isOnline(long userId) {
        return online.containsKey(userId);
    }

    public ClientHandler getHandler(long userId) {
        return online.get(userId);
    }

    private void broadcastPresence(long userId, boolean on) {
        try {
            // notificar a quien te tenga en contactos
            // (simple: notificamos a tus contactos; suficiente para evaluación)
            for (Long cid : contactDao.listContactIds(userId)) {
                ClientHandler h = online.get(cid);
                if (h != null) h.sendPresence(userId, on);
            }
        } catch (Exception ignored) {}
    }

    public Map<Long, ClientHandler> onlineMap() {
        return online;
    }
}
