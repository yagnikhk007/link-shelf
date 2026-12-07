package tv.linkshelf;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.*;

public class MainActivity extends Activity {
    private Store store;
    private WebServer web;
    private ListView list;
    private TextView hint;
    private List<Store.Link> links = new ArrayList<>();

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        store = new Store(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#101418"));
        root.setPadding(80, 48, 80, 32);
        TextView title = new TextView(this);
        title.setText("Link Shelf");
        title.setTextSize(32);
        title.setTextColor(Color.WHITE);
        hint = new TextView(this);
        hint.setTextSize(18);
        hint.setTextColor(Color.parseColor("#90CAF9"));
        hint.setPadding(0, 8, 0, 24);
        list = new ListView(this);
        list.setDivider(null);
        list.setSelector(new android.graphics.drawable.ColorDrawable(Color.parseColor("#33FFFFFF")));
        list.setEmptyView(null);
        root.addView(title);
        root.addView(hint);
        root.addView(list, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
        list.setAdapter(new BaseAdapter() {
            public int getCount() { return links.size(); }
            public Object getItem(int i) { return links.get(i); }
            public long getItemId(int i) { return i; }
            public View getView(int i, View v, ViewGroup p) {
                TextView t = v instanceof TextView ? (TextView) v : new TextView(MainActivity.this);
                Store.Link l = links.get(i);
                t.setText(l.title);
                t.setTextSize(22);
                t.setTextColor(Color.WHITE);
                t.setSingleLine(true);
                t.setEllipsize(android.text.TextUtils.TruncateAt.END);
                t.setPadding(24, 20, 24, 20);
                return t;
            }
        });
        list.setOnItemClickListener((a, v, i, id) -> play(links.get(i)));
        list.setOnItemLongClickListener((a, v, i, id) -> { showMenu(i); return true; });
        web = new WebServer(store, () -> runOnUiThread(this::refresh));
    }

    @Override protected void onStart() {
        super.onStart();
        web.start();
        refresh();
    }

    @Override protected void onStop() {
        web.stop();
        super.onStop();
    }

    private void refresh() {
        links = store.all();
        ((BaseAdapter) list.getAdapter()).notifyDataSetChanged();
        String ip = localIp();
        hint.setText(ip == null ? "No network: connect the TV to Wi-Fi to add links from your phone"
            : "Add links from your phone: open  http://" + ip + ":" + WebServer.PORT
              + (links.isEmpty() ? "" : "     (hold OK for more options)"));
        list.requestFocus();
    }

    private void showMenu(int i) {
        new AlertDialog.Builder(this).setItems(new String[]{"Play in built-in player", "Open with another app", "Delete"}, (d, w) -> {
            if (w == 0) startActivity(new Intent(this, PlayerActivity.class).setData(Uri.parse(links.get(i).url)));
            else if (w == 1) external(links.get(i));
            else confirmDelete(i);
        }).show();
    }

    private void confirmDelete(int i) {
        new AlertDialog.Builder(this).setMessage("Delete \"" + links.get(i).title + "\"?")
            .setPositiveButton("Delete", (d, w) -> { store.remove(i); refresh(); })
            .setNegativeButton("Cancel", null).show();
    }

    private void play(Store.Link l) {
        Uri u = Uri.parse(l.url);
        String path = u.getPath() == null ? "" : u.getPath().toLowerCase();
        if (path.matches(".*\\.(mp4|mkv|webm|mov|m4v|ts|m3u8|mp3|m4a|aac|flac|ogg)$")) {
            startActivity(new Intent(this, PlayerActivity.class).setData(u));
            return;
        }
        external(l);
    }

    private void external(Store.Link l) {
        Uri u = Uri.parse(l.url);
        String path = u.getPath() == null ? "" : u.getPath().toLowerCase();
        Intent it = new Intent(Intent.ACTION_VIEW);
        if (path.matches(".*\\.(mp4|mkv|webm|avi|mov|m4v|ts)$")) it.setDataAndType(u, "video/*");
        else if (path.endsWith(".m3u8")) it.setDataAndType(u, "application/x-mpegURL");
        else if (path.matches(".*\\.(mp3|m4a|aac|flac|ogg)$")) it.setDataAndType(u, "audio/*");
        else it.setData(u);
        try {
            startActivity(it);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "No app on this TV can open that link", Toast.LENGTH_LONG).show();
        }
    }

    private static String localIp() {
        try {
            for (NetworkInterface n : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!n.isUp() || n.isLoopback()) continue;
                for (InetAddress a : Collections.list(n.getInetAddresses()))
                    if (a instanceof Inet4Address && a.isSiteLocalAddress()) return a.getHostAddress();
            }
        } catch (Exception ignored) { }
        return null;
    }
}
