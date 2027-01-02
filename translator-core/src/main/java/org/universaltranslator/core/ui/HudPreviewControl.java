package org.universaltranslator.core.ui;

import org.universaltranslator.core.HudIndicatorColor;
import org.universaltranslator.core.HudIndicatorContent;
import org.universaltranslator.core.HudIndicatorCorner;
import org.universaltranslator.core.HudIndicatorVisibility;
import org.universaltranslator.core.HudStatus;
import org.universaltranslator.core.SettingsDraft;

import java.util.function.Supplier;

/**
 * The game screen with the translation status on it, reduced to choose the place and once more in
 * its real size.
 *
 * <p>Both show one drawing in the coordinates of the player's own window, in which
 * {@link HudCapsule} draws the status like in the game, so neither can promise a place or a size the
 * game would not give it.
 */
final class HudPreviewControl implements UiCustomControl {
    static final String CORNER_ROW = "hud-corner";
    /** What the player can have the preview show. */
    static final HudStatus.State[] STATES = {HudStatus.State.IDLE, HudStatus.State.WORKING,
            HudStatus.State.DONE, HudStatus.State.FAILED, HudStatus.State.OFF};

    /** Size among plain rows; the graphical page layout passes a larger area. */
    private static final int WIDTH = 80;
    private static final int HEIGHT = 45;
    private static final int RADIUS = 4;
    private static final int CHAT_WIDTH = 320;
    private static final int CHAT_LINE = 9;
    /** From the bottom of the screen to the bottom of the chat. */
    private static final int CHAT_BOTTOM = 40;
    private static final int CHAT_BACKGROUND = 0x80000000;
    private static final int LABEL_BACKGROUND = 0xB010161D;
    private static final int WHITE = 0xFFFFFFFF;

    static final class Phrases {
        String on;
        String working;
        String done;
        String failed;
        String off;
        /** Said of the larger picture. */
        String actual;
        /** The key that has to be held, or empty while it has no name. */
        Supplier<String> holding;
        String quiet;
        String hidden;
    }

    private final SettingsDraft draft;
    private final Phrases phrases;
    private HudStatus.State state = HudStatus.State.WORKING;

    HudPreviewControl(SettingsDraft draft, Phrases phrases) {
        this.draft = draft;
        this.phrases = phrases;
    }

    @Override
    public int width() {
        return WIDTH;
    }

    @Override
    public int height() {
        return HEIGHT;
    }

    int state() {
        return SettingsPages.indexOf(STATES, state);
    }

    void show(int index) {
        state = STATES[index];
    }

    /** Whether the game would show anything in this state. */
    private boolean shown() {
        return draft.hudIndicator() && (state != HudStatus.State.IDLE
                || draft.hudIndicatorVisibility() != HudIndicatorVisibility.WHILE_TRANSLATING
                && draft.hudIndicatorVisibility() != HudIndicatorVisibility.WHEN_DISABLED);
    }

    private String text() {
        if (state == HudStatus.State.FAILED) {
            return phrases.failed;
        }
        if (draft.hudIndicatorContent() == HudIndicatorContent.DOT) {
            return "";
        }
        switch (state) {
            case WORKING:
                return phrases.working;
            case DONE:
                return phrases.done;
            case OFF:
                return phrases.off;
            default:
                return draft.hudIndicatorVisibility() == HudIndicatorVisibility.WHILE_HOLDING ? phrases.on : "";
        }
    }

    private HudIndicatorCorner corner() {
        return draft.hudIndicatorCorner() == null ? HudIndicatorCorner.TOP_LEFT : draft.hudIndicatorCorner();
    }

    private UiRect capsule(UiPanel.Stage stage, String text) {
        return HudCapsule.place(stage.metrics, corner(), draft.hudLeft(stage.screenWidth),
                draft.hudTop(stage.screenHeight), draft.hudIndicatorSize(), text, stage.screenWidth,
                stage.screenHeight);
    }

    private String fitted(UiPanel.Stage stage) {
        return HudCapsule.fit(stage.metrics, text(), draft.hudIndicatorSize(), stage.screenWidth);
    }

    /** The largest area of the proportions of the player's window in the middle of {@code area}. */
    private static UiRect window(UiPanel.Stage stage, UiRect area) {
        int width = Math.max(1, Math.min(area.width(), area.height() * stage.screenWidth / stage.screenHeight));
        int height = Math.max(1, Math.min(area.height(), width * stage.screenHeight / stage.screenWidth));
        int left = area.left + (area.width() - width) / 2;
        return new UiRect(left, area.top, left + width, area.top + height);
    }

