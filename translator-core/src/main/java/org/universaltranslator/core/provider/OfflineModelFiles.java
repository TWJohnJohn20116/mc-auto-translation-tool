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
 * <p>A download belongs to the game and not to the screen that started it, so it goes on after the
 * screen is closed and the next screen shows it again. An instance is used by one thread.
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

    private static final class Transfer {
        private volatile boolean running = true;
        private volatile boolean cancelled;
        private volatile long bytes;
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
            return;
        }
        final Transfer transfer = new Transfer();
        transfer.bytes = scan(model).bytes;
        TRANSFERS.put(file(model), transfer);
        scans.remove(model);
        Thread worker = new Thread(() -> {
            try {
                installer.install(model, (done, total) -> transfer.bytes = done, () -> transfer.cancelled);
            } catch (InterruptedException stopped) {
                // Cancelled by the player; what has arrived stays for the next time.
            } catch (Exception error) {
                String message = error.getMessage();
                transfer.failure = message == null || message.trim().isEmpty()
                        ? error.getClass().getSimpleName() : message;
            } finally {
                transfer.running = false;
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
