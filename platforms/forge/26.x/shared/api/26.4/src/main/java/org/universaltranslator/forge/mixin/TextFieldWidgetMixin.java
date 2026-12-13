package org.universaltranslator.forge.mixin;

// Minecraft 26.4 copy: AbstractWidget.extractWidgetRenderState dropped its mouse/delta parameters.

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.forge.ForgeChatInputTracker;
import org.universaltranslator.forge.TranslationRenderContext;

/** Keeps search boxes, chat fields and configuration fields as local user input. */
@Mixin(remap = false, value = EditBox.class)
abstract class TextFieldWidgetMixin {
    @Inject(
            method = "extractWidgetRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At("HEAD"))
    private void universalTranslator$pushTextInput(
            GuiGraphicsExtractor graphics, CallbackInfo callback) {
        // The chat box is only identifiable while it renders, so the guard learns the instance here.
        ForgeChatInputTracker.trackRenderedInput((EditBox) (Object) this);
        TranslationRenderContext.pushTextInput();
    }

    @Inject(
            method = "extractWidgetRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At("RETURN"))
    private void universalTranslator$popTextInput(
            GuiGraphicsExtractor graphics, CallbackInfo callback) {
        TranslationRenderContext.popTextInput();
    }
}
