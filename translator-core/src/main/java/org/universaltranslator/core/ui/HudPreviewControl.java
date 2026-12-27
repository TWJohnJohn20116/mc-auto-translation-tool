package org.universaltranslator.core.ui;

import org.universaltranslator.core.HudIndicatorColor;
import org.universaltranslator.core.HudIndicatorContent;
import org.universaltranslator.core.HudIndicatorCorner;
import org.universaltranslator.core.HudIndicatorVisibility;
import org.universaltranslator.core.SettingsDraft;

/**
 * Miniature game screen on which the HUD indicator is dragged, or snapped to a corner.
 *
 * <p>The indicator keeps its real size, because a few pixels scaled down could not show what the size
 * setting does. Only its position is scaled, over the distance it can actually travel in the player's
 * window, so every place on the real screen can be reached and the edges are exact.
 */
final class HudPreviewControl implements UiCustomControl {
    static final String CORNER_ROW = "hud-corner";

    /** Size among plain rows; the graphical page layout passes a larger area. */
    private static final int WIDTH = 80;
    private static final int HEIGHT = 45;
    private static final int RADIUS = 4;
    /** Height of a line of game text, which the in-game painter centres its label by. */
    private static final int LINE_HEIGHT = 9;
    private static final int HOTBAR_WIDTH = 182;
    private static final int HOTBAR_HEIGHT = 22;
    private static final int BORDER = 0xFF000000;
    /** The hollow frame the game draws while translation is switched off. */
    private static final int OFF_COLOR = 0xFFFF5555;

    private final SettingsDraft draft;
    private final String activityLabel;
    private boolean dragging;

    HudPreviewControl(SettingsDraft draft, String activityLabel) {
        this.draft = draft;
        this.activityLabel = activityLabel;
    }

    @Override
    public int width() {
        return WIDTH;
    }

    @Override
    public int height() {
        return HEIGHT;
    }

    /** The text the game would show beside the square for the given setting. */
    String label(HudIndicatorContent content) {
        if (content == HudIndicatorContent.LANGUAGE) {
            return draft.targetLanguage();
        }
        if (content == HudIndicatorContent.PROVIDER) {
            return draft.providerLabel();
        }
        return content == HudIndicatorContent.ACTIVITY ? activityLabel : "";
    }

    int color() {
        HudIndicatorColor color = draft.hudIndicatorColor();
        return (color == null ? HudIndicatorColor.GREEN : color).argb();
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
        // One pixel is kept free on every side for the indicator's own black border.
        int travelX = area.width() - 2 - size;
        int travelY = area.height() - 2 - size;
        int left = area.left + 1 + scaled(draft.hudLeft(stage.screenWidth), travelX, stage.screenWidth - size);
        int top = area.top + 1 + scaled(draft.hudTop(stage.screenHeight), travelY, stage.screenHeight - size);
        int right = left + size;
        int bottom = top + size;
        canvas.fill(left - 1, top - 1, right + 1, bottom + 1, dragging ? stage.theme.sceneText : BORDER);
        if (!enabled) {
            canvas.fill(left, top, right, bottom, stage.theme.sceneDash);
        } else if (draft.hudIndicatorVisibility() == HudIndicatorVisibility.WHEN_DISABLED) {
            // Shown only while translation is off, and then the game never uses the chosen colour.
            canvas.fill(left, top, right, bottom, stage.theme.scene);
            UiShapes.frame(canvas, new UiRect(left, top, right, bottom), OFF_COLOR);
        } else {
            canvas.fill(left, top, right, bottom, color());
        }

        String label = UiText.ellipsize(stage.metrics, label(draft.hudIndicatorContent()),
                area.width() - size - 8);
        if (!label.isEmpty()) {
            int width = stage.metrics.width(label);
            boolean before = draft.hudIndicatorCorner() != null && draft.hudIndicatorCorner().isRight();
            int x = before ? left - 2 - width : right + 2;
            int y = size >= LINE_HEIGHT ? top + (size - LINE_HEIGHT) / 2 : top - LINE_HEIGHT;
            canvas.text(label, clamp(x, area.left + 2, area.right - 2 - width),
                    clamp(y, area.top + 1, area.bottom - LINE_HEIGHT),
                    enabled ? stage.theme.sceneText : stage.theme.sceneDash);
        }
        if (enabled) {
            // Larger than it looks: the smallest indicator is only two pixels wide.
            stage.follow(new UiRect(left - 3, top - 3, right + 3, bottom + 3),
                    new Move(stage.screenWidth, stage.screenHeight, travelX, travelY));
        }
    }

    private static int scaled(int position, int travel, int gameTravel) {
        return gameTravel <= 0 ? 0 : (int) Math.round(position * (double) Math.max(0, travel) / gameTravel);
    }

    private static int clamp(int value, int minimum, int maximum) {
        return Math.max(minimum, Math.min(maximum, value));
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
