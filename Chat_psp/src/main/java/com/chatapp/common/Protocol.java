package com.chatapp.common;

public final class Protocol {
    private Protocol() {}

    // Requests (Cliente -> Servidor)
    public static final String REGISTER = "REGISTER";
    public static final String LOGIN = "LOGIN";
    public static final String LOGOUT = "LOGOUT";

    public static final String ADD_CONTACT = "ADD_CONTACT";
    public static final String REMOVE_CONTACT = "REMOVE_CONTACT";
    public static final String LIST_CONTACTS = "LIST_CONTACTS";

    public static final String CREATE_GROUP = "CREATE_GROUP";
    public static final String ADD_TO_GROUP = "ADD_TO_GROUP";
    public static final String REMOVE_FROM_GROUP = "REMOVE_FROM_GROUP";
    public static final String LIST_GROUPS = "LIST_GROUPS";
    public static final String GET_MEMBERS = "GET_MEMBERS"; // <--- NUEVO

    public static final String SEND_DM = "SEND_DM";
    public static final String SEND_GROUP = "SEND_GROUP";
    public static final String FETCH_DM_HISTORY = "FETCH_DM_HISTORY";
    public static final String FETCH_GROUP_HISTORY = "FETCH_GROUP_HISTORY";

    public static final String PING = "PING";

    // Responses (Servidor -> Cliente)
    public static final String OK = "OK";
    public static final String ERR = "ERR";
    public static final String CONTACTS = "CONTACTS";
    public static final String GROUPS = "GROUPS";
    public static final String MEMBERS = "MEMBERS"; // <--- NUEVO
    public static final String HISTORY = "HISTORY";
    public static final String MSG = "MSG";
    public static final String PRESENCE = "PRESENCE";
}