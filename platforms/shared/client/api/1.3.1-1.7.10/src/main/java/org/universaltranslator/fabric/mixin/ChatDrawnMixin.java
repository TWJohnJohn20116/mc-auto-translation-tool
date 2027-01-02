package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.universaltranslator.fabric.TranslationRenderContext;

/** Keeps the lines of the chat from being translated one by one while they are drawn and searched. */
@Mixin(ChatComponent.class)
abstract class ChatDrawnMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void universalTranslator$enterChat(CallbackInfo callback) {
        TranslationRenderContext.pushTextInput();
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void universalTranslator$leaveChat(CallbackInfo callback) {
        TranslationRenderContext.popTextInput();
    }

    /** Looks for the word under the pointer by measuring. */
    @Inject(method = "getClickedComponentAt", at = @At("HEAD"))
    private void universalTranslator$beginSearch(CallbackInfoReturnable<?> callback) {
        TranslationRenderContext.pushTextInput();
    }

    @Inject(method = "getClickedComponentAt", at = @At("RETURN"))
    private void universalTranslator$endSearch(CallbackInfoReturnable<?> callback) {
        TranslationRenderContext.popTextInput();
    }
}
