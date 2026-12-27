package org.universaltranslator.core.ui;

import org.universaltranslator.core.HudIndicatorColor;
import org.universaltranslator.core.HudIndicatorContent;
import org.universaltranslator.core.HudIndicatorCorner;
import org.universaltranslator.core.HudIndicatorSettings;
import org.universaltranslator.core.HudIndicatorVisibility;
import org.universaltranslator.core.HudLabelCache;
import org.universaltranslator.core.OfflineModel;
import org.universaltranslator.core.SettingsDraft;
import org.universaltranslator.core.SettingsSelectionList;
import org.universaltranslator.core.TranslationDisplayMode;
import org.universaltranslator.core.TranslationQuality;
import org.universaltranslator.core.TranslationTextColor;
import org.universaltranslator.core.UiLimits;
import org.universaltranslator.core.UiTextKeys;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * The contents of the settings panel: which rows each tab has and how they map to the draft.
 *
 * <p>Labels are resolved once, when the pages are built; the language cannot change while the screen
 * is open and resolving some forty keys on every frame is not free.
 */
public final class SettingsPages {
    public static final String PAGE_ENGINE = "engine";
    public static final String FIELD_BLOCKED = "blocked-keywords";
    public static final String FIELD_KINDS = "disabled-kinds";
    public static final String FIELD_ENDPOINT = "endpoint";
    public static final String FIELD_PROMPT = "prompt";
    /** The row a fetched model catalog hangs from. */
    public static final String ROW_MODEL = "llm-model";

    private static final String QUALITY = "quality";
    private static final String SCREEN = "screen.universal_translator.";
    private static final String OPTION = SCREEN + "option.";
    private static final String HUD = SCREEN + "hud.";
    private static final String VALUE = "value.universal_translator.";

    /** What the pages need from the platform screen that owns them. */
    public interface Host {
        String translate(String key, Object... arguments);

        /** Display name of a provider or a language. */
        String optionName(SettingsSelectionList.Kind kind, String value);

        /** Loads the stored endpoint, key and model of the newly selected provider into the draft. */
        void providerChanged();

        void pickModel();

        void fetchModels();

        void openLlmEditor();

        void testConnection();

        void applyPrompt();

        void openDiagnostics();
    }

    private final SettingsDraft draft;
    private final Host host;
    private final Map<String, Supplier<Object>> tracked = new LinkedHashMap<String, Supplier<Object>>();
    private final Map<String, Object> saved = new LinkedHashMap<String, Object>();
    private final List<UiPage> pages;

    public SettingsPages(SettingsDraft draft, Host host) {
        this.draft = draft;
        this.host = host;
        this.pages = Arrays.asList(general(), scopes(), engine(), outgoing(), hud());
        // Set by the LLM editor and the HUD preview rather than by a row of their own.
        tracked.put("llm-endpoint", draft::llmEndpoint);
        tracked.put("llm-key", draft::llmApiKey);
        tracked.put(ROW_MODEL, draft::llmModel);
        tracked.put("hud-offset", () -> draft.hudIndicatorOffsetX() + "," + draft.hudIndicatorOffsetY());
        markSaved();
    }

    public List<UiPage> pages() {
        return pages;
    }

    /** Makes the current values the ones {@link #changes()} compares against. */
    public void markSaved() {
        for (Map.Entry<String, Supplier<Object>> entry : tracked.entrySet()) {
            saved.put(entry.getKey(), entry.getValue().get());
        }
    }

    /** The prompt's own Apply button writes these two without the rest of the form. */
    public void markPromptSaved() {
        saved.put(QUALITY, tracked.get(QUALITY).get());
        saved.put(FIELD_PROMPT, tracked.get(FIELD_PROMPT).get());
    }

    /** Number of settings that differ from what was last saved. */
    public int changes() {
        int count = 0;
        for (Map.Entry<String, Supplier<Object>> entry : tracked.entrySet()) {
            Object before = saved.get(entry.getKey());
            Object current = entry.getValue().get();
            if (before == null ? current != null : !before.equals(current)) {
                count++;
            }
        }
        return count;
    }

