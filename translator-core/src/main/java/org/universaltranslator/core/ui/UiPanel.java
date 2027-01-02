package org.universaltranslator.core.ui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/**
 * The self-drawn settings panel: sidebar, scrolling rows, drop-down lists and footer buttons.
 *
 * <p>Drawing records the clickable areas as it goes and a click is matched against the areas of the
 * last frame. What the player sees is therefore what the player can hit; there is no second set of
 * coordinates that could disagree with the first. The class knows nothing about Minecraft, so all of
 * it runs in the core self-test. Everything here belongs to the render thread.
 */
public final class UiPanel {
    private static final int PADDING = 8;
    private static final int GLYPH_HEIGHT = 8;
    private static final int LINE_HEIGHT = 10;
    private static final int CONTROL_HEIGHT = 14;
    private static final int TOGGLE_WIDTH = 22;
    private static final int TOGGLE_HEIGHT = 10;
    private static final int STEP_BUTTON = 14;
    private static final int STEP_VALUE = 24;
    private static final int SCROLLBAR = 3;
    private static final int BUTTON_HEIGHT = 16;
    private static final int LIST_ROW = 13;
    private static final int LIST_MAX_ROWS = 14;
    private static final int OUTSIDE = -10_000;
    private static final long SLIDE_NANOS = 140_000_000L;

    private static final int PANEL_RADIUS = 6;
    private static final int RADIUS = 4;
    /** Width of a footer button that only shows its icon. */
    private static final int ICON_BUTTON = 20;
    private static final int ICON_TEXT_LEFT = 17;
    /** Room the footer message must keep before the appearance buttons may show their captions. */
    private static final int MESSAGE_ROOM = 110;
    /** Anchor of the accent list; no row uses this id. */
    private static final String ACCENT_ANCHOR = "#accent";
    /** Between the id of a row and the number of its button in {@link #focusedRow}, while that is focused. */
    private static final String BUTTON = "#button";
    private static final int DIALOG_WIDTH = 236;
    private static final int DIALOG_PADDING = 12;
    private static final int DIALOG_LOGO = 26;
    private static final int DIALOG_BUTTON = 18;
    private static final int DIALOG_BUTTON_MINIMUM = 58;
    private static final int COLUMN_GAP = 4;
    /** Narrower than this, a label and its control get a line to themselves. */
    private static final int COLUMN_MINIMUM = 120;

    private enum Zone { NONE, TABS, ROW, THEME, ACCENT, CANCEL, PRIMARY }

    private interface ClickHandler {
        void click(double x, double y);
    }

    /** Follows the pointer from the press, which is its first call, until the button is released. */
    interface Drag {
        void to(double x, double y);

        void end();
    }

    private static final class Hit {
        private final UiRect area;
        private final ClickHandler handler;

        private Hit(UiRect area, ClickHandler handler) {
            this.area = area;
            this.handler = handler;
        }
    }

    /** What a page layout or a custom control may use while it draws one frame. */
    final class Stage {
        final UiCanvas canvas;
        final UiMetrics metrics = UiPanel.this.metrics;
        final UiTheme theme = UiPanel.this.theme;
        final int screenWidth;
        final int screenHeight;
        private final int mouseX;
        private final int mouseY;

        private Stage(UiCanvas canvas, int screenWidth, int screenHeight, int mouseX, int mouseY) {
            this.canvas = canvas;
            this.screenWidth = Math.max(1, screenWidth);
            this.screenHeight = Math.max(1, screenHeight);
            this.mouseX = mouseX;
            this.mouseY = mouseY;
        }

        UiRow row(String id) {
            for (UiRow row : pages.get(pageIndex).rows.get()) {
                if (row.id.equals(id)) {
                    return row;
                }
            }
            throw new IllegalArgumentException("No such row: " + id);
        }

        boolean focused(String id) {
            return zone == Zone.ROW && id.equals(focusedRow);
        }

        /** Whether the keyboard is on the button of {@code row} with that number. */
        boolean buttonFocused(UiRow row, int number) {
            return focused(row.id + BUTTON + number);
        }

        /** Whether the row has others beside it, which the panel then has left a margin around. */
        boolean inGrid(UiRow row) {
            return columns(row) > 1;
        }

        boolean over(UiRect area) {
            return area.contains(mouseX, mouseY);
        }

        /** Time of this frame in milliseconds, for drawings that move. */
        long clock() {
            return now / 1_000_000L;
        }

        /** Remembers where a row is, so that a list opened from the keyboard hangs from it. */
        void place(UiRow row, UiRect area) {
            rowBounds.put(row.id, area);
        }

        void plainRow(UiRow row, UiRect area) {
            place(row, area);
            drawRow(canvas, row, area, over(area), mouseX, mouseY);
        }

        /** A switch without the line of a row around it: the label ends where the knob begins. */
        void smallToggle(final UiRow row, UiRect area) {
            place(row, area);
            if (focused(row.id)) {
                UiControls.ring(this, area, RADIUS, theme.panel);
            }
            int left = area.right - 4 - TOGGLE_WIDTH;
            String label = UiText.ellipsize(metrics, row.label, left - 6 - area.left - 4);
            canvas.text(label, left - 6 - metrics.width(label), area.top + (area.height() - GLYPH_HEIGHT) / 2,
                    over(area) ? theme.text : theme.textMuted);
            drawToggle(canvas, row, left, area.top + (area.height() - TOGGLE_HEIGHT) / 2, true);
            hit(area, (x, y) -> activate(row));
        }

        void click(UiRect area, Runnable action) {
            hit(area, (x, y) -> action.run());
        }

        void follow(UiRect area, Drag started) {
            hit(area, (x, y) -> startDrag(started, x, y));
        }

        /** A text field, and its button if it has one, across the whole of {@code area}. */
        void fieldLine(UiRow row, UiRect area) {
            place(row, area);
            drawFieldLine(canvas, row, area.left, area.right, area.top);
        }

        /** The frame of a text row, into which the platform puts its text box. */
        void field(UiRow row, UiRect frame) {
            field(row, frame, 0);
        }

        /** @param reserved width at the right end that the text box leaves to something else */
        void field(UiRow row, UiRect frame, int reserved) {
            drawFrame(canvas, row, frame, reserved);
        }

        /** Gives the keyboard to a row, for a button that acts on it. */
        void focus(UiRow row) {
            focusRow(row.id);
        }
    }

    /** An open drop-down; it is modal until something is chosen or it is dismissed. */
    private static final class OpenList {
        private String anchorRow;
        private String[] options;
        /** One colour sample per option, or null for a plain list. */
        private int[] samples;
        private IntConsumer choose;
        private int selected;
        private int cursor;
        private int first;
        private int shown = 1;
        /** Set until the first frame has scrolled the selected entry into view. */
        private boolean reveal = true;
    }

    private final UiMetrics metrics;
    private final String title;
    private final List<UiPage> pages;
    private final String cancelLabel;
    private final Runnable cancel;
    private final String primaryLabel;
    private final Runnable primary;

    private final List<Hit> hits = new ArrayList<Hit>();
    private final List<Hit> listHits = new ArrayList<Hit>();
    private final Map<String, UiRect> rowBounds = new HashMap<String, UiRect>();
    private final Map<String, UiRect> fieldBounds = new HashMap<String, UiRect>();
    private final Map<String, Long> toggledAt = new HashMap<String, Long>();
    /** First line on show, for every sub-page of every page. */
    private final Map<String, Integer> scroll = new HashMap<String, Integer>();
    /** The content without the header of the page. */
    private UiRect body;
    private int pageIndex;
    private int previousPage;
    private long pageChangedAt;
    private Zone zone = Zone.NONE;
    private String focusedRow = "";
    private OpenList list;
    private Drag drag;
    private UiPanelLayout layout;
    /** The frame being drawn. */
    private Stage stage;
    /** True while the page draws its own arrangement, which never scrolls. */
    private boolean arranged;
    private BooleanSupplier animated = () -> true;
    private Supplier<UiAppearance> appearance = () -> UiAppearance.DEFAULT;
    /** Null while the screen only follows the appearance and does not offer to change it. */
    private Consumer<UiAppearance> changeAppearance;
    private String darkLabel = "";
    private String lightLabel = "";
    private String accentLabel = "";
    private String[] accentNames = new String[0];
    /** False on a footer too narrow for the two buttons, which then are no keyboard stops either. */
    private boolean appearanceShown;
    private UiTheme theme = UiAppearance.DEFAULT.theme();
    private String status = "";
    private UiTone statusTone = UiTone.MUTED;
    private String message = "";
    private UiTone messageTone = UiTone.MUTED;
    private long now;

