package org.universaltranslator.fabric.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.fabric.LoaderEvents;

/** Reports the end of a client tick. */
@Mixin(Minecraft.class)
abstract class ClientTickMixin {
    @Inject(method = "tick()V", at = @At("TAIL"))
    private void universalTranslator$ticked(CallbackInfo callback) {
        LoaderEvents.ticked();
    }
}
