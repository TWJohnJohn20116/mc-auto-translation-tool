package org.universaltranslator.core;

/** The refresh interval of the text in the HUD indicator, for the one painter all versions share. */
public final class HudLabelCache {
    /**
     * How long a cached HUD label stays valid.
     *
     * <p>One second rather than the whole session: the player can change the language while the
     * game runs, and a resource reload swaps the font the labels are measured with.
     */
    public static final long REFRESH_MILLIS = 1000L;

    private HudLabelCache() {
    }
}
