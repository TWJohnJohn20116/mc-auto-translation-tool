package org.universaltranslator.fabric.mixin;

import net.minecraft.client.GuiMessageTag;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MessageSignature;
import net.minecraft.util.FormattedCharSequence;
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
            method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;ILnet/minecraft/client/GuiMessageTag;Z)V",
            at = @At("HEAD"))
    private void universalTranslator$rememberMessage(Component message, MessageSignature signature, int time,
            GuiMessageTag tag, boolean onlyWrap, CallbackInfo callback) {
        universalTranslator$message = message;
    }

    @ModifyArg(
            method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;ILnet/minecraft/client/GuiMessageTag;Z)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/components/ComponentRenderUtils;wrapComponents(Lnet/minecraft/network/chat/FormattedText;ILnet/minecraft/client/gui/Font;)Ljava/util/List;"),
            index = 0)
    private FormattedText universalTranslator$wrapTranslation(FormattedText original) {
        // Another mod may have replaced the text already; then it is not ours to exchange.
        return original == universalTranslator$message
                ? ChatMessages.shown(universalTranslator$message) : original;
    }

    @ModifyVariable(
            method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;ILnet/minecraft/client/GuiMessageTag;Z)V",
            at = @At("STORE"), ordinal = 0)
    private List<FormattedCharSequence> universalTranslator$markLines(List<FormattedCharSequence> wrapped) {
        return ChatMessages.lines(universalTranslator$message, wrapped);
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
