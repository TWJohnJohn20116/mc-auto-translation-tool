package org.universaltranslator.fabric.mixin;

import net.minecraft.client.GuiMessage;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.fabric.ChatMessages;

import java.util.List;

/**
 * Has a chat message wrap its translation; see {@link ChatMessages}.
 *
 * <p>Up to Minecraft 1.21.10 the chat wraps its messages itself. From 1.21.11 on a message does.
 */
@Mixin(ChatComponent.class)
abstract class ChatLinesMixin {
    /** The message being wrapped; set and read within one call. */
    @Unique
    private GuiMessage universalTranslator$message;

    @Inject(method = "addMessageToDisplayQueue(Lnet/minecraft/client/GuiMessage;)V", at = @At("HEAD"))
    private void universalTranslator$rememberMessage(GuiMessage message, CallbackInfo callback) {
        universalTranslator$message = message;
    }

    @ModifyArg(
            method = "addMessageToDisplayQueue(Lnet/minecraft/client/GuiMessage;)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/components/ComponentRenderUtils;wrapComponents(Lnet/minecraft/network/chat/FormattedText;ILnet/minecraft/client/gui/Font;)Ljava/util/List;"),
            index = 0)
    private FormattedText universalTranslator$wrapTranslation(FormattedText original) {
        // Another mod may have replaced the text already; then it is not ours to exchange.
        return original == universalTranslator$message.content()
                ? ChatMessages.shown(universalTranslator$message.content()) : original;
    }

    @ModifyVariable(
            method = "addMessageToDisplayQueue(Lnet/minecraft/client/GuiMessage;)V",
            at = @At("STORE"), ordinal = 0)
    private List<FormattedCharSequence> universalTranslator$markLines(List<FormattedCharSequence> wrapped) {
        return ChatMessages.lines(universalTranslator$message.content(), wrapped);
    }
}
