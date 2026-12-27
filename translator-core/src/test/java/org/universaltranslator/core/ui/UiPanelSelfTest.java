package org.universaltranslator.core.ui;

import org.universaltranslator.core.HudIndicatorColor;
import org.universaltranslator.core.HudIndicatorContent;
import org.universaltranslator.core.HudIndicatorCorner;
import org.universaltranslator.core.HudIndicatorSettings;
import org.universaltranslator.core.HudIndicatorVisibility;
import org.universaltranslator.core.OfflineModel;
import org.universaltranslator.core.SettingsDraft;
import org.universaltranslator.core.SettingsSelectionList;
import org.universaltranslator.core.TranslationDisplayMode;
import org.universaltranslator.core.TranslationQuality;
import org.universaltranslator.core.TranslationTextColor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Drives the self-drawn settings panel without Minecraft.
 *
 * <p>The panel is drawn on a recording canvas and then clicked where its own text appeared, so these
 * checks fail when something is drawn where it cannot be hit, which no compiler or resource gate sees.
 */
public final class UiPanelSelfTest {
    private static final int WIDTH = 480;
    private static final int HEIGHT = 252;
    private static final UiMetrics METRICS = value -> {
        int width = 0;
        for (int index = 0; index < value.length(); index++) {
            width += value.charAt(index) < 0x80 ? 6 : 9;
        }
        return width;
    };

    private UiPanelSelfTest() {
    }

    public static void run() {
        fitsTextIntoItsBox();
        keepsEveryPageInsideThePanel();
        clicksLandWhereControlsAreDrawn();
        keepsAnOpenListModal();
        choosesFromAScrolledList();
        reachesEveryControlByKeyboard();
        leavesTypingToTheFocusedField();
        showsOnlyTheSelectedProvidersRows();
        countsUnsavedChanges();
        dragsTheHudPreview();
        setsTheHudFromThePicture();
        reachesThePictureByKeyboard();
        fallsBackToPlainHudRows();
        leavesRoomAroundThePanel();
        keepsDirectChoicesInRange();
        roundsCornersWithoutGaps();
        keepsEveryThemeReadable();
        switchesTheAppearance();
        drawsTheEntryButton();
    }

    private static void fitsTextIntoItsBox() {
        equal("abc", UiText.ellipsize(METRICS, "abc", 18));
        equal("a...", UiText.ellipsize(METRICS, "abcdef", 24));
        equal("", UiText.ellipsize(METRICS, "abcdef", 10));
        equal("", UiText.ellipsize(METRICS, null, 40));
        // An emoji is two chars; cutting between them would draw a replacement glyph.
        equal("...", UiText.ellipsize(METRICS, "\uD83D\uDE00\uD83D\uDE00\uD83D\uDE00", 30));

        equal("[hello, world]", UiText.wrap(METRICS, "hello world", 40, 2).toString());
        equal(2, UiText.wrap(METRICS, "\u7FFB\u8B6F\u7FFB\u8B6F\u7FFB\u8B6F", 30, 2).size());
        equal(0, UiText.wrap(METRICS, "  ", 30, 2).size());
        // Narrower than a single glyph must still terminate.
        check(UiText.wrap(METRICS, "\u7FFB\u8B6F", 5, 3).size() <= 3, "narrow wrap");
        for (String line : UiText.wrap(METRICS, "one two three four five six seven eight", 60, 2)) {
            check(METRICS.width(line) <= 60, line);
        }

        equal("Workers", UiText.label("Workers: "));
        equal("\u670D\u52D9", UiText.label("\u670D\u52D9\uFF1A"));
        equal("", UiText.label(null));
    }

    private static void keepsEveryPageInsideThePanel() {
        int[] widths = {200, 320, 427, WIDTH, 640, 960};
        int[] heights = {160, 200, 240, HEIGHT, 360, 540};
        for (boolean verbose : new boolean[] {false, true}) {
            for (String provider : new String[] {"offline", "deepseek", "libretranslate", "baidu"}) {
                Fixture fixture = new Fixture(provider, verbose);
                for (int page = 0; page < 5; page++) {
                    for (int width : widths) {
                        for (int height : heights) {
                            String at = fixture.panel.activePage() + " " + provider + " " + width + "x" + height;
                            fixture.panel.setMessage("A long failure message that has to wrap or be cut", UiTone.ERROR);
                            fixture.draw(width, height, width / 2, height / 2);
                            fixture.canvas.checkInside(width, height, at);
                            fixture.canvas.checkNoOverlap(at);
                            fixture.canvas.find("SAVE");
                            fixture.canvas.find("CANCEL");
                        }
                    }
                    fixture.draw();
                    fixture.nextPage();
                }
            }
        }
    }

