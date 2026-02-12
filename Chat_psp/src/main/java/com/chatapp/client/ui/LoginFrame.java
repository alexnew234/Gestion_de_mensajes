package com.chatapp.client.ui;

import com.chatapp.client.NetClient;
import com.chatapp.common.Protocol;
import com.chatapp.common.Wire;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.Map;

public class LoginFrame extends JFrame {
    private final String host;
    private final int port;

    private final JTextField user = new JTextField();
    private final JPasswordField pass = new JPasswordField();
    private final JButton login = new JButton("Entrar");
    private final JButton register = new JButton("Crear cuenta");
    private final JLabel status = new JLabel(" ");

    public LoginFrame(String host, int port) {
        super("ChatApp");
        this.host = host;
        this.port = port;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        user.putClientProperty("JTextField.placeholderText", "Tu usuario");
        pass.putClientProperty("JTextField.placeholderText", "Tu contraseña (mín 6)");

        user.setColumns(24);
        pass.setColumns(24);

        JPanel root = new JPanel(new GridBagLayout());
        root.setBorder(new EmptyBorder(18, 18, 18, 18));

        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.gridy = 0;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;
        g.insets = new Insets(0, 0, 8, 0);

        JLabel title = new JLabel("Inicia sesión");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        root.add(title, g);

        g.gridy++;
        root.add(new JLabel("Usuario"), g);

        g.gridy++;
        root.add(user, g);

        g.gridy++;
        g.insets = new Insets(12, 0, 8, 0);
        root.add(new JLabel("Password"), g);

        g.gridy++;
        g.insets = new Insets(0, 0, 14, 0);
        root.add(pass, g);

        JPanel btns = new JPanel(new GridLayout(1, 2, 10, 0));
        btns.add(login);
        btns.add(register);

        g.gridy++;
        g.insets = new Insets(0, 0, 10, 0);
        root.add(btns, g);

        status.setForeground(new Color(140, 0, 0));
        g.gridy++;
        g.insets = new Insets(0, 0, 0, 0);
        root.add(status, g);

        setContentPane(root);

        getRootPane().setDefaultButton(login);

        login.addActionListener(e -> auth(false));
        register.addActionListener(e -> auth(true));

        pack();
        setMinimumSize(new Dimension(440, getHeight()));
        setLocationRelativeTo(null);
    }

    private void auth(boolean isRegister) {
        setBusy(true);
        status.setText(" ");

        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() throws Exception {
                String u = user.getText().trim();
                String pw = new String(pass.getPassword());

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
                    status.setText("Error: " + t.getMessage());
                } finally {
                    setBusy(false);
                }
            }
        }.execute();
    }

    private Wire.Parsed request(NetClient net, String cmd, Map<String,String> kv) throws Exception {
        net.send(cmd, kv);
        Wire.Parsed r = net.awaitResponse(15000);
        if (r == null) throw new RuntimeException("sin respuesta del servidor");
        return r;
    }

    private void setBusy(boolean b) {
        login.setEnabled(!b);
        register.setEnabled(!b);
        user.setEnabled(!b);
        pass.setEnabled(!b);
    }
}