    /**
     * @param primaryLabel caption of the accented button, or null for a screen that only goes back
     */
    public UiPanel(UiMetrics metrics, String title, List<UiPage> pages, String cancelLabel,
            Runnable cancel, String primaryLabel, Runnable primary) {
        if (pages.isEmpty()) {
            throw new IllegalArgumentException("A panel needs at least one page");
        }
        this.metrics = metrics;
        this.title = title;
        this.pages = new ArrayList<UiPage>(pages);
        this.cancelLabel = cancelLabel;
        this.cancel = cancel;
        this.primaryLabel = primaryLabel;
        this.primary = primary;
    }

    public UiPanel animatedWhen(BooleanSupplier condition) {
        animated = condition;
        return this;
    }

    /** Where the colours come from; asked on every frame, so a change shows at once. */
    public UiPanel themedBy(Supplier<UiAppearance> source) {
        appearance = source;
        return this;
    }

    /**
     * Adds the light/dark switch and the accent list to the left end of the footer.
     *
     * @param accents names in the order of {@link UiAccent}
     */
    public UiPanel appearanceControls(Consumer<UiAppearance> change, String dark, String light,
            String accent, String[] accents) {
        if (accents.length != UiAccent.values().length) {
            throw new IllegalArgumentException("Every accent needs a name");
        }
        changeAppearance = change;
        darkLabel = dark;
        lightLabel = light;
        accentLabel = accent;
        accentNames = accents.clone();
        return this;
    }

    /** Running state shown at the right end of the header. */
    public void setStatus(String text, UiTone tone) {
        status = text == null ? "" : text;
        statusTone = tone;
    }

    /** Result of the last action, or what is still unsaved, shown beside the footer buttons. */
    public void setMessage(String text, UiTone tone) {
        message = text == null ? "" : text;
        messageTone = tone;
    }

    public String activePage() {
        return pages.get(pageIndex).id;
    }

    // ------------------------------------------------------------------ drawing

    /** Draws everything except an open list, which has to go above the platform's text boxes. */
    public void draw(UiCanvas canvas, int screenWidth, int screenHeight, int mouseX, int mouseY,
            long nowNanos) {
        now = nowNanos;
        theme = appearance.get().theme();
        hits.clear();
        rowBounds.clear();
        fieldBounds.clear();
        // Nothing under a modal list, or beside a drag in progress, may light up as if it could be
        // clicked.
        boolean blocked = listOpen() || drag != null;
        int hoverX = blocked ? OUTSIDE : mouseX;
        int hoverY = blocked ? OUTSIDE : mouseY;

        UiPage page = pages.get(pageIndex);
        List<UiRow> rows = visibleRows();
        boolean noted = hasNote(page, rows);
        layout = UiPanelLayout.calculate(screenWidth, screenHeight, wantedSidebarWidth(),
                noted && (page.layout == null || page.layout.needsNote(UiPanelLayout.calculate(
                        screenWidth, screenHeight, wantedSidebarWidth(), false).content.height())));
        arranged = page.layout != null && page.layout.fits(layout.content.width(), layout.content.height());
        if (!arranged && page.layout != null) {
            layout = UiPanelLayout.calculate(screenWidth, screenHeight, wantedSidebarWidth(), noted);
        }
        canvas.fill(0, 0, screenWidth, screenHeight, theme.backdrop);
        UiRect panel = layout.panel;
        canvas.roundFill(panel.left - 1, panel.top - 1, panel.right + 1, panel.bottom + 1,
                PANEL_RADIUS + 1, theme.border);
        canvas.roundFill(panel.left, panel.top, panel.right, panel.bottom, PANEL_RADIUS, theme.chrome);
        // Header, sidebar and footer keep the chrome colour, so only square corners are painted here.
        canvas.fill(layout.content.left, layout.headerBottom, panel.right, layout.footerTop, theme.panel);
        drawHeader(canvas);
        if (layout.sidebar.width() > 0) {
            drawSidebar(canvas, hoverX, hoverY);
        }
        stage = new Stage(canvas, screenWidth, screenHeight, hoverX, hoverY);
        UiRow hovered = null;
        UiRect content = layout.content;
        int headerHeight = page.header == null ? 0 : page.header.height(content.width(), content.height());
        body = new UiRect(content.left, content.top + headerHeight, content.right, content.bottom);
        if (arranged) {
            page.layout.draw(stage, content);
            hovered = rowAt(rows, hoverX, hoverY);
        } else {
            if (headerHeight > 0) {
                page.header.draw(stage, new UiRect(content.left, content.top, content.right, body.top));
            }
            hovered = drawRows(canvas, lines(rows), hoverX, hoverY);
        }
        drawNote(canvas, page, hovered);
        drawFooter(canvas, hoverX, hoverY);
    }

    /** The row a page layout has placed under the pointer, or null. */
    private UiRow rowAt(List<UiRow> rows, int x, int y) {
        for (UiRow row : rows) {
            UiRect area = rowBounds.get(row.id);
            if (area != null && area.contains(x, y)) {
                return row;
            }
        }
        return null;
    }

    private void drawHeader(UiCanvas canvas) {
        UiRect panel = layout.panel;
        canvas.fill(panel.left, layout.headerBottom - 1, panel.right, layout.headerBottom, theme.border);
        int textY = panel.top + (UiPanelLayout.HEADER_HEIGHT - GLYPH_HEIGHT) / 2;
        int inner = panel.width() - PADDING * 2;
        String shownTitle = UiText.ellipsize(metrics, title, inner);
        canvas.text(shownTitle, panel.left + PADDING, textY, theme.accent);
        int room = inner - metrics.width(shownTitle) - 16;
        String shownStatus = UiText.ellipsize(metrics, status, room);
        if (!shownStatus.isEmpty()) {
            canvas.text(shownStatus, panel.right - PADDING - metrics.width(shownStatus), textY, theme.tone(statusTone));
        }
    }

    private int wantedSidebarWidth() {
        if (pages.size() < 2) {
            return 0;
        }
        int widest = 0;
        for (UiPage page : pages) {
            widest = Math.max(widest, metrics.width(page.title));
        }
        return Math.max(64, widest + 26);
    }

    private int tabHeight() {
        return Math.max(LINE_HEIGHT, Math.min(20, (layout.sidebar.height() - 4) / pages.size()));
    }

    private void drawSidebar(UiCanvas canvas, int mouseX, int mouseY) {
        UiRect bar = layout.sidebar;
        canvas.fill(bar.right - 1, bar.top, bar.right, bar.bottom, theme.border);
        int height = tabHeight();
        for (int index = 0; index < pages.size(); index++) {
            final int target = index;
            int top = bar.top + 4 + index * height;
            UiRect tab = new UiRect(bar.left, top, bar.right - 1, top + height);
            boolean active = index == pageIndex;
            boolean hovered = tab.contains(mouseX, mouseY);
            UiRect pill = new UiRect(tab.left + 4, tab.top + 1, tab.right - 4, tab.bottom - 1);
            boolean ringed = active && zone == Zone.TABS;
            if (ringed) {
                canvas.roundFill(pill.left - 1, pill.top - 1, pill.right + 1, pill.bottom + 1,
                        RADIUS + 1, theme.text);
            }
            if (active || hovered) {
                canvas.roundFill(pill.left, pill.top, pill.right, pill.bottom, RADIUS,
                        active ? theme.tabActive : theme.rowHover);
            }
            canvas.text(UiText.ellipsize(metrics, pages.get(index).title, tab.width() - 18),
                    tab.left + 12, tab.top + (height - GLYPH_HEIGHT) / 2,
                    active || hovered ? theme.text : theme.textMuted);
            hit(tab, (x, y) -> {
                zone = Zone.NONE;
                selectPage(target);
            });
        }
        // The marker glides to the new tab; at rest it always sits exactly on the active one.
        float slide = slide(pageChangedAt);
        int from = bar.top + 4 + previousPage * height;
        int to = bar.top + 4 + pageIndex * height;
        int markerTop = from + Math.round((to - from) * slide);
        int markerInset = Math.min(5, height / 3);
        canvas.roundFill(bar.left + 6, markerTop + markerInset, bar.left + 8,
                markerTop + height - markerInset, 1, theme.accent);
    }

