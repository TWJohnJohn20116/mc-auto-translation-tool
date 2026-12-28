package org.universaltranslator.core.ui;

import org.universaltranslator.core.HudIndicatorColor;
import org.universaltranslator.core.SettingsDraft;
import org.universaltranslator.core.TargetLanguage;
import org.universaltranslator.core.TranslationDisplayMode;
import org.universaltranslator.core.TranslationTextColor;

/** The general page with a preview of what the current choices do to a line of chat. */
final class GeneralPageLayout implements UiPageLayout {
    static final class Captions {
        String hotkey;
        String before;
        String after;
    }

    private static final int EDGE = 8;
    private static final int GAP = 6;
    private static final int ROW = UiPanelLayout.ROW_HEIGHT;
    private static final int ROW_MAXIMUM = 25;
    private static final int PREVIEW = 40;
    private static final int PREVIEW_MAXIMUM = 76;
    private static final int LINE = 14;
    private static final int TOGGLE = 22;
    private static final int SWATCH = 16;
    private static final int MIN_WIDTH = 270;
    private static final int MIN_HEIGHT = ROW * 5 + GAP * 2 + PREVIEW;

    private static final String ENGLISH = "Welcome to the server!";
    /** The same sentence in every language of the list, so that the choice of one shows as well. */
    private static final String[][] SAMPLES = {
            {TargetLanguage.SIMPLIFIED_CHINESE, "欢迎来到服务器！"},
            {TargetLanguage.TRADITIONAL_CHINESE, "歡迎來到伺服器！"},
            {TargetLanguage.JAPANESE, "サーバーへようこそ！"},
            {TargetLanguage.KOREAN, "서버에 오신 것을 환영합니다!"},
            {TargetLanguage.FRENCH, "Bienvenue sur le serveur !"},
            {TargetLanguage.GERMAN, "Willkommen auf dem Server!"},
            {TargetLanguage.SPANISH, "¡Bienvenido al servidor!"},
            {TargetLanguage.PORTUGUESE, "Bem-vindo ao servidor!"},
            {TargetLanguage.RUSSIAN, "Добро пожаловать на сервер!"}};

    private final SettingsDraft draft;
    private final Captions captions;

    GeneralPageLayout(SettingsDraft draft, Captions captions) {
        this.draft = draft;
        this.captions = captions;
    }

    @Override
    public boolean fits(int width, int height) {
        return width >= MIN_WIDTH && height >= MIN_HEIGHT;
    }

    /** The hint about the key stands beside the switch it belongs to. */
    @Override
    public boolean needsNote(int height) {
        return false;
    }

    @Override
    public void draw(UiPanel.Stage stage, UiRect area) {
        int spare = area.height() - MIN_HEIGHT;
        int height = Math.min(ROW_MAXIMUM, ROW + spare / 12);
        int y = area.top;
        drawSwitch(stage, new UiRect(area.left, y, area.right, y + height));
        y += height + GAP;
        int preview = Math.min(PREVIEW_MAXIMUM, PREVIEW + spare / 3);
        drawPreview(stage, new UiRect(area.left + EDGE, y, area.right - EDGE, y + preview));
        y += preview + GAP;
        for (String id : new String[] {"target-language", "display"}) {
            stage.plainRow(stage.row(id), new UiRect(area.left, y, area.right, y + height));
            y += height;
        }
        drawColors(stage, stage.row("color"), new UiRect(area.left, y, area.right, y + height));
        y += height;
        String[] others = {"cache", "animation", "diagnostics"};
        for (int index = 0; index < others.length; index++) {
            stage.plainRow(stage.row(others[index]), new UiRect(
                    area.left + index * area.width() / others.length, y,
                    area.left + (index + 1) * area.width() / others.length, y + height));
        }
    }

    private void drawSwitch(UiPanel.Stage stage, UiRect area) {
        UiRow row = stage.row("enabled");
        stage.plainRow(row, area);
        int left = area.left + EDGE * 2 + stage.metrics.width(row.label);
        String hint = UiText.ellipsize(stage.metrics, captions.hotkey, area.right - EDGE * 2 - TOGGLE - left);
        stage.canvas.text(hint, left, area.top + (area.height() - UiControls.GLYPH_HEIGHT) / 2,
                stage.theme.textDisabled);
    }