    private UiPage general() {
        List<UiRow> rows = new ArrayList<UiRow>();
        rows.add(toggle("enabled", OPTION + "automatic", draft::enabled, draft::toggleEnabled));
        rows.add(selection("target-language", OPTION + "target_preset",
                SettingsSelectionList.Kind.TARGET_LANGUAGE, draft::targetLanguage, draft::setTargetLanguage));
        final TranslationDisplayMode[] modes = {
                TranslationDisplayMode.TRANSLATED_ONLY, TranslationDisplayMode.ORIGINAL_AND_TRANSLATED};
        rows.add(choice("display", OPTION + "display",
                new String[] {tr(VALUE + "display_translated"), tr(VALUE + "display_bilingual")},
                () -> indexOf(modes, draft.displayMode()), index -> draft.setDisplayMode(modes[index]),
                draft::displayMode));
        final TranslationTextColor[] colors = TranslationTextColor.values();
        String[] colorNames = new String[colors.length];
        for (int index = 0; index < colors.length; index++) {
            colorNames[index] = named("color.", colors[index].configName());
        }
        rows.add(choice("color", OPTION + "color", colorNames,
                () -> indexOf(colors, draft.translatedTextColor()),
                index -> draft.setTranslatedTextColor(colors[index]), draft::translatedTextColor));
        rows.add(toggle("cache", OPTION + "cache", draft::diskCache, draft::toggleDiskCache));
        rows.add(toggle("animation", SCREEN + "ui.animation", draft::animatedUi, draft::toggleAnimatedUi));
        rows.add(UiRow.action("diagnostics", tr(SCREEN + "diagnostics.title"), host::openDiagnostics));
        return page("general", rows).note(constant(tr(SCREEN + "info.keybind")));
    }

    private UiPage scopes() {
        List<UiRow> rows = new ArrayList<UiRow>();
        rows.add(toggle("chat", OPTION + "chat", draft::translateChat, draft::toggleTranslateChat));
        rows.add(toggle("other", OPTION + "other", draft::translateOther, draft::toggleTranslateOther));
        rows.add(toggle("vanilla", OPTION + "vanilla", draft::translateVanilla, draft::toggleTranslateVanilla));
        rows.add(toggle("player-names", OPTION + "player_names",
                draft::translatePlayerNames, draft::toggleTranslatePlayerNames));
        rows.add(toggle("mixed", OPTION + "mixed",
                draft::translateEnglishOnly, draft::toggleTranslateEnglishOnly));
        rows.add(field(FIELD_BLOCKED, tr(SCREEN + "blocked_keywords"), draft::blockedKeywords)
                .hint(tr(SCREEN + "blocked_keywords_hint",
                        UiLimits.KEYWORDS_MAX_ENTRIES, UiLimits.KEYWORD_MAX_CHARS)));
        String kindsHint = tr(SCREEN + "disabled_kinds_hint", UiLimits.KINDS_MAX_ENTRIES);
        rows.add(field(FIELD_KINDS, tr(SCREEN + "disabled_kinds"), draft::disabledKinds).hint(kindsHint));
        return page("scopes", rows).note(constant(kindsHint));
    }