    private static void clicksLandWhereControlsAreDrawn() {
        Fixture fixture = new Fixture("deepseek", false);
        check(!fixture.draft.enabled(), "initial state");
        fixture.click("automatic");
        check(fixture.draft.enabled(), "clicking a label flips its toggle");
        fixture.click("display_bilingual");
        equal(TranslationDisplayMode.ORIGINAL_AND_TRANSLATED, fixture.draft.displayMode());
        fixture.click("display_translated");
        equal(TranslationDisplayMode.TRANSLATED_ONLY, fixture.draft.displayMode());
        fixture.click("diagnostics.title");
        check(fixture.calls.contains("diagnostics"), "action row");
        fixture.click("SAVE");
        check(fixture.calls.contains("save"), "save");
        fixture.click("CANCEL");
        check(fixture.calls.contains("cancel"), "cancel");

        fixture.click("tab.outgoing");
        equal("outgoing", fixture.panel.activePage());
        fixture.click("outgoing_target");
        check(!fixture.panel.listOpen(), "a disabled row must not open its list");
        // Nothing may react outside the panel.
        fixture.draw();
        check(!fixture.panel.click(1, 1), "backdrop");
    }

    private static void keepsAnOpenListModal() {
        Fixture fixture = new Fixture("deepseek", false);
        fixture.click("target_preset");
        check(fixture.panel.listOpen(), "drop-down opens");
        Text save = fixture.canvas.find("SAVE");
        fixture.draw();
        check(!fixture.panel.click(save.x + 1, save.y + 1), "the dismissing click is not a control click");
        check(!fixture.panel.listOpen(), "a click outside closes the list");
        check(fixture.calls.isEmpty(), "the dismissing click must not save");
        check(!fixture.panel.closeList(), "nothing left for ESC to close");

        fixture.click("target_preset");
        check(fixture.panel.closeList(), "ESC closes the list first");
        check(!fixture.panel.listOpen(), "closed");
    }

    private static void choosesFromAScrolledList() {
        Fixture fixture = new Fixture("deepseek", false);
        fixture.click("tab.engine");
        fixture.click("option.provider");
        String[] providers = SettingsSelectionList.values(SettingsSelectionList.Kind.PROVIDER);
        String last = "name:" + providers[providers.length - 1];
        // The first frame scrolls to the selected entry; the wheel takes over from there.
        fixture.draw();
        for (int turn = 0; turn < providers.length; turn++) {
            fixture.panel.wheel(-1.0D);
        }
        fixture.draw();
        fixture.canvas.checkInside(WIDTH, HEIGHT, "provider list");
        Text option = fixture.canvas.find(last);
        check(fixture.panel.click(option.x + 1, option.y + 1), "choose the last provider");
        equal(providers[providers.length - 1], fixture.draft.provider());
        check(fixture.calls.contains("provider-changed"), "stored editor values are loaded");
    }

