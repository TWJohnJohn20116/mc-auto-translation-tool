package org.universaltranslator.core.ui;

import org.universaltranslator.core.UiLimits;

import java.util.List;

/** The scope page as eight cards that light up, two switches and the blocked words as tags. */
final class ScopesPageLayout implements UiPageLayout {
    static final class Captions {
        String question;
        String partial;
        String words;
        /** In the order of {@link ScopeCards.Area}. */
        String[] areas;
    }

    static final String CARD_ROW = "area-";

    private static final int EDGE = 8;
    private static final int TOP = 5;
    private static final int BUTTON = 14;
    private static final int COLUMNS = 4;
    private static final int GAP = 4;
    private static final int CARD = 30;
    private static final int CARD_MAXIMUM = 42;
    private static final int LINE = 9;
    private static final int TAG = 12;
    private static final int TAG_LINE = TAG + 3;
    private static final int TAG_TEXT = 100;
    private static final int CROSS = 5;
    private static final int MIN_WIDTH = 290;
    private static final int MIN_HEIGHT = TOP + BUTTON + 3 + CARD * 2 + GAP + 3 + UiPanelLayout.ROW_HEIGHT + 4
            + BUTTON + 4 + TAG + 2;

    private static final String[][] ICONS = {
            UiShapes.SPEECH, UiShapes.SCOREBOARD, UiShapes.PLAYERS, UiShapes.LETTER,
            UiShapes.CHEST, UiShapes.SIGN, UiShapes.PUZZLE, UiShapes.MENU};

    private final ScopeCards cards;
    private final BlockedWords words;
    private final Captions captions;
    /** First word on show, for a list longer than the room it has. */
    private int firstWord;

    ScopesPageLayout(ScopeCards cards, BlockedWords words, Captions captions) {
        this.cards = cards;
        this.words = words;
        this.captions = captions;
    }

    @Override
    public boolean fits(int width, int height) {
        return width >= MIN_WIDTH && height >= MIN_HEIGHT;
    }

    @Override
    public void draw(UiPanel.Stage stage, UiRect area) {
        int left = area.left + EDGE;
        int right = area.right - EDGE;
        int y = area.top + TOP;

        int buttons = drawButton(stage, "areas-off", right, y, (right - left) / 3);
        buttons = drawButton(stage, "areas-on", buttons - GAP, y, (right - left) / 3);
        stage.canvas.text(UiText.ellipsize(stage.metrics, captions.question, buttons - EDGE - left), left, y + 3,
                stage.theme.textMuted);
        y += BUTTON + 3;

        // Room to spare makes the cards larger and shows more words.
        int height = Math.min(CARD_MAXIMUM, CARD + (area.height() - MIN_HEIGHT) / 4);
        ScopeCards.Area[] areas = ScopeCards.Area.values();
        for (int index = 0; index < areas.length; index++) {
            int column = index % COLUMNS;
            int top = y + index / COLUMNS * (height + GAP);
            int span = right - left + GAP;
            drawCard(stage, areas[index], new UiRect(left + column * span / COLUMNS, top,
                    left + (column + 1) * span / COLUMNS - GAP, top + height));
        }
        y += height * 2 + GAP + 3;

        int middle = area.left + area.width() / 2;
        int bottom = y + UiPanelLayout.ROW_HEIGHT;
        stage.plainRow(stage.row("player-names"), new UiRect(area.left, y, middle, bottom));
        stage.plainRow(stage.row("mixed"), new UiRect(middle, y, area.right, bottom));
        y = bottom + 4;

        int field = left + (right - left) * 2 / 5;
        drawCaption(stage, left, y + 3, field - EDGE);
        stage.fieldLine(stage.row(SettingsPages.FIELD_BLOCKED), new UiRect(field, y, right, y + BUTTON));
        y += BUTTON + 4;
        drawWords(stage, new UiRect(left, y, right, area.bottom - 2));
    }

    /** @return the left edge of the button */
    private static int drawButton(UiPanel.Stage stage, String id, int right, int top, int limit) {
        UiRow row = stage.row(id);
        UiRect area = new UiRect(right - UiControls.buttonWidth(stage.metrics, row.label, limit), top, right,
                top + BUTTON);
        stage.place(row, area);
        UiControls.button(stage, area, row.label, true, stage.focused(id), row.action);
        return area.left;
    }

    private void drawCard(UiPanel.Stage stage, ScopeCards.Area area, UiRect card) {
        UiTheme theme = stage.theme;
        UiRow row = stage.row(CARD_ROW + area.id);
        ScopeCards.State state = cards.state(area);
        stage.place(row, card);
        if (stage.focused(row.id)) {
            UiControls.ring(stage, card, UiControls.RADIUS, theme.panel);
        }
        boolean over = stage.over(card);
        UiControls.card(stage, card, state == ScopeCards.State.ON, over, true);
        boolean partial = state == ScopeCards.State.PARTIAL;
        String[] icon = ICONS[area.ordinal()];
        int content = icon.length + 2 + LINE * (partial ? 2 : 1);
        int top = card.top + (card.height() - content) / 2;
        UiShapes.icon(stage.canvas, icon, card.left + (card.width() - icon[0].length()) / 2, top,
                state == ScopeCards.State.OFF ? theme.textDisabled : theme.accent);
        top += icon.length + 2;
        centered(stage, captions.areas[area.ordinal()], card, top,
                UiControls.cardText(theme, state != ScopeCards.State.OFF, over, true));
        if (partial) {
            centered(stage, captions.partial, card, top + LINE, theme.warning);
        }
        stage.click(card, row.action);
    }