    /** One line of the game before translation and after it, both as the player would see them. */
    private void drawPreview(UiPanel.Stage stage, UiRect area) {
        UiTheme theme = stage.theme;
        UiMetrics metrics = stage.metrics;
        stage.canvas.roundFill(area.left - 1, area.top - 1, area.right + 1, area.bottom + 1, UiControls.RADIUS + 1,
                theme.border);
        stage.canvas.roundFill(area.left, area.top, area.right, area.bottom, UiControls.RADIUS, theme.scene);

        String original = original(draft);
        String translated = translated(draft);
        if (translated == null) {
            // A language from a file edited by hand; its name is still the truth.
            translated = stage.row("target-language").spokenValue();
        }

        int captionWidth = Math.min(area.width() / 4,
                Math.max(metrics.width(captions.before), metrics.width(captions.after)));
        int left = area.left + EDGE;
        int text = left + captionWidth + EDGE;
        int right = area.right - EDGE;
        int top = area.top + (area.height() - LINE - UiControls.GLYPH_HEIGHT) / 2;
        stage.canvas.text(UiText.ellipsize(metrics, captions.before, captionWidth), left, top, theme.sceneDash);
        stage.canvas.text(UiText.ellipsize(metrics, original, right - text), text, top, theme.sceneDash);
        top += LINE;
        stage.canvas.text(UiText.ellipsize(metrics, captions.after, captionWidth), left, top, theme.sceneDash);
        if (!draft.enabled()) {
            stage.canvas.text(UiText.ellipsize(metrics, original, right - text), text, top, theme.sceneText);
            return;
        }
        if (draft.displayMode() == TranslationDisplayMode.ORIGINAL_AND_TRANSLATED) {
            // Written like RenderTranslationSession does it.
            String shown = UiText.ellipsize(metrics, original, (right - text) / 2);
            stage.canvas.text(shown, text, top, theme.sceneText);
            text += metrics.width(shown) + 4;
            stage.canvas.text("|", text, top, theme.sceneDash);
            text += metrics.width("|") + 4;
        }
        stage.canvas.text(UiText.ellipsize(metrics, translated, right - text), text, top,
                argb(draft.translatedTextColor(), theme.sceneText));
    }

    private static boolean toEnglish(SettingsDraft draft) {
        return TargetLanguage.ENGLISH.equals(TargetLanguage.canonicalize(draft.targetLanguage()));
    }

    /** What a player on a server may write. */
    static String original(SettingsDraft draft) {
        return toEnglish(draft) ? sample(TargetLanguage.JAPANESE) : ENGLISH;
    }

    /** The same in the target language, or null for a language that is not in the list. */
    static String translated(SettingsDraft draft) {
        return toEnglish(draft) ? ENGLISH : sample(draft.targetLanguage());
    }

    private static String sample(String language) {
        String wanted = TargetLanguage.canonicalize(language);
        for (String[] sample : SAMPLES) {
            if (sample[0].equals(wanted)) {
                return sample[1];
            }
        }
        return null;
    }

    /** @param unchanged colour of a text that keeps its own */
    static int argb(TranslationTextColor color, int unchanged) {
        // Both lists name the same colours of the game; only this one can also leave a text alone.
        return color == null || !color.changesColor() ? unchanged : HudIndicatorColor.valueOf(color.name()).argb();
    }

    private static void drawColors(UiPanel.Stage stage, final UiRow row, UiRect area) {
        UiTheme theme = stage.theme;
        UiCanvas canvas = stage.canvas;
        stage.place(row, area);
        if (stage.focused(row.id)) {
            UiControls.ring(stage, new UiRect(area.left + 3, area.top + 1, area.right - 3, area.bottom - 2),
                    UiControls.RADIUS, theme.panel);
        }
        canvas.fill(area.left, area.bottom - 1, area.right, area.bottom, theme.rowLine);

        TranslationTextColor[] colors = TranslationTextColor.values();
        int middle = area.top + area.height() / 2;
        int swatches = area.right - EDGE - colors.length * SWATCH;
        for (int index = 0; index < colors.length; index++) {
            final int option = index;
            int left = swatches + index * SWATCH;
            UiRect target = new UiRect(left, middle - SWATCH / 2, left + SWATCH, middle + SWATCH / 2);
            boolean keeps = !colors[index].changesColor();
            UiControls.swatch(stage, target, argb(colors[index], theme.panel), index == row.number.getAsInt(), true);
            if (keeps) {
                // Struck through: this one is no colour but leaving the text as it is.
                UiShapes.icon(canvas, UiShapes.STROKE, left + 5, middle - 3, theme.textMuted);
            }
            stage.click(target, () -> row.change.accept(option));
        }
        int top = area.top + (area.height() - UiControls.GLYPH_HEIGHT) / 2;
        int left = area.left + EDGE;
        String label = UiText.ellipsize(stage.metrics, row.label, swatches - EDGE - left);
        canvas.text(label, left, top, theme.text);
        String name = row.spokenValue();
        int nameLeft = swatches - EDGE - stage.metrics.width(name);
        if (nameLeft >= left + stage.metrics.width(label) + EDGE) {
            canvas.text(name, nameLeft, top, theme.textMuted);
        }
    }
}