    /** Groups the scrolling rows into lines; most of them have a line to themselves. */
    private List<List<UiRow>> lines(List<UiRow> rows) {
        boolean headed = body.top > layout.content.top;
        List<List<UiRow>> lines = new ArrayList<List<UiRow>>();
        for (UiRow row : rows) {
            if (headed && row.pinned) {
                continue;
            }
            List<UiRow> last = lines.isEmpty() ? null : lines.get(lines.size() - 1);
            int columns = columns(row);
            if (last != null && columns > 1 && columns(last.get(0)) == columns && last.size() < columns) {
                last.add(row);
            } else {
                List<UiRow> line = new ArrayList<UiRow>(columns);
                line.add(row);
                lines.add(line);
            }
        }
        return lines;
    }

    /** A label and its control do not share a line with others where that leaves them no room. */
    private int columns(UiRow row) {
        int minimum = row.block == null ? COLUMN_MINIMUM : row.block.minimumWidth();
        return body.width() / row.columns < minimum ? 1 : row.columns;
    }

    /** @return the row under the pointer, or null */
    private UiRow drawRows(UiCanvas canvas, List<List<UiRow>> lines, int mouseX, int mouseY) {
        int maximum = maxScroll(lines);
        int first = clamp(scrolled(), 0, maximum);
        scrollTo(first);
        int right = body.right - (maximum > 0 ? SCROLLBAR + 1 : 0);
        int y = body.top;
        UiRow hovered = null;
        for (int index = first; index < lines.size(); index++) {
            List<UiRow> line = lines.get(index);
            int height = rowHeight(line.get(0));
            if (y + height > body.bottom) {
                // Whole rows only: the oldest clients have no clipping, and a half-drawn control
                // would be clickable outside the area it is shown in.
                break;
            }
            int columns = columns(line.get(0));
            for (int column = 0; column < line.size(); column++) {
                UiRow row = line.get(column);
                UiRect area = new UiRect(body.left, y, right, y + height);
                if (columns > 1) {
                    int span = area.width() - PADDING * 2 + COLUMN_GAP;
                    area = new UiRect(area.left + PADDING + column * span / columns, y,
                            area.left + PADDING + (column + 1) * span / columns - COLUMN_GAP, y + height);
                }
                rowBounds.put(row.id, area);
                boolean over = area.contains(mouseX, mouseY);
                if (over) {
                    hovered = row;
                }
                if (row.block != null) {
                    row.block.draw(stage, row, area);
                } else {
                    drawRow(canvas, row, area, over, mouseX, mouseY);
                }
            }
            y += height;
        }
        if (maximum > 0) {
            drawScrollbar(canvas, maximum);
        }
        return hovered;
    }

    private void drawScrollbar(UiCanvas canvas, final int maximum) {
        final UiRect track = new UiRect(body.right - SCROLLBAR, body.top, body.right, body.bottom);
        canvas.fill(track.left, track.top, track.right, track.bottom, theme.rowLine);
        final int thumb = Math.max(12, track.height() * 2 / (maximum + 3));
        final int travel = Math.max(1, track.height() - thumb);
        int top = track.top + travel * scrolled() / maximum;
        canvas.fill(track.left, top, track.right, top + thumb, theme.textDisabled);
        // Wider than it looks: three pixels are hard to hit.
        hit(new UiRect(track.left - 2, track.top, track.right, track.bottom), (x, y) -> startDrag(new Drag() {
            @Override
            public void to(double dragX, double dragY) {
                scrollTo(clamp((int) Math.round(
                        (dragY - track.top - thumb / 2.0D) * maximum / travel), 0, maximum));
            }

            @Override
            public void end() {
            }
        }, x, y));
    }

    private void drawRow(UiCanvas canvas, UiRow row, UiRect area, boolean hovered, int mouseX, int mouseY) {
        boolean enabled = row.enabled.getAsBoolean();
        if (row.kind == UiRow.Kind.INFO) {
            int y = area.top + 3;
            for (String line : infoLines(row)) {
                canvas.text(line, area.left + PADDING, y, theme.textMuted);
                y += LINE_HEIGHT;
            }
            return;
        }
        boolean ringed = zone == Zone.ROW && row.id.equals(focusedRow) && row.kind != UiRow.Kind.TEXT;
        boolean lit = hovered && enabled;
        if (ringed) {
            canvas.roundFill(area.left + 2, area.top, area.right - 2, area.bottom - 1, RADIUS + 1, theme.text);
        }
        if (ringed || lit) {
            canvas.roundFill(area.left + 3, area.top + 1, area.right - 3, area.bottom - 2, RADIUS,
                    lit ? theme.rowHover : theme.panel);
        }
        canvas.fill(area.left, area.bottom - 1, area.right, area.bottom, theme.rowLine);

        int controlLeft = drawControl(canvas, row, area, enabled, hovered, mouseX, mouseY);
        canvas.text(UiText.ellipsize(metrics, row.label, controlLeft - PADDING - area.left - PADDING),
                area.left + PADDING, area.top + (area.height() - GLYPH_HEIGHT) / 2,
                enabled ? theme.text : theme.textDisabled);
    }

    /** Draws the control and registers its click areas. @return the control's left edge */
    private int drawControl(UiCanvas canvas, final UiRow row, UiRect area, boolean enabled,
            boolean hovered, int mouseX, int mouseY) {
        int right = area.right - PADDING;
        int inner = right - area.left - PADDING;
        int controlTop = area.top + (area.height() - CONTROL_HEIGHT) / 2;
        switch (row.kind) {
            case TOGGLE: {
                int left = right - TOGGLE_WIDTH;
                int top = area.top + (area.height() - TOGGLE_HEIGHT) / 2;
                drawToggle(canvas, row, left, top, enabled);
                if (enabled) {
                    hit(area, (x, y) -> activate(row));
                }
                return left;
            }
            case CHOICE:
                return usesSegments(row, inner)
                        ? drawSegments(canvas, row, right, controlTop, enabled, mouseX, mouseY)
                        : drawDropDown(canvas, row, area, right, controlTop, inner, enabled, hovered);
            case STEPPER:
                return drawStepper(canvas, row, right, controlTop, enabled, mouseX, mouseY);
            case ACTION: {
                int chevron = right - 4;
                int color = enabled ? (hovered ? theme.accentHover : theme.accent) : theme.textDisabled;
                int middle = area.top + area.height() / 2;
                for (int step = 0; step < 3; step++) {
                    canvas.fill(chevron + step, middle - 3 + step, chevron + step + 1, middle - 2 + step, color);
                    canvas.fill(chevron + step, middle + 1 - step, chevron + step + 1, middle + 2 - step, color);
                }
                if (enabled) {
                    hit(area, (x, y) -> activate(row));
                }
                String value = UiText.ellipsize(metrics, row.value.get(), inner * 3 / 5);
                int left = chevron - 6 - metrics.width(value);
                if (!value.isEmpty()) {
                    canvas.text(value, left, area.top + (area.height() - GLYPH_HEIGHT) / 2,
                            enabled ? theme.textMuted : theme.textDisabled);
                }
                return left;
            }
            case TEXT:
                return drawField(canvas, row, right, controlTop, inner);
            case CUSTOM: {
                int left = right - row.custom.width();
                int top = area.top + (area.height() - row.custom.height()) / 2;
                row.custom.draw(stage, new UiRect(left, top, right, top + row.custom.height()), enabled);
                return left;
            }
            default:
                return right;
        }
    }

