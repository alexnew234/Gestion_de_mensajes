package com.chatapp.common;

import java.util.*;

public final class Wire {
    private Wire(){}

    // Formato: CMD|k=v;k=v;...
    public static String pack(String cmd, Map<String, String> kv) {
        StringBuilder sb = new StringBuilder();
        sb.append(cmd).append("|");
        boolean first = true;
        for (var e : kv.entrySet()) {
            if (!first) sb.append(";");
            first = false;
            sb.append(escape(e.getKey())).append("=").append(escape(e.getValue()));
        }
        return sb.toString();
    }

    public static Parsed unpack(String line) {
        int bar = line.indexOf('|');
        String cmd = (bar >= 0) ? line.substring(0, bar) : line;
        String rest = (bar >= 0) ? line.substring(bar + 1) : "";
        Map<String,String> kv = new LinkedHashMap<>();
        if (!rest.isBlank()) {
            String[] parts = rest.split(";");
            for (String p : parts) {
                if (p.isBlank()) continue;
                int eq = p.indexOf('=');
                if (eq < 0) continue;
                String k = unescape(p.substring(0, eq));
                String v = unescape(p.substring(eq + 1));
                kv.put(k, v);
            }
        }
        return new Parsed(cmd, kv);
    }

    public record Parsed(String cmd, Map<String,String> kv) {}

    // escaping básico para no romper el protocolo
    private static String escape(String s) {
        return s.replace("\\","\\\\").replace(";","\\;").replace("=","\\=").replace("|","\\|").replace("\n","\\n");
    }
    private static String unescape(String s) {
        StringBuilder out = new StringBuilder();
        boolean esc = false;
        for (int i=0;i<s.length();i++){
            char c = s.charAt(i);
            if (esc) {
                out.append(switch (c) {
                    case 'n' -> '\n';
                    default -> c;
                });
                esc = false;
            } else {
                if (c == '\\') esc = true;
                else out.append(c);
            }
        }
        if (esc) out.append('\\');
        return out.toString();
    }
}
