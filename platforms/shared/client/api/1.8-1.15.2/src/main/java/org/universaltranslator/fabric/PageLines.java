package org.universaltranslator.fabric;

import net.minecraft.network.chat.Component;

import java.util.List;

/** The lines a page of a book was wrapped to, which are components before Minecraft 1.16; see {@link BookPages}. */
public final class PageLines {
    private PageLines() {
    }

    /** Has them drawn as they are. They become strings first, which do not tell where they belong. */
    public static void keep(List<?> lines) {
        for (Object line : lines) {
            RenderedTextBridge.keep(((Component) line).getColoredString());
        }
    }
}