    private static void reachesEveryControlByKeyboard() {
        Fixture fixture = new Fixture("deepseek", false);
        fixture.click("tab.engine");
        // A short window: every focused row has to be scrolled into view.
        Set<String> spoken = new HashSet<String>();
        for (int step = 0; step < 40; step++) {
            fixture.panel.key(UiKey.NEXT);
            fixture.draw(320, 200, 0, 0);
            String narration = fixture.panel.narration();
            check(!narration.isEmpty(), "every stop is narrated");
            spoken.add(narration);
            if (narration.equals("DARK-MODE") || narration.startsWith("ACCENT")) {
                // Drawn as icons at this width; switchesTheAppearance covers them.
                continue;
            }
            int separator = narration.indexOf(": ");
            fixture.canvas.find(separator < 0 ? narration : narration.substring(0, separator));
        }
        for (String expected : new String[] {"SAVE", "CANCEL", "tab.engine", "llm.fetch_models",
                "diagnostics.prompt_apply"}) {
            boolean found = false;
            for (String narration : spoken) {
                found |= narration.contains(expected);
            }
            check(found, expected + " in " + spoken);
        }

        fixture = new Fixture("deepseek", false);
        fixture.draw();
        fixture.panel.key(UiKey.NEXT);
        fixture.panel.key(UiKey.DOWN);
        equal("scopes", fixture.panel.activePage());
        fixture.panel.key(UiKey.UP);
        equal("general", fixture.panel.activePage());
        fixture.panel.key(UiKey.NEXT);
        fixture.panel.key(UiKey.LEFT);
        check(!fixture.draft.enabled(), "left never switches on");
        fixture.panel.key(UiKey.RIGHT);
        fixture.panel.key(UiKey.RIGHT);
        check(fixture.draft.enabled(), "right switches on and stays on");
        fixture.panel.key(UiKey.ACTIVATE);
        check(!fixture.draft.enabled(), "activate flips");
        fixture.panel.key(UiKey.DOWN);
        String before = fixture.draft.targetLanguage();
        fixture.panel.key(UiKey.ACTIVATE);
        fixture.draw();
        fixture.panel.key(UiKey.DOWN);
        fixture.panel.key(UiKey.ACTIVATE);
        check(!fixture.panel.listOpen(), "choosing closes the list");
        check(!before.equals(fixture.draft.targetLanguage()), "keyboard choice is applied");
        fixture.panel.key(UiKey.PREVIOUS);
        fixture.panel.key(UiKey.PREVIOUS);
        fixture.panel.key(UiKey.PREVIOUS);
        equal("SAVE", fixture.panel.narration());
        fixture.panel.key(UiKey.ACTIVATE);
        check(fixture.calls.contains("save"), "save by keyboard");
    }

    private static void leavesTypingToTheFocusedField() {
        Fixture fixture = new Fixture("deepseek", false);
        fixture.click("tab.scopes");
        fixture.draw();
        UiRect bounds = fixture.panel.fieldBounds(SettingsPages.FIELD_BLOCKED);
        check(bounds != null && bounds.width() > 40, "field is laid out");
        fixture.panel.click(bounds.left + 1, bounds.top + 1);
        equal(SettingsPages.FIELD_BLOCKED, fixture.panel.focusedField());
        check(!fixture.panel.key(UiKey.LEFT), "arrow belongs to the text cursor");
        check(!fixture.panel.key(UiKey.ACTIVATE), "space belongs to the text");
        check(fixture.panel.key(UiKey.NEXT), "tab leaves the field");
        equal(SettingsPages.FIELD_KINDS, fixture.panel.focusedField());
        fixture.panel.openList("chat", new String[] {"x"}, -1, index -> { });
        equal(null, fixture.panel.focusedField());
        fixture.panel.closeList();
        fixture.click("tab.general");
        fixture.draw();
        equal(null, fixture.panel.fieldBounds(SettingsPages.FIELD_BLOCKED));
        equal(null, fixture.panel.focusedField());
    }

    private static void showsOnlyTheSelectedProvidersRows() {
        assertEngineRows("offline", "option.download", "engine.test", "engine.check", "llm.title");
        assertEngineRows("deepseek", "llm.title", "option.download", "engine.check");
        assertEngineRows("libretranslate", "engine.test", "option.download", "llm.title", "engine.check");
        assertEngineRows("baidu", "engine.check", "option.download", "llm.title", "engine.test");
    }

    private static void assertEngineRows(String provider, String present, String... absent) {
        Fixture fixture = new Fixture(provider, false);
        fixture.click("tab.engine");
        fixture.draw(960, 540, 0, 0);
        fixture.canvas.find(present);
        for (String label : absent) {
            check(!fixture.canvas.has(label), provider + " must not show " + label);
        }
        equal("libretranslate".equals(provider),
                fixture.panel.fieldBounds(SettingsPages.FIELD_ENDPOINT) != null);
    }

    private static void countsUnsavedChanges() {
        Fixture fixture = new Fixture("deepseek", false);
        equal(0, fixture.pages.changes());
        fixture.draft.toggleEnabled();
        fixture.draft.setCustomPromptText("Be brief");
        fixture.draft.setQuality(TranslationQuality.HIGH);
        equal(3, fixture.pages.changes());
        fixture.pages.markPromptSaved();
        equal(1, fixture.pages.changes());
        fixture.draft.toggleEnabled();
        equal(0, fixture.pages.changes());
        fixture.draft.applyLlmSettings("https://other.example.test", "m", "k");
        check(fixture.pages.changes() > 0, "editor values count");
        fixture.pages.markSaved();
        equal(0, fixture.pages.changes());
    }

