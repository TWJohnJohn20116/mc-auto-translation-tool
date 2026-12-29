package org.universaltranslator.fabric.mixin;

import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.universaltranslator.fabric.GameTextsReader;

import java.util.List;

/** Learns the game's own texts each time it loads a language; see {@link GameTextsReader}. */
@Mixin(value = ClientLanguage.class, remap = false)
abstract class ClientLanguageMixin {
    @Inject(
            method = "loadFrom(Lnet/minecraft/server/packs/resources/ResourceManager;Ljava/util/List;Z)Lnet/minecraft/client/resources/language/ClientLanguage;",
            at = @At("RETURN"), require = 0)
    private static void universalTranslator$readGameTexts(
            ResourceManager resources, List<String> codes, boolean rightToLeft,
            CallbackInfoReturnable<ClientLanguage> callback) {
        GameTextsReader.read(resources, codes);
    }
}
