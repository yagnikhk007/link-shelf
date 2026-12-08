package tv.linkshelf;

import android.net.Uri;
import androidx.media3.common.C;
import androidx.media3.datasource.BaseDataSource;
import androidx.media3.datasource.DataSpec;
import java.io.IOException;

/** Lets ExoPlayer read the browser's file like any other seekable source. */
final class RelayDataSource extends BaseDataSource {
    private final int session;
    private final byte[] scratch = new byte[64 * 1024];
    private Uri uri;
    private long position, remaining;

    RelayDataSource(int session) {
        super(true);
        this.session = session;
    }

    @Override public long open(DataSpec spec) throws IOException {
        uri = spec.uri;
        transferInitializing(spec);
        long size = Relay.size(session);
        if (spec.position > size) throw new IOException("Past the end of the video");
        position = spec.position;
        remaining = spec.length == C.LENGTH_UNSET ? size - position : spec.length;
        android.util.Log.i("LinkShelf", "read from " + position + " of " + size);
        transferStarted(spec);
        return remaining;
    }

    @Override public int read(byte[] buffer, int offset, int length) throws IOException {
        if (length == 0) return 0;
        if (remaining == 0) return C.RESULT_END_OF_INPUT;
        IOException last = null;
        // a stream can die (long pause, Wi-Fi drop): ask for a new one from where we were
        for (int attempt = 0; attempt < 3; attempt++) {
            Relay.Feed feed = Relay.open(session, position);
            try {
                while (feed.position < position) {
                    int skipped = feed.in.read(scratch, 0, (int) Math.min(scratch.length, position - feed.position));
                    if (skipped < 0) throw new IOException("The stream ended early");
                    feed.position += skipped;
                }
                int n = feed.in.read(buffer, offset, (int) Math.min(length, remaining));
                if (n < 0) throw new IOException("The stream ended early");
                feed.position += n;
                position += n;
                remaining -= n;
                bytesTransferred(n);
                return n;
            } catch (IOException e) {
                last = e;
                Relay.drop();
            }
        }
        throw last;
    }

    @Override public Uri getUri() { return uri; }

    @Override public void close() {
        // the stream stays open: the player often reopens just ahead of where it stopped
        if (uri != null) {
            uri = null;
            transferEnded();
        }
    }
}
