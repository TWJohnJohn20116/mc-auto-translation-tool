package org.universaltranslator.fabric.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.fabric.GameThread;

/** Runs what other threads left for this one; see {@link GameThread}. */
@Mixin(Minecraft.class)
abstract class GameThreadMixin {
    @Inject(method = "tick()V", at = @At("HEAD"))
    private void universalTranslator$runWaiting(CallbackInfo callback) {
        GameThread.runWaiting();
    }
}
