package org.universaltranslator.core.ui;

import org.universaltranslator.core.HudIndicatorColor;
import org.universaltranslator.core.HudIndicatorContent;
import org.universaltranslator.core.HudIndicatorVisibility;

/** The HUD page as a picture: a large preview, colour swatches, sliders and illustrated cards. */
final class HudPageLayout implements UiPageLayout {
    /** Captions of the picture, which are shorter than the row labels of the plain page. */
    static final class Captions {
        String color;
        String size;
        String margin;
        String text;
        String moments;
        /** In the order of {@link HudIndicatorContent}. */
        String[] contentCards;
        /** In the order of {@link HudIndicatorVisibility}. */
        String[] momentCards;
    }

    private interface CardArt {
        void draw(int index, UiRect card);
    }

    private static final int EDGE = 8;
    private static final int COLUMN_GAP = 14;
    private static final int BLOCK_GAP = 8;
    private static final int CAPTION = 12;
    private static final int GLYPH_HEIGHT = 8;
    private static final int CARD_HEIGHT = 26;
    private static final int CARD_GAP = 3;
    private static final int CARD_RADIUS = 4;
    private static final int SWATCH_ROW = 16;
    private static final int SWATCH = 12;
    private static final int KNOB = 8;
    private static final int SLIDER = CAPTION + KNOB;
    private static final int CONTROLS = CAPTION + SWATCH_ROW + SLIDER * 2;
    private static final int MIN_PREVIEW = CONTROLS + 12;
    private static final int MIN_WIDTH = 290 + EDGE * 2;
    private static final int MIN_HEIGHT = UiPanelLayout.ROW_HEIGHT + EDGE + MIN_PREVIEW + BLOCK_GAP
            + CAPTION + CARD_HEIGHT + EDGE;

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

    @Override
    public void draw(UiPanel.Stage stage, UiRect area) {
        int rowBottom = area.top + UiPanelLayout.ROW_HEIGHT;
        stage.plainRow(stage.row("hud"), new UiRect(area.left, area.top, area.right, rowBottom));

        int left = area.left + EDGE;
        int right = area.right - EDGE;
        int split = left + (right - left - COLUMN_GAP) * 3 / 5;
        int second = split + COLUMN_GAP;
        int top = rowBottom + EDGE;
        int room = area.bottom - EDGE - CARD_HEIGHT - CAPTION - BLOCK_GAP - top;
        // The proportions of the player's own window, as far as the page has the height for them.
        int height = Math.max(MIN_PREVIEW,
                Math.min(room, (split - left) * stage.screenHeight / stage.screenWidth));

        UiRow corner = stage.row(HudPreviewControl.CORNER_ROW);
        UiRect screen = new UiRect(left, top, split, top + height);
        stage.place(corner, screen);
        preview.draw(stage, screen, corner.enabled.getAsBoolean());

        int gap = Math.min(18, (height - CONTROLS) / 2);
        int y = top;
        drawSwatches(stage, stage.row("hud-color"), new UiRect(second, y, right, y + CAPTION + SWATCH_ROW));
        y += CAPTION + SWATCH_ROW + gap;
        drawSlider(stage, stage.row("hud-size"), captions.size, new UiRect(second, y, right, y + SLIDER));
        y += SLIDER + gap;
        drawSlider(stage, stage.row("hud-margin"), captions.margin, new UiRect(second, y, right, y + SLIDER));

        int cards = top + height + BLOCK_GAP;
        int cardsBottom = cards + CAPTION + CARD_HEIGHT;
        final HudIndicatorContent[] contents = HudIndicatorContent.values();
        final UiRow content = stage.row("hud-content");
        drawCards(stage, content, captions.text, captions.contentCards, new UiRect(left, cards, split, cardsBottom),
                (index, card) -> drawSample(stage, contents[index], card, content.enabled.getAsBoolean()));
        final HudIndicatorVisibility[] moments = HudIndicatorVisibility.values();
        final UiRow moment = stage.row("hud-visibility");
        drawCards(stage, moment, captions.moments, captions.momentCards,
                new UiRect(second, cards, right, cardsBottom),
                (index, card) -> drawMoments(stage, moments[index], card, moment.enabled.getAsBoolean()));
    }

