package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.FormattedText;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.universaltranslator.fabric.RenderedTextBridge;
import org.universaltranslator.fabric.WrappedText;

/** Has the game measure the translation, which is what {@code TextRendererMixin} draws. */
@Mixin(Font.class)
abstract class TextWidthMixin {
    @ModifyVariable(method = "width(Ljava/lang/String;)I", at = @At("HEAD"), argsOnly = true)
    private String universalTranslator$translateMeasuredString(String text) {
        return RenderedTextBridge.translate(text);
    }

    @ModifyVariable(
            method = "width(Lnet/minecraft/network/chat/FormattedText;)I",
            at = @At("HEAD"), argsOnly = true)
    private FormattedText universalTranslator$translateMeasuredText(FormattedText text) {
        return WrappedText.translate(text);
    }
}
