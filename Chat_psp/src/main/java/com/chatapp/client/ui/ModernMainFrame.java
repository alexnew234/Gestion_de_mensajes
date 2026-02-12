package com.chatapp.client.ui;

import com.chatapp.client.NetClient;
import com.chatapp.common.Protocol;
import com.chatapp.common.Wire;
import com.formdev.flatlaf.FlatClientProperties;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ModernMainFrame extends JFrame {
    private final NetClient net;
    private final long myId;
    private final String myUser;

    // Datos
    private final Map<Long, String> users = new ConcurrentHashMap<>();
    private final Map<Long, Boolean> online = new ConcurrentHashMap<>();
    private final Map<Long, String> groups = new ConcurrentHashMap<>();

    // UI Componentes
    private final JTextField search = new JTextField();
    private final JToggleButton btnContacts = new JToggleButton("Contactos");
    private final JToggleButton btnGroups = new JToggleButton("Grupos");
    private final JButton btnAdd = new JButton("+");
    private final JButton btnLogout = new JButton("Salir");

    private final DefaultListModel<Item> listModel = new DefaultListModel<>();
    private final JList<Item> list = new JList<>(listModel);

    // Zona de Chat
    private final JPanel chatBody = new JPanel();
    private final JScrollPane chatScroll;

    private final JLabel chatTitle = new JLabel("Selecciona un chat");
    private final JLabel chatSub = new JLabel(" ");

    // Botón para ver miembros del grupo
    private final JButton btnGroupInfo = new JButton("👥 Miembros");

    private final JTextArea input = new JTextArea(3, 40);
    private final JButton send = new JButton("Enviar");
    private final JLabel status = new JLabel(" ");

    private enum Mode { NONE, DM, GROUP }
    private Mode currentMode = Mode.NONE;
    private long currentTarget = -1;

    private final SimpleDateFormat df = new SimpleDateFormat("HH:mm");

    // --- PALETA DE COLORES "WHATSAPP DARK" ---
    private final Color BG_SIDEBAR = new Color(17, 27, 33);
    private final Color BG_CHAT = new Color(11, 20, 26);
    private final Color COLOR_BUBBLE_SELF = new Color(0, 92, 75);
    private final Color COLOR_BUBBLE_OTHER = new Color(32, 44, 51);
    private final Color TEXT_COLOR = new Color(233, 237, 239);
    private final Color ACCENT_COLOR = new Color(0, 168, 132);

    public ModernMainFrame(NetClient net, long myId, String myUser) {
        super("ChatApp — " + myUser);
        this.net = net;
        this.myId = myId;
        this.myUser = myUser;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1150, 780);
        setLocationRelativeTo(null);

        // --- SIDEBAR ---
        JPanel left = new JPanel(new BorderLayout(0, 0));
        left.setBackground(BG_SIDEBAR);

        JPanel userHeader = new JPanel(new BorderLayout(10, 0));
        userHeader.setBackground(BG_SIDEBAR);
        userHeader.setBorder(new EmptyBorder(20, 15, 20, 15));

        JLabel me = new JLabel(myUser);
        me.setFont(new Font("Segoe UI", Font.BOLD, 18));
        me.setForeground(Color.WHITE);

        JLabel myAvatar = createAvatarLabel(myUser, 35);

        btnLogout.setForeground(new Color(255, 80, 80));
        btnLogout.setBorder(null);
        btnLogout.setContentAreaFilled(false);
        btnLogout.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnLogout.setFont(new Font("Segoe UI", Font.BOLD, 12));

        JPanel headerText = new JPanel(new GridLayout(2,1));
        headerText.setOpaque(false);
        headerText.add(me);
        headerText.add(btnLogout);
        userHeader.add(myAvatar, BorderLayout.WEST);
        userHeader.add(headerText, BorderLayout.CENTER);

        JPanel searchPanel = new JPanel(new BorderLayout(5, 0));
        searchPanel.setBackground(BG_SIDEBAR);
        searchPanel.setBorder(new EmptyBorder(0, 15, 10, 15));
        search.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Buscar...");
        search.putClientProperty(FlatClientProperties.STYLE, "arc: 15");
        search.setBackground(new Color(42, 57, 66));
        search.setForeground(Color.WHITE);
        search.setBorder(new EmptyBorder(5, 10, 5, 10));
        search.setCaretColor(Color.WHITE);
        btnAdd.setBackground(ACCENT_COLOR);
        btnAdd.setForeground(Color.WHITE);
        btnAdd.setFont(new Font("Segoe UI", Font.BOLD, 18));
        btnAdd.putClientProperty(FlatClientProperties.STYLE, "arc: 15");
        searchPanel.add(search, BorderLayout.CENTER);
        searchPanel.add(btnAdd, BorderLayout.EAST);

        JPanel toggle = new JPanel(new GridLayout(1, 2, 10, 0));
        toggle.setBackground(BG_SIDEBAR);
        toggle.setBorder(new EmptyBorder(5, 15, 15, 15));
        styleToggleBtn(btnContacts);
        styleToggleBtn(btnGroups);
        btnContacts.setSelected(true);
        ButtonGroup bg = new ButtonGroup();
        bg.add(btnContacts); bg.add(btnGroups);
        toggle.add(btnContacts); toggle.add(btnGroups);

        JPanel topBlock = new JPanel(new BorderLayout());
        topBlock.add(userHeader, BorderLayout.NORTH);
        topBlock.add(searchPanel, BorderLayout.CENTER);
        topBlock.add(toggle, BorderLayout.SOUTH);
        left.add(topBlock, BorderLayout.NORTH);

        list.setBackground(BG_SIDEBAR);
        list.setCellRenderer(new ItemRenderer());
        list.setFixedCellHeight(65);
        left.add(new JScrollPane(list), BorderLayout.CENTER);

        // --- CHAT ---
        JPanel right = new JPanel(new BorderLayout());
        right.setBackground(BG_CHAT);

        JPanel header = new JPanel(new BorderLayout());
        header.setBorder(new EmptyBorder(15, 25, 15, 25));
        header.setBackground(new Color(32, 44, 51));

        chatTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        chatTitle.setForeground(Color.WHITE);
        chatSub.setForeground(new Color(150, 150, 150));
        chatSub.setFont(new Font("Segoe UI", Font.PLAIN, 12));

        // Panel para título y subtítulo
        JPanel titlePanel = new JPanel(new GridLayout(2,1));
        titlePanel.setOpaque(false);
        titlePanel.add(chatTitle);
        titlePanel.add(chatSub);

        // Botón de ver miembros (oculto por defecto)
        btnGroupInfo.setVisible(false);
        btnGroupInfo.setBackground(new Color(42, 57, 66));
        btnGroupInfo.setForeground(Color.WHITE);
        btnGroupInfo.setFocusPainted(false);
        btnGroupInfo.putClientProperty(FlatClientProperties.STYLE, "arc: 10");

        header.add(titlePanel, BorderLayout.WEST);
        header.add(btnGroupInfo, BorderLayout.EAST);
        right.add(header, BorderLayout.NORTH);

        chatBody.setLayout(new BoxLayout(chatBody, BoxLayout.Y_AXIS));
        chatBody.setBackground(BG_CHAT);
        JPanel chatWrapper = new JPanel(new BorderLayout());
        chatWrapper.setBackground(BG_CHAT);
        chatWrapper.add(chatBody, BorderLayout.NORTH);
        chatScroll = new JScrollPane(chatWrapper);
        chatScroll.setBorder(null);
        chatScroll.getVerticalScrollBar().setUnitIncrement(16);
        right.add(chatScroll, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(15, 0));
        bottom.setBorder(new EmptyBorder(15, 20, 15, 20));
        bottom.setBackground(new Color(32, 44, 51));
        input.setLineWrap(true);
        input.setWrapStyleWord(true);
        input.setBackground(new Color(42, 57, 66));
        input.setForeground(Color.WHITE);
        input.setCaretColor(Color.WHITE);

        input.getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "send-msg");
        input.getInputMap().put(KeyStroke.getKeyStroke("shift ENTER"), "insert-break");
        input.getActionMap().put("send-msg", new AbstractAction() { @Override public void actionPerformed(ActionEvent e) { sendMsg(); }});

        JScrollPane inputScroll = new JScrollPane(input);
        inputScroll.setBorder(null);
        inputScroll.putClientProperty(FlatClientProperties.STYLE, "arc: 20");
        inputScroll.getViewport().setOpaque(false);

        send.setFont(new Font("Segoe UI", Font.BOLD, 14));
        send.setBackground(ACCENT_COLOR);
        send.setForeground(Color.WHITE);
        send.setCursor(new Cursor(Cursor.HAND_CURSOR));
        send.putClientProperty(FlatClientProperties.STYLE, "arc: 20; margin: 0,15,0,15");

        bottom.add(status, BorderLayout.NORTH);
        bottom.add(inputScroll, BorderLayout.CENTER);
        bottom.add(send, BorderLayout.EAST);
        right.add(bottom, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, right);
        split.setDividerLocation(340);
        split.setDividerSize(1);
        split.setBorder(null);
        setContentPane(split);

        // --- EVENTOS ---
        btnAdd.addActionListener(e -> {
            if (btnContacts.isSelected()) {
                String u = JOptionPane.showInputDialog(this, "Usuario a añadir:");
                if(u!=null && !u.isBlank()) safeSend(Protocol.ADD_CONTACT, Map.of("u", u));
            } else {
                // Selector múltiple para crear grupo
                createGroupDialog();
            }
        });

        btnGroupInfo.addActionListener(e -> {
            if(currentMode == Mode.GROUP) {
                // Pedimos al servidor la lista
                safeSend(Protocol.GET_MEMBERS, Map.of("gid", String.valueOf(currentTarget)));
            }
        });

        btnLogout.addActionListener(e -> {
            if (JOptionPane.showConfirmDialog(this, "¿Salir?", "Logout", JOptionPane.YES_NO_OPTION) == 0) {
                try { net.send(Protocol.LOGOUT, Map.of()); net.close(); } catch (Exception ignored) {}
                dispose();
                new LoginFrame("localhost", 5555).setVisible(true);
            }
        });

        btnContacts.addActionListener(e -> rebuildList());
        btnGroups.addActionListener(e -> rebuildList());
        search.getDocument().addDocumentListener((SimpleDocListener) e -> rebuildList());
        list.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { if (e.getClickCount() == 2) openSelected(); }
        });
        send.addActionListener(e -> sendMsg());

        net.onPush(this::onPush);
        safeSend(Protocol.LIST_CONTACTS, Map.of());
        safeSend(Protocol.LIST_GROUPS, Map.of());
    }

    private void createGroupDialog() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        JTextField nameField = new JTextField();
        Vector<String> contactNames = new Vector<>();
        users.forEach((id, name) -> contactNames.add(name));
        JList<String> checkList = new JList<>(contactNames);
        checkList.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);

        panel.add(new JLabel("Nombre del grupo:"), BorderLayout.NORTH);
        panel.add(nameField, BorderLayout.CENTER);
        panel.add(new JScrollPane(checkList), BorderLayout.SOUTH);
        panel.add(new JLabel("Selecciona miembros (Ctrl+Clic):"), BorderLayout.WEST);

        if(JOptionPane.showConfirmDialog(this, panel, "Crear Grupo", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            String gName = nameField.getText().trim();
            if(!gName.isBlank()) {
                // Creamos grupo y luego añadimos (truco asíncrono simple)
                new Thread(() -> {
                    try {
                        Wire.Parsed res = net.request(Protocol.CREATE_GROUP, Map.of("name", gName), 2000);
                        if(res.cmd().equals(Protocol.OK)) {
                            String gid = res.kv().get("gid");
                            for(String u : checkList.getSelectedValuesList()) {
                                net.send(Protocol.ADD_TO_GROUP, Map.of("gid", gid, "u", u));
                                Thread.sleep(50);
                            }
                        }
                    } catch(Exception ignored){}
                }).start();
            }
        }
    }

    // --- LÓGICA DE UI ---
    private void onPush(Wire.Parsed p) {
        SwingUtilities.invokeLater(() -> {
            switch (p.cmd()) {
                case Protocol.CONTACTS -> { parseContacts(p.kv().get("items")); rebuildList(); }
                case Protocol.GROUPS -> { parseGroups(p.kv().get("items")); rebuildList(); }
                case Protocol.MEMBERS -> showGroupMembersPopup(p.kv().get("items")); // <--- MOSTRAR POPUP
                case Protocol.PRESENCE -> {
                    long id = Long.parseLong(p.kv().get("id"));
                    boolean on = "1".equals(p.kv().get("on"));
                    online.put(id, on);
                    rebuildList();
                    if (currentMode == Mode.DM && currentTarget == id) {
                        chatSub.setText(on ? "🟢 En línea" : "⚫ Desconectado");
                    }
                }
                case Protocol.HISTORY -> showHistory(p.kv().get("items"));
                case Protocol.MSG -> showIncoming(p.kv());
            }
        });
    }

    // --- DESPLEGABLE DE MIEMBROS ---
    private void showGroupMembersPopup(String items) {
        JPopupMenu popup = new JPopupMenu();
        JLabel head = new JLabel("  Miembros del Grupo  ");
        head.setFont(new Font("Segoe UI", Font.BOLD, 14));
        head.setBorder(new EmptyBorder(5,5,5,5));
        popup.add(head);
        popup.addSeparator();

        if (items != null && !items.isBlank()) {
            for (String item : items.split(",")) {
                // item viene como "id:nombre"
                String[] parts = item.split(":", 2);
                if (parts.length == 2) {
                    JMenuItem menu = new JMenuItem(parts[1]); // Nombre
                    menu.setEnabled(false); // Solo lectura
                    popup.add(menu);
                }
            }
        } else {
            JMenuItem menu = new JMenuItem("(Vacío)");
            menu.setEnabled(false);
            popup.add(menu);
        }
        // Mostrar debajo del botón
        popup.show(btnGroupInfo, 0, btnGroupInfo.getHeight());
    }

    private void openSelected() {
        Item it = list.getSelectedValue();
        if (it == null) return;
        chatBody.removeAll();
        chatBody.revalidate();
        chatBody.repaint();

        if (it.kind == Kind.CONTACT) {
            currentMode = Mode.DM;
            currentTarget = it.id;
            chatTitle.setText(it.title);
            chatSub.setText(isOnline(it.id) ? "🟢 En línea" : "⚫ Desconectado");
            btnGroupInfo.setVisible(false); // Ocultar en DM
            safeSend(Protocol.FETCH_DM_HISTORY, Map.of("with", String.valueOf(it.id)));
        } else {
            currentMode = Mode.GROUP;
            currentTarget = it.id;
            chatTitle.setText(it.title);
            chatSub.setText("Grupo");
            btnGroupInfo.setVisible(true); // Mostrar en Grupo
            safeSend(Protocol.FETCH_GROUP_HISTORY, Map.of("gid", String.valueOf(it.id)));
        }
    }

    private void sendMsg() {
        String body = input.getText().trim();
        if (body.isBlank()) return;
        if (currentMode == Mode.NONE) return;

        input.setText("");
        if (currentMode == Mode.DM) {
            safeSend(Protocol.SEND_DM, Map.of("to", String.valueOf(currentTarget), "body", body));
        } else {
            safeSend(Protocol.SEND_GROUP, Map.of("gid", String.valueOf(currentTarget), "body", body));
        }
        addMessageBubble(true, body, System.currentTimeMillis(), "Tú");
    }

    private void showIncoming(Map<String,String> kv) {
        String kind = kv.get("kind");
        long from = Long.parseLong(kv.get("from"));
        String body = kv.get("body");
        boolean isCurrent = false;
        if ("DM".equals(kind) && currentMode == Mode.DM && currentTarget == from) isCurrent = true;
        if ("GROUP".equals(kind) && currentMode == Mode.GROUP && currentTarget == Long.parseLong(kv.get("gid"))) isCurrent = true;

        if (isCurrent) addMessageBubble(false, body, System.currentTimeMillis(), nameOf(from));
        else Toolkit.getDefaultToolkit().beep();
    }

    private void showHistory(String items) {
        if (items == null || items.isBlank()) return;
        for (String row : items.split("\\|")) {
            if (row.isBlank()) continue;
            try {
                String[] a = row.split(",", 6);
                long from = Long.parseLong(a[1]);
                long ts = Long.parseLong(a[4]);
                String body = a[5];
                boolean mine = (from == myId);
                addMessageBubble(mine, body, ts, mine ? "Tú" : nameOf(from));
            } catch (Exception ignored) {}
        }
        SwingUtilities.invokeLater(() -> {
            chatBody.revalidate();
            chatScroll.getVerticalScrollBar().setValue(chatScroll.getVerticalScrollBar().getMaximum());
        });
    }

    private void addMessageBubble(boolean mine, String text, long timestamp, String senderName) {
        JPanel row = new JPanel(new FlowLayout(mine ? FlowLayout.RIGHT : FlowLayout.LEFT));
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(2, 0, 2, 0));

        BubblePanel bubble = new BubblePanel(mine ? COLOR_BUBBLE_SELF : COLOR_BUBBLE_OTHER);
        bubble.setLayout(new BoxLayout(bubble, BoxLayout.Y_AXIS));

        if (!mine) {
            JLabel nameLbl = new JLabel(senderName);
            nameLbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
            nameLbl.setForeground(new Color(128, 203, 196));
            bubble.add(nameLbl);
            bubble.add(Box.createVerticalStrut(2));
        }

        JTextArea content = new JTextArea(text);
        content.setOpaque(false);
        content.setEditable(false);
        content.setForeground(TEXT_COLOR);
        content.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        content.setLineWrap(true);
        content.setWrapStyleWord(true);
        int maxW = 350;
        content.setSize(new Dimension(maxW, Short.MAX_VALUE));

        bubble.add(content);
        bubble.add(Box.createVerticalStrut(4));

        JLabel timeLbl = new JLabel(df.format(new Date(timestamp)));
        timeLbl.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        timeLbl.setForeground(new Color(180, 180, 180));
        timeLbl.setAlignmentX(1.0f);
        bubble.add(timeLbl);

        row.add(bubble);
        chatBody.add(row);

        SwingUtilities.invokeLater(() -> {
            chatBody.revalidate();
            JScrollBar v = chatScroll.getVerticalScrollBar();
            v.setValue(v.getMaximum());
        });
    }

    private static class BubblePanel extends JPanel {
        private final Color color;
        BubblePanel(Color color) {
            this.color = color;
            setOpaque(false);
            setBorder(new EmptyBorder(8, 12, 8, 10));
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 16, 16));
            g2.dispose();
            super.paintComponent(g);
        }
    }

    // --- UTILS ---
    private void safeSend(String cmd, Map<String,String> kv) {
        try { net.send(cmd, kv); } catch (Exception ex) { status.setText("Error red"); }
    }
    private void rebuildList() {
        String q = search.getText().trim().toLowerCase();
        listModel.clear();
        if (btnContacts.isSelected()) {
            users.forEach((id, name) -> {
                if (q.isBlank() || name.toLowerCase().contains(q))
                    listModel.addElement(new Item(Kind.CONTACT, id, name, isOnline(id)));
            });
        } else {
            groups.forEach((gid, name) -> {
                if (q.isBlank() || name.toLowerCase().contains(q))
                    listModel.addElement(new Item(Kind.GROUP, gid, name, false));
            });
        }
    }
    private void parseContacts(String items) {
        users.clear(); online.clear();
        if (items == null) return;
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
        if (items == null) return;
        for (String row : items.split("\\|")) {
            if (row.isBlank()) continue;
            String[] a = row.split(",", 3);
            groups.put(Long.parseLong(a[0]), a[1]);
        }
    }
    private String nameOf(long id) { return users.getOrDefault(id, "User " + id); }
    private boolean isOnline(long id) { return online.getOrDefault(id, false); }
    private void styleToggleBtn(JToggleButton btn) {
        btn.putClientProperty(FlatClientProperties.STYLE, "arc: 10");
        btn.setFocusPainted(false);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
    }
    private JLabel createAvatarLabel(String name, int size) {
        JLabel l = new JLabel(name.substring(0, 1).toUpperCase(), SwingConstants.CENTER) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(102, 119, 129));
                g2.fill(new Ellipse2D.Double(0, 0, getWidth(), getHeight()));
                super.paintComponent(g2);
                g2.dispose();
            }
        };
        l.setPreferredSize(new Dimension(size, size));
        l.setForeground(Color.WHITE);
        l.setFont(new Font("Segoe UI", Font.BOLD, size / 2));
        return l;
    }
    private enum Kind { CONTACT, GROUP }
    private record Item(Kind kind, long id, String title, boolean online) { public String toString() { return title; } }
    private class ItemRenderer extends DefaultListCellRenderer {
        @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
            JPanel p = new JPanel(new BorderLayout(15, 0));
            p.setBorder(new EmptyBorder(8, 15, 8, 15));
            p.setBackground(isSelected ? new Color(42, 57, 66) : BG_SIDEBAR);
            if (value instanceof Item it) {
                p.add(createAvatarLabel(it.title, 40), BorderLayout.WEST);
                JPanel center = new JPanel(new GridLayout(2, 1));
                center.setOpaque(false);
                JLabel title = new JLabel(it.title);
                title.setFont(new Font("Segoe UI", Font.BOLD, 14));
                title.setForeground(Color.WHITE);
                JLabel status = new JLabel(it.kind == Kind.GROUP ? "Grupo" : (it.online ? "En línea" : "Desconectado"));
                status.setFont(new Font("Segoe UI", Font.PLAIN, 12));
                status.setForeground(it.online ? ACCENT_COLOR : Color.GRAY);
                center.add(title); center.add(status);
                p.add(center, BorderLayout.CENTER);
            }
            return p;
        }
    }
    @FunctionalInterface interface SimpleDocListener extends javax.swing.event.DocumentListener {
        void update(javax.swing.event.DocumentEvent e);
        default void insertUpdate(javax.swing.event.DocumentEvent e) { update(e); }
        default void removeUpdate(javax.swing.event.DocumentEvent e) { update(e); }
        default void changedUpdate(javax.swing.event.DocumentEvent e) { update(e); }
    }
}