    private void drawToggle(UiCanvas canvas, UiRow row, int left, int top, boolean enabled) {
        boolean on = row.checked.getAsBoolean();
        int track = !enabled ? theme.disabledFill : on ? theme.accent : theme.trackOff;
        canvas.roundFill(left, top, left + TOGGLE_WIDTH, top + TOGGLE_HEIGHT, TOGGLE_HEIGHT / 2, track);
        int knob = TOGGLE_HEIGHT - 4;
        int travel = TOGGLE_WIDTH - 4 - knob;
        Long since = toggledAt.get(row.id);
        float moved = since == null ? 1.0F : slide(since);
        int offset = Math.round(travel * (on ? moved : 1.0F - moved));
        int color = !enabled ? theme.textDisabled : on ? theme.onAccent : theme.knobOff;
        canvas.roundFill(left + 2 + offset, top + 2, left + 2 + offset + knob, top + 2 + knob, knob / 2, color);
    }

    /** Few and short options are laid out side by side; anything else opens as a list. */
    private boolean usesSegments(UiRow row, int inner) {
        int selected = row.number.getAsInt();
        if (selected < 0 || selected >= row.options.length || row.options.length > LIST_MAX_ROWS) {
            return false;
        }
        return segmentsWidth(row) + PADDING + metrics.width(row.label) <= inner;
    }

    private int segmentsWidth(UiRow row) {
        int total = 0;
        for (String option : row.options) {
            total += metrics.width(option) + 10;
        }
        return total;
    }

    private int drawSegments(UiCanvas canvas, final UiRow row, int right, int top, boolean enabled,
            int mouseX, int mouseY) {
        int left = right - segmentsWidth(row);
        int selected = row.number.getAsInt();
        int x = left;
        canvas.roundFill(left, top, right, top + CONTROL_HEIGHT, RADIUS,
                enabled ? theme.control : theme.disabledFill);
        for (int index = 0; index < row.options.length; index++) {
            final int option = index;
            int width = metrics.width(row.options[index]) + 10;
            UiRect segment = new UiRect(x, top, x + width, top + CONTROL_HEIGHT);
            boolean chosen = index == selected;
            boolean over = enabled && segment.contains(mouseX, mouseY);
            if (chosen || over) {
                canvas.roundFill(segment.left, segment.top, segment.right, segment.bottom, RADIUS,
                        !enabled ? theme.trackOff : chosen ? theme.accent : theme.controlHover);
            }
            canvas.text(row.options[index], x + 5, top + 3, !enabled ? (chosen ? theme.textMuted : theme.textDisabled)
                    : chosen ? theme.onAccent : over ? theme.text : theme.textMuted);
            if (enabled) {
                hit(segment, (clickX, clickY) -> row.change.accept(option));
            }
            x += width;
        }
        return left;
    }

    private int drawDropDown(UiCanvas canvas, final UiRow row, UiRect area, int right, int top, int inner,
            boolean enabled, boolean hovered) {
        String caption = UiText.ellipsize(metrics, row.spokenValue(), inner * 3 / 5 - 20);
        int left = right - Math.max(48, metrics.width(caption) + 20);
        canvas.roundFill(left, top, right, top + CONTROL_HEIGHT, RADIUS, !enabled ? theme.disabledFill
                : hovered ? theme.controlHover : theme.control);
        int color = enabled ? theme.text : theme.textDisabled;
        canvas.text(caption, left + 5, top + 3, color);
        for (int step = 0; step < 3; step++) {
            canvas.fill(right - 10 + step, top + 6 + step, right - 5 - step, top + 7 + step, color);
        }
        if (enabled) {
            hit(area, (x, y) -> activate(row));
        }
        return left;
    }

    private int drawStepper(UiCanvas canvas, final UiRow row, int right, int top, boolean enabled,
            int mouseX, int mouseY) {
        int left = right - STEP_BUTTON * 2 - STEP_VALUE;
        final int current = row.number.getAsInt();
        String value = Integer.toString(current);
        canvas.text(value, left + STEP_BUTTON + (STEP_VALUE - metrics.width(value)) / 2, top + 3,
                enabled ? theme.text : theme.textDisabled);
        drawStepButton(canvas, row, new UiRect(left, top, left + STEP_BUTTON, top + CONTROL_HEIGHT),
                -1, enabled && current > row.minimum, mouseX, mouseY);
        drawStepButton(canvas, row, new UiRect(right - STEP_BUTTON, top, right, top + CONTROL_HEIGHT),
                1, enabled && current < row.maximum, mouseX, mouseY);
        return left;
    }

    private void drawStepButton(UiCanvas canvas, final UiRow row, UiRect area, final int delta,
            boolean enabled, int mouseX, int mouseY) {
        canvas.roundFill(area.left, area.top, area.right, area.bottom, RADIUS, !enabled ? theme.disabledFill
                : area.contains(mouseX, mouseY) ? theme.controlHover : theme.control);
        int color = enabled ? theme.text : theme.textDisabled;
        canvas.fill(area.left + 4, area.top + 6, area.right - 5, area.top + 7, color);
        if (delta > 0) {
            canvas.fill(area.left + 6, area.top + 4, area.left + 7, area.top + 9, color);
        }
        if (enabled) {
            hit(area, (x, y) -> step(row, delta));
        }
    }

    private int drawField(UiCanvas canvas, final UiRow row, int right, int top, int inner) {
        int left = right - Math.max(60, inner * 11 / 20);
        drawFieldLine(canvas, row, left, right, top);
        return left;
    }

    private void drawFieldLine(UiCanvas canvas, UiRow row, int left, int right, int top) {
        int buttons = UiControls.buttons(stage, row, right, top, CONTROL_HEIGHT, (right - left) / 2 - 4, false);
        int end = buttons == right ? right : buttons - 4;
        drawFrame(canvas, row, new UiRect(left, top, end, top + CONTROL_HEIGHT), 0);
    }

    private void drawFrame(UiCanvas canvas, final UiRow row, UiRect frame, int reserved) {
        boolean focused = row.id.equals(focusedField());
        canvas.roundFill(frame.left - 1, frame.top - 1, frame.right + 1, frame.bottom + 1, RADIUS + 1,
                focused ? theme.accent : row.missing.getAsBoolean() ? theme.warning : theme.border);
        canvas.roundFill(frame.left, frame.top, frame.right, frame.bottom, RADIUS, theme.control);
        // An area keeps its own distance from its edge, so it gets the whole frame.
        UiRect inside = row.multiline ? frame
                : new UiRect(frame.left + 4, frame.top + 3, frame.right - 4 - reserved, frame.bottom - 2);
        fieldBounds.put(row.id, inside);
        String current = row.value.get();
        if (!focused && (current == null || current.isEmpty())) {
            int inset = row.multiline ? 4 : 0;
            int lines = row.multiline ? Math.max(1, (inside.height() - 6) / LINE_HEIGHT) : 1;
            UiControls.lines(stage, UiText.wrap(metrics, row.placeholderText(), inside.width() - inset * 2, lines),
                    inside.left + inset, inside.top + inset, theme.textDisabled);
        }
        hit(frame, (x, y) -> focusRow(row.id));
    }

    private void drawNote(UiCanvas canvas, UiPage page, UiRow hovered) {
        UiRect note = layout.note;
        if (note.height() <= 0) {
            return;
        }
        String text = page.noteText();
        if (!page.pinnedNote) {
            UiRow explained = hovered != null && !hovered.hint.isEmpty() ? hovered : focusedRowModel();
            if (explained != null && !explained.hint.isEmpty()) {
                text = explained.hint;
            }
        }
        canvas.fill(note.left, note.top, note.right, note.top + 1, theme.border);
        List<String> lines = UiText.wrap(metrics, text, note.width() - PADDING * 2, 2);
        drawLines(canvas, lines, note.left + PADDING, note.top + 1, note.height() - 1,
                page.pinnedNote ? theme.warning : theme.textMuted);
    }

    private void drawFooter(UiCanvas canvas, int mouseX, int mouseY) {
        UiRect panel = layout.panel;
        canvas.fill(panel.left, layout.footerTop, panel.right, layout.footerTop + 1, theme.border);
        int right = panel.right - PADDING;
        if (primaryLabel != null) {
            right = drawButton(canvas, primaryLabel, right, true, zone == Zone.PRIMARY, primary, mouseX, mouseY) - 6;
        }
        right = drawButton(canvas, cancelLabel, right, false, zone == Zone.CANCEL, cancel, mouseX, mouseY) - 8;
        int left = drawAppearance(canvas, panel.left + PADDING, right, mouseX, mouseY);
        List<String> lines = UiText.wrap(metrics, message, right - left, 2);
        drawLines(canvas, lines, left, layout.footerTop + 1,
                UiPanelLayout.FOOTER_HEIGHT - 1, theme.tone(messageTone));
    }

