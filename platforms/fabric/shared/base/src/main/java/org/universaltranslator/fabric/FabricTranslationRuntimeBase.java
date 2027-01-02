package org.universaltranslator.fabric;

import org.universaltranslator.core.RenderTranslationSession;
import org.universaltranslator.core.MinecraftContentScope;
import org.universaltranslator.core.HomeQuickSettingsState;
import org.universaltranslator.core.TargetLanguage;
import org.universaltranslator.core.PersistentTranslationCache;
import org.universaltranslator.core.TextKind;
import org.universaltranslator.core.TextProgress;
import org.universaltranslator.core.TranslationCache;
import org.universaltranslator.core.TranslationProvider;
import org.universaltranslator.core.TranslationProviderStatus;
import org.universaltranslator.core.TranslationDiagnosticsSnapshot;
import org.universaltranslator.core.TranslationStore;
import org.universaltranslator.core.TranslationTextColor;
import org.universaltranslator.core.RecentUserText;
import org.universaltranslator.core.ShutdownBudget;
import org.universaltranslator.core.StoredTranslations;
import org.universaltranslator.core.TranslationResult;
import org.universaltranslator.core.TranslationStatusLocalizer;
import org.universaltranslator.core.DiagnosticsLogExporter;
import org.universaltranslator.core.DebugLog;
import org.universaltranslator.core.ui.UiAppearance;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The translation runtime every Fabric tree shares.
 *
 * <p>This class used to exist seven times, once per Minecraft generation. The copies differed in
 * exactly six lines: how the client is found, how the current screen / connection / session name /
 * server address are read, and how the tab list is walked. Everything else — the provider build
 * ordering, the background reaper, the player-name snapshot, the outgoing queue — was byte
 * identical. Each generation now extends this class and answers those six questions; its
 * {@code FabricTranslationRuntime} keeps the same static entry points, so no call site changed.
 *
 * <p>The seam methods take and return {@code Object}/{@code String} on purpose: this file may not
 * mention {@code MinecraftClient}, {@code Minecraft}, {@code Screen} or any other mapped type, or
 * it could not be compiled for all seven trees at once.
 */
public abstract class FabricTranslationRuntimeBase {
    private static final long PLAYER_NAME_SNAPSHOT_MILLIS = 5_000L;
    // Match ProtectedText's bounded literal limit so large network lobbies do not silently
    // drop names after the first few tab-list pages.
    private static final int MAX_PROTECTED_PLAYER_NAMES = 1_000;

    private volatile RenderTranslationSession session;
    private volatile FabricConfig activeConfig;
    /** Also there while translation is off, because the file can be tidied up then as well. */
    private volatile StoredTranslations storedTranslations;
    /**
     * Settings snapshot the render hooks read.
     *
     * <p>Published by {@link #initialize} and read from the render thread, so it is a volatile field
     * instead of a value rebuilt under the instance monitor: {@code initialize} holds that monitor
     * for the whole provider build, and a render hook waiting behind it is a visible frame hitch on
     * every settings save and F8 toggle.
     */
    private volatile HomeQuickSettingsState cachedHome;
    private volatile TranslationProvider activeProvider;
    private volatile List<String> protectedPlayerNames = Collections.emptyList();
    private volatile long protectedPlayerNamesExpireAt;

