package org.universaltranslator.fabric;

/** The line above the hotbar, for which the HUD has no call up to Minecraft 1.5.2; a mixin makes it one of these. */
public interface OverlayLine {
    void universalTranslator$show(String line);
}
