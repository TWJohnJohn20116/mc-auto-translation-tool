package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.inventory.AbstractCommandBlockEditScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.fabric.TranslationRenderContext;

/**
 * Keeps the command suggestions and the syntax hint in chat and command blocks as they are.
 *
 * <p>They are names the player is about to type: a translated function or block id cannot be recognized, and choosing it
 * inserts the original. Up to Minecraft 1.14.4 the two screens draw and measure them themselves, next to nothing that
 * would have to be translated.
 */
@Mixin({ChatScreen.class, AbstractCommandBlockEditScreen.class})
abstract class CommandSuggestionsMixin {
    @Inject(method = {"render", "showSuggestions", "updateUsageInfo"}, at = @At("HEAD"), require = 0)
    private void universalTranslator$pushSuggestions(CallbackInfo callback) {
        TranslationRenderContext.pushTextInput();
    }

    @Inject(method = {"render", "showSuggestions", "updateUsageInfo"}, at = @At("RETURN"), require = 0)
    private void universalTranslator$popSuggestions(CallbackInfo callback) {
        TranslationRenderContext.popTextInput();
    }

    /** What a chat line shows under the pointer is drawn in between, and has to be translated. */
    @Inject(
            method = "render", require = 0,
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/screens/ChatScreen;renderComponentHoverEffect(Lnet/minecraft/network/chat/Component;II)V"))
    private void universalTranslator$beforeHoverText(CallbackInfo callback) {
        TranslationRenderContext.popTextInput();
    }

    @Inject(
            method = "render", require = 0,
            at = @At(value = "INVOKE", shift = At.Shift.AFTER,
                    target = "Lnet/minecraft/client/gui/screens/ChatScreen;renderComponentHoverEffect(Lnet/minecraft/network/chat/Component;II)V"))
    private void universalTranslator$afterHoverText(CallbackInfo callback) {
        TranslationRenderContext.pushTextInput();
    }
}
