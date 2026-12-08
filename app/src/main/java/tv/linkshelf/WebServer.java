package tv.linkshelf;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Tiny LAN-only page so a phone can add and remove links. Runs only while the app is on screen. */
/* Also relays a video file dropped on the page to the player. */
final class WebServer {
    static final int PORT = 8080;
    private final Store store;
    private final Runnable onChange;
    private volatile ServerSocket server;

    interface Player { void play(int session); }
    private final Player player;

    WebServer(Store s, Runnable onChange, Player player) { this.store = s; this.onChange = onChange; this.player = player; }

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
            long length = 0;
            String h;
            while ((h = readLine(in)) != null && !h.isEmpty()) {
                if (h.toLowerCase().startsWith("content-length:")) length = Math.max(0, Long.parseLong(h.substring(15).trim()));
            }
            Map<String, String> q = new HashMap<>();
            String path = p[1];
            int qi = path.indexOf('?');
            if (qi >= 0) { parse(path.substring(qi + 1), q); path = path.substring(0, qi); }
            if (path.equals("/stream")) {
                c.setSoTimeout(15000);
                Relay.offer(Integer.parseInt(q.get("s")), Integer.parseInt(q.get("r")), in, c);
                return;
            }
            int len = (int) Math.min(8192, length);
            if (len > 0) {
                byte[] b = new byte[len];
                int r = 0;
                while (r < len) { int n = in.read(b, r, len - r); if (n < 0) break; r += n; }
                parse(new String(b, 0, r, StandardCharsets.UTF_8), q);
            }
            if (path.equals("/play") && p[0].equals("POST") && q.containsKey("size")) {
                int session = Relay.begin(Long.parseLong(q.get("size")));
                player.play(session);
                send(c, "200 OK", String.valueOf(session));
                return;
            }
            if (path.equals("/need")) {
                long[] next = Relay.need(Integer.parseInt(q.get("s")), Integer.parseInt(q.get("r")), 3000);
                send(c, "200 OK", next[0] + " " + next[1]);
                return;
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

    private static final String SCRIPT = "<script>"
        + "let current=0,up;const $=i=>document.getElementById(i),say=t=>$('state').textContent=t;"
        + "async function play(f){if(!f)return;const me=++current;up&&up.abort();say('Starting '+f.name+' ...');"
        + "let s,r=0,fails=0;try{s=await(await fetch('/play?size='+f.size,{method:'POST'})).text()}"
        + "catch(e){say('Could not reach the TV. Open Link Shelf on it and try again.');return}"
        + "say('Playing '+f.name+' on the TV. Keep this page open.');"
        // wait for the TV to name an offset, then upload from there until it asks for another
        + "while(me===current){try{const [n,o]=(await(await fetch('/need?s='+s+'&r='+r,{cache:'no-store'})).text()).split(' ').map(Number);"
        + "fails=0;if(n===-2){up&&up.abort();say('Stopped.');return}"
        + "if(n>=0){r=n;up&&up.abort();up=new AbortController();"
        + "fetch('/stream?s='+s+'&r='+n,{method:'POST',body:f.slice(o),signal:up.signal}).catch(()=>{})}}"
        + "catch(e){if(++fails>15){say('Lost the TV. Open Link Shelf on it and drop the video again.');return}"
        + "await new Promise(w=>setTimeout(w,1000))}}}"
        + "addEventListener('dragover',e=>e.preventDefault());"
        + "addEventListener('drop',e=>{e.preventDefault();play(e.dataTransfer.files[0])});"
        + "addEventListener('DOMContentLoaded',()=>$('file').onchange=e=>{play(e.target.files[0]);e.target.value=''});"
        + "</script>";

    private String page() {
        StringBuilder sb = new StringBuilder("<!doctype html><meta name=viewport content='width=device-width,initial-scale=1'>"
            + "<title>Link Shelf</title><style>body{font:16px sans-serif;margin:16px;max-width:640px}"
            + "input,button{font:inherit;padding:10px;margin:4px 0;width:100%;box-sizing:border-box}"
            + "li{margin:10px 0;word-break:break-all}a.d{color:#c00;margin-left:8px}</style>"
            + "<h2>Link Shelf</h2>"
            + "<label id=drop style='display:block;border:2px dashed #888;border-radius:8px;padding:32px 12px;text-align:center'>"
            + "Drop a video here, or tap to choose one<input id=file type=file accept='video/*,audio/*,.mkv' hidden></label>"
            + "<p id=state></p>" + SCRIPT
            + "<form method=post action=/add>"
            + "<input name=url placeholder='Paste link' required><input name=title placeholder='Name (optional)'>"
            + "<button>Send to TV</button></form><ol>");
        List<Store.Link> l = store.all();
        for (int i = 0; i < l.size(); i++)
            sb.append("<li>").append(esc(l.get(i).title)).append(" <a class=d href='/del?i=").append(i).append("'>delete</a></li>");
        return sb.append("</ol>").toString();
    }
}
