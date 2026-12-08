package tv.linkshelf;

import android.app.Activity;
import android.app.Application;
import android.content.Intent;
import android.os.Bundle;

/** Keeps the web page up while any screen of the app is visible, the player included. */
public class App extends Application implements Application.ActivityLifecycleCallbacks {
    static Store store;
    static Runnable onChange;
    private WebServer web;
    private int visible;

    @Override public void onCreate() {
        super.onCreate();
        store = new Store(this);
        web = new WebServer(store, () -> { Runnable r = onChange; if (r != null) r.run(); },
            session -> startActivity(new Intent(this, PlayerActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(PlayerActivity.SESSION, session)));
        registerActivityLifecycleCallbacks(this);
    }

    @Override public void onActivityStarted(Activity a) { if (visible++ == 0) web.start(); }
    @Override public void onActivityStopped(Activity a) { if (--visible == 0) web.stop(); }
    @Override public void onActivityCreated(Activity a, Bundle b) { }
    @Override public void onActivityResumed(Activity a) { }
    @Override public void onActivityPaused(Activity a) { }
    @Override public void onActivitySaveInstanceState(Activity a, Bundle b) { }
    @Override public void onActivityDestroyed(Activity a) { }
}
