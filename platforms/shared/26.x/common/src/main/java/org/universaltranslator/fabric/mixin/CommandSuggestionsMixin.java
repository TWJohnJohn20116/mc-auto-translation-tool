package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.components.CommandSuggestions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.fabric.RenderedTextBridge;
import org.universaltranslator.fabric.TranslationRenderContext;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Keeps the command suggestions and the syntax hint in chat and command blocks as they are.
 *
 * <p>They are names the player is about to type: a translated function or block id cannot be
 * recognized, and choosing it inserts the original. The popup measures its entries before it draws
 * them and measuring translates as well, so the methods that do the measuring are covered too.
 *
 * <p>The methods are named without a descriptor and the handlers take no arguments of theirs,
 * because 26.4 dropped the mouse position from {@code extractRenderState}.
 */
@Mixin(value = CommandSuggestions.class, remap = false)
abstract class CommandSuggestionsMixin {
    private static final AtomicBoolean universalTranslator$suggestionsSurface = new AtomicBoolean();

    @Inject(
            method = {"extractRenderState", "showSuggestions", "updateUsageInfo",
                    "recomputeUsageBoxWidth"},
            at = @At("HEAD"), require = 0)
    private void universalTranslator$pushSuggestions(CallbackInfo callback) {
        RenderedTextBridge.surface("command-suggestions-26.x", universalTranslator$suggestionsSurface);
        TranslationRenderContext.pushTextInput();
    }

    @Inject(
            method = {"extractRenderState", "showSuggestions", "updateUsageInfo",
                    "recomputeUsageBoxWidth"},
            at = @At("RETURN"), require = 0)
    private void universalTranslator$popSuggestions(CallbackInfo callback) {
        TranslationRenderContext.popTextInput();
    }
}
