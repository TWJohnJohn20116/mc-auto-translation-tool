package org.universaltranslator.forge.mixin;

// Minecraft 26.4 copy: Screen.extractRenderState dropped its mouse/delta parameters.

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.forge.TranslationRenderContext;

/** Keeps the local sign editor preview untranslated until the player saves it. */
@Mixin(remap = false, value = AbstractSignEditScreen.class)
abstract class SignEditScreenMixin {
    @Inject(
            method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At("HEAD"))
    private void universalTranslator$pushSignInput(
            GuiGraphicsExtractor graphics, CallbackInfo callback) {
        TranslationRenderContext.pushTextInput();
    }

    @Inject(
            method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At("RETURN"))
    private void universalTranslator$popSignInput(
            GuiGraphicsExtractor graphics, CallbackInfo callback) {
        TranslationRenderContext.popTextInput();
    }
}
