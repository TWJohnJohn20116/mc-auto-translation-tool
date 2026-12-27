package org.universaltranslator.fabric;

import net.minecraft.network.chat.Component;
import org.universaltranslator.core.UiLimits;
import org.universaltranslator.core.provider.OpenAiModelCatalog;
import org.universaltranslator.core.ui.UiPage;
import org.universaltranslator.core.ui.UiPanel;
import org.universaltranslator.core.ui.UiRow;
import org.universaltranslator.core.ui.UiTheme;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Local-only editor for an OpenAI-compatible hosted or loopback LLM endpoint. */
final class UniversalTranslatorLlmConfigScreen extends SelfDrawnScreen {
    private static final String ENDPOINT = "endpoint";
    private static final String MODEL = "model";
    private static final String API_KEY = "api-key";

    private final UniversalTranslatorConfigScreen settings;
    private final boolean hasStoredKey;
    private String endpoint;
    private String model;
    private String apiKey = "";
    /** Set and cleared on the render thread only. */
    private boolean fetching;

    UniversalTranslatorLlmConfigScreen(UniversalTranslatorConfigScreen settings, String endpoint,
            String model, boolean hasStoredKey) {
        super(settings, Component.translatable("screen.universal_translator.llm.title"));
        this.settings = settings;
        this.endpoint = endpoint == null ? "" : endpoint;
        this.model = model == null ? "" : model;
        this.hasStoredKey = hasStoredKey;
    }

    @Override
    protected UiPanel createPanel() {
        String endpointLabel = tr("screen.universal_translator.llm.endpoint");
        String modelLabel = tr("screen.universal_translator.llm.model");
        String keyLabel = tr("screen.universal_translator.llm.api_key");
        final String endpointHint = tr("screen.universal_translator.llm.endpoint_hint");
        addField(ENDPOINT, endpointLabel, UiLimits.ENDPOINT_MAX_CHARS, () -> endpoint, value -> endpoint = value);
        addField(MODEL, modelLabel, UiLimits.MODEL_ID_MAX_CHARS, () -> model, value -> model = value);
        addField(API_KEY, keyLabel, UiLimits.SECRET_MAX_CHARS, () -> apiKey, value -> apiKey = value);
        final List<UiRow> rows = Arrays.asList(
                UiRow.text(ENDPOINT, endpointLabel, () -> endpoint).hint(endpointHint),
                UiRow.text(MODEL, modelLabel, () -> model)
                        .hint(tr("screen.universal_translator.llm.model_hint")),
                UiRow.text(API_KEY, keyLabel, () -> apiKey).hint(tr(hasStoredKey
                        ? "screen.universal_translator.llm.key_saved_hint"
                        : "screen.universal_translator.llm.key_empty_hint")),
                UiRow.action("fetch-models", tr("screen.universal_translator.llm.fetch_models"),
                        this::fetchModels).enabledWhen(() -> !fetching));
        String title = this.title.getString();
        return new UiPanel(metrics(), title,
                Collections.singletonList(new UiPage("llm", title, () -> rows).note(() -> endpointHint)),
                tr("gui.cancel"), this::onClose,
                tr("screen.universal_translator.llm.save"), this::save);
    }

    @Override
    protected void beforeFrame() {
        // Nothing here changes by itself; every message is set by the action that caused it.
    }

    private void save() {
        String endpointValue = endpoint.trim();
        String modelValue = model.trim();
        if (endpointValue.isEmpty() || modelValue.isEmpty()) {
            panel().setMessage(tr("error.universal_translator.llm_required"), UiTheme.ERROR);
            return;
        }
        settings.applyLlmSettings(endpointValue, modelValue, effectiveKey());
        onClose();
    }

    /** An empty box keeps the stored key and a single dash clears it. */
    private String effectiveKey() {
        String entered = apiKey.trim();
        return entered.isEmpty() ? settings.llmApiKey() : ("-".equals(entered) ? "" : entered);
    }

    /** Asks the configured endpoint for its model catalog without blocking the render thread. */
    private void fetchModels() {
        if (fetching) {
            return;
        }
        final String endpointValue = endpoint.trim();
        if (endpointValue.isEmpty()) {
            panel().setMessage(tr("error.universal_translator.llm_required"), UiTheme.ERROR);
            return;
        }
        final String keyValue = effectiveKey();
        fetching = true;
        panel().setMessage(tr("screen.universal_translator.llm.fetching"), UiTheme.TEXT_MUTED);
        ScreenWorkerPool.execute(() -> {
            List<String> models = Collections.emptyList();
            String failure = tr("screen.universal_translator.llm.fetch_empty");
            try {
                models = OpenAiModelCatalog.fetch(endpointValue, keyValue);
            } catch (Exception error) {
                failure = tr("screen.universal_translator.llm.fetch_failed", describe(error));
            } finally {
                // In a finally block so an Error from the provider class cannot leave the button dead.
                final List<String> result = models;
                final String problem = failure;
                onRenderThread(() -> modelsFetched(result, problem));
            }
        });
    }

    private void modelsFetched(final List<String> models, String failure) {
        fetching = false;
        if (models == null || models.isEmpty()) {
            panel().setMessage(failure, UiTheme.ERROR);
            return;
        }
        panel().setMessage("", UiTheme.TEXT_MUTED);
        panel().openList(MODEL, models.toArray(new String[0]), models.indexOf(model.trim()),
                index -> setField(MODEL, models.get(index)));
    }
}
