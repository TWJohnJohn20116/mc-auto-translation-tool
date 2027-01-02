package org.universaltranslator.fabric;

import net.minecraft.network.chat.Component;

/** Has the page of a book translated; up to Minecraft 1.7.10 it is a string with formatting codes. */
public final class PageText {
    /** The page drawn last and what it became, because the game asks for it in every frame. */
    private static String page;
    private static Component original;
    private static Component shown;
    private static String text;

    private PageText() {
    }

    /** What the font has to wrap for {@code drawn}; see {@link BookPages#shown}. */
    public static String shown(String drawn) {
        if (!drawn.equals(page)) {
            page = drawn;
            original = ColoredText.component(drawn);
            shown = null;
        }
        Component now = BookPages.shown(original);
        if (now != shown) {
            shown = now;
            text = now == original ? drawn : ColoredText.codes(now);
        }
        return text;
    }
}
