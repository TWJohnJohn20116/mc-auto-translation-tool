package org.universaltranslator.fabric.mixin;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.fabric.GameClient;

/** Holds back a message the player sends until it is translated. */
@Mixin(LocalPlayer.class)
abstract class OutgoingChatMixin {
    @Inject(
            method = {
                    // Minecraft 1.19, then 1.19.1 and 1.19.2.
                    "chat(Ljava/lang/String;Lnet/minecraft/network/chat/Component;)V",
                    "chatSigned(Ljava/lang/String;Lnet/minecraft/network/chat/Component;)V"},
            at = @At("HEAD"),
            cancellable = true)
    private void universalTranslator$interceptOutgoing(String message, Component preview, CallbackInfo callback) {
        if (!GameClient.allowsToSend(message)) {
            callback.cancel();
        }
    }
}
