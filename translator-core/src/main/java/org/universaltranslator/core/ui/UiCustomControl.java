package org.universaltranslator.core.ui;

/** A control that paints itself and follows the pointer, such as the HUD position preview. */
public interface UiCustomControl {
    int width();

    int height();

    void draw(UiCanvas canvas, UiTheme theme, int left, int top, boolean enabled);

    /** @return true when the press started a drag that {@link #drag} should follow */
    boolean press(double mouseX, double mouseY, int left, int top);

    void drag(double mouseX, double mouseY);

    void release();
}
