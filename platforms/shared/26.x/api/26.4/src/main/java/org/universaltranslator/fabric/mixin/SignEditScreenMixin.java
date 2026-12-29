package org.universaltranslator.fabric.mixin;

// Minecraft 26.4 copy: the sign lines became EditBox widgets and the screen no longer declares
// extractRenderState, so aiming at it crashes the client on joining a world.

import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.universaltranslator.fabric.TranslationRenderContext;

/**
 * Sizes each line of the sign editor by what the player typed. TextFieldWidgetMixin already keeps the
 * lines themselves untranslated; this covers the width measured before the boxes exist.
 */
@Mixin(value = AbstractSignEditScreen.class, remap = false)
abstract class SignEditScreenMixin {
    @Inject(
            method = "getLineWidth(Ljava/lang/String;)I",
            at = @At("HEAD"))
    private void universalTranslator$pushSignInput(
            String line, CallbackInfoReturnable<Integer> callback) {
        TranslationRenderContext.pushTextInput();
    }

    @Inject(
            method = "getLineWidth(Ljava/lang/String;)I",
            at = @At("RETURN"))
    private void universalTranslator$popSignInput(
            String line, CallbackInfoReturnable<Integer> callback) {
        TranslationRenderContext.popTextInput();
    }
}
