package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.fabric.PageText;
import org.universaltranslator.fabric.TranslationRenderContext;

/**
 * Has a written book wrap the translation of its page; see {@code BookPages}.
 *
 * <p>Up to Minecraft 1.7.10 a page is a string, and the font wraps it anew each time it is drawn.
 */
@Mixin(BookViewScreen.class)
abstract class BookViewScreenMixin {
    @Shadow
    private boolean unsigned;

    @ModifyArg(
            method = "render",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/Font;drawWordWrap(Ljava/lang/String;IIII)V"),
            index = 0)
    private String universalTranslator$wrapTranslation(String page) {
        return unsigned ? page : PageText.shown(page);
    }

    /** The font draws the lines one by one, and none of them is a text of its own. */
    @Inject(
            method = "render",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/Font;drawWordWrap(Ljava/lang/String;IIII)V"))
    private void universalTranslator$beginPage(CallbackInfo callback) {
        TranslationRenderContext.pushTextInput();
    }

    @Inject(
            method = "render",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/Font;drawWordWrap(Ljava/lang/String;IIII)V",
                    shift = At.Shift.AFTER))
    private void universalTranslator$endPage(CallbackInfo callback) {
        TranslationRenderContext.popTextInput();
    }
}
