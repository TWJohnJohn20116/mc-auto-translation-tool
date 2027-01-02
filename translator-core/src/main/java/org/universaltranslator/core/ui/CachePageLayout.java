package org.universaltranslator.core.ui;

import org.universaltranslator.core.TranslationNotebook.Note;

import java.util.List;

/** The cache page as a list on the left and the chosen translation, ready to be changed, on the right. */
final class CachePageLayout implements UiPageLayout {
    private static final int EDGE = 8;
    private static final int TOP = 7;
    private static final int HEAD = 25;
    private static final int HEAD_BUTTON = 16;
    private static final int TABS = 16;
    private static final int TABS_GAP = 3;
    private static final int SEARCH = 140;
    private static final int FIELD = 14;
    private static final int LINE = 26;
    private static final int COLUMN_GAP = 14;
    private static final int BAR = 2;
    private static final int BUTTON = 16;
    private static final int BUTTON_GAP = 3;
    private static final int CAPTION = 11;
    private static final int EDITOR_MINIMUM = 30;
    private static final int LIST_MINIMUM = LINE * 4 - 1;
    private static final int MIN_WIDTH = 270 + EDGE * 2;
    private static final int MIN_HEIGHT = TOP + HEAD + TABS + TABS_GAP + LIST_MINIMUM + TOP;

    /** The box of the translation where the page is a plain list of rows. */
    static final class Editor implements UiBlock {
        private static final int BOX = 40;
        private final CachePage page;

        Editor(CachePage page) {
            this.page = page;
        }

        @Override
        public int height(int room) {
            return Math.min(room, CAPTION + BOX + 4);
        }

        @Override
        public void draw(UiPanel.Stage stage, UiRow row, UiRect area) {
            int left = area.left + EDGE;
            int right = area.right - EDGE;
            drawCaption(stage, page, left, right, area.top + 1);
            UiRect frame = new UiRect(left, area.top + 1 + CAPTION, right, area.bottom - 2);
            stage.place(row, frame);
            stage.field(row, frame);
        }
    }

    private final CachePage page;

    CachePageLayout(CachePage page) {
        this.page = page;
    }

    @Override
    public boolean fits(int width, int height) {
        return width >= MIN_WIDTH && height >= MIN_HEIGHT;
    }

    @Override
    public boolean needsNote(int height) {
        return height >= MIN_HEIGHT + UiPanelLayout.NOTE_HEIGHT;
    }

    @Override
    public void scroll(int lines) {
        page.scrollTo(page.first() + lines * 2);
    }

    @Override
    public void draw(UiPanel.Stage stage, UiRect area) {
        int left = area.left + EDGE;
        int right = area.right - EDGE;
        int top = area.top + TOP;
        drawHead(stage, left, right, top);
        top += HEAD;
        drawTabs(stage, left, right, top);
        top += TABS + TABS_GAP;
        int bottom = area.bottom - TOP;
        if (page.current() == null) {
            List<String> lines = UiText.wrap(stage.metrics, page.emptyText(), right - left - EDGE * 4, 3);
            int y = top + (bottom - top - lines.size() * UiControls.LINE) / 2;
            for (String line : lines) {
                stage.canvas.text(line, left + (right - left - stage.metrics.width(line)) / 2, y,
                        stage.theme.textMuted);
                y += UiControls.LINE;
            }
            return;
        }
        int split = left + (right - left) * 6 / 11;
        drawList(stage, new UiRect(left, top, split, bottom));
        drawChosen(stage, new UiRect(split + COLUMN_GAP, top, right, bottom));
    }

