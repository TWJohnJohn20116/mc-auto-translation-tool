package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.fabric.ChatRows;
import org.universaltranslator.fabric.ColoredText;
import org.universaltranslator.fabric.TranslationRenderContext;

import java.util.List;

/**
 * Has a chat message wrap its translation; see {@code ChatMessages}.
 *
 * <p>Up to Minecraft 1.6.4 a message is a string with formatting codes.
 */
@Mixin(ChatComponent.class)
abstract class ChatLinesMixin {
    @Shadow
    @Final
    private List<?> trimmedMessages;
    /** Whether the message being wrapped is one to translate; set and read within one call. */
    @Unique
    private boolean universalTranslator$translated;

    /** Wrapping measures the pieces of a message, which are no lines of their own. */
    @Inject(method = "addMessage(Ljava/lang/String;IIZ)V", at = @At("HEAD"))
    private void universalTranslator$beginWrapping(String message, int id, int time,
            boolean onlyWrap, CallbackInfo callback) {
        universalTranslator$translated = id != ChatRows.COMPLETIONS;
        TranslationRenderContext.pushTextInput();
    }

    @ModifyArg(
            method = "addMessage(Ljava/lang/String;IIZ)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/Font;split(Ljava/lang/String;I)Ljava/util/List;"),
            index = 0)
    private String universalTranslator$wrapTranslation(String original) {
        return universalTranslator$translated ? ChatRows.shown(original) : original;
    }

    @Inject(method = "addMessage(Ljava/lang/String;IIZ)V", at = @At("RETURN"))
    private void universalTranslator$markLines(String message, int id, int time,
            boolean onlyWrap, CallbackInfo callback) {
        TranslationRenderContext.popTextInput();
        ChatRows.mark(id == ChatRows.COMPLETIONS ? null : ColoredText.component(message), trimmedMessages);
    }
}
