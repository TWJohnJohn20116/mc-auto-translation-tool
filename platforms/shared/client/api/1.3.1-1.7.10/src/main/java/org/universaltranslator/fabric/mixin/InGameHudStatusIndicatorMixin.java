package org.universaltranslator.fabric.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.fabric.GamePainter;
import org.universaltranslator.fabric.HudCapsulePainter;

/** Draws the translation status on top of the HUD; {@code HudCapsulePainter} does the painting. */
@Mixin(Gui.class)
abstract class InGameHudStatusIndicatorMixin {
    @Inject(method = "render(FZII)V", at = @At("RETURN"))
    private void universalTranslator$renderStatusIndicator(float delta, boolean screenOpen, int mouseX, int mouseY,
            CallbackInfo callback) {
        HudCapsulePainter.paint(new GamePainter(), Minecraft.getInstance().options.hideGui);
    }
}
