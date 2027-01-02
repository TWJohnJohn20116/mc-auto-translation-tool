package org.universaltranslator.fabric.mixin;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.fabric.LoaderKeys;

/**
 * Lists the keys of this mod in the controls menu.
 *
 * <p>Just before the game reads the options, so that it also restores and saves the keys the player chose.
 */
@Mixin(Options.class)
abstract class OptionsMixin {
    @Shadow
    @Final
    @Mutable
    public KeyMapping[] keyMappings;

    @Inject(method = "load()V", at = @At("HEAD"))
    private void universalTranslator$addKeys(CallbackInfo callback) {
        keyMappings = LoaderKeys.with(keyMappings);
    }
}