    private static void dragsTheHudPreview() {
        Fixture fixture = new Fixture("deepseek", false);
        fixture.click("tab.hud");
        fixture.draw();
        Fill handle = fixture.canvas.findFill(HudIndicatorColor.GOLD.argb());
        fixture.panel.click(handle.left + 2, handle.top + 2);
        check(fixture.panel.drag(handle.left + 12, handle.top + 7), "drag follows");
        check(fixture.panel.release(), "drag ends");
        check(!fixture.panel.drag(0, 0), "no drag after release");
        check(fixture.draft.hudIndicatorOffsetX() > 0 && fixture.draft.hudIndicatorOffsetY() > 0, "offset moved");
        check(!fixture.draft.hudDragging(), "draft drag ended");
        equal(1, fixture.pages.changes());
    }

    private static void setsTheHudFromThePicture() {
        Fixture fixture = new Fixture("deepseek", false);
        fixture.click("tab.hud");
        fixture.draw();
        check(!fixture.canvas.has("option.hud_corner"), "the picture replaces the plain rows");
        fixture.clickUnder("hud.moments", 92);
        equal(HudIndicatorVisibility.WHEN_DISABLED, fixture.draft.hudIndicatorVisibility());
        fixture.clickUnder("hud.moments", 8);
        equal(HudIndicatorVisibility.ALWAYS, fixture.draft.hudIndicatorVisibility());
        fixture.clickUnder("hud.text", 55);
        equal(HudIndicatorContent.LANGUAGE, fixture.draft.hudIndicatorContent());

        fixture.draw();
        Fill purple = fixture.canvas.findFill(HudIndicatorColor.LIGHT_PURPLE.argb());
        fixture.panel.click(purple.left + 1, purple.top + 1);
        equal(HudIndicatorColor.LIGHT_PURPLE, fixture.draft.hudIndicatorColor());

        // A slider follows the pointer past its ends without leaving the range.
        fixture.draw();
        Text size = fixture.canvas.exactly("hud.size");
        check(fixture.panel.click(size.x + 1, size.y + 14), "press the slider");
        equal(HudIndicatorSettings.MIN_SIZE, fixture.draft.hudIndicatorSize());
        fixture.panel.drag(WIDTH, 0);
        equal(HudIndicatorSettings.MAX_SIZE, fixture.draft.hudIndicatorSize());
        check(fixture.panel.release(), "slider released");

        // Dragging to the far side changes the corner, and a corner target removes the offset again.
        fixture.draw();
        Fill scene = fixture.canvas.findFill(fixture.appearance.theme().scene);
        Fill handle = fixture.canvas.findFill(HudIndicatorColor.LIGHT_PURPLE.argb());
        fixture.panel.click(handle.left + 2, handle.top + 2);
        equal(HudIndicatorCorner.TOP_LEFT, fixture.draft.hudIndicatorCorner());
        equal(0, fixture.draft.hudIndicatorOffsetX());
        fixture.panel.drag(handle.left + 122, handle.top + 22);
        equal(HudIndicatorCorner.TOP_RIGHT, fixture.draft.hudIndicatorCorner());
        fixture.panel.drag(WIDTH * 2, HEIGHT * 2);
        fixture.panel.release();
        equal(HudIndicatorCorner.BOTTOM_RIGHT, fixture.draft.hudIndicatorCorner());
        equal(WIDTH - fixture.draft.hudIndicatorSize(), fixture.draft.hudLeft(WIDTH));
        equal(HEIGHT - fixture.draft.hudIndicatorSize(), fixture.draft.hudTop(HEIGHT));
        fixture.draw();
        // The first part of a rounded shape spans its full height but not its full width.
        fixture.panel.click(scene.left + 4, scene.top + 4);
        equal(HudIndicatorCorner.TOP_LEFT, fixture.draft.hudIndicatorCorner());
        equal(0, fixture.draft.hudIndicatorOffsetX());
        equal(0, fixture.draft.hudIndicatorOffsetY());

        // With the indicator off, only its switch reacts.
        fixture.draw();
        Text toggle = fixture.canvas.exactly("option.hud_indicator");
        fixture.panel.click(toggle.x + 1, toggle.y + 1);
        check(!fixture.draft.hudIndicator(), "switched off");
        fixture.clickUnder("hud.moments", 92);
        equal(HudIndicatorVisibility.ALWAYS, fixture.draft.hudIndicatorVisibility());
    }

