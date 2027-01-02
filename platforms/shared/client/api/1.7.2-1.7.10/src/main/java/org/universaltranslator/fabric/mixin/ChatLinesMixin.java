package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.fabric.ChatRows;
import org.universaltranslator.fabric.TranslationRenderContext;

import java.util.List;

/**
 * Has a chat message wrap its translation; see {@code ChatMessages}.
 *
 * <p>Up to Minecraft 1.7.10 the chat takes a message apart itself, beginning with a list of its parts.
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
    @Inject(method = "addMessage(Lnet/minecraft/network/chat/Component;IIZ)V", at = @At("HEAD"))
    private void universalTranslator$beginWrapping(Component message, int id, int time,
            boolean onlyWrap, CallbackInfo callback) {
        universalTranslator$translated = id != ChatRows.COMPLETIONS;
        TranslationRenderContext.pushTextInput();
    }

    @ModifyArg(
            method = "addMessage(Lnet/minecraft/network/chat/Component;IIZ)V",
            at = @At(value = "INVOKE",
                    target = "Lcom/google/common/collect/Lists;newArrayList(Ljava/lang/Iterable;)Ljava/util/ArrayList;"),
            index = 0)
    private Iterable<?> universalTranslator$wrapTranslation(Iterable<?> original) {
        return universalTranslator$translated && original instanceof Component
                ? ChatRows.shown((Component) original) : original;
    }

    @Inject(method = "addMessage(Lnet/minecraft/network/chat/Component;IIZ)V", at = @At("RETURN"))
    private void universalTranslator$markLines(Component message, int id, int time,
            boolean onlyWrap, CallbackInfo callback) {
        TranslationRenderContext.popTextInput();
        ChatRows.mark(id == ChatRows.COMPLETIONS ? null : message, trimmedMessages);
    }
}
