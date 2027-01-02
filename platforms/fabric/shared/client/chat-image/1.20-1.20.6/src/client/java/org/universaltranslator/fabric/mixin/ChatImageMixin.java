package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.universaltranslator.fabric.ChatImageCompatibility;

/** Prepares a message for the ChatImage mod. The priority puts this hook ahead of the one ChatImage has. */
@Mixin(value = ChatComponent.class, priority = 800)
abstract class ChatImageMixin {
    @ModifyVariable(
            method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V",
            at = @At("HEAD"), argsOnly = true)
    private Component universalTranslator$normalizeArguments(Component message) {
        return ChatImageCompatibility.normalizeArguments(message);
    }
}