    private static void reachesThePictureByKeyboard() {
        Fixture fixture = new Fixture("deepseek", false);
        fixture.click("tab.hud");
        Set<String> spoken = new HashSet<String>();
        for (int step = 0; step < 14; step++) {
            fixture.panel.key(UiKey.NEXT);
            fixture.draw();
            fixture.canvas.checkInside(WIDTH, HEIGHT, "focused picture");
            fixture.canvas.checkNoOverlap("focused picture");
            String narration = fixture.panel.narration();
            int separator = narration.indexOf(": ");
            spoken.add(separator < 0 ? narration : narration.substring(0, separator));
            if (narration.startsWith("option.hud_margin")) {
                fixture.panel.key(UiKey.RIGHT);
                equal(5, fixture.draft.hudIndicatorMargin());
                break;
            }
        }
        for (String expected : new String[] {"option.hud_indicator", "option.hud_corner", "option.hud_color",
                "option.hud_size", "option.hud_margin"}) {
            check(spoken.contains(expected), expected + " in " + spoken);
        }
    }

    private static void fallsBackToPlainHudRows() {
        Fixture fixture = new Fixture("deepseek", false);
        fixture.click("tab.hud");
        fixture.draw(320, 200, 0, 0);
        check(!fixture.canvas.has("hud.moments"), "too small for the picture");
        fixture.canvas.find("option.hud_corner");
        Fill handle = fixture.canvas.findFill(HudIndicatorColor.GOLD.argb());
        fixture.panel.click(handle.left + 2, handle.top + 2);
        fixture.panel.drag(handle.left + 8, handle.top + 2);
        fixture.panel.release();
        check(fixture.draft.hudIndicatorOffsetX() > 0, "the small preview can be dragged too");
    }

    private static void leavesRoomAroundThePanel() {
        for (int[] window : new int[][] {{WIDTH, HEIGHT}, {427, 240}, {640, 360}, {960, 540}}) {
            UiRect panel = UiPanelLayout.calculate(window[0], window[1], 64, true).panel;
            check(panel.left * 26 >= window[0] && (window[0] - panel.right) * 26 >= window[0],
                    "side margin at " + window[0]);
            check(panel.top * 21 >= window[1] && (window[1] - panel.bottom) * 21 >= window[1],
                    "top margin at " + window[1]);
        }
    }

    private static void keepsDirectChoicesInRange() {
        Fixture fixture = new Fixture("deepseek", false);
        fixture.draft.setHudIndicatorSize(999);
        equal(16, fixture.draft.hudIndicatorSize());
        fixture.draft.setHudIndicatorMargin(-5);
        equal(0, fixture.draft.hudIndicatorMargin());
        SettingsDraft.workerChoices()[0] = 99;
        equal(1, SettingsDraft.workerChoices()[0]);
        // A hand-edited worker count is none of the choices; it is shown as it is, not replaced.
        fixture.draft.setWorkers(5);
        fixture.click("tab.engine");
        fixture.draw(960, 540, 0, 0);
        fixture.canvas.find("5");
        equal(5, fixture.draft.workers());
    }

    private static void roundsCornersWithoutGaps() {
        for (int radius = 0; radius <= 24; radius++) {
            for (int size : new int[] {1, 2, 5, 14, 40}) {
                int[][] covered = new int[size][size + 3];
                UiShapes.roundFill(new UiCanvas() {
                    @Override
                    public void fill(int left, int top, int right, int bottom, int argb) {
                        for (int y = top; y < bottom; y++) {
                            for (int x = left; x < right; x++) {
                                covered[y][x] = 1;
                            }
                        }
                    }

                    @Override
                    public void text(String value, int x, int y, int argb) {
                    }
                }, 0, 0, size + 3, size, radius, 0xFFFFFFFF);
                int previous = 0;
                for (int y = 0; y < size; y++) {
                    int width = 0;
                    for (int x = 0; x < size + 3; x++) {
                        equal(covered[y][x], covered[size - 1 - y][x]);
                        equal(covered[y][x], covered[y][size + 2 - x]);
                        width += covered[y][x];
                    }
                    check(width > 0, "empty row at radius " + radius);
                    if (y < (size + 1) / 2) {
                        check(width >= previous, "a corner must only widen towards the middle");
                        previous = width;
                    }
                }
                if (radius >= 3 && size >= 14) {
                    equal(0, covered[0][0]);
                }
            }
        }
    }

