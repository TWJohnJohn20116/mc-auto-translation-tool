package org.universaltranslator.fabric;

// Minecraft 26.4 copy of the api/26.1-26.3 screen: AbstractWidget.visible became protected
// (setVisible/isVisible accessors) and Screen.extractRenderState dropped its
// mouseX/mouseY/delta parameters (GuiGraphicsExtractor carries them now). Fabric's
// shared.gradle excludes the 26.1-26.3 copy when building 26.4.

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.universaltranslator.core.DebugLog;
import org.universaltranslator.core.DiagnosticsBundleExporter;
import org.universaltranslator.core.TranslationDiagnosticsSnapshot;
import org.universaltranslator.core.TranslationStats;
import org.universaltranslator.core.UiTextKeys;

import java.nio.file.Path;
import java.util.List;
import java.util.Collections;

/** Secret-free runtime diagnostics that update while the screen is open. */
final class UniversalTranslatorDiagnosticsScreen extends Screen {
    /** Vertical distance between two text lines. */
    private static final int LINE_STEP = 17;
    /** First line's y, just under the title. */
    private static final int LINE_START = 43;
    /**
     * How long the rendered page stays cached.
     *
     * <p>{@code displayLines()} resolves fifteen or more localized strings: each one builds a
     * {@code TranslatableContents}, walks the language table and allocates a string. It used to run
     * on every frame, which is 900–2000 lookups per second on a screen that is usually standing
     * still. A quarter of a second keeps the counters visibly live and costs four rebuilds a second.
     */
    private static final long LINES_CACHE_MILLIS = 250L;

    private final Screen parent;
    private Button debugButton;
    private Button pageButton;
    private Button resetButton;
    private Button bundleButton;
    private Button exportButton;
    /** Whether the counters page is shown instead of the engine diagnostics page. */
    private boolean statisticsPage;
    private boolean debugEnabled;
    private String exportStatus = "";
    private boolean exportFailed;
    /** True while an export is running on its worker; the export buttons are flat meanwhile. */
    private boolean exporting;
    private List<String> cachedLines = Collections.emptyList();
    private long cachedLinesAt;
    private boolean cachedLinesAreStatistics;
    private boolean cachedLinesValid;

