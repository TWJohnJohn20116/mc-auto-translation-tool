package org.universaltranslator.core.ui;

import org.universaltranslator.core.HudIndicatorColor;
import org.universaltranslator.core.HudIndicatorContent;
import org.universaltranslator.core.HudIndicatorCorner;
import org.universaltranslator.core.HudIndicatorVisibility;
import org.universaltranslator.core.HudStatus;
import org.universaltranslator.core.SettingsDraft;

/**
 * Miniature game screen on which the HUD indicator is dragged, or snapped to a corner.
 *
 * <p>The indicator is drawn by {@link HudCapsule} like in the game and keeps its real size, because a
 * few pixels scaled down could not show what the size setting does. Only its position is scaled, over the distance it can actually travel in the player's
 * window, so every place on the real screen can be reached and the edges are exact.
 */
final class HudPreviewControl implements UiCustomControl {
    static final String CORNER_ROW = "hud-corner";

    /** Size among plain rows; the graphical page layout passes a larger area. */
    private static final int WIDTH = 80;
    private static final int HEIGHT = 45;
    private static final int RADIUS = 4;
    private static final int HOTBAR_WIDTH = 182;
    private static final int HOTBAR_HEIGHT = 22;
    /** How long each state is shown while the preview goes through what a player will see. */
    private static final long STATE_MILLIS = 2_000L;
    private static final HudStatus.State[] TOUR = {
            HudStatus.State.IDLE, HudStatus.State.WORKING, HudStatus.State.DONE};

    /** Example phrases, one per state the preview shows. */
    static final class Phrases {
        /** Short form for the card. */
        String status;
        String working;
        String done;
        String off;
    }

    private final SettingsDraft draft;
    private final Phrases phrases;
    private boolean dragging;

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

    /** What the given setting adds beside the icon. */
    String label(HudIndicatorContent content) {
        if (content == HudIndicatorContent.LANGUAGE) {
            return draft.targetLanguage();
        }
        if (content == HudIndicatorContent.PROVIDER) {
            return draft.providerLabel();
        }
        return content == HudIndicatorContent.ACTIVITY ? phrases.status : "";
    }

    int color() {
        HudIndicatorColor color = draft.hudIndicatorColor();
        return (color == null ? HudIndicatorColor.GREEN : color).argb();
    }

    /** The state worth showing for the current choices. */
    private HudStatus.State state(long clock) {
        HudIndicatorVisibility visibility = draft.hudIndicatorVisibility();
        if (visibility == HudIndicatorVisibility.WHEN_DISABLED) {
            return HudStatus.State.OFF;
        }
        if (visibility == HudIndicatorVisibility.WHILE_TRANSLATING) {
            return HudStatus.State.WORKING;
        }
        return draft.hudIndicatorContent() == HudIndicatorContent.ACTIVITY
                ? TOUR[(int) (clock / STATE_MILLIS % TOUR.length)] : HudStatus.State.IDLE;
    }

    private String text(HudStatus.State state) {
        HudIndicatorContent content = draft.hudIndicatorContent();
        if (content == HudIndicatorContent.DOT) {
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
                return content == HudIndicatorContent.ACTIVITY ? "" : label(content);
        }
    }

    @Override
    public void draw(UiPanel.Stage stage, UiRect area, boolean enabled) {
        UiCanvas canvas = stage.canvas;
        UiTheme theme = stage.theme;
        int ring = stage.focused(CORNER_ROW) ? 2 : 1;
        canvas.roundFill(area.left - ring, area.top - ring, area.right + ring, area.bottom + ring,
                RADIUS + ring, ring > 1 ? theme.text : theme.border);
        canvas.roundFill(area.left, area.top, area.right, area.bottom, RADIUS, theme.scene);
        drawScene(stage, area);
        drawCorners(stage, area, enabled);
        drawIndicator(stage, area, enabled);
    }

    /** Crosshair and hotbar in their real proportions, so the box reads as the game screen. */
    private static void drawScene(UiPanel.Stage stage, UiRect area) {
        UiCanvas canvas = stage.canvas;
        int line = stage.theme.sceneLine;
        int centerX = area.left + area.width() / 2;
        int centerY = area.top + area.height() / 2;
        canvas.fill(centerX - 2, centerY, centerX + 3, centerY + 1, line);
        canvas.fill(centerX, centerY - 2, centerX + 1, centerY + 3, line);

        int width = Math.max(28, Math.min(area.width() / 2, HOTBAR_WIDTH * area.width() / stage.screenWidth));
        int height = Math.max(5, Math.min(area.height() / 4, HOTBAR_HEIGHT * area.height() / stage.screenHeight));
        int left = centerX - width / 2;
        canvas.fill(left, area.bottom - height, left + width, area.bottom, line);
        for (int slot = 0; slot < 9; slot++) {
            int from = left + 1 + slot * (width - 1) / 9;
            int to = left + (slot + 1) * (width - 1) / 9;
            canvas.fill(from, area.bottom - height + 1, to, area.bottom - 1, stage.theme.scene);
        }
    }

