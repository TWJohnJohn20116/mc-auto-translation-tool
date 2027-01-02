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
    @Inject(method = "render(F)V", at = @At("RETURN"))
    private void universalTranslator$renderStatusIndicator(float delta, CallbackInfo callback) {
        // The HUD is still drawn while F1 hides it, so the switch has to be looked at here.
        HudCapsulePainter.paint(new GamePainter(), Minecraft.getInstance().options.hideGui);
    }
}