    /** Guards the player-name refresh so a burst of render-thread lookups rebuilds once per window. */
    private final AtomicBoolean playerNameRefresh = new AtomicBoolean();
    private final RecentUserText recentUserText = new RecentUserText();
    /**
     * True once something was remembered in {@link #recentUserText} and until the next reset.
     *
     * <p>{@code shouldPreserve} is synchronized and normalizes its argument, and the render path asks
     * it about every drawn string two to four times per frame. The queue is empty for almost every
     * frame of a normal session — it only fills after the player types a line, and then only for
     * thirty minutes — so the render path checks this flag first and never enters the monitor in the
     * common case. Written before the queue is touched and cleared with it, so a stale {@code true}
     * can only cost one lookup, never a missing match.
     */
    private volatile boolean recentUserTextPresent;
    /**
     * The instance that published the live session, for the static fast path the render bridge uses.
     *
     * <p>{@code RenderedTextBridge} is a static class that cannot reach whichever runtime the
     * generation-specific entry points built, and the bridge runs for every drawn line of every
     * frame — including the frames where translation is switched off. One process runs one client,
     * so a single published instance is enough; {@link #shutdown()} clears it.
     */
    private static volatile FabricTranslationRuntimeBase activeRuntime;
    /**
     * Volatile because {@link #translateOutgoing} no longer holds the instance monitor: a chat line
     * must not queue behind the provider build {@link #initialize} performs under that monitor.
     */
    private volatile CompletableFuture<Void> outgoingTail = CompletableFuture.completedFuture(null);
    /** Guards the {@link #outgoingTail} hand-off; never held across provider work. */
    private final Object outgoingLock = new Object();
    /** Teardowns queued but not finished; caps the reaper's backlog (see {@link #closeInBackground}). */
    private static final AtomicInteger PENDING_TEARDOWNS = new AtomicInteger();
    /** Backlog the reaper accepts before the caller performs the teardown itself. */
    private static final int MAX_PENDING_TEARDOWNS = 2;
    // A single daemon thread serializes the teardown of replaced sessions: at most one reaper
    // thread exists no matter how often the configuration is switched, and two replaced sessions
    // can never tear down concurrently. Threads are created lazily, so a client that never switches
    // pays nothing, and the daemon flag keeps the reaper from holding the JVM open.
    private static final ExecutorService SESSION_REAPER = Executors.newSingleThreadExecutor(
            new ThreadFactory() {
                @Override
                public Thread newThread(Runnable runnable) {
                    Thread thread = new Thread(runnable, "universal-translator-session-reaper");
                    thread.setDaemon(true);
                    return thread;
                }
            });
    /**
     * Serializes configuration writes off the client thread.
     *
     * <p>{@code FabricConfig.save()} rewrites the whole properties file, and the F8 toggles (master
     * switch, vanilla screens, target language) called it straight from the key handler: one file
     * write per key press on the tick thread, in a directory that may live on a synced drive. One
     * daemon thread keeps the writes in press order, is created on the first toggle, and never
     * holds the JVM open.
     *
     * <p>Not {@code final}: the writer's lifetime is the class, while the {@code shutdown()} that
     * used to close it belongs to one runtime initialization. A startup that failed while the game
     * kept running therefore closed the only writer for the rest of the process, and every later
     * F8 went back to writing on the client tick thread. It is rebuilt on demand instead, exactly
     * like {@code ScreenWorkers.current()}.
     */
    private static volatile ExecutorService saveWriter;
    /** Guards the {@link #saveWriter} hand-off; never held across a write. */
    private static final Object SAVE_WRITER_LOCK = new Object();
    /**
     * Set by {@link #drainPendingSaves()} once the process is going away.
     *
     * <p>A writer built after that point would be a daemon thread nothing waits for, so writes from
     * here on happen on the caller instead of a queue that would be dropped.
     */
    private static volatile boolean savesDrained;
    /**
     * How long {@link #shutdown()} waits for a queued write; the file itself is a few hundred bytes.
     *
     * <p>Read from {@link ShutdownBudget} instead of being written here: the same number decides how
     * long a stop hook may spend on the write, and two literals in two files cannot be compared.
     */
    private static final long SAVE_WRITER_SHUTDOWN_MILLIS = ShutdownBudget.CONFIG_WRITE_MILLIS;
    /** How long the settings screen's Save waits for its own write before resuming the frame. */
    private static final long SAVE_WRITER_WAIT_MILLIS = 500L;

    protected FabricTranslationRuntimeBase() {
    }

    /** The screen the client is showing, or {@code null}. */
    protected abstract Object currentScreen();

    /**
     * True for a game screen whose text must stay as it is, such as the language list: each
     * language is named in itself so that its speakers can find it.
     */
    protected boolean keepsOriginalText(Object screen) {
        return false;
    }

    /** True while the local player is typing in a chat field. */
    protected abstract boolean isLocalChatInput(String text);

    /** True while a server connection exists. */
    protected abstract boolean hasConnection();

    /** The local player's name, or {@code null} when there is no session yet. */
    protected abstract String localPlayerName();

    /** The address of the server being played on, or {@code null} in single player. */
    protected abstract String serverAddress();

    /** Every name in the tab list. Only called when player names must be protected. */
    protected abstract Iterable<String> onlinePlayerNames();

    /**
     * Installs a replacement configuration without blocking the caller on the teardown of the one
     * it replaces.
     *
     * <p>Build first: the replacement provider, store and session are constructed before any live
     * field is touched, so a construction failure (a rejected provider configuration, an unreadable
     * cache path) leaves the previous session fully usable. The old order shut the previous session
     * down first, so failing halfway left the client with no translation at all.
     *
     * <p>Swap second: {@code session}, {@code activeConfig} and {@code activeProvider} are replaced
     * together under the instance monitor. The previous session keeps serving every lookup until
     * that instant, so switching costs no translation gap.
     *
     * <p>Close the replaced session in the background: {@code close()} interrupts the workers and
     * then waits up to five seconds for one parked in a provider read, and running that on the
     * client tick thread is what froze the game for hundreds of milliseconds to several seconds on
     * every F8 toggle and settings save.
     */
    void initialize(FabricConfig config) throws IOException {
        // The monitor covers the build and the swap, and is released before the replaced session is
        // handed over: closeInBackground() performs that teardown on this thread once the reaper's
        // backlog is at its cap, and close() waits up to five seconds, so holding the monitor across
        // it queued every other initialize() and toggleHome*() caller behind that wait.
        RenderTranslationSession replaced = swap(config);
        closeInBackground(replaced);
    }

