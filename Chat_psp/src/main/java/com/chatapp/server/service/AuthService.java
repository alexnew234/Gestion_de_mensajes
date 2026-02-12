package com.chatapp.server.service;

import com.chatapp.server.Security;
import com.chatapp.server.dao.UserDao;

public class AuthService {
    private final UserDao userDao = new UserDao();

    public long register(String username, String password) throws Exception {
        if (username == null || username.isBlank() || username.length() > 24) throw new IllegalArgumentException("username inválido");
        if (password == null || password.length() < 6) throw new IllegalArgumentException("password muy corta");

        if (userDao.findByUsername(username) != null) throw new IllegalArgumentException("usuario ya existe");

        String salt = Security.newSalt();
        String hash = Security.hash(password, salt);
        return userDao.create(username, hash, salt);
    }

    public long login(String username, String password) throws Exception {
        var u = userDao.findByUsername(username);
        if (u == null) throw new IllegalArgumentException("credenciales incorrectas");
        if (!Security.verify(password, u.salt(), u.passHash())) throw new IllegalArgumentException("credenciales incorrectas");
        return u.id();
    }
}
