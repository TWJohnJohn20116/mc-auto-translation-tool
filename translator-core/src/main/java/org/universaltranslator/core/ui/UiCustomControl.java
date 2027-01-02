package org.universaltranslator.core.ui;

/** A control that paints itself and registers its own click areas, such as the HUD preview. */
interface UiCustomControl {
    int width();

    int height();

    void draw(UiPanel.Stage stage, UiRect area, boolean enabled);
}