    /** Caption of a group, with the focus ring around the whole group when the keyboard is on it. */
    private static void drawGroup(UiPanel.Stage stage, UiRow row, String caption, UiRect area, int captionWidth) {
        stage.place(row, area);
        if (stage.focused(row.id)) {
            stage.canvas.roundFill(area.left - 4, area.top - 4, area.right + 4, area.bottom + 4, 5, stage.theme.text);
            stage.canvas.roundFill(area.left - 3, area.top - 3, area.right + 3, area.bottom + 3, 4, stage.theme.panel);
        }
        stage.canvas.text(UiText.ellipsize(stage.metrics, caption, captionWidth), area.left, area.top,
                row.enabled.getAsBoolean() ? stage.theme.textMuted : stage.theme.textDisabled);
    }

    private void drawSwatches(UiPanel.Stage stage, final UiRow row, UiRect area) {
        drawGroup(stage, row, captions.color, area, area.width());
        boolean enabled = row.enabled.getAsBoolean();
        HudIndicatorColor[] colors = HudIndicatorColor.values();
        int top = area.top + CAPTION;
        for (int index = 0; index < colors.length; index++) {
            final int option = index;
            // The first and the last circle line up with the ends of the sliders below them.
            int center = area.left + SWATCH_ROW / 2 + index * (area.width() - SWATCH_ROW) / (colors.length - 1);
            int middle = top + SWATCH_ROW / 2;
            UiRect target = new UiRect(center - SWATCH_ROW / 2, top, center + SWATCH_ROW / 2, top + SWATCH_ROW);
            if (index == row.number.getAsInt()) {
                circle(stage.canvas, center, middle, SWATCH + 4, enabled ? stage.theme.text : stage.theme.textDisabled);
                circle(stage.canvas, center, middle, SWATCH + 2, stage.theme.panel);
            } else if (enabled && stage.over(target)) {
                circle(stage.canvas, center, middle, SWATCH + 4, stage.theme.border);
                circle(stage.canvas, center, middle, SWATCH + 2, stage.theme.panel);
            }
            // White would vanish on the light theme without an edge.
            circle(stage.canvas, center, middle, SWATCH, stage.theme.trackOff);
            circle(stage.canvas, center, middle, SWATCH - 2, enabled ? colors[index].argb() : stage.theme.disabledFill);
            if (enabled) {
                stage.click(target, () -> row.change.accept(option));
            }
        }
    }

    private static void circle(UiCanvas canvas, int centerX, int centerY, int size, int argb) {
        int left = centerX - size / 2;
        int top = centerY - size / 2;
        canvas.roundFill(left, top, left + size, top + size, size / 2, argb);
    }

    private static void drawSlider(UiPanel.Stage stage, final UiRow row, String caption, UiRect area) {
        String value = Integer.toString(row.number.getAsInt());
        int valueWidth = stage.metrics.width(value);
        drawGroup(stage, row, caption, area, area.width() - valueWidth - 6);
        boolean enabled = row.enabled.getAsBoolean();
        UiTheme theme = stage.theme;
        stage.canvas.text(value, area.right - valueWidth, area.top, enabled ? theme.text : theme.textDisabled);

        final int left = area.left;
        final int travel = Math.max(1, area.width() - KNOB);
        final int range = row.maximum - row.minimum;
        int top = area.top + CAPTION;
        int knob = left + (row.number.getAsInt() - row.minimum) * travel / range;
        UiRect target = new UiRect(left, top - 3, area.right, top + KNOB + 3);
        int filled = !enabled ? theme.trackOff : stage.over(target) ? theme.accentHover : theme.accent;
        stage.canvas.roundFill(left, top + 2, area.right, top + 6, 2, enabled ? theme.trackOff : theme.disabledFill);
        stage.canvas.roundFill(left, top + 2, knob + KNOB / 2, top + 6, 2, filled);
        stage.canvas.roundFill(knob, top, knob + KNOB, top + KNOB, KNOB / 2, filled);
        stage.canvas.roundFill(knob + 2, top + 2, knob + 6, top + 6, 2, theme.panel);
        if (enabled) {
            stage.follow(target, new UiPanel.Drag() {
                @Override
                public void to(double x, double y) {
                    long step = Math.round((x - left - KNOB / 2.0D) * range / travel);
                    row.change.accept((int) Math.max(row.minimum, Math.min(row.maximum, row.minimum + step)));
                }

                @Override
                public void end() {
                }
            });
        }
    }