    /** Draws the light/dark switch and the accent button. @return where the message may start */
    private int drawAppearance(UiCanvas canvas, int left, int right, int mouseX, int mouseY) {
        final UiAppearance current = appearance.get();
        String modeLabel = current.light() ? lightLabel : darkLabel;
        int captions = metrics.width(modeLabel) + metrics.width(accentLabel)
                + (ICON_TEXT_LEFT + 6) * 2 + 4;
        boolean captioned = captions + 8 + MESSAGE_ROOM <= right - left;
        appearanceShown = changeAppearance != null && (captioned || ICON_BUTTON * 2 + 4 <= right - left);
        if (!appearanceShown) {
            return left;
        }
        UiRect mode = drawIconButton(canvas, left, captioned ? modeLabel : "", zone == Zone.THEME,
                this::toggleTheme, mouseX, mouseY);
        UiShapes.icon(canvas, current.light() ? UiShapes.SUN : UiShapes.MOON, mode.left + 6, mode.top + 5,
                theme.text);
        UiRect accent = drawIconButton(canvas, mode.right + 4, captioned ? accentLabel : "",
                zone == Zone.ACCENT, this::openAccentList, mouseX, mouseY);
        canvas.roundFill(accent.left + 6, accent.top + 4, accent.left + 14, accent.top + 12, 4, theme.accent);
        rowBounds.put(ACCENT_ANCHOR, accent);
        return accent.right + 8;
    }

    private UiRect drawIconButton(UiCanvas canvas, int left, String caption, boolean focused,
            final Runnable action, int mouseX, int mouseY) {
        int width = caption.isEmpty() ? ICON_BUTTON : ICON_TEXT_LEFT + metrics.width(caption) + 6;
        int top = layout.footerTop + (UiPanelLayout.FOOTER_HEIGHT - BUTTON_HEIGHT) / 2 + 1;
        UiRect area = new UiRect(left, top, left + width, top + BUTTON_HEIGHT);
        drawButtonShape(canvas, area, focused,
                area.contains(mouseX, mouseY) ? theme.controlHover : theme.control);
        canvas.text(caption, area.left + ICON_TEXT_LEFT, area.top + 4, theme.text);
        hit(area, (x, y) -> action.run());
        return area;
    }

    private void drawButtonShape(UiCanvas canvas, UiRect area, boolean focused, int fill) {
        if (focused) {
            canvas.roundFill(area.left - 2, area.top - 2, area.right + 2, area.bottom + 2, RADIUS + 2, theme.text);
            canvas.roundFill(area.left - 1, area.top - 1, area.right + 1, area.bottom + 1, RADIUS + 1, theme.chrome);
        }
        canvas.roundFill(area.left, area.top, area.right, area.bottom, RADIUS, fill);
    }

    private void toggleTheme() {
        UiAppearance current = appearance.get();
        changeAppearance.accept(current.withLight(!current.light()));
    }

    private void openAccentList() {
        final UiAccent[] accents = UiAccent.values();
        UiAppearance current = appearance.get();
        openList(ACCENT_ANCHOR, accentNames, current.accent().ordinal(),
                index -> changeAppearance.accept(appearance.get().withAccent(accents[index])));
        list.samples = new int[accents.length];
        for (int index = 0; index < accents.length; index++) {
            list.samples[index] = accents[index].color(current.light());
        }
    }

    /** @return the button's left edge */
    private int drawButton(UiCanvas canvas, String label, int right, boolean accented, boolean focused,
            final Runnable action, int mouseX, int mouseY) {
        // Two buttons share the footer on a narrow screen, so neither may take more than its half.
        int width = Math.min(Math.max(44, metrics.width(label) + 16), layout.panel.width() / 2 - PADDING);
        int top = layout.footerTop + (UiPanelLayout.FOOTER_HEIGHT - BUTTON_HEIGHT) / 2 + 1;
        UiRect area = new UiRect(right - width, top, right, top + BUTTON_HEIGHT);
        boolean hovered = area.contains(mouseX, mouseY);
        drawButtonShape(canvas, area, focused, accented
                ? (hovered ? theme.accentHover : theme.accent)
                : (hovered ? theme.controlHover : theme.control));
        String shown = UiText.ellipsize(metrics, label, width - 6);
        canvas.text(shown, area.left + (width - metrics.width(shown)) / 2, top + 4,
                accented ? theme.onAccent : theme.text);
        hit(area, (x, y) -> action.run());
        return area.left;
    }

    private static void drawLines(UiCanvas canvas, List<String> lines, int left, int top, int height, int color) {
        int y = top + (height - (lines.size() * LINE_HEIGHT - 2)) / 2;
        for (String line : lines) {
            canvas.text(line, left, y, color);
            y += LINE_HEIGHT;
        }
    }

    /** The question of the page on show, or null. */
    private UiDialog dialog() {
        return pages.get(pageIndex).dialog.get();
    }

    private void drawDialog(UiCanvas canvas, final UiDialog dialog, int mouseX, int mouseY) {
        UiRect panel = layout.panel;
        // Everything behind it steps back, the game around the panel included.
        canvas.fill(0, 0, stage.screenWidth, stage.screenHeight, theme.backdrop);
        int width = Math.min(DIALOG_WIDTH, panel.width() - 16);
        int inner = width - DIALOG_PADDING * 2;
        int indent = dialog.logo == null ? 0 : DIALOG_LOGO + 10;
        int room = inner - indent;
        List<String> heading = UiText.wrap(metrics, dialog.title, room, 2);
        List<String> lines = UiText.wrap(metrics, dialog.text, room, 4);
        int texts = (heading.size() + lines.size()) * LINE_HEIGHT + 3;
        int option = dialog.option == null ? 0 : UiPanelLayout.ROW_HEIGHT + 8;
        int height = DIALOG_PADDING * 2 + Math.max(dialog.logo == null ? 0 : DIALOG_LOGO, texts) + option + 10
                + DIALOG_BUTTON;
        int left = panel.left + (panel.width() - width) / 2;
        int top = panel.top + (panel.height() - height) / 2;
        UiRect frame = new UiRect(left, top, left + width, top + height);
        canvas.roundFill(frame.left - 1, frame.top - 1, frame.right + 1, frame.bottom + 1, PANEL_RADIUS + 1,
                theme.border);
        canvas.roundFill(frame.left, frame.top, frame.right, frame.bottom, PANEL_RADIUS, theme.panel);

        Stage above = new Stage(canvas, stage.screenWidth, stage.screenHeight, mouseX, mouseY);
        int contentLeft = left + DIALOG_PADDING;
        int contentTop = top + DIALOG_PADDING;
        if (dialog.logo != null) {
            UiControls.logo(above, dialog.logo, contentLeft, contentTop, DIALOG_LOGO);
        }
        int textLeft = contentLeft + indent;
        UiControls.lines(above, heading, textLeft, contentTop, theme.text);
        UiControls.lines(above, lines, textLeft, contentTop + heading.size() * LINE_HEIGHT + 3, theme.textMuted);

        int focus = dialogFocus(dialog);
        if (option > 0) {
            int optionTop = contentTop + texts + 5;
            drawDialogOption(canvas, dialog.option, new UiRect(contentLeft, optionTop, contentLeft + inner,
                    optionTop + UiPanelLayout.ROW_HEIGHT), focus == UiDialog.OPTION, mouseX, mouseY);
        }

        // Both of one width, so that neither looks like the obvious answer by its size.
        String confirmLabel = dialog.confirmLabel.get();
        int button = Math.min((inner - 6) / 2, Math.max(DIALOG_BUTTON_MINIMUM, 16
                + Math.max(metrics.width(dialog.cancelLabel), metrics.width(confirmLabel))));
        int buttonTop = frame.bottom - DIALOG_PADDING - DIALOG_BUTTON;
        int right = frame.right - DIALOG_PADDING;
        UiRect confirm = new UiRect(right - button, buttonTop, right, buttonTop + DIALOG_BUTTON);
        UiRect cancelArea = new UiRect(confirm.left - 6 - button, buttonTop, confirm.left - 6,
                buttonTop + DIALOG_BUTTON);
        drawDialogButton(canvas, cancelArea, dialog.cancelLabel, focus == UiDialog.CANCEL,
                cancelArea.contains(mouseX, mouseY) ? theme.controlHover : theme.control, theme.text);
        drawDialogButton(canvas, confirm, confirmLabel, focus == UiDialog.CONFIRM,
                confirm.contains(mouseX, mouseY) ? theme.errorHover : theme.error, theme.onAccent);
        // Pressing beside the buttons does nothing; a slip must not count as an answer.
        listHits.add(new Hit(cancelArea, (x, y) -> answer(dialog, false)));
        listHits.add(new Hit(confirm, (x, y) -> answer(dialog, true)));
    }

