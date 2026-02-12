package com.chatapp.server.service;

import com.chatapp.server.dao.GroupDao;
import com.chatapp.server.dao.UserDao;

import java.util.List;

public class GroupService {
    private final GroupDao groupDao = new GroupDao();
    private final UserDao userDao = new UserDao();

    public long create(long ownerId, String name) throws Exception {
        if (name == null || name.isBlank() || name.length() > 32) throw new IllegalArgumentException("nombre inválido");
        return groupDao.createGroup(name, ownerId);
    }

    public void addMember(long requesterId, long groupId, String usernameToAdd) throws Exception {
        if (!groupDao.isAdmin(groupId, requesterId)) throw new IllegalArgumentException("no eres admin");
        if (groupDao.countMembers(groupId) >= 10) throw new IllegalArgumentException("grupo lleno (max 10)");
        var u = userDao.findByUsername(usernameToAdd);
        if (u == null) throw new IllegalArgumentException("usuario no existe");
        groupDao.addMember(groupId, u.id(), false);
    }

    public void removeMember(long requesterId, long groupId, String usernameToRemove) throws Exception {
        if (!groupDao.isAdmin(groupId, requesterId)) throw new IllegalArgumentException("no eres admin");
        var u = userDao.findByUsername(usernameToRemove);
        if (u == null) return;
        groupDao.removeMember(groupId, u.id());
    }

    public List<GroupDao.GroupRow> listGroups(long userId) throws Exception {
        return groupDao.listGroupsForUser(userId);
    }

    public List<Long> members(long groupId) throws Exception {
        return groupDao.listMemberIds(groupId);
    }
}
