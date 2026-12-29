package org.universaltranslator.core.ui;

import java.util.List;

/** Drawing shared by the pages that are more than a list of rows. */
final class UiControls {
    static final int GLYPH_HEIGHT = 8;
    static final int LINE = 10;
    /** From the top of a caption to the top of what it describes. */
    static final int CAPTION = 12;
    static final int RADIUS = 4;
    private static final int KNOB = 8;
    static final int SLIDER = CAPTION + KNOB;
    private static final int BUTTON_GAP = 4;
    private static final int SEGMENT_GAP = 3;
    private static final int SWATCH = 12;

    private UiControls() {
    }

    /** Caption of a group, with the focus ring around the whole group when the keyboard is on it. */
    static void group(UiPanel.Stage stage, UiRow row, String caption, UiRect area, int captionWidth) {
        group(stage, row, caption, area, captionWidth, 3);
    }

    /** @param reach how far above and below the group the focus ring may go without touching others */
    static void group(UiPanel.Stage stage, UiRow row, String caption, UiRect area, int captionWidth, int reach) {
        stage.place(row, area);
        if (stage.focused(row.id)) {
            ring(stage, new UiRect(area.left - 3, area.top - reach, area.right + 3, area.bottom + reach), RADIUS,
                    stage.theme.panel);
        }
        stage.canvas.text(UiText.ellipsize(stage.metrics, caption, captionWidth), area.left, area.top,
                row.enabled.getAsBoolean() ? stage.theme.textMuted : stage.theme.textDisabled);
    }

    /** Outlines {@code area}, whose inside becomes {@code fill}. */
    static void ring(UiPanel.Stage stage, UiRect area, int radius, int fill) {
        stage.canvas.roundFill(area.left - 1, area.top - 1, area.right + 1, area.bottom + 1, radius + 1,
                stage.theme.text);
        stage.canvas.roundFill(area.left, area.top, area.right, area.bottom, radius, fill);
    }

    /** A caption and its value above a track; works on a stepper and on a choice with ordered options. */
    static void slider(UiPanel.Stage stage, UiRow row, String caption, UiRect area) {
        slider(stage, row, caption, area, 3);
    }

    static void slider(UiPanel.Stage stage, final UiRow row, String caption, UiRect area, int reach) {
        boolean choice = row.kind == UiRow.Kind.CHOICE;
        final int minimum = choice ? 0 : row.minimum;
        final int maximum = choice ? row.options.length - 1 : row.maximum;
        // A hand-edited value may be none of the options; its number is shown all the same.
        int current = Math.max(minimum, row.number.getAsInt());
        String value = choice ? row.value.get() : Integer.toString(current);
        int valueWidth = stage.metrics.width(value);
        group(stage, row, caption, area, area.width() - valueWidth - 6, reach);
        boolean enabled = row.enabled.getAsBoolean();
        UiTheme theme = stage.theme;
        stage.canvas.text(value, area.right - valueWidth, area.top, enabled ? theme.text : theme.textDisabled);

        final int left = area.left;
        final int travel = Math.max(1, area.width() - KNOB);
        final int range = maximum - minimum;
        int top = area.top + CAPTION;
        int knob = left + (current - minimum) * travel / range;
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
                    row.change.accept((int) Math.max(minimum, Math.min(maximum, minimum + step)));
                }

