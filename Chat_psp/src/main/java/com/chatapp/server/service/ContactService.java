package com.chatapp.server.service;

import com.chatapp.server.dao.ContactDao;
import com.chatapp.server.dao.UserDao;

import java.util.Map;

public class ContactService {
    private final ContactDao contactDao = new ContactDao();
    private final UserDao userDao = new UserDao();

    public void addContact(long userId, String contactUsername) throws Exception {
        var u = userDao.findByUsername(contactUsername);
        if (u == null) throw new IllegalArgumentException("no existe ese usuario");
        if (u.id() == userId) throw new IllegalArgumentException("no puedes añadirse a sí mismo");
        contactDao.add(userId, u.id());
    }

    public void removeContact(long userId, String contactUsername) throws Exception {
        var u = userDao.findByUsername(contactUsername);
        if (u == null) return;
        contactDao.remove(userId, u.id());
    }

    public Map<Long, String> list(long userId) throws Exception {
        return contactDao.listContactsWithUsernames(userId);
    }
}