    /** Builds the replacement, publishes it, and answers the session it displaced. */
    private synchronized RenderTranslationSession swap(FabricConfig config) throws IOException {
        // Build the replacement without touching session/activeConfig/activeProvider: if anything
        // here throws, the caller still has the previous, fully working session.
        TranslationProvider createdProvider = null;
        RenderTranslationSession created = null;
        TranslationStore store = config.diskCache
                ? PersistentTranslationCache.shared(config.cacheFile, 10_000)
                : new TranslationCache(10_000);
        if (config.enabled) {
            TranslationProvider provider = config.createProvider();
            try {
                // Record the provider before the session is built around it: a failure must not
                // orphan a provider that may already hold resources.
                createdProvider = provider;
                // The offline llama.cpp server is single threaded, so it always gets one worker no
                // matter what the configuration asks for.
                int workers = provider.id().contains("offline-llama:") ? 1 : config.translationWorkers();
                created = new RenderTranslationSession(
                        provider, TargetLanguage.AUTO, config.targetLanguage, store, workers, config.displayMode,
                        config.translateEnglishOnly);
                created.setBlockedKeywords(config.blockedKeywords);
                created.setProtectedLiteralsSupplier(this::playerNameSnapshot);
            } catch (Throwable buildFailure) {
                // The session was never handed to anyone and its own close() needs a live provider,
                // so the provider is what has to be released here. TranslationProvider does not
                // declare close(); the providers that own resources expose it via AutoCloseable.
                if (createdProvider instanceof AutoCloseable) {
                    try {
                        ((AutoCloseable) createdProvider).close();
                    } catch (Throwable closeFailure) {
                        // Keep the build failure as the one the caller sees (F8 and
                        // applyHomeSettings recover from it) and record the teardown failure as
                        // suppressed information instead of letting it replace the original.
                        buildFailure.addSuppressed(closeFailure);
                    }
                }
                throw buildFailure;
            }
        }
        // Swap last, in one synchronized block. The replaced session is captured in a local
        // variable because the field no longer refers to it after the next three assignments.
        RenderTranslationSession replaced = session;
        activeConfig = config;
        activeProvider = createdProvider;
        session = created;
        storedTranslations = new StoredTranslations(store, created);
        cachedHome = homeSettingsState(config);
        protectedPlayerNames = Collections.emptyList();
        protectedPlayerNamesExpireAt = 0L;
        recentUserText.clear();
        recentUserTextPresent = false;
        // A new configuration points at a different model and cache file, so the cached sizes are
        // meaningless for it: let the next diagnostics snapshot read them again, and re-resolve the
        // model path instead of rebuilding it on every diagnostics call.
        cachedBytesExpireAt = 0L;
        cachedModelFile = config.offlineModel.file(config.offlineDirectory);
        diagnosticsSnapshot = null;
        activeRuntime = this;
        synchronized (outgoingLock) {
            outgoingTail = CompletableFuture.completedFuture(null);
        }
        // A session that starts after a shutdown gets its background writer back, even in the rare
        // process that initialized, shut down and initialized again.
        savesDrained = false;
        return replaced;
    }

    /**
     * Hands a replaced session to the shared reaper so its teardown never runs on the caller's
     * thread. {@link #shutdown()} stays synchronous on purpose: it runs while the game is closing,
     * where blocking is free, and it closes whichever session is current at that moment, which is
     * never one that was already handed to the reaper.
     *
     * <p>The reaper is a single unbounded queue, so a burst of switches — holding F8 down, or a
     * HUD drag that re-initializes several times a second — used to queue one live session with its
     * thread pool and caches per press, each worth up to five seconds of teardown. A replaced
     * session is therefore retired without waiting for its workers, so one queued teardown is cheap
     * and the queue drains as fast as the switches arrive; past {@link #MAX_PENDING_TEARDOWNS} the
     * caller performs that same bounded teardown itself, without the instance monitor held, instead
     * of the process growing an unbounded backlog of live sessions.
     */
    private static void closeInBackground(final RenderTranslationSession replaced) {
        if (replaced == null) {
            return;
        }
        if (PENDING_TEARDOWNS.incrementAndGet() > MAX_PENDING_TEARDOWNS) {
            try {
                // A replaced session is dropped rather than drained: waiting for its workers here is
                // what made a held-down toggle key freeze the tick.
                replaced.closeWithoutWaiting();
            } catch (Throwable ignored) {
                // Same contract as the reaper body: a teardown must never take the caller down.
            } finally {
                PENDING_TEARDOWNS.decrementAndGet();
            }
            return;
        }
        try {
            SESSION_REAPER.execute(new Runnable() {
                @Override
                public void run() {
                    try {
                        replaced.closeWithoutWaiting();
                    } catch (Throwable ignored) {
                        // A reaper must never die with a teardown still pending. The session is
                        // already unreachable from the live fields, so a failure here can only
                        // leak its resources; there is no caller left to report it to.
                    } finally {
                        PENDING_TEARDOWNS.decrementAndGet();
                    }
                }
            });
        } catch (Throwable rejected) {
            // The executor only rejects once it has been shut down, which this class never does.
            // Leaving the replaced session unclosed still beats blocking the caller.
            PENDING_TEARDOWNS.decrementAndGet();
        }
    }

