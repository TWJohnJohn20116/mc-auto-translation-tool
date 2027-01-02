package org.universaltranslator.core.ui;

import org.universaltranslator.core.HudIndicatorColor;

/**
 * The HUD page: on the left what the player will see, on the right a tab for when it is shown and one
 * for its looks, and below both the marks in the chat.
 */
final class HudPageLayout implements UiPageLayout {
    static final class Captions {
        String color;
        String size;
        String margin;
        /** One line under the name of each choice of the first tab. */
        String[] modeHints;
        String working;
        String failed;
    }

    private static final String[][] MODE_ICONS = {
            UiShapes.CHECK, UiShapes.SPEECH, UiShapes.KEY, UiShapes.CROSS};
    /** Number of the choice that needs a key. */
    private static final int HOLD = 2;

    private static final int EDGE = 8;
    private static final int COLUMN_GAP = 12;
    private static final int ROW = UiPanelLayout.ROW_HEIGHT;
    private static final int CAPTION = UiControls.CAPTION;
    private static final int GLYPH_HEIGHT = UiControls.GLYPH_HEIGHT;
    private static final int CARD = 14;
    private static final int SPACE = 5;
    private static final int CLOSE_UP = 24;
    private static final int CLOSE_UP_MAXIMUM = 56;
    private static final int TABS = 16;
    private static final int TABS_GAP = 6;
    private static final int MODES = 4;
    private static final int MODE_GAP = 3;
    private static final int MODE_MAXIMUM = 32;
    private static final int MODE_ICON = 20;
    private static final int KEY_HEIGHT = 14;
    private static final int SWATCH_ROW = 16;
    private static final int LOOKS = CAPTION + SWATCH_ROW + (CAPTION + CARD) * 2 + ROW;
    private static final int COLUMN = TABS + TABS_GAP + LOOKS + 6;
    private static final int MIN_WIDTH = 290 + EDGE * 2;
    private static final int MIN_HEIGHT = EDGE + COLUMN + SPACE + ROW;

    private final HudPreviewControl preview;
    private final Captions captions;

    HudPageLayout(HudPreviewControl preview, Captions captions) {
        this.preview = preview;
        this.captions = captions;
    }

    @Override
    public boolean fits(int width, int height) {
        return width >= MIN_WIDTH && height >= MIN_HEIGHT;
    }

    /** The hints are worth their line only where the pictures keep a sensible size without it. */
    @Override
    public boolean needsNote(int height) {
        return height >= MIN_HEIGHT + UiPanelLayout.NOTE_HEIGHT * 2;
    }

    @Override
    public void draw(UiPanel.Stage stage, UiRect area) {
        int left = area.left + EDGE;
        int right = area.right - EDGE;
        int split = left + (right - left - COLUMN_GAP) * 11 / 20;
        int top = area.top + EDGE;
        int marks = area.bottom - ROW;
        int bottom = marks - SPACE;
        drawPreviews(stage, new UiRect(left, top, split, bottom));

        UiRect column = new UiRect(split + COLUMN_GAP, top, right, bottom);
        UiRow tabs = stage.row("hud-tabs");
        UiControls.tabs(stage, tabs, new UiRect(column.left, top, right, top + TABS));
        UiRect rest = new UiRect(column.left, top + TABS + TABS_GAP, right, bottom);
        if (tabs.number.getAsInt() == 0) {
            drawModes(stage, stage.row("hud-mode"), rest);
        } else {
            drawLooks(stage, rest, area.right);
        }

        stage.canvas.fill(area.left, marks - 1, area.right, marks, stage.theme.rowLine);
        drawMarks(stage, stage.row("hud-marks"), new UiRect(area.left, marks, area.right, area.bottom));
    }

    private void drawPreviews(UiPanel.Stage stage, UiRect area) {
        UiRow corner = stage.row(HudPreviewControl.CORNER_ROW);
        int height = Math.min(area.height() - CARD - SPACE * 2 - CLOSE_UP,
                area.width() * stage.screenHeight / stage.screenWidth);
        UiRect screen = new UiRect(area.left, area.top, area.right, area.top + height);
        stage.place(corner, screen);
        preview.draw(stage, screen, corner.enabled.getAsBoolean());

        int y = screen.bottom + SPACE;
        choice(stage, stage.row("hud-state"), new UiRect(area.left, y, area.right, y + CARD));
        y += CARD + SPACE;
        preview.drawCloseUp(stage, new UiRect(area.left, y, area.right,
                Math.min(area.bottom, y + CLOSE_UP_MAXIMUM)));
    }

    /** A choice without a caption. */
    private static void choice(UiPanel.Stage stage, UiRow row, UiRect area) {
        stage.place(row, area);
        if (stage.focused(row.id)) {
            UiControls.ring(stage, new UiRect(area.left - 1, area.top - 1, area.right + 1, area.bottom + 1),
                    UiControls.RADIUS + 1, stage.theme.panel);
        }
        UiControls.segments(stage, row, area);
    }

