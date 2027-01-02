package org.universaltranslator.fabric;

/**
 * Has the text boxes of the game draw in the colours of the panel.
 *
 * <p>Up to Minecraft 1.21.5 a box always casts a shadow, and one with several lines has fixed colours.
 * {@code DrawContextMixin} asks here while one of the boxes of this mod draws, and for no other.
 */
public final class BoxInk {
    /** The colour the game draws the cursor between two characters with. */
    private static final int GAME_CURSOR = 0xFFD0D0D0;

    private static boolean drawing;
    private static int ink;

    private BoxInk() {
    }

    static void draw(int argb, Runnable box) {
        drawing = true;
        ink = argb;
        try {
            box.run();
        } finally {
            drawing = false;
        }
    }

    public static boolean shadow(boolean wanted) {
        return wanted && !drawing;
    }

    public static int text(int wanted) {
        return drawing ? ink : wanted;
    }

    /** The selection is a rectangle too, and keeps its colour. */
    public static int cursor(int wanted) {
        return drawing && wanted == GAME_CURSOR ? ink : wanted;
    }
}
