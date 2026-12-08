package tv.linkshelf;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.WindowManager;
import android.widget.Toast;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.ProgressiveMediaSource;
import androidx.media3.ui.PlayerView;

/** Streams the link straight into ExoPlayer: no other app needed. */
public class PlayerActivity extends Activity {
    static final String SESSION = "session";
    private ExoPlayer player;
    private PlayerView view;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        view = new PlayerView(this);
        view.setControllerShowTimeoutMs(3000);
        setContentView(view);
    }

    @Override protected void onStart() {
        super.onStart();
        player = new ExoPlayer.Builder(this, new androidx.media3.exoplayer.DefaultRenderersFactory(this).setEnableDecoderFallback(true)).build();
        view.setPlayer(player);
        player.addListener(new Player.Listener() {
            @Override public void onPlayerError(PlaybackException e) {
                Toast.makeText(PlayerActivity.this, "Can't play this link: " + e.getErrorCodeName() + (e.getCause() != null ? " (" + e.getCause().getMessage() + ")" : ""), Toast.LENGTH_LONG).show();
            }
        });
        load();
    }

    private void load() {
        int session = getIntent().getIntExtra(SESSION, 0);
        if (session == 0) {
            player.setMediaItem(MediaItem.fromUri(getIntent().getData()));
        } else {
            player.setMediaSource(new ProgressiveMediaSource.Factory(() -> new RelayDataSource(session))
                .createMediaSource(MediaItem.fromUri("relay://video/" + session)));
        }
        player.prepare();
        player.play();
    }

    /** Another file dropped on the page while this one is playing. */
    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (player != null) load();
    }

    @Override protected void onDestroy() {
        if (isFinishing()) Relay.end(getIntent().getIntExtra(SESSION, 0));
        super.onDestroy();
    }

    @Override protected void onStop() {
        view.setPlayer(null);
        player.release();
        super.onStop();
    }
}