    private static void keepsEveryThemeReadable() {
        for (UiAccent accent : UiAccent.values()) {
            for (boolean light : new boolean[] {false, true}) {
                UiTheme theme = new UiAppearance(light, accent).theme();
                String at = accent + (light ? " light " : " dark ");
                for (int surface : new int[] {theme.panel, theme.chrome, theme.rowHover, theme.control}) {
                    readable(theme.text, surface, at + "text");
                    readable(theme.textMuted, surface, at + "muted");
                }
                for (int surface : new int[] {theme.panel, theme.chrome}) {
                    readable(theme.accent, surface, at + "accent");
                    readable(theme.success, surface, at + "success");
                    readable(theme.warning, surface, at + "warning");
                    readable(theme.error, surface, at + "error");
                }
                readable(theme.onAccent, theme.accent, at + "accented button");
                readable(theme.onAccent, theme.accentHover, at + "accented button, hovered");
                readable(theme.text, theme.controlHover, at + "hovered control");
                readable(theme.text, theme.tabActive, at + "chosen card");
                readable(theme.sceneText, theme.scene, at + "preview label");
            }
        }
        equal(UiAccent.CYAN, UiAccent.fromConfig("no such colour"));
        equal(UiAccent.PINK, UiAccent.fromConfig(" Pink "));
        check(!UiAppearance.fromConfig(null, null).light(), "dark is the default");
    }

    /** WCAG contrast for normal text. */
    private static void readable(int first, int second, String at) {
        double a = luminance(first);
        double b = luminance(second);
        double contrast = (Math.max(a, b) + 0.05D) / (Math.min(a, b) + 0.05D);
        check(contrast >= 4.5D, at + ": contrast " + contrast);
    }

    private static double luminance(int argb) {
        double[] weights = {0.2126D, 0.7152D, 0.0722D};
        double sum = 0.0D;
        for (int channel = 0; channel < 3; channel++) {
            double value = (argb >>> (16 - channel * 8) & 0xFF) / 255.0D;
            sum += weights[channel] * (value <= 0.03928D ? value / 12.92D
                    : Math.pow((value + 0.055D) / 1.055D, 2.4D));
        }
        return sum;
    }

    private static void switchesTheAppearance() {
        Fixture fixture = new Fixture("deepseek", false);
        fixture.draw();
        fixture.canvas.findFill(new UiAppearance(false, UiAccent.CYAN).theme().panel);
        fixture.click("DARK-MODE");
        check(fixture.appearance.light(), "the switch turns the light theme on");
        fixture.draw();
        fixture.canvas.findFill(new UiAppearance(true, UiAccent.CYAN).theme().panel);
        fixture.canvas.find("LIGHT-MODE");

        fixture.click("ACCENT");
        check(fixture.panel.listOpen(), "the accent button opens a list");
        fixture.draw();
        fixture.canvas.checkInside(WIDTH, HEIGHT, "accent list");
        fixture.canvas.findFill(UiAccent.PURPLE.color(true));
        Text purple = fixture.canvas.find("accent-purple");
        fixture.panel.click(purple.x + 1, purple.y + 1);
        equal(UiAccent.PURPLE, fixture.appearance.accent());
        check(fixture.appearance.light(), "the accent keeps the theme");
        equal(0, fixture.pages.changes());

        // Too narrow for captions: the buttons stay, as icons, and stay reachable.
        fixture.draw(240, 200, 0, 0);
        check(!fixture.canvas.has("LIGHT-MODE"), "captions give way to the message");
        for (int step = 0; step < 40 && !"LIGHT-MODE".equals(fixture.panel.narration()); step++) {
            fixture.panel.key(UiKey.NEXT);
        }
        fixture.panel.key(UiKey.ACTIVATE);
        check(!fixture.appearance.light(), "back to dark by keyboard");
    }

    private static void drawsTheEntryButton() {
        UiTheme theme = UiAppearance.DEFAULT.theme();
        int width = UiEntryButton.width(METRICS, "OPEN", 132);
        check(width < 132, "the button fits its label");
        equal(132, UiEntryButton.width(METRICS, "A very long label that does not fit the button", 132));
        for (boolean highlighted : new boolean[] {false, true}) {
            Recorder canvas = new Recorder();
            UiEntryButton.draw(canvas, METRICS, theme, new UiRect(0, 0, width, 20), "OPEN", highlighted);
            equal("OPEN", canvas.find("OPEN").value);
            canvas.checkInside(width, 20, "entry button");
        }
    }