    private void drawCorners(UiPanel.Stage stage, UiRect area, boolean enabled) {
        int side = Math.max(10, Math.min(18, area.height() / 6));
        for (final HudIndicatorCorner corner : HudIndicatorCorner.values()) {
            int left = corner.isRight() ? area.right - 2 - side : area.left + 2;
            int top = corner.isBottom() ? area.bottom - 2 - side : area.top + 2;
            UiRect target = new UiRect(left, top, left + side, top + side);
            if (enabled && corner == draft.hudIndicatorCorner()) {
                UiShapes.frame(stage.canvas, target, stage.theme.sceneAccent);
            } else {
                UiShapes.dashedFrame(stage.canvas, target,
                        enabled && stage.over(target) ? stage.theme.sceneText : stage.theme.sceneDash);
            }
            if (enabled) {
                stage.click(target, () -> draft.snapHudToCorner(corner));
            }
        }
    }

    private void drawIndicator(UiPanel.Stage stage, UiRect area, boolean enabled) {
        UiCanvas canvas = stage.canvas;
        int size = draft.hudIndicatorSize();
        int travelX = area.width() - size;
        int travelY = area.height() - size;
        int left = scaled(draft.hudLeft(stage.screenWidth), travelX, stage.screenWidth - size);
        int top = scaled(draft.hudTop(stage.screenHeight), travelY, stage.screenHeight - size);
        HudIndicatorCorner corner = draft.hudIndicatorCorner() == null
                ? HudIndicatorCorner.TOP_LEFT : draft.hudIndicatorCorner();
        long clock = stage.clock();
        HudStatus.State state = enabled ? state(clock) : HudStatus.State.IDLE;
        String text = enabled ? HudCapsule.fit(stage.metrics, text(state), size, area.width()) : "";
        UiRect place = HudCapsule.place(stage.metrics, corner, left, top, size, text, area.width(), area.height());
        UiRect capsule = new UiRect(area.left + place.left, area.top + place.top,
                area.left + place.right, area.top + place.bottom);
        if (dragging) {
            UiShapes.frame(canvas, new UiRect(capsule.left - 1, capsule.top - 1, capsule.right + 1,
                    capsule.bottom + 1), stage.theme.sceneText);
        }
        HudCapsule.draw(canvas, capsule, state, enabled ? color() : stage.theme.sceneDash, size,
                corner.isRight(), text, clock);
        if (enabled) {
            // Larger than it looks: the smallest indicator is only a few pixels wide.
            stage.follow(new UiRect(capsule.left - 2, capsule.top - 2, capsule.right + 2, capsule.bottom + 2),
                    new Move(stage.screenWidth, stage.screenHeight, travelX, travelY));
        }
    }

    private static int scaled(int position, int travel, int gameTravel) {
        return gameTravel <= 0 ? 0 : (int) Math.round(position * (double) Math.max(0, travel) / gameTravel);
    }

    /** Follows the pointer from where the indicator was grabbed, so a mere click moves nothing. */
    private final class Move implements UiPanel.Drag {
        private final int screenWidth;
        private final int screenHeight;
        private final int travelX;
        private final int travelY;
        private boolean started;
        private double grabX;
        private double grabY;
        private int startLeft;
        private int startTop;

        private Move(int screenWidth, int screenHeight, int travelX, int travelY) {
            this.screenWidth = screenWidth;
            this.screenHeight = screenHeight;
            this.travelX = travelX;
            this.travelY = travelY;
        }

        @Override
        public void to(double x, double y) {
            if (!started) {
                started = true;
                dragging = true;
                grabX = x;
                grabY = y;
                startLeft = draft.hudLeft(screenWidth);
                startTop = draft.hudTop(screenHeight);
                return;
            }
            int size = draft.hudIndicatorSize();
            draft.placeHud(startLeft + inGame(x - grabX, travelX, screenWidth - size),
                    startTop + inGame(y - grabY, travelY, screenHeight - size), screenWidth, screenHeight);
        }

        @Override
        public void end() {
            dragging = false;
        }

        private int inGame(double distance, int travel, int gameTravel) {
            return travel <= 0 ? 0 : (int) Math.round(distance * gameTravel / travel);
        }
    }
}
