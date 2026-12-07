package tv.linkshelf;

import android.app.Activity;
import android.os.Bundle;
import android.view.WindowManager;
import android.widget.Toast;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;

/** Streams the link straight into ExoPlayer: no other app needed. */
public class PlayerActivity extends Activity {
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
        player.setMediaItem(MediaItem.fromUri(getIntent().getData()));
        player.prepare();
        player.play();
    }

    @Override protected void onStop() {
        view.setPlayer(null);
        player.release();
        super.onStop();
    }
}