    private UiPage engine() {
        BooleanSupplier offline = draft::isOfflineProvider;
        BooleanSupplier llm = draft::usesLlmProvider;
        BooleanSupplier libre = draft::isLibreTranslateProvider;
        BooleanSupplier configFileOnly = () -> !draft.isOfflineProvider() && !draft.usesLlmProvider()
                && !draft.isLibreTranslateProvider();
        final String keySet = tr(SCREEN + "engine.key_set");
        final String unset = tr(SCREEN + "engine.key_unset");

        List<UiRow> rows = new ArrayList<UiRow>();
        rows.add(selection("provider", OPTION + "provider", SettingsSelectionList.Kind.PROVIDER,
                draft::provider, value -> {
                    if (!value.equalsIgnoreCase(draft.provider())) {
                        draft.selectProvider(value);
                        host.providerChanged();
                    }
                }));

        final OfflineModel[] models = OfflineModel.values();
        String[] modelNames = new String[models.length];
        for (int index = 0; index < models.length; index++) {
            modelNames[index] = models[index].displayName();
        }
        rows.add(choice("offline-model", OPTION + "model", modelNames,
                () -> indexOf(models, draft.offlineModel()), index -> draft.setOfflineModel(models[index]),
                draft::offlineModel).visibleWhen(offline));
        rows.add(toggle("download", OPTION + "download",
                draft::offlineAutoDownload, draft::toggleOfflineAutoDownload).visibleWhen(offline));
        rows.add(toggle("fallback", OPTION + "fallback",
                draft::apiFallback, draft::toggleApiFallback).visibleWhen(offline));

        rows.add(UiRow.action(ROW_MODEL, label(SCREEN + "engine.model"), host::pickModel)
                .value(() -> isBlank(draft.llmModel()) ? unset : draft.llmModel().trim()).visibleWhen(llm));
        rows.add(UiRow.action("fetch-models", tr(SCREEN + "llm.fetch_models"), host::fetchModels)
                .visibleWhen(llm));
        rows.add(UiRow.action("llm-settings", tr(SCREEN + "llm.title"), host::openLlmEditor)
                .visibleWhen(llm));
        rows.add(UiRow.info("llm-summary", () -> host.translate(SCREEN + "engine.summary",
                shortEndpoint(draft.llmEndpoint()), isBlank(draft.llmApiKey()) ? unset : keySet))
                .visibleWhen(llm));

        // Only LibreTranslate reads this key; showing it elsewhere let players edit a dead value.
        rows.add(field(FIELD_ENDPOINT, tr(SCREEN + "endpoint"), draft::endpointText)
                .hint(tr(SCREEN + "endpoint_hint")).visibleWhen(libre));
        rows.add(UiRow.info("config-file", constant(tr(SCREEN + "engine.config_file")))
                .visibleWhen(configFileOnly));
        rows.add(UiRow.action("test", tr(SCREEN + "engine.test"), host::testConnection)
                .visibleWhen(() -> draft.usesLlmProvider() || draft.isLibreTranslateProvider()));
        rows.add(UiRow.action("check", tr(SCREEN + "engine.check"), host::testConnection)
                .visibleWhen(configFileOnly));

        final TranslationQuality[] qualities = TranslationQuality.values();
        String[] qualityNames = new String[qualities.length];
        for (int index = 0; index < qualities.length; index++) {
            qualityNames[index] = named("quality.", qualities[index].configName());
        }
        rows.add(choice(QUALITY, OPTION + "quality", qualityNames,
                () -> indexOf(qualities, draft.quality()), index -> draft.setQuality(qualities[index]),
                draft::quality));
        rows.add(numbers("workers", OPTION + "workers", SettingsDraft.workerChoices(),
                draft::workers, draft::setWorkers));
        rows.add(numbers("batch-size", OPTION + "batch_size", SettingsDraft.batchChoices(),
                draft::batchSize, draft::setBatchSize));
        rows.add(field(FIELD_PROMPT, tr(SCREEN + "diagnostics.prompt"), draft::customPromptText)
                .hint(tr(SCREEN + "diagnostics.prompt_hint")));
        rows.add(UiRow.action("apply-prompt", tr(SCREEN + "diagnostics.prompt_apply"), host::applyPrompt));

        final String offlineNote = tr(SCREEN + "info.offline");
        final String apiNote = tr(SCREEN + "info.api");
        return page(PAGE_ENGINE, rows).warning(() -> draft.isOfflineProvider() ? offlineNote : apiNote);
    }

