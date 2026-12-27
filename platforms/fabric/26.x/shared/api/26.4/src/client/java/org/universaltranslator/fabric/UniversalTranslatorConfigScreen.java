package org.universaltranslator.fabric;

// The 26.4 generation of the settings screen draws itself through translator-core's UiPanel instead
// of vanilla buttons; api/26.1-26.3 still carries the button version. Fabric's shared.gradle
// excludes that copy when building 26.4 and 26.4.1.

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.universaltranslator.core.SettingsDraft;
import org.universaltranslator.core.SettingsSelectionList;
import org.universaltranslator.core.SettingsUiAnimation;
import org.universaltranslator.core.TranslationProviderCatalog;
import org.universaltranslator.core.TranslationStatusLocalizer;
import org.universaltranslator.core.UiLimits;
import org.universaltranslator.core.net.EndpointPolicy;
import org.universaltranslator.core.net.HttpJsonClient;
import org.universaltranslator.core.net.JsonStrings;
import org.universaltranslator.core.provider.OpenAiModelCatalog;
import org.universaltranslator.core.provider.ProviderProbe;
import org.universaltranslator.core.ui.SettingsPages;
import org.universaltranslator.core.ui.UiAccent;
import org.universaltranslator.core.ui.UiPanel;
import org.universaltranslator.core.ui.UiTone;

import java.net.URI;
import java.util.Collections;
import java.util.List;

/** In-game settings: the shared pages plus everything that needs the running Fabric client. */
final class UniversalTranslatorConfigScreen extends SelfDrawnScreen {
    private static final String TRANSLATE_PATH = "/translate";
    private static final String LANGUAGES_PATH = "/languages";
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
    // Set and cleared on the render thread only: the workers publish through onRenderThread.
    private boolean testing;
    private boolean fetchingModels;
    private List<String> fetchedModels = Collections.emptyList();

    private String cachedStatus;
    private boolean cachedStatusIsFailure;
    private long cachedStatusAt;
    private long openedAtNanos;

    UniversalTranslatorConfigScreen(Screen parent, FabricConfig config) {
        super(parent, Component.translatable("screen.universal_translator.settings.title"));
        this.original = config;
        this.form = config.toDraft();
    }