                @Override
                public void end() {
                }
            });
        }
    }

    /** A round colour sample in the middle of {@code area}, ringed when it is the chosen one. */
    static void swatch(UiPanel.Stage stage, UiRect area, int argb, boolean chosen, boolean enabled) {
        UiTheme theme = stage.theme;
        int x = area.left + area.width() / 2;
        int y = area.top + area.height() / 2;
        if (chosen || enabled && stage.over(area)) {
            circle(stage.canvas, x, y, SWATCH + 4, !chosen ? theme.border : enabled ? theme.text : theme.textDisabled);
            circle(stage.canvas, x, y, SWATCH + 2, theme.panel);
        }
        // White would vanish on the light theme without an edge.
        circle(stage.canvas, x, y, SWATCH, theme.trackOff);
        circle(stage.canvas, x, y, SWATCH - 2, enabled ? argb : theme.disabledFill);
    }

    private static void circle(UiCanvas canvas, int centerX, int centerY, int size, int argb) {
        int left = centerX - size / 2;
        int top = centerY - size / 2;
        canvas.roundFill(left, top, left + size, top + size, size / 2, argb);
    }

    /** Background of a card; the chosen one is outlined in the accent colour. */
    static void card(UiPanel.Stage stage, UiRect area, boolean chosen, boolean over, boolean enabled) {
        UiTheme theme = stage.theme;
        int fill = !enabled ? theme.disabledFill : chosen ? theme.tabActive
                : over ? theme.controlHover : theme.control;
        if (chosen) {
            stage.canvas.roundFill(area.left, area.top, area.right, area.bottom, RADIUS,
                    enabled ? theme.accent : theme.trackOff);
            stage.canvas.roundFill(area.left + 1, area.top + 1, area.right - 1, area.bottom - 1, RADIUS - 1, fill);
        } else {
            stage.canvas.roundFill(area.left, area.top, area.right, area.bottom, RADIUS, fill);
        }
    }

    /** The logo of a service on a white tile, which every logo was made to be readable on. */
    static void logo(UiPanel.Stage stage, String name, int left, int top, int size) {
        int inset = Math.max(1, size / 8);
        stage.canvas.roundFill(left, top, left + size, top + size, size / 5, 0xFFFFFFFF);
        stage.canvas.logo(name, left + inset, top + inset, size - inset * 2);
    }

    static int cardText(UiTheme theme, boolean chosen, boolean over, boolean enabled) {
        return !enabled ? theme.textDisabled : chosen || over ? theme.text : theme.textMuted;
    }

    /** Width a button needs for its caption, but never more than {@code limit}. */
    static int buttonWidth(UiMetrics metrics, String caption, int limit) {
        return Math.min(limit, metrics.width(caption) + 12);
    }

    /**
     * Draws the buttons of a row in their order, the last one ending at {@code right}.
     *
     * @param room   what all of them together may take up
     * @param onCard whether they lie on a card, whose colour is that of a button elsewhere
     * @return the left edge of the first one, or {@code right} while none is shown
     */
    static int buttons(UiPanel.Stage stage, UiRow row, int right, int top, int height, int room, boolean onCard) {
        int shown = 0;
        for (UiRow.Button button : row.buttons) {
            shown += button.shown.getAsBoolean() ? 1 : 0;
        }
        if (shown == 0) {
            return right;
        }
        int limit = (room - (shown - 1) * BUTTON_GAP) / shown;
        int left = right;
        for (int index = row.buttons.size() - 1; index >= 0; index--) {
            UiRow.Button button = row.buttons.get(index);
            if (!button.shown.getAsBoolean()) {
                continue;
            }
            String caption = button.caption.get();
            int end = left == right ? right : left - BUTTON_GAP;
            left = end - buttonWidth(stage.metrics, caption, limit);
            UiRect area = new UiRect(left, top, end, top + height);
            boolean focused = stage.buttonFocused(row, index);
            if (onCard) {
                cardButton(stage, area, caption, focused, button.action);
            } else {
                button(stage, area, caption, true, focused, button.action);
            }
        }
        return left;
    }

    /** The options of a choice as tabs, the chosen one underlined. */
    static void tabs(UiPanel.Stage stage, final UiRow row, UiRect area) {
        UiTheme theme = stage.theme;
        int limit = area.width() / row.options.length;
        int left = area.left;
        stage.place(row, area);
        stage.canvas.fill(area.left, area.bottom - 1, area.right, area.bottom, theme.border);
        for (int index = 0; index < row.options.length; index++) {
            final int option = index;
            int width = Math.min(limit, stage.metrics.width(row.options[index]) + 18);
            UiRect tab = new UiRect(left, area.top, left + width, area.bottom);
            boolean chosen = index == row.number.getAsInt();
            boolean over = stage.over(tab);
            UiRect shape = new UiRect(tab.left + 1, tab.top + 1, tab.right - 1, tab.bottom - 3);
            if (chosen && stage.focused(row.id)) {
                ring(stage, shape, RADIUS, theme.panel);
            } else if (over && !chosen) {
                stage.canvas.roundFill(shape.left, shape.top, shape.right, shape.bottom, RADIUS,
                        theme.rowHover);
            }
            if (chosen) {
                stage.canvas.fill(tab.left + 4, tab.bottom - 2, tab.right - 4, tab.bottom, theme.accent);
            }
            String name = UiText.ellipsize(stage.metrics, row.options[index], width - 6);
            stage.canvas.text(name, tab.left + (width - stage.metrics.width(name) + 1) / 2, tab.top + 3,
                    chosen || over ? theme.text : theme.textMuted);
            stage.click(tab, () -> row.change.accept(option));
            left += width;
        }
    }

    /** The options of a choice side by side across all of {@code area}, longer names in wider cards. */
    static void segments(UiPanel.Stage stage, final UiRow row, UiRect area) {
        boolean enabled = row.enabled.getAsBoolean();
        int count = row.options.length;
        int names = 0;
        for (String option : row.options) {
            names += stage.metrics.width(option);
        }
        int room = area.width() - SEGMENT_GAP * (count - 1);
        boolean wide = room - names >= count * 6;
        int before = 0;
        for (int index = 0; index < count; index++) {
            final int option = index;
            int left = area.left + index * SEGMENT_GAP + (wide ? before + (room - names) * index / count
                    : room * index / count);
            before += stage.metrics.width(row.options[index]);
            int right = area.left + index * SEGMENT_GAP + (wide ? before + (room - names) * (index + 1) / count
                    : room * (index + 1) / count);
            UiRect card = new UiRect(left, area.top, right, area.bottom);
            boolean chosen = index == row.number.getAsInt();
            boolean over = enabled && stage.over(card);
            card(stage, card, chosen, over, enabled);
            String name = UiText.ellipsize(stage.metrics, row.options[index], card.width() - 4);
            stage.canvas.text(name, left + (card.width() - stage.metrics.width(name) + 1) / 2,
                    card.top + (card.height() - GLYPH_HEIGHT) / 2, cardText(stage.theme, chosen, over, enabled));
            if (enabled) {
                stage.click(card, () -> row.change.accept(option));
            }
        }
    }

    /** A button that stands out from the card it is on. */
    static void cardButton(UiPanel.Stage stage, UiRect area, String caption, boolean focused,
            Runnable action) {
        UiTheme theme = stage.theme;
        stage.canvas.roundFill(area.left - 1, area.top - 1, area.right + 1, area.bottom + 1, RADIUS + 1,
                focused ? theme.text : theme.border);
        stage.canvas.roundFill(area.left, area.top, area.right, area.bottom, RADIUS,
                stage.over(area) ? theme.rowHover : theme.panel);
        String shown = UiText.ellipsize(stage.metrics, caption, area.width() - 4);
        stage.canvas.text(shown, area.left + (area.width() - stage.metrics.width(shown) + 1) / 2,
                area.top + (area.height() - GLYPH_HEIGHT) / 2, theme.text);
        stage.click(area, action);
    }

    static void button(UiPanel.Stage stage, UiRect area, String caption, boolean enabled, boolean focused,
            Runnable action) {
        UiTheme theme = stage.theme;
        button(stage, area, caption, enabled, focused, stage.over(area) ? theme.controlHover : theme.control,
                theme.text, action);
    }

    /** @param fill and {@code color} count only while it is enabled */
    static void button(UiPanel.Stage stage, UiRect area, String caption, boolean enabled, boolean focused,
            int fill, int color, Runnable action) {
        UiTheme theme = stage.theme;
        if (focused) {
            ring(stage, new UiRect(area.left - 1, area.top - 1, area.right + 1, area.bottom + 1), RADIUS + 1,
                    theme.panel);
        }
        stage.canvas.roundFill(area.left, area.top, area.right, area.bottom, RADIUS,
                enabled ? fill : theme.disabledFill);
        String shown = UiText.ellipsize(stage.metrics, caption, area.width() - 4);
        stage.canvas.text(shown, area.left + (area.width() - stage.metrics.width(shown) + 1) / 2,
                area.top + (area.height() - GLYPH_HEIGHT) / 2, enabled ? color : theme.textDisabled);
        if (enabled) {
            stage.click(area, action);
        }
    }

    static void lines(UiPanel.Stage stage, List<String> lines, int left, int top, int color) {
        int y = top;
        for (String line : lines) {
            stage.canvas.text(line, left, y, color);
            y += LINE;
        }
    }
}
