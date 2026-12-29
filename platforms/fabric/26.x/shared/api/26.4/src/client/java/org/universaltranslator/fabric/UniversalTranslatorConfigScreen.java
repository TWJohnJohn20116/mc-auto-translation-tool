package org.universaltranslator.fabric;

// The 26.4 generation of the settings screen draws itself through translator-core's UiPanel instead
// of vanilla buttons; api/26.1-26.3 still carries the button version. Fabric's shared.gradle
// excludes that copy when building 26.4 and 26.4.1.

import com.mojang.blaze3d.Blaze3D;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.universaltranslator.core.OfflineModel;
import org.universaltranslator.core.SettingsDraft;
import org.universaltranslator.core.SettingsSelectionList;
import org.universaltranslator.core.SettingsUiAnimation;
import org.universaltranslator.core.StoredTranslations;
import org.universaltranslator.core.TranslationStatusLocalizer;
import org.universaltranslator.core.provider.OfflineModelFiles;
import org.universaltranslator.core.provider.OnlineProviderConfig;
import org.universaltranslator.core.provider.OpenAiModelCatalog;
import org.universaltranslator.core.provider.ServiceCheck;
import org.universaltranslator.core.ui.SettingsPages;
import org.universaltranslator.core.ui.UiAccent;
import org.universaltranslator.core.ui.UiPanel;
import org.universaltranslator.core.ui.UiTone;

import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.function.BiConsumer;

/** In-game settings: the shared pages plus everything that needs the running Fabric client. */
final class UniversalTranslatorConfigScreen extends SelfDrawnScreen {
    /**
     * How long the localized runtime status is reused.
     *
     * <p>Localizing it walks a dozen prefixes plus a language-table lookup, and the screen redraws
     * far more often than the status changes.
     */
    private static final long STATUS_CACHE_MILLIS = 200L;

    private final FabricConfig original;
    private final SettingsDraft form;
    private SettingsPages pages;

    private String message = "";
    private boolean messageIsError;
    /** Unsaved changes when the message appeared; the next edit makes the message outdated. */
    private int messageChanges;

    private String cachedStatus;
    private boolean cachedStatusIsFailure;
    private long cachedStatusAt;
    private long openedAtNanos;
    /** True while the next key the player presses becomes the one that shows the HUD. */
    private boolean choosingHudKey;

    UniversalTranslatorConfigScreen(Screen parent, FabricConfig config) {
        super(parent, Component.translatable("screen.universal_translator.settings.title"));
        this.original = config;
        this.form = config.toDraft();
    }

    @Override
    protected UiPanel createPanel() {
        openedAtNanos = System.nanoTime();
        pages = new SettingsPages(form, new PagesHost());
        addFields(pages.fields());
        UiAccent[] accents = UiAccent.values();
        String[] accentNames = new String[accents.length];
        for (int index = 0; index < accents.length; index++) {
            accentNames[index] = tr("value.universal_translator.accent." + accents[index].configName());
        }
        return new UiPanel(metrics(), this.title.getString(), pages.pages(),
                tr("gui.cancel"), this::onClose,
                tr("screen.universal_translator.save"), this::saveAndApply)
                .animatedWhen(form::animatedUi)
                .appearanceControls(SelfDrawnAppearance::change,
                        tr("screen.universal_translator.ui.theme.dark"),
                        tr("screen.universal_translator.ui.theme.light"),
                        tr("screen.universal_translator.ui.accent"), accentNames);
    }

