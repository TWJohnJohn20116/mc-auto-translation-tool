package org.universaltranslator.core.ui;

import org.universaltranslator.core.HudIndicatorColor;
import org.universaltranslator.core.HudIndicatorContent;
import org.universaltranslator.core.HudIndicatorCorner;
import org.universaltranslator.core.HudIndicatorVisibility;
import org.universaltranslator.core.HudStatus;
import org.universaltranslator.core.OfflineModel;
import org.universaltranslator.core.RenderTranslationSession;
import org.universaltranslator.core.SettingsDraft;
import org.universaltranslator.core.SettingsSelectionList;
import org.universaltranslator.core.StoredTranslations;
import org.universaltranslator.core.TextKind;
import org.universaltranslator.core.TranslationCache;
import org.universaltranslator.core.TranslationNotebook;
import org.universaltranslator.core.TranslationProvider;
import org.universaltranslator.core.TranslationProviderCatalog;
import org.universaltranslator.core.TranslationDisplayMode;
import org.universaltranslator.core.TranslationQuality;
import org.universaltranslator.core.TranslationRequest;
import org.universaltranslator.core.TranslationTextColor;
import org.universaltranslator.core.provider.CustomService;
import org.universaltranslator.core.provider.OfflineModelFiles;
import org.universaltranslator.core.provider.OnlineProviderConfig;
import org.universaltranslator.core.provider.ServiceField;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.stream.Stream;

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
        keepsEveryServiceInsideThePanel();
        clicksLandWhereControlsAreDrawn();
        keepsAnOpenListModal();
        choosesFromAScrolledList();
        reachesEveryControlByKeyboard();
        leavesTypingToTheFocusedField();
        showsOnlyWhatTheServiceReads();
        showsTheEngineWithoutScrolling();
        choosesAService();
        addsAService();
        turnsTheOldServiceIntoAnAddedOne();
        managesTheOfflineModels();
        hidesStoredKeys();
        showsTheTestBesideItsButton();
        choosesAModel();
        writesThePrompt();
        setsTheSpeedWithSliders();
        countsUnsavedChanges();
        showsWhatTheGeneralPageDoes();
        switchesTheScopeCards();
        keepsSurfacesSetByHand();
        editsTheBlockedWords();
        showsMoreWordsThanFit();
        fallsBackToPlainScopeRows();
        dragsTheHudPreview();
        showsTheScreenAndACloseUp();
        choosesWhenTheHudIsShown();
        changesTheLooksOfTheHud();
        keepsBothHudTabsInsideThePanel();
        placesTheCapsule();
        reachesThePictureByKeyboard();
        fallsBackToPlainHudRows();
        listsTheStoredTranslations();
        changesAStoredTranslation();
        translatesAStoredOneAgain();
        asksBeforeClearingTheCache();
        scrollsTheStoredTranslations();
        leavesRoomAroundThePanel();
        keepsDirectChoicesInRange();
        roundsCornersWithoutGaps();
        keepsEveryThemeReadable();
        switchesTheAppearance();
        drawsTheEntryButton();
        editsTextWithSeveralLines();
        scrollsTheTextWithItsCursor();
        selectsPartsOfTheText();
        limitsWhatIsTyped();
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
                for (int page = 0; page < 6; page++) {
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

    private static void keepsEveryServiceInsideThePanel() {
        int[][] windows = {{200, 160}, {320, 200}, {427, 240}, {WIDTH, HEIGHT}, {960, 540}};
        for (boolean verbose : new boolean[] {false, true}) {
            for (String provider : TranslationProviderCatalog.values()) {
                Fixture fixture = new Fixture(provider, verbose);
                fixture.click("tab.engine");
                fixture.checkViews(windows, provider + " connection");
                if (fixture.shows("tab.speed")) {
                    fixture.click("tab.speed");
                    fixture.checkViews(windows, provider + " speed");
                }
                if (fixture.shows("tab.prompt")) {
                    fixture.click("tab.style");
                    fixture.checkViews(windows, provider + " style");
                    fixture.click("tab.prompt");
                    fixture.checkViews(windows, provider + " built-in prompt");
                    fixture.choose("engine.prompt_use", "engine.prompt_own");
                    fixture.checkViews(windows, provider + " own prompt");
                    fixture.click("tab.connection");
                }
                if (fixture.shows("engine.choose")) {
                    fixture.click("engine.choose");
                    fixture.models.accept(Arrays.asList("a-model", "a-model-with-a-name-that-is-much-too-long-for-any-row"),
                            "");
                    fixture.checkViews(windows, provider + " models");
                    check(fixture.panel.dismiss(), "ESC leaves the models first");
                }
                fixture.click("engine.change");
                fixture.checkViews(windows, provider + " services");
                fixture.toBottom();
                fixture.click("custom.add");
                fixture.checkViews(windows, provider + " adding a service");
                check(fixture.panel.dismiss(), "ESC leaves the protocols first");
                check(fixture.panel.dismiss(), "ESC leaves the services first");
                check(!fixture.panel.dismiss(), "and the screen after that");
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
        fixture.click("general.target");
        check(fixture.panel.listOpen(), "drop-down opens");
        // The list is long enough to cover the other button.
        Text cancel = fixture.canvas.find("CANCEL");
        fixture.draw();
        check(!fixture.panel.click(cancel.x + 1, cancel.y + 1), "the dismissing click is not a control click");
        check(!fixture.panel.listOpen(), "a click outside closes the list");
        check(fixture.calls.isEmpty(), "the dismissing click must not cancel");
        check(!fixture.panel.closeList(), "nothing left for ESC to close");

        fixture.click("general.target");
        check(fixture.panel.closeList(), "ESC closes the list first");
        check(!fixture.panel.listOpen(), "closed");
    }

    private static void choosesFromAScrolledList() {
        Fixture fixture = new Fixture("deepseek", false);
        String[] options = new String[40];
        for (int index = 0; index < options.length; index++) {
            options[index] = "entry-" + (index + 10);
        }
        int[] chosen = {-1};
        fixture.draw();
        fixture.panel.openList("target-language", options, 3, index -> chosen[0] = index);
        // The first frame scrolls to the selected entry; the wheel takes over from there.
        fixture.draw();
        for (int turn = 0; turn < options.length; turn++) {
            fixture.panel.wheel(-1.0D);
        }
        fixture.draw();
        fixture.canvas.checkInside(WIDTH, HEIGHT, "long list");
        Text option = fixture.canvas.find("entry-49");
        check(fixture.panel.click(option.x + 1, option.y + 1), "choose the last entry");
        equal(39, chosen[0]);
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
            // The service card and the section tabs show their value instead of a label.
            int separator = narration.indexOf(": ");
            check(fixture.canvas.has(separator < 0 ? narration : narration.substring(0, separator))
                    || separator >= 0 && fixture.canvas.has(narration.substring(separator + 2)),
                    narration + " is focused but not on screen");
            check(!narration.contains(Fixture.STORED_KEY), "a key must not be read out");
        }
        for (String expected : new String[] {"SAVE", "CANCEL", "tab.engine", "name:deepseek", "tab.connection",
                "field.endpoint", "field.key: engine.clear", "field.model: engine.choose", "engine.test"}) {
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
        fixture.panel.key(UiKey.NEXT);
        fixture.panel.key(UiKey.NEXT);
        fixture.panel.key(UiKey.ENTER);
        check(fixture.draft.enabled(), "enter works like space on anything but a field");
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
        equal(null, fixture.panel.focusedField());
        equal("scopes.words: scopes.add", fixture.panel.narration());
        fixture.panel.key(UiKey.PREVIOUS);
        equal(SettingsPages.FIELD_BLOCKED, fixture.panel.focusedField());
        fixture.panel.openList("mixed", new String[] {"x"}, -1, index -> { });
        equal(null, fixture.panel.focusedField());
        fixture.panel.closeList();
        fixture.click("tab.general");
        fixture.draw();
        equal(null, fixture.panel.fieldBounds(SettingsPages.FIELD_BLOCKED));
        equal(null, fixture.panel.focusedField());
    }

    private static void showsOnlyWhatTheServiceReads() {
        assertEngine("offline", new String[] {"engine.download", "engine.fallback", "engine.model_lite"},
                "tab.speed", "tab.style", "tab.prompt", "engine.test", "field.endpoint");
        assertEngine("deepseek", new String[] {"tab.style", "tab.prompt", "field.key", "engine.choose", "engine.test"},
                "tab.speed", "engine.download");
        assertEngine("libretranslate", new String[] {"tab.speed", "field.key", "engine.test"},
                "tab.style", "tab.prompt", "engine.choose", "engine.download");
        assertEngine("deepl", new String[] {"tab.speed", "field.tier"}, "tab.style", "tab.prompt", "engine.choose");
        assertEngine("baidu", new String[] {"tab.speed", "APP ID", "field.key"}, "tab.style", "tab.prompt");

        Fixture fixture = new Fixture("baidu", false);
        fixture.click("tab.engine");
        fixture.click("tab.speed");
        fixture.draw();
        fixture.canvas.find("engine.workers");
        check(!fixture.canvas.has("engine.batch"), "a translation service gets no batches");
        check(!fixture.canvas.has("option.quality"), "nor a quality mode");
    }

    private static void assertEngine(String provider, String[] present, String... absent) {
        Fixture fixture = new Fixture(provider, false);
        fixture.click("tab.engine");
        fixture.draw(960, 540, 0, 0);
        for (String label : present) {
            fixture.canvas.find(label);
        }
        for (String label : absent) {
            check(!fixture.canvas.has(label), provider + " must not show " + label);
        }
        Set<String> boxes = new HashSet<String>();
        for (UiField field : fixture.pages.fields()) {
            check(boxes.add(field.id), "two boxes for " + field.id);
        }
        for (ServiceField field : ServiceField.of(provider)) {
            boolean typed = field.kind() != ServiceField.Kind.CHOICE;
            equal(typed, fixture.panel.fieldBounds(field.key()) != null);
            equal(typed, boxes.contains(field.key()));
        }
    }

    /** At the window the page was designed for, everything but the longest forms is on one screen. */
    private static void showsTheEngineWithoutScrolling() {
        Fixture fixture = new Fixture("azure-openai", false);
        fixture.click("tab.engine");
        fixture.draw();
        fixture.canvas.find("field.endpoint");
        fixture.canvas.find("engine.test");
        fixture.click("tab.style");
        fixture.draw();
        fixture.canvas.find("option.quality");
        fixture.canvas.find("engine.throughput");
        fixture.click("tab.prompt");
        fixture.choose("engine.prompt_use", "engine.prompt_own");
        fixture.draw();
        fixture.canvas.find("engine.prompt_use");
        UiRect editor = fixture.panel.fieldBounds("prompt");
        check(editor != null && editor.height() >= 40, "the editor has room for several lines");

        fixture = new Fixture("offline", false);
        fixture.click("tab.engine");
        fixture.draw();
        fixture.canvas.find("engine.model_lite");
        fixture.canvas.find("offline.folder");
    }

    private static void choosesAService() {
        Fixture fixture = new Fixture("deepseek", false);
        fixture.click("tab.engine");
        fixture.draft.setServiceValue("deepseek-model", "edited");
        fixture.click("engine.change");
        fixture.press("name:baidu");
        equal("baidu", fixture.draft.provider());
        fixture.draw();
        fixture.canvas.find("status.missing: APP ID");
        equal("status.missing: APP ID", fixture.pages.missingCredential());
        fixture.type("baidu-app-id", "2024");
        fixture.type("baidu-secret", " typed ");
        equal(null, fixture.pages.missingCredential());
        equal("typed", fixture.draft.serviceValue("baidu-secret"));
        fixture.draw();
        check(!fixture.canvas.has("typed"), "a typed key is drawn by its own box only");

        // Edits of both services survive going back and forth, and all of them are saved.
        fixture.click("engine.change");
        fixture.press("name:deepseek");
        equal("edited", fixture.draft.serviceValue("deepseek-model"));
        equal("edited", fixture.draft.llmModel());
        equal(3, fixture.draft.serviceEdits().size());
        equal(3, fixture.pages.changes());
        fixture.click("engine.change");
        fixture.click("tab.engine");
        fixture.draw();
        check(!fixture.canvas.has("group.ai"), "the tab leads back from the list of services");
    }

    private static void addsAService() {
        Fixture fixture = new Fixture("deepseek", false);
        fixture.click("tab.engine");
        fixture.draw();
        check(fixture.canvas.logos.contains("deepseek"), "the service shows its logo");
        fixture.click("engine.change");
        fixture.draw();
        check(fixture.canvas.logos.contains("offline") && fixture.canvas.logos.contains("claude"),
                "every card shows a logo: " + fixture.canvas.logos);
        fixture.toBottom();
        fixture.press("custom.add");
        fixture.draw();
        fixture.canvas.find("custom.add_title");
        check(fixture.canvas.logos.containsAll(Arrays.asList("openai", "anthropic", "gemini")), "one card each");
        fixture.press("custom.anthropic");
        equal("custom-service-1", fixture.draft.provider());
        check(fixture.calls.contains("refresh custom-name"), "the boxes show the new service");
        fixture.draw();
        fixture.canvas.find("custom.default: 1");
        check(fixture.canvas.logos.contains("anthropic"), "the logo of its protocol");
        fixture.canvas.find("custom.official");
        equal("status.missing: field.key", fixture.pages.missingCredential());
        fixture.type("custom-key", "relay-key");
        equal("status.missing: field.model", fixture.pages.missingCredential());
        fixture.type("custom-model", "relay-model");
        equal(null, fixture.pages.missingCredential());
        fixture.type("custom-name", "My relay");
        fixture.draw();
        fixture.canvas.find("My relay");
        check(!fixture.canvas.has("relay-key"), "a typed key is drawn by its own box only");
        equal("relay-key", fixture.draft.serviceEdits().get("custom-service-1-api-key"));
        equal("My relay", fixture.draft.providerLabel());
        equal(2, fixture.pages.changes());

        // Another protocol asks for other things; a program on this computer needs no key.
        fixture.choose("custom.protocol", "custom.openai");
        equal(CustomService.Protocol.OPENAI, fixture.draft.customProtocol("custom-service-1"));
        equal("status.missing: field.endpoint", fixture.pages.missingCredential());
        fixture.type("custom-endpoint", "http://127.0.0.1:11434/v1");
        equal(null, fixture.pages.missingCredential());
        fixture.press("engine.choose");
        fixture.models.accept(Collections.singletonList("listed-model"), "");
        fixture.press("listed-model");
        equal("listed-model", fixture.draft.serviceValue("custom-service-1-model"));
        check(fixture.calls.contains("refresh custom-model"), "the field shows the choice");

        // Two of them do not share anything.
        fixture.click("engine.change");
        fixture.toBottom();
        fixture.canvas.find("My relay");
        fixture.press("custom.add");
        fixture.press("custom.gemini");
        equal("custom-service-2", fixture.draft.provider());
        equal("", fixture.draft.serviceValue("custom-service-2-model"));
        equal(Arrays.asList("custom-service-1", "custom-service-2"), fixture.draft.customServices());

        fixture.toBottom();
        fixture.press("custom.delete");
        for (int[] window : new int[][] {{200, 160}, {320, 200}, {WIDTH, HEIGHT}, {960, 540}}) {
            fixture.draw(window[0], window[1], window[0] / 2, window[1] / 2);
            fixture.canvas.checkInside(window[0], window[1], "deleting " + window[0]);
            fixture.canvas.find("custom.delete_title");
            fixture.canvas.find("custom.delete_text");
        }
        check(fixture.panel.listOpen(), "nothing below the question takes input");
        equal(null, fixture.panel.focusedField());
        fixture.draw();
        check(!fixture.panel.click(1, 1), "a click beside the question is no answer");
        check(fixture.panel.dismiss(), "ESC keeps the service");
        check(!fixture.panel.listOpen(), "and closes the question");
        // The largest window had room for the whole page, so it is at its top again.
        fixture.toBottom();
        fixture.press("custom.delete");
        fixture.answer("gui.cancel");
        fixture.press("custom.delete");
        fixture.draw();
        fixture.panel.key(UiKey.NEXT);
        check(fixture.panel.narration().endsWith("gui.cancel"), "the keyboard starts on the harmless button");
        fixture.panel.key(UiKey.RIGHT);
        check(fixture.panel.narration().endsWith("engine.delete"), "both buttons can be reached");
        fixture.panel.key(UiKey.LEFT);
        fixture.panel.key(UiKey.ACTIVATE);
        check(!fixture.panel.listOpen(), "cancelled by keyboard");
        equal(2, fixture.draft.customServices().size());
        fixture.press("custom.delete");
        fixture.answer("engine.delete");
        equal(Collections.singletonList("custom-service-1"), fixture.draft.customServices());
        equal("custom-service-1", fixture.draft.provider());
        check(fixture.panel.dismiss(), "the list of services is on show");
        fixture.toBottom();
        fixture.press("custom.delete");
        fixture.answer("engine.delete");
        equal("offline", fixture.draft.provider());
        check(fixture.draft.serviceEdits().values().stream().allMatch(String::isEmpty), "nothing is left of either");
    }

    private static void turnsTheOldServiceIntoAnAddedOne() {
        Fixture fixture = new Fixture("openai-compatible", false);
        equal("custom-service-1", fixture.draft.provider());
        equal("custom.converted", fixture.draft.providerLabel());
        equal(0, fixture.pages.changes());
        fixture.click("tab.engine");
        fixture.click("engine.change");
        fixture.draw();
        check(!fixture.canvas.has("name:openai-compatible"), "the old one is no longer offered");
        fixture.toBottom();
        fixture.canvas.find("custom.converted");
        equal(0, new Fixture("deepseek", false).draft.customServices().size());
    }

    private static void managesTheOfflineModels() {
        equal("45 MB / 1.1 GB", EnginePage.transferDetails(-1L, 45_600_000L, 1_117_320_736L));
        equal("0 KB/s \u00B7 45 MB / 1.1 GB", EnginePage.transferDetails(0L, 45_600_000L, 1_117_320_736L));
        equal("850 KB/s \u00B7 45 MB / 491 MB", EnginePage.transferDetails(850_900L, 45_600_000L, 491_400_032L));
        equal("12.3 MB/s \u00B7 1.0 GB / 1.1 GB",
                EnginePage.transferDetails(12_340_000L, 1_000_000_000L, 1_117_320_736L));
        Path root = null;
        try {
            root = Files.createTempDirectory("ui-offline-models");
            Path lite = OfflineModel.LITE.file(root);
            Files.createDirectories(lite.getParent());
            try (RandomAccessFile file = new RandomAccessFile(lite.toFile(), "rw")) {
                // Only the length counts here, and most file systems store no gigabyte for that.
                file.setLength(OfflineModel.LITE.expectedBytes());
            }
            Path partial = OfflineModel.QUALITY.file(root).resolveSibling(
                    OfflineModel.QUALITY.modelFile() + ".part");
            Files.createDirectories(partial.getParent());
            Files.write(partial, new byte[100]);

            Fixture fixture = new Fixture("offline", false, root);
            fixture.click("tab.engine");
            fixture.draw();
            Text lites = fixture.canvas.exactly("Lite");
            Text qualities = fixture.canvas.exactly("Quality");
            equal(lites.y, qualities.y);
            fixture.canvas.find("offline.installed");
            fixture.canvas.find("offline.partial: 0%");
            Text button = fixture.canvas.exactly("engine.delete");
            check(button.x > lites.x && button.x < qualities.x, "the button is on the card of its model");
            fixture.checkViews(new int[][] {{200, 160}, {320, 200}, {360, 400}, {WIDTH, HEIGHT}, {960, 540}},
                    "offline models");

            // The card chooses the model, a button on it does not.
            fixture.press("Quality");
            equal(OfflineModel.QUALITY, fixture.draft.offlineModel());
            fixture.inUse = true;
            fixture.press("engine.delete");
            equal(OfflineModel.QUALITY, fixture.draft.offlineModel());
            check(!fixture.panel.listOpen(), "a model in use stays");
            fixture.draw();
            fixture.canvas.exactly("offline.in_use: Lite");
            fixture.inUse = false;
            fixture.press("Lite");
            equal(OfflineModel.LITE, fixture.draft.offlineModel());

            // Every button can be reached without a mouse and says whose it is.
            Set<String> spoken = new HashSet<String>();
            for (int step = 0; step < 40; step++) {
                fixture.panel.key(UiKey.NEXT);
                spoken.add(fixture.panel.narration());
            }
            check(spoken.containsAll(Arrays.asList("Lite: offline.installed", "Lite: engine.delete",
                    "Quality: offline.partial: 0%", "Quality: offline.resume", "Quality: engine.delete")),
                    "read out: " + spoken);

            fixture.press("engine.delete");
            fixture.draw();
            // Compared in full: the cut state on a card may begin like the reason.
            check(fixture.canvas.texts.stream().noneMatch(text -> text.value.startsWith("offline.in_use")),
                    "the reason is gone");
            fixture.draw();
            fixture.canvas.find("offline.delete_title: Lite");
            check(Files.exists(lite), "asks first");
            fixture.answer("engine.delete");
            check(!Files.exists(lite), "the file is gone");
            fixture.draw();
            fixture.canvas.find("offline.absent");
            fixture.canvas.find("offline.needed");
            // Too narrow for two cards side by side, so each has a line and room for two buttons.
            fixture.draw(360, 400, 0, 0);
            check(fixture.canvas.exactly("Quality").y > fixture.canvas.exactly("Lite").y, "one below the other");
            fixture.canvas.exactly("offline.resume");
            button = fixture.canvas.exactly("engine.delete");
            fixture.panel.click(button.x + 1, button.y + 1);
            fixture.answer("engine.delete");
            check(!Files.exists(partial), "an unfinished download can be deleted as well");
            fixture.press("offline.folder");
            check(fixture.calls.contains("open models"), "opens the folder of the models");
        } catch (IOException failure) {
            throw new AssertionError(failure);
        } finally {
            deleteTree(root);
        }
    }

    private static void deleteTree(Path root) {
        if (root == null) {
            return;
        }
        try (Stream<Path> files = Files.walk(root)) {
            files.sorted(Comparator.reverseOrder()).forEach(file -> file.toFile().delete());
        } catch (IOException ignored) {
            // A temporary directory; the system removes it later.
        }
    }

    private static void hidesStoredKeys() {
        Fixture fixture = new Fixture("deepseek", false);
        fixture.click("tab.engine");
        fixture.draw();
        check(!fixture.canvas.has(Fixture.STORED_KEY), "a stored key is never shown");
        fixture.canvas.find("field.saved");
        for (UiField field : fixture.pages.fields()) {
            if (field.id.equals("deepseek-api-key")) {
                equal(UiField.Kind.SECRET, field.kind);
                equal("", field.read.get());
            }
        }
        // Emptying the box again keeps the stored key; only the button removes it.
        fixture.type("deepseek-api-key", "other");
        equal("other", fixture.draft.serviceValue("deepseek-api-key"));
        fixture.type("deepseek-api-key", "");
        equal(Fixture.STORED_KEY, fixture.draft.serviceValue("deepseek-api-key"));
        equal(0, fixture.pages.changes());
        fixture.press("engine.clear");
        check(fixture.calls.contains("refresh deepseek-api-key"), "the box is emptied");
        equal("", fixture.draft.serviceValue("deepseek-api-key"));
        equal(1, fixture.pages.changes());
        fixture.draw();
        fixture.canvas.find("status.missing: field.key");
        fixture.canvas.find("field.needed");
        check(!fixture.canvas.has("engine.clear"), "nothing left to remove");
    }

    private static void showsTheTestBesideItsButton() {
        Fixture fixture = new Fixture("deepseek", false);
        fixture.click("tab.engine");
        fixture.draw();
        fixture.canvas.find("engine.test_ok_config");
        fixture.press("engine.test");
        fixture.draw();
        fixture.canvas.find("engine.testing");
        fixture.press("engine.test");
        equal(1, Collections.frequency(fixture.calls, "test"));
        fixture.test.accept("HTTP 401", true);
        fixture.draw();
        Text answer = fixture.canvas.find("HTTP 401");
        Text button = fixture.canvas.exactly("engine.test");
        check(answer.x > button.x && Math.abs(answer.y - button.y) < 12, "the answer is beside the button");
        fixture.canvas.find("status.failed");
        // Whatever was tested is no longer what the form holds.
        fixture.type("deepseek-api-key", "better");
        fixture.draw();
        check(!fixture.canvas.has("HTTP 401"), "an outdated answer disappears");
        fixture.press("engine.test");
        fixture.draft.setServiceValue("deepseek-model", "changed-meanwhile");
        fixture.test.accept("late", false);
        fixture.draw();
        check(!fixture.canvas.has("late"), "an answer for other values is not shown");
        fixture.press("engine.test");
        fixture.test.accept("Hello", false);
        fixture.draw();
        fixture.canvas.find("status.ok");
    }

    private static void choosesAModel() {
        Fixture fixture = new Fixture("deepseek", false);
        fixture.click("tab.engine");
        fixture.press("engine.choose");
        check(fixture.calls.contains("fetch-models"), "the list is fetched without asking");
        fixture.draw();
        fixture.canvas.find("llm.fetching");
        BiConsumer<List<String>, String> outdated = fixture.models;
        fixture.models.accept(Collections.<String>emptyList(), "HTTP 500");
        fixture.draw();
        fixture.canvas.find("HTTP 500");
        fixture.press("engine.refresh");
        outdated.accept(Collections.singletonList("wrong"), "");
        fixture.models.accept(Arrays.asList("first-model", "second-model"), "");
        fixture.draw();
        check(!fixture.canvas.has("wrong"), "only the latest answer counts");
        fixture.canvas.find("engine.model_count: 2");
        fixture.type("model-search", "SECOND");
        fixture.draw();
        check(!fixture.canvas.has("first-model"), "searching ignores case");
        fixture.press("second-model");
        equal("second-model", fixture.draft.serviceValue("deepseek-model"));
        check(fixture.calls.contains("refresh deepseek-model"), "the field shows the choice");
        fixture.draw();
        check(fixture.panel.fieldBounds("deepseek-model") != null, "back on the form");

        // A model the service does not list can be typed.
        fixture.press("engine.choose");
        fixture.models.accept(Collections.singletonList("first-model"), "");
        fixture.type("model-search", " private ");
        fixture.press("engine.model_use: private");
        equal("private", fixture.draft.serviceValue("deepseek-model"));
    }

    private static void writesThePrompt() {
        Fixture fixture = new Fixture("deepseek", false);
        fixture.click("tab.engine");
        fixture.click("tab.prompt");
        fixture.draw();
        equal(null, fixture.panel.fieldBounds("prompt"));
        fixture.canvas.find("engine.prompt_builtin_note");
        fixture.choose("engine.prompt_use", "engine.prompt_own");
        fixture.press("engine.prompt_target");
        check(fixture.calls.contains("insert prompt {target}"), "the button types the placeholder");
        equal("prompt", fixture.panel.focusedField());
        check(!fixture.panel.key(UiKey.UP), "the arrows move between the lines");
        check(fixture.panel.key(UiKey.NEXT), "tab leaves the editor");
        fixture.type("prompt", "Line one\nLine two \\n");
        equal("Line one\nLine two \\n", fixture.draft.customPrompt());
        equal("Line one\nLine two \\n", fixture.draft.customPromptForSave());
        equal(1, fixture.pages.changes());

        fixture.click("tab.style");
        fixture.draw();
        fixture.canvas.find("engine.quality_unused");
        fixture.type("prompt", "Use {mode}");
        fixture.draw();
        check(!fixture.canvas.has("engine.quality_unused"), "a prompt may ask for the quality mode");

        fixture.click("tab.prompt");
        fixture.choose("engine.prompt_use", "engine.prompt_builtin");
        equal("", fixture.draft.customPrompt());
        fixture.draw();
        fixture.canvas.find("engine.prompt_lost");
        fixture.choose("engine.prompt_use", "engine.prompt_own");
        equal("Use {mode}", fixture.draft.customPrompt());
        check(fixture.calls.contains("refresh prompt"), "the editor shows the text again");
    }

    private static void setsTheSpeedWithSliders() {
        Fixture fixture = new Fixture("deepseek", false);
        fixture.click("tab.engine");
        fixture.click("tab.style");
        fixture.draw();
        fixture.canvas.find("engine.throughput: 16");
        Text workers = fixture.canvas.exactly("engine.workers");
        check(fixture.panel.click(workers.x + 1, workers.y + 14), "press the slider");
        equal(1, fixture.draft.workers());
        fixture.panel.drag(WIDTH, 0);
        equal(16, fixture.draft.workers());
        fixture.panel.release();
        fixture.draw();
        Text batch = fixture.canvas.exactly("engine.batch");
        fixture.panel.click(batch.x + 1, batch.y + 14);
        fixture.panel.release();
        equal(1, fixture.draft.batchSize());
        fixture.draw();
        fixture.canvas.find("engine.throughput: 16");
        fixture.clickUnder("option.quality", 8);
        equal(TranslationQuality.FAST, fixture.draft.quality());
    }

    private static void countsUnsavedChanges() {
        Fixture fixture = new Fixture("deepseek", false);
        equal(0, fixture.pages.changes());
        fixture.draft.toggleEnabled();
        fixture.draft.setCustomPromptText("Be brief");
        fixture.draft.setQuality(TranslationQuality.HIGH);
        equal(3, fixture.pages.changes());
        fixture.draft.toggleEnabled();
        equal(2, fixture.pages.changes());
        fixture.pages.markSaved();
        equal(0, fixture.pages.changes());
        String model = fixture.draft.serviceValue("gemini-model");
        fixture.draft.setServiceValue("gemini-model", "other");
        equal(1, fixture.pages.changes());
        fixture.draft.setServiceValue("gemini-model", model);
        equal(0, fixture.pages.changes());
        check(fixture.draft.serviceEdits().isEmpty(), "a value set back is no edit");
    }

    private static void showsWhatTheGeneralPageDoes() {
        String sample = "\u6B61\u8FCE\u4F86\u5230\u4F3A\u670D\u5668\uFF01";
        Fixture fixture = new Fixture("deepseek", false);
        fixture.draw();
        fixture.canvas.find("general.hotkey");
        check(!fixture.canvas.has("info.keybind"), "the picture says it itself");
        check(!fixture.canvas.has(sample), "nothing is translated while it is off");
        fixture.click("automatic");
        fixture.draw();
        equal(HudIndicatorColor.AQUA.argb(), fixture.canvas.exactly(sample).color);

        Fill gold = fixture.canvas.findFill(HudIndicatorColor.GOLD.argb());
        fixture.panel.click(gold.left + 1, gold.top + 1);
        equal(TranslationTextColor.GOLD, fixture.draft.translatedTextColor());
        fixture.draw();
        equal(HudIndicatorColor.GOLD.argb(), fixture.canvas.exactly(sample).color);
        Fill aqua = fixture.canvas.findFill(HudIndicatorColor.AQUA.argb());
        fixture.panel.click(aqua.left - 15, aqua.top + 1);
        equal(TranslationTextColor.ORIGINAL, fixture.draft.translatedTextColor());
        fixture.draw();
        equal(fixture.appearance.theme().sceneText, fixture.canvas.exactly(sample).color);

        check(!fixture.canvas.has("Welcome to the server! |"), "one text only");
        fixture.click("display_bilingual");
        fixture.draw();
        fixture.canvas.exactly("|");
        fixture.canvas.exactly(sample);
        fixture.draft.setDisplayMode(TranslationDisplayMode.TRANSLATED_ONLY);
        fixture.draft.setTargetLanguage("en");
        fixture.draw();
        fixture.canvas.exactly("Welcome to the server!");
        check(!fixture.canvas.has(sample), "the preview follows the target language");

        fixture.draw(320, 200, 0, 0);
        check(!fixture.canvas.has("general.before"), "too small for the picture");
        fixture.canvas.find("info.keybind");
    }

    private static void switchesTheScopeCards() {
        Fixture fixture = new Fixture("deepseek", false);
        SettingsDraft draft = fixture.draft;
        fixture.click("tab.scopes");
        fixture.click("scopes.all_on");
        check(draft.translateChat() && draft.translateOther() && draft.translateVanilla(), "everything on");
        fixture.pages.markSaved();

        fixture.click("area.items");
        equal("items", draft.disabledKinds());
        equal(1, fixture.pages.changes());
        fixture.click("area.chat");
        check(!draft.translateChat(), "chat has a switch of its own");
        fixture.click("area.vanilla");
        check(!draft.translateVanilla() && draft.translateOther(), "the screens of the game alone");
        fixture.click("area.mods");
        equal("items,misc", draft.disabledKinds());
        // The text of both is of one kind, so the game's screens cannot be on without the others.
        fixture.click("area.vanilla");
        check(draft.translateVanilla(), "on again");
        equal("items", draft.disabledKinds());

        fixture.click("scopes.all_off");
        check(!draft.translateChat() && !draft.translateOther() && !draft.translateVanilla(), "everything off");
        equal("", draft.disabledKinds());
        fixture.click("area.titles");
        check(draft.translateOther() && !draft.translateChat() && !draft.translateVanilla(), "only one lights up");
        equal("scoreboard,player-list,items,world,misc", draft.disabledKinds());
        fixture.click("area.mods");
        check(!draft.translateVanilla(), "what was dark stays dark");

        check(!draft.translatePlayerNames(), "names are kept at first");
        fixture.click("scopes.keep_names");
        check(draft.translatePlayerNames(), "the switch says the opposite of the setting");

        Text card = fixture.canvas.find("area.items");
        fixture.draw(WIDTH, HEIGHT, card.x + 1, card.y + 1);
        fixture.canvas.find("hint.items");

        fixture.panel.key(UiKey.NEXT);
        Set<String> spoken = new HashSet<String>();
        for (int step = 0; step < 16; step++) {
            fixture.panel.key(UiKey.NEXT);
            fixture.draw();
            fixture.canvas.checkInside(WIDTH, HEIGHT, "focused card");
            fixture.canvas.checkNoOverlap("focused card");
            String narration = fixture.panel.narration();
            int separator = narration.indexOf(": ");
            spoken.add(separator < 0 ? narration : narration.substring(0, separator));
        }
        for (String expected : new String[] {"scopes.all_on", "scopes.all_off", "area.chat", "area.player_list",
                "area.vanilla", "scopes.keep_names", "scopes.mixed", "scopes.words"}) {
            check(spoken.contains(expected), expected + " in " + spoken);
        }
    }

    private static void keepsSurfacesSetByHand() {
        Fixture fixture = new Fixture("deepseek", false);
        fixture.click("tab.scopes");
        fixture.click("scopes.all_on");
        check(!fixture.shows("scopes.partial"), "all of it is on");
        fixture.draft.setDisabledKinds("sign");
        check(fixture.shows("scopes.partial"), "signs are off, books are not");
        fixture.canvas.checkNoOverlap("partial card");
        fixture.click("area.items");
        equal("sign,items", fixture.draft.disabledKinds());
        fixture.click("area.world");
        equal("items", fixture.draft.disabledKinds());
        fixture.click("area.world");
        equal("items,world", fixture.draft.disabledKinds());
        // Every surface of a group named one by one is the same as naming the group.
        fixture.draft.setDisabledKinds("scoreboard-title,scoreboard-line");
        check(!fixture.shows("scopes.partial"), "completely off");
        fixture.click("area.scoreboard");
        equal("", fixture.draft.disabledKinds());
    }

    private static void editsTheBlockedWords() {
        Fixture fixture = new Fixture("deepseek", false);
        fixture.click("tab.scopes");
        fixture.type(SettingsPages.FIELD_BLOCKED, "Alpha, beta");
        // Saving at this point must not lose what was typed.
        equal("Alpha,beta", fixture.draft.blockedKeywords());
        equal(1, fixture.pages.changes());
        fixture.draw();
        check(!fixture.canvas.has("Alpha"), "no tag yet");
        UiRect bounds = fixture.panel.fieldBounds(SettingsPages.FIELD_BLOCKED);
        fixture.panel.click(bounds.left + 1, bounds.top + 1);
        check(!fixture.panel.key(UiKey.ACTIVATE), "space belongs to the text");
        check(fixture.panel.key(UiKey.ENTER), "enter adds the words");
        equal(SettingsPages.FIELD_BLOCKED, fixture.panel.focusedField());
        check(fixture.calls.contains("refresh " + SettingsPages.FIELD_BLOCKED), "the box is emptied");
        equal("", fixture.typed(SettingsPages.FIELD_BLOCKED));
        equal("Alpha,beta", fixture.draft.blockedKeywords());

        fixture.draw();
        Text word = fixture.canvas.exactly("Alpha");
        fixture.panel.click(word.x + 1, word.y + 1);
        equal("Alpha,beta", fixture.draft.blockedKeywords());
        fixture.draw();
        fixture.panel.click(word.x + METRICS.width("Alpha") + 4, word.y + 2);
        equal("beta", fixture.draft.blockedKeywords());

        fixture.type(SettingsPages.FIELD_BLOCKED, "BETA;gamma");
        fixture.click("scopes.add");
        equal("beta,gamma", fixture.draft.blockedKeywords());
    }

    private static void showsMoreWordsThanFit() {
        Fixture fixture = new Fixture("deepseek", false);
        fixture.click("tab.scopes");
        StringBuilder many = new StringBuilder();
        for (int index = 100; index <= 200; index++) {
            many.append("word-").append(index).append(',');
        }
        fixture.type(SettingsPages.FIELD_BLOCKED, many.toString());
        fixture.click("scopes.add");
        equal("word-200", fixture.typed(SettingsPages.FIELD_BLOCKED));
        fixture.draw();
        fixture.canvas.exactly("word-100");
        fixture.canvas.find("100/100");
        check(!fixture.canvas.has("word-199"), "no room for all of them");
        Text more = null;
        for (Text text : fixture.canvas.texts) {
            more = text.value.matches("\\+[0-9]+") ? text : more;
        }
        check(more != null, "how many are hidden");
        fixture.panel.click(more.x + 1, more.y + 1);
        fixture.draw();
        check(!fixture.canvas.has("word-100"), "the next ones");

        // The keyboard reaches every word, and brings it into view.
        boolean reached = false;
        for (int step = 0; step < 130 && !reached; step++) {
            fixture.panel.key(UiKey.NEXT);
            fixture.draw();
            fixture.canvas.checkInside(WIDTH, HEIGHT, "many words");
            fixture.canvas.checkNoOverlap("many words");
            String narration = fixture.panel.narration();
            if (narration.startsWith("word-")) {
                fixture.canvas.exactly(narration.substring(0, narration.indexOf(": ")));
            }
            reached = narration.startsWith("word-199");
        }
        check(reached, "the last word");
        fixture.panel.key(UiKey.ACTIVATE);
        check(!fixture.draft.blockedKeywords().contains("word-199"), "removed by keyboard");
        fixture.draw();
    }

    private static void fallsBackToPlainScopeRows() {
        Fixture fixture = new Fixture("deepseek", false);
        fixture.click("tab.scopes");
        fixture.draw(320, 200, 0, 0);
        check(!fixture.canvas.has("scopes.question"), "too small for the cards");
        Text chat = fixture.canvas.find("area.chat");
        fixture.panel.click(chat.x + 1, chat.y + 1);
        check(fixture.draft.translateChat(), "a card is an ordinary switch there");
    }

    private static void dragsTheHudPreview() {
        Fixture fixture = new Fixture("deepseek", false);
        fixture.click("tab.hud");
        fixture.showState(0);
        fixture.draw();
        Fill handle = fixture.canvas.findFill(HudIndicatorColor.GOLD.argb());
        fixture.panel.click(handle.left, handle.top);
        check(fixture.panel.drag(handle.left + 10, handle.top + 5), "drag follows");
        check(fixture.panel.release(), "drag ends");
        check(!fixture.panel.drag(0, 0), "no drag after release");
        check(fixture.draft.hudIndicatorOffsetX() > 10 && fixture.draft.hudIndicatorOffsetY() > 5,
                "the way on the screen is longer than on its picture");
        check(!fixture.draft.hudDragging(), "draft drag ended");
        equal(1, fixture.pages.changes());

        // Dragging to the far side changes the corner, and pressing a quarter removes the offset again.
        fixture.draw();
        handle = fixture.canvas.findFill(HudIndicatorColor.GOLD.argb());
        UiRect screen = fixture.canvas.views.get(0).window;
        fixture.panel.click(handle.left, handle.top);
        fixture.panel.drag(screen.right - 10, handle.top);
        equal(HudIndicatorCorner.TOP_RIGHT, fixture.draft.hudIndicatorCorner());
        fixture.panel.drag(WIDTH * 2, HEIGHT * 2);
        fixture.panel.release();
        equal(HudIndicatorCorner.BOTTOM_RIGHT, fixture.draft.hudIndicatorCorner());
        equal(WIDTH - fixture.draft.hudIndicatorSize(), fixture.draft.hudLeft(WIDTH));
        equal(HEIGHT - fixture.draft.hudIndicatorSize(), fixture.draft.hudTop(HEIGHT));
        fixture.draw();
        fixture.panel.click(screen.left + screen.width() / 4, screen.top + screen.height() / 4);
        fixture.panel.release();
        equal(HudIndicatorCorner.TOP_LEFT, fixture.draft.hudIndicatorCorner());
        equal(0, fixture.draft.hudIndicatorOffsetX());
        equal(0, fixture.draft.hudIndicatorOffsetY());
    }

    private static void showsTheScreenAndACloseUp() {
        Fixture fixture = new Fixture("deepseek", false);
        fixture.click("tab.hud");
        for (HudIndicatorCorner corner : HudIndicatorCorner.values()) {
            fixture.draft.snapHudToCorner(corner);
            fixture.draw();
            equal(2, fixture.canvas.views.size());
            View whole = fixture.canvas.views.get(0);
            check(Math.abs(whole.window.width() * HEIGHT - whole.window.height() * WIDTH) <= WIDTH,
                    "the proportions of the window");
            check(whole.window.width() <= WIDTH * whole.scale + 0.01F
                    && whole.window.height() <= HEIGHT * whole.scale + 0.01F, "a picture up to every edge");
            View close = fixture.canvas.views.get(1);
            equal(1.0F, close.scale);
            // Reaches the edge the status keeps its distance from.
            equal(corner.isRight() ? WIDTH - close.window.width() : 0, close.originX);
            equal(corner.isBottom() ? HEIGHT - close.window.height() : 0, close.originY);
        }

        String[] phrases = {"on", "working: 3", "done: 12", "failed.network", "off_key: F8"};
        for (boolean words : new boolean[] {false, true}) {
            fixture.draft.setHudIndicatorContent(words ? HudIndicatorContent.ACTIVITY : HudIndicatorContent.DOT);
            for (int state = 0; state < phrases.length; state++) {
                fixture.showState(state);
                fixture.draw();
                for (int other = 0; other < phrases.length; other++) {
                    // Why it failed is said even without words; that all is well only to who asks.
                    equal(other == state && (words && state > 0 || state == 3),
                            fixture.canvas.pictures(phrases[other]));
                }
                equal(state == 1, fixture.canvas.pictures("\u2026"));
                equal(state == 3, fixture.canvas.pictures("!"));
            }
        }
        fixture.click("option.chat_marks");
        check(!fixture.draft.hudChatMarks(), "marks switched off");
        fixture.showState(1);
        fixture.draw();
        check(!fixture.canvas.pictures("\u2026"), "the preview follows the switch of the marks");
        check(fixture.canvas.pictures("\u6B61\u8FCE\u4F86\u5230\u4F3A\u670D\u5668\uFF01"),
                "one message was translated before");
    }

    private static void choosesWhenTheHudIsShown() {
        Fixture fixture = new Fixture("deepseek", false);
        fixture.click("tab.hud");
        fixture.draw();
        check(!fixture.canvas.has("option.hud_corner"), "the picture replaces the plain rows");
        fixture.press("hud.mode_active");
        equal(HudIndicatorVisibility.WHILE_TRANSLATING, fixture.draft.hudIndicatorVisibility());
        fixture.showState(0);
        check(fixture.shows("hud.quiet"), "says why there is nothing to see");
        fixture.showState(1);
        check(!fixture.shows("hud.quiet"), "shown while there is something to do");

        fixture.press("hud.mode_none");
        check(!fixture.draft.hudIndicator(), "switched off");
        equal(1, fixture.pages.changes());
        check(fixture.shows("hud.hidden"), "says that it is off");
        fixture.hudTab(1);
        fixture.clickUnder("hud.size", 130);
        equal(6, fixture.draft.hudIndicatorSize());
        fixture.hudTab(0);
        fixture.press("hud.mode_always");
        check(fixture.draft.hudIndicator(), "on again");
        equal(HudIndicatorVisibility.ALWAYS, fixture.draft.hudIndicatorVisibility());
        equal(0, fixture.pages.changes());

        check(!fixture.shows("KEY"), "no key is needed yet");
        fixture.press("hud.mode_hold");
        equal(HudIndicatorVisibility.WHILE_HOLDING, fixture.draft.hudIndicatorVisibility());
        check(fixture.shows("hud.while_key: KEY"), "names the key beside the picture");
        fixture.click("KEY");
        equal("choose-key", fixture.calls.get(fixture.calls.size() - 1));
        fixture.key = "";
        check(fixture.shows("hud.key_press"), "waits for a key");
        check(fixture.canvas.texts.stream().noneMatch(text -> text.value.startsWith("hud.while_key")),
                "which has no name yet");

        // A file from another version may ask for what this page no longer offers.
        fixture.draft.setHudIndicatorVisibility(HudIndicatorVisibility.WHEN_DISABLED);
        fixture.pages.markSaved();
        fixture.showState(0);
        check(fixture.shows("hud.quiet"), "treated like the choice closest to it");
        equal(0, fixture.pages.changes());
        equal(HudIndicatorVisibility.WHEN_DISABLED, fixture.draft.hudIndicatorVisibility());
    }

    private static void changesTheLooksOfTheHud() {
        Fixture fixture = new Fixture("deepseek", false);
        fixture.click("tab.hud");
        fixture.hudTab(1);
        fixture.draw();
        Fill purple = fixture.canvas.findFill(HudIndicatorColor.LIGHT_PURPLE.argb());
        fixture.panel.click(purple.left + 1, purple.top + 1);
        equal(HudIndicatorColor.LIGHT_PURPLE, fixture.draft.hudIndicatorColor());
        fixture.clickUnder("hud.size", 130);
        equal(12, fixture.draft.hudIndicatorSize());
        fixture.clickUnder("hud.margin", 8);
        equal(0, fixture.draft.hudIndicatorMargin());
        fixture.click("hud.show_text");
        equal(HudIndicatorContent.ACTIVITY, fixture.draft.hudIndicatorContent());
        fixture.click("hud.show_text");
        equal(HudIndicatorContent.DOT, fixture.draft.hudIndicatorContent());
        equal(3, fixture.pages.changes());

        // Numbers from elsewhere stay as they are until another one is chosen.
        fixture.draft.setHudIndicatorSize(9);
        fixture.pages.markSaved();
        fixture.draw();
        equal(9, fixture.draft.hudIndicatorSize());
        equal(0, fixture.pages.changes());
    }

    private static void keepsBothHudTabsInsideThePanel() {
        int[][] windows = {{200, 160}, {320, 200}, {427, 240}, {WIDTH, HEIGHT}, {427, 540}, {640, 360}, {960, 540}};
        for (boolean verbose : new boolean[] {false, true}) {
            for (HudIndicatorVisibility moment : HudIndicatorVisibility.values()) {
                for (HudIndicatorCorner corner : HudIndicatorCorner.values()) {
                    Fixture fixture = new Fixture("deepseek", verbose);
                    fixture.draft.setHudIndicatorVisibility(moment);
                    fixture.draft.setHudIndicatorContent(HudIndicatorContent.ACTIVITY);
                    fixture.draft.snapHudToCorner(corner);
                    fixture.click("tab.hud");
                    fixture.checkViews(windows, "hud " + moment + " " + corner);
                    fixture.hudTab(1);
                    fixture.checkViews(windows, "hud looks " + corner);
                    fixture.draft.toggleHudIndicator();
                    fixture.checkViews(windows, "hud off " + corner);
                }
            }
        }
    }

    private static void placesTheCapsule() {
        String phrase = "abcdefghij";
        for (HudIndicatorCorner corner : HudIndicatorCorner.values()) {
            for (int size : new int[] {2, 6, 16}) {
                int left = corner.isRight() ? 200 - 4 - size : 4;
                int top = corner.isBottom() ? 100 - 4 - size : 4;
                UiRect small = HudCapsule.place(METRICS, corner, left, top, size, "", 200, 100);
                UiRect wide = HudCapsule.place(METRICS, corner, left, top, size, phrase, 200, 100);
                check(wide.width() > small.width() + METRICS.width(phrase), "room for the phrase");
                // The side at the edge of the screen stays where the settings put it.
                equal(4, corner.isRight() ? 200 - small.right : small.left);
                equal(4, corner.isRight() ? 200 - wide.right : wide.left);
                equal(4, corner.isBottom() ? 100 - small.bottom : small.top);
                equal(4, corner.isBottom() ? 100 - wide.bottom : wide.top);
                for (HudStatus.State state : HudStatus.State.values()) {
                    Recorder canvas = new Recorder();
                    HudCapsule.draw(canvas, wide, state, 0xFF123456, size, corner.isRight(), phrase, 700L);
                    canvas.checkInside(200, 100, state + " at " + size);
                    for (Fill fill : canvas.fills) {
                        check(fill.left >= wide.left && fill.right <= wide.right && fill.top >= wide.top
                                && fill.bottom <= wide.bottom, state + " sticks out at " + size);
                    }
                    readable(canvas.texts.get(0).color, 0xFF10161D, "phrase");
                }
            }
        }
        // Dragged to where the phrase would leave the screen, and longer than the screen.
        UiRect moved = HudCapsule.place(METRICS, HudIndicatorCorner.TOP_LEFT, 190, 95, 6, phrase, 200, 100);
        equal(200, moved.right);
        equal(100, moved.bottom);
        String cut = HudCapsule.fit(METRICS, phrase + phrase + phrase + phrase, 6, 200);
        check(HudCapsule.place(METRICS, HudIndicatorCorner.TOP_RIGHT, 190, 4, 6, cut, 200, 100).width() <= 200,
                "cut to the screen");
    }

    private static void reachesThePictureByKeyboard() {
        Fixture fixture = new Fixture("deepseek", false);
        fixture.click("tab.hud");
        Set<String> spoken = new HashSet<String>();
        boolean looks = false;
        for (int step = 0; step < 32; step++) {
            fixture.panel.key(UiKey.NEXT);
            fixture.draw();
            fixture.canvas.checkInside(WIDTH, HEIGHT, "focused picture");
            fixture.canvas.checkNoOverlap("focused picture");
            String narration = fixture.panel.narration();
            int separator = narration.indexOf(": ");
            String label = separator < 0 ? narration : narration.substring(0, separator);
            boolean first = spoken.add(label);
            if (label.equals("engine.sections")) {
                fixture.panel.key(looks ? UiKey.LEFT : UiKey.RIGHT);
                looks = !looks;
            } else if (first && label.equals("option.hud_margin")) {
                fixture.panel.key(UiKey.RIGHT);
                equal(14, fixture.draft.hudIndicatorMargin());
            }
        }
        for (String expected : new String[] {"engine.sections", "hud.tab_when", "option.hud_corner", "hud.state",
                "option.hud_color", "option.hud_size", "option.hud_margin", "hud.show_text", "option.chat_marks"}) {
            check(spoken.contains(expected), expected + " in " + spoken);
        }
    }

    private static void fallsBackToPlainHudRows() {
        Fixture fixture = new Fixture("deepseek", false);
        fixture.click("tab.hud");
        fixture.showState(0);
        fixture.draw(320, 200, 0, 0);
        fixture.canvas.find("option.hud_corner");
        // Too small for the page with both pictures.
        equal(1, fixture.canvas.views.size());
        Fill handle = fixture.canvas.findFill(HudIndicatorColor.GOLD.argb());
        fixture.panel.click(handle.left, handle.top);
        fixture.panel.drag(handle.left + 6, handle.top);
        fixture.panel.release();
        check(fixture.draft.hudIndicatorOffsetX() > 0, "the small preview can be dragged too");
    }

    private static void listsTheStoredTranslations() {
        try (Cache cache = new Cache()) {
            Fixture fixture = cache.fixture(false);
            // The newest is on top and chosen, with its original beside it.
            Text wait = fixture.canvas.exactly(Cache.WAIT);
            Text village = fixture.canvas.exactly(Cache.VILLAGE);
            Text gate = fixture.canvas.exactly(Cache.GATE);
            check(wait.y < village.y && village.y < gate.y, "the newest first");
            fixture.canvas.find("Wait {0} seconds now");
            equal(Cache.WAIT, fixture.typed("cache-edit"));
            fixture.canvas.find("sentences:");
            fixture.canvas.exactly("3");
            fixture.canvas.find("area.chat");

            fixture.click(Cache.GATE);
            equal(Cache.GATE, fixture.typed("cache-edit"));
            check(fixture.calls.contains("refresh cache-edit"), "the box follows the list");

            // Both the original and the translation are searched.
            fixture.type("cache-search", "VILLAGE");
            fixture.draw();
            fixture.canvas.exactly(Cache.VILLAGE);
            check(!fixture.canvas.has(Cache.GATE) && !fixture.canvas.has(Cache.WAIT), "only what matches");
            equal(Cache.VILLAGE, fixture.typed("cache-edit"));
            fixture.type("cache-search", Cache.GATE);
            check(fixture.shows(Cache.GATE), "found by its translation");
            fixture.type("cache-search", "nowhere");
            check(fixture.shows("none_found"), "says that nothing matches");
            check(!fixture.canvas.has("again"), "nothing to act on");
            fixture.type("cache-search", "");
            fixture.cacheTab(2);
            check(fixture.shows("none_edited"), "nothing was changed yet");

            boolean stored = fixture.draft.diskCache();
            fixture.click("save_to_disk");
            check(stored != fixture.draft.diskCache(), "the switch for the file");
            equal(1, fixture.pages.changes());
        }

        int[][] windows = {{200, 160}, {320, 200}, {427, 240}, {WIDTH, HEIGHT}, {640, 360}, {960, 540}};
        for (boolean verbose : new boolean[] {false, true}) {
            try (Cache cache = new Cache()) {
                Fixture fixture = cache.fixture(verbose);
                fixture.checkViews(windows, "cache page");
                fixture.type("cache-edit", "x");
                fixture.checkViews(windows, "cache page, unsaved");
                fixture.type("cache-search", "gate");
                fixture.checkViews(windows, "cache page, searched");
                fixture.type("cache-search", "nowhere");
                fixture.checkViews(windows, "cache page, nothing found");
            }
        }
        Fixture fixture = new Fixture("offline", false);
        fixture.click("tab.cache");
        check(fixture.shows("none_recent"), "an empty page says why");
        if (fixture.draft.diskCache()) {
            fixture.draft.toggleDiskCache();
        }
        fixture.draw(640, 360, 0, 0);
        fixture.canvas.find("memory_only");
        fixture.draft.toggleDiskCache();
        fixture.draw(640, 360, 0, 0);
        check(!fixture.canvas.has("memory_only"), "nothing to warn about");
    }

    private static void changesAStoredTranslation() {
        try (Cache cache = new Cache()) {
            Fixture fixture = cache.fixture(false);
            fixture.click(Cache.GATE);
            fixture.type("cache-edit", "\u958B\u9580");
            check(fixture.shows("unsaved"), "says that it is not stored yet");
            equal(Cache.GATE, cache.session.lookup("Open the gate", TextKind.CHAT));
            // It is still there after a look at another one.
            fixture.click(Cache.VILLAGE);
            fixture.click(Cache.GATE);
            equal("\u958B\u9580", fixture.typed("cache-edit"));
            int asked = cache.asked;
            fixture.click("save");
            equal("\u958B\u9580", cache.translated("Open the gate", TextKind.CHAT));
            equal("\u958B\u9580", cache.translated("Open the gate", TextKind.TOOLTIP));
            equal(asked, cache.asked);
            check(!fixture.shows("unsaved"), "stored");
            fixture.canvas.exactly("edited");
            equal(0, fixture.pages.changes());

            fixture.click(Cache.WAIT);
            fixture.type("cache-edit", "\u7B49\u5F85\u7247\u523B");
            check(fixture.shows("keep_values: {0}"), "the number would be lost");
            fixture.click("save");
            equal("\u7B49\u5F85 5 \u79D2", cache.translated("Wait 5 seconds now", TextKind.CHAT));
            fixture.type("cache-edit", "  ");
            check(fixture.shows("not_empty"), "nothing to show");
            fixture.type("cache-edit", "\u7B49\u5F85\n{0}");
            check(fixture.shows("keep_lines: 1"), "one line only");
            fixture.type("cache-edit", "\u518D\u7B49 {0} \u79D2");
            fixture.click("save");
            equal("\u518D\u7B49 6 \u79D2", cache.translated("Wait 6 seconds now", TextKind.CHAT));

            fixture.cacheTab(2);
            check(!fixture.shows(Cache.VILLAGE), "only the changed ones");
            fixture.canvas.exactly("\u958B\u9580");
            fixture.click("\u958B\u9580");
            fixture.click("engine.delete");
            check(!fixture.shows("\u958B\u9580"), "deleted");
            equal(Cache.GATE, cache.translated("Open the gate", TextKind.CHAT));
            equal(asked + 1, cache.asked);
        }
    }

    private static void translatesAStoredOneAgain() {
        try (Cache cache = new Cache()) {
            Fixture fixture = cache.fixture(false);
            fixture.click(Cache.VILLAGE);
            cache.village = "\u5C0F\u93AE";
            fixture.click("again");
            fixture.waitFor("\u5C0F\u93AE");
            check(!fixture.canvas.has(Cache.VILLAGE), "the new one takes the place of the old one");
            equal("\u5C0F\u93AE", cache.translated("Small village", TextKind.TITLE));

            fixture.click("\u5C0F\u93AE");
            cache.fails = true;
            fixture.click("again");
            fixture.waitFor("again_failed");
            fixture.canvas.exactly("\u5C0F\u93AE");
            equal("\u5C0F\u93AE", cache.translated("Small village", TextKind.TITLE));
        }
    }

    private static void asksBeforeClearingTheCache() {
        try (Cache cache = new Cache()) {
            Fixture fixture = cache.fixture(false);
            fixture.click(Cache.GATE);
            fixture.type("cache-edit", "\u958B\u9580");
            fixture.click("save");
            fixture.click("clear");
            fixture.answer("gui.cancel");
            check(!fixture.panel.listOpen(), "cancelled");
            equal(3, fixture.stored.notes().size());

            fixture.click("clear");
            fixture.draw();
            fixture.canvas.checkInside(WIDTH, HEIGHT, "question");
            fixture.focus("clear_confirm: 2");
            fixture.focus("keep_edited: 1");
            fixture.panel.key(UiKey.ACTIVATE);
            fixture.focus("clear_confirm: 3");
            // By mouse as well.
            fixture.click("keep_edited: 1");
            fixture.focus("clear_confirm: 2");
            fixture.answer("clear_confirm");
            equal(1, fixture.stored.notes().size());
            equal("\u958B\u9580", cache.translated("Open the gate", TextKind.CHAT));

            fixture.click("clear");
            fixture.click("keep_edited: 1");
            fixture.answer("clear_confirm");
            equal(0, fixture.stored.notes().size());
            check(fixture.shows("none_recent"), "nothing left");
        }
    }

    private static void scrollsTheStoredTranslations() {
        TranslationCache store = new TranslationCache(100);
        for (int index = 10; index < 70; index++) {
            store.put("key-" + index, "\u8B6F\u6587" + index);
        }
        Fixture fixture = new Fixture("offline", false);
        fixture.stored = new StoredTranslations(store, null, new TranslationNotebook());
        fixture.click("tab.cache");
        check(fixture.shows("none_recent"), "none of them was shown in this session");
        fixture.cacheTab(1);
        fixture.draw();
        fixture.canvas.exactly("\u8B6F\u658769");
        fixture.canvas.exactly("unknown");
        fixture.canvas.find("unknown_hint");
        fixture.panel.wheel(-1.0D);
        check(!fixture.shows("\u8B6F\u658769"), "the wheel moves the list");
        fixture.canvas.exactly("\u8B6F\u658767");
        for (int turn = 0; turn < 60; turn++) {
            fixture.panel.wheel(-1.0D);
        }
        check(fixture.shows("\u8B6F\u658710"), "to its end");
        fixture.click("\u8B6F\u658710");
        equal("\u8B6F\u658710", fixture.typed("cache-edit"));

        // Without its original it can be changed, but not asked for again.
        fixture.click("again");
        equal(60, fixture.stored.notes().size());
        fixture.type("cache-edit", "\u6539\u904E");
        fixture.click("save");
        fixture.cacheTab(2);
        check(fixture.shows("\u6539\u904E"), "changed");
        equal(60, fixture.stored.notes().size());
        fixture.click("engine.delete");
        equal(59, fixture.stored.notes().size());
    }

    private static void pause() {
        try {
            Thread.sleep(10L);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    /** A running translation that has shown three sentences. */
    private static final class Cache implements TranslationProvider, AutoCloseable {
        private static final String GATE = "\u6253\u958B\u5927\u9580";
        private static final String VILLAGE = "\u5C0F\u6751\u838A";
        private static final String WAIT = "\u7B49\u5F85 {0} \u79D2";
        private final TranslationCache store = new TranslationCache(100);
        private final RenderTranslationSession session =
                new RenderTranslationSession(this, "auto", "zh-TW", store, 1);
        private final StoredTranslations stored = new StoredTranslations(store, session);
        private volatile String village = VILLAGE;
        private volatile boolean fails;
        private volatile int asked;

        private Cache() {
            // The notebook belongs to the process, and other checks have written into it.
            stored.clear(false);
            equal(GATE, translated("Open the gate", TextKind.CHAT));
            equal(VILLAGE, translated("Small village", TextKind.TITLE));
            equal(WAIT.replace("{0}", "30"), translated("Wait 30 seconds now", TextKind.CHAT));
        }

        private Fixture fixture(boolean verbose) {
            Fixture fixture = new Fixture("offline", verbose);
            fixture.stored = stored;
            fixture.click("tab.cache");
            fixture.draw();
            return fixture;
        }

        private String translated(String text, TextKind kind) {
            long deadline = System.currentTimeMillis() + 5_000L;
            String shown = session.lookup(text, kind);
            while (text.equals(shown) && System.currentTimeMillis() < deadline) {
                pause();
                shown = session.lookup(text, kind);
            }
            return shown;
        }

        @Override
        public String id() {
            return "cache-page-test";
        }

        @Override
        public String translate(TranslationRequest request) throws Exception {
            asked++;
            if (fails) {
                throw new IOException("no answer");
            }
            String text = request.getText();
            return text.contains("gate") ? GATE : text.contains("village") ? village
                    : WAIT.replace("{0}", text.replaceAll("\\D", ""));
        }

        @Override
        public void close() {
            session.close();
            stored.clear(false);
        }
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
        fixture.click("tab.style");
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
                    public void logo(String name, int left, int top, int size) {
                    }

                    @Override
                    public void view(UiRect window, int originX, int originY, float scale, Runnable drawing) {
                    }

                    @Override
                    public void gameScene(int width, int height) {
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
                int left = size * (size + 3);
                for (int[] line : covered) {
                    for (int cell : line) {
                        left -= cell;
                    }
                }
                Recorder rest = new Recorder();
                UiShapes.corners(rest, 0, 0, size + 3, size, radius, 0xFFFFFFFF);
                for (Fill fill : rest.fills) {
                    for (int y = fill.top; y < fill.bottom; y++) {
                        for (int x = fill.left; x < fill.right; x++) {
                            equal(0, covered[y][x]);
                            left--;
                        }
                    }
                }
                equal(0, left);
                Recorder soft = new Recorder();
                UiShapes.softFill(soft, 0, 0, size + 3, size, radius, 0x80FFFFFF);
                for (Fill fill : soft.fills) {
                    for (int y = fill.top; y < fill.bottom; y++) {
                        for (int x = fill.left; x < fill.right; x++) {
                            covered[y][x]--;
                        }
                    }
                }
                for (int[] line : covered) {
                    for (int cell : line) {
                        equal(0, cell);
                    }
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
                readable(theme.onAccent, theme.error, at + "deleting button");
                readable(theme.onAccent, theme.errorHover, at + "deleting button, hovered");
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
        for (boolean highlighted : new boolean[] {false, true}) {
            Recorder canvas = new Recorder();
            // As tall as the search box of the language screen.
            UiEntryButton.draw(canvas, theme, new UiRect(0, 0, 20, 15), highlighted);
            canvas.checkInside(20, 15, "entry button");
        }
    }

    // ------------------------------------------------------------------ harness

    /** Ten letters wide and three rows high. */
    private static UiTextArea area(String text, int rows) {
        UiTextArea area = new UiTextArea(METRICS, 60 + 2 * UiTextArea.PADDING,
                rows * UiTextArea.LINE_HEIGHT + 2 * UiTextArea.PADDING, 100, value -> { });
        area.setValue(text);
        return area;
    }

    private static List<String> rows(UiTextArea area) {
        Recorder canvas = new Recorder();
        area.draw(canvas, 100, 50, 0xFF000001, 0xFF000002, true, 0L);
        List<String> rows = new ArrayList<String>();
        for (Text text : canvas.texts) {
            rows.add(text.value);
        }
        return rows;
    }

    private static void editsTextWithSeveralLines() {
        UiTextArea area = area("one two three four five", 3);
        equal(Arrays.asList("one two ", "three four ", "five"), rows(area));
        equal(0, area.hidden());
        area.key(UiTextArea.Key.UP, false, false);
        area.insert("|");
        equal("one two thre|e four five", area.value());

        area = area("one two three four five", 3);
        area.key(UiTextArea.Key.UP, false, false);
        area.key(UiTextArea.Key.END, false, false);
        area.insert("!");
        equal("one two three four! five", area.value());
        area.key(UiTextArea.Key.HOME, false, false);
        area.key(UiTextArea.Key.ENTER, false, false);
        equal("one two three \nfour! five", area.value());
        area.key(UiTextArea.Key.BACKSPACE, false, false);
        area.key(UiTextArea.Key.DELETE, false, false);
        equal("one two three our! five", area.value());

        // A word longer than the box is cut, and an empty line still takes a row.
        equal(Arrays.asList("abcdefghij", "klm", "n"), rows(area("abcdefghijklm\n\nn", 4)));

        Recorder canvas = new Recorder();
        area("ab", 1).draw(canvas, 100, 50, 0xFF000001, 0xFF000002, true, 0L);
        Fill cursor = canvas.findFill(0xFF000001);
        equal(100 + UiTextArea.PADDING + 12, cursor.left);
        canvas = new Recorder();
        area("ab", 1).draw(canvas, 100, 50, 0xFF000001, 0xFF000002, false, 0L);
        equal(0, canvas.fills.size());
    }

    private static void scrollsTheTextWithItsCursor() {
        UiTextArea area = area("a\nb\nc\nd", 2);
        equal(18, area.hidden());
        equal(18.0D, area.scrolled());
        area.key(UiTextArea.Key.HOME, false, true);
        equal(0.0D, area.scrolled());
        area.key(UiTextArea.Key.PAGE_DOWN, false, false);
        equal(9.0D, area.scrolled());
        area.insert("|");
        equal("a\nb\n|c\nd", area.value());
        area.scrollTo(1_000.0D);
        equal(18.0D, area.scrolled());
        area.resize(100);
        equal(0.0D, area.scrolled());
    }

    private static void selectsPartsOfTheText() {
        UiTextArea area = area("hello world", 3);
        area.key(UiTextArea.Key.LEFT, true, true);
        equal("world", area.selected());
        Recorder canvas = new Recorder();
        area.draw(canvas, 100, 50, 0xFF000001, 0xFF000002, true, 0L);
        equal(30, canvas.findFill(0xFF000002).right - canvas.findFill(0xFF000002).left);
        area.insert("you");
        equal("hello you", area.value());
        area.key(UiTextArea.Key.BACKSPACE, false, true);
        equal("hello ", area.value());
        area.selectAll();
        area.key(UiTextArea.Key.DELETE, false, false);
        equal("", area.value());

        area = area("one two three four five", 3);
        area.press(UiTextArea.PADDING + 12, UiTextArea.PADDING + UiTextArea.LINE_HEIGHT + 1, false);
        equal("", area.selected());
        area.press(0, 0, true);
        equal("one two th", area.selected());
        area.key(UiTextArea.Key.RIGHT, false, false);
        area.insert("|");
        equal("one two th|ree four five", area.value());
    }

    private static void limitsWhatIsTyped() {
        List<String> seen = new ArrayList<String>();
        UiTextArea area = new UiTextArea(METRICS, 100, 40, 5, seen::add);
        area.insert("a\u00a7b\tc\rdefg");
        equal("ab cd", area.value());
        equal(Collections.singletonList("ab cd"), seen);
        area.setValue("abcd\uD83D\uDE00");
        equal("abcd", area.value());
    }

    private static final class Fixture implements SettingsPages.Host {
        private static final String STORED_KEY = "stored-secret";
        private final boolean verbose;
        private final SettingsDraft draft;
        private final SettingsPages pages;
        private final UiPanel panel;
        private final List<String> calls = new ArrayList<String>();
        private final Path offlineRoot;
        private boolean inUse;
        private StoredTranslations stored = new StoredTranslations(
                new TranslationCache(10), null, new TranslationNotebook());
        private String key = "KEY";
        private BiConsumer<String, Boolean> test;
        private BiConsumer<List<String>, String> models;
        private UiAppearance appearance = UiAppearance.DEFAULT;
        private Recorder canvas = new Recorder();
        /** Large steps, so every animation has finished by the next frame. */
        private long clock = 10_000_000_000L;

        private Fixture(String provider, boolean verbose) {
            this(provider, verbose, Paths.get("no-offline-models"));
        }

        private Fixture(String provider, boolean verbose, Path offlineRoot) {
            this.verbose = verbose;
            this.offlineRoot = offlineRoot;
            Map<String, String> stored = OnlineProviderConfig.from(null).serviceValues();
            stored.put("deepseek-api-key", STORED_KEY);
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
                    .serviceValues(stored)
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

        /** Presses a button of the open question, whose caption may also be on the page below it. */
        private void answer(String text) {
            draw();
            check(panel.listOpen(), "no question is open");
            Text target = canvas.find(text);
            check(panel.click(target.x + 1, target.y + 1), text + " is no button of the question");
        }

        private void toBottom() {
            draw();
            for (int line = 0; line < 40; line++) {
                panel.wheel(-1.0D);
            }
            draw();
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

        private void hudTab(int number) {
            draw();
            // Their names may be cut to the same beginning.
            Text tab = canvas.texts.stream().filter(text -> text.value.startsWith("hud.tab"))
                    .skip(number).findFirst().get();
            panel.click(tab.x + 1, tab.y + 1);
        }

        private void cacheTab(int number) {
            draw();
            Text tab = canvas.texts.stream().filter(text -> text.value.startsWith("tab_"))
                    .skip(number).findFirst().get();
            panel.click(tab.x + 1, tab.y + 1);
        }

        /** Draws until something from another thread has arrived. */
        private void waitFor(String text) {
            long deadline = System.currentTimeMillis() + 10_000L;
            while (!shows(text) && System.currentTimeMillis() < deadline) {
                pause();
            }
            canvas.find(text);
        }

        /** Goes on by keyboard until {@code text} is read out. */
        private void focus(String text) {
            for (int step = 0; step < 40 && !panel.narration().contains(text); step++) {
                panel.key(UiKey.NEXT);
                draw();
            }
            check(panel.narration().contains(text), text + " is out of reach");
        }

        /** Presses one of the buttons between the two pictures, which are too narrow for these names. */
        private void showState(int number) {
            draw();
            UiRect close = canvas.views.get(1).window;
            panel.click(close.left + (number * 2 + 1) * close.width() / 10, close.top - 12);
        }

        /** Clicks a text drawn in full, for names that are the beginning of others. */
        private void press(String text) {
            draw();
            Text target = canvas.exactly(text);
            panel.click(target.x + 1, target.y + 1);
        }

        /** Picks an option whether the row shows its options side by side or in a list. */
        private void choose(String label, String option) {
            draw();
            if (canvas.texts.stream().noneMatch(text -> text.value.equals(option))) {
                click(label);
            }
            click(option);
            if (panel.listOpen()) {
                click(option);
            }
        }

        /** Does what the platform does when the player types into a box. */
        private void type(String id, String text) {
            for (UiField field : pages.fields()) {
                if (field.id.equals(id)) {
                    field.write.accept(text);
                    return;
                }
            }
            throw new AssertionError("No box for " + id);
        }

        private String typed(String id) {
            for (UiField field : pages.fields()) {
                if (field.id.equals(id)) {
                    return field.read.get();
                }
            }
            throw new AssertionError("No box for " + id);
        }

        private boolean shows(String text) {
            draw();
            return canvas.has(text);
        }

        private void checkViews(int[][] windows, String at) {
            for (int[] window : windows) {
                draw(window[0], window[1], window[0] / 2, window[1] / 2);
                canvas.checkInside(window[0], window[1], at + " " + window[0]);
                canvas.checkNoOverlap(at + " " + window[0] + "x" + window[1]);
            }
        }

        private void nextPage() {
            String[] order = {"general", "scopes", "engine", "outgoing", "hud", "cache"};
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
            if (name.startsWith("cache.")) {
                // Cut to the start they share, the names of this page would all look the same.
                name = name.substring(6);
            }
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
        public void refreshField(String id) { calls.add("refresh " + id); }

        @Override
        public void insertText(String id, String text) { calls.add("insert " + id + " " + text); }

        @Override
        public void testConnection(BiConsumer<String, Boolean> done) {
            calls.add("test");
            test = done;
        }

        @Override
        public void fetchModels(BiConsumer<List<String>, String> done) {
            calls.add("fetch-models");
            models = done;
        }

        @Override
        public void openDiagnostics() { calls.add("diagnostics"); }

        @Override
        public OfflineModelFiles offlineModels() { return new OfflineModelFiles(offlineRoot); }

        @Override
        public boolean offlineModelInUse(OfflineModel model) { return inUse; }

        @Override
        public StoredTranslations translations() { return stored; }

        @Override
        public void openFolder(Path directory) { calls.add("open " + directory.getFileName()); }

        @Override
        public String toggleKey() { return "F8"; }

        @Override
        public String hudKey() { return key; }

        @Override
        public void chooseHudKey() { calls.add("choose-key"); }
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

    /** A window into a larger drawing. */
    private static final class View {
        private final UiRect window;
        private final int originX;
        private final int originY;
        private final float scale;

        private View(UiRect window, int originX, int originY, float scale) {
            this.window = window;
            this.originX = originX;
            this.originY = originY;
            this.scale = scale;
        }

        private float x(int value) {
            return window.left + (value - originX) * scale;
        }

        private float y(int value) {
            return window.top + (value - originY) * scale;
        }
    }

    private static final class Recorder implements UiCanvas {
        private final List<View> views = new ArrayList<View>();
        /** Drawn inside a view, where a text may be cut or lie on others like in the game. */
        private final Set<String> pictured = new HashSet<String>();
        private View view;
        private final List<Text> texts = new ArrayList<Text>();
        private final List<Fill> fills = new ArrayList<Fill>();
        private final List<String> logos = new ArrayList<String>();
        private boolean overlay;

        @Override
        public void view(UiRect window, int originX, int originY, float scale, Runnable drawing) {
            check(view == null, "a view inside another one");
            view = new View(window, originX, originY, scale);
            views.add(view);
            drawing.run();
            view = null;
        }

        @Override
        public void gameScene(int width, int height) {
            check(view != null, "the game is only shown through a view");
            check(view.originX >= 0 && view.originY >= 0, "nothing beside the screen");
            check(view.x(width) >= view.window.right - 0.01F && view.y(height) >= view.window.bottom - 0.01F,
                    "the screen fills the view");
        }

        private boolean pictures(String text) {
            return pictured.contains(text);
        }

        @Override
        public void fill(int left, int top, int right, int bottom, int argb) {
            if (view != null) {
                int x = Math.max(view.window.left, (int) Math.floor(view.x(left)));
                int y = Math.max(view.window.top, (int) Math.floor(view.y(top)));
                int endX = Math.min(view.window.right, (int) Math.ceil(view.x(right)));
                int endY = Math.min(view.window.bottom, (int) Math.ceil(view.y(bottom)));
                if (x < endX && y < endY) {
                    fills.add(new Fill(x, y, endX, endY, argb));
                }
                return;
            }
            fills.add(new Fill(left, top, right, bottom, argb));
        }

        @Override
        public void logo(String name, int left, int top, int size) {
            check(size >= 8, "a logo has to be recognisable");
            logos.add(name);
            fills.add(new Fill(left, top, left + size, top + size, 0));
        }

        @Override
        public void text(String value, int x, int y, int argb) {
            if (view != null) {
                pictured.add(value);
            } else if (!value.isEmpty()) {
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
