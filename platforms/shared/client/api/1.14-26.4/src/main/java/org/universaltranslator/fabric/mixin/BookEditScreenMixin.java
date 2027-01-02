package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.fabric.TranslationRenderContext;

/** Keeps what the player writes into a book untranslated. */
@Mixin(BookEditScreen.class)
abstract class BookEditScreenMixin {
    // The second name is the one from Minecraft 26.1 on.
    @Inject(method = {"render", "extractRenderState"}, at = @At("HEAD"))
    private void universalTranslator$pushBookInput(CallbackInfo callback) {
        TranslationRenderContext.pushTextInput();
    }

    @Inject(method = {"render", "extractRenderState"}, at = @At("RETURN"))
    private void universalTranslator$popBookInput(CallbackInfo callback) {
        TranslationRenderContext.popTextInput();
    }
}
