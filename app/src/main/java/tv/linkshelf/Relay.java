package tv.linkshelf;

import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;

/**
 * Connects the player to a file in the browser. Nothing is written to storage: the page uploads the
 * file from the offset the player wants as one continuous stream, as fast as the player reads it.
 * A seek closes that stream and asks for a new one.
 */
final class Relay {
    private static final long TIMEOUT_MS = 20000;
    /** A jump this far forward is quicker to read through than to ask for a new stream. */
    static final long SKIP = 3 * 1024 * 1024;

    static final class Feed {
        final InputStream in;
        private final Closeable connection;
        long position;

        private Feed(InputStream in, Closeable connection, long position) {
            this.in = in;
            this.connection = connection;
            this.position = position;
        }
    }

    private static int session;
    private static long size;
    private static int request;
    private static long wanted = -1;
    private static Feed feed;

    /** Starts a new video and returns its id. Any earlier one ends. */
    static synchronized int begin(long length) {
        drop();
        size = length;
        wanted = -1;
        return ++session;
    }

    static synchronized void end(int s) {
        if (s == session) begin(0);
    }

    static synchronized long size(int s) { return s == session ? size : 0; }

    /**
     * For the page: waits for a stream request newer than {@code have}.
     * Returns {request, offset}, or {-1, 0} if there is none yet, or {-2, 0} if this video is over.
     */
    static synchronized long[] need(int s, int have, long waitMs) throws InterruptedException {
        long end = System.currentTimeMillis() + waitMs;
        while (s == session) {
            if (wanted >= 0 && request != have) return new long[]{request, wanted};
            long left = end - System.currentTimeMillis();
            if (left <= 0) return new long[]{-1, 0};
            Relay.class.wait(left);
        }
        return new long[]{-2, 0};
    }

    /** For the web server: hands over an upload and blocks until the player is done with it. */
    static synchronized void offer(int s, int r, InputStream in, Closeable connection) throws InterruptedException {
        if (s != session || r != request || wanted < 0) return;
        Feed mine = new Feed(in, connection, wanted);
        feed = mine;
        wanted = -1;
        Relay.class.notifyAll();
        while (feed == mine) Relay.class.wait();
    }

    /** For the player: a stream at, or shortly before, this offset. */
    static synchronized Feed open(int s, long offset) throws IOException {
        if (s != session) throw new IOException("This video was closed");
        if (feed != null && offset >= feed.position && offset - feed.position <= SKIP) return feed;
        drop();
        request++;
        wanted = offset;
        Relay.class.notifyAll();
        long end = System.currentTimeMillis() + TIMEOUT_MS;
        try {
            while (s == session && feed == null) {
                long left = end - System.currentTimeMillis();
                if (left <= 0) throw new IOException("The browser stopped sending. Keep the page open.");
                Relay.class.wait(left);
            }
        } catch (InterruptedException e) {
            throw new InterruptedIOException();
        }
        if (s != session) throw new IOException("This video was closed");
        return feed;
    }

    static synchronized void drop() {
        if (feed != null) {
            try { feed.connection.close(); } catch (IOException ignored) { }
            feed = null;
        }
        Relay.class.notifyAll();
    }
}
