package org.universaltranslator.fabric.mixin;

import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.fabric.GameClient;

/** Holds back a message the player sends until it is translated. */
@Mixin(LocalPlayer.class)
abstract class OutgoingChatMixin {
    @Inject(
            method = "chat(Ljava/lang/String;)V",
            at = @At("HEAD"),
            cancellable = true)
    private void universalTranslator$interceptOutgoing(String message, CallbackInfo callback) {
        if (!GameClient.allowsToSend(message)) {
            callback.cancel();
        }
    }
}