    // ------------------------------------------------------------------ harness

    private static final class Fixture implements SettingsPages.Host {
        private final boolean verbose;
        private final SettingsDraft draft;
        private final SettingsPages pages;
        private final UiPanel panel;
        private final List<String> calls = new ArrayList<String>();
        private UiAppearance appearance = UiAppearance.DEFAULT;
        private Recorder canvas = new Recorder();
        /** Large steps, so every animation has finished by the next frame. */
        private long clock = 10_000_000_000L;

        private Fixture(String provider, boolean verbose) {
            this.verbose = verbose;
            this.draft = SettingsDraft.builder()
                    .animatedUi(true).hudIndicator(true)
                    .offlineModel(OfflineModel.LITE)
                    .displayMode(TranslationDisplayMode.TRANSLATED_ONLY)
                    .translatedTextColor(TranslationTextColor.AQUA)
                    .hudIndicatorCorner(HudIndicatorCorner.TOP_LEFT)
                    .hudIndicatorSize(6).hudIndicatorMargin(4)
                    .hudIndicatorColor(HudIndicatorColor.GOLD)
                    .hudIndicatorContent(HudIndicatorContent.DOT)
                    .hudIndicatorVisibility(HudIndicatorVisibility.ALWAYS)
                    .provider(provider)
                    .llmEndpoint("https://api.example.test/v1/chat/completions/with/a/long/path")
                    .llmApiKey("key").llmModel("model")
                    .targetLanguage("zh-TW").outgoingTargetLanguage("en")
                    .quality(TranslationQuality.STANDARD).workers(4).batchSize(4)
                    .build();
            this.pages = new SettingsPages(draft, this);
            this.panel = new UiPanel(METRICS, "TITLE", pages.pages(), "CANCEL", () -> calls.add("cancel"),
                    "SAVE", () -> calls.add("save")).animatedWhen(draft::animatedUi)
                    .themedBy(() -> appearance)
                    .appearanceControls(value -> appearance = value, "DARK-MODE", "LIGHT-MODE", "ACCENT",
                            accentNames());
            this.panel.setStatus("running", UiTone.SUCCESS);
        }

        private static String[] accentNames() {
            UiAccent[] accents = UiAccent.values();
            String[] names = new String[accents.length];
            for (int index = 0; index < accents.length; index++) {
                names[index] = "accent-" + accents[index].configName();
            }
            return names;
        }

        private void draw() {
            draw(WIDTH, HEIGHT, 0, 0);
        }

        private void draw(int width, int height, int mouseX, int mouseY) {
            canvas = new Recorder();
            clock += 1_000_000_000L;
            panel.draw(canvas, width, height, mouseX, mouseY, clock);
            canvas.overlay = panel.listOpen();
            panel.drawOverlay(canvas, mouseX, mouseY);
        }

        private void click(String text) {
            draw();
            Text target = canvas.find(text);
            panel.click(target.x + 1, target.y + 1);
        }

        /** Clicks the card {@code offset} pixels right of its group's caption; card names may be cut. */
        private void clickUnder(String caption, int offset) {
            draw();
            Text group = canvas.exactly(caption);
            panel.click(group.x + offset, group.y + 20);
        }

        private void nextPage() {
            String[] order = {"general", "scopes", "engine", "outgoing", "hud"};
            for (int index = 0; index + 1 < order.length; index++) {
                if (order[index].equals(panel.activePage())) {
                    click("tab." + order[index + 1]);
                    return;
                }
            }
        }

        @Override
        public String translate(String key, Object... arguments) {
            // Keeps the last two segments, which are unique, and pads them in the verbose variant.
            int cut = key.lastIndexOf('.', key.lastIndexOf('.') - 1);
            String name = key.substring(cut + 1).replace("universal_translator.", "");
            if (verbose && !name.startsWith("tab.")) {
                name = name + " with a much longer translation than usual";
            }
            return arguments.length == 0 ? name : name + ": " + arguments[0];
        }

        @Override
        public String optionName(SettingsSelectionList.Kind kind, String value) {
            return "name:" + value;
        }

        @Override
        public void providerChanged() { calls.add("provider-changed"); }

