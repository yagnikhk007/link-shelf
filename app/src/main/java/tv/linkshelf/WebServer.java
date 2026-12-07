package tv.linkshelf;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Tiny LAN-only page so a phone can add and remove links. Runs only while the app is on screen. */
final class WebServer {
    static final int PORT = 8080;
    private final Store store;
    private final Runnable onChange;
    private volatile ServerSocket server;

    WebServer(Store s, Runnable onChange) { this.store = s; this.onChange = onChange; }

    void start() {
        new Thread(() -> {
            try {
                server = new ServerSocket(PORT);
                while (!server.isClosed()) {
                    Socket c = server.accept();
                    new Thread(() -> handle(c)).start();
                }
            } catch (IOException ignored) { }
        }, "web").start();
    }

    void stop() {
        try { if (server != null) server.close(); } catch (IOException ignored) { }
    }

    private void handle(Socket s) {
        try (Socket c = s) {
            c.setSoTimeout(5000);
            InputStream in = c.getInputStream();
            String line = readLine(in);
            if (line == null) return;
            String[] p = line.split(" ");
            if (p.length < 2) return;
            int len = 0;
            String h;
            while ((h = readLine(in)) != null && !h.isEmpty()) {
                if (h.toLowerCase().startsWith("content-length:")) len = Math.min(8192, Integer.parseInt(h.substring(15).trim()));
            }
            Map<String, String> q = new HashMap<>();
            String path = p[1];
            int qi = path.indexOf('?');
            if (qi >= 0) { parse(path.substring(qi + 1), q); path = path.substring(0, qi); }
            if (len > 0) {
                byte[] b = new byte[len];
                int r = 0;
                while (r < len) { int n = in.read(b, r, len - r); if (n < 0) break; r += n; }
                parse(new String(b, 0, r, StandardCharsets.UTF_8), q);
            }
            if (path.equals("/add") && q.containsKey("url")) { store.add(q.get("title"), q.get("url")); onChange.run(); redirect(c); return; }
            if (path.equals("/del") && q.containsKey("i")) {
                try { store.remove(Integer.parseInt(q.get("i"))); onChange.run(); } catch (NumberFormatException ignored) { }
                redirect(c);
                return;
            }
            if (!path.equals("/")) { send(c, "404 Not Found", "Not found"); return; }
            send(c, "200 OK", page());
        } catch (Exception ignored) { }
    }

    private static void parse(String s, Map<String, String> out) throws UnsupportedEncodingException {
        for (String kv : s.split("&")) {
            int e = kv.indexOf('=');
            if (e > 0) out.put(URLDecoder.decode(kv.substring(0, e), "UTF-8"), URLDecoder.decode(kv.substring(e + 1), "UTF-8"));
        }
    }

    private static String readLine(InputStream in) throws IOException {
        StringBuilder sb = new StringBuilder();
        int ch;
        while ((ch = in.read()) >= 0) {
            if (ch == '\n') break;
            if (ch != '\r') sb.append((char) ch);
            if (sb.length() > 8192) break;
        }
        return ch < 0 && sb.length() == 0 ? null : sb.toString();
    }

    private static void redirect(Socket c) throws IOException {
        c.getOutputStream().write("HTTP/1.1 303 See Other\r\nLocation: /\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".getBytes());
    }

    private static void send(Socket c, String status, String body) throws IOException {
        byte[] b = body.getBytes(StandardCharsets.UTF_8);
        OutputStream o = c.getOutputStream();
        o.write(("HTTP/1.1 " + status + "\r\nContent-Type: text/html; charset=utf-8\r\nContent-Length: " + b.length + "\r\nConnection: close\r\n\r\n").getBytes());
        o.write(b);
    }

    private static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private String page() {
        StringBuilder sb = new StringBuilder("<!doctype html><meta name=viewport content='width=device-width,initial-scale=1'>"
            + "<title>Link Shelf</title><style>body{font:16px sans-serif;margin:16px;max-width:640px}"
            + "input,button{font:inherit;padding:10px;margin:4px 0;width:100%;box-sizing:border-box}"
            + "li{margin:10px 0;word-break:break-all}a.d{color:#c00;margin-left:8px}</style>"
            + "<h2>Link Shelf</h2><form method=post action=/add>"
            + "<input name=url placeholder='Paste link' required><input name=title placeholder='Name (optional)'>"
            + "<button>Send to TV</button></form><ol>");
        List<Store.Link> l = store.all();
        for (int i = 0; i < l.size(); i++)
            sb.append("<li>").append(esc(l.get(i).title)).append(" <a class=d href='/del?i=").append(i).append("'>delete</a></li>");
        return sb.append("</ol>").toString();
    }
}