    private void drawDialogOption(UiCanvas canvas, final UiRow row, UiRect area, boolean focused, int mouseX,
            int mouseY) {
        if (focused) {
            canvas.roundFill(area.left - 1, area.top - 1, area.right + 1, area.bottom + 1, RADIUS + 1, theme.text);
        }
        canvas.roundFill(area.left, area.top, area.right, area.bottom, RADIUS,
                area.contains(mouseX, mouseY) ? theme.controlHover : theme.control);
        int left = area.right - 6 - TOGGLE_WIDTH;
        canvas.text(UiText.ellipsize(metrics, row.label, left - 6 - area.left - 7), area.left + 7,
                area.top + (area.height() - GLYPH_HEIGHT) / 2, theme.text);
        drawToggle(canvas, row, left, area.top + (area.height() - TOGGLE_HEIGHT) / 2, true);
        listHits.add(new Hit(area, (x, y) -> activate(row)));
    }

    private void drawDialogButton(UiCanvas canvas, UiRect area, String caption, boolean focused, int fill,
            int color) {
        if (focused) {
            canvas.roundFill(area.left - 2, area.top - 2, area.right + 2, area.bottom + 2, RADIUS + 2, theme.text);
            canvas.roundFill(area.left - 1, area.top - 1, area.right + 1, area.bottom + 1, RADIUS + 1, theme.panel);
        }
        canvas.roundFill(area.left, area.top, area.right, area.bottom, RADIUS, fill);
        String shown = UiText.ellipsize(metrics, caption, area.width() - 6);
        canvas.text(shown, area.left + (area.width() - metrics.width(shown) + 1) / 2,
                area.top + (area.height() - GLYPH_HEIGHT) / 2, color);
    }

    /** Opened from the keyboard, a question starts on the button that deletes nothing. */
    private int dialogFocus(UiDialog dialog) {
        return dialog.focus == UiDialog.NOTHING && zone != Zone.NONE ? UiDialog.CANCEL : dialog.focus;
    }

    private void answer(UiDialog dialog, boolean confirmed) {
        listHits.clear();
        pages.get(pageIndex).back.getAsBoolean();
        if (confirmed) {
            dialog.confirm.run();
        }
    }

    private void dialogKey(UiDialog dialog, UiKey key) {
        int focus = dialogFocus(dialog);
        if (focus == UiDialog.NOTHING) {
            dialog.focus = UiDialog.CANCEL;
        } else if (key == UiKey.ACTIVATE && focus == UiDialog.OPTION) {
            activate(dialog.option);
        } else if (key == UiKey.ACTIVATE) {
            answer(dialog, focus == UiDialog.CONFIRM);
        } else {
            // From top to bottom: the switch, if there is one, then the two buttons.
            int stops = dialog.option == null ? 2 : 3;
            boolean back = key == UiKey.PREVIOUS || key == UiKey.UP || key == UiKey.LEFT;
            dialog.focus = (focus - 1 + (back ? stops - 1 : 1)) % stops + 1;
        }
    }

    /** Draws the open list or question, if any; call it after the platform has drawn its text boxes. */
    public void drawOverlay(UiCanvas canvas, int mouseX, int mouseY) {
        listHits.clear();
        UiDialog question = layout == null ? null : dialog();
        if (question != null) {
            drawDialog(canvas, question, mouseX, mouseY);
            return;
        }
        if (list == null || layout == null) {
            return;
        }
        final OpenList open = list;
        UiRect panel = layout.panel;
        UiRect anchor = rowBounds.get(open.anchorRow);
        if (anchor == null) {
            // The row scrolled away or the screen shrank; the list still has to be dismissable.
            anchor = new UiRect(layout.content.left, layout.content.top, layout.content.right, layout.content.top);
        }
        int room = panel.height() - 8;
        open.shown = Math.max(1, Math.min(Math.min(open.options.length, LIST_MAX_ROWS), (room - 2) / LIST_ROW));
        int maximum = open.options.length - open.shown;
        if (open.reveal) {
            open.first = open.cursor - open.shown / 2;
            open.reveal = false;
        }
        open.first = clamp(open.first, 0, maximum);

        int widest = 0;
        for (String option : open.options) {
            widest = Math.max(widest, metrics.width(option));
        }
        int textLeft = open.samples == null ? 8 : 20;
        int width = Math.min(Math.max(80, widest + textLeft + 12 + (maximum > 0 ? SCROLLBAR + 1 : 0)), panel.width() - 16);
        int height = open.shown * LIST_ROW + 2;
        int right = anchor.right - PADDING;
        int left = Math.max(panel.left + 4, right - width);
        int top;
        if (anchor.bottom + height <= panel.bottom - 4) {
            top = anchor.bottom;
        } else if (anchor.top - height >= panel.top + 4) {
            top = anchor.top - height;
        } else {
            top = Math.max(panel.top + 4, panel.bottom - 4 - height);
        }
        UiRect frame = new UiRect(left, top, left + width, top + height);
        canvas.roundFill(frame.left - 1, frame.top - 1, frame.right + 1, frame.bottom + 1, RADIUS + 1,
                theme.accent);
        canvas.roundFill(frame.left, frame.top, frame.right, frame.bottom, RADIUS, theme.chrome);

        int rowRight = frame.right - (maximum > 0 ? SCROLLBAR + 1 : 0);
        for (int index = open.first; index < open.first + open.shown; index++) {
            final int option = index;
            int y = frame.top + 1 + (index - open.first) * LIST_ROW;
            UiRect area = new UiRect(frame.left, y, rowRight, y + LIST_ROW);
            boolean over = drag == null && area.contains(mouseX, mouseY);
            if (over || index == open.cursor) {
                canvas.roundFill(area.left + 1, area.top, area.right - 1, area.bottom, RADIUS - 1,
                        over ? theme.controlHover : theme.control);
            }
            if (index == open.selected) {
                canvas.roundFill(area.left + 3, area.top + 3, area.left + 5, area.bottom - 3, 1, theme.accent);
            }
            if (open.samples != null) {
                canvas.roundFill(area.left + 8, y + 3, area.left + 16, y + 11, 4, open.samples[index]);
            }
            canvas.text(UiText.ellipsize(metrics, open.options[index], area.width() - textLeft - 6),
                    area.left + textLeft, y + 3, index == open.selected ? theme.accent : theme.text);
            listHits.add(new Hit(area, (x, clickY) -> chooseFromList(option)));
        }
        if (maximum > 0) {
            drawListScrollbar(canvas, open, frame, maximum);
        }
    }

    private void drawListScrollbar(UiCanvas canvas, final OpenList open, final UiRect frame, final int maximum) {
        UiRect track = new UiRect(frame.right - SCROLLBAR, frame.top, frame.right, frame.bottom);
        final int thumb = Math.max(12, track.height() * open.shown / open.options.length);
        final int travel = Math.max(1, track.height() - thumb);
        int top = track.top + travel * open.first / maximum;
        canvas.fill(track.left, track.top, track.right, track.bottom, theme.rowLine);
        canvas.fill(track.left, top, track.right, top + thumb, theme.textDisabled);
        listHits.add(new Hit(new UiRect(track.left - 1, track.top, track.right, track.bottom),
                (x, y) -> startDrag(new Drag() {
                    @Override
                    public void to(double dragX, double dragY) {
                        open.first = clamp((int) Math.round(
                                (dragY - frame.top - thumb / 2.0D) * maximum / travel), 0, maximum);
                    }

                    @Override
                    public void end() {
                    }
                }, x, y)));
    }