    @Override
    protected void beforeFrame() {
        String runtimeStatus = localizedStatus();
        panel().setStatus(runtimeStatus, cachedStatusIsFailure ? UiTone.ERROR : UiTone.SUCCESS);
        int changes = pages.changes();
        if (!message.isEmpty() && changes != messageChanges) {
            message = "";
        }
        if (!message.isEmpty()) {
            panel().setMessage(message, messageIsError ? UiTone.ERROR : UiTone.SUCCESS);
        } else if (changes > 0) {
            panel().setMessage(tr("screen.universal_translator.ui.unsaved", changes), UiTone.WARNING);
        } else {
            panel().setMessage("", UiTone.MUTED);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        if (form.animatedUi()) {
            int alpha = SettingsUiAnimation.openingOverlayAlpha(
                    SettingsUiAnimation.openProgress(openedAtNanos, System.nanoTime()));
            if (alpha > 0) {
                graphics.nextStratum();
                graphics.fill(0, 0, this.width, this.height, alpha << 24);
            }
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!choosingHudKey) {
            return super.keyPressed(event);
        }
        choosingHudKey = false;
        if (!event.isEscape()) {
            HudCapsulePainter.changeKey(event);
        }
        return true;
    }

    /** A click anywhere gives up waiting for a key, and does nothing else. */
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (choosingHudKey) {
            choosingHudKey = false;
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    private void showMessage(String text, boolean error) {
        message = text;
        messageIsError = error;
        messageChanges = pages.changes();
    }

    /** The runtime status as drawn: localized, with the failure decision, cached briefly. */
    private String localizedStatus() {
        long now = System.currentTimeMillis();
        if (cachedStatus == null || now - cachedStatusAt >= STATUS_CACHE_MILLIS) {
            String raw = FabricTranslationRuntime.status();
            cachedStatus = TranslationStatusLocalizer.localize(raw, UniversalTranslatorConfigScreen::tr);
            cachedStatusIsFailure = TranslationStatusLocalizer.isFailure(raw);
            cachedStatusAt = now;
        }
        return cachedStatus;
    }

    // ------------------------------------------------------------------ saving

    /**
     * The configuration the screen's edits are applied on top of.
     *
     * <p>{@code original} is the snapshot taken when the screen opened; the runtime's live
     * configuration is what it holds now. Applying edits to the snapshot discarded anything changed
     * in between.
     */
    private FabricConfig writeBackBase() {
        FabricConfig live = FabricTranslationRuntime.diagnosticsConfig();
        return live == null ? original : live;
    }

    private void saveAndApply() {
        boolean runtimeChanged = false;
        FabricConfig base = writeBackBase();
        try {
            FabricConfig updated = base.withDraft(form);
            String missing = pages.missingCredential();
            if (updated.enabled && missing != null) {
                throw new IllegalArgumentException(missing);
            }
            if (updated.enabled) {
                updated.validateProviderConfiguration();
            }
            runtimeChanged = true;
            FabricTranslationRuntime.initialize(updated);
            // Same writer as the F8 toggles: two threads writing this file let an older queued
            // snapshot land after the newer one and silently revert what the player just saved.
            // Only leave the screen once the file is known to be on disk.
            if (FabricTranslationRuntimeBase.saveInBackgroundAndWait(updated)) {
                pages.markSaved();
                showMessage(tr("status.universal_translator.saved"), false);
                closeAfterSave();
            } else {
                showMessage(tr("status.universal_translator.save_failed",
                        updated.configFile().getFileName()), true);
            }
        } catch (Exception exception) {
            if (runtimeChanged) {
                try {
                    FabricTranslationRuntime.initialize(base);
                } catch (Exception restoreFailure) {
                    exception.addSuppressed(restoreFailure);
                }
            }
            showMessage(tr("status.universal_translator.save_failed", describe(exception)), true);
        }
    }

    /** Leaves the screen after the success line has had one frame to be drawn. */
    private void closeAfterSave() {
        Minecraft client = Minecraft.getInstance();
        if (client == null) {
            onClose();
            return;
        }
        client.execute(this::onClose);
    }

    // ------------------------------------------------------------------ engine tab

    private void fetchModels(BiConsumer<List<String>, String> done) {
        final String provider = form.providerProtocol();
        String[] keys = OnlineProviderConfig.llmEditorKeys(form.provider());
        final String endpoint = form.serviceValue(keys[0]).trim();
        final String key = form.serviceValue(keys[1]).trim();
        ScreenWorkerPool.execute(() -> {
            List<String> models = Collections.emptyList();
            // Replaced on every path that completes, so even a LinkageError reports something and the
            // page does not wait forever.
            String failure = tr("screen.universal_translator.engine.test_not_json");
            try {
                OpenAiModelCatalog.Catalog catalog = OpenAiModelCatalog.fetchCatalog(provider, endpoint, key);
                if (catalog != null && catalog.jsonBody()) {
                    models = catalog.models();
                    failure = models.isEmpty() ? tr("screen.universal_translator.llm.fetch_empty") : "";
                }
            } catch (Exception error) {
                failure = tr("screen.universal_translator.llm.fetch_failed", describe(error));
            } finally {
                final List<String> result = models;
                final String problem = failure;
                onRenderThread(() -> done.accept(result, problem));
            }
        });
    }

    /**
     * Translates one word with what the screen shows, through the path every translation takes.
     *
     * <p>Reading a status page or a model list can succeed while every translation fails on a wrong
     * path, a wrong model or a key without permission.
     */
    private void testConnection(BiConsumer<String, Boolean> done) {
        final FabricConfig candidate;
        final String target = form.targetLanguage();
        try {
            candidate = writeBackBase().withDraft(form);
        } catch (RuntimeException invalid) {
            done.accept(describe(invalid), true);
            return;
        }
        ScreenWorkerPool.execute(() -> {
            String result = tr("screen.universal_translator.engine.status.failed");
            boolean failed = true;
            try {
                result = tr("screen.universal_translator.engine.test_ok",
                        ServiceCheck.translateSample(candidate.createProvider(), target));
                failed = false;
            } catch (Exception error) {
                result = describe(error);
            } finally {
                final String text = result;
                final boolean problem = failed;
                onRenderThread(() -> done.accept(text, problem));
            }
        });
    }

    private final class PagesHost implements SettingsPages.Host {
        @Override
        public String translate(String key, Object... arguments) {
            return tr(key, arguments);
        }

        @Override
        public String optionName(SettingsSelectionList.Kind kind, String value) {
            return SettingsSelectionList.displayName(kind, value, key -> tr(key));
        }

        @Override
        public void refreshField(String id) {
            UniversalTranslatorConfigScreen.this.refreshField(id);
        }

        @Override
        public void insertText(String id, String text) {
            UniversalTranslatorConfigScreen.this.insertText(id, text);
        }

        @Override
        public void testConnection(BiConsumer<String, Boolean> done) {
            UniversalTranslatorConfigScreen.this.testConnection(done);
        }

        @Override
        public void fetchModels(BiConsumer<List<String>, String> done) {
            UniversalTranslatorConfigScreen.this.fetchModels(done);
        }

        @Override
        public void openDiagnostics() {
            FabricScreenOpener.open(minecraft,
                    new UniversalTranslatorDiagnosticsScreen(UniversalTranslatorConfigScreen.this));
        }

        @Override
        public OfflineModelFiles offlineModels() {
            return new OfflineModelFiles(original.offlineDirectory);
        }

        @Override
        public boolean offlineModelInUse(OfflineModel model) {
            FabricConfig live = writeBackBase();
            return "offline".equalsIgnoreCase(live.provider) && live.offlineModel == model;
        }

        @Override
        public StoredTranslations translations() {
            return FabricTranslationRuntimeBase.storedTranslations();
        }

        @Override
        public void openFolder(Path directory) {
            Blaze3D.openPath(directory);
        }

        @Override
        public String toggleKey() {
            return HudCapsulePainter.toggleKeyName();
        }

        @Override
        public String hudKey() {
            return choosingHudKey ? "" : HudCapsulePainter.keyName();
        }

        @Override
        public void chooseHudKey() {
            choosingHudKey = true;
        }
    }
}