    private UiPage outgoing() {
        List<UiRow> rows = new ArrayList<UiRow>();
        rows.add(toggle("outgoing", OPTION + "outgoing",
                draft::translateOutgoing, draft::toggleTranslateOutgoing));
        rows.add(selection("outgoing-language", OPTION + "outgoing_target",
                SettingsSelectionList.Kind.OUTGOING_LANGUAGE,
                draft::outgoingTargetLanguage, draft::setOutgoingTargetLanguage)
                .enabledWhen(draft::outgoingTargetEnabled));
        return page("outgoing", rows).note(constant(tr(SCREEN + "info.outgoing_hint")));
    }

    private UiPage hud() {
        BooleanSupplier details = draft::hudDetailsEnabled;
        HudPreviewControl preview = new HudPreviewControl(draft, tr(HudLabelCache.ACTIVITY_KEY));
        List<UiRow> rows = new ArrayList<UiRow>();
        rows.add(toggle("hud", OPTION + "hud_indicator", draft::hudIndicator, draft::toggleHudIndicator));
        rows.add(UiRow.custom("hud-preview", tr(OPTION + "hud_drag_hint"), preview).enabledWhen(details));
        final HudIndicatorCorner[] corners = HudIndicatorCorner.values();
        String[] cornerNames = new String[corners.length];
        for (int index = 0; index < corners.length; index++) {
            cornerNames[index] = named("hud_corner.", corners[index].configName());
        }
        rows.add(choice(HudPreviewControl.CORNER_ROW, OPTION + "hud_corner", cornerNames,
                () -> indexOf(corners, draft.hudIndicatorCorner()),
                index -> draft.snapHudToCorner(corners[index]), draft::hudIndicatorCorner)
                .enabledWhen(details));
        final HudIndicatorColor[] colors = HudIndicatorColor.values();
        String[] colorNames = new String[colors.length];
        for (int index = 0; index < colors.length; index++) {
            colorNames[index] = named("color.", colors[index].configName());
        }
        rows.add(choice("hud-color", OPTION + "hud_color", colorNames,
                () -> indexOf(colors, draft.hudIndicatorColor()),
                index -> draft.setHudIndicatorColor(colors[index]), draft::hudIndicatorColor)
                .enabledWhen(details));
        rows.add(track("hud-size", UiRow.stepper("hud-size", label(OPTION + "hud_size"),
                HudIndicatorSettings.MIN_SIZE, HudIndicatorSettings.MAX_SIZE,
                draft::hudIndicatorSize, draft::setHudIndicatorSize), draft::hudIndicatorSize)
                .enabledWhen(details));
        rows.add(track("hud-margin", UiRow.stepper("hud-margin", label(OPTION + "hud_margin"),
                HudIndicatorSettings.MIN_MARGIN, HudIndicatorSettings.MAX_MARGIN,
                draft::hudIndicatorMargin, draft::setHudIndicatorMargin), draft::hudIndicatorMargin)
                .enabledWhen(details));
        final HudIndicatorContent[] contents = HudIndicatorContent.values();
        String[] contentNames = new String[contents.length];
        for (int index = 0; index < contents.length; index++) {
            // The game draws a square and no text here, which the older name "dot" does not say.
            contentNames[index] = contents[index] == HudIndicatorContent.DOT ? tr(HUD + "no_text")
                    : named("hud_content.", contents[index].configName());
        }
        rows.add(choice("hud-content", OPTION + "hud_content", contentNames,
                () -> indexOf(contents, draft.hudIndicatorContent()),
                index -> draft.setHudIndicatorContent(contents[index]), draft::hudIndicatorContent)
                .enabledWhen(details));
        final HudIndicatorVisibility[] moments = HudIndicatorVisibility.values();
        String[] momentNames = new String[moments.length];
        for (int index = 0; index < moments.length; index++) {
            momentNames[index] = named("hud_visibility.", moments[index].configName());
        }
        rows.add(choice("hud-visibility", OPTION + "hud_visibility", momentNames,
                () -> indexOf(moments, draft.hudIndicatorVisibility()),
                index -> draft.setHudIndicatorVisibility(moments[index]), draft::hudIndicatorVisibility)
                .enabledWhen(details));

        HudPageLayout.Captions captions = new HudPageLayout.Captions();
        captions.color = tr(HUD + "color");
        captions.size = tr(HUD + "size");
        captions.margin = tr(HUD + "margin");
        captions.text = tr(HUD + "text");
        captions.moments = tr(HUD + "moments");
        captions.contentCards = contentNames.clone();
        captions.contentCards[HudIndicatorContent.ACTIVITY.ordinal()] = tr(HUD + "card_status");
        captions.momentCards = momentNames.clone();
        captions.momentCards[HudIndicatorVisibility.WHILE_TRANSLATING.ordinal()] = tr(HUD + "card_active");
        captions.momentCards[HudIndicatorVisibility.WHEN_DISABLED.ordinal()] = tr(HUD + "card_off");
        return page("hud", rows).arrangedBy(new HudPageLayout(preview, captions));
    }