    /**
     * True when one of this mod's own screens is open.
     *
     * <p>Those screens must never translate their own labels, so every render path asks this. It
     * takes {@code Object} on purpose: the accessor is {@code screen}, {@code currentScreen} or
     * {@code gui.screen()} depending on the Minecraft version, and none of them needs a cast.
     */
    private static boolean isTranslatorScreen(Object screen) {
        return screen instanceof UniversalTranslatorConfigScreen
                || screen instanceof UniversalTranslatorDiagnosticsScreen
                || screen instanceof TranslatorSubScreen;
    }

    /**
     * True when a render-time lookup can produce a translation at all right now.
     *
     * <p>A coarse, allocation-free answer for the hooks that have to do real work before they can
     * ask {@link #translateForRender}: flattening an {@code OrderedText} into a string costs three
     * allocations per call, and the hooks run for every drawn line whether translation is enabled
     * or not. This is only ever a fast path — the kind-by-kind and per-screen decisions stay in
     * {@code translateForRender}.
     */
    public static boolean renderTranslationEnabled() {
        FabricTranslationRuntimeBase runtime = activeRuntime;
        if (runtime == null) {
            return false;
        }
        FabricConfig config = runtime.activeConfig;
        return runtime.session != null && config != null && config.enabled;
    }

    /** What the provider says about itself, without the failures of single texts {@link #status()} adds. */
    static String engineStatus() {
        FabricTranslationRuntimeBase runtime = activeRuntime;
        TranslationProvider provider = runtime == null ? null : runtime.activeProvider;
        return provider instanceof TranslationProviderStatus
                ? ((TranslationProviderStatus) provider).status() : "";
    }

    /** The translations of the running game, for the settings screen. */
    static StoredTranslations storedTranslations() {
        FabricTranslationRuntimeBase runtime = activeRuntime;
        StoredTranslations stored = runtime == null ? null : runtime.storedTranslations;
        return stored == null ? new StoredTranslations(new TranslationCache(1), null) : stored;
    }

    /** What is going on with a text {@link #translateForRender} just handed back unchanged. */
    static TextProgress renderProgress(String original, TextKind kind) {
        FabricTranslationRuntimeBase runtime = activeRuntime;
        RenderTranslationSession active = runtime == null ? null : runtime.session;
        return active == null ? TextProgress.NONE : active.progress(original, kind);
    }

    String translateForRender(String original, TextKind kind) {
        RenderTranslationSession active = session;
        FabricConfig config = activeConfig;
        if (active == null || config == null || !config.allows(kind)) {
            return original;
        }
        // One screen read for both checks: this method runs two to four times for every drawn line
        // of every frame, and each extra {@code currentScreen()} is a field read per string.
        Object screen = currentScreen();
        if ((!config.translateVanilla && kind == TextKind.OTHER
                && MinecraftContentScope.isVanillaScreen(screen))
                || isTranslatorScreen(screen)
                || keepsOriginalText(screen)
                || isLocalChatInput(original)
                || (recentUserTextPresent && recentUserText.shouldPreserve(original))) {
            return original;
        }
        return active.lookup(original, kind);
    }

    void shutdown() {
        RenderTranslationSession active;
        synchronized (this) {
            active = session;
            session = null;
            activeProvider = null;
            protectedPlayerNames = Collections.emptyList();
            protectedPlayerNamesExpireAt = 0L;
            recentUserText.clear();
            recentUserTextPresent = false;
            // Everything the render hooks and the diagnostics screen read is part of the session: a
            // snapshot left behind after this point showed the HUD, the status line and the diagnostics
            // export the state of a translation that is no longer running.
            activeConfig = null;
            storedTranslations = null;
            cachedHome = null;
            cachedModelFile = null;
            cachedModelBytes = -1L;
            cachedCacheBytes = -1L;
            cachedBytesExpireAt = 0L;
            diagnosticsSnapshot = null;
            if (activeRuntime == this) {
                activeRuntime = null;
            }
            synchronized (outgoingLock) {
                outgoingTail = CompletableFuture.completedFuture(null);
            }
        }
        // The two waits below are bounded but long: a queued write gets two seconds and a session close
        // up to five for a worker parked in a provider read. They run outside the instance monitor
        // because initialize() -- called from the render thread on a settings change or an F8 press --
        // takes that same monitor, and holding it for the whole teardown froze one frame for up to
        // seven seconds whenever a shutdown overlapped a settings change.
        // Wait for a queued configuration write before the process goes away: the writer thread is a
        // daemon, so nothing else would finish it and the file could be left half written. The write
        // is a few hundred bytes, and this is the game-closing path, not a per-frame one. Drained
        // before the session: close() blocks for up to five seconds on a worker parked in a provider
        // read, and a queued save behind it never finishes inside the shutdown hook's own budget.
        drainSaveWriter();
        if (active != null) {
            active.close();
        }
    }

