package org.universaltranslator.core.provider;

import org.universaltranslator.core.OfflineModel;
import org.universaltranslator.core.offline.OfflineProcessSupport.CancellationCheck;
import org.universaltranslator.core.offline.VerifiedDownloader.ProgressListener;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The offline models on disk, for a screen that shows, downloads and deletes them.
 *
 * <p>A download belongs to the game and not to the screen or the engine that started it, so it goes
 * on after the screen is closed and every screen shows it. An instance is used by one thread.
 */
public final class OfflineModelFiles {
    public enum State {
        ABSENT,
        /** Some of it was downloaded; the next download goes on from there. */
        PARTIAL,
        DOWNLOADING,
        INSTALLED
    }

    /** Puts a verified model in its place. */
    interface Installer {
        void install(OfflineModel model, ProgressListener progress, CancellationCheck cancelled)
                throws IOException, InterruptedException;
    }

    /** Fetches one file, whoever asked for it. */
    interface Fetch {
        void run(ProgressListener progress, CancellationCheck cancelled) throws IOException, InterruptedException;
    }

    private static final class Transfer {
        private volatile boolean running = true;
        private volatile boolean cancelled;
        /** Set once the player's wish has ended it, and not when it was finished before that. */
        private volatile boolean stopped;
        private volatile long bytes;
        private final TransferRate rate = new TransferRate();
        private volatile String failure = "";
    }

    private static final class Scan {
        private State state;
        private long bytes;
        private long at;
    }

    /** Screens ask on every frame, which must not become that many file system calls. */
    private static final long SCAN_NANOS = 500_000_000L;
    /** The latest download of each model, by the file it ends up in. */
    private static final Map<Path, Transfer> TRANSFERS = new ConcurrentHashMap<Path, Transfer>();

    private final Path root;
    private final Installer installer;
    private final Map<OfflineModel, Scan> scans = new EnumMap<OfflineModel, Scan>(OfflineModel.class);

    /** @param root the directory the offline engine works in */
    public OfflineModelFiles(final Path root) {
        this(root, (model, progress, cancelled) ->
                LlamaCppOfflineProvider.forModel(root, true, model).installModel(progress, cancelled));
    }

    OfflineModelFiles(Path root, Installer installer) {
        this.root = root.toAbsolutePath().normalize();
        this.installer = installer;
    }

    /** Whether a screen's download is writing {@code file} at the moment. */
    static boolean downloading(Path file) {
        Transfer transfer = TRANSFERS.get(file);
        return transfer != null && transfer.running;
    }

    /** Whether the player stopped the latest download, which then waits for the player to go on. */
    static boolean stopped(Path file) {
        Transfer transfer = TRANSFERS.get(file);
        return transfer != null && transfer.stopped;
    }

    /**
     * Runs the engine's own download, which screens show and can stop like one of theirs.
     *
     * @param superseded whether the engine has no use for it any more
     * @return false when nothing was fetched, because another download is running or the player stopped this
     */
    static boolean downloadForEngine(Path file, final ProgressListener progress,
            final CancellationCheck superseded, Fetch fetch) throws IOException, InterruptedException {
        final Transfer transfer = begin(file);
        if (transfer == null) {
            return false;
        }
        // Until the source has answered, a resumed download shows what it had.
        Path partial = file.resolveSibling(file.getFileName() + ".part");
        transfer.bytes = Files.isRegularFile(partial) ? partial.toFile().length() : 0L;
        try {
            carryOut(transfer, (listener, cancelled) -> fetch.run((done, total) -> {
                listener.onProgress(done, total);
                progress.onProgress(done, total);
            }, () -> cancelled.isCancelled() || superseded.isCancelled()));
            return true;
        } catch (InterruptedException ended) {
            if (transfer.stopped) {
                return false;
            }
            throw ended;
        }
    }

    /** @return a new download of {@code file}, or null while one is running */
    private static Transfer begin(Path file) {
        final Transfer started = new Transfer();
        return TRANSFERS.compute(file, (path, known) -> known != null && known.running ? known : started) == started
                ? started : null;
    }

    private static void carryOut(final Transfer transfer, Fetch fetch) throws IOException, InterruptedException {
        try {
            fetch.run((done, total) -> {
                transfer.bytes = done;
                transfer.rate.record(System.nanoTime(), done);
            }, () -> transfer.cancelled);
        } catch (InterruptedException ended) {
            transfer.stopped = transfer.cancelled;
            throw ended;
        } catch (IOException | RuntimeException error) {
            String message = error.getMessage();
            transfer.failure = message == null || message.trim().isEmpty()
                    ? error.getClass().getSimpleName() : message;
            throw error;
        } finally {
            transfer.running = false;
        }
    }