    /** The whole screen, on which the status can be dragged or sent to a corner. */
    @Override
    public void draw(UiPanel.Stage stage, UiRect area, boolean enabled) {
        UiRect window = window(stage, area);
        // The proportions are only right to a pixel, and no edge may be left without a picture.
        float scale = Math.max(window.width() / (float) stage.screenWidth,
                window.height() / (float) stage.screenHeight);
        int ring = stage.focused(CORNER_ROW) ? 2 : 1;
        picture(stage, window, 0, 0, scale, ring, ring > 1 ? stage.theme.text : stage.theme.border);
        if (!enabled) {
            return;
        }
        for (final HudIndicatorCorner corner : HudIndicatorCorner.values()) {
            int middleX = window.left + window.width() / 2;
            int middleY = window.top + window.height() / 2;
            UiRect quarter = new UiRect(corner.isRight() ? middleX : window.left,
                    corner.isBottom() ? middleY : window.top, corner.isRight() ? window.right : middleX,
                    corner.isBottom() ? window.bottom : middleY);
            boolean there = corner == corner() && draft.hudIndicatorOffsetX() == 0
                    && draft.hudIndicatorOffsetY() == 0;
            if (!there && stage.over(quarter)) {
                int side = Math.max(6, Math.min(16, window.height() / 6));
                int left = corner.isRight() ? window.right - 2 - side : window.left + 2;
                int top = corner.isBottom() ? window.bottom - 2 - side : window.top + 2;
                UiShapes.dashedFrame(stage.canvas, new UiRect(left, top, left + side, top + side),
                        stage.theme.sceneText);
            }
            stage.click(quarter, () -> draft.snapHudToCorner(corner));
        }
        if (shown()) {
            UiRect capsule = capsule(stage, fitted(stage));
            // Larger than it looks: the smallest status is only a few pixels wide.
            stage.follow(new UiRect(window.left + (int) (capsule.left * scale) - 2,
                    window.top + (int) (capsule.top * scale) - 2,
                    window.left + (int) Math.ceil(capsule.right * scale) + 2,
                    window.top + (int) Math.ceil(capsule.bottom * scale) + 2),
                    new Move(stage.screenWidth, stage.screenHeight, scale));
        }
    }

    /** The part of the screen around the status, as large as in the game. */
    void drawCloseUp(UiPanel.Stage stage, UiRect area) {
        UiRect capsule = capsule(stage, fitted(stage));
        int left = origin(capsule.left, capsule.right, area.width(), stage.screenWidth, corner().isRight());
        int top = origin(capsule.top, capsule.bottom, area.height(), stage.screenHeight, corner().isBottom());
        picture(stage, area, left, top, 1.0F, 1, stage.theme.border);

        if (!shown()) {
            String text = UiText.ellipsize(stage.metrics, draft.hudIndicator() ? phrases.quiet : phrases.hidden,
                    area.width() - 16);
            label(stage, text, area.left + (area.width() - stage.metrics.width(text)) / 2,
                    area.top + (area.height() - UiControls.GLYPH_HEIGHT) / 2);
            return;
        }
        String holding = draft.hudIndicatorVisibility() == HudIndicatorVisibility.WHILE_HOLDING
                ? phrases.holding.get() : "";
        String text = holding.isEmpty() ? phrases.actual : holding;
        int width = stage.metrics.width(text);
        int free = corner().isRight() ? capsule.left - left : area.width() - (capsule.right - left);
        if (free >= width + 14) {
            label(stage, text, corner().isRight() ? area.left + 6 : area.right - 6 - width,
                    area.bottom - 5 - UiControls.GLYPH_HEIGHT);
        }
    }

    /** Which part to show: up to the edge the status belongs to, or around it when it is far away. */
    private static int origin(int start, int end, int room, int screen, boolean far) {
        int last = Math.max(0, screen - room);
        if (far ? start - 4 >= last : end + 4 <= room) {
            return far ? last : 0;
        }
        return Math.max(0, Math.min(last, (start + end - room) / 2));
    }

    private static void label(UiPanel.Stage stage, String text, int x, int y) {
        stage.canvas.softFill(x - 4, y - 3, x + stage.metrics.width(text) + 3,
                y + UiControls.GLYPH_HEIGHT + 3, 3, LABEL_BACKGROUND);
        stage.canvas.layer();
        stage.canvas.text(text, x, y, stage.theme.sceneText);
    }

