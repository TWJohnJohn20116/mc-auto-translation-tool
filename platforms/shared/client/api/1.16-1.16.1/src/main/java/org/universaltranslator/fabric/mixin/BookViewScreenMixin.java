package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.network.chat.FormattedText;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.fabric.BookPages;
import org.universaltranslator.fabric.WrappedText;

import java.util.List;

/** Has a written book wrap the translation of its page; see {@link BookPages}. */
@Mixin(BookViewScreen.class)
abstract class BookViewScreenMixin {
    @Shadow
    private int cachedPage;
    @Shadow
    private List<FormattedText> cachedPageComponents;

    @Inject(method = "render", at = @At("HEAD"))
    private void universalTranslator$wrapAgain(CallbackInfo callback) {
        if (BookPages.changed()) {
            cachedPage = -1;
        }
    }

    @ModifyArg(
            method = "render",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/StringSplitter;splitLines(Lnet/minecraft/network/chat/FormattedText;ILnet/minecraft/network/chat/Style;)Ljava/util/List;"),
            index = 0)
    private FormattedText universalTranslator$wrapTranslation(FormattedText page) {
        return BookPages.shown(page);
    }

    /** Just before the lines are drawn. */
    @Inject(
            method = "render",
            at = @At(value = "INVOKE", target = "Ljava/util/List;size()I", remap = false))
    private void universalTranslator$keepLines(CallbackInfo callback) {
        cachedPageComponents = WrappedText.bookLines(cachedPageComponents);
    }
}
