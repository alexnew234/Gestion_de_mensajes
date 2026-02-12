package com.chatapp.client;

import com.chatapp.common.Wire;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.*;
import java.util.function.Consumer;

public class NetClient implements Closeable {
    private final String host;
    private final int port;

    private Socket socket;
    private BufferedReader in;
    private BufferedWriter out;

    private final ExecutorService reader = Executors.newSingleThreadExecutor();
    private final BlockingQueue<Wire.Parsed> inbox = new LinkedBlockingQueue<>();

    private volatile Consumer<Wire.Parsed> pushHandler = p -> {};

    public NetClient(String host, int port) {
        this.host = host; this.port = port;
    }

    public Wire.Parsed request(String cmd, Map<String,String> kv, long timeoutMs) throws Exception {
        send(cmd, kv);
        Wire.Parsed r = awaitResponse(timeoutMs);
        if (r == null) throw new RuntimeException("sin respuesta del servidor");
        return r;
    }

    public void connect() throws Exception {
        socket = new Socket(host, port);
        socket.setTcpNoDelay(true);
        in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));

        reader.submit(() -> {
            try {
                String line;
                while ((line = in.readLine()) != null) {
                    var p = Wire.unpack(line);
                    if (p.cmd().equals("CONTACTS") || p.cmd().equals("GROUPS") || p.cmd().equals("HISTORY")
                            || p.cmd().equals("MSG") || p.cmd().equals("PRESENCE")) {
                        pushHandler.accept(p);
                    } else {
                        inbox.offer(p);
                    }

                }
            } catch (Exception ignored) {}
        });
    }

    public void onPush(Consumer<Wire.Parsed> h) { this.pushHandler = h; }

    public void send(String cmd, Map<String,String> kv) throws Exception {
        String line = Wire.pack(cmd, kv);
        synchronized (this) {
            out.write(line);
            out.write("\n");
            out.flush();
        }
    }

    public Wire.Parsed awaitResponse(long timeoutMs) throws InterruptedException {
        return inbox.poll(timeoutMs, TimeUnit.MILLISECONDS);
    }

    @Override
    public void close() throws IOException {
        try { if (socket != null) socket.close(); } catch (Exception ignored) {}
        reader.shutdownNow();
    }
}
