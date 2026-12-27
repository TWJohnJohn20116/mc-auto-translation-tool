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
import org.universaltranslator.core.TranslationTextColor;
import org.universaltranslator.core.UiLimits;
import org.universaltranslator.core.UiTextKeys;
import org.universaltranslator.core.provider.OfflineModelFiles;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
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

    static final String SCREEN = "screen.universal_translator.";
    static final String OPTION = SCREEN + "option.";
    static final String VALUE = "value.universal_translator.";
    private static final String HUD = SCREEN + "hud.";

    /** What the pages need from the platform screen that owns them. */
    public interface Host {
        String translate(String key, Object... arguments);

        /** Display name of a provider or a language. */
        String optionName(SettingsSelectionList.Kind kind, String value);

        /** Shows the current value of a field again after something other than typing changed it. */
        void refreshField(String id);

        /** Types {@code text} into a field where its cursor is. */
        void insertText(String id, String text);

        /**
         * Tries the selected service with the values of the draft, unsaved ones included.
         *
         * @param done takes the outcome to show and whether it is a failure, on the render thread
         */
        void testConnection(BiConsumer<String, Boolean> done);

        /**
         * Asks the selected service which models it offers.
         *
         * @param done takes the models and what went wrong, empty if nothing did, on the render thread
         */
        void fetchModels(BiConsumer<List<String>, String> done);

        void openDiagnostics();

        /** The models on disk; asked for once. */
        OfflineModelFiles offlineModels();

        /** Whether the running translation uses {@code model}, whose file is open then. */
        boolean offlineModelInUse(OfflineModel model);

        /** Shows a directory in the file manager of the system. */
        void openFolder(Path directory);
    }

    private final SettingsDraft draft;
    private final Host host;
    private final Map<String, Supplier<Object>> tracked = new LinkedHashMap<String, Supplier<Object>>();
    private final Map<String, Object> saved = new LinkedHashMap<String, Object>();
    private final List<UiField> fields = new ArrayList<UiField>();
    private final EnginePage engine;
    private final List<UiPage> pages;

    public SettingsPages(SettingsDraft draft, Host host) {
        this.draft = draft;
        this.host = host;
        this.engine = new EnginePage(this, draft, host);
        this.pages = Arrays.asList(general(), scopes(), engine.page(), outgoing(), hud());
        fields.addAll(engine.fields());
        // Set by the HUD preview rather than by a row of its own.
        tracked.put("hud-offset", () -> draft.hudIndicatorOffsetX() + "," + draft.hudIndicatorOffsetY());
        markSaved();
    }

    public List<UiPage> pages() {
        return pages;
    }

    /** The text boxes the platform has to create, on whichever page they are. */
    public List<UiField> fields() {
        return Collections.unmodifiableList(fields);
    }

    /** Why the selected service cannot start as it is configured, or null when nothing is absent. */
    public String missingCredential() {
        String missing = engine.missingField();
        return missing == null ? null : tr(SCREEN + "engine.status.missing", missing);
    }

    /** Makes the current values the ones {@link #changes()} compares against. */
    public void markSaved() {
        for (Map.Entry<String, Supplier<Object>> entry : tracked.entrySet()) {
            saved.put(entry.getKey(), entry.getValue().get());
        }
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
        rows.add(field(FIELD_BLOCKED, tr(SCREEN + "blocked_keywords"), UiLimits.KEYWORDS_MAX_CHARS,
                draft::blockedKeywords, draft::setBlockedKeywords)
                .hint(tr(SCREEN + "blocked_keywords_hint",
                        UiLimits.KEYWORDS_MAX_ENTRIES, UiLimits.KEYWORD_MAX_CHARS)));
        String kindsHint = tr(SCREEN + "disabled_kinds_hint", UiLimits.KINDS_MAX_ENTRIES);
        rows.add(field(FIELD_KINDS, tr(SCREEN + "disabled_kinds"), UiLimits.KINDS_MAX_CHARS,
                draft::disabledKinds, draft::setDisabledKinds).hint(kindsHint));
        return page("scopes", rows).note(constant(kindsHint));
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
        return page(id, () -> rows);
    }

    UiPage page(String id, Supplier<List<UiRow>> rows) {
        return new UiPage(id, tr(SCREEN + "tab." + id), rows);
    }

    UiRow toggle(String id, String key, BooleanSupplier current, Runnable flip) {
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
            final Supplier<String> current, final Consumer<String> select) {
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

    UiRow numbers(String id, String label, final int[] values, final IntSupplier current,
            final IntConsumer select) {
        String[] names = new String[values.length];
        for (int index = 0; index < values.length; index++) {
            names[index] = Integer.toString(values[index]);
        }
        return track(id, UiRow.choice(id, label, names, () -> {
            for (int index = 0; index < values.length; index++) {
                if (values[index] == current.getAsInt()) {
                    return index;
                }
            }
            return -1;
        }, index -> select.accept(values[index])), current::getAsInt)
                .value(() -> Integer.toString(current.getAsInt()));
    }

    private UiRow field(String id, String label, int maxLength, Supplier<String> current,
            Consumer<String> change) {
        fields.add(new UiField(id, label, UiField.Kind.LINE, maxLength, current, change));
        return track(id, UiRow.text(id, label, current), current::get);
    }

    UiRow track(String id, UiRow row, Supplier<Object> state) {
        tracked.put(id, state);
        return row;
    }

    private String tr(String key, Object... arguments) {
        return host.translate(key, arguments);
    }

    String label(String optionKey) {
        return UiText.label(host.translate(optionKey, ""));
    }

    String named(String group, String configName) {
        return tr(VALUE + group + configName.replace('-', '_'));
    }

    static Supplier<String> constant(final String value) {
        return () -> value;
    }

    static <E> int indexOf(E[] values, E current) {
        return Arrays.asList(values).indexOf(current);
    }
}