    // ------------------------------------------------------------------ row helpers

    private UiPage page(String id, final List<UiRow> rows) {
        return new UiPage(id, tr(SCREEN + "tab." + id), () -> rows);
    }

    private UiRow toggle(String id, String key, BooleanSupplier current, Runnable flip) {
        final String on = tr(UiTextKeys.onOff(true));
        final String off = tr(UiTextKeys.onOff(false));
        return track(id, UiRow.toggle(id, label(key), current, flip)
                .value(() -> current.getAsBoolean() ? on : off), current::getAsBoolean);
    }

    private UiRow choice(String id, String key, String[] names, IntSupplier selected, IntConsumer select,
            Supplier<Object> state) {
        return track(id, UiRow.choice(id, label(key), names, selected, select), state);
    }

    private UiRow selection(String id, String key, final SettingsSelectionList.Kind kind,
            final Supplier<String> current, final java.util.function.Consumer<String> select) {
        final String[] values = SettingsSelectionList.values(kind);
        String[] names = new String[values.length];
        for (int index = 0; index < values.length; index++) {
            names[index] = host.optionName(kind, values[index]);
        }
        return choice(id, key, names, () -> {
            for (int index = 0; index < values.length; index++) {
                if (values[index].equalsIgnoreCase(current.get())) {
                    return index;
                }
            }
            return -1;
        }, index -> select.accept(values[index]), current::get)
                .value(() -> host.optionName(kind, current.get()));
    }

    private UiRow numbers(String id, String key, final int[] values, final IntSupplier current,
            final IntConsumer select) {
        String[] names = new String[values.length];
        for (int index = 0; index < values.length; index++) {
            names[index] = Integer.toString(values[index]);
        }
        return choice(id, key, names, () -> {
            for (int index = 0; index < values.length; index++) {
                if (values[index] == current.getAsInt()) {
                    return index;
                }
            }
            return -1;
        }, index -> select.accept(values[index]), current::getAsInt)
                .value(() -> Integer.toString(current.getAsInt()));
    }

    private UiRow field(String id, String label, Supplier<String> current) {
        return track(id, UiRow.text(id, label, current), current::get);
    }

    private UiRow track(String id, UiRow row, Supplier<Object> state) {
        tracked.put(id, state);
        return row;
    }

    private String tr(String key, Object... arguments) {
        return host.translate(key, arguments);
    }

    private String label(String optionKey) {
        return UiText.label(host.translate(optionKey, ""));
    }

    private String named(String group, String configName) {
        return tr(VALUE + group + configName.replace('-', '_'));
    }

    private static Supplier<String> constant(final String value) {
        return () -> value;
    }

    private static <E> int indexOf(E[] values, E current) {
        return Arrays.asList(values).indexOf(current);
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    /** Keeps the read-only endpoint on one line; the editor still holds the full value. */
    private static String shortEndpoint(String value) {
        String trimmed = value == null ? "" : value.trim();
        return trimmed.length() <= 40 ? trimmed : "..." + trimmed.substring(trimmed.length() - 37);
    }
}