    private List<String> playerNameSnapshot() {
        long now = System.currentTimeMillis();
        List<String> snapshot = protectedPlayerNames;
        if (now < protectedPlayerNamesExpireAt) {
            return snapshot;
        }
        // Refreshed outside the instance monitor: the coordinator asks for this on every submitted
        // string, so the render thread reaches it for every new line, and initialize() holds that
        // monitor for the whole provider build. One refresher per window is enough; the rest keep
        // using the published snapshot, which only decides which names are excluded.
        if (!playerNameRefresh.compareAndSet(false, true)) {
            return snapshot;
        }
        // Built on the calling thread, which is the client thread: the tab list, the session and the
        // server entry are client-thread state, and dispatching the walk to the reaper raced with the
        // client editing the same tab list. Past the first window every refresh used to be dispatched
        // there, and when one threw — a concurrent modification, a null profile — the expiry stamp
        // was left behind, so the next submitted string queued another task, and another after it,
        // behind the session teardowns on that same single reaper thread.
        try {
            return refreshPlayerNames(now);
        } catch (Throwable ignored) {
            // The previous snapshot stays published, and the walk below already pushed its window
            // out, so this failure cannot turn into one retry per drawn string.
            return snapshot;
        } finally {
            playerNameRefresh.set(false);
        }
    }

    private List<String> refreshPlayerNames(long now) {
        try {
            boolean protectPlayerNames = activeConfig == null || !activeConfig.translatePlayerNames;
            if (!hasConnection()) {
                protectedPlayerNames = Collections.emptyList();
            } else {
                // Hash-set dedup keeps this O(n); the old linear scan was O(n^2) on the
                // render thread with up to MAX_PROTECTED_PLAYER_NAMES tab-list entries.
                LinkedHashSet<String> names = new LinkedHashSet<String>();
                if (protectPlayerNames) {
                    addProtectedLiteral(names, localPlayerName());
                }
                addProtectedLiteral(names, serverAddress());
                if (protectPlayerNames) {
                    for (String name : onlinePlayerNames()) {
                        if (names.size() >= MAX_PROTECTED_PLAYER_NAMES) {
                            break;
                        }
                        addProtectedLiteral(names, name);
                    }
                }
                protectedPlayerNames = Collections.unmodifiableList(new ArrayList<String>(names));
            }
            return protectedPlayerNames;
        } finally {
            // Advanced on the failure path too: the previous snapshot keeps being published, which is
            // the whole reason a failed walk is allowed to be silent.
            protectedPlayerNamesExpireAt = now + PLAYER_NAME_SNAPSHOT_MILLIS;
        }
    }

    private static void addProtectedLiteral(Set<String> values, String value) {
        if (value == null) {
            return;
        }
        String normalized = value.trim();
        if (!normalized.isEmpty() && normalized.length() <= 255
                && values.size() < MAX_PROTECTED_PLAYER_NAMES && !values.contains(normalized)) {
            values.add(normalized);
        }
    }

    String status() {
        RenderTranslationSession active = session;
        TranslationProvider provider = activeProvider;
        String providerStatus = provider instanceof TranslationProviderStatus
                ? ((TranslationProviderStatus) provider).status() : "";
        // The offline provider already has the specific startup diagnostic. Prefer it over the
        // session's generic wrapper so one failure cannot alternate between two chat messages.
        // The classification is shared with every other platform instead of matching one Chinese
        // prefix: the offline engine reports several startup failures, and a wording change here
        // turned "the engine did not start" into a healthy green status.
        if (TranslationStatusLocalizer.isFailure(providerStatus)) {
            return providerStatus;
        }
        if (active != null && !active.lastFailureStatus().isEmpty()) {
            return active.lastFailureStatus();
        }
        return providerStatus;
    }

    /**
     * File sizes the diagnostics snapshot reports, refreshed at most once a second.
     *
     * <p>Both values are two {@code stat} calls each ({@code isRegularFile} then {@code size}), and
     * the snapshot is built on whichever thread asked for it — which is the render thread while the
     * diagnostics screen is open. Cached because a two-line read-out does not need a live file
     * system: the numbers are display-only, and a second of staleness is invisible next to the cost
     * of blocking a frame on a network drive.
     */
    private static final long FILE_SIZE_CACHE_MILLIS = 1_000L;
    /**
     * How long one diagnostics snapshot is reused.
     *
     * <p>The diagnostics screen asks for this on every frame, and each build calls {@code status()}
     * — which asks the provider — plus the file-size cache. A quarter of a second is invisible on a
     * read-out that only changes when a translation fails, and it turns sixty snapshots per second
     * into four.
     */
    private static final long DIAGNOSTICS_CACHE_MILLIS = 250L;
    private volatile long cachedModelBytes = -1L;
    private volatile long cachedCacheBytes = -1L;
    private volatile long cachedBytesExpireAt;
    /** Model file path resolved once per configuration; {@code resolve()} allocated a {@code Path} per frame. */
    private volatile Path cachedModelFile;
    private volatile TranslationDiagnosticsSnapshot diagnosticsSnapshot;
    private volatile long diagnosticsSnapshotAtMillis;

