package org.universaltranslator.core.ui;

import org.universaltranslator.core.HudIndicatorColor;
import org.universaltranslator.core.HudPreviewGeometry;
import org.universaltranslator.core.SettingsDraft;

/** Miniature game screen on which the HUD indicator is dragged into place. */
final class HudPreviewControl implements UiCustomControl {
    /** A fifth of the 320x240 screen {@link HudPreviewGeometry} models, so nothing is letterboxed. */
    private static final int WIDTH = HudPreviewGeometry.SCREEN_WIDTH / 5;
    private static final int HEIGHT = HudPreviewGeometry.SCREEN_HEIGHT / 5;
    private static final double SCALE = HudPreviewGeometry.scale(WIDTH, HEIGHT);

    private final SettingsDraft draft;

    HudPreviewControl(SettingsDraft draft) {
        this.draft = draft;
    }

    @Override
    public int width() {
        return WIDTH;
    }

    @Override
    public int height() {
        return HEIGHT;
    }

    @Override
    public void draw(UiCanvas canvas, UiTheme theme, int left, int top, boolean enabled) {
        canvas.roundFill(left - 1, top - 1, left + WIDTH + 1, top + HEIGHT + 1, 4, theme.border);
        canvas.roundFill(left, top, left + WIDTH, top + HEIGHT, 3, theme.control);
        // Crosshair and hotbar, so the box reads as the game screen.
        int centerX = left + WIDTH / 2;
        int centerY = top + HEIGHT / 2;
        canvas.fill(centerX - 2, centerY, centerX + 3, centerY + 1, theme.trackOff);
        canvas.fill(centerX, centerY - 2, centerX + 1, centerY + 3, theme.trackOff);
        canvas.fill(centerX - 18, top + HEIGHT - 5, centerX + 18, top + HEIGHT, theme.trackOff);

        HudIndicatorColor color = draft.hudIndicatorColor();
        int x = handleX(left);
        int y = handleY(top);
        canvas.fill(x, y, x + HudPreviewGeometry.HANDLE_SIZE, y + HudPreviewGeometry.HANDLE_SIZE,
                !enabled ? theme.textDisabled : draft.hudDragging() ? theme.text
                        : color == null ? HudIndicatorColor.GREEN.argb() : color.argb());
    }

    private int handleX(int left) {
        return HudPreviewGeometry.handleX(left, WIDTH, left,
                draft.hudAnchorX(HudPreviewGeometry.SCREEN_WIDTH), draft.hudIndicatorOffsetX(), SCALE);
    }

    private int handleY(int top) {
        return HudPreviewGeometry.handleY(top, HEIGHT, top,
                draft.hudAnchorY(HudPreviewGeometry.SCREEN_HEIGHT), draft.hudIndicatorOffsetY(), SCALE);
    }

    @Override
    public boolean press(double mouseX, double mouseY, int left, int top) {
        if (!HudPreviewGeometry.insideHandle(mouseX, mouseY, handleX(left), handleY(top))) {
            return false;
        }
        draft.beginHudDrag(mouseX, mouseY);
        return true;
    }

    @Override
    public void drag(double mouseX, double mouseY) {
        draft.dragHudTo(mouseX, mouseY, SCALE,
                draft.hudAnchorX(HudPreviewGeometry.SCREEN_WIDTH),
                draft.hudAnchorY(HudPreviewGeometry.SCREEN_HEIGHT),
                HudPreviewGeometry.SCREEN_WIDTH, HudPreviewGeometry.SCREEN_HEIGHT);
    }

    @Override
    public void release() {
        draft.endHudDrag();
    }
}
