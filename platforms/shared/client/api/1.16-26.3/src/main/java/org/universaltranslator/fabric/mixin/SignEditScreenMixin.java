package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.fabric.TranslationRenderContext;

/** Keeps the local sign editor preview untranslated until the player saves it. */
@Mixin(AbstractSignEditScreen.class)
abstract class SignEditScreenMixin {
    // The second name is the one from Minecraft 26.1 on.
    @Inject(method = {"render", "extractRenderState"}, at = @At("HEAD"))
    private void universalTranslator$pushSignInput(CallbackInfo callback) {
        TranslationRenderContext.pushTextInput();
    }

    @Inject(method = {"render", "extractRenderState"}, at = @At("RETURN"))
    private void universalTranslator$popSignInput(CallbackInfo callback) {
        TranslationRenderContext.popTextInput();
    }
}
