package org.universaltranslator.fabric.mixin;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.VanillaPack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.InputStream;

/**
 * Opens the files of this mod for the game's own pack; see {@code VanillaPackMixin}.
 *
 * <p>Up to Minecraft 1.7.4 that pack looks for every file among the ones of the game, whatever it is asked for.
 */
@Mixin(VanillaPack.class)
abstract class OwnFilesMixin {
    private static final String UNIVERSAL_TRANSLATOR = "universal_translator";

    @Inject(
            method = "openResource(Lnet/minecraft/resources/ResourceLocation;)Ljava/io/InputStream;",
            at = @At("HEAD"), cancellable = true)
    private void universalTranslator$openOwn(ResourceLocation file, CallbackInfoReturnable<InputStream> callback) {
        if (UNIVERSAL_TRANSLATOR.equals(file.getNamespace())) {
            callback.setReturnValue(VanillaPack.class.getResourceAsStream(
                    "/assets/" + UNIVERSAL_TRANSLATOR + "/" + file.getPath()));
        }
    }
}
