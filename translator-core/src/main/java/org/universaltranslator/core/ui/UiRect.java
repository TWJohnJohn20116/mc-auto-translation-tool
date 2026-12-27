package org.universaltranslator.core.ui;

/** An immutable rectangle; the right and bottom edges are exclusive. */
public final class UiRect {
    public final int left;
    public final int top;
    public final int right;
    public final int bottom;

    public UiRect(int left, int top, int right, int bottom) {
        this.left = left;
        this.top = top;
        this.right = right;
        this.bottom = bottom;
    }

    public int width() { return right - left; }

    public int height() { return bottom - top; }

    public boolean contains(double x, double y) {
        return x >= left && x < right && y >= top && y < bottom;
    }
}
