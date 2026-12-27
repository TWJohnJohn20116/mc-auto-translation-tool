package org.universaltranslator.core.ui;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/** The parts of the engine page that are drawn across the whole row. */
final class EngineBlocks {
    private static final int EDGE = 8;
    private static final int CARD_GAP = 4;
    private static final int GLYPH = UiControls.GLYPH_HEIGHT;

    private EngineBlocks() {
    }

    /** One card per option, with two lines that say what choosing it means. */
    static final class Cards implements UiBlock {
        private static final int CARD = 34;
        private final String caption;
        private final String[] details;
        private final boolean levels;
        private final Supplier<String> note;

        /**
         * @param levels whether the options are steps of one scale, shown as one to n bars
         * @param note   why the choice has no effect at the moment; empty while it does
         */
        Cards(String caption, String[] details, boolean levels, Supplier<String> note) {
            this.caption = caption;
            this.details = details;
            this.levels = levels;
            this.note = note;
        }

        @Override
        public int height(int room) {
            return 3 + UiControls.CAPTION + CARD + 3;
        }

        @Override
        public void draw(UiPanel.Stage stage, final UiRow row, UiRect area) {
            UiTheme theme = stage.theme;
            UiMetrics metrics = stage.metrics;
            int left = area.left + EDGE;
            int right = area.right - EDGE;
            int width = right - left;
            String reason = note.get();
            int captionWidth = reason.isEmpty() ? width : Math.min(metrics.width(caption), width / 3);
            UiRect group = new UiRect(left, area.top + 3, right, area.bottom - 3);
            UiControls.group(stage, row, caption, group, captionWidth, 2);
            if (!reason.isEmpty()) {
                stage.canvas.text(UiText.ellipsize(metrics, reason, width - captionWidth - EDGE),
                        left + captionWidth + EDGE, group.top, theme.warning);
            }
            boolean enabled = row.enabled.getAsBoolean();
            int count = row.options.length;
            int top = group.top + UiControls.CAPTION;
            for (int index = 0; index < count; index++) {
                final int option = index;
                UiRect card = new UiRect(left + index * (width + CARD_GAP) / count, top,
                        left + (index + 1) * (width + CARD_GAP) / count - CARD_GAP, top + CARD);
                boolean chosen = index == row.number.getAsInt();
                boolean over = enabled && stage.over(card);
                UiControls.card(stage, card, chosen, over, enabled);
                int barsLeft = card.right - 6 - (levels ? count * 3 - 1 : 0);
                stage.canvas.text(UiText.ellipsize(metrics, row.options[index], barsLeft - card.left - EDGE),
                        card.left + 6, card.top + 4, enabled ? theme.text : theme.textDisabled);
                for (int bar = 0; levels && bar < count; bar++) {
                    int bottom = card.top + 4 + GLYPH;
                    stage.canvas.fill(barsLeft + bar * 3, bottom - 3 - bar * 2, barsLeft + bar * 3 + 2, bottom,
                            enabled && bar <= index ? theme.accent : theme.trackOff);
                }
                UiControls.lines(stage, UiText.wrap(metrics, details[index], card.width() - 12, 2),
                        card.left + 6, card.top + 14, UiControls.cardText(theme, chosen, over, enabled));
                if (enabled) {
                    stage.click(card, () -> row.change.accept(option));
                }
            }
        }
    }

    static final class Slider implements UiBlock {
        @Override
        public int height(int room) {
            return UiControls.SLIDER + 2;
        }

        @Override
        public void draw(UiPanel.Stage stage, UiRow row, UiRect area) {
            UiControls.slider(stage, row, row.label, new UiRect(area.left + EDGE, area.top + 1,
                    area.right - EDGE, area.bottom - 1), 0);
        }
    }

    /** The two speed settings as a picture: a tile per request, a square per sentence in it. */
    static final class Throughput implements UiBlock {
        private static final int TILE = 14;
        private static final int ACROSS = 4;
        private final IntSupplier requests;
        private final IntSupplier sentences;

        Throughput(IntSupplier requests, IntSupplier sentences) {
            this.requests = requests;
            this.sentences = sentences;
        }

        @Override
        public int height(int room) {
            return 2 + UiControls.CAPTION + TILE;
        }

        @Override
        public void draw(UiPanel.Stage stage, UiRow row, UiRect area) {
            int left = area.left + EDGE;
            int right = area.right - EDGE;
            stage.canvas.text(UiText.ellipsize(stage.metrics, row.value.get(), right - left), left, area.top + 2,
                    stage.theme.textMuted);
            int top = area.top + 2 + UiControls.CAPTION;
            int inside = sentences.getAsInt();
            for (int index = 0; index < requests.getAsInt() && left + TILE <= right; index++) {
                stage.canvas.roundFill(left, top, left + TILE, top + TILE, 3, stage.theme.control);
                if (inside == 1) {
                    stage.canvas.fill(left + 5, top + 5, left + 9, top + 9, stage.theme.accent);
                } else {
                    for (int cell = 0; cell < Math.min(inside, ACROSS * ACROSS); cell++) {
                        int x = left + 2 + cell % ACROSS * 3;
                        int y = top + 2 + cell / ACROSS * 3;
                        stage.canvas.fill(x, y, x + 2, y + 2, stage.theme.accent);
                    }
                }
                left += TILE + 2;
            }
        }
    }

