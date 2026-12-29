package org.universaltranslator.core.ui;

import org.universaltranslator.core.HudIndicatorColor;
import org.universaltranslator.core.HudIndicatorContent;
import org.universaltranslator.core.HudIndicatorCorner;
import org.universaltranslator.core.HudIndicatorVisibility;
import org.universaltranslator.core.HudStatus;
import org.universaltranslator.core.OfflineModel;
import org.universaltranslator.core.SettingsDraft;
import org.universaltranslator.core.SettingsSelectionList;
import org.universaltranslator.core.StoredTranslations;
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

    static final String SCREEN = "screen.universal_translator.";
    static final String OPTION = SCREEN + "option.";
    static final String VALUE = "value.universal_translator.";
    private static final String HUD = SCREEN + "hud.";
    private static final String SCOPES = SCREEN + "scopes.";
    private static final int[] HUD_SIZES = {6, 8, 12};
    private static final int[] HUD_MARGINS = {0, 4, 14};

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

        /** The translations of the running game; asked for again whenever the page is drawn. */
        StoredTranslations translations();

        /** Shows a directory in the file manager of the system. */
        void openFolder(Path directory);

        /** Name of the key that switches translation, or empty when it has none. */
        String toggleKey();

        /** Name of the key that shows the HUD while it is held, or empty while there is none or one is chosen. */
        String hudKey();

        /** Takes the next key the player presses for it, or gives that up when called again. */
        void chooseHudKey();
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
        CachePage cache = new CachePage(this, draft, host);
        this.pages = Arrays.asList(general(), scopes(), engine.page(), outgoing(), hud(), cache.page());
        fields.addAll(engine.fields());
        fields.addAll(cache.fields());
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
        rows.add(selection("target-language", SCREEN + "general.target",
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
        rows.add(toggle("animation", SCREEN + "ui.animation", draft::animatedUi, draft::toggleAnimatedUi));
        rows.add(UiRow.action("diagnostics", tr(SCREEN + "diagnostics.title"), host::openDiagnostics));
        GeneralPageLayout.Captions captions = new GeneralPageLayout.Captions();
        captions.hotkey = tr(SCREEN + "general.hotkey");
        captions.before = tr(SCREEN + "general.before");
        captions.after = tr(SCREEN + "general.after");
        return page("general", rows).note(constant(tr(SCREEN + "info.keybind")))
                .arrangedBy(new GeneralPageLayout(draft, captions));
    }

    private UiPage scopes() {
        final ScopeCards cards = new ScopeCards(draft);
        List<UiRow> fixed = new ArrayList<UiRow>();
        fixed.add(UiRow.action("areas-on", tr(SCOPES + "all_on"), () -> cards.setAll(true)).columns(2));
        fixed.add(UiRow.action("areas-off", tr(SCOPES + "all_off"), () -> cards.setAll(false)).columns(2));
        ScopesPageLayout.Captions captions = new ScopesPageLayout.Captions();
        captions.question = tr(SCOPES + "question");
        captions.partial = tr(SCOPES + "partial");
        captions.words = tr(SCOPES + "words");
        final String on = tr(UiTextKeys.onOff(true));
        final String off = tr(UiTextKeys.onOff(false));
        ScopeCards.Area[] areas = ScopeCards.Area.values();
        captions.areas = new String[areas.length];
        for (int index = 0; index < areas.length; index++) {
            final ScopeCards.Area area = areas[index];
            String name = tr(SCOPES + "area." + area.id.replace('-', '_'));
            captions.areas[index] = name;
            String id = ScopesPageLayout.CARD_ROW + area.id;
            fixed.add(track(id, UiRow.toggle(id, name, () -> cards.state(area) == ScopeCards.State.ON,
                    () -> cards.press(area)).columns(2)
                    .hint(tr(SCOPES + "hint." + area.id.replace('-', '_')))
                    .value(() -> {
                        ScopeCards.State state = cards.state(area);
                        return state == ScopeCards.State.PARTIAL ? captions.partial
                                : state == ScopeCards.State.ON ? on : off;
                    }), () -> cards.state(area)));
        }
        // Asked the other way round than it is stored, because keeping the names is the usual choice.
        final BooleanSupplier keepsNames = () -> !draft.translatePlayerNames();
        fixed.add(track("player-names", UiRow.toggle("player-names", tr(SCOPES + "keep_names"), keepsNames,
                draft::toggleTranslatePlayerNames).columns(2).hint(tr(SCOPES + "keep_names_hint"))
                .value(() -> keepsNames.getAsBoolean() ? on : off), keepsNames::getAsBoolean));
        fixed.add(track("mixed", UiRow.toggle("mixed", tr(SCOPES + "mixed"), draft::translateEnglishOnly,
                draft::toggleTranslateEnglishOnly).columns(2).hint(tr(SCOPES + "mixed_hint"))
                .value(() -> draft.translateEnglishOnly() ? on : off), draft::translateEnglishOnly));

        final BlockedWords words = new BlockedWords(draft, tr(SCOPES + "remove"),
                () -> host.refreshField(FIELD_BLOCKED));
        fields.add(new UiField(FIELD_BLOCKED, captions.words, UiField.Kind.LINE, UiLimits.KEYWORDS_MAX_CHARS,
                words::typed, words::type));
        fixed.add(track(FIELD_BLOCKED, UiRow.text(FIELD_BLOCKED, captions.words, words::typed)
                .hint(tr(SCOPES + "words_hint", UiLimits.KEYWORDS_MAX_ENTRIES, UiLimits.KEYWORD_MAX_CHARS))
                .placeholder(constant(tr(SCOPES + "word")))
                .button(tr(SCOPES + "add"), () -> true, words::add)
                .submit(words::add), () -> BlockedWords.split(draft.blockedKeywords())));
        return page("scopes", () -> {
            List<UiRow> rows = new ArrayList<UiRow>(fixed);
            rows.addAll(words.rows());
            return rows;
        }).note(constant(tr(SCOPES + "note"))).arrangedBy(new ScopesPageLayout(cards, words, captions));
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
        final BooleanSupplier details = draft::hudDetailsEnabled;
        HudPreviewControl.Phrases phrases = new HudPreviewControl.Phrases();
        phrases.on = tr(HudStatus.PREFIX + "on");
        phrases.working = tr(HudStatus.PREFIX + "working", 3);
        phrases.done = tr(HudStatus.PREFIX + "done", 12);
        phrases.failed = tr(HudStatus.PREFIX + "failed.network");
        String toggleKey = host.toggleKey();
        phrases.off = toggleKey.isEmpty() ? tr(HudStatus.PREFIX + "off") : tr(HudStatus.PREFIX + "off_key", toggleKey);
        phrases.actual = tr(HUD + "actual");
        phrases.holding = () -> host.hudKey().isEmpty() ? "" : tr(HUD + "while_key", host.hudKey());
        phrases.quiet = tr(HUD + "quiet");
        phrases.hidden = tr(HUD + "hidden");
        final HudPreviewControl preview = new HudPreviewControl(draft, phrases);

        final int[] tab = {0};
        final UiRow tabs = UiRow.choice("hud-tabs", tr(SCREEN + "engine.sections"),
                new String[] {tr(HUD + "tab_when"), tr(HUD + "tab_look")}, () -> tab[0], index -> tab[0] = index);
        HudPageLayout.Captions captions = new HudPageLayout.Captions();
        final List<UiRow> moments = hudMoments(captions);
        final List<UiRow> looks = hudLooks(captions, details);

        final List<UiRow> common = new ArrayList<UiRow>();
        common.add(UiRow.custom("hud-preview", tr(OPTION + "hud_drag_hint"), preview).enabledWhen(details));
        final HudIndicatorCorner[] corners = HudIndicatorCorner.values();
        String[] cornerNames = new String[corners.length];
        for (int index = 0; index < corners.length; index++) {
            cornerNames[index] = named("hud_corner.", corners[index].configName());
        }
        common.add(choice(HudPreviewControl.CORNER_ROW, OPTION + "hud_corner", cornerNames,
                () -> indexOf(corners, draft.hudIndicatorCorner()),
                index -> draft.snapHudToCorner(corners[index]), draft::hudIndicatorCorner)
                .enabledWhen(details));
        String[] states = new String[HudPreviewControl.STATES.length];
        for (int index = 0; index < states.length; index++) {
            states[index] = tr(HUD + "state_"
                    + HudPreviewControl.STATES[index].name().toLowerCase(java.util.Locale.ROOT));
        }
        common.add(UiRow.choice("hud-state", tr(HUD + "state"), states, preview::state, preview::show)
                .enabledWhen(details));
        captions.working = tr(HUD + "state_working");
        captions.failed = tr(HUD + "state_failed");
        common.add(toggle("hud-marks", OPTION + "chat_marks", draft::hudChatMarks, draft::toggleHudChatMarks)
                .hint(tr(HUD + "marks_hint")));
        return page("hud", () -> {
            List<UiRow> rows = new ArrayList<UiRow>();
            rows.add(tabs);
            rows.addAll(tab[0] == 0 ? moments : looks);
            rows.addAll(common);
            return rows;
        }).views(() -> Integer.toString(tab[0]), () -> false).arrangedBy(new HudPageLayout(preview, captions));
    }

    /** When the status is shown; its switch is the last choice, because "never" answers the same question. */
    private List<UiRow> hudMoments(HudPageLayout.Captions captions) {
        final HudIndicatorVisibility[] moments = {HudIndicatorVisibility.ALWAYS,
                HudIndicatorVisibility.WHILE_TRANSLATING, HudIndicatorVisibility.WHILE_HOLDING};
        String[] modes = {"always", "active", "hold", "none"};
        String[] names = new String[modes.length];
        captions.modeHints = new String[modes.length];
        for (int index = 0; index < modes.length; index++) {
            names[index] = tr(HUD + "mode_" + modes[index]);
            captions.modeHints[index] = tr(HUD + "mode_" + modes[index] + "_hint");
        }
        List<UiRow> rows = new ArrayList<UiRow>();
        rows.add(track("hud-mode", UiRow.choice("hud-mode", tr(HUD + "tab_when"), names, () -> {
            if (!draft.hudIndicator()) {
                return moments.length;
            }
            // Only the older screens still offer to show it while translation is off and at no other time.
            return draft.hudIndicatorVisibility() == HudIndicatorVisibility.WHEN_DISABLED ? 1
                    : indexOf(moments, draft.hudIndicatorVisibility());
        }, index -> {
            if (draft.hudIndicator() != index < moments.length) {
                draft.toggleHudIndicator();
            }
            if (index < moments.length) {
                draft.setHudIndicatorVisibility(moments[index]);
            }
        }), () -> draft.hudIndicator() ? draft.hudIndicatorVisibility() : "none"));
        final String press = tr(HUD + "key_press");
        rows.add(UiRow.action("hud-key", tr(HUD + "key"), host::chooseHudKey)
                .value(() -> host.hudKey().isEmpty() ? press : host.hudKey()).hint(tr(HUD + "key_hint"))
                .visibleWhen(() -> draft.hudIndicator()
                        && draft.hudIndicatorVisibility() == HudIndicatorVisibility.WHILE_HOLDING));
        return rows;
    }

    private List<UiRow> hudLooks(HudPageLayout.Captions captions, BooleanSupplier details) {
        captions.color = tr(HUD + "color");
        captions.size = tr(HUD + "size");
        captions.margin = tr(HUD + "margin");
        List<UiRow> rows = new ArrayList<UiRow>();
        final HudIndicatorColor[] colors = HudIndicatorColor.values();
        String[] colorNames = new String[colors.length];
        for (int index = 0; index < colors.length; index++) {
            colorNames[index] = named("color.", colors[index].configName());
        }
        rows.add(choice("hud-color", OPTION + "hud_color", colorNames,
                () -> indexOf(colors, draft.hudIndicatorColor()),
                index -> draft.setHudIndicatorColor(colors[index]), draft::hudIndicatorColor)
                .enabledWhen(details));
        rows.add(steps("hud-size", OPTION + "hud_size", new String[] {"small", "medium", "large"},
                HUD_SIZES, draft::hudIndicatorSize, draft::setHudIndicatorSize).enabledWhen(details));
        rows.add(steps("hud-margin", OPTION + "hud_margin", new String[] {"near", "normal", "far"},
                HUD_MARGINS, draft::hudIndicatorMargin, draft::setHudIndicatorMargin).enabledWhen(details));
        rows.add(toggle("hud-text", HUD + "show_text", () -> draft.hudIndicatorContent() != HudIndicatorContent.DOT,
                () -> draft.setHudIndicatorContent(draft.hudIndicatorContent() == HudIndicatorContent.DOT
                        ? HudIndicatorContent.ACTIVITY : HudIndicatorContent.DOT)).enabledWhen(details));
        return rows;
    }

    /** Offers a few of many possible numbers; one set elsewhere stays and counts as the closest of them. */
    private UiRow steps(String id, String key, String[] names, final int[] values, final IntSupplier current,
            final IntConsumer select) {
        String[] options = new String[names.length];
        for (int index = 0; index < names.length; index++) {
            options[index] = tr(HUD + names[index]);
        }
        return choice(id, key, options, () -> {
            int closest = 0;
            for (int index = 1; index < values.length; index++) {
                if (Math.abs(values[index] - current.getAsInt()) < Math.abs(values[closest] - current.getAsInt())) {
                    closest = index;
                }
            }
            return closest;
        }, index -> select.accept(values[index]), current::getAsInt);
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
