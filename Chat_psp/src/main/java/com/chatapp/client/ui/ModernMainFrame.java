package com.chatapp.client.ui;

import com.chatapp.client.NetClient;
import com.chatapp.common.Protocol;
import com.chatapp.common.Wire;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.text.*;
import java.awt.*;
import java.awt.event.*;
import java.text.SimpleDateFormat;
import java.util.List;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ModernMainFrame extends JFrame {
    private final NetClient net;
    private final long myId;
    private final String myUser;

    // data
    private final Map<Long, String> users = new ConcurrentHashMap<>();
    private final Map<Long, Boolean> online = new ConcurrentHashMap<>();
    private final Map<Long, String> groups = new ConcurrentHashMap<>();

    // UI
    private final JTextField search = new JTextField();
    private final JToggleButton btnContacts = new JToggleButton("Contactos");
    private final JToggleButton btnGroups = new JToggleButton("Grupos");
    private final DefaultListModel<Item> listModel = new DefaultListModel<>();
    private final JList<Item> list = new JList<>(listModel);

    private final JLabel chatTitle = new JLabel("Selecciona un chat");
    private final JLabel chatSub = new JLabel(" ");
    private final JTextPane chatPane = new JTextPane();
    private final JTextArea input = new JTextArea(3, 40);
    private final JButton send = new JButton("Enviar");
    private final JLabel status = new JLabel(" ");

    private enum Mode { NONE, DM, GROUP }
    private Mode currentMode = Mode.NONE;
    private long currentTarget = -1;

    private final SimpleDateFormat df = new SimpleDateFormat("HH:mm");

    public ModernMainFrame(NetClient net, long myId, String myUser) {
        super("ChatApp — " + myUser);
        this.net = net;
        this.myId = myId;
        this.myUser = myUser;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1100, 700);
        setLocationRelativeTo(null);

        // Sidebar
        JPanel left = new JPanel(new BorderLayout(10,10));
        left.setBorder(new EmptyBorder(12, 12, 12, 12));

        JLabel me = new JLabel("👤 " + myUser);
        me.setFont(me.getFont().deriveFont(Font.BOLD, 16f));

        JPanel topLeft = new JPanel(new BorderLayout(8,8));
        topLeft.add(me, BorderLayout.NORTH);

        search.putClientProperty("JTextField.placeholderText", "Buscar…");
        topLeft.add(search, BorderLayout.CENTER);

        ButtonGroup bg = new ButtonGroup();
        bg.add(btnContacts);
        bg.add(btnGroups);
        btnContacts.setSelected(true);

        JPanel toggle = new JPanel(new GridLayout(1,2,8,0));
        toggle.add(btnContacts);
        toggle.add(btnGroups);

        JPanel topBlock = new JPanel(new BorderLayout(8,8));
        topBlock.add(topLeft, BorderLayout.NORTH);
        topBlock.add(toggle, BorderLayout.SOUTH);

        left.add(topBlock, BorderLayout.NORTH);

        list.setCellRenderer(new ItemRenderer());
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        left.add(new JScrollPane(list), BorderLayout.CENTER);

        // Right (chat)
        JPanel right = new JPanel(new BorderLayout(10,10));
        right.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel header = new JPanel(new BorderLayout(6,2));
        chatTitle.setFont(chatTitle.getFont().deriveFont(Font.BOLD, 18f));
        chatSub.setForeground(new Color(120,120,120));
        header.add(chatTitle, BorderLayout.NORTH);
        header.add(chatSub, BorderLayout.SOUTH);

        chatPane.setEditable(false);
        chatPane.setBorder(new EmptyBorder(10,10,10,10));
        right.add(header, BorderLayout.NORTH);
        right.add(new JScrollPane(chatPane), BorderLayout.CENTER);

        input.setLineWrap(true);
        input.setWrapStyleWord(true);

        JPanel composer = new JPanel(new BorderLayout(8,8));
        composer.add(new JScrollPane(input), BorderLayout.CENTER);
        composer.add(send, BorderLayout.EAST);

        JPanel bottom = new JPanel(new BorderLayout(6,6));
        status.setForeground(new Color(120,120,120));
        bottom.add(status, BorderLayout.NORTH);
        bottom.add(composer, BorderLayout.CENTER);

        right.add(bottom, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, right);
        split.setDividerLocation(360);
        split.setResizeWeight(0);
        setContentPane(split);

        // events
        btnContacts.addActionListener(e -> rebuildList());
        btnGroups.addActionListener(e -> rebuildList());
        search.getDocument().addDocumentListener((SimpleDocListener) e -> rebuildList());

        list.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) openSelected();
            }
        });
        list.addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) openSelected();
            }
        });

        send.addActionListener(e -> sendMsg());

        // Enter envía (Shift+Enter salto)
        input.addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER && !e.isShiftDown()) {
                    e.consume();
                    sendMsg();
                }
            }
        });

        // network pushes
        net.onPush(this::onPush);

        // initial refresh
        safeSend(Protocol.LIST_CONTACTS, Map.of());
        safeSend(Protocol.LIST_GROUPS, Map.of());
    }

    private void onPush(Wire.Parsed p) {
        SwingUtilities.invokeLater(() -> {
            switch (p.cmd()) {
                case Protocol.CONTACTS -> {
                    parseContacts(p.kv().get("items"));
                    rebuildList();
                }
                case Protocol.GROUPS -> {
                    parseGroups(p.kv().get("items"));
                    rebuildList();
                }
                case Protocol.PRESENCE -> {
                    long id = Long.parseLong(p.kv().get("id"));
                    boolean on = "1".equals(p.kv().get("on"));
                    online.put(id, on);
                    rebuildList();
                    if (currentMode == Mode.DM && currentTarget == id) {
                        chatSub.setText(on ? "Online" : "Offline");
                    }
                }
                case Protocol.HISTORY -> showHistory(p.kv().get("items"));
                case Protocol.MSG -> showIncoming(p.kv());
            }
        });
    }

    private void openSelected() {
        Item it = list.getSelectedValue();
        if (it == null) return;

        clearChat();

        if (it.kind == Kind.CONTACT) {
            currentMode = Mode.DM;
            currentTarget = it.id;
            chatTitle.setText(it.title);
            chatSub.setText(isOnline(it.id) ? "Online" : "Offline");
            status.setText("Cargando historial…");
            safeSend(Protocol.FETCH_DM_HISTORY, Map.of("with", String.valueOf(it.id)));
        } else {
            currentMode = Mode.GROUP;
            currentTarget = it.id;
            chatTitle.setText(it.title);
            chatSub.setText("Grupo");
            status.setText("Cargando historial…");
            safeSend(Protocol.FETCH_GROUP_HISTORY, Map.of("gid", String.valueOf(it.id)));
        }
    }

    private void sendMsg() {
        String body = input.getText().trim();
        if (body.isBlank()) return;

        if (currentMode == Mode.NONE) {
            status.setText("Elige un chat primero.");
            return;
        }

        input.setText("");

        if (currentMode == Mode.DM) {
            safeSend(Protocol.SEND_DM, Map.of("to", String.valueOf(currentTarget), "body", body));
            appendLine(true, body, System.currentTimeMillis(), null);
        } else {
            safeSend(Protocol.SEND_GROUP, Map.of("gid", String.valueOf(currentTarget), "body", body));
            appendLine(true, body, System.currentTimeMillis(), "Yo");
        }
    }

    private void showIncoming(Map<String,String> kv) {
        String kind = kv.get("kind");
        long from = Long.parseLong(kv.get("from"));
        String body = kv.get("body");
        long ts = System.currentTimeMillis();

        if ("DM".equals(kind)) {
            if (currentMode == Mode.DM && currentTarget == from) {
                appendLine(false, body, ts, nameOf(from));
            } else {
                Toolkit.getDefaultToolkit().beep();
                status.setText("Nuevo DM de " + nameOf(from));
            }
        } else {
            long gid = Long.parseLong(kv.get("gid"));
            if (currentMode == Mode.GROUP && currentTarget == gid) {
                appendLine(false, body, ts, nameOf(from));
            } else {
                Toolkit.getDefaultToolkit().beep();
                status.setText("Nuevo mensaje en " + groupName(gid));
            }
        }
    }

    private void showHistory(String items) {
        status.setText("Historial cargado.");
        if (items == null || items.isBlank()) return;

        for (String row : items.split("\\|")) {
            if (row.isBlank()) continue;
            // kind,from,to,group,ts,body
            String[] a = row.split(",", 6);
            String kind = a[0];
            long from = Long.parseLong(a[1]);
            long ts = Long.parseLong(a[4]);
            String body = a[5];

            boolean mine = from == myId;
            if ("DM".equals(kind) && currentMode == Mode.DM) {
                appendLine(mine, body, ts, mine ? null : nameOf(from));
            }
            if ("GROUP".equals(kind) && currentMode == Mode.GROUP) {
                appendLine(mine, body, ts, mine ? "Yo" : nameOf(from));
            }
        }
    }

    private void appendLine(boolean mine, String body, long ts, String fromName) {
        try {
            StyledDocument doc = chatPane.getStyledDocument();

            SimpleAttributeSet style = new SimpleAttributeSet();
            StyleConstants.setFontSize(style, 14);
            StyleConstants.setSpaceAbove(style, 6);
            StyleConstants.setSpaceBelow(style, 6);

            SimpleAttributeSet meta = new SimpleAttributeSet(style);
            StyleConstants.setForeground(meta, new Color(120,120,120));
            StyleConstants.setFontSize(meta, 12);

            String time = df.format(new Date(ts));

            if (mine) {
                StyleConstants.setAlignment(style, StyleConstants.ALIGN_RIGHT);
                StyleConstants.setAlignment(meta, StyleConstants.ALIGN_RIGHT);
                doc.setParagraphAttributes(doc.getLength(), 1, style, false);
                doc.insertString(doc.getLength(), time + "  Yo\n", meta);
                doc.insertString(doc.getLength(), body + "\n\n", style);
            } else {
                StyleConstants.setAlignment(style, StyleConstants.ALIGN_LEFT);
                StyleConstants.setAlignment(meta, StyleConstants.ALIGN_LEFT);
                String who = (fromName != null) ? fromName : " ";
                doc.setParagraphAttributes(doc.getLength(), 1, style, false);
                doc.insertString(doc.getLength(), who + "  " + time + "\n", meta);
                doc.insertString(doc.getLength(), body + "\n\n", style);
            }

            chatPane.setCaretPosition(doc.getLength());
        } catch (Exception ignored) {}
    }

    private void clearChat() {
        chatPane.setText("");
    }

    private void safeSend(String cmd, Map<String,String> kv) {
        try { net.send(cmd, kv); }
        catch (Exception ex) { status.setText("Error red: " + ex.getMessage()); }
    }

    private void rebuildList() {
        String q = search.getText().trim().toLowerCase(Locale.ROOT);
        listModel.clear();

        if (btnContacts.isSelected()) {
            users.forEach((id, name) -> {
                if (!q.isBlank() && !name.toLowerCase(Locale.ROOT).contains(q)) return;
                listModel.addElement(new Item(Kind.CONTACT, id, name, isOnline(id)));
            });
        } else {
            groups.forEach((gid, name) -> {
                if (!q.isBlank() && !name.toLowerCase(Locale.ROOT).contains(q)) return;
                listModel.addElement(new Item(Kind.GROUP, gid, name, false));
            });
        }
    }

    private void parseContacts(String items) {
        users.clear();
        online.clear();
        if (items == null || items.isBlank()) return;
        for (String row : items.split("\\|")) {
            if (row.isBlank()) continue;
            String[] a = row.split(",", 3);
            long id = Long.parseLong(a[0]);
            users.put(id, a[1]);
            online.put(id, "1".equals(a[2]));
        }
    }

    private void parseGroups(String items) {
        groups.clear();
        if (items == null || items.isBlank()) return;
        for (String row : items.split("\\|")) {
            if (row.isBlank()) continue;
            String[] a = row.split(",", 3);
            long gid = Long.parseLong(a[0]);
            groups.put(gid, a[1]);
        }
    }

    private String nameOf(long id) { return users.getOrDefault(id, "user#" + id); }
    private boolean isOnline(long id) { return online.getOrDefault(id, false); }
    private String groupName(long gid) { return groups.getOrDefault(gid, "group#" + gid); }

    private enum Kind { CONTACT, GROUP }

    private static class Item {
        final Kind kind;
        final long id;
        final String title;
        final boolean online;

        Item(Kind kind, long id, String title, boolean online) {
            this.kind = kind;
            this.id = id;
            this.title = title;
            this.online = online;
        }
        @Override public String toString() { return title; }
    }

    private static class ItemRenderer extends DefaultListCellRenderer {
        @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                                boolean isSelected, boolean cellHasFocus) {
            JLabel c = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            if (value instanceof Item it) {
                String prefix = (it.kind == Kind.CONTACT) ? (it.online ? "🟢 " : "⚫ ") : "👥 ";
                c.setText(prefix + it.title);
                c.setBorder(new EmptyBorder(10, 10, 10, 10));
            }
            return c;
        }
    }

    @FunctionalInterface
    interface SimpleDocListener extends javax.swing.event.DocumentListener {
        void update(javax.swing.event.DocumentEvent e);
        @Override default void insertUpdate(javax.swing.event.DocumentEvent e) { update(e); }
        @Override default void removeUpdate(javax.swing.event.DocumentEvent e) { update(e); }
        @Override default void changedUpdate(javax.swing.event.DocumentEvent e) { update(e); }
    }
}