    static long downloaded(Path file) {
        Transfer transfer = TRANSFERS.get(file);
        return transfer == null ? 0L : transfer.bytes;
    }

    public State state(OfflineModel model) {
        return downloading(file(model)) ? State.DOWNLOADING : scan(model).state;
    }

    /** What the model takes up on disk, or how much of a running download has arrived. */
    public long bytes(OfflineModel model) {
        Path file = file(model);
        return downloading(file) ? downloaded(file) : scan(model).bytes;
    }

    /** How fast the running download is, or a negative number while that is not known. */
    public long bytesPerSecond(OfflineModel model) {
        Transfer transfer = TRANSFERS.get(file(model));
        return transfer == null || !transfer.running
                ? TransferRate.UNKNOWN : transfer.rate.bytesPerSecond(System.nanoTime());
    }

    /** Whether the player stopped the running download and it has not come to its end yet. */
    public boolean stopping(OfflineModel model) {
        Transfer transfer = TRANSFERS.get(file(model));
        return transfer != null && transfer.running && transfer.cancelled;
    }

    /** What went wrong in the last download; empty if nothing did. */
    public String failure(OfflineModel model) {
        Transfer transfer = TRANSFERS.get(file(model));
        return transfer == null ? "" : transfer.failure;
    }

    /** Starts or resumes a download in the background; a running one is left alone. */
    public void download(final OfflineModel model) {
        if (downloading(file(model))) {
            // Looking at the disk now would only leave a count that is outdated when it ends.
            return;
        }
        long present = scan(model).bytes;
        final Transfer transfer = begin(file(model));
        if (transfer == null) {
            return;
        }
        transfer.bytes = present;
        scans.remove(model);
        Thread worker = new Thread(() -> {
            try {
                carryOut(transfer, (progress, cancelled) -> installer.install(model, progress, cancelled));
            } catch (InterruptedException | IOException | RuntimeException ended) {
                // The transfer knows why; what has arrived stays for the next time.
            }
        }, "universal-translator-model-download");
        // Leaving the game must not wait for a gigabyte; the partial file is resumed.
        worker.setDaemon(true);
        worker.start();
    }

    public void cancel(OfflineModel model) {
        Transfer transfer = TRANSFERS.get(file(model));
        if (transfer != null) {
            transfer.cancelled = true;
        }
    }

    /** Deletes the model with everything stored beside it. @return false when some of it is left */
    public boolean delete(OfflineModel model) {
        if (downloading(file(model))) {
            return false;
        }
        TRANSFERS.remove(file(model));
        scans.remove(model);
        try {
            for (Path stored : stored(model)) {
                Files.deleteIfExists(stored);
            }
            return true;
        } catch (IOException | RuntimeException inUse) {
            return false;
        }
    }

    /** The directory that holds the models, created if there is none yet. */
    public Path folder() throws IOException {
        return Files.createDirectories(root.resolve(OfflineModel.DIRECTORY));
    }

    private Path file(OfflineModel model) {
        return model.file(root);
    }

    private Scan scan(OfflineModel model) {
        long now = System.nanoTime();
        Scan scan = scans.get(model);
        if (scan != null && now - scan.at < SCAN_NANOS) {
            return scan;
        }
        scan = new Scan();
        scan.at = now;
        scan.state = State.ABSENT;
        try {
            for (Path stored : stored(model)) {
                scan.bytes += Files.size(stored);
            }
            Path file = file(model);
            if (Files.isRegularFile(file) && Files.size(file) == model.expectedBytes()) {
                scan.state = State.INSTALLED;
            } else if (scan.bytes > 0L) {
                scan.state = State.PARTIAL;
            }
        } catch (IOException | RuntimeException changing) {
            // Something else is writing there; the next look finds out.
        }
        scans.put(model, scan);
        return scan;
    }

    /** The model first, then its partial download and the records of its verification. */
    private List<Path> stored(OfflineModel model) throws IOException {
        Path file = file(model);
        List<Path> found = new ArrayList<Path>();
        if (!Files.isDirectory(file.getParent())) {
            return found;
        }
        try (DirectoryStream<Path> entries = Files.newDirectoryStream(file.getParent())) {
            for (Path entry : entries) {
                String name = entry.getFileName().toString();
                if (name.equals(model.modelFile())) {
                    found.add(0, entry);
                } else if (name.startsWith(model.modelFile() + ".")) {
                    found.add(entry);
                }
            }
        }
        return found;
    }
}
