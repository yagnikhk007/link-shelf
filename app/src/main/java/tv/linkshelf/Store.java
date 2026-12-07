package tv.linkshelf;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Links kept in one small JSON file in the app's private storage. */
final class Store {
    static final class Link { String title, url; }

    private final File file;
    private final List<Link> links = new ArrayList<>();

    Store(Context c) {
        file = new File(c.getFilesDir(), "links.json");
        load();
    }

    private synchronized void load() {
        links.clear();
        if (!file.exists()) return;
        try (FileInputStream in = new FileInputStream(file)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] b = new byte[4096];
            int n;
            while ((n = in.read(b)) > 0) out.write(b, 0, n);
            JSONArray a = new JSONArray(out.toString("UTF-8"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                Link l = new Link();
                l.title = o.optString("t");
                l.url = o.optString("u");
                links.add(l);
            }
        } catch (Exception ignored) { }
    }

    private void save() {
        try {
            JSONArray a = new JSONArray();
            for (Link l : links) a.put(new JSONObject().put("t", l.title).put("u", l.url));
            File tmp = new File(file.getPath() + ".tmp");
            try (FileOutputStream out = new FileOutputStream(tmp)) {
                out.write(a.toString().getBytes(StandardCharsets.UTF_8));
            }
            tmp.renameTo(file);
        } catch (Exception ignored) { }
    }

    synchronized List<Link> all() { return new ArrayList<>(links); }

    synchronized void add(String title, String url) {
        url = url.trim();
        if (url.isEmpty()) return;
        if (!url.contains("://")) url = "https://" + url;
        for (Link x : links) if (x.url.equals(url)) return;
        Link l = new Link();
        l.url = url;
        l.title = title == null || title.trim().isEmpty() ? url.replaceFirst("^[a-z]+://", "") : title.trim();
        links.add(0, l);
        save();
    }

    synchronized void remove(int i) {
        if (i >= 0 && i < links.size()) { links.remove(i); save(); }
    }
}
