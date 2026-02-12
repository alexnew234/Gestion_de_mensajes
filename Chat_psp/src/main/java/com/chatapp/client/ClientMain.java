package com.chatapp.client;

import com.chatapp.client.ui.LoginFrame;
// Importamos los temas mac de FlatLaf
import com.formdev.flatlaf.themes.FlatMacDarkLaf;
import javax.swing.*;
import java.awt.*;

public class ClientMain {
    public static void main(String[] args) {
        String host = (args.length > 0) ? args[0] : "localhost";
        int port = (args.length > 1) ? Integer.parseInt(args[1]) : 5555;

        try {
            // Usamos MacDark para bordes redondeados y estilo moderno
            FlatMacDarkLaf.setup();
            // Color de acento (el azul de iMessage/Telegram)
            UIManager.put("Component.accentColor", new Color(58, 123, 213));
            UIManager.put("Button.arc", 12);
            UIManager.put("TextComponent.arc", 12);
        } catch (Exception e) {
            e.printStackTrace();
        }

        SwingUtilities.invokeLater(() -> new LoginFrame(host, port).setVisible(true));
    }
}