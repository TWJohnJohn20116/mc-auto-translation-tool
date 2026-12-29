package org.universaltranslator.fabric;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.universaltranslator.core.DebugLog;
import org.universaltranslator.core.DiagnosticsBundleExporter;
import org.universaltranslator.core.TranslationDiagnosticsSnapshot;
import org.universaltranslator.core.TranslationStats;
import org.universaltranslator.core.UiTextKeys;
import org.universaltranslator.core.ui.UiPage;
import org.universaltranslator.core.ui.UiPanel;
import org.universaltranslator.core.ui.UiRow;
import org.universaltranslator.core.ui.UiText;
import org.universaltranslator.core.ui.UiTone;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/** Secret-free runtime diagnostics and translation counters that update while the screen is open. */
final class UniversalTranslatorDiagnosticsScreen extends SelfDrawnScreen {
    /**
     * How long the rendered lines stay cached.
     *
     * <p>Building them resolves fifteen or more localized strings. A quarter of a second keeps the
     * counters visibly live and costs four rebuilds a second instead of one per frame.
     */
    private static final long LINES_CACHE_MILLIS = 250L;

    private boolean debugEnabled;
    private String exportStatus = "";
    private boolean exportFailed;
    /** True while an export is running on its worker; the export rows are flat meanwhile. */
    private boolean exporting;

    UniversalTranslatorDiagnosticsScreen(Screen parent) {
        super(parent, Component.translatable("screen.universal_translator.diagnostics.title"));
    }

    @Override
    protected void init() {
        FabricConfig config = FabricTranslationRuntime.diagnosticsConfig();
        if (config != null) {
            // Re-read here rather than in the constructor so a rebuild after a resize, or a change
            // made by another screen, is reflected instead of showing a stale value.
            debugEnabled = config.debugLog();
        }
        super.init();
    }

    @Override
    protected UiPanel createPanel() {
        final String on = tr(UiTextKeys.VALUE_ON);
        final String off = tr(UiTextKeys.VALUE_OFF);
        LiveRows diagnostics = new LiveRows(this::diagnosticsLines, Arrays.asList(
                UiRow.toggle("debug", UiText.label(tr("screen.universal_translator.debug.mode", "")),
                        () -> debugEnabled, () -> {
                            debugEnabled = !debugEnabled;
                            applyDebugMode();
                        }).value(() -> debugEnabled ? on : off),
                UiRow.action("export", tr("screen.universal_translator.diagnostics.export"), this::exportLog)
                        .enabledWhen(() -> !exporting),
                UiRow.action("bundle", tr("screen.universal_translator.debug.bundle"), this::exportBundle)
                        .enabledWhen(() -> !exporting)));
        LiveRows statistics = new LiveRows(UniversalTranslatorDiagnosticsScreen::statisticsLines,
                Collections.singletonList(UiRow.action("reset",
                        tr("screen.universal_translator.stats.reset"), this::resetStatistics)));
        final String diagnosticsNote = tr("screen.universal_translator.diagnostics.note");
        final String statisticsNote = tr("screen.universal_translator.stats.note");
        String title = this.title.getString();
        return new UiPanel(metrics(), title, Arrays.asList(
                new UiPage("diagnostics", title, diagnostics::rows).note(() -> diagnosticsNote),
                new UiPage("statistics", tr("screen.universal_translator.stats.title"), statistics::rows)
                        .note(() -> statisticsNote)),
                tr("screen.universal_translator.diagnostics.back"), this::onClose, null, null);
    }

    @Override
    protected void beforeFrame() {
        panel().setMessage(exportStatus, exportFailed ? UiTone.ERROR : UiTone.SUCCESS);
    }

    /** Text lines that refresh themselves, followed by the page's fixed controls. */
    private static final class LiveRows {
        private final Supplier<List<String>> lines;
        private final List<UiRow> controls;
        private List<UiRow> cached;
        private long cachedAt;

        private LiveRows(Supplier<List<String>> lines, List<UiRow> controls) {
            this.lines = lines;
            this.controls = controls;
        }

        private List<UiRow> rows() {
            long now = System.currentTimeMillis();
            if (cached == null || now - cachedAt >= LINES_CACHE_MILLIS) {
                List<UiRow> rows = new ArrayList<UiRow>();
                for (String line : lines.get()) {
                    rows.add(UiRow.info("line-" + rows.size(), () -> line));
                }
                rows.addAll(controls);
                cached = rows;
                cachedAt = now;
            }
            return cached;
        }
    }

    /**
     * Switches the request trace on or off and persists the switch.
     *
     * <p>{@link DebugLog} is reconfigured directly because the switch takes effect immediately; the
     * configuration write only makes it survive the next launch.
     */
    private void applyDebugMode() {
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
        exportStatus = tr("screen.universal_translator.stats.reset_done");
        exportFailed = false;
    }

    private static List<String> statisticsLines() {
        try {
            return TranslationStats.global().localizedLines(UniversalTranslatorDiagnosticsScreen::tr);
        } catch (RuntimeException ignored) {
            return Collections.singletonList(tr("screen.universal_translator.diagnostics.unavailable"));
        }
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
                        configFile.resolveSibling(DebugLog.FILE_NAME), GameClient.loader(), lines);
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
            onRenderThread(() -> {
                exporting = false;
                exportStatus = publishedMessage;
                exportFailed = publishedFailed;
            });
        });
    }
}
