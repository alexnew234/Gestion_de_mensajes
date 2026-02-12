package com.chatapp.server.service;

import com.chatapp.server.dao.MessageDao;

import java.util.List;

public class ChatService {
    private final MessageDao messageDao = new MessageDao();

    public void saveDm(long from, long to, String body) throws Exception {
        validate(body);
        messageDao.saveDm(from, to, body);
    }

    public void saveGroup(long from, long groupId, String body) throws Exception {
        validate(body);
        messageDao.saveGroup(from, groupId, body);
    }

    public List<MessageDao.MsgRow> dmHistory(long a, long b) throws Exception {
        return messageDao.fetchDmHistory(a, b, 500);
    }

    public List<MessageDao.MsgRow> groupHistory(long groupId) throws Exception {
        return messageDao.fetchGroupHistory(groupId, 500);
    }

    private void validate(String body) {
        if (body == null || body.isBlank()) throw new IllegalArgumentException("mensaje vacío");
        if (body.length() > 2000) throw new IllegalArgumentException("mensaje demasiado largo");
    }
}
