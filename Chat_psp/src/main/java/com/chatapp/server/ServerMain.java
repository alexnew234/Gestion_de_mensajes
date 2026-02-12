package com.chatapp.server;

import java.net.*;
import java.util.concurrent.*;

public class ServerMain {
    public static void main(String[] args) throws Exception {
        int port = (args.length > 0) ? Integer.parseInt(args[0]) : 5555;

        Db.init("chatapp.db");
        Schema.ensure();

        PresenceManager presence = new PresenceManager();

        ExecutorService pool = Executors.newCachedThreadPool();
        try (ServerSocket ss = new ServerSocket(port)) {
            System.out.println("Server listening on " + port);
            while (true) {
                Socket s = ss.accept();
                s.setTcpNoDelay(true);
                pool.submit(new ClientHandler(s, presence));
            }
        }
    }
}
