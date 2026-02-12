package com.chatapp.client;

import com.chatapp.client.ui.LoginFrame;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.*;

public class ClientMain {
    public static void main(String[] args) {
        String host = (args.length > 0) ? args[0] : "localhost";
        int port = (args.length > 1) ? Integer.parseInt(args[1]) : 5555;

        FlatLightLaf.setup();

        SwingUtilities.invokeLater(() -> new LoginFrame(host, port).setVisible(true));
    }
}
