package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.universaltranslator.fabric.BookPages;
import org.universaltranslator.fabric.PageLines;
import org.universaltranslator.fabric.TranslationRenderContext;

import java.util.List;

/** Has a written book wrap the translation of its page; see {@link BookPages}. */
@Mixin(BookViewScreen.class)
abstract class BookViewScreenMixin {
    @Shadow
    private int cachedPage;
    @Shadow
    private List<Component> cachedPageComponents;

    @Inject(method = "render", at = @At("HEAD"))
    private void universalTranslator$wrapAgain(CallbackInfo callback) {
        if (BookPages.changed()) {
            cachedPage = -1;
        }
    }

    @ModifyArg(
            method = "render",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/components/ComponentRenderUtils;wrapComponents(Lnet/minecraft/network/chat/Component;ILnet/minecraft/client/gui/Font;ZZ)Ljava/util/List;"),
            index = 0)
    private Component universalTranslator$wrapTranslation(Component page) {
        return BookPages.shown(page);
    }

    /** Just before the lines are drawn. */
    @Inject(
            method = "render",
            at = @At(value = "INVOKE", target = "Ljava/util/List;size()I", remap = false))
    private void universalTranslator$keepLines(CallbackInfo callback) {
        PageLines.keep(cachedPageComponents);
    }

    /** Looks for the word under the pointer by measuring one after the other. */
    @Inject(method = "getClickedComponentAt", at = @At("HEAD"))
    private void universalTranslator$beginSearch(CallbackInfoReturnable<Component> callback) {
        TranslationRenderContext.pushTextInput();
    }

    @Inject(method = "getClickedComponentAt", at = @At("RETURN"))
    private void universalTranslator$endSearch(CallbackInfoReturnable<Component> callback) {
        TranslationRenderContext.popTextInput();
    }
}