    private void drawModes(UiPanel.Stage stage, final UiRow row, UiRect area) {
        UiTheme theme = stage.theme;
        int height = Math.min(MODE_MAXIMUM, (area.height() - MODE_GAP * (MODES - 1)) / MODES);
        UiRect all = new UiRect(area.left, area.top, area.right,
                area.top + height * MODES + MODE_GAP * (MODES - 1));
        stage.place(row, all);
        if (stage.focused(row.id)) {
            UiControls.ring(stage, new UiRect(all.left - 2, all.top - 2, all.right + 2, all.bottom + 2),
                    UiControls.RADIUS + 1, theme.panel);
        }
        int top = area.top;
        for (int index = 0; index < MODES; index++) {
            final int option = index;
            UiRect card = new UiRect(area.left, top, area.right, top + height);
            boolean chosen = index == row.number.getAsInt();
            UiControls.card(stage, card, chosen, stage.over(card), true);
            String[] icon = MODE_ICONS[index];
            UiShapes.icon(stage.canvas, icon, card.left + (MODE_ICON - icon[0].length()) / 2,
                    card.top + (height - icon.length) / 2, chosen ? theme.accent : theme.textMuted);
            stage.click(card, () -> row.change.accept(option));

            int right = card.right - 4;
            if (index == HOLD) {
                UiRow key = stage.row("hud-key");
                if (key.visible.getAsBoolean()) {
                    right = drawKey(stage, key, card) - 4;
                }
            }
            int text = card.left + MODE_ICON;
            int y = card.top + (height - GLYPH_HEIGHT - UiControls.LINE) / 2;
            stage.canvas.text(UiText.ellipsize(stage.metrics, row.options[index], right - text), text, y,
                    theme.text);
            stage.canvas.text(UiText.ellipsize(stage.metrics, captions.modeHints[index], right - text), text,
                    y + UiControls.LINE, theme.textMuted);
            top += height + MODE_GAP;
        }
    }

    /** @return its left edge */
    private static int drawKey(UiPanel.Stage stage, UiRow row, UiRect card) {
        String name = row.value.get();
        int width = UiControls.buttonWidth(stage.metrics, name, card.width() / 2);
        int top = card.top + (card.height() - KEY_HEIGHT) / 2;
        UiRect button = new UiRect(card.right - 5 - width, top, card.right - 5, top + KEY_HEIGHT);
        stage.place(row, button);
        UiControls.cardButton(stage, button, name, stage.focused(row.id), row.action);
        return button.left;
    }

    private void drawLooks(UiPanel.Stage stage, UiRect area, int edge) {
        int gap = Math.min(6, (area.height() - LOOKS) / 3);
        int y = area.top;
        drawSwatches(stage, stage.row("hud-color"), new UiRect(area.left, y, area.right, y + CAPTION + SWATCH_ROW));
        y += CAPTION + SWATCH_ROW + gap;
        captioned(stage, stage.row("hud-size"), captions.size, new UiRect(area.left, y, area.right, y + CAPTION + CARD));
        y += CAPTION + CARD + gap;
        captioned(stage, stage.row("hud-margin"), captions.margin,
                new UiRect(area.left, y, area.right, y + CAPTION + CARD));
        y += CAPTION + CARD + gap;
        // A row keeps its text away from its edges, which here has to line up with the rest.
        stage.plainRow(stage.row("hud-text"), new UiRect(area.left - EDGE, y, edge, y + ROW));
    }

    private static void captioned(UiPanel.Stage stage, UiRow row, String caption, UiRect area) {
        UiControls.group(stage, row, caption, area, area.width(), 1);
        UiControls.segments(stage, row, new UiRect(area.left, area.top + CAPTION, area.right, area.bottom));
    }

    private void drawSwatches(UiPanel.Stage stage, final UiRow row, UiRect area) {
        UiControls.group(stage, row, captions.color, area, area.width(), 1);
        boolean enabled = row.enabled.getAsBoolean();
        HudIndicatorColor[] colors = HudIndicatorColor.values();
        int top = area.top + CAPTION;
        for (int index = 0; index < colors.length; index++) {
            final int option = index;
            int center = area.left + SWATCH_ROW / 2 + index * (area.width() - SWATCH_ROW) / (colors.length - 1);
            UiRect target = new UiRect(center - SWATCH_ROW / 2, top, center + SWATCH_ROW / 2, top + SWATCH_ROW);
            UiControls.swatch(stage, target, colors[index].argb(), index == row.number.getAsInt(), enabled);
            if (enabled) {
                stage.click(target, () -> row.change.accept(option));
            }
        }
    }

    /** The switch with the two marks it is about, as far as there is room for them. */
    private void drawMarks(UiPanel.Stage stage, UiRow row, UiRect area) {
        stage.plainRow(row, area);
        UiTheme theme = stage.theme;
        String[] texts = {"\u2026", captions.working, "!", captions.failed};
        int[] colors = {theme.accent, theme.textMuted, theme.error, theme.textMuted};
        int[] gaps = {4, 12, 4, 0};
        int width = 0;
        for (int index = 0; index < texts.length; index++) {
            width += stage.metrics.width(texts[index]) + gaps[index];
        }
        int x = area.left + EDGE + stage.metrics.width(row.label) + 14;
        if (x + width > area.right - 44) {
            return;
        }
        int y = area.top + (area.height() - GLYPH_HEIGHT) / 2;
        for (int index = 0; index < texts.length; index++) {
            stage.canvas.text(texts[index], x, y, colors[index]);
            x += stage.metrics.width(texts[index]) + gaps[index];
        }
    }
}