    TranslationDiagnosticsSnapshot diagnostics() {
        FabricConfig config = activeConfig;
        TranslationProvider provider = activeProvider;
        if (config == null) {
            return new TranslationDiagnosticsSnapshot(
                    false, "", "", "", null, false, false, -1L, -1L, "");
        }
        long now = System.currentTimeMillis();
        TranslationDiagnosticsSnapshot cached = diagnosticsSnapshot;
        if (cached != null && now - diagnosticsSnapshotAtMillis < DIAGNOSTICS_CACHE_MILLIS) {
            return cached;
        }
        if (now >= cachedBytesExpireAt) {
            Path modelFile = cachedModelFile;
            if (modelFile == null) {
                modelFile = config.offlineModel.file(config.offlineDirectory);
                cachedModelFile = modelFile;
            }
            cachedModelBytes = fileSize(modelFile);
            cachedCacheBytes = fileSize(config.cacheFile);
            cachedBytesExpireAt = now + FILE_SIZE_CACHE_MILLIS;
        }
        TranslationDiagnosticsSnapshot built = new TranslationDiagnosticsSnapshot(
                config.enabled,
                config.provider,
                provider == null ? "" : provider.id(),
                config.targetLanguage,
                config.offlineModel,
                config.offlineAutoDownload,
                config.diskCache,
                cachedModelBytes,
                cachedCacheBytes,
                status());
        diagnosticsSnapshot = built;
        diagnosticsSnapshotAtMillis = now;
        return built;
    }

    Path exportDiagnostics(List<String> localizedLines) throws IOException {
        FabricConfig config = activeConfig;
        if (config == null) {
            throw new IOException("Settings have not been loaded");
        }
        return DiagnosticsLogExporter.export(
                config.offlineDirectory.getParent().resolve("universal-translator-diagnostics"),
                localizedLines);
    }

    private static long fileSize(Path file) {
        try {
            return Files.isRegularFile(file) ? Files.size(file) : -1L;
        } catch (IOException ignored) {
            return -1L;
        }
    }

    List<String> translateLinesForRender(List<String> originals, TextKind kind) {
        RenderTranslationSession active = session;
        FabricConfig config = activeConfig;
        Object screen = currentScreen();
        if (active == null || config == null || !config.allows(kind)
                || isTranslatorScreen(screen)
                || keepsOriginalText(screen)
                || TranslationRenderContext.isTextInput()) {
            // The same read-only answer the core hands back. A bridge that renders with translation on
            // and then off must not see the list become editable: the first set/sort/add that works in
            // one state throws UnsupportedOperationException in the other, once per frame.
            return originals == null ? null : Collections.unmodifiableList(originals);
        }
        return active.lookupLines(originals, kind);
    }

    TranslationTextColor translatedTextColor() {
        FabricConfig config = activeConfig;
        return config == null ? TranslationTextColor.ORIGINAL : config.translatedTextColor;
    }

    void protectOutgoingMessage(String message) {
        // Commands and blank lines are never echoed as chat, so queueing them bought nothing and
        // cost a lot: one "{@code /gamemode c}" kept the "something was remembered" flag set for
        // thirty minutes, which put every drawn string of every frame through the queue's monitor.
        if (message == null || message.trim().isEmpty() || message.startsWith("/")) {
            return;
        }
        // Set before the queue: a render hook that reads the flag after this point either sees the
        // entry or pays one lookup, never the other way round.
        recentUserTextPresent = true;
        recentUserText.remember(message);
    }

    boolean shouldTranslateOutgoing(String message) {
        FabricConfig config = activeConfig;
        return session != null && config != null && config.enabled && config.translateOutgoing
                && message != null && !message.trim().isEmpty() && !message.startsWith("/");
    }