    // ------------------------------------------------------------------ pointer input

    /** Handles a left click. @return true when it landed on a control */
    public boolean click(double x, double y) {
        if (listOpen()) {
            Hit hit = find(listHits, x, y);
            if (hit == null && dialog() != null) {
                return false;
            }
            if (hit == null) {
                // Dismissing the list uses up the click; whatever lies underneath must not react.
                closeList();
                return false;
            }
            hit.handler.click(x, y);
            return true;
        }
        Hit hit = find(hits, x, y);
        zone = Zone.NONE;
        focusedRow = "";
        if (hit == null) {
            return false;
        }
        // The action may have moved the controls, so the old areas are void until the next frame.
        hits.clear();
        hit.handler.click(x, y);
        return true;
    }

    public boolean drag(double x, double y) {
        if (drag == null) {
            return false;
        }
        drag.to(x, y);
        return true;
    }

    public boolean release() {
        if (drag == null) {
            return false;
        }
        Drag finished = drag;
        drag = null;
        finished.end();
        return true;
    }

    /** @param amount positive when the wheel turns away from the player, which scrolls up */
    public boolean wheel(double amount) {
        if (amount == 0.0D || body == null) {
            return false;
        }
        if (dialog() != null) {
            return true;
        }
        int delta = amount > 0.0D ? -1 : 1;
        if (list != null) {
            list.first = clamp(list.first + delta * 2, 0, Math.max(0, list.options.length - list.shown));
            return true;
        }
        if (arranged) {
            pages.get(pageIndex).layout.scroll(delta);
            return true;
        }
        scrollTo(clamp(scrolled() + delta, 0, maxScroll(lines(visibleRows()))));
        return true;
    }

    private void startDrag(Drag started, double x, double y) {
        drag = started;
        started.to(x, y);
    }

    private void hit(UiRect area, ClickHandler handler) {
        hits.add(new Hit(area, handler));
    }