    private void drawHead(UiPanel.Stage stage, int left, int right, int top) {
        UiTheme theme = stage.theme;
        UiMetrics metrics = stage.metrics;
        UiRow clear = stage.row(CachePage.CLEAR);
        int width = UiControls.buttonWidth(metrics, clear.label, (right - left) / 4);
        UiRect button = new UiRect(right - width, top, right, top + HEAD_BUTTON);
        stage.place(clear, button);
        UiControls.button(stage, button, clear.label, clear.enabled.getAsBoolean(), stage.focused(clear.id),
                clear.action);
        UiRow toDisk = stage.row(CachePage.TO_DISK);
        width = Math.min((right - left) / 3, metrics.width(toDisk.label) + 40);
        UiRect toggle = new UiRect(button.left - 6 - width, top, button.left - 6, top + HEAD_BUTTON);
        stage.smallToggle(toDisk, toggle);

        int x = left;
        int y = top + (HEAD_BUTTON - UiControls.GLYPH_HEIGHT) / 2;
        for (String[] part : page.summary()) {
            int end = x;
            for (String piece : part) {
                end += piece.isEmpty() ? 0 : metrics.width(piece) + 4;
            }
            if (end > toggle.left - 4) {
                break;
            }
            for (int index = 0; index < part.length; index++) {
                if (!part[index].isEmpty()) {
                    stage.canvas.text(part[index], x, y, index == 1 ? theme.text : theme.textMuted);
                    x += metrics.width(part[index]) + 4;
                }
            }
            x += 8;
        }
    }

    private void drawTabs(UiPanel.Stage stage, int left, int right, int top) {
        int field = right - Math.min(SEARCH, (right - left) * 2 / 5);
        UiControls.tabs(stage, stage.row(CachePage.TABS), new UiRect(left, top, field - 6, top + TABS));
        stage.canvas.fill(field - 6, top + TABS - 1, right, top + TABS, stage.theme.border);
        UiRow search = stage.row(CachePage.SEARCH);
        UiRect frame = new UiRect(field, top - 3, right - 1, top - 3 + FIELD);
        String matches = UiText.ellipsize(stage.metrics, page.matches(), frame.width() / 2);
        int width = stage.metrics.width(matches);
        stage.place(search, frame);
        stage.field(search, frame, matches.isEmpty() ? 0 : width + 4);
        stage.canvas.text(matches, frame.right - 4 - width, frame.top + 3, stage.theme.textMuted);
    }

    private void drawList(UiPanel.Stage stage, UiRect area) {
        UiTheme theme = stage.theme;
        UiMetrics metrics = stage.metrics;
        List<Note> notes = page.shown();
        int room = (area.height() + 1) / LINE;
        int first = page.first(room);
        UiRow row = stage.row(CachePage.LIST);
        stage.place(row, area);
        int y = area.top;
        for (int index = first; index < Math.min(notes.size(), first + room); index++) {
            final int line = index;
            Note note = notes.get(index);
            UiRect card = new UiRect(area.left, y, area.right, y + LINE - 1);
            boolean chosen = index == page.selected();
            if (chosen) {
                if (stage.focused(row.id)) {
                    UiControls.ring(stage, card, UiControls.RADIUS, theme.tabActive);
                } else {
                    stage.canvas.roundFill(card.left, card.top, card.right, card.bottom, UiControls.RADIUS,
                            theme.tabActive);
                }
                stage.canvas.roundFill(card.left + 2, card.top + 5, card.left + 4, card.bottom - 5, 1, theme.accent);
            } else if (stage.over(card)) {
                stage.canvas.roundFill(card.left, card.top, card.right, card.bottom, UiControls.RADIUS,
                        theme.rowHover);
            }
            int left = card.left + 9;
            int right = card.right - 6;
            String kind = UiText.ellipsize(metrics, page.kindName(note), card.width() / 3);
            stage.canvas.text(kind, right - metrics.width(kind), y + 3, theme.textDisabled);
            stage.canvas.text(UiText.ellipsize(metrics,
                    note.original == null ? page.unknown : CachePage.oneLine(note.original),
                    right - metrics.width(kind) - 6 - left), left, y + 3,
                    note.original == null ? theme.textDisabled : theme.textMuted);
            String tag = note.edited ? UiText.ellipsize(metrics, page.editedTag, card.width() / 3) : "";
            stage.canvas.text(tag, right - metrics.width(tag), y + 14, theme.accent);
            stage.canvas.text(UiText.ellipsize(metrics, CachePage.oneLine(note.translation),
                    right - metrics.width(tag) - 6 - left), left, y + 14, theme.text);
            stage.click(card, () -> page.select(line));
            y += LINE;
            if (!chosen && index + 1 != page.selected() && index + 1 < Math.min(notes.size(), first + room)) {
                stage.canvas.fill(area.left + 6, y - 1, area.right - 4, y, theme.rowLine);
            }
        }
        if (notes.size() > room) {
            drawScrollbar(stage, new UiRect(area.right + 4, area.top, area.right + 4 + BAR, area.bottom),
                    notes.size() - room, area.height() * room / notes.size(), first);
        }
    }

