package com.chatapp.client.ui;

import com.chatapp.client.NetClient;
import com.chatapp.common.Protocol;
import com.chatapp.common.Wire;
import com.formdev.flatlaf.FlatClientProperties;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.Map;

public class LoginFrame extends JFrame {
    private final String host;
    private final int port;

    private final JTextField user = new JTextField();
    private final JPasswordField pass = new JPasswordField();
    private final JToggleButton btnShowPass = new JToggleButton("👁"); // Icono de ojo
    private final JButton login = new JButton("Entrar");
    private final JButton register = new JButton("Crear cuenta");
    private final JLabel status = new JLabel(" ");

    public LoginFrame(String host, int port) {
        super("ChatApp - Proyecto Final");
        this.host = host;
        this.port = port;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // Estilo moderno para el panel principal
        JPanel root = new JPanel(new GridBagLayout());
        root.setBorder(new EmptyBorder(30, 40, 30, 40));

        // Configuración de campos (Estilos FlatLaf)
        user.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Introduce tu usuario");
        user.putClientProperty(FlatClientProperties.STYLE, "arc: 10");

        pass.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Contraseña (mín 6 caracteres)");
        pass.putClientProperty(FlatClientProperties.STYLE, "arc: 10");

        user.setColumns(20);
        pass.setColumns(20);

        // --- FUNCIONALIDAD VER CONTRASEÑA ---
        btnShowPass.setFocusable(false);
        btnShowPass.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_TOOLBAR_BUTTON);
        btnShowPass.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnShowPass.setToolTipText("Mostrar/Ocultar contraseña");

        char defaultChar = pass.getEchoChar();
        btnShowPass.addActionListener(e -> {
            if (btnShowPass.isSelected()) {
                pass.setEchoChar((char) 0); // Hacer visible
            } else {
                pass.setEchoChar(defaultChar); // Ocultar (puntos)
            }
        });

        // Panel para unir la contraseña con el botón del ojo
        JPanel passPanel = new JPanel(new BorderLayout(5, 0));
        passPanel.add(pass, BorderLayout.CENTER);
        passPanel.add(btnShowPass, BorderLayout.EAST);

        // --- LAYOUT (DISEÑO) ---
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.gridy = 0;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;
        g.insets = new Insets(0, 0, 15, 0);

        // Título
        JLabel title = new JLabel("Bienvenido");
        title.setFont(new Font("Segoe UI", Font.BOLD, 26));
        title.setHorizontalAlignment(SwingConstants.CENTER);
        root.add(title, g);

        // Label Usuario
        g.gridy++;
        g.insets = new Insets(0, 0, 5, 0);
        JLabel lblUser = new JLabel("Usuario");
        lblUser.setFont(new Font("Segoe UI", Font.BOLD, 12));
        root.add(lblUser, g);

        // Input Usuario
        g.gridy++;
        g.insets = new Insets(0, 0, 15, 0);
        root.add(user, g);

        // Label Password
        g.gridy++;
        g.insets = new Insets(0, 0, 5, 0);
        JLabel lblPass = new JLabel("Contraseña");
        lblPass.setFont(new Font("Segoe UI", Font.BOLD, 12));
        root.add(lblPass, g);

        // Input Password (Panel compuesto)
        g.gridy++;
        g.insets = new Insets(0, 0, 25, 0);
        root.add(passPanel, g);

        // Botones
        JPanel btns = new JPanel(new GridLayout(1, 2, 10, 0));

        login.setFont(new Font("Segoe UI", Font.BOLD, 14));
        login.setBackground(new Color(0, 122, 255)); // Azul moderno
        login.setForeground(Color.WHITE);
        login.setCursor(new Cursor(Cursor.HAND_CURSOR));
        login.putClientProperty(FlatClientProperties.STYLE, "arc: 10");

        register.setFont(new Font("Segoe UI", Font.BOLD, 14));
        register.setCursor(new Cursor(Cursor.HAND_CURSOR));
        register.putClientProperty(FlatClientProperties.STYLE, "arc: 10");

        btns.add(login);
        btns.add(register);

        g.gridy++;
        g.insets = new Insets(0, 0, 15, 0);
        root.add(btns, g);

        // Estado (Mensajes de error)
        status.setForeground(new Color(220, 50, 50));
        status.setHorizontalAlignment(SwingConstants.CENTER);
        status.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        g.gridy++;
        root.add(status, g);

        setContentPane(root);
        getRootPane().setDefaultButton(login);

        // Eventos
        login.addActionListener(e -> auth(false));
        register.addActionListener(e -> auth(true));

        pack();
        setLocationRelativeTo(null);
        setMinimumSize(new Dimension(400, 500));
    }

    private void auth(boolean isRegister) {
        // VALIDACIÓN BÁSICA (Requerida en PDF punto 2.6 y Seguridad)
        String u = user.getText().trim();
        String pw = new String(pass.getPassword());

        if (u.isBlank()) {
            status.setText("Por favor, escribe un usuario.");
            user.requestFocus();
            return;
        }
        if (pw.length() < 6) {
            status.setText("La contraseña debe tener al menos 6 caracteres.");
            pass.requestFocus();
            return;
        }

        setBusy(true);
        status.setText("Conectando...");

        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() throws Exception {
                NetClient net = new NetClient(host, port);
                net.connect();

                if (isRegister) {
                    Wire.Parsed r = request(net, Protocol.REGISTER, Map.of("u", u, "p", pw));
                    if (Protocol.ERR.equals(r.cmd())) {
                        net.close();
                        throw new RuntimeException(r.kv().get("m"));
                    }
                }

                Wire.Parsed r = request(net, Protocol.LOGIN, Map.of("u", u, "p", pw));
                if (Protocol.ERR.equals(r.cmd())) {
                    net.close();
                    throw new RuntimeException(r.kv().get("m"));
                }

                long myId = Long.parseLong(r.kv().get("id"));

                SwingUtilities.invokeLater(() -> {
                    ModernMainFrame mf = new ModernMainFrame(net, myId, u);
                    mf.setVisible(true);
                    dispose();
                });

                return null;
            }

            @Override protected void done() {
                try { get(); }
                catch (Exception ex) {
                    Throwable t = (ex.getCause() != null) ? ex.getCause() : ex;
                    String msg = t.getMessage();
                    if (msg == null || msg.contains("Connection refused")) msg = "No se puede conectar al servidor.";
                    status.setText("Error: " + msg);
                    try {
                        // Si falla, intentamos cerrar recursos por si acaso
                        // (NetClient se cierra solo en caso de error arriba, pero aseguramos)
                    } catch (Exception ignored) {}
                } finally {
                    setBusy(false);
                }
            }
        }.execute();
    }

    private Wire.Parsed request(NetClient net, String cmd, Map<String,String> kv) throws Exception {
        net.send(cmd, kv);
        Wire.Parsed r = net.awaitResponse(15000); // 15 segundos timeout
        if (r == null) throw new RuntimeException("El servidor no responde (timeout).");
        return r;
    }

    private void setBusy(boolean b) {
        login.setEnabled(!b);
        register.setEnabled(!b);
        user.setEnabled(!b);
        pass.setEnabled(!b);
        btnShowPass.setEnabled(!b);
        if (b) setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        else setCursor(Cursor.getDefaultCursor());
    }
}