    private static void centered(UiPanel.Stage stage, String text, UiRect card, int top, int color) {
        String shown = UiText.ellipsize(stage.metrics, text, card.width() - 4);
        stage.canvas.text(shown, card.left + (card.width() - stage.metrics.width(shown) + 1) / 2, top, color);
    }

    /** The heading of the words with how many of the possible ones are in use. */
    private void drawCaption(UiPanel.Stage stage, int left, int top, int right) {
        int used = words.rows().size();
        String count = used == 0 ? "" : used + "/" + UiLimits.KEYWORDS_MAX_ENTRIES;
        int width = stage.metrics.width(count);
        String caption = UiText.ellipsize(stage.metrics, captions.words, right - left - width - 5);
        stage.canvas.text(caption, left, top, stage.theme.textMuted);
        stage.canvas.text(count, left + stage.metrics.width(caption) + 5, top,
                used >= UiLimits.KEYWORDS_MAX_ENTRIES ? stage.theme.warning : stage.theme.textDisabled);
    }

    /** The tags that fit, and a button that turns to the next ones when some do not. */
    private void drawWords(UiPanel.Stage stage, UiRect room) {
        List<UiRow> rows = words.rows();
        if (firstWord >= rows.size()) {
            firstWord = 0;
        }
        int end = layTags(stage, room, rows, false);
        for (int index = 0; index < rows.size(); index++) {
            // The keyboard walks through all of them, so the one it is on has to be on show.
            if (stage.focused(rows.get(index).id) && (index < firstWord || index >= end)) {
                firstWord = index;
                end = layTags(stage, room, rows, false);
            }
        }
        layTags(stage, room, rows, true);
        int hidden = rows.size() - (end - firstWord);
        if (hidden > 0) {
            final int next = end < rows.size() ? end : 0;
            int lines = Math.max(1, (room.height() + TAG_LINE - TAG) / TAG_LINE);
            int top = room.top + (lines - 1) * TAG_LINE;
            UiControls.button(stage, new UiRect(room.right - moreWidth(stage, rows), top, room.right, top + TAG),
                    "+" + hidden, true, false, () -> firstWord = next);
        }
    }

    private static int moreWidth(UiPanel.Stage stage, List<UiRow> rows) {
        return stage.metrics.width("+" + rows.size()) + 10;
    }

    /** @return the first word there is no room for */
    private int layTags(UiPanel.Stage stage, UiRect room, List<UiRow> rows, boolean visible) {
        if (firstWord > 0) {
            return layTags(stage, room, rows, visible, moreWidth(stage, rows) + GAP);
        }
        int end = layTags(stage, room, rows, false, 0);
        return end == rows.size() && !visible ? end
                : layTags(stage, room, rows, visible, end == rows.size() ? 0 : moreWidth(stage, rows) + GAP);
    }

    /** @param reserved what the last line has to leave free at its end */
    private int layTags(UiPanel.Stage stage, UiRect room, List<UiRow> rows, boolean visible, int reserved) {
        int x = room.left;
        int y = room.top;
        for (int index = firstWord; index < rows.size(); index++) {
            UiRow row = rows.get(index);
            String text = UiText.ellipsize(stage.metrics, row.label, TAG_TEXT);
            int width = stage.metrics.width(text) + CROSS + 13;
            boolean last = y + TAG_LINE + TAG > room.bottom;
            if (x + width > room.right - (last ? reserved : 0)) {
                if (last) {
                    return index;
                }
                x = room.left;
                y += TAG_LINE;
            }
            if (visible) {
                drawTag(stage, row, text, new UiRect(x, y, x + width, y + TAG));
            }
            x += width + GAP;
        }
        return rows.size();
    }

    private static void drawTag(UiPanel.Stage stage, UiRow row, String text, UiRect tag) {
        UiTheme theme = stage.theme;
        stage.place(row, tag);
        if (stage.focused(row.id)) {
            UiControls.ring(stage, tag, UiControls.RADIUS, theme.panel);
        }
        stage.canvas.roundFill(tag.left, tag.top, tag.right, tag.bottom, UiControls.RADIUS, theme.control);
        stage.canvas.text(text, tag.left + 5, tag.top + 2, theme.text);
        // Only the cross removes the word; a press on the word itself may have meant something else.
        UiRect cross = new UiRect(tag.right - CROSS - 8, tag.top, tag.right, tag.bottom);
        UiShapes.icon(stage.canvas, UiShapes.CROSS, tag.right - CROSS - 4, tag.top + 4,
                stage.over(cross) ? theme.error : theme.textMuted);
        stage.click(cross, row.action);
    }
}
