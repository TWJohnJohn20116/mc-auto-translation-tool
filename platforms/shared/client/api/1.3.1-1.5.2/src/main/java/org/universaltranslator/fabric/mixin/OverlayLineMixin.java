package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.universaltranslator.fabric.OverlayLine;

/** Shows a line above the hotbar; see {@link OverlayLine}. */
@Mixin(Gui.class)
abstract class OverlayLineMixin implements OverlayLine {
    /** As long as the game shows such a line in later versions, in ticks. */
    private static final int UNIVERSAL_TRANSLATOR_DURATION = 60;

    @Shadow
    private String overlayMessageString;
    @Shadow
    private int overlayMessageTime;
    /** Whether it changes its colour all the time. */
    @Shadow
    private boolean animateOverlayMessageColor;

    @Override
    public void universalTranslator$show(String line) {
        overlayMessageString = line;
        overlayMessageTime = UNIVERSAL_TRANSLATOR_DURATION;
        animateOverlayMessageColor = false;
    }
}