    private void picture(UiPanel.Stage stage, UiRect window, int originX, int originY, float scale, int ring,
            int border) {
        UiCanvas canvas = stage.canvas;
        UiRect frame = new UiRect(window.left - ring, window.top - ring, window.right + ring, window.bottom + ring);
        canvas.roundFill(frame.left, frame.top, frame.right, frame.bottom, RADIUS + ring, border);
        canvas.view(window, originX, originY, scale, () -> drawGame(stage));
        // The picture has square corners: first those inside the frame, then what is outside of it.
        canvas.layer();
        canvas.corners(window.left, window.top, window.right, window.bottom, RADIUS, border);
        canvas.layer();
        canvas.corners(frame.left, frame.top, frame.right, frame.bottom, RADIUS + ring, stage.theme.panel);
        canvas.layer();
    }

    /** In the coordinates of the player's window. */
    private void drawGame(UiPanel.Stage stage) {
        UiCanvas canvas = stage.canvas;
        canvas.gameScene(stage.screenWidth, stage.screenHeight);
        canvas.layer();
        drawChat(stage);
        if (shown()) {
            canvas.layer();
            String text = fitted(stage);
            HudCapsule.draw(canvas, capsule(stage, text), state, color(), draft.hudIndicatorSize(),
                    corner().isRight(), text, stage.clock());
        }
    }

    private int color() {
        HudIndicatorColor color = draft.hudIndicatorColor();
        return (color == null ? HudIndicatorColor.GREEN : color).argb();
    }

    /** A message that was translated before, and one that is in the state the preview shows. */
    private void drawChat(UiPanel.Stage stage) {
        String original = GeneralPageLayout.original(draft);
        String translated = GeneralPageLayout.translated(draft);
        if (translated == null) {
            translated = original;
        }
        boolean off = state == HudStatus.State.OFF;
        boolean working = state == HudStatus.State.WORKING;
        boolean failed = state == HudStatus.State.FAILED;
        int first = stage.screenHeight - CHAT_BOTTOM - CHAT_LINE * 2;
        drawMessage(stage, first, "<Alex> ", off ? original : translated, !off, "");
        drawMessage(stage, first + CHAT_LINE, "<Steve> ", off || working || failed ? original : translated,
                !off && !working && !failed,
                !draft.hudChatMarks() ? "" : working ? "\u2026" : failed ? "!" : "");
    }

    private void drawMessage(UiPanel.Stage stage, int top, String name, String text, boolean translated,
            String mark) {
        UiCanvas canvas = stage.canvas;
        int nameWidth = stage.metrics.width(name);
        int textWidth = stage.metrics.width(text);
        int end = 4 + nameWidth + textWidth + 4;
        int width = Math.max(Math.min(CHAT_WIDTH, stage.screenWidth / 2), end + 12);
        canvas.fill(0, top, Math.min(stage.screenWidth, width), top + CHAT_LINE, CHAT_BACKGROUND);
        canvas.text(name, 4, top + 1, WHITE);
        canvas.text(text, 4 + nameWidth, top + 1,
                translated ? GeneralPageLayout.argb(draft.translatedTextColor(), WHITE) : WHITE);
        if (!mark.isEmpty()) {
            canvas.text(mark, end, top + 1, HudCapsule.color(state));
        }
    }

    /** Follows the pointer from where the status was grabbed, so a mere click moves nothing. */
    private final class Move implements UiPanel.Drag {
        private final int screenWidth;
        private final int screenHeight;
        private final float scale;
        private boolean started;
        private double grabX;
        private double grabY;
        private int startLeft;
        private int startTop;

        private Move(int screenWidth, int screenHeight, float scale) {
            this.screenWidth = screenWidth;
            this.screenHeight = screenHeight;
            this.scale = scale;
        }

        @Override
        public void to(double x, double y) {
            if (!started) {
                started = true;
                grabX = x;
                grabY = y;
                startLeft = draft.hudLeft(screenWidth);
                startTop = draft.hudTop(screenHeight);
                return;
            }
            draft.placeHud(startLeft + (int) Math.round((x - grabX) / scale),
                    startTop + (int) Math.round((y - grabY) / scale), screenWidth, screenHeight);
        }

        @Override
        public void end() {
        }
    }
}