    /** A button with room for the answer beside it. */
    static final class Test implements UiBlock {
        private static final int BUTTON = 16;
        private static final int LINES = 3;
        private final Supplier<String> answer;
        private final Supplier<UiTone> tone;

        Test(Supplier<String> answer, Supplier<UiTone> tone) {
            this.answer = answer;
            this.tone = tone;
        }

        @Override
        public int height(int room) {
            return LINES * UiControls.LINE + 4;
        }

        @Override
        public void draw(UiPanel.Stage stage, UiRow row, UiRect area) {
            int left = area.left + EDGE;
            int right = area.right - EDGE;
            int width = UiControls.buttonWidth(stage.metrics, row.label, (right - left) / 2);
            UiRect button = new UiRect(left, area.top + 9, left + width, area.top + 9 + BUTTON);
            stage.place(row, button);
            UiControls.button(stage, button, row.label, row.enabled.getAsBoolean(), stage.focused(row.id),
                    row.action);
            List<String> lines = UiText.wrap(stage.metrics, answer.get(), right - button.right - EDGE, LINES);
            int height = lines.size() * UiControls.LINE - 2;
            UiControls.lines(stage, lines, button.right + EDGE, area.top + (area.height() - height) / 2,
                    stage.theme.tone(tone.get()));
        }
    }

    /** One entry of a grid or a list to choose from; the current one is outlined. */
    static final class Entry implements UiBlock {
        private final BooleanSupplier current;

        Entry(BooleanSupplier current) {
            this.current = current;
        }

        @Override
        public int height(int room) {
            return 18;
        }

        @Override
        public void draw(UiPanel.Stage stage, UiRow row, UiRect area) {
            // In a grid the panel has left the margin already.
            int inset = row.columns > 1 ? 0 : EDGE;
            UiRect card = new UiRect(area.left + inset, area.top + 1, area.right - inset, area.bottom - 1);
            boolean chosen = current.getAsBoolean();
            boolean over = stage.over(card);
            stage.place(row, card);
            if (stage.focused(row.id)) {
                UiControls.ring(stage, card, UiControls.RADIUS, stage.theme.panel);
            }
            UiControls.card(stage, card, chosen, over, true);
            stage.canvas.text(UiText.ellipsize(stage.metrics, row.label, card.width() - 10), card.left + 5,
                    card.top + 4, stage.theme.text);
            stage.click(card, row.action);
        }
    }

    /** The prompt with several lines, buttons for its placeholders, its length and what is always added. */
    static final class Prompt implements UiBlock {
        static final String[] PLACEHOLDERS = {"{target}", "{source}", "{kind}", "{mode}"};
        private static final int BUTTON = 14;
        private static final int NOTE_LINES = 2;
        private final String insertCaption;
        private final String[] names;
        private final String fixedNote;
        private final IntSupplier length;
        private final int limit;
        private final Consumer<String> insert;

        /** @param names captions in the order of {@link #PLACEHOLDERS} */
        Prompt(String insertCaption, String[] names, String fixedNote, IntSupplier length, int limit,
                Consumer<String> insert) {
            this.insertCaption = insertCaption;
            this.names = names;
            this.fixedNote = fixedNote;
            this.length = length;
            this.limit = limit;
            this.insert = insert;
        }

        @Override
        public int height(int room) {
            // Whatever the switch above it leaves, but at least three lines of text.
            return Math.min(room, Math.max(BUTTON + 6 + 38 + NOTE_LINES * UiControls.LINE + 6,
                    Math.min(200, room - UiPanelLayout.ROW_HEIGHT)));
        }

        @Override
        public void draw(UiPanel.Stage stage, final UiRow row, UiRect area) {
            UiTheme theme = stage.theme;
            UiMetrics metrics = stage.metrics;
            int left = area.left + EDGE;
            int right = area.right - EDGE;
            int top = area.top + 3;

            int used = length.getAsInt();
            String counter = used + " / " + limit;
            int counterLeft = right - metrics.width(counter);
            stage.canvas.text(UiText.ellipsize(metrics, counter, right - left), Math.max(left, counterLeft), top + 3,
                    used >= limit ? theme.warning : theme.textMuted);
            int x = left;
            if (x + metrics.width(insertCaption) + EDGE < counterLeft) {
                stage.canvas.text(insertCaption, x, top + 3, theme.textMuted);
                x += metrics.width(insertCaption) + 6;
            }
            for (int index = 0; index < names.length; index++) {
                final String placeholder = PLACEHOLDERS[index];
                int width = metrics.width(names[index]) + 10;
                if (x + width + EDGE > counterLeft) {
                    // The placeholders can be typed as well; the buttons only save doing so.
                    break;
                }
                UiControls.button(stage, new UiRect(x, top, x + width, top + BUTTON), names[index], true, false,
                        () -> {
                            stage.focus(row);
                            insert.accept(placeholder);
                        });
                x += width + 3;
            }

            List<String> note = UiText.wrap(metrics, fixedNote, right - left, NOTE_LINES);
            int noteTop = area.bottom - 3 - note.size() * UiControls.LINE;
            UiRect frame = new UiRect(left, top + BUTTON + 4, right, noteTop - 3);
            stage.place(row, frame);
            stage.field(row, frame);
            UiControls.lines(stage, note, left, noteTop, theme.textMuted);
        }
    }
}