    /**
     * Starts an outgoing translation and chains it behind the previous one for completion order.
     *
     * <p>The request itself starts here, on the calling (client) thread: {@code translateInteractive}
     * captures the tab-list and server literals while it runs, and those must not be read from a
     * worker. {@code outgoingTail} therefore orders the resulting futures, not the requests — a burst
     * of chat lines does occupy several provider slots at once, and what the chain guarantees is that
     * the completions are delivered in the order the lines were typed. The previous comment claimed
     * the requests were serialized, which sent anyone debugging provider load in the wrong direction.
     *
     * <p>Deliberately not {@code synchronized}: {@link #initialize} holds the instance monitor for
     * the whole provider build — minutes for a cold offline engine — and a chat line waiting behind
     * that lock reached the server late instead of immediately. Only the tail hand-off is guarded.
     */
    CompletableFuture<TranslationResult> translateOutgoing(String message) {
        final RenderTranslationSession active = session;
        final FabricConfig config = activeConfig;
        if (active == null || config == null || !shouldTranslateOutgoing(message)) {
            return CompletableFuture.completedFuture(TranslationResult.unchanged(message));
        }
        recentUserTextPresent = true;
        recentUserText.remember(message);
        // Capture the tab-list/server literals on Minecraft's calling thread. The translation
        // itself may finish on a worker, but must not inspect client network state there.
        CompletableFuture<TranslationResult> translated = active.translateInteractive(
                message, TextKind.CHAT, config.outgoingTargetLanguage, false,
                config.streamOutgoing);
        synchronized (outgoingLock) {
            CompletableFuture<TranslationResult> next = outgoingTail
                    .handle((ignored, failure) -> null)
                    .thenCompose(ignored -> translated);
            outgoingTail = next.handle((ignored, failure) -> null);
            return next;
        }
    }

    /**
     * Settings snapshot for the render hooks, taken without entering the instance monitor.
     *
     * <p>The HUD reads this five times per frame, so it must not be {@code synchronized}: the build
     * that publishes it ({@link #initialize}) holds that monitor for the whole provider
     * construction. The fallback only runs before the first {@code initialize}, when no HUD exists
     * yet, and reads the same {@code activeConfig} the previous synchronized body read.
     */
    public HomeQuickSettingsState homeSettings() {
        HomeQuickSettingsState snapshot = cachedHome;
        return snapshot == null ? homeSettingsState(activeConfig) : snapshot;
    }

    public synchronized HomeQuickSettingsState toggleHomeEnabled() throws Exception {
        FabricConfig current = requireActiveConfig();
        return applyHomeSettings(current, current.withHomeSettings(
                !current.enabled, current.translateVanilla, current.targetLanguage));
    }

    public synchronized HomeQuickSettingsState toggleHomeVanilla() throws Exception {
        FabricConfig current = requireActiveConfig();
        return applyHomeSettings(current, current.withHomeSettings(
                current.enabled, !current.translateVanilla, current.targetLanguage));
    }

    public synchronized HomeQuickSettingsState cycleHomeTargetLanguage() throws Exception {
        FabricConfig current = requireActiveConfig();
        return applyHomeSettings(current, current.withHomeSettings(
                current.enabled, current.translateVanilla,
                TargetLanguage.nextPreset(current.targetLanguage)));
    }

    /**
     * The active configuration, or {@code null} before the first load.
     *
     * <p>The diagnostics screen edits the prompt, debug-log and statistics settings, so it needs the
     * same config object the rest of the runtime already holds. Returning it here keeps the
     * runtime's own API unchanged for every other caller.
     */
    FabricConfig diagnosticsConfig() {
        return activeConfig;
    }

    /**
     * The live snapshot the settings screen and the F8 toggle build on.
     *
     * <p>Both used to call {@code FabricConfig.load(...)}, which creates a directory, stats the
     * file, parses it, applies the POSIX restriction (an exception path on Windows), attaches the
     * statistics file and reconfigures the debug log — straight on the client thread, once per
     * settings key press. The runtime already holds exactly this snapshot, and it is the one that
     * was last written, so reading it cannot resurrect an older value either.
     */
    FabricConfig currentConfig() {
        return activeConfig;
    }

    private FabricConfig requireActiveConfig() {
        FabricConfig current = activeConfig;
        if (current == null) {
            throw new IllegalStateException("Translation settings are not loaded");
        }
        return current;
    }

    private HomeQuickSettingsState applyHomeSettings(
            FabricConfig previous,
            FabricConfig updated
    ) throws Exception {
        boolean runtimeChanged = false;
        try {
            if (updated.enabled) {
                updated.validateProviderConfiguration();
            }
            runtimeChanged = true;
            initialize(updated);
            saveInBackground(updated);
            return homeSettingsState(updated);
        } catch (Exception failure) {
            if (runtimeChanged) {
                try {
                    initialize(previous);
                } catch (Exception restoreFailure) {
                    failure.addSuppressed(restoreFailure);
                }
            }
            throw failure;
        }
    }

    /**
     * Writes one configuration on the save writer instead of the calling thread.
     *
     * <p>Called from the F8 handlers, which run on the client tick: the file write itself is small,
     * but it re-reads the properties file first and lands in the player's config directory, and the
     * runtime has already switched to the new configuration by this point, so the write can happen
     * a moment later without changing what the player sees.
     *
     * <p>The settings screen's Save goes through this method too, so the two writers that can touch
     * the same file share one thread and therefore one order: a queued F8 snapshot can no longer
     * land after a newer Save of the whole form.
     *
     * <p>Once the process is shutting down, the write happens here instead, so no save is ever
     * dropped.
     */
    static void saveInBackground(FabricConfig config) {
        if (savesDrained) {
            writeConfig(config);
            return;
        }
        try {
            saveWriter().execute(new Runnable() {
                @Override
                public void run() {
                    writeConfig(config);
                }
            });
        } catch (RejectedExecutionException shuttingDown) {
            writeConfig(config);
        }
    }

