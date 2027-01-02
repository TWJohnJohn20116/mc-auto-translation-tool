package org.universaltranslator.fabric.mixin;

import net.minecraft.client.resources.language.Locale;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.fabric.GameTextsReader;

import java.util.List;

/** Learns the game's own texts each time it loads a language; see {@link GameTextsReader}. */
@Mixin(Locale.class)
abstract class ClientLanguageMixin {
    @Inject(
            method = "loadFrom(Lnet/minecraft/server/packs/resources/ResourceManager;Ljava/util/List;)V",
            at = @At("RETURN"), require = 0)
    private void universalTranslator$readGameTexts(
            ResourceManager resources, List<String> codes, CallbackInfo callback) {
        GameTextsReader.read(resources, codes);
    }
}