        @Override
        public void pickModel() { calls.add("pick-model"); }

        @Override
        public void fetchModels() { calls.add("fetch-models"); }

        @Override
        public void openLlmEditor() { calls.add("llm"); }

        @Override
        public void testConnection() { calls.add("test"); }

        @Override
        public void applyPrompt() { calls.add("prompt"); }

        @Override
        public void openDiagnostics() { calls.add("diagnostics"); }
    }

    private static final class Text {
        private final String value;
        private final int x;
        private final int y;
        private final int color;

        private Text(String value, int x, int y, int color) {
            this.value = value;
            this.x = x;
            this.y = y;
            this.color = color;
        }
    }

    private static final class Fill {
        private final int left;
        private final int top;
        private final int right;
        private final int bottom;
        private final int color;

        private Fill(int left, int top, int right, int bottom, int color) {
            this.left = left;
            this.top = top;
            this.right = right;
            this.bottom = bottom;
            this.color = color;
        }
    }

    private static final class Recorder implements UiCanvas {
        private final List<Text> texts = new ArrayList<Text>();
        private final List<Fill> fills = new ArrayList<Fill>();
        private boolean overlay;

        @Override
        public void fill(int left, int top, int right, int bottom, int argb) {
            fills.add(new Fill(left, top, right, bottom, argb));
        }

        @Override
        public void text(String value, int x, int y, int argb) {
            if (!value.isEmpty()) {
                texts.add(new Text(value, x, y, argb));
            }
        }

        /** The last match, because later drawing is on top. A cut label still matches its start. */
        private Text match(String wanted) {
            for (int index = texts.size() - 1; index >= 0; index--) {
                String value = texts.get(index).value;
                if (value.equals(wanted) || value.contains(wanted) && wanted.length() > 1) {
                    return texts.get(index);
                }
                if (value.endsWith("...") && value.length() > 5
                        && wanted.startsWith(value.substring(0, value.length() - 3))) {
                    return texts.get(index);
                }
            }
            return null;
        }

        private boolean has(String wanted) {
            return match(wanted) != null;
        }

        private Text find(String wanted) {
            Text found = match(wanted);
            if (found == null) {
                List<String> drawn = new ArrayList<String>();
                for (Text text : texts) {
                    drawn.add(text.value);
                }
                throw new AssertionError("\"" + wanted + "\" was not drawn; drawn: " + drawn);
            }
            return found;
        }

        /** For names whose start another, cut text shares, which {@link #find} could not tell apart. */
        private Text exactly(String wanted) {
            for (Text text : texts) {
                if (text.value.equals(wanted)) {
                    return text;
                }
            }
            throw new AssertionError("\"" + wanted + "\" was not drawn uncut");
        }

        private Fill findFill(int color) {
            for (Fill fill : fills) {
                if (fill.color == color) {
                    return fill;
                }
            }
            throw new AssertionError("No fill with colour " + Integer.toHexString(color));
        }

        private void checkInside(int width, int height, String at) {
            for (Fill fill : fills) {
                check(fill.left >= 0 && fill.top >= 0 && fill.right <= width && fill.bottom <= height,
                        at + ": fill outside the screen " + fill.left + "," + fill.top + "," + fill.right
                                + "," + fill.bottom);
            }
            for (Text text : texts) {
                check((text.color >>> 24) == 0xFF, at + ": translucent text " + text.value);
                check(text.x >= 0 && text.x + METRICS.width(text.value) <= width
                        && text.y >= 0 && text.y + 8 <= height, at + ": text outside the screen " + text.value);
            }
        }

        private void checkNoOverlap(String at) {
            check(!overlay, "an open list covers text on purpose");
            for (int first = 0; first < texts.size(); first++) {
                for (int second = first + 1; second < texts.size(); second++) {
                    Text a = texts.get(first);
                    Text b = texts.get(second);
                    boolean apart = a.x + METRICS.width(a.value) <= b.x || b.x + METRICS.width(b.value) <= a.x
                            || a.y + 8 <= b.y || b.y + 8 <= a.y;
                    check(apart, at + ": \"" + a.value + "\" overlaps \"" + b.value + "\"");
                }
            }
        }
    }

    private static void check(boolean condition, String detail) {
        if (!condition) {
            throw new AssertionError(detail);
        }
    }

    private static void equal(Object expected, Object actual) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError("Expected: " + expected + ", actual: " + actual);
        }
    }
}