    /**
     * Applies and stores a new look of the self-drawn screens.
     *
     * <p>Only the configuration object is replaced. Going through {@link #initialize} would rebuild
     * the translation session, which for the offline engine means loading the model again.
     */
    static void updateAppearance(UiAppearance appearance) {
        FabricTranslationRuntimeBase runtime = activeRuntime;
        FabricConfig current = runtime == null ? null : runtime.activeConfig;
        if (current == null) {
            return;
        }
        FabricConfig updated = current.withAppearance(appearance);
        runtime.activeConfig = updated;
        saveInBackground(updated);
    }

    /** The current writer, rebuilt when a previous {@code shutdown()} closed the one before it. */
    private static ExecutorService saveWriter() {
        ExecutorService writer = saveWriter;
        if (writer != null && !writer.isShutdown()) {
            return writer;
        }
        synchronized (SAVE_WRITER_LOCK) {
            writer = saveWriter;
            if (writer == null || writer.isShutdown()) {
                writer = Executors.newSingleThreadExecutor(
                        new ThreadFactory() {
                            @Override
                            public Thread newThread(Runnable runnable) {
                                Thread thread = new Thread(runnable, "universal-translator-save-writer");
                                thread.setDaemon(true);
                                return thread;
                            }
                        });
                saveWriter = writer;
            }
            return writer;
        }
    }

    /**
     * Waits for the queued configuration writes and closes the current writer.
     *
     * <p>Runs before the session teardown on purpose: a session close can spend seconds waiting for
     * a worker parked in a provider read, and a write scheduled behind it is lost when the shutdown
     * hook's own budget runs out first.
     */
    private static void drainSaveWriter() {
        ExecutorService writer;
        synchronized (SAVE_WRITER_LOCK) {
            writer = saveWriter;
            saveWriter = null;
        }
        if (writer == null) {
            return;
        }
        writer.shutdown();
        try {
            writer.awaitTermination(SAVE_WRITER_SHUTDOWN_MILLIS, TimeUnit.MILLISECONDS);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Flushes pending configuration writes from a client's stop path, before the runtime teardown is
     * attempted.
     *
     * <p>Called on the teardown thread the stop hook joins, so the wait below is covered by that
     * join's budget: a session close that spends its whole budget on a worker parked in a provider
     * read cannot keep the write from landing, and the write cannot add an unbounded wait to the
     * hook either. After this call no writer is built again: a late save writes on the caller, which
     * is the only path that still survives the process.
     */
    static void drainPendingSaves() {
        savesDrained = true;
        drainSaveWriter();
    }

    /**
     * Writes one configuration on the save writer and waits a bounded time for it.
     *
     * <p>The settings screen's Save used to call {@code FabricConfig.save()} on the client thread
     * while the F8 toggles queued their own snapshot on the writer, so an older queued snapshot
     * could land after the newer whole-form save. Both writers now share one thread and therefore
     * one order.
     *
     * @return true only when the file is known to have been written before this call returned. A
     *         write still queued past the bounded wait and a write that failed both answer false: the
     *         caller has to say the save has not landed yet instead of announcing one that is not
     *         there, and the two cases look the same to the player for exactly that reason.
     */
    static boolean saveInBackgroundAndWait(FabricConfig config) {
        if (savesDrained) {
            return writeConfig(config);
        }
        Future<?> pending;
        try {
            pending = saveWriter().submit(new Runnable() {
                @Override
                public void run() {
                    writeConfig(config);
                }
            });
        } catch (RejectedExecutionException shuttingDown) {
            return writeConfig(config);
        }
        try {
            pending.get(SAVE_WRITER_WAIT_MILLIS, TimeUnit.MILLISECONDS);
            return true;
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException failed) {
            // writeConfig reports its own failure and never throws, so a wrapped one means the write
            // did not happen.
        } catch (TimeoutException slowDisk) {
            // Still queued in press order; the screen does not wait for a synced drive, and it does
            // not claim a write it cannot see either.
        }
        return false;
    }

    private static boolean writeConfig(FabricConfig config) {
        try {
            config.save();
            return true;
        } catch (Exception failure) {
            // The runtime keeps running the new configuration; a failed write leaves the previous
            // file in place and the next load reports it. Nothing here may reach the render thread.
            DebugLog.global().log("settings", "save-failed", failure.getClass().getSimpleName());
            return false;
        }
    }

    private static HomeQuickSettingsState homeSettingsState(FabricConfig config) {
        return config == null
                ? new HomeQuickSettingsState(false, true, TargetLanguage.SIMPLIFIED_CHINESE)
                : new HomeQuickSettingsState(
                        config.enabled, config.translateVanilla, config.targetLanguage,
                        config.hudIndicatorSettings(), config.providerLabel());
    }
}