    @Override
    protected UiPanel createPanel() {
        openedAtNanos = System.nanoTime();
        pages = new SettingsPages(form, new PagesHost());
        addField(SettingsPages.FIELD_BLOCKED, tr("screen.universal_translator.blocked_keywords"),
                UiLimits.KEYWORDS_MAX_CHARS, form::blockedKeywords, form::setBlockedKeywords);
        addField(SettingsPages.FIELD_KINDS, tr("screen.universal_translator.disabled_kinds"),
                UiLimits.KINDS_MAX_CHARS, form::disabledKinds, form::setDisabledKinds);
        addField(SettingsPages.FIELD_ENDPOINT, tr("screen.universal_translator.endpoint"),
                UiLimits.ENDPOINT_MAX_CHARS, form::endpointText, form::setEndpointText);
        addField(SettingsPages.FIELD_PROMPT, tr("screen.universal_translator.diagnostics.prompt"),
                UiLimits.PROMPT_EDITOR_MAX_CHARS, form::customPromptText, form::setCustomPromptText);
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
    protected void panelReady() {
        // A stored value longer than its text box was cut while the box was filled; that is not an
        // edit the player made.
        pages.markSaved();
    }

    @Override
    protected void beforeFrame() {
        String runtimeStatus = localizedStatus();
        panel().setStatus(runtimeStatus, cachedStatusIsFailure ? UiTone.ERROR : UiTone.SUCCESS);
        int changes = pages.changes();
        if (!message.isEmpty() && changes != messageChanges && !testing && !fetchingModels) {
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
            if (updated.enabled && "tencent-hunyuan".equalsIgnoreCase(updated.provider)
                    && (updated.tencentSecretId.isEmpty() || updated.tencentSecretKey.isEmpty())) {
                throw new IllegalArgumentException(tr("error.universal_translator.tencent_credentials"));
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

    /**
     * Applies the quality mode and the custom prompt to the running configuration without closing
     * the screen.
     *
     * <p>The provider is rebuilt through exactly the path Save uses, so the new prompt is used by
     * the next request and the cache key moves with it. A failure leaves the previous configuration
     * running.
     */
    private void applyPromptSettings() {
        FabricConfig base = writeBackBase();
        try {
            FabricConfig updated = base.withPromptSettings(form.quality(), form.customPromptForSave());
            if (updated.enabled) {
                updated.validateProviderConfiguration();
            }
            FabricTranslationRuntime.initialize(updated);
            if (FabricTranslationRuntimeBase.saveInBackgroundAndWait(updated)) {
                pages.markPromptSaved();
                showMessage(tr("screen.universal_translator.diagnostics.settings_saved"), false);
            } else {
                showMessage(tr("screen.universal_translator.diagnostics.settings_failed",
                        updated.configFile().getFileName().toString()), true);
            }
        } catch (Exception exception) {
            showMessage(tr("screen.universal_translator.diagnostics.settings_failed",
                    describe(exception)), true);
        }
    }

    // ------------------------------------------------------------------ engine tab

    /** Queries the configured LLM endpoint for its catalog and opens the list of models. */
    private void fetchModels() {
        if (fetchingModels) {
            return;
        }
        final String provider = form.provider();
        final String endpoint = form.llmEndpoint();
        final String key = form.llmApiKey();
        fetchingModels = true;
        showMessage(tr("screen.universal_translator.llm.fetching"), false);
        ScreenWorkerPool.execute(() -> {
            List<String> models = Collections.emptyList();
            // Replaced on every path that completes, so even a LinkageError reports something and the
            // guard below is always released.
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
                onRenderThread(() -> modelsFetched(provider, result, problem));
            }
        });
    }

    private void modelsFetched(String provider, List<String> models, String failure) {
        fetchingModels = false;
        if (!provider.equals(form.provider())) {
            // The player has moved on to another service; its models would be the wrong ones.
            showMessage("", false);
            return;
        }
        showMessage(failure, true);
        if (failure.isEmpty()) {
            fetchedModels = models;
            if (SettingsPages.PAGE_ENGINE.equals(panel().activePage())) {
                openModelList();
            }
        }
    }

    private void openModelList() {
        final List<String> models = fetchedModels;
        panel().openList(SettingsPages.ROW_MODEL, models.toArray(new String[0]),
                models.indexOf(form.llmModel()), index -> form.setLlmModel(models.get(index)));
    }

    /**
     * Checks that the selected service is reachable: an LLM endpoint must answer a real request,
     * LibreTranslate must answer on its languages endpoint, and every other service is only checked
     * for complete credentials because the screen owns no endpoint for it.
     */
    private void testConnection() {
        if (testing) {
            return;
        }
        final boolean llm = form.usesLlmProvider();
        final boolean libre = form.isLibreTranslateProvider();
        final String provider = form.provider();
        final String endpoint = llm ? form.llmEndpoint() : form.endpointText().trim();
        final String key = form.llmApiKey();
        final String model = form.llmModel() == null ? "" : form.llmModel().trim();
        testing = true;
        showMessage(tr("screen.universal_translator.engine.testing"), false);
        ScreenWorkerPool.execute(() -> {
            String result = "";
            boolean failed = true;
            try {
                if (llm && model.isEmpty()) {
                    result = tr("screen.universal_translator.engine.test_need_model");
                } else if (llm) {
                    // Probe the endpoint translations actually use. Reading /models can succeed
                    // while every translation fails on a wrong chat path.
                    ProviderProbe.probe(provider, endpoint, key, model, original.editorApiVersion(provider));
                    result = tr("screen.universal_translator.engine.test_ok_probe", model);
                    failed = false;
                } else if (libre) {
                    String url = libreLanguagesUrl(endpoint);
                    EndpointPolicy.requireSafeEndpoint(url);
                    String body = new HttpJsonClient(5000, 15000).get(URI.create(url),
                            Collections.<String, String>emptyMap());
                    // The languages catalog is JSON; anything else means this is not LibreTranslate.
                    JsonStrings.parse(body);
                    result = tr("screen.universal_translator.engine.test_ok_libre");
                    failed = false;
                } else {
                    // Validate the provider the screen is showing, not the one it was opened with.
                    writeBackBase().withProvider(provider).validateProviderConfiguration();
                    result = tr("screen.universal_translator.engine.test_ok_config");
                    failed = false;
                }
            } catch (Exception failure) {
                result = describe(failure);
                failed = true;
            } finally {
                final String text = result;
                final boolean error = failed;
                onRenderThread(() -> {
                    testing = false;
                    showMessage(text, error);
                });
            }
        });
    }

    /** LibreTranslate exposes reachability on {@code /languages}, not on {@code /translate}. */
    private static String libreLanguagesUrl(String endpoint) {
        String base = endpoint == null ? "" : endpoint.trim();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        if (base.endsWith(TRANSLATE_PATH)) {
            base = base.substring(0, base.length() - TRANSLATE_PATH.length());
        }
        return base + LANGUAGES_PATH;
    }

    void applyLlmSettings(String endpoint, String model, String apiKey) {
        form.applyLlmSettings(endpoint, model, apiKey);
    }

    String llmApiKey() {
        return form.llmApiKey();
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
        public void providerChanged() {
            fetchedModels = Collections.emptyList();
            showMessage("", false);
            String provider = form.provider();
            if (TranslationProviderCatalog.usesLlmEditor(provider)) {
                form.loadLlmSettings(original.editorEndpoint(provider),
                        original.editorApiKey(provider), original.editorModel(provider));
            }
        }

        @Override
        public void pickModel() {
            if (fetchedModels.isEmpty()) {
                UniversalTranslatorConfigScreen.this.fetchModels();
            } else {
                openModelList();
            }
        }

        @Override
        public void fetchModels() {
            UniversalTranslatorConfigScreen.this.fetchModels();
        }

        @Override
        public void openLlmEditor() {
            FabricScreenOpener.open(minecraft, new UniversalTranslatorLlmConfigScreen(
                    UniversalTranslatorConfigScreen.this, form.llmEndpoint(), form.llmModel(),
                    form.llmApiKey() != null && !form.llmApiKey().isEmpty()));
        }

        @Override
        public void testConnection() {
            UniversalTranslatorConfigScreen.this.testConnection();
        }

        @Override
        public void applyPrompt() {
            applyPromptSettings();
        }

        @Override
        public void openDiagnostics() {
            FabricScreenOpener.open(minecraft,
                    new UniversalTranslatorDiagnosticsScreen(UniversalTranslatorConfigScreen.this));
        }
    }
}
