package org.universaltranslator.core;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.HashSet;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * File I/O, quarantine, migration and atomic write policy shared by every platform configuration.
 *
 * <p>The four platform configs historically diverged in three small ways, all preserved here as
 * explicit enum policies rather than four copies of the whole file:
 * <ul>
 *   <li>{@link Quarantine#TIMESTAMPED} (Fabric) names the backup with a timestamp and reports it to
 *       the bootstrap via {@link #lastCorruptionBackup()}; {@link Quarantine#MILLIS} (Forge) logs the
 *       failure instead. Both refuse to overwrite a file that could not be moved aside.</li>
 *   <li>{@link BoundedIntPolicy#CLAMP} (Fabric legacy) clamps out-of-range HUD integers;
 *       {@link BoundedIntPolicy#FALLBACK} (the other three) discards them.</li>
 *   <li>{@link #cacheDiskCopy} (Fabric modern and Forge) caches the file's advanced keys between
 *       rebuilds; the two legacy loaders re-read the file directly.</li>
 * </ul>
 *
 * <p>Compiled for Java 8 so the oldest Ornithe and Forge targets can mount it unchanged.
 */
public final class ConfigStore {
    public enum Quarantine {
        /** Fabric: {@code .corrupt-yyyyMMdd-HHmmss}, with the backup name reported to the bootstrap. */
        TIMESTAMPED,
        /** Forge: {@code .corrupt-<millis>}, logged via {@link DebugLog}. */
        MILLIS
    }

    public enum BoundedIntPolicy {
        CLAMP(true),
        FALLBACK(false);

        private final boolean clamp;

        BoundedIntPolicy(boolean clamp) {
            this.clamp = clamp;
        }

        public boolean clamp() {
            return clamp;
        }
    }

    private static final DateTimeFormatter CORRUPT_STAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    /** Serializes every writer of one configuration file; see {@link #save(ConfigSnapshot)}. */
    private static final ConcurrentHashMap<Path, Object> SAVE_MONITORS =
            new ConcurrentHashMap<Path, Object>();
    /** Configuration files whose damaged contents could not be moved aside. */
    private static final Set<Path> UNQUARANTINED =
            Collections.synchronizedSet(new HashSet<Path>());
    private static volatile String lastCorruptionBackup;

    /** One read of the configuration file: its parsed contents plus the stamp they were read at. */
    private static final class DiskCopy {
        final Path file;
        final long lastModified;
        final long size;
        final Properties properties;
        final long saveCount;

        DiskCopy(Path file, long lastModified, long size, long saveCount, Properties properties) {
            this.file = file;
            this.lastModified = lastModified;
            this.size = size;
            this.saveCount = saveCount;
            this.properties = properties;
        }
    }

    private static volatile DiskCopy diskCopy;
    private static volatile long saveCounter;

    private final Quarantine quarantine;
    private final BoundedIntPolicy boundedIntPolicy;
    private final boolean cacheDiskCopy;

    public ConfigStore(Quarantine quarantine, BoundedIntPolicy boundedIntPolicy,
            boolean cacheDiskCopy) {
        this.quarantine = quarantine;
        this.boundedIntPolicy = boundedIntPolicy;
        this.cacheDiskCopy = cacheDiskCopy;
    }

    public BoundedIntPolicy boundedIntPolicy() {
        return boundedIntPolicy;
    }

    /** Name of the file the last {@link #load(Path)} quarantined, or {@code null} when healthy. */
    public static String lastCorruptionBackup() {
        return lastCorruptionBackup;
    }

    /** Drops the shared copy of the file; called when the client releases its configuration. */
    public static void clearCaches() {
        diskCopy = null;
        saveCounter = 0L;
    }

    /**
     * Loads the configuration from {@code configDirectory}, creating defaults when missing,
     * quarantining unreadable files, migrating old versions and attaching statistics/debug logs.
     *
     * <p>Returns {@code null} only when the caller supplied a null directory; every real failure
     * is recovered from so the settings screen can still repair the file.
     */
    public ConfigSnapshot load(Path configDirectory) throws IOException {
        lastCorruptionBackup = null;
        Files.createDirectories(configDirectory);
        Path file = configDirectory.resolve(ConfigSnapshot.FILE_NAME);
        if (!Files.exists(file)) {
            writeFreshDefaults(file);
        }

        Properties stored = new Properties();
        boolean recovered = false;
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            stored.load(reader);
            // Readable again: whatever blocked the earlier quarantine is gone, so saves are allowed.
            UNQUARANTINED.remove(file);
        } catch (IOException | RuntimeException malformed) {
            recovered = true;
            stored = new Properties();
            String backup = quarantine == Quarantine.TIMESTAMPED
                    ? quarantineTimestamped(file)
                    : quarantineMillis(file, malformed);
            if (quarantine == Quarantine.TIMESTAMPED) {
                lastCorruptionBackup = backup;
                if (backup == null) {
                    // The damaged bytes are still the only copy of the player's settings: refuse to
                    // write over them until a load can read the file again.
                    UNQUARANTINED.add(file);
                }
                DebugLog.global().log("config-corrupt", "cause", malformed.getClass().getSimpleName(),
                        "backup", backup == null ? "" : backup);
            }
        }
        Properties properties = ConfigSnapshot.migrated(stored);
        boolean migrated = ConfigSnapshot.configVersion(stored) < ConfigSnapshot.CURRENT_VERSION;
        // Credentials still in clear are rewritten encrypted. A file from a newer version is left
        // alone: rewriting it would drop the settings this version does not know.
        if (ConfigSnapshot.configVersion(stored) <= ConfigSnapshot.CURRENT_VERSION
                && ConfigSecrets.shouldEncrypt(stored)) {
            migrated = true;
        }
        ConfigSecrets.reveal(properties);
        LocalConfigSecurity.restrictToOwner(file);
        ConfigSnapshot loaded = ConfigSnapshot.of(properties, file,
                configDirectory.resolve(PersistentTranslationCache.FILE_NAME), this);
        if (migrated && (!recovered || UNQUARANTINED.contains(file)
                || lastCorruptionBackup != null || quarantine == Quarantine.MILLIS)) {
            try {
                loaded.save();
            } catch (IOException unwritable) {
                // Reading must not require a writable directory: a launcher-managed or cloud-synced
                // configuration directory can be read-only, and failing here disabled translation
                // for the whole session over an optional write-back.
                DebugLog.global().log("config", "write", "skipped",
                        "reason", String.valueOf(unwritable.getClass().getSimpleName()));
            }
        }
        // The statistics file sits next to the configuration. Every platform passes through here at
        // startup, so no runtime has to know about statistics.
        TranslationStats.global().attach(file.resolveSibling(TranslationStats.FILE_NAME));
        DebugLog.global().configure(file.resolveSibling(DebugLog.FILE_NAME), loaded.debugLog());
        return loaded;
    }

    private static void writeFreshDefaults(Path file) throws IOException {
        Properties defaults = ConfigSnapshot.defaults();
        try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            defaults.store(writer, ConfigSnapshot.saveComment());
        }
    }

    /** Moves a damaged file aside and returns the backup name, or {@code null} on failure. */
    private static String quarantineTimestamped(Path file) {
        Path target = file.resolveSibling(file.getFileName().toString()
                + ".corrupt-" + LocalDateTime.now().format(CORRUPT_STAMP));
        try {
            Files.move(file, target, StandardCopyOption.REPLACE_EXISTING);
            return target.getFileName().toString();
        } catch (IOException | RuntimeException moveFailure) {
            return null;
        }
    }

    /** Moves a damaged file aside and logs the outcome; the caller continues on the defaults. */
    private static String quarantineMillis(Path file, Exception cause) {
        try {
            Path backup = file.resolveSibling(file.getFileName().toString()
                    + ".corrupt-" + System.currentTimeMillis());
            Files.move(file, backup, StandardCopyOption.REPLACE_EXISTING);
            DebugLog.global().log("config", "quarantined",
                    "file", String.valueOf(backup.getFileName()),
                    "reason", String.valueOf(cause.getClass().getSimpleName()));
            return backup.getFileName().toString();
        } catch (IOException | RuntimeException unquarantinable) {
            DebugLog.global().log("config", "quarantine", "failed",
                    "reason", String.valueOf(unquarantinable.getClass().getSimpleName()));
            return null;
        }
    }

    /** Reads the whole configuration file as it currently stands on disk, at most once per revision. */
    public Properties diskProperties(Path file) {
        if (file == null) {
            return null;
        }
        if (!cacheDiskCopy) {
            return readProperties(file);
        }
        long lastModified;
        long size;
        try {
            lastModified = Files.getLastModifiedTime(file).toMillis();
            size = Files.size(file);
        } catch (IOException | RuntimeException missing) {
            return null;
        }
        DiskCopy cached = diskCopy;
        long saves = saveCounter;
        // save() already drops the copy under the monitor that performs the write, so this is the
        // second line of defence rather than the first: the counter catches the reader that read the
        // entry before the drop and stat the file just after the replace.
        if (cached != null && cached.saveCount == saves && cached.file.equals(file)
                && cached.lastModified == lastModified && cached.size == size) {
            return cached.properties;
        }
        Properties stored = readProperties(file);
        if (stored == null) {
            return null;
        }
        diskCopy = new DiskCopy(file, lastModified, size, saves, stored);
        return stored;
    }

    private static Properties readProperties(Path file) {
        Properties stored = new Properties();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            stored.load(reader);
        } catch (IOException | RuntimeException malformed) {
            return null;
        }
        return stored;
    }

    /** Atomically writes {@code snapshot}, serializing concurrent writers to the same file. */
    public void save(ConfigSnapshot snapshot) throws IOException {
        Path file = snapshot.configFile;
        if (file == null) {
            throw new IOException("No configuration file to save");
        }
        if (UNQUARANTINED.contains(file)) {
            throw new IOException("The damaged configuration could not be moved aside; it is kept"
                    + " untouched at " + file.getFileName());
        }
        Path lockKey = file.toAbsolutePath();
        Object monitor;
        synchronized (SAVE_MONITORS) {
            monitor = SAVE_MONITORS.get(lockKey);
            if (monitor == null) {
                monitor = new Object();
                SAVE_MONITORS.put(lockKey, monitor);
            }
        }
        synchronized (monitor) {
            writeAtomically(snapshot);
            // What is on disk is now this snapshot, so no cached copy can be newer than it.
            diskCopy = null;
        }
    }

    private void writeAtomically(ConfigSnapshot snapshot) throws IOException {
        Path file = snapshot.configFile;
        // Merge before the generation moves. The merge read can then still be answered by the copy
        // withXxx() just built — this process has not touched the file since.
        Properties staged = snapshot.properties();
        ConfigSecrets.protect(staged, readProperties(file));
        saveCounter++;
        // Unique per attempt. Writers on the same path used to share one "<file>.tmp" name, and the
        // second writer's deleteIfExists removed the file the first one was still writing into.
        Path temporary = file.resolveSibling(
                file.getFileName().toString() + "." + UUID.randomUUID() + ".tmp");
        try {
            Files.createFile(temporary);
            LocalConfigSecurity.restrictToOwner(temporary);
            try (Writer writer = Files.newBufferedWriter(
                    temporary, StandardCharsets.UTF_8,
                    StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING)) {
                staged.store(writer, ConfigSnapshot.saveComment());
            }
            try {
                Files.move(temporary, file,
                        StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            try {
                Files.deleteIfExists(temporary);
            } catch (IOException ignored) {
                // Preserve the original save failure, if any.
            }
        }
        LocalConfigSecurity.restrictToOwner(file);
    }
}