    private void drawScrollbar(UiPanel.Stage stage, final UiRect track, final int maximum, int wanted, int first) {
        final int thumb = Math.max(12, wanted);
        final int travel = Math.max(1, track.height() - thumb);
        int top = track.top + (int) ((long) travel * first / maximum);
        stage.canvas.fill(track.left, track.top, track.right, track.bottom, stage.theme.rowLine);
        stage.canvas.fill(track.left, top, track.right, top + thumb, stage.theme.textDisabled);
        // Wider than it looks: two pixels are hard to hit.
        stage.follow(new UiRect(track.left - 3, track.top, track.right + 3, track.bottom), new UiPanel.Drag() {
            @Override
            public void to(double x, double y) {
                page.scrollTo((int) Math.round((y - track.top - thumb / 2.0D) * maximum / travel));
            }

            @Override
            public void end() {
            }
        });
    }

    private void drawChosen(UiPanel.Stage stage, UiRect area) {
        UiTheme theme = stage.theme;
        UiMetrics metrics = stage.metrics;
        Note note = page.current();
        int buttons = area.bottom - BUTTON * 2 - BUTTON_GAP;
        int y = area.top;
        stage.canvas.text(UiText.ellipsize(metrics, page.originalCaption, area.width()), area.left, y,
                theme.textMuted);
        y += CAPTION;
        int room = (buttons - 4 - EDITOR_MINIMUM - CAPTION - 5 - y) / UiControls.LINE;
        List<String> original = UiText.wrapLines(metrics,
                note.original == null ? page.unknownHint : note.original.replace("\u00a7", ""), area.width(),
                Math.max(1, room));
        UiControls.lines(stage, original, area.left, y, note.original == null ? theme.textDisabled : theme.text);
        y += original.size() * UiControls.LINE + 5;
        drawCaption(stage, page, area.left, area.right, y);
        y += CAPTION;
        UiRow edit = stage.row(CachePage.EDIT);
        UiRect frame = new UiRect(area.left + 1, y, area.right - 1, buttons - 4);
        stage.place(edit, frame);
        stage.field(edit, frame);

        UiRect save = new UiRect(area.left, buttons, area.right, buttons + BUTTON);
        button(stage, stage.row(CachePage.SAVE), null, save, stage.over(save) ? theme.accentHover : theme.accent,
                theme.onAccent);
        int top = save.bottom + BUTTON_GAP;
        int middle = area.left + (area.width() - 4) / 2;
        UiRect again = new UiRect(area.left, top, middle, top + BUTTON);
        button(stage, stage.row(CachePage.AGAIN), page.againText(), again,
                stage.over(again) ? theme.controlHover : theme.control, theme.text);
        UiRect delete = new UiRect(middle + 4, top, area.right, top + BUTTON);
        button(stage, stage.row(CachePage.DELETE), null, delete,
                stage.over(delete) ? theme.controlHover : theme.control, theme.error);
    }

    /** @param caption other than the label of the row, or null */
    private static void button(UiPanel.Stage stage, UiRow row, String caption, UiRect area, int fill, int color) {
        stage.place(row, area);
        UiControls.button(stage, area, caption == null ? row.label : caption, row.enabled.getAsBoolean(),
                stage.focused(row.id), fill, color, row.action);
    }

    /** What the box below is for and, at the other end, what is to be said about the text in it. */
    private static void drawCaption(UiPanel.Stage stage, CachePage page, int left, int right, int top) {
        UiMetrics metrics = stage.metrics;
        String caption = UiText.ellipsize(metrics, page.translationCaption, (right - left) / 2);
        stage.canvas.text(caption, left, top, stage.theme.textMuted);
        String state = UiText.ellipsize(metrics, page.state(), right - left - metrics.width(caption) - 6);
        stage.canvas.text(state, right - metrics.width(state), top, stage.theme.tone(page.tone()));
    }
}
