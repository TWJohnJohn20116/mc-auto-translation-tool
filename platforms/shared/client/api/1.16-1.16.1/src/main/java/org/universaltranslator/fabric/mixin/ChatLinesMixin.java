package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.core.TextKind;
import org.universaltranslator.fabric.ChatMessages;
import org.universaltranslator.fabric.TranslationRenderContext;
import org.universaltranslator.fabric.WrappedText;

import java.util.List;

/**
 * Has a chat message wrap its translation; see {@link ChatMessages}.
 *
 * <p>Up to Minecraft 1.20.4 one method both keeps a message and wraps it. The whole HUD is one method there
 * too, so the chat tags what it draws with its {@code TextKind} itself.
 */
@Mixin(ChatComponent.class)
abstract class ChatLinesMixin {
    /** The message being wrapped; set and read within one call. */
    @Unique
    private Component universalTranslator$message;

    @Inject(
            method = "addMessage(Lnet/minecraft/network/chat/FormattedText;IIZ)V",
            at = @At("HEAD"))
    private void universalTranslator$rememberMessage(FormattedText message, int id, int time,
            boolean onlyWrap, CallbackInfo callback) {
        universalTranslator$message = message instanceof Component ? (Component) message : null;
    }

    @ModifyArg(
            method = "addMessage(Lnet/minecraft/network/chat/FormattedText;IIZ)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/components/ComponentRenderUtils;wrapComponents(Lnet/minecraft/network/chat/FormattedText;ILnet/minecraft/client/gui/Font;)Ljava/util/List;"),
            index = 0)
    private FormattedText universalTranslator$wrapTranslation(FormattedText original) {
        // Another mod may have replaced the text already; then it is not ours to exchange.
        return original != null && original == universalTranslator$message
                ? ChatMessages.shown(universalTranslator$message) : original;
    }

    @ModifyVariable(
            method = "addMessage(Lnet/minecraft/network/chat/FormattedText;IIZ)V",
            at = @At("STORE"), ordinal = 0)
    private List<FormattedText> universalTranslator$markLines(List<FormattedText> wrapped) {
        return universalTranslator$message == null ? wrapped
                : WrappedText.chatLines(universalTranslator$message, wrapped);
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void universalTranslator$enterChat(CallbackInfo callback) {
        TranslationRenderContext.push(TextKind.CHAT);
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void universalTranslator$leaveChat(CallbackInfo callback) {
        TranslationRenderContext.pop();
    }
}
