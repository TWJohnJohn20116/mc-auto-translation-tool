package org.universaltranslator.core.ui;

import org.universaltranslator.core.HudIndicatorColor;
import org.universaltranslator.core.HudIndicatorContent;
import org.universaltranslator.core.HudIndicatorVisibility;
import org.universaltranslator.core.HudStatus;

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
    private static final int CAPTION = UiControls.CAPTION;
    private static final int GLYPH_HEIGHT = UiControls.GLYPH_HEIGHT;
    private static final int CARD_HEIGHT = 26;
    private static final int CARD_GAP = 3;
    private static final int SWATCH_ROW = 16;
    /** How far the button with the key reaches above the caption it stands beside. */
    private static final int KEY_RISE = 3;
    private static final int SLIDER = UiControls.SLIDER;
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

    /** The hints are worth their line only where the picture keeps a sensible size without it. */
    @Override
    public boolean needsNote(int height) {
        return height >= MIN_HEIGHT + UiPanelLayout.NOTE_HEIGHT;
    }

    @Override
    public void draw(UiPanel.Stage stage, UiRect area) {
        int rowBottom = area.top + UiPanelLayout.ROW_HEIGHT;
        int half = area.left + area.width() / 2;
        stage.plainRow(stage.row("hud"), new UiRect(area.left, area.top, half, rowBottom));
        stage.plainRow(stage.row("hud-marks"), new UiRect(half, area.top, area.right, rowBottom));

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
        UiControls.slider(stage, stage.row("hud-size"), captions.size, new UiRect(second, y, right, y + SLIDER));
        y += SLIDER + gap;
        UiControls.slider(stage, stage.row("hud-margin"), captions.margin, new UiRect(second, y, right, y + SLIDER));

        int cards = top + height + BLOCK_GAP;
        int cardsBottom = cards + CAPTION + CARD_HEIGHT;
        // Four choices on either side, so here the halves are equal.
        split = left + (right - left - COLUMN_GAP) / 2;
        second = split + COLUMN_GAP;
        final HudIndicatorContent[] contents = HudIndicatorContent.values();
        final UiRow content = stage.row("hud-content");
        drawCards(stage, content, captions.text, captions.contentCards, new UiRect(left, cards, split, cardsBottom),
                (index, card) -> drawSample(stage, contents[index], card, content.enabled.getAsBoolean()));
        final HudIndicatorVisibility[] moments = HudIndicatorVisibility.values();
        final UiRow moment = stage.row("hud-visibility");
        UiRow key = stage.row("hud-key");
        boolean keyed = key.visible.getAsBoolean();
        String keyName = keyed ? key.value.get() : "";
        int keyWidth = keyed ? UiControls.buttonWidth(stage.metrics, keyName, (right - second) / 2) : 0;
        drawCards(stage, moment, UiText.ellipsize(stage.metrics, captions.moments, right - second - keyWidth - 4),
                captions.momentCards, new UiRect(second, cards, right, cardsBottom),
                (index, card) -> drawMoments(stage, moments[index], card, moment.enabled.getAsBoolean()));
        if (keyed) {
            UiRect button = new UiRect(right - keyWidth, cards - KEY_RISE, right, cards + CAPTION - KEY_RISE + 1);
            stage.place(key, button);
            UiControls.button(stage, button, keyName, key.enabled.getAsBoolean(), stage.focused(key.id), key.action);
        }
    }

    private void drawSwatches(UiPanel.Stage stage, final UiRow row, UiRect area) {
        UiControls.group(stage, row, captions.color, area, area.width());
        boolean enabled = row.enabled.getAsBoolean();
        HudIndicatorColor[] colors = HudIndicatorColor.values();
        int top = area.top + CAPTION;
        for (int index = 0; index < colors.length; index++) {
            final int option = index;
            // The first and the last circle line up with the ends of the sliders below them.
            int center = area.left + SWATCH_ROW / 2 + index * (area.width() - SWATCH_ROW) / (colors.length - 1);
            UiRect target = new UiRect(center - SWATCH_ROW / 2, top, center + SWATCH_ROW / 2, top + SWATCH_ROW);
            UiControls.swatch(stage, target, colors[index].argb(), index == row.number.getAsInt(), enabled);
            if (enabled) {
                stage.click(target, () -> row.change.accept(option));
            }
        }
    }

    private static void drawCards(UiPanel.Stage stage, final UiRow row, String caption, String[] names,
            UiRect area, CardArt art) {
        UiControls.group(stage, row, caption, area, area.width());
        boolean enabled = row.enabled.getAsBoolean();
        int top = area.top + CAPTION;
        for (int index = 0; index < names.length; index++) {
            final int option = index;
            int left = area.left + index * (area.width() + CARD_GAP) / names.length;
            int right = area.left + (index + 1) * (area.width() + CARD_GAP) / names.length - CARD_GAP;
            UiRect card = new UiRect(left, top, right, area.bottom);
            boolean chosen = index == row.number.getAsInt();
            boolean over = enabled && stage.over(card);
            UiControls.card(stage, card, chosen, over, enabled);
            art.draw(index, card);
            String name = UiText.ellipsize(stage.metrics, names[index], card.width() - 2);
            stage.canvas.text(name, left + (card.width() - stage.metrics.width(name) + 1) / 2, card.top + 15,
                    UiControls.cardText(stage.theme, chosen, over, enabled));
            if (enabled) {
                stage.click(card, () -> row.change.accept(option));
            }
        }
    }

    /** The icon with the text this choice puts beside it. */
    private void drawSample(UiPanel.Stage stage, HudIndicatorContent content, UiRect card, boolean enabled) {
        String text = UiText.ellipsize(stage.metrics, preview.label(content), card.width() - GLYPH_HEIGHT - 7);
        int width = GLYPH_HEIGHT + (text.isEmpty() ? 0 : 3 + stage.metrics.width(text));
        int left = card.left + (card.width() - width) / 2;
        int top = card.top + 4;
        boolean status = content == HudIndicatorContent.ACTIVITY;
        HudCapsule.icon(stage.canvas, status ? HudStatus.State.WORKING : HudStatus.State.IDLE, left, top,
                GLYPH_HEIGHT, !enabled ? stage.theme.trackOff : status ? stage.theme.accent : stage.theme.success, -1L);
        stage.canvas.text(text, left + GLYPH_HEIGHT + 3, top, enabled ? stage.theme.text : stage.theme.textDisabled);
    }

    /** Translation on, translating, translation off; the states in which the indicator shows are lit. */
    private static void drawMoments(UiPanel.Stage stage, HudIndicatorVisibility moment, UiRect card,
            boolean enabled) {
        if (moment == HudIndicatorVisibility.WHILE_HOLDING) {
            UiShapes.icon(stage.canvas, UiShapes.KEY, card.left + (card.width() - UiShapes.KEY[0].length()) / 2,
                    card.top + 4, enabled ? stage.theme.success : stage.theme.trackOff);
            return;
        }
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
