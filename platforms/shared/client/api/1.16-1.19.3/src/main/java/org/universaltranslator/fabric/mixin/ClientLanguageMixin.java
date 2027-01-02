package org.universaltranslator.fabric.mixin;

import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.client.resources.language.LanguageInfo;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.universaltranslator.fabric.GameTextsReader;

import java.util.ArrayList;
import java.util.List;

/** Learns the game's own texts each time it loads a language; see {@link GameTextsReader}. */
@Mixin(ClientLanguage.class)
abstract class ClientLanguageMixin {
    @Inject(
            method = "loadFrom(Lnet/minecraft/server/packs/resources/ResourceManager;Ljava/util/List;)Lnet/minecraft/client/resources/language/ClientLanguage;",
            at = @At("RETURN"), require = 0)
    private static void universalTranslator$readGameTexts(
            ResourceManager resources, List<LanguageInfo> languages,
            CallbackInfoReturnable<ClientLanguage> callback) {
        List<String> codes = new ArrayList<String>();
        for (LanguageInfo language : languages) {
            codes.add(language.getCode());
        }
        GameTextsReader.read(resources, codes);
    }
}