    private static void drawCards(UiPanel.Stage stage, final UiRow row, String caption, String[] names,
            UiRect area, CardArt art) {
        drawGroup(stage, row, caption, area, area.width());
        boolean enabled = row.enabled.getAsBoolean();
        UiTheme theme = stage.theme;
        int top = area.top + CAPTION;
        for (int index = 0; index < names.length; index++) {
            final int option = index;
            int left = area.left + index * (area.width() + CARD_GAP) / names.length;
            int right = area.left + (index + 1) * (area.width() + CARD_GAP) / names.length - CARD_GAP;
            UiRect card = new UiRect(left, top, right, area.bottom);
            boolean chosen = index == row.number.getAsInt();
            boolean over = enabled && stage.over(card);
            int fill = !enabled ? theme.disabledFill : chosen ? theme.tabActive
                    : over ? theme.controlHover : theme.control;
            if (chosen) {
                stage.canvas.roundFill(left, top, right, card.bottom, CARD_RADIUS,
                        enabled ? theme.accent : theme.trackOff);
                stage.canvas.roundFill(left + 1, top + 1, right - 1, card.bottom - 1, CARD_RADIUS - 1, fill);
            } else {
                stage.canvas.roundFill(left, top, right, card.bottom, CARD_RADIUS, fill);
            }
            art.draw(index, card);
            String name = UiText.ellipsize(stage.metrics, names[index], card.width() - 2);
            stage.canvas.text(name, left + (card.width() - stage.metrics.width(name) + 1) / 2, card.top + 15,
                    !enabled ? theme.textDisabled : chosen || over ? theme.text : theme.textMuted);
            if (enabled) {
                stage.click(card, () -> row.change.accept(option));
            }
        }
    }

    /** The indicator square with the text this choice puts beside it. */
    private void drawSample(UiPanel.Stage stage, HudIndicatorContent content, UiRect card, boolean enabled) {
        String text = UiText.ellipsize(stage.metrics, preview.label(content), card.width() - GLYPH_HEIGHT - 7);
        int width = GLYPH_HEIGHT + (text.isEmpty() ? 0 : 3 + stage.metrics.width(text));
        int left = card.left + (card.width() - width) / 2;
        int top = card.top + 4;
        stage.canvas.fill(left, top, left + GLYPH_HEIGHT, top + GLYPH_HEIGHT, 0xFF000000);
        stage.canvas.fill(left + 1, top + 1, left + GLYPH_HEIGHT - 1, top + GLYPH_HEIGHT - 1,
                enabled ? preview.color() : stage.theme.trackOff);
        stage.canvas.text(text, left + GLYPH_HEIGHT + 3, top, enabled ? stage.theme.text : stage.theme.textDisabled);
    }

    /** Translation on, translating, translation off; the states in which the indicator shows are lit. */
    private static void drawMoments(UiPanel.Stage stage, HudIndicatorVisibility moment, UiRect card,
            boolean enabled) {
        boolean always = moment == HudIndicatorVisibility.ALWAYS;
        boolean[] lit = {always, always || moment == HudIndicatorVisibility.WHILE_TRANSLATING,
                always || moment == HudIndicatorVisibility.WHEN_DISABLED};
        String[][] icons = {UiShapes.POWER, UiShapes.SPEECH, UiShapes.POWER};
        int left = card.left + (card.width() - 31) / 2;
        for (int index = 0; index < icons.length; index++) {
            UiShapes.icon(stage.canvas, icons[index], left, card.top + 5, !enabled || !lit[index] ? stage.theme.trackOff
                    : index == 2 ? stage.theme.error : stage.theme.success);
            left += icons[index][0].length() + 4;
        }
    }
}
