package org.universaltranslator.core.provider;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.TimeUnit;

/**
 * How fast a download is, averaged over its last seconds.
 *
 * <p>Recorded by the download and read by the screen. The times are {@link System#nanoTime()}.
 */
final class TransferRate {
    static final long UNKNOWN = -1L;
    private static final long WINDOW_NANOS = TimeUnit.SECONDS.toNanos(5L);
    /** Less than this says more about the first packets than about the connection. */
    private static final long MINIMUM_NANOS = TimeUnit.SECONDS.toNanos(1L);
    private static final long SAMPLE_NANOS = TimeUnit.MILLISECONDS.toNanos(250L);
    /** A number that changes on every frame cannot be read. */
    private static final long SHOWN_NANOS = TimeUnit.MILLISECONDS.toNanos(500L);

    private static final class Sample {
        private final long at;
        private final long bytes;

        private Sample(long at, long bytes) {
            this.at = at;
            this.bytes = bytes;
        }
    }

    /** Oldest first; the first one is where the average starts. */
    private final Deque<Sample> samples = new ArrayDeque<Sample>();
    /** When a sample was last added; those that follow closely only replace the newest one. */
    private long addedAt;
    private long shown = UNKNOWN;
    private long shownAt;

    /** @param bytes what has arrived so far, including the part an earlier download left */
    synchronized void record(long now, long bytes) {
        if (!samples.isEmpty() && bytes < samples.getLast().bytes) {
            // Another source that cannot go on from there starts over.
            samples.clear();
            shown = UNKNOWN;
        }
        if (samples.isEmpty() || now - addedAt >= SAMPLE_NANOS) {
            addedAt = now;
        } else if (samples.size() > 1) {
            samples.removeLast();
        }
        samples.addLast(new Sample(now, bytes));
        forget(now);
    }

    /** @return bytes per second, or {@link #UNKNOWN} during the first second */
    synchronized long bytesPerSecond(long now) {
        if (shown != UNKNOWN && now - shownAt < SHOWN_NANOS) {
            return shown;
        }
        forget(now);
        if (samples.isEmpty()) {
            return UNKNOWN;
        }
        Sample first = samples.getFirst();
        // Up to now and not up to the last sample, so that a connection that stalls slows down here.
        long nanos = now - first.at;
        if (nanos < MINIMUM_NANOS) {
            return UNKNOWN;
        }
        shown = (long) ((samples.getLast().bytes - first.bytes) * 1.0E9D / nanos);
        shownAt = now;
        return shown;
    }

    private void forget(long now) {
        while (samples.size() > 1 && now - samples.getFirst().at > WINDOW_NANOS) {
            samples.removeFirst();
        }
    }
}
