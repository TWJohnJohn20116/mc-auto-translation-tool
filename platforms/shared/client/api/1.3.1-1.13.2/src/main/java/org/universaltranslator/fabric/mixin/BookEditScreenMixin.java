package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.fabric.TranslationRenderContext;

/** Keeps what the player writes into a book untranslated. Up to Minecraft 1.13.2 one screen is for writing and reading. */
@Mixin(BookEditScreen.class)
abstract class BookEditScreenMixin {
    @Shadow
    private boolean unsigned;

    @Inject(method = "render", at = @At("HEAD"))
    private void universalTranslator$pushBookInput(CallbackInfo callback) {
        if (unsigned) {
            TranslationRenderContext.pushTextInput();
        }
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void universalTranslator$popBookInput(CallbackInfo callback) {
        if (unsigned) {
            TranslationRenderContext.popTextInput();
        }
    }
}
