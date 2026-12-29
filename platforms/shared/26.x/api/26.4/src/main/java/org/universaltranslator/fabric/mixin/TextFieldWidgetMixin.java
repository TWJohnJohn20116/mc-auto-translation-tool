package org.universaltranslator.fabric.mixin;

// Minecraft 26.4 copy: AbstractWidget.extractWidgetRenderState dropped its mouse/delta parameters.

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.universaltranslator.fabric.RenderedTextBridge;
import org.universaltranslator.fabric.TranslationRenderContext;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Keeps search boxes, chat fields and configuration fields as local user input.
 *
 * <p>Both hooks are optional ({@code require = 0}). This is the only guard that stops a player's
 * own typing from being translated and rewritten, and the callback it hangs on is a rendering
 * entry point Mojang has already renamed once ({@code renderWidget} before 26.x). A renamed method
 * must degrade instead of aborting the launch; the invariant is kept alive on the other side by
 * {@code FabricLocalTextGuard}, which reads the chat box directly.
 */
@Mixin(value = EditBox.class, remap = false)
abstract class TextFieldWidgetMixin {
    // One flag per require = 0 hook: only a hook that actually fired can separate a renamed method
    // from a version that never had that entry point.
    private static final AtomicBoolean universalTranslator$pushTextInputSurface =
            new AtomicBoolean();
    private static final AtomicBoolean universalTranslator$popTextInputSurface = new AtomicBoolean();

    @Inject(
            method = "extractWidgetRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At("HEAD"), require = 0)
    private void universalTranslator$pushTextInput(
            GuiGraphicsExtractor graphics, CallbackInfo callback) {
        RenderedTextBridge.surface("text-field-input-push-26.x",
                universalTranslator$pushTextInputSurface);
        TranslationRenderContext.pushTextInput();
    }

    @Inject(
            method = "extractWidgetRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At("RETURN"), require = 0)
    private void universalTranslator$popTextInput(
            GuiGraphicsExtractor graphics, CallbackInfo callback) {
        RenderedTextBridge.surface("text-field-input-pop-26.x",
                universalTranslator$popTextInputSurface);
        TranslationRenderContext.popTextInput();
    }

    // The field also measures what is being typed outside of drawing, and measuring translates too.

    @Inject(method = "updateTextPosition", at = @At("HEAD"), require = 0)
    private void universalTranslator$pushPosition(CallbackInfo callback) {
        TranslationRenderContext.pushTextInput();
    }

    @Inject(method = "updateTextPosition", at = @At("RETURN"), require = 0)
    private void universalTranslator$popPosition(CallbackInfo callback) {
        TranslationRenderContext.popTextInput();
    }

    @Inject(method = {"canChangeValueTo", "getScreenX"}, at = @At("HEAD"), require = 0)
    private void universalTranslator$pushMeasure(CallbackInfoReturnable<?> callback) {
        TranslationRenderContext.pushTextInput();
    }

    @Inject(method = {"canChangeValueTo", "getScreenX"}, at = @At("RETURN"), require = 0)
    private void universalTranslator$popMeasure(CallbackInfoReturnable<?> callback) {
        TranslationRenderContext.popTextInput();
    }
}