    /** The control drawn last is on top, so it is asked first. */
    private static Hit find(List<Hit> candidates, double x, double y) {
        for (int index = candidates.size() - 1; index >= 0; index--) {
            if (candidates.get(index).area.contains(x, y)) {
                return candidates.get(index);
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ keyboard input

    /** @return true when the panel used the key; a focused text box gets everything else */
    public boolean key(UiKey key) {
        if (key == UiKey.ENTER) {
            if (focusedField() != null && focusedRowModel().submit != null) {
                focusedRowModel().submit.run();
                return true;
            }
            return key(UiKey.ACTIVATE);
        }
        UiDialog question = dialog();
        if (question != null) {
            dialogKey(question, key);
            return true;
        }
        if (list != null) {
            listKey(key);
            return true;
        }
        if (focusedField() != null
                && (key == UiKey.LEFT || key == UiKey.RIGHT || key == UiKey.ACTIVATE
                || focusedRowModel().multiline && (key == UiKey.UP || key == UiKey.DOWN))) {
            return false;
        }
        switch (key) {
            case UP:
            case DOWN:
                if (zone == Zone.TABS) {
                    int count = pages.size();
                    selectPage((pageIndex + (key == UiKey.DOWN ? 1 : count - 1)) % count);
                } else {
                    moveFocus(key == UiKey.DOWN ? 1 : -1);
                }
                return true;
            case NEXT:
                moveFocus(1);
                return true;
            case PREVIOUS:
                moveFocus(-1);
                return true;
            case LEFT:
            case RIGHT:
                if (zone == Zone.TABS) {
                    if (key == UiKey.RIGHT) {
                        moveFocus(1);
                    }
                    return true;
                }
                UiRow pressed = focusedButtonRow();
                if (pressed != null && pressed.kind == UiRow.Kind.ACTION) {
                    moveFocus(key == UiKey.RIGHT ? 1 : -1);
                    return true;
                }
                UiRow adjusted = focusedRowModel();
                if (adjusted == null) {
                    return false;
                }
                if (adjusted.kind == UiRow.Kind.ACTION && columns(adjusted) > 1) {
                    moveFocus(key == UiKey.RIGHT ? 1 : -1);
                    return true;
                }
                adjust(adjusted, key == UiKey.RIGHT ? 1 : -1);
                return true;
            case ACTIVATE:
                return activateFocus();
            default:
                return false;
        }
    }

    private boolean activateFocus() {
        if (zone == Zone.PRIMARY) {
            primary.run();
            return true;
        }
        if (zone == Zone.THEME) {
            toggleTheme();
            return true;
        }
        if (zone == Zone.ACCENT) {
            openAccentList();
            return true;
        }
        if (zone == Zone.CANCEL) {
            cancel.run();
            return true;
        }
        UiRow beside = focusedButtonRow();
        if (beside != null) {
            focusedButton(beside).action.run();
            return true;
        }
        UiRow row = focusedRowModel();
        if (row == null) {
            return zone == Zone.TABS;
        }
        activate(row);
        return true;
    }

    private void listKey(UiKey key) {
        int last = list.options.length - 1;
        if (key == UiKey.ACTIVATE) {
            if (list.cursor >= 0) {
                chooseFromList(list.cursor);
            }
        } else if (key == UiKey.UP || key == UiKey.PREVIOUS) {
            list.cursor = list.cursor <= 0 ? last : list.cursor - 1;
        } else if (key == UiKey.DOWN || key == UiKey.NEXT) {
            list.cursor = list.cursor >= last ? 0 : list.cursor + 1;
        }
        if (list != null) {
            if (list.cursor < list.first) {
                list.first = Math.max(0, list.cursor);
            } else if (list.cursor >= list.first + list.shown) {
                list.first = list.cursor - list.shown + 1;
            }
        }
    }

    /** Walks the stops in reading order: sidebar, usable rows, appearance, Cancel, Save. */
    private void moveFocus(int direction) {
        List<UiRow> rows = visibleRows();
        List<Zone> zones = new ArrayList<Zone>();
        List<String> ids = new ArrayList<String>();
        if (pages.size() > 1) {
            zones.add(Zone.TABS);
            ids.add("");
        }
        for (UiRow row : rows) {
            if (row.focusable()) {
                zones.add(Zone.ROW);
                ids.add(row.id);
                for (int number = 0; number < row.buttons.size(); number++) {
                    if (row.buttons.get(number).shown.getAsBoolean()) {
                        zones.add(Zone.ROW);
                        ids.add(row.id + BUTTON + number);
                    }
                }
            }
        }
        if (appearanceShown) {
            zones.add(Zone.THEME);
            ids.add("");
            zones.add(Zone.ACCENT);
            ids.add("");
        }
        zones.add(Zone.CANCEL);
        ids.add("");
        if (primaryLabel != null) {
            zones.add(Zone.PRIMARY);
            ids.add("");
        }
        int current = -1;
        for (int index = 0; index < zones.size(); index++) {
            if (zones.get(index) == zone && (zone != Zone.ROW || ids.get(index).equals(focusedRow))) {
                current = index;
                break;
            }
        }
        int next;
        if (current >= 0) {
            next = (current + direction + zones.size()) % zones.size();
        } else if (zone == Zone.ROW && direction > 0 && zones.contains(Zone.ROW)) {
            // The focused row belonged to a sub-page that was left; start at the top of the new one.
            next = zones.indexOf(Zone.ROW);
        } else {
            next = direction > 0 ? 0 : zones.size() - 1;
        }
        zone = zones.get(next);
        focusedRow = ids.get(next);
        if (zone == Zone.ROW) {
            int button = focusedRow.lastIndexOf(BUTTON);
            reveal(button < 0 ? focusedRow : focusedRow.substring(0, button));
        }
    }

    private void reveal(String id) {
        if (body == null || arranged) {
            return;
        }
        List<List<UiRow>> lines = lines(visibleRows());
        int target = -1;
        for (int index = 0; index < lines.size(); index++) {
            for (UiRow row : lines.get(index)) {
                if (row.id.equals(id)) {
                    target = index;
                }
            }
        }
        if (target < 0) {
            // Drawn by the header, which never scrolls away.
            return;
        }
        if (target < scrolled()) {
            scrollTo(target);
            return;
        }
        int used = 0;
        for (int index = target; index >= scrolled(); index--) {
            used += rowHeight(lines.get(index).get(0));
            if (used > body.height()) {
                scrollTo(Math.min(target, index + 1));
                return;
            }
        }
    }

    private String scrollKey() {
        UiPage page = pages.get(pageIndex);
        return page.id + '/' + page.view.get();
    }

    private int scrolled() {
        Integer first = scroll.get(scrollKey());
        return first == null ? 0 : first.intValue();
    }

    private void scrollTo(int first) {
        scroll.put(scrollKey(), Integer.valueOf(first));
    }

    private void adjust(UiRow row, int direction) {
        if (!row.enabled.getAsBoolean()) {
            return;
        }
        if (row.kind == UiRow.Kind.TOGGLE) {
            // Right means on and left means off, like the knob; pressing it again changes nothing.
            if (row.checked.getAsBoolean() != (direction > 0)) {
                activate(row);
            }
        } else if (row.kind == UiRow.Kind.STEPPER) {
            step(row, direction);
        } else if (row.kind == UiRow.Kind.CHOICE) {
            int count = row.options.length;
            int selected = row.number.getAsInt();
            row.change.accept(selected < 0 ? 0 : (selected + direction + count) % count);
        }
    }

    private void step(UiRow row, int delta) {
        row.change.accept(clamp(row.number.getAsInt() + delta, row.minimum, row.maximum));
    }

    private void activate(final UiRow row) {
        if (!row.enabled.getAsBoolean()) {
            return;
        }
        if (row.kind == UiRow.Kind.TOGGLE) {
            toggledAt.put(row.id, Long.valueOf(now));
            row.action.run();
        } else if (row.kind == UiRow.Kind.ACTION) {
            row.action.run();
        } else if (row.kind == UiRow.Kind.CHOICE) {
            openList(row.id, row.options, row.number.getAsInt(), row.change);
        }
    }

    // ------------------------------------------------------------------ state

    /** Opens a list hanging from {@code anchorRow}; {@code selected} may be -1. */
    public void openList(String anchorRow, String[] options, int selected, IntConsumer choose) {
        if (options.length == 0) {
            return;
        }
        release();
        OpenList opened = new OpenList();
        opened.anchorRow = anchorRow;
        opened.options = options.clone();
        opened.selected = selected;
        opened.cursor = clamp(selected, 0, options.length - 1);
        opened.choose = choose;
        list = opened;
    }

    /** Whether a list or a question is above the page, which then takes no input. */
    public boolean listOpen() {
        return list != null || dialog() != null;
    }

    /** @return true when a list was open, so ESC closes that instead of the screen */
    public boolean closeList() {
        if (list == null) {
            return false;
        }
        list = null;
        listHits.clear();
        return true;
    }

    /** Takes one step back: closes an open list, or else returns from a sub-page. */
    public boolean dismiss() {
        return closeList() || pages.get(pageIndex).back.getAsBoolean();
    }

    private void chooseFromList(int option) {
        IntConsumer choose = list.choose;
        closeList();
        choose.accept(option);
    }

    private void selectPage(int index) {
        // Also when the page is on show already: its tab leads back from a sub-page.
        pages.get(pageIndex).back.getAsBoolean();
        if (index == pageIndex) {
            return;
        }
        previousPage = pageIndex;
        pageIndex = index;
        arranged = false;
        pageChangedAt = now;
    }

    private void focusRow(String id) {
        zone = Zone.ROW;
        focusedRow = id;
    }

    /** Id of the text row that owns the keyboard, or null when none does. */
    public String focusedField() {
        if (listOpen()) {
            return null;
        }
        UiRow row = focusedRowModel();
        return row != null && row.kind == UiRow.Kind.TEXT ? row.id : null;
    }

    /** Where the platform's text box belongs, or null while its row is not on screen. */
    public UiRect fieldBounds(String id) {
        return fieldBounds.get(id);
    }

    /** What a screen reader should say about the current keyboard position; empty without one. */
    public String narration() {
        UiDialog question = dialog();
        if (question != null) {
            int focus = dialogFocus(question);
            return question.title + " " + question.text + " " + (focus == UiDialog.OPTION
                    ? question.option.label + ": " + question.option.spokenValue()
                    : focus == UiDialog.CONFIRM ? question.confirmLabel.get() : question.cancelLabel);
        }
        if (list != null) {
            return list.cursor >= 0 ? list.options[list.cursor] : "";
        }
        switch (zone) {
            case TABS:
                return pages.get(pageIndex).title;
            case THEME:
                return appearance.get().light() ? lightLabel : darkLabel;
            case ACCENT:
                return accentLabel + ": " + accentNames[appearance.get().accent().ordinal()];
            case CANCEL:
                return cancelLabel;
            case PRIMARY:
                return primaryLabel;
            case ROW:
                UiRow beside = focusedButtonRow();
                if (beside != null) {
                    return beside.label + ": " + focusedButton(beside).caption.get();
                }
                UiRow row = focusedRowModel();
                if (row == null) {
                    return "";
                }
                String value = row.spokenValue();
                return value.isEmpty() ? row.label : row.label + ": " + value;
            default:
                return "";
        }
    }

    private UiRow focusedRowModel() {
        if (zone != Zone.ROW) {
            return null;
        }
        for (UiRow row : visibleRows()) {
            if (row.id.equals(focusedRow)) {
                return row;
            }
        }
        return null;
    }

    /** The row whose button has the keyboard, or null. */
    private UiRow focusedButtonRow() {
        if (zone != Zone.ROW || !focusedRow.contains(BUTTON)) {
            return null;
        }
        for (UiRow row : visibleRows()) {
            if (focusedButton(row) != null) {
                return row;
            }
        }
        return null;
    }

    /** The button of {@code row} that has the keyboard, or null. */
    private UiRow.Button focusedButton(UiRow row) {
        for (int number = 0; number < row.buttons.size(); number++) {
            UiRow.Button button = row.buttons.get(number);
            if (focusedRow.equals(row.id + BUTTON + number) && button.shown.getAsBoolean()) {
                return button;
            }
        }
        return null;
    }

    private List<UiRow> visibleRows() {
        List<UiRow> visible = new ArrayList<UiRow>();
        for (UiRow row : pages.get(pageIndex).rows.get()) {
            if (row.visible.getAsBoolean()) {
                visible.add(row);
            }
        }
        return visible;
    }

    private static boolean hasNote(UiPage page, List<UiRow> rows) {
        if (!page.noteText().isEmpty()) {
            return true;
        }
        if (page.header != null) {
            // Says what it has to say itself, and needs the height for its rows.
            return false;
        }
        for (UiRow row : rows) {
            if (!row.hint.isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private int rowHeight(UiRow row) {
        if (row.block != null) {
            return row.block.height(body.height());
        }
        if (row.kind == UiRow.Kind.INFO) {
            return Math.max(1, infoLines(row).size()) * LINE_HEIGHT + 4;
        }
        if (row.kind == UiRow.Kind.CUSTOM) {
            return row.custom.height() + 8;
        }
        return UiPanelLayout.ROW_HEIGHT;
    }

    private List<String> infoLines(UiRow row) {
        if (layout == null) {
            return Collections.emptyList();
        }
        return UiText.wrap(metrics, row.value.get(), layout.content.width() - PADDING * 2 - SCROLLBAR - 1, 2);
    }

    /** First line that has to be on top for the last one to be completely visible. */
    private int maxScroll(List<List<UiRow>> lines) {
        if (arranged) {
            return 0;
        }
        int used = 0;
        for (int index = lines.size() - 1; index >= 0; index--) {
            used += rowHeight(lines.get(index).get(0));
            if (used > body.height()) {
                return Math.min(lines.size() - 1, index + 1);
            }
        }
        return 0;
    }

    private float slide(long since) {
        if (!animated.getAsBoolean() || now - since >= SLIDE_NANOS || now < since) {
            return 1.0F;
        }
        float linear = (now - since) / (float) SLIDE_NANOS;
        return linear * linear * (3.0F - 2.0F * linear);
    }

    private static int clamp(int value, int minimum, int maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }
}