    UniversalTranslatorDiagnosticsScreen(Screen parent) {
        super(Component.translatable("screen.universal_translator.diagnostics.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        FabricConfig config = FabricTranslationRuntime.diagnosticsConfig();
        if (config != null) {
            // Re-read here rather than in the constructor so a rebuild after a resize, or a change
            // made by another screen, is reflected instead of showing a stale value.
            debugEnabled = config.debugLog();
        }
        int totalWidth = Math.max(180, Math.min(320, this.width - 24));
        int gap = 8;
        int buttonWidth = (totalWidth - gap) / 2;
        // The right column takes the odd pixel, so an odd width leaves no asymmetric gap.
        int rightWidth = Math.max(1, totalWidth - buttonWidth - gap);
        int left = (this.width - totalWidth) / 2;

        this.debugButton = addRenderableWidget(Button.builder(Component.empty(), button -> {
            debugEnabled = !debugEnabled;
            applyDebugMode();
        }).bounds(left, this.height - 76, buttonWidth, 20).build());
        this.bundleButton = addRenderableWidget(Button.builder(
                Component.translatable("screen.universal_translator.debug.bundle"),
                button -> exportBundle())
                .bounds(left + buttonWidth + gap, this.height - 76, rightWidth, 20).build());

        this.pageButton = addRenderableWidget(Button.builder(Component.empty(), button -> {
            statisticsPage = !statisticsPage;
            invalidateLines();
            refreshPageLabels();
        }).bounds(left, this.height - 52, buttonWidth, 20).build());
        this.resetButton = addRenderableWidget(Button.builder(
                Component.translatable("screen.universal_translator.stats.reset"),
                button -> resetStatistics())
                .bounds(left + buttonWidth + gap, this.height - 52, rightWidth, 20).build());

        addRenderableWidget(Button.builder(
                Component.translatable("screen.universal_translator.diagnostics.back"), button -> onClose())
                .bounds(left, this.height - 28, buttonWidth, 20).build());
        this.exportButton = addRenderableWidget(Button.builder(
                Component.translatable("screen.universal_translator.diagnostics.export"), button -> exportLog())
                .bounds(left + buttonWidth + gap, this.height - 28, rightWidth, 20).build());
        invalidateLines();
        refreshDebugLabel();
        refreshPageLabels();
        refreshExportButtons();
    }

    private void refreshExportButtons() {
        if (bundleButton != null) {
            bundleButton.active = !exporting;
        }
        if (exportButton != null) {
            exportButton.active = !exporting;
        }
    }

    /** Drops the cached page so the next draw rebuilds it. */
    private void invalidateLines() {
        cachedLinesValid = false;
    }

    private void refreshDebugLabel() {
        if (debugButton == null) {
            return;
        }
        debugButton.setMessage(Component.translatable("screen.universal_translator.debug.mode",
                tr(UiTextKeys.onOff(debugEnabled))));
    }

    private void refreshPageLabels() {
        if (pageButton != null) {
            pageButton.setMessage(Component.translatable(statisticsPage
                    ? "screen.universal_translator.stats.show_diagnostics"
                    : "screen.universal_translator.stats.show"));
        }
        if (resetButton != null) {
            // Only the counters page can be cleared, so the button says so by going flat.
            resetButton.active = statisticsPage;
        }
    }

    /**
     * Switches the request trace on or off and persists the switch.
     *
     * <p>{@link DebugLog} is reconfigured directly because the switch takes effect immediately; the
     * configuration write only makes it survive the next launch.
     */
    private void applyDebugMode() {
        refreshDebugLabel();
        invalidateLines();
        FabricConfig config = FabricTranslationRuntime.diagnosticsConfig();
        if (config == null) {
            exportStatus = tr("screen.universal_translator.diagnostics.settings_unavailable");
            exportFailed = true;
            return;
        }
        try {
            FabricConfig updated = config.withDebugLog(debugEnabled);
            FabricTranslationRuntime.initialize(updated);
            // Same writer as the F8 toggles, so an older queued snapshot cannot overwrite this one.
            // The result decides the message: a write still queued past the bounded wait, or one that
            // failed, used to be announced as applied while the file still held the old value.
            boolean written = FabricTranslationRuntimeBase.saveInBackgroundAndWait(updated);
            Path configFile = updated.configFile();
            DebugLog.global().configure(
                    configFile.resolveSibling(DebugLog.FILE_NAME), debugEnabled);
            if (written) {
                exportStatus = tr("screen.universal_translator.debug.changed",
                        tr(UiTextKeys.onOff(debugEnabled)));
                exportFailed = false;
            } else {
                exportStatus = tr("status.universal_translator.save_failed",
                        configFile.getFileName());
                exportFailed = true;
            }
        } catch (Exception failure) {
            String message = failure.getMessage();
            exportStatus = tr("screen.universal_translator.diagnostics.settings_failed",
                    message == null || message.trim().isEmpty()
                            ? failure.getClass().getSimpleName() : message);
            exportFailed = true;
        }
    }

    /** Clears the process-wide counters and writes the cleared values out. */
    private void resetStatistics() {
        TranslationStats.global().reset();
        invalidateLines();
        exportStatus = tr("screen.universal_translator.stats.reset_done");
        exportFailed = false;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float delta = graphics.partialTicks();
        graphics.fill(0, 0, width, height, 0xE510151C);
        graphics.fill(Math.max(5, width / 2 - 190), 8,
                Math.min(width - 5, width / 2 + 190), height - 34, 0xD51A232E);
        graphics.centeredText(this.font,
                statisticsPage ? Component.translatable("screen.universal_translator.stats.title") : this.title,
                this.width / 2, 18, 0xFFFFFFFF);
        List<String> lines = displayLines();
        int left = Math.max(10, (this.width - Math.min(360, this.width - 20)) / 2);
        // Stop before the status line and the button rows. A short window shows fewer lines instead
        // of drawing text on top of a button, and the last visible line says that it was cut.
        int limit = Math.max(1, (this.height - 96 - LINE_START) / LINE_STEP + 1);
        int shown = Math.min(lines.size(), limit);
        int y = LINE_START;
        for (int index = 0; index < shown; index++) {
            String line = lines.get(index);
            if (index == shown - 1 && shown < lines.size()) {
                line = line + " ...";
            }
            graphics.text(this.font, Component.literal(line), left, y, 0xFFD0D0D0);
            y += LINE_STEP;
        }
        graphics.centeredText(this.font,
                Component.translatable(statisticsPage
                        ? "screen.universal_translator.stats.note"
                        : "screen.universal_translator.diagnostics.note"),
                this.width / 2, Math.min(y + 7, this.height - 88), 0xFF909090);
        if (!exportStatus.isEmpty()) {
            graphics.centeredText(this.font, Component.literal(exportStatus),
                    this.width / 2, this.height - 82, exportFailed ? 0xFFFF5555 : 0xFF55FF88);
        }
        super.extractRenderState(graphics);
    }

    /** The lines the current page shows, rebuilt at most four times a second. */
    private List<String> displayLines() {
        long now = System.currentTimeMillis();
        if (cachedLinesValid && cachedLinesAreStatistics == statisticsPage
                && now - cachedLinesAt < LINES_CACHE_MILLIS) {
            return cachedLines;
        }
        List<String> lines;
        try {
            lines = statisticsPage
                    ? TranslationStats.global().localizedLines(
                            UniversalTranslatorDiagnosticsScreen::tr)
                    : diagnosticsLines();
        } catch (RuntimeException ignored) {
            lines = Collections.singletonList(
                    tr("screen.universal_translator.diagnostics.unavailable"));
        }
        cachedLines = lines;
        cachedLinesAt = now;
        cachedLinesAreStatistics = statisticsPage;
        cachedLinesValid = true;
        return lines;
    }

    /** The engine diagnostics lines, which are also what the exported report contains. */
    private List<String> diagnosticsLines() {
        try {
            TranslationDiagnosticsSnapshot snapshot = FabricTranslationRuntime.diagnostics();
            return snapshot == null
                    ? Collections.singletonList(
                            tr("screen.universal_translator.diagnostics.unavailable"))
                    : snapshot.localizedLines(UniversalTranslatorDiagnosticsScreen::tr);
        } catch (RuntimeException ignored) {
            return Collections.singletonList(
                    tr("screen.universal_translator.diagnostics.unavailable"));
        }
    }

    private void exportLog() {
        final List<String> lines = diagnosticsLines();
        final String exported = tr("screen.universal_translator.diagnostics.exported");
        runExport(tr(
                "screen.universal_translator.diagnostics.export_failed"), new ExportJob() {
            @Override
            public String run() throws Exception {
                FabricTranslationRuntime.exportDiagnostics(lines);
                return exported;
            }
        });
    }

    /**
     * Writes one archive holding the diagnostics, the debug log, the redacted configuration and the
     * environment into the configuration directory.
     */
    private void exportBundle() {
        FabricConfig config = FabricTranslationRuntime.diagnosticsConfig();
        if (config == null) {
            exportStatus = tr("screen.universal_translator.diagnostics.settings_unavailable");
            exportFailed = true;
            return;
        }
        final Path configFile = config.configFile();
        final List<String> lines = diagnosticsLines();
        runExport(tr(
                "screen.universal_translator.diagnostics.export_failed"), new ExportJob() {
            @Override
            public String run() throws Exception {
                Path archive = DiagnosticsBundleExporter.export(
                        configFile.getParent(), configFile,
                        configFile.resolveSibling(DebugLog.FILE_NAME), "fabric", lines);
                return tr("screen.universal_translator.debug.bundle_exported",
                        archive.getFileName().toString());
            }
        });
    }

    /** One export job: returns the status to show, or throws to show the failure message. */
    private interface ExportJob {
        String run() throws Exception;
    }

    /**
     * Runs one export on the screen's export worker instead of the render thread.
     *
     * <p>Both exports write a zip and read the whole debug log (up to two megabytes, redacted line
     * by line on the way in). On the render thread that froze the game for as long as the disk
     * took — seconds when the configuration directory is synced or virus-scanned — and closing the
     * screen did not interrupt it. The outcome is published back on the client thread; the buttons
     * go flat meanwhile so the same file cannot be written twice.
     */
    private void runExport(final String failureMessage, final ExportJob job) {
        if (exporting) {
            return;
        }
        exporting = true;
        refreshExportButtons();
        ScreenWorkerPool.export(() -> {
            String message;
            boolean failed;
            try {
                message = job.run();
                failed = false;
            } catch (Exception failure) {
                String detail = failure.getMessage();
                message = detail == null || detail.trim().isEmpty()
                        ? failureMessage : failureMessage + " (" + detail + ")";
                failed = true;
            }
            final String publishedMessage = message;
            final boolean publishedFailed = failed;
            Runnable publish = () -> {
                exporting = false;
                exportStatus = publishedMessage;
                exportFailed = publishedFailed;
                refreshExportButtons();
            };
            if (this.minecraft != null) {
                this.minecraft.execute(publish);
            } else {
                publish.run();
            }
        });
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            FabricScreenOpener.open(this.minecraft, parent);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static String tr(String key, Object... arguments) {
        return Component.translatable(key, arguments).getString();
    }
}
