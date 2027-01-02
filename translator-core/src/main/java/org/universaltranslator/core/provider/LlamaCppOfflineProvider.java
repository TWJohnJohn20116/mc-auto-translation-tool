package org.universaltranslator.core.provider;

import org.universaltranslator.core.TranslationProvider;
import org.universaltranslator.core.TranslationRequest;
import org.universaltranslator.core.TranslationProviderStatus;
import org.universaltranslator.core.OfflineModel;
import org.universaltranslator.core.offline.OfflineEngineAsset;
import org.universaltranslator.core.offline.OfflineProcessSupport;
import org.universaltranslator.core.offline.SafeArchiveExtractor;
import org.universaltranslator.core.offline.VerifiedDownloader;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.ServerSocket;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/** Fully local provider using a loopback-only llama.cpp child process. */
public final class LlamaCppOfflineProvider
        implements TranslationProvider, TranslationProviderStatus, AutoCloseable {
    private static final long STARTUP_FAILURE_RETRY_MILLIS = 5L * 60L * 1000L;
    public static final String DEFAULT_MODEL_ID = OfflineModel.LITE.modelId();
    public static final String DEFAULT_MODEL_FILE = OfflineModel.LITE.modelFile();
    public static final URI DEFAULT_MODEL_URI = URI.create(
            "https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/"
                    + "872f8a96064a1242ac3a3359cad77c3042548405/" + DEFAULT_MODEL_FILE);
    public static final URI DEFAULT_MODEL_CHINA_URI = URI.create(
            "https://modelscope.cn/models/qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/master/"
                    + DEFAULT_MODEL_FILE);
    public static final long DEFAULT_MODEL_SIZE = OfflineModel.LITE.expectedBytes();
    public static final String DEFAULT_MODEL_SHA256 =
            "74a4da8c9fdbcd15bd1f6d01d621410d31c6fc00986f5eb687824e7b93d7a9db";
    public static final String QUALITY_MODEL_ID = OfflineModel.QUALITY.modelId();
    public static final String QUALITY_MODEL_FILE = OfflineModel.QUALITY.modelFile();
    public static final URI QUALITY_MODEL_URI = URI.create(
            "https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF/resolve/"
                    + "62a8d092b0a1047016f3edbd0fde387598727aa5/" + QUALITY_MODEL_FILE);
    public static final URI QUALITY_MODEL_CHINA_URI = URI.create(
            "https://modelscope.cn/models/qwen/Qwen2.5-1.5B-Instruct-GGUF/resolve/master/"
                    + QUALITY_MODEL_FILE);
    public static final long QUALITY_MODEL_SIZE = OfflineModel.QUALITY.expectedBytes();
    public static final String QUALITY_MODEL_SHA256 =
            "6a1a2eb6d15622bf3c96857206351ba97e1af16c30d7a74ee38970e434e9407e";

    /**
     * Model alias this provider passes as {@code --alias}. It is the identity a server has to prove
     * before the port it listens on is trusted: {@link #waitUntilHealthy} compares it against
     * {@code /v1/models}, so a foreign service that happens to answer {@code /health} on the reserved
     * port is not adopted as this session's engine.
     */
    private static final String LOCAL_MODEL_ALIAS = "universal-translator-local";
    /**
     * How many times a startup may pick a new port before the failure becomes a real one. Two keeps
     * a single unlucky race from costing five minutes, without turning a broken engine into a loop.
     */
    private static final int MAXIMUM_PORT_ATTEMPTS = 2;
    /**
     * Budget for proving that the healthy port really serves this provider's model.
     *
     * <p>It is a budget of its own rather than the rest of the startup deadline: a slow
     * {@code /v1/models} answer — a large model still loading its metadata, or a loaded machine —
     * used to exhaust the shared deadline and be reported as "another program owns that port".
     */
    private static final long OWN_MODEL_VERIFY_TIMEOUT_MILLIS = 30000L;
    /**
     * Longest a second worker waits for the startup another worker already owns. Installing the
     * engine takes minutes, which is exactly the case where the other lines of the first screen had
     * nothing to show.
     */
    private static final long STARTUP_WAIT_MILLIS = 5L * 60L * 1000L;
    /**
     * Longest one loopback translation request may stay silent before it is given up on.
     *
     * <p>The reply is not streamed, so the socket carries nothing at all while the model generates, and
     * this number is therefore the whole answer's time budget. The offline completion budget reaches
     * about 896 tokens and a small model on two threads writes 10–30 of them per second, so 15 s was
     * below what a long line needs: the finished answer was discarded and, with {@code api-fallback}
     * on, the same text was then sent to the cloud API.
     */
    private static final int LOCAL_READ_TIMEOUT_MILLIS = 60000;

    /**
     * Header line of the sidecar that records the last completed full-file verification
     * of an installed model. The trailing version lets a future format change invalidate
     * every older marker instead of misreading it as a valid entry.
     */
    private static final String MODEL_VERIFICATION_CACHE_HEADER =
            "universal-translator-model-verification-v1";
    /** Suffix of the sidecar written next to an installed model. */
    private static final String MODEL_VERIFICATION_CACHE_SUFFIX = ".verified";
    /** Number of lines a well-formed sidecar must contain. */
    private static final int MODEL_VERIFICATION_CACHE_LINES = 5;
    /** A sidecar is five short lines; anything larger is treated as malformed. */
    private static final long MODEL_VERIFICATION_CACHE_MAX_BYTES = 4096L;

    private final Path root;
    private final boolean autoDownload;
    private final String modelId;
    private final String modelFile;
    private final URI modelUri;
    private final URI modelChinaUri;
    private final long modelSize;
    private final String modelSha256;
    private volatile String status = "等待首次离线翻译";
    private volatile Process process;
    private volatile OpenAiChatTranslationProvider localApi;
    private volatile Thread shutdownHook;
    private volatile String progressStage = "";
    private volatile int progressPercent = -1;
    /**
     * {@link System#nanoTime()} instant before which a failed startup is not retried.
     *
     * <p>The wall clock is corrected by NTP, by the user and by a resume from sleep; a step backwards
     * pushed this instant further into the future and a step forward ended the five-minute pause early.
     * Meaningless until {@link #startupRetryScheduled} is set, because {@code nanoTime()} may start
     * below any fixed value.
     */
    private volatile long nextStartupAttemptAtNanos;
    /** Whether {@link #nextStartupAttemptAtNanos} holds an instant at all. */
    private volatile boolean startupRetryScheduled;
    private volatile String startupFailureMessage = "";
    private boolean engineRepairAttempted;
    /**
     * Guards the {@link #process} and {@link #shutdownHook} fields and the two
     * request/cancel state flags. It is deliberately separate from the instance
     * monitor: a request on the Minecraft render thread (F8 toggle or saving
     * settings) must never wait for a startup that is downloading a model or
     * polling the health endpoint for up to 90 seconds. No blocking wait may ever
     * be performed while this lock is held.
     */
    private final Object lifecycleLock = new Object();
    /**
     * Current request generation. Claiming a startup increments it, so every claim
     * gets a value that is never reused, and {@link #close()} invalidates the claim
     * in progress by incrementing it again. Because a token is never handed out
     * twice, a retiring startup can only ever clear its own claim.
     */
    private final AtomicLong requestGeneration = new AtomicLong();
    /** Token of the startup currently in progress, or -1L when none is. */
    private final AtomicLong activeStartupToken = new AtomicLong(-1L);
    /**
     * Set while a request must be abandoned and its child process reaped, either
     * because {@link #close()} cancelled the startup or because another start
     * replaced it. It is an atomic instead of a plain field because it is read by
     * the startup thread, the close thread and the shutdown hook.
     */
    private final AtomicBoolean stopRequested = new AtomicBoolean();

    public LlamaCppOfflineProvider(Path root, boolean autoDownload) {
        this(root, autoDownload, DEFAULT_MODEL_ID, DEFAULT_MODEL_FILE,
                DEFAULT_MODEL_CHINA_URI, DEFAULT_MODEL_URI, DEFAULT_MODEL_SIZE, DEFAULT_MODEL_SHA256);
    }

    public static LlamaCppOfflineProvider forModel(Path root, boolean autoDownload, String selection) {
        return forModel(root, autoDownload, OfflineModel.fromConfig(selection));
    }

    public static LlamaCppOfflineProvider forModel(
            Path root, boolean autoDownload, OfflineModel selection) {
        OfflineModel normalized = selection == null ? OfflineModel.LITE : selection;
        if (normalized == OfflineModel.LITE) {
            return new LlamaCppOfflineProvider(root, autoDownload);
        }
        if (normalized == OfflineModel.QUALITY) {
            return new LlamaCppOfflineProvider(root, autoDownload, QUALITY_MODEL_ID, QUALITY_MODEL_FILE,
                    QUALITY_MODEL_CHINA_URI, QUALITY_MODEL_URI, QUALITY_MODEL_SIZE, QUALITY_MODEL_SHA256);
        }
        throw new IllegalArgumentException("Unsupported offline model: " + normalized);
    }

    public LlamaCppOfflineProvider(
            Path root,
            boolean autoDownload,
            String modelId,
            String modelFile,
            URI modelUri,
            long modelSize,
            String modelSha256
    ) {
        this(root, autoDownload, modelId, modelFile, null, modelUri, modelSize, modelSha256);
    }

    private LlamaCppOfflineProvider(
            Path root,
            boolean autoDownload,
            String modelId,
            String modelFile,
            URI modelChinaUri,
            URI modelUri,
            long modelSize,
            String modelSha256
    ) {
        if (root == null) {
            throw new IllegalArgumentException("Offline model directory is required");
        }
        this.root = root.toAbsolutePath().normalize();
        this.autoDownload = autoDownload;
        this.modelId = requireSimpleName("model id", modelId);
        this.modelFile = requireSimpleName("model file", modelFile);
        this.modelChinaUri = modelChinaUri;
        this.modelUri = modelUri;
        this.modelSize = modelSize;
        this.modelSha256 = modelSha256;
    }

    @Override
    public String id() {
        return "offline-llama:" + modelId;
    }

    @Override
    public String status() {
        return status;
    }

    @Override
    public String translate(TranslationRequest request) throws Exception {
        try {
            // Refused before the model is started: the text does not fit the window, so there is
            // nothing a download or a startup wait could change about it.
            requireRoomToAnswer(request.getText());
            ensureRunning();
            OpenAiChatTranslationProvider api = localApi;
            if (api == null) {
                throw new IllegalStateException("Offline translation process is not ready");
            }
            status = "离线模型运行中";
            return api.translate(request);
        } catch (Exception error) {
            status = "离线翻译失败：" + safeMessage(error);
            throw error;
        }
    }

    private void ensureRunning() throws Exception {
        if (isRunning()) {
            return;
        }
        if (awaitStartupInProgress()) {
            // Another worker's startup finished and the engine it started is serving, so this line
            // uses it. Failing here is what made three of four translations of the first screen
            // report an error while the first one was still installing the engine.
            return;
        }
        final long token;
        Process stale;
        synchronized (lifecycleLock) {
            // A close() may have completed while this thread waited for the lock.
            // Observe it before starting another process.
            if (stopRequested.get()) {
                throw new IOException("离线模型已停止");
            }
            // Claim the startup so close() and the shutdown hook can interrupt it.
            // Two workers of one session must never run two servers at once, and a
            // second claim while one is in progress must not block the caller.
            if (activeStartupToken.get() >= 0L) {
                throw new IOException("离线模型正在启动中");
            }
            if (startupRetryScheduled
                    && System.nanoTime() - nextStartupAttemptAtNanos < 0L
                    && !startupFailureMessage.isEmpty()) {
                throw new IOException(startupFailureMessage);
            }
            // Claiming the startup starts a new generation, so a previous startup
            // that is still winding down can never clear this claim.
            token = requestGeneration.incrementAndGet();
            activeStartupToken.set(token);
            stale = dropProcess();
        }
        if (stale != null) {
            // Handing the child to the reaper starts a thread; keep it off the lock.
            stopProcessInBackground(stale);
        }
        try {
            startServer(token);
        } catch (Exception failure) {
            // Every failure path must stop whatever startServer left behind, including
            // the child process when the failure is an interrupt.
            stopProcessInBackgroundIfAny();
            if (failure instanceof InterruptedException) {
                Thread.currentThread().interrupt();
                throw failure;
            }
            throw failure instanceof IOException
                    ? (IOException) failure
                    : new IOException(safeMessage(failure), failure);
        } finally {
            synchronized (lifecycleLock) {
                // Retire this claim. The token is unique per startup, so this can only
                // ever clear the claim this call installed and never a newer one.
                activeStartupToken.compareAndSet(token, -1L);
            }
        }
    }

    private boolean isRunning() {
        synchronized (lifecycleLock) {
            Process child = process;
            return child != null && child.isAlive() && localApi != null;
        }
    }

    /**
     * Waits out a startup another worker is already running.
     *
     * <p>Never holds {@link #lifecycleLock}: the startup owns it for short sections only, and waiting
     * under it would deadlock both.
     *
     * @return {@code true} when that startup left the engine serving
     * @throws InterruptedException when this worker was cancelled while waiting
     */
    private boolean awaitStartupInProgress() throws InterruptedException {
        // The budget is measured on the monotonic clock: a wall-clock correction during a startup would
        // otherwise either end this wait early or keep it past its five minutes.
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(STARTUP_WAIT_MILLIS);
        while (activeStartupToken.get() >= 0L) {
            if (System.nanoTime() - deadline >= 0L) {
                return false;
            }
            Thread.sleep(100L);
            if (isRunning()) {
                return true;
            }
        }
        return isRunning();
    }

    /** Starts the server once. Never holds {@link #lifecycleLock} across a blocking wait. */
    private void startServer(long token) throws Exception {
        requireCurrentStartup(token);
        Files.createDirectories(root);
        Path server = ensureEngine(token);
        Path model = ensureModel(token);
        // A close() during a multi-hundred-megabyte download must not be turned into
        // an automatic engine repair or into a five-minute retry backoff.
        requireCurrentStartup(token);
        try {
            startServer(server, model, false, token);
        } catch (OfflineProcessExitedException firstFailure) {
            stopProcessInBackgroundIfAny();
            status = "离线引擎启动失败，正在使用兼容模式重试";
            try {
                startServer(server, model, true, token);
                return;
            } catch (Exception compatibilityFailure) {
                stopProcessInBackgroundIfAny();
                if (isCancelledStartup(compatibilityFailure, token)) {
                    throw compatibilityFailure;
                }
                if (autoDownload && !engineRepairAttempted) {
                    engineRepairAttempted = true;
                    status = "离线引擎启动失败，正在自动修复";
                    deleteTree(engineInstallDirectory());
                    server = ensureEngine(token);
                    try {
                        startServer(server, model, true, token);
                        return;
                    } catch (Exception repairFailure) {
                        stopProcessInBackgroundIfAny();
                        if (isCancelledStartup(repairFailure, token)) {
                            throw repairFailure;
                        }
                        throw delayStartupRetries(repairFailure);
                    }
                }
                throw delayStartupRetries(compatibilityFailure);
            }
        } catch (Exception startupFailure) {
            stopProcessInBackgroundIfAny();
            if (isCancelledStartup(startupFailure, token)) {
                throw startupFailure;
            }
            throw delayStartupRetries(startupFailure);
        }
    }

    /** True when a startup failed because it was cancelled rather than because of a real fault. */
    private boolean isCancelledStartup(Exception failure, long token) {
        return failure instanceof InterruptedException || !isCurrentStartup(token);
    }

    private void startServer(Path server, Path model, boolean conservativeFileAccess, long token)
            throws Exception {
        // A close() or a replaced startup may have landed between two attempts.
        requireCurrentStartup(token);
        for (int attempt = 1; ; attempt++) {
            int port = reserveLoopbackPort();
            Path log = root.resolve("llama-server.log");
            long logStart = Files.isRegularFile(log) ? Files.size(log) : 0L;
            // Copying the model to its native alias is the same multi-hundred-megabyte wait as the
            // download, so it takes the same hook: a startup that was superseded must not keep
            // writing into a directory nobody will read.
            Path nativeModel = OfflineProcessSupport.prepareModelPathForNativeProcess(
                    model, modelSha256, () -> !isCurrentStartup(token));
            int processors = Runtime.getRuntime().availableProcessors();
            // The model shares the machine with Minecraft's render thread. Two inference
            // threads are enough for this small model and avoid sustained frame drops on
            // legacy clients when a busy lobby exposes many labels at once.
            int threads = Math.max(1, Math.min(2, processors / 2));
            status = "正在启动离线模型";
            List<String> command = new ArrayList<String>(Arrays.asList(
                    server.toString(),
                    "-m", nativeModel.toString(),
                    "--host", "127.0.0.1",
                    "--port", Integer.toString(port),
                    "--alias", LOCAL_MODEL_ALIAS,
                    "--ctx-size", Integer.toString(LoopbackContext.TOKENS),
                    "--parallel", "1",
                    "--threads", Integer.toString(threads),
                    "--threads-batch", Integer.toString(threads)));
            OfflineProcessSupport.appendStableModelLoadingArguments(command, conservativeFileAccess);
            ProcessBuilder builder = new ProcessBuilder(command);
            builder.directory(server.getParent().toFile());
            OfflineProcessSupport.configureLibraryPath(builder, server.getParent());
            builder.redirectErrorStream(true);
            builder.redirectOutput(ProcessBuilder.Redirect.appendTo(log.toFile()));
            Process child;
            synchronized (lifecycleLock) {
                // Closing the window between the check above and the assignment means a
                // close() that already handed the old process off must win the race: the
                // freshly started child is handed straight back to the reaper instead.
                requireCurrentStartup(token);
                try {
                    child = builder.start();
                } catch (IOException startFailure) {
                    throw new IOException(
                            OfflineProcessSupport.describeProcessStartFailure(startFailure),
                            startFailure);
                }
                process = child;
                registerShutdownHook();
            }
            try {
                waitUntilHealthy(port, child, token, 90_000L, log, logStart);
            } catch (LoopbackPortNotOursException occupied) {
                // The reserved port was taken between reserving it and the child binding it, or the
                // service on it is not the server this class started. Retrying on a fresh port is
                // what the situation calls for; the five-minute startup backoff is for real faults.
                stopProcessInBackgroundIfAny();
                if (attempt >= MAXIMUM_PORT_ATTEMPTS) {
                    throw delayStartupRetries(occupied);
                }
                status = "离线引擎端口被占用，正在换端口重试";
                continue;
            } catch (Exception startupFailure) {
                stopProcessInBackgroundIfAny();
                throw startupFailure;
            }
            OpenAiChatTranslationProvider api = new OpenAiChatTranslationProvider(
                    "http://127.0.0.1:" + port + "/v1/chat/completions",
                    "", LOCAL_MODEL_ALIAS, "offline-loopback",
                    new org.universaltranslator.core.net.HttpJsonClient(1_000,
                            LOCAL_READ_TIMEOUT_MILLIS),
                    JsonOutputMode.NONE);
            synchronized (lifecycleLock) {
                // Same race for the ready hand-off. A close() may have happened while the
                // model was loading, in which case the child is reaped instead of adopted.
                if (!isCurrentStartup(token) || process != child || !child.isAlive()) {
                    throw new IOException("离线模型启动已被取消");
                }
                localApi = api;
                startupRetryScheduled = false;
                startupFailureMessage = "";
                status = "离线模型已就绪";
            }
            return;
        }
    }

    private boolean isCurrentStartup(long token) {
        return requestGeneration.get() == token && activeStartupToken.get() == token;
    }

    /** Fails an obsolete startup as soon as it notices that it was cancelled. */
    private void requireCurrentStartup(long token) throws IOException {
        if (!isCurrentStartup(token) || stopRequested.get()) {
            throw new IOException("离线模型启动已被取消");
        }
    }

    private IOException delayStartupRetries(Exception failure) {
        String message = safeMessage(failure) + "；已暂停自动重试 5 分钟";
        startupFailureMessage = message;
        nextStartupAttemptAtNanos = System.nanoTime()
                + TimeUnit.MILLISECONDS.toNanos(STARTUP_FAILURE_RETRY_MILLIS);
        // Set after the instant, so a reader that sees the flag also sees the deadline it belongs to.
        startupRetryScheduled = true;
        return new IOException(message, failure);
    }

    /**
     * Installs the engine, and stops the transfer as soon as this startup was superseded.
     *
     * @param token the startup claim this call acts for
     * @throws InterruptedException when the startup was cancelled; the partial archive is kept so
     *         the next attempt resumes instead of starting over
     */
    private Path ensureEngine(long token) throws IOException, InterruptedException {
        OfflineEngineAsset asset = OfflineEngineAsset.current();
        Path engineRoot = engineRoot(asset);
        Path installed = engineInstallDirectory(asset);
        if (Files.isDirectory(installed)) {
            try {
                return SafeArchiveExtractor.findServer(installed);
            } catch (IOException ignored) {
                deleteTree(installed);
            }
        }
        if (!autoDownload) {
            throw new IOException("离线引擎未安装，且自动下载已关闭");
        }
        status = "正在下载离线引擎（约 " + Math.max(1L, asset.size / 1_000_000L) + " MB）";
        Path archive = engineRoot.resolve(asset.archiveName);
        VerifiedDownloader.download(asset.downloadSources(), archive, asset.size, asset.sha256,
                progressListener("正在下载离线引擎"), () -> !isCurrentStartup(token));
        status = "离线引擎下载并校验完成";
        Path staging = installed.resolveSibling("installing");
        deleteTree(staging);
        Files.createDirectories(staging);
        status = "正在安装离线引擎";
        try {
            SafeArchiveExtractor.extract(archive, staging);
            SafeArchiveExtractor.findServer(staging);
            Files.createDirectories(installed.getParent());
            try {
                Files.move(staging, installed, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException atomicMoveUnsupported) {
                Files.move(staging, installed, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            deleteTree(staging);
            throw exception;
        }
        return SafeArchiveExtractor.findServer(installed);
    }

    private Path engineInstallDirectory() throws IOException {
        return engineInstallDirectory(OfflineEngineAsset.current());
    }

    private Path engineInstallDirectory(OfflineEngineAsset asset) throws IOException {
        if (asset.platformId.startsWith("android-")) {
            return OfflineProcessSupport.androidEngineInstallDirectory(
                    root, "b9637-" + asset.platformId).resolve("installed");
        }
        return engineRoot(asset).resolve("installed");
    }

    private Path engineRoot(OfflineEngineAsset asset) {
        return root.resolve("engines").resolve("b9637-" + asset.platformId);
    }

    /**
     * Downloads the model if it is missing, and stops the transfer as soon as this startup was
     * superseded. The model is the longest lived request in the offline package: without the hook a
     * closed world or a switched provider kept a gigabyte transfer writing into a directory nobody
     * would read, with the throughput floor as its only brake.
     *
     * @param token the startup claim this call acts for
     * @throws InterruptedException when the startup was cancelled; the partial file is kept so the
     *         next attempt resumes instead of starting over
     */
    private Path ensureModel(long token) throws IOException, InterruptedException {
        Path model = OfflineModel.file(root, modelId, modelFile);
        while (true) {
            requireCurrentStartup(token);
            // The settings screen may be downloading the same file. Two writers of one partial file
            // refuse each other, which would end this startup and delay the next one by minutes.
            if (OfflineModelFiles.downloading(model)) {
                progressListener("正在下载离线模型").onProgress(OfflineModelFiles.downloaded(model), modelSize);
            } else if (autoDownload && OfflineModelFiles.stopped(model)) {
                // Starting it again would undo what the player just did; the screen can go on with it.
                status = "离线模型已停止";
            } else {
                if (Files.isRegularFile(model) && isInstalledModelVerified(model)) {
                    return model;
                }
                if (!autoDownload) {
                    throw new IOException("离线模型未安装，且自动下载已关闭");
                }
                status = "正在下载离线模型（国内源优先，约 "
                        + Math.max(1L, modelSize / 1_000_000L) + " MB）";
                if (OfflineModelFiles.downloadForEngine(model, progressListener("正在下载离线模型"),
                        () -> !isCurrentStartup(token),
                        (progress, cancelled) -> downloadModel(model, progress, cancelled))) {
                    status = "离线模型下载并校验完成";
                    return model;
                }
            }
            Thread.sleep(500L);
        }
    }

    private void downloadModel(Path model, VerifiedDownloader.ProgressListener progress,
            OfflineProcessSupport.CancellationCheck cancelled) throws IOException, InterruptedException {
        List<URI> sources = modelChinaUri == null
                ? java.util.Collections.singletonList(modelUri)
                : Arrays.asList(modelChinaUri, modelUri);
        rememberDownloadedModelVerification(VerifiedDownloader.download(
                sources, model, modelSize, modelSha256, progress, cancelled));
    }

    /**
     * Downloads the model unless a verified one is there already, without starting the engine.
     *
     * @throws InterruptedException when cancelled; the partial file is kept and resumed the next time
     */
    void installModel(VerifiedDownloader.ProgressListener progress,
            OfflineProcessSupport.CancellationCheck cancelled) throws IOException, InterruptedException {
        Path model = OfflineModel.file(root, modelId, modelFile);
        if (!Files.isRegularFile(model) || !isInstalledModelVerified(model)) {
            downloadModel(model, progress, cancelled);
        }
    }

    /**
     * Accepts an installed model only when its pinned size matches and either the sidecar
     * proves that this exact file state was hashed before, or
     * {@link VerifiedDownloader#sha256(Path)} passes right now.
     *
     * <p>Re-hashing a multi-hundred-megabyte model on every start is what this shortcut
     * exists to avoid, so the conclusion is keyed by the file size, the last-modified time
     * and the pinned digest. Any difference, any unreadable or malformed sidecar and any
     * platform that cannot report a last-modified time all fall back to the full hash,
     * which stays the only way a file is ever accepted for the first time.</p>
     */
    private boolean isInstalledModelVerified(Path model) throws IOException {
        long size = Files.size(model);
        if (size != modelSize) {
            return false;
        }
        Long modifiedMillis = lastModifiedMillis(model);
        if (modifiedMillis != null
                && isModelVerificationCached(model, size, modifiedMillis.longValue())) {
            return true;
        }
        if (!modelSha256.equalsIgnoreCase(VerifiedDownloader.sha256(model))) {
            return false;
        }
        // Record the conclusion only while the file still has the size and timestamp that
        // were observed before hashing. A file replaced while it was being read would
        // otherwise be remembered with a digest that does not describe its bytes.
        if (matchesObservedState(model, size, modifiedMillis)) {
            rememberModelVerification(model, size, modifiedMillis.longValue());
        }
        return true;
    }

    /**
     * The downloader already proved the pinned digest before it returned, so the same
     * sidecar can be written without hashing the file a second time. Anything that cannot
     * be read simply leaves the cache empty and the next start verifies normally.
     */
    private void rememberDownloadedModelVerification(Path downloaded) {
        if (!isPinnedSha256(modelSha256)) {
            return;
        }
        Long modifiedMillis = lastModifiedMillis(downloaded);
        if (modifiedMillis == null) {
            return;
        }
        try {
            long size = Files.size(downloaded);
            if (size == modelSize) {
                rememberModelVerification(downloaded, size, modifiedMillis.longValue());
            }
        } catch (IOException unreadable) {
            // Leave the cache empty; the next start hashes the file normally.
        }
    }

    /**
     * Reads the sidecar and accepts it only when every recorded field matches the current
     * file state and the digest this provider pins. Every failure mode - a missing file, an
     * unreadable file, a malformed or truncated file, an unexpected header, a different
     * model, a different size, a different timestamp or a different digest - returns false,
     * which makes the caller compute the full SHA-256 instead.
     */
    private boolean isModelVerificationCached(Path model, long size, long modifiedMillis) {
        if (!isPinnedSha256(modelSha256)) {
            return false;
        }
        try {
            Path marker = modelVerificationMarker(model);
            if (Files.size(marker) > MODEL_VERIFICATION_CACHE_MAX_BYTES) {
                return false;
            }
            List<String> lines = Files.readAllLines(marker, StandardCharsets.UTF_8);
            return lines.size() == MODEL_VERIFICATION_CACHE_LINES
                    && MODEL_VERIFICATION_CACHE_HEADER.equals(lines.get(0).trim())
                    && modelFile.equals(lines.get(1).trim())
                    && Long.toString(size).equals(lines.get(2).trim())
                    && Long.toString(modifiedMillis).equals(lines.get(3).trim())
                    && modelSha256.equalsIgnoreCase(lines.get(4).trim());
        } catch (IOException | RuntimeException unreadableOrMalformed) {
            return false;
        }
    }

    /**
     * Records a completed verification next to the model. This is deliberately best effort:
     * a read-only game directory must never turn an already verified model into a startup
     * failure, it only means that the next start hashes the file again.
     */
    private void rememberModelVerification(Path model, long size, long modifiedMillis) {
        Path marker = modelVerificationMarker(model);
        Path temporary = marker.resolveSibling(marker.getFileName().toString() + ".tmp");
        try {
            StringBuilder content = new StringBuilder();
            content.append(MODEL_VERIFICATION_CACHE_HEADER).append('\n');
            content.append(modelFile).append('\n');
            content.append(size).append('\n');
            content.append(modifiedMillis).append('\n');
            content.append(modelSha256).append('\n');
            Files.write(temporary, content.toString().getBytes(StandardCharsets.UTF_8));
            try {
                Files.move(temporary, marker,
                        StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException notAtomic) {
                Files.move(temporary, marker, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException | RuntimeException unwritable) {
            try {
                Files.deleteIfExists(temporary);
            } catch (IOException | RuntimeException ignored) {
                // A leftover temporary file is harmless; the marker is only a cache.
            }
        }
    }

    /**
     * Sidecar path for a model. It sits next to the model, so deleting or replacing the
     * model directory also discards the cached conclusion.
     */
    private Path modelVerificationMarker(Path model) {
        return model.resolveSibling(
                model.getFileName().toString() + MODEL_VERIFICATION_CACHE_SUFFIX);
    }

    /** True when the file still has exactly the size and timestamp observed before hashing. */
    private static boolean matchesObservedState(Path model, long size, Long modifiedMillis) {
        if (modifiedMillis == null) {
            return false;
        }
        try {
            return Files.size(model) == size
                    && modifiedMillis.longValue() == Files.getLastModifiedTime(model).toMillis();
        } catch (IOException | RuntimeException changedWhileHashing) {
            return false;
        }
    }

    /** Last-modified time in milliseconds, or null when the platform cannot report one. */
    private static Long lastModifiedMillis(Path model) {
        try {
            return Long.valueOf(Files.getLastModifiedTime(model).toMillis());
        } catch (IOException | RuntimeException unavailable) {
            return null;
        }
    }

    /** True for a value that can be the pinned SHA-256 of a verified download. */
    private static boolean isPinnedSha256(String value) {
        return value != null && value.matches("(?i)[0-9a-f]{64}");
    }

    private VerifiedDownloader.ProgressListener progressListener(final String stage) {
        progressStage = stage;
        progressPercent = -1;
        return new VerifiedDownloader.ProgressListener() {
            @Override
            public void onProgress(long downloadedBytes, long totalBytes) {
                if (totalBytes <= 0L) {
                    return;
                }
                int percent = (int) Math.min(100L, downloadedBytes * 100L / totalBytes);
                int previous = progressPercent;
                if (!stage.equals(progressStage) || previous < 0
                        || percent < previous || percent >= 100 || percent >= previous + 5) {
                    progressStage = stage;
                    progressPercent = percent;
                    status = stage + "：" + percent + "%（"
                            + downloadedBytes / 1_000_000L + "/"
                            + totalBytes / 1_000_000L + " MB）";
                }
            }
        };
    }

    /**
     * Waits until the child answers its health endpoint, and then proves the healthy service really
     * is this child.
     *
     * <p>{@code /health} answering 2xx used to be the whole test, which made the provider adopt
     * whatever listened on the reserved port: the port is reserved by binding a socket and closing it
     * again, so anything on the machine can take it in the window before {@code llama-server} binds.
     * That is not only a broken engine — every translated line, including player chat, would be sent
     * to that foreign service and its answer cached as the translation. The model list is therefore
     * required to name {@link #LOCAL_MODEL_ALIAS}, which is the alias this class passes on the child's
     * own command line.
     *
     * @throws LoopbackPortNotOursException when the port carries a service this provider did not start
     */
    private void waitUntilHealthy(
            int port,
            Process child,
            long token,
            long timeoutMillis,
            Path log,
            long logStart
    ) throws Exception {
        // Measured on the monotonic clock: a wall-clock step during a 90-second startup either ended this
        // poll or kept it running past its budget.
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMillis);
        IOException lastFailure = null;
        long pollDelayMillis = 250L;
        while (System.nanoTime() - deadline < 0L) {
            // A close() or a replaced startup interrupts this poll so the wait can
            // never hold a closing render thread hostage for the full timeout.
            if (Thread.interrupted() || !isCurrentStartup(token)) {
                throw new InterruptedException("Offline model startup was cancelled");
            }
            if (!child.isAlive()) {
                int exitCode = child.exitValue();
                String detail = OfflineProcessSupport.readNewLogTail(log, logStart);
                throw new OfflineProcessExitedException(
                        OfflineProcessSupport.describeStartupExit(exitCode, detail));
            }
            HttpURLConnection connection = null;
            boolean healthy = false;
            try {
                connection = openLoopback(port, "/health", 500, 1000);
                int response = connection.getResponseCode();
                healthy = response >= 200 && response < 300;
            } catch (IOException exception) {
                lastFailure = exception;
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
            if (healthy) {
                // Deliberately outside the catch above: "the port belongs to someone else" has to
                // reach startServer as its own outcome, not be mistaken for another failed probe.
                waitForOwnModel(port, token, System.nanoTime()
                        + TimeUnit.MILLISECONDS.toNanos(OWN_MODEL_VERIFY_TIMEOUT_MILLIS));
                return;
            }
            // Every poll opens a new TCP connection, so a fixed 250 ms interval spent hundreds of
            // sockets on one 90-second startup. The interval backs off once the first seconds pass.
            Thread.sleep(pollDelayMillis);
            pollDelayMillis = Math.min(1000L, pollDelayMillis * 2L);
        }
        String detail = OfflineProcessSupport.readNewLogTail(log, logStart);
        throw new IOException(OfflineProcessSupport.describeStartupTimeout(detail), lastFailure);
    }

    /**
     * Waits until the healthy port reports this provider's model alias.
     *
     * @param deadlineNanos {@link System#nanoTime()} instant at which the wait ends
     * @throws LoopbackPortNotOursException when the alias never appears before the deadline
     */
    private void waitForOwnModel(int port, long token, long deadlineNanos) throws Exception {
        long pollDelayMillis = 100L;
        while (System.nanoTime() - deadlineNanos <= 0L) {
            if (Thread.interrupted() || !isCurrentStartup(token)) {
                throw new InterruptedException("Offline model startup was cancelled");
            }
            if (servesOwnModel(port)) {
                return;
            }
            Thread.sleep(pollDelayMillis);
            // Same reason as the health poll: one connection per attempt, so the interval grows.
            pollDelayMillis = Math.min(1000L, pollDelayMillis + 100L);
        }
        throw new LoopbackPortNotOursException("127.0.0.1:" + port
                + " answers /health but does not report the model "
                + LOCAL_MODEL_ALIAS + "; another program owns that port");
    }

    /** Whether the service on {@code port} lists this provider's model alias. */
    private static boolean servesOwnModel(int port) {
        HttpURLConnection connection = null;
        try {
            connection = openLoopback(port, "/v1/models", 500, 1500);
            int status = connection.getResponseCode();
            if (status < 200 || status >= 300) {
                return false;
            }
            String body = readBounded(connection.getInputStream(), 64 * 1024);
            // The alias appears as the model id; matching the quoted id keeps a substring of a
            // longer, foreign model name from passing.
            return body.contains('"' + LOCAL_MODEL_ALIAS + '"');
        } catch (IOException notOurs) {
            return false;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private static HttpURLConnection openLoopback(
            int port, String path, int connectTimeoutMillis, int readTimeoutMillis) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) URI.create(
                "http://127.0.0.1:" + port + path).toURL().openConnection();
        connection.setConnectTimeout(connectTimeoutMillis);
        connection.setReadTimeout(readTimeoutMillis);
        return connection;
    }

    /** Reads at most {@code limit} bytes of a small metadata document. */
    private static String readBounded(java.io.InputStream input, int limit) throws IOException {
        if (input == null) {
            return "";
        }
        java.io.ByteArrayOutputStream body = new java.io.ByteArrayOutputStream(1024);
        byte[] buffer = new byte[2048];
        int total = 0;
        int count;
        while (total < limit && (count = input.read(buffer)) >= 0) {
            int kept = Math.min(count, limit - total);
            body.write(buffer, 0, kept);
            total += kept;
        }
        return new String(body.toByteArray(), StandardCharsets.UTF_8);
    }

    /**
     * Reserves one loopback port for the child.
     *
     * <p>The socket is closed before it returns, so the port can be taken in between; that window is
     * why {@link #waitUntilHealthy} verifies the identity of whatever ends up listening and why
     * {@link #startServer} retries once on a new port instead of backing off for five minutes. Holding
     * the socket open would be worse: {@code llama-server} could not bind it at all.
     */
    private static int reserveLoopbackPort() throws IOException {
        try (ServerSocket socket = new ServerSocket(0, 1,
                java.net.InetAddress.getByName("127.0.0.1"))) {
            return socket.getLocalPort();
        }
    }

    private static void deleteTree(Path root) throws IOException {
        if (!Files.exists(root)) {
            return;
        }
        try (java.util.stream.Stream<Path> paths = Files.walk(root)) {
            for (Path path : (Iterable<Path>) paths.sorted(Comparator.reverseOrder())::iterator) {
                Files.deleteIfExists(path);
            }
        }
    }

    /**
     * Rejects text that leaves too little of the loopback context for the answer.
     *
     * <p>The server runs one shared window ({@link LoopbackContext#TOKENS}) and the completion
     * budget is whatever the prompt leaves over. When that leftover shrinks to a few dozen tokens
     * the request still succeeds: the model emits one or two characters, and a non-empty answer
     * passes validation and enters the persistent cache, so that line would stay a fragment for
     * every later session.
     *
     * <p>The authoritative refusal lives in {@link OpenAiChatTranslationProvider}'s completion
     * budget, which cannot run before a request is built — by then this provider may have
     * downloaded a few hundred megabytes and waited for the model to load. Repeating the same
     * arithmetic here rejects the text first, which is the only thing a download could never fix.
     *
     * <p>{@link OpenAiChatTranslationProvider#estimatePromptTokens(String)} is reused rather than
     * copied so this refusal sits exactly at the boundary the budget arithmetic clamps at.
     *
     * @param text text about to be sent to the loopback server
     * @throws IllegalArgumentException when the text leaves room for a fragment, not a translation
     */
    private static void requireRoomToAnswer(String text) {
        if (text == null) {
            return;
        }
        int promptTokens = ChatBudget.estimatePromptTokens(text);
        int remaining = ChatBudget.remainingContext(LoopbackContext.TOKENS, text);
        if (remaining < ChatBudget.MINIMUM_ANSWER_TOKENS) {
            throw new IllegalArgumentException("Text is too long for the offline context: about "
                    + promptTokens + " prompt tokens leave " + Math.max(0, remaining) + " of the "
                    + LoopbackContext.TOKENS + " tokens for the answer, but at least "
                    + ChatBudget.MINIMUM_ANSWER_TOKENS + " are needed; shorten the text");
        }
    }

    private static String requireSimpleName(String label, String value) {
        if (value == null || value.trim().isEmpty()
                || value.contains("/") || value.contains("\\") || value.contains("..")) {
            throw new IllegalArgumentException("Invalid " + label);
        }
        return value.trim();
    }

    private static String safeMessage(Exception error) {
        String message = error.getMessage();
        if (message == null || message.trim().isEmpty()) {
            return error.getClass().getSimpleName();
        }
        String singleLine = message.replace('\n', ' ').replace('\r', ' ').trim();
        return singleLine.length() <= 160 ? singleLine : singleLine.substring(0, 157) + "...";
    }

    /**
     * Stops the model without ever waiting for a startup to finish. It is called
     * from the Minecraft render/tick thread, so it must not block on a download or
     * on the 90-second health poll. Only short state mutations happen here; the
     * child process is handed to the background reaper.
     */
    @Override
    public void close() {
        Process child;
        synchronized (lifecycleLock) {
            // Bump the request generation and clear the claim so the startup in
            // progress sees itself as obsolete, then free the slot so a later start
            // is not blocked by a startup that is still winding down. Everything
            // before its next wait is already abandoned by the generation bump; the
            // wait itself is interrupted below. stopRequested keeps the provider
            // stopped until a session explicitly starts it again.
            requestGeneration.incrementAndGet();
            stopRequested.set(true);
            activeStartupToken.set(-1L);
            child = dropProcess();
        }
        if (child != null) {
            stopProcessInBackground(child);
        }
        status = "离线模型已停止";
    }

    /** Stops the child process in the background. Never blocks on the lifecycle lock. */
    private void stopProcessInBackgroundIfAny() {
        Process child;
        synchronized (lifecycleLock) {
            child = dropProcess();
        }
        if (child != null) {
            stopProcessInBackground(child);
        }
    }

    /** Must be called while holding {@link #lifecycleLock}; never blocks. */
    private Process dropProcess() {
        localApi = null;
        return detachProcess(true);
    }

    private void registerShutdownHook() {
        if (shutdownHook != null) {
            return;
        }
        Thread hook = new Thread(new Runnable() {
            @Override
            public void run() {
                closeProcessForShutdown();
            }
        }, "universal-translator-offline-shutdown");
        try {
            Runtime.getRuntime().addShutdownHook(hook);
            shutdownHook = hook;
        } catch (IllegalStateException | SecurityException shuttingDown) {
            // The JVM is already stopping. Do not allow a newly-started model
            // process to survive after Minecraft exits.
            closeProcessForShutdown();
        }
    }

    /**
     * Quitting the game must not stall JVM shutdown behind a startup that is still
     * downloading or polling. The child is terminated without any wait, so the hook
     * returns immediately and the child still cannot survive Minecraft's exit. Only
     * the short state mutation runs on the lifecycle lock, so the hook can never
     * deadlock against a startup that is holding it.
     */
    private void closeProcessForShutdown() {
        Process child;
        synchronized (lifecycleLock) {
            child = dropProcess();
        }
        if (child != null) {
            // The JVM may halt before a background reaper could escalate, so the
            // forced termination is issued here instead of being waited for.
            child.destroy();
            child.destroyForcibly();
        }
    }

    private Process detachProcess(boolean unregisterHook) {
        Thread hook = shutdownHook;
        shutdownHook = null;
        if (unregisterHook && hook != null && hook != Thread.currentThread()) {
            try {
                Runtime.getRuntime().removeShutdownHook(hook);
            } catch (IllegalStateException | SecurityException ignored) {
                // JVM shutdown has already started; the hook may be running.
            }
        }
        Process child = process;
        process = null;
        return child;
    }

    private static void stopProcessInBackground(final Process child) {
        child.destroy();
        if (!child.isAlive()) {
            return;
        }
        Thread reaper = new Thread(new Runnable() {
            @Override
            public void run() {
                stopProcess(child);
            }
        }, "universal-translator-offline-process-reaper");
        try {
            reaper.setDaemon(true);
            reaper.start();
        } catch (RuntimeException unableToStartReaper) {
            child.destroyForcibly();
        }
    }

    private static void stopProcess(Process child) {
        child.destroy();
        try {
            if (!child.waitFor(2L, TimeUnit.SECONDS)) {
                child.destroyForcibly();
                child.waitFor(2L, TimeUnit.SECONDS);
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            child.destroyForcibly();
        }
    }

    private static final class OfflineProcessExitedException extends IOException {
        private OfflineProcessExitedException(String message) {
            super(message);
        }
    }

    /**
     * The reserved loopback port turned out to be owned by something else.
     *
     * <p>It is a startup outcome, not a fault: the caller picks a new port and tries again instead of
     * arming the five-minute backoff that a genuine failure deserves.
     */
    private static final class LoopbackPortNotOursException extends IOException {
        private LoopbackPortNotOursException(String message) {
            super(message);
        }
    }
